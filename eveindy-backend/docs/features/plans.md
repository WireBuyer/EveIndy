# Saved plans

Saved-plan metadata uses Spring Data JPA and the default PostgreSQL datasource.
SQLite remains the read-only EVE reference database.

`plan` stores a generated UUID `id`, a required `user_id` foreign key to
`eve_users.id`, a required `name` (up to 75 characters), and a nullable 100-character
`description`. The database enforces uniqueness of `(user_id, name)`.

During login, the EVE character ID and owner hash identify the local `EveUser`
record. Its generated database ID is stored in the authenticated `EveOAuth2User`
principal as `dbId`, avoiding another user lookup on each plan request. Plan
requests use `principal.getDbId()` to determine ownership, and that value is
stored in `plan.user_id`.

`eve_users` stores:

- `id`: generated local BIGINT primary key.
- `eve_id`: EVE's character ID, stored as BIGINT / Java `Long`.
- `character_owner_hash`: EVE's character/owner identity, excluded from JSON.
- `name`: the character name, refreshed on OAuth login.
- `created_at`: creation time, exposed in Java as `Instant createdAt` and set by
  `@CreationTimestamp` for JPA inserts. Subsequent logins preserve it.

The login service returns `EveOAuth2User`, which preserves the OAuth attributes
and authorities.
A different owner hash creates a different local user even for the same character,
so it does not grant access to the previous owner's saved plans.

The user entity, repository, and OAuth service are named `EveUser`,
`EveUserRepository`, and `EveUserService`.

| Method | Route            | Behavior                                                                                                   |
| ------ | ---------------- | ---------------------------------------------------------------------------------------------------------- |
| GET    | `/api/plan`      | `200` with the user's plan summaries (`id`, `name`, `description`) ordered by name; an empty list is `[]`. |
| GET    | `/api/plan/{id}` | `200` with the owned plan and its root prints.                                                             |
| POST   | `/api/plan`      | Create metadata; `201` with the saved entity.                                                              |
| PUT    | `/api/plan/{id}` | Replace an existing plan's name and description; `200` with the saved entity.                              |
| DELETE | `/api/plan/{id}` | Permanently delete the owned plan; `204`, without deleting its user.                                       |

POST and PUT accept JSON such as:

```json
{ "name": "Raven build", "description": null }
```

PUT does not create missing plans.

The database rejects duplicate names for the same local user. Different users
can reuse names.

## Root prints

`root_prints` stores a generated UUID `id`, a required `plan_id` foreign key,
and required integer fields `blueprint_id`, `me`, `te`, `runs`, and `prints`.
The database enforces uniqueness of `(plan_id, blueprint_id)`. Root ownership
comes through the plan; root rows do not store another user ID. Hibernate's
existing schema-update configuration creates the table on application startup.

`PlanEntity.rootPrints` is a lazy collection ordered by blueprint ID, with JPA
cascading and orphan removal. Removing a root deletes its row. The database
foreign keys cascade user deletion to plans and plan deletion to root prints.
Deleting a root does not delete its plan or user.

The row UUID remains internal to JPA and is excluded from JSON. API operations identify roots
using the plan ID and blueprint ID.

| Method | Route                                     | Behavior                                      |
| ------ | ----------------------------------------- | --------------------------------------------- |
| POST   | `/api/plan/{planId}/root-prints`          | Add a root; `201` with the saved root.        |
| PUT    | `/api/plan/{planId}/root-prints/{rootId}` | Replace modifiers; `200` with the saved root. |
| DELETE | `/api/plan/{planId}/root-prints/{rootId}` | Delete the root; `204`.                       |

`planId` is the plan UUID; `rootId` is the root's integer blueprint ID.

Root POST accepts the print name as a plain-text request body (`Content-Type:
text/plain`):

```text
Raven Blueprint
```

The service trims the name and resolves it using the existing name-to-type-ID
map through the injected `IndustryCatalog.typeIDFromName`. Unknown names
return `400`.
The resolved numeric blueprint ID is stored with ME 0, TE 0, 1 run, and 1 print.

Root PUT accepts the ID-based `UpdateRootPrintRequest` record from `plan.dto`:

```json
{ "blueprintID": 999, "me": 0, "te": 0, "runs": 1, "prints": 1 }
```

Use an actual published manufacturing/reaction blueprint ID from the reference
catalog. ME must be 0–10, TE must be even and 0–20, and runs and prints must be
positive integers. A root's blueprint cannot change on PUT; its `blueprintID`
must match the saved root. Remove and add a root to select a different blueprint.

Adding roots reuses the BOM's existing selection validation without calculating
a BOM. Unknown blueprints, duplicate products, and parent/child root combinations
are rejected; shared components remain allowed.

Every endpoint requires authentication, and writes retain CSRF protection. Plans
are resolved using the authenticated user's internal database ID. Missing or
foreign-owned plans and roots outside the selected plan return `404`.

## Build / buy prints

`buy_prints` stores a generated UUID `id`, a required `plan_id` foreign key,
and a required integer `blueprint_id`. `(plan_id, blueprint_id)` is unique. A row
means buy; no row means build.

Deleting a plan deletes its decisions. Removing a root also deletes saved buy
selections that are no longer reachable from any remaining root. Shared
components remain saved; removing the last root deletes all buy selections.

| Method | Route                            | Behavior                                                                                                   |
| ------ | -------------------------------- | ---------------------------------------------------------------------------------------------------------- |
| GET    | `/api/plan/{planId}/buy-options` | Return selectable descendants and their saved choices grouped by depth, ordered by depth and blueprint ID. |
| PATCH  | `/api/plan/{planId}/buy-prints`  | Apply a batch of choices; return `204`.                                                                    |

GET returns an object keyed by depth, with each value a list of objects containing
`blueprintID`, `blueprintName`, and `buy`. Depths are ordered numerically, and each
list is ordered by blueprint ID:

```json
{
  "1": [
    { "blueprintID": 123, "blueprintName": "Example Blueprint", "buy": false }
  ]
}
```

PATCH requires both `buy` and `build` lists. IDs in these lists are **blueprint
IDs**, which are stored directly in `BuyPrintEntity`:

```json
{ "buy": [123, 456], "build": [789] }
```

The write transaction locks the owned plan with `PESSIMISTIC_WRITE`, using the
same lock as root additions, updates, and removals. Missing or foreign-owned
plans return `404`; authentication and CSRF protection follow the other plan
endpoints.
