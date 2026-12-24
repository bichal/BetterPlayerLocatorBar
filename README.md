<h1 align="center">Better Player Locator Bar</h1>

<p align="center">
  <img src="./docs/media/banner.png" alt="Better Player Locator Bar" width="640">
</p>

Find your friends above the XP bar. **Hold Tab** to see names and faces, follow the arrows to tell who is above or below you, and **press F8** to give each player a distinct marker.

<p align="center">
  <img src="./docs/media/TwoPlayerBarPreview.gif" alt="Two player icons move along the bar as the camera turns" width="100%">
</p>

<!-- publish:off -->
[Modrinth](https://modrinth.com/mod/bplb) · [CurseForge](https://www.curseforge.com/minecraft/mc-mods/better-player-locator-bar) · [GitHub releases](https://github.com/bichal/BetterPlayerLocatorBar/releases)
<!-- publish:on -->

## Install

Choose the JAR for your Minecraft version and loader, then drop it into your client's `mods` folder. The server installation is optional.

| Minecraft | Loaders | Java |
| --- | --- | --- |
| 1.21 through 1.21.5 | Fabric and NeoForge | 21 |
| 1.21.6, 1.21.7 and 1.21.9 | Fabric | 21 |
| 1.21.8, 1.21.10 and 1.21.11 | Fabric and NeoForge | 21 |
| 26.1 through 26.3 | Fabric and NeoForge | 25 |

**Fabric** requires Fabric API. Mod Menu is optional and opens the same settings as F8. **NeoForge** includes a settings button in the mod list.

## Who appears on the bar?

**Minecraft 1.21.6 and later** uses the server's vanilla waypoints. Your custom icons replace the dots on the existing bar. Server visibility rules still apply, and the mod adds no position packets. Installing it on the server also reduces the work needed to update waypoint connections. Server owners can disable that optimization with `-Dbplb.optimizeWaypoints=false`.

**Minecraft 1.21 through 1.21.5** gets a new bar. With only the client mod, it shows players your game has loaded. Install the mod on the server to track players in the same dimension up to **512 blocks** away by default. Change `maxRelevantDistance` in `config/bplb-server.json` to adjust the range. Sneaking, invisibility, spectator mode and disguises such as carved pumpkins hide a player.

## Make the bar yours

- **Players** lets you set a friend's color, icon, border and arrow. Preview the result, then choose **Apply** or **Done**. **Cancel** discards unapplied edits.
- **General** lets you keep names or heads visible and cap the number of player icons. Try `/bplb config max_visible_icons 12` on a busy server.
- **Fading** controls how visible distant players are. **Icons** lets you match marker movement to your field of view.
- **Death markers** show up to four recent locations during the current session. Hold Tab to see coordinates. A marker clears when you get within ten blocks or disconnect.

[See the settings screen](./docs/media/ConfigScreenPreview.gif) · [See player customization](./docs/media/PlayerCustomPreview.gif)

## Help and updates

[Report a bug](https://github.com/bichal/BetterPlayerLocatorBar/issues) with your Minecraft version, loader, mod version and steps to reproduce it. Read the [release notes](./docs/changelogs/1.2.0.md) for what changed.

<!-- publish:off -->

## Build and test

Clone [BichalBuildLogic](https://github.com/bichal/BichalBuildLogic) beside this repository. Run the wrapper with JDK 25. Gradle selects Java 21 for the 1.21.x builds.

```bash
./gradlew build buildAndCollect
./gradlew :1.21.1-fabric:test :1.21.1:test -Pstonecutter.versions=1.21.1
./gradlew :1.21.1-fabric:runClient
../BichalBuildLogic/bichal ci verify-jars --mod . --strict
```

The packaged files are in `build/libs/1.2.0/`. Fabric filenames end in `-fabric.jar`. The unmarked JAR is for NeoForge. See the [release checklist](./docs/README.md) for compatibility checks and previews.

<!-- bichal:license -->
## License

| Content | License |
|---|---|
| Source code | [CC BY-NC-SA 4.0](https://creativecommons.org/licenses/by-nc-sa/4.0/), see [`LICENSE-CC`](./LICENSE-CC) |
| Artwork, branding and documentation | [CC BY-NC-SA 4.0](https://creativecommons.org/licenses/by-nc-sa/4.0/), see [`LICENSE-CC`](./LICENSE-CC) |

**Source code:** credit Bichal, no commercial use without permission, and share derivatives under the same license.

**Artwork:** credit Bichal, no commercial use without permission, and share derivatives under the same license.

See [`LICENSE`](./LICENSE) for the full summary.
<!-- /bichal:license -->

<!-- publish:on -->

---

<!-- bichal:footer -->
Code: **CC BY-NC-SA 4.0** · Art: **CC BY-NC-SA 4.0** · Made by **Bichal**
<!-- /bichal:footer -->
