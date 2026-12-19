# Development workflow

- Use `codex/dev` for ongoing development. Commit verified changes and push them to `origin/codex/dev` as part of finishing each development task.
- Keep development builds on a `-dev` version. Leave releases, release branches, and release tags for the maintainer's explicit approval.
- Keep the major version aligned with the approved release line. Until there is an official `1.0` release, all development versions use major version `0`. Advance the minor version for feature milestones and the patch version for fixes on the same line. Increment the `-dev.N` suffix for iterations of the same version.
- Install each verified development JAR in the user's local `%APPDATA%\.minecraft\mods` folder. Preserve the previous Minecraft Availability JAR with a `.disabled` suffix and verify that the new build is the only active copy of this mod.
