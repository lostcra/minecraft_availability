# Development workflow

- Use `codex/dev` for ongoing development. Commit verified changes and push them to `origin/codex/dev` as part of finishing each development task.
- Keep development builds on a `-dev` version. Leave releases, release branches, and release tags for the maintainer's explicit approval.
- Install each verified development JAR in the user's local `%APPDATA%\.minecraft\mods` folder. Preserve the previous Minecraft Availability JAR with a `.disabled` suffix and verify that the new build is the only active copy of this mod.
