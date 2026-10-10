# Backend package organization

Use **package by feature**: place each capability in a sibling package under the application base package. Keep the application class at the base package root. Example: Security related code in its own package.

Within each feature, group supporting files in subpackages only when useful, such as `dto`, `entity`, `repo`, `domain`. These groups belong to the feature, not to application-wide technical layers. As an example, each package can have its own `repo` subpackage. Each feature can owns its own package tree. Add deeper packages only when a group of files needs them. Do not create folders merely to satisfy a fixed template. If there is something like a single controller file in a package, avoid making a `controller` package.

Do not overengineer the file tree.
