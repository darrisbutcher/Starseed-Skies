# Working on Starseed Skies

A standalone skyblock mod: Fabric, Minecraft 26.3, Java 25, mod id `starseed_skies`. Nexium is required.
It is written from scratch: don't copy code from Nexium Skyblock. Design: `docs/design.md`.

## The owner's standing rules

- Ask, don't assume, when a choice changes what gets built. One decision per question, with a recommendation,
  and put the question last.
- Show renders or previews of visual changes (textures, screens, islands) and wait for approval before adding
  them to the mod. Proposed art lives in `docs/previews`, not in `src/main/resources`.
- Preview every new visual at 16x16, 32x32 and 64x64; the owner picks which size goes in the mod.
  (Starwood's wood set is in rose at 16x16.)
  (The tools and string mesh are in at 64x64; the seeds, stardust, pebble, logs, leaves and sieve block at 16x16; chapter II's seeds, leaves, Dew Barrel, Crucible and Ember Relic at 16x16; chapter III's Current Relic and Auto Sieve at 16x16; chapter IV's gem trees and Void and Nova Relics at 16x16; chapter V's seed, tree, heart and trophy at 16x16; the four chapter trophies at 16x16; the fortress arrow at
16x16; the star chart's sky and stars, the Star Chart item, the reward
marker and the title screen at 32x32; the flint, iron and diamond meshes at 64x64 in the hand and 16x16 in the sieve; the star titan
at 32x32, its arena, altar and trophy blocks at 16x16 and the five chapter stars at 32x32.)
- Ask which version a change goes to before bumping `mod_version`.
- Between releases, merge finished work into `main` with `mod_version` unchanged and gather its notes under `## Unreleased` in
  `CHANGELOG.md`. (The hold until everything was built ended with 0.2.0.)
- Don't send the mod's `.jar` unless asked.
- Releases are GitHub Releases holding the jar, as in Nexium: merging a new `mod_version` into `main` publishes one (the `release` job
  in `.github/workflows/build.yml`). Raise `mod_version` and add its `## <version>` section to `CHANGELOG.md` with what should ship.
- Never skip or disable a test to get green. Don't spawn subagents unless asked.
- Never put a model name in a commit or pull request text.
- After pushing finished work, open a pull request into `main` and squash-merge it once every CI check passes. Don't ask first.
  Stop and tell the owner when something blocks this: a failing check that isn't a quick fix, a merge conflict, review comments,
  or a merge GitHub refuses.

## Build and test (Windows)

Run Gradle one command at a time.

- `.\gradlew.bat build --no-daemon`: unit tests (`src/test`) and server game tests (`src/gametest`).
- `.\gradlew.bat runClientGameTest --no-daemon`: opens a real game window; screenshots land in
  `build\run\clientGameTest\screenshots`.
- `.\gradlew.bat runClient`: play it. Create a world with the **Starseed Skies** world type.
- `.\gradlew.bat curseForgeProfile`: the zip the CurseForge app imports, in `build\distributions`.
- `java tools\GenData.java` rewrites the models, loot tables, recipes, tags and words.
- `java tools\GenPreviews.java <minecraft-client.jar> <nexium.jar>` redraws `docs/previews`.
- `java tools\GenTitlePreviews.java <minecraft-client.jar>` redraws the title screen previews.
- `java tools\GenEmberPreviews.java <minecraft-client.jar> <nexium.jar>` redraws chapter II's previews and writes its approved art into
  the mod.
- `java tools\GenCurrentPreviews.java <minecraft-client.jar> <nexium.jar>` does the same for chapter III, and `GenVoidPreviews.java`
  for chapter IV, `GenNovaPreviews.java` for chapter V, and `GenTrophyPreviews.java` for the trophies.
- `java tools\GenTreePreviews.java <minecraft-client.jar> <nexium.jar>` redraws the Star Trees sketches (no art of its own).
- `java tools\GenSievingPreviews.java <minecraft-client.jar> <nexium.jar>` redraws the Sieving map's previews and writes the three
  meshes into the mod.
- `java tools\GenWiderSievingPreviews.java <minecraft-client.jar> <nexium.jar>` draws the sketches for sieving more materials (no art
  of its own).
- `java tools\GenNexiumPreviews.java <minecraft-client.jar> <nexium.jar>` draws the sketches of the four Nexium maps (no art of its own).
- `java tools\GenRareFindPreviews.java <minecraft-client.jar> <nexium.jar>` draws the sketches of the Sieving maps with the rare finds
  Nexium's stars need (no art of its own).
- `java tools\GenShopPreviews.java <minecraft-client.jar> <nexium.jar>` draws the sketches of the stardust shop (no art of its own).
- `java tools\GenBountyPreviews.java <minecraft-client.jar> <nexium.jar>` draws the sketch of the bounty board (no art of its own).
- `.\gradlew.bat compileJava` then `java -cp build\classes\java\main tools\GenTitanArt.java` writes the titan's, the arena's and the
  altar's textures and the chapter stars into the mod. The titan's shape is in `net.starseed.boss.TitanShape`, which the model is
  built from too.
- `java tools\GenTitanPreviews.java <minecraft-client.jar> <nexium.jar>` draws the sketches of the star titan, its altar, its arena
  and its trophy (no art of its own).
- `java tools\GenStarwoodPreviews.java <minecraft-client.jar> <nexium.jar>` redraws the sketches of Starwood's own wood set and writes
  its approved art, and oak's models under Starwood's names, into the mod.
- `java tools\GenSieveProgressPreviews.java <minecraft-client.jar> <nexium.jar>` draws the sketches of the sieve's progress (no art of
  its own).
