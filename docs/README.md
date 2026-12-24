# Release checklist

The project uses the sibling [BichalBuildLogic](https://github.com/bichal/BichalBuildLogic) checkout. Use `bichal.cmd` and `gradlew.bat` on Windows.

1. Update `[mod]` in `mod.stonecutter.properties.toml`. Its `description` is the short summary for the game and project listings. Keep the version, release notes and README links in sync.
2. Run `../BichalBuildLogic/bichal check .`. If shared files changed, run `../BichalBuildLogic/bichal sync .` and review the diff.
3. Build, test and inspect the release with the commands below. Each loader needs a binary and a sources JAR for each supported build.
4. Review `build/release-preview/preview.html` and the compatibility results before tagging. A stable version tag triggers the shared release workflow for GitHub, Modrinth and CurseForge.
5. The description workflow updates the Modrinth body. Copy the rendered CurseForge HTML into its description editor and the short summary into both project listings. The publisher leaves the short fields unchanged.

```bash
./gradlew build buildAndCollect
../BichalBuildLogic/bichal ci verify-jars --mod . --strict
../BichalBuildLogic/bichal publish check --mod .
../BichalBuildLogic/bichal publish preview --mod . --out build/release-preview
../BichalBuildLogic/bichal compat plan --mod .
```

Run `bichal compat run --mod . --build '<one JSON entry from the plan>'` for each build on Linux. The server check starts a flat world on a loopback port and stops it after startup. It checks loading and shutdown. For a client check, join with two players, turn past the edge of the bar, hold Tab, test sneaking and dimension changes, then preview and cancel a player edit with F8.
