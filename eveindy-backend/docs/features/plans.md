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
| GET    | `/api/plans`      | `200` with the user's plan summaries (`id`, `name`, `description`) ordered by name; an empty list is `[]`. |
| GET    | `/api/plans/{id}` | `200` with the owned plan and its root prints.                                                             |
| POST   | `/api/plans`      | Create metadata; `201` with the saved plan summary (`id`, `name`, `description`).                           |
| PATCH  | `/api/plans/{id}` | Update the supplied name and/or description; `200` with the saved plan summary.                           |
| DELETE | `/api/plans/{id}` | Permanently delete the owned plan; `204`, without deleting its user.                                       |

POST and PATCH accept `name` and `description` as query parameters or URL-encoded
form fields (`Content-Type: application/x-www-form-urlencoded`), for example:

```text
name=Raven+build&description=Production+plan
```

For POST, `name` is required and omitting `description` stores `null`.
For PATCH, omitted fields remain unchanged. At least one field must be provided;
a request with neither field returns `400`. Send `description=` to clear the
description to `null`.

A provided `name` must not be blank and has a maximum length of 75 characters.
`description` has a maximum length of 100 characters. Invalid parameters return
`400`. Both endpoints return JSON using `PlanListDto`, containing only `id`,
`name`, and `description`.

PATCH does not create missing plans.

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

| Method | Route                                     | Behavior                               |
| ------ | ----------------------------------------- | -------------------------------------- |
| POST   | `/api/plans/{planId}/root-prints`          | Add a root; `201` with the saved root. |
| DELETE | `/api/plans/{planId}/root-prints/{rootId}` | Delete the root; `204`.                |

`planId` is the plan UUID; `rootId` is the root's integer blueprint ID.

Root POST accepts a JSON body with the blueprint ID:

```json
{ "blueprintID": 688 }
```

The service looks the ID up with `IndustryCatalog.getPrintMetadata`. Unknown IDs
return `400`.
The blueprint ID is stored with ME 0, TE 0, 1 run, and 1 print.

The frontend gets the choices from `GET /api/blueprints`, a public endpoint that
returns every blueprint and reaction formula, sorted by blueprint name:

```json
[{ "blueprintID": 688, "blueprintName": "Raven Blueprint" }]
```

`GET /api/blueprints?researchableOnly=true` returns only blueprints that can be
researched for ME or TE (SDE activities 3 and 4). This drops reaction formulas
and blueprints that can't be researched.

Update a root's production settings through the [batch print-settings endpoint](#batch-print-settings).
For one root, send one entry in `roots` and an empty `children` list. Remove and
add a root to select a different blueprint.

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
| GET    | `/api/plans/{planId}/buy-options` | Return selectable descendants and their saved choices grouped by depth, ordered by depth and blueprint ID. |
| PATCH  | `/api/plans/{planId}/buy-prints`  | Apply a batch of choices; return `204`.                                                                    |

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

## Batch print settings

PATCH `/api/plans/{planId}/print-settings` updates root and child settings together
and returns `204`. Both lists are required and may be empty. Each submitted row
must include all its settings; rows omitted from the request remain unchanged.

```json
{
  "roots": [
    {
      "blueprintID": 123,
      "me": 8,
      "te": 10,
      "prints": 1,
      "runs": 5,
      "structureId": null
    }
  ],
  "children": [
    { "blueprintID": 456, "me": 0, "te": 0, "prints": 2, "structureId": null }
  ]
}
```

Only roots have editable `runs`; a `runs` field supplied on a child is ignored.

ME must be 0–10, TE must be even and 0–20, and print counts and root runs must be
positive. Missing settings, invalid
selections, and invalid efficiencies return `400`. All selections and efficiencies
are validated before changes are applied.

`PrintSettingsService` locks the owned plan in one transaction, using the same
lock as buy edits and root changes. Compatible writes use the existing Hibernate JDBC batch size of 50.

`child_prints` stores a generated UUID `id`, required `plan_id` and `blueprint_id`,
and required `me`, `te`, and `prints` fields. `(plan_id, blueprint_id)` is unique.
Deleting a plan deletes its child rows.

Calculation reads the saved child settings through the plan collection. Without a saved row, the defaults are ME 0, TE 0, and 1 print.

Removing a root reuses the complete recipe traversal to bulk-delete only child
settings that are no longer reachable from any remaining root. Shared descendants
remain saved; removing the last root clears all child settings. Buying components
does not remove their settings or those of their descendants. Collections loaded
before a bulk delete are not reused afterward in the transaction.
