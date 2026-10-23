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

| Method | Route            | Behavior                                                                      |
| ------ | ---------------- | ----------------------------------------------------------------------------- |
| GET    | `/api/plan`      | `200` with the user's plans ordered by name; an empty list is `[]`.           |
| POST   | `/api/plan`      | Create metadata; `201` with the saved entity.                                 |
| PUT    | `/api/plan/{id}` | Replace an existing plan's name and description; `200` with the saved entity. |
| DELETE | `/api/plan/{id}` | Permanently delete the owned plan; `204`, without deleting its user.          |

POST and PUT accept JSON such as:

```json
{ "name": "Raven build", "description": null }
```

PUT does not create missing plans.

The database rejects duplicate names for the same local user. Different users
can reuse names.
