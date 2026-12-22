# Development workflow

- Use `codex/dev` for ongoing development. Commit verified changes and push them to `origin/codex/dev` as part of finishing each development task.
- Keep development builds on a `-dev` version. Leave releases, release branches, and release tags for the maintainer's explicit approval.
- Keep the major version aligned with the approved release line. Until there is an official `1.0` release, all development versions use major version `0`. Advance the minor version for feature milestones and the patch version for fixes on the same line. Increment the `-dev.N` suffix for iterations of the same version.
- Install each verified development JAR in the `mods` folder for the matching local Minecraft profile. Verify that only one JAR is active per Minecraft Availability mod or add-on in each profile.
- When installing a dev build or a release, rename the previously active JAR with a `.disabled` suffix. Keep at most the two most recent prior versions per mod or add-on in each profile, counting dev builds and releases together. After verifying the new JAR, delete older backups of that mod or add-on.
