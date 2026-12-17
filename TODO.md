# TODO

## Deploy pipeline

- [ ] **IMPORTANT Deploy pinned image tags, not `latest`.** CI already pushes a commit-hash tag. Change `compose.prod.yaml` to `image: ...:${IMAGE_TAG:?IMAGE_TAG not set}` and have the deploy job run `IMAGE_TAG=<hash> just prod`. When the path filter skips a side, retag its current image to the new hash (`docker buildx imagetools create`) so every commit has both images. Add a `workflow_dispatch` input to deploy an older hash for rollbacks.
- [ ] **Add a GitHub environment.** Add `environment: production` to the `deploy` job in `.github/workflows/actions.yml`. GitHub then shows which commit is live and a deploy history on the repo page.
- [ ] **Remove the ruleset TODO in `.github/workflows/test.yml`** once the `main` ruleset is active.
- [ ] **Roll back automatically when the health check fails.** If `just prod` fails, the deploy job redeploys the previous hash. Needs pinned tags first.
- [ ] **Pin actions and base images, and keep them updated with Dependabot.** Pin actions to commit hashes. Pin exact base image versions (`node`, `nginx-unprivileged` in the frontend Dockerfile, `eclipse-temurin` in `pom.xml`). Add `.github/dependabot.yml` for GitHub Actions, npm, Maven, Docker and compose. Write the frontend versions directly in the `FROM` lines instead of `ARG`s so Dependabot can find them. Dependabot can't update the Jib base image in `pom.xml`, so bump that one by hand.
- [ ] **Turn on Dependabot alerts** in Settings → Code security, to get notified about known vulnerabilities in dependencies.
- [ ] **Stop pulling source code on the VPS.** Have CI copy only the compose files and justfile instead of running `git pull` on the server.
- [ ] (Optional) **Scan images with Trivy** before pushing.
- [ ] (Optional) **Tighten health check timings** once the real startup time is known (Spring logs `Started ... in X seconds`). E.g. `start_period: 30s`, `interval: 5s`, and `--wait-timeout 60`.

## Backend

- [ ] **Maybe make `SecurityConfig` deny by default.** It currently allows every route that isn't in the protected list, so new endpoints are public until added. Flip it to require authentication by default and open public routes explicitly.