- A star may only ask for what a sky world can give. There are no monuments, strongholds, shipwrecks, trial chambers or ancient cities,
  and no armadillos.
- `java tools\GenHintPreviews.java <minecraft-client.jar> [nether screenshot]` redraws the fortress arrow's sketches and writes the
  16x16 arrow into the mod.
- The game test server loads no dimensions from data packs, so `src/gametest` adds the arena to its `flat_all_dimensions` preset. Its
  world is kept between runs, in `build/run/gameTest/world`.
- A game test's player cannot be hurt until `hasChangedDimension()` and `handleAcceptPlayerLoad(...)` say a client has arrived.
- A creature's `hurtMarked` is now `syncVelocity`; `PoseStack` turns with `rotateDegrees(axis, angle)`.
- Mob types are on `EntityTypes`, not `EntityType`.
- A flat world's sea level is -63. Fish, squid and drowned go by it: `SurfaceWaterSpawnMixin` and the biome tag
  `more_frequent_drowned_spawns` are why they appear in the Star Sea.
- The inventory looks at a block from its north-east corner, so art drawn from the south-east has to be mirrored or turned in its
  model.
- New worlds get the void Nether (`net.starseed.world.VoidNetherGenerator`). A world keeps the Nether it was made with.
- New Dawn's count is in the game folder's `config`; a world keeps the number it was made with. The client test that finishes a world
  deletes the file before and after.

## 26.3 things that were learned the hard way

- `TreeGrower(name, trees, twoByTwoTrees, flowerTrees, shortest)`.
- A game test that grows a tree needs `@GameTest(skyAccess = true)`.
- The menu panorama is drawn by `Panorama.extractRenderState`. Menu Background Blur only reaches GUI layers below the one it starts
  in, so call `nextStratum()` after drawing something that should be blurred.
- Loom's `ClientProductionRunTask` does not pass Minecraft's own JVM options. Without `-XX:StackShadowPages=32` the game crashed in
  `jvm.dll` while loading, both times it was tried.
- Loot conditions are `"condition": {"type": ...}`.
- Any Nether generator but Minecraft's own marks a world "experimental", with a warning on every load, and Fabric only settles that
  for dimensions outside the `minecraft` namespace; `WorldDimensionsMixin` does it for the void Nether.
- Nexium multiplies what machines use and hold by `machineEnergyMultiplier`, 5 unless changed; generators are not multiplied. Pass
  base costs to `MachineEnergy.scale`: a base of 8 NE/t is what one Combustion Generator (40 NE/t) can run.
- Fabric throws away saved data (attachments) whose type is not registered yet when it reads a player. Register types as the mod
  starts, from `onInitialize` (`QuestProgress.register`), and add each to `SavedDataCheck` in the game tests.
