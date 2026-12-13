# Starseed Skies (Fabric, Minecraft 26.3)

A skyblock where everything grows from a star-seed. Needs Fabric API and
[Nexium](https://github.com/darrisbutcher/Nexium) 1.39.3 or newer.

Click **New Starseed World** on the title screen, or pick the **Starseed Skies** world type when creating a world.

## The first age

1. The chest on your rock holds two Starseeds, bone meal and bread.
2. Plant a Starseed. Starwood logs are oak logs for every recipe.
3. A **crook** (sticks) gets more Starseeds, **stardust** and string from the leaves.
4. A Starseed with four stardust makes a **Stonebloom Seed**. Its leaves drop pebbles; four make cobblestone.
5. A **hammer** breaks stone to cobblestone, cobblestone to gravel, gravel to sand.
6. A **sieve** with a string mesh: put gravel or dirt in and right-click eight times.

## The second age

Lighting The Gate, at the end of the first chapter, earns the **Ember Relic**, which opens the second.

- **Metal trees.** A Stonebloom Seed with four iron, copper or gold nuggets makes an Ironbloom, Copperbloom or Goldbloom Seed. Their
  leaves give those nuggets to a crook.
- **Dew Barrel** (six planks and a copper ingot). It fills with water in about a minute; use an empty bucket on it.
- **Crucible** (seven cobblestone, in the shape of a cauldron). Put a torch, campfire, fire or lava under it and click sixteen cobblestone
  in. A minute later, bucket out the lava.
- **First power.** The chapter leads to Nexium's Combustion Generator and Nexus Furnace.

## The third age

Lighting The Ember Gate, at the end of the second chapter, earns the **Current Relic**, which opens the third.

- **Auto Sieve** (four iron ingots, two redstone, a hopper, a sieve and a copper ingot). With a string mesh and power it sifts a block
  of gravel or dirt every two seconds. Hoppers and conduits feed it and take what it finds. It uses 40 NE/t, one Combustion
  Generator's worth, and like Nexium's machines follows its Machine energy multiplier setting.
- **Sugar cane.** Sieved dirt now and then hides some. Nexium's filters and patterns need it.
- **Farms and conduits.** The chapter leads through Nexium's Generator, Tree and Sugar Cane farms, conduits, the Autocrafter and
  batteries.

## The fourth age

Lighting The Current Gate, at the end of the third chapter, earns the **Void Relic**, which opens the fourth.

- **Gem trees.** A Stonebloom Seed with four diamond nuggets (a diamond makes nine) makes a Diamondbloom Seed, and with an emerald an
  Emeraldbloom Seed. To a crook their leaves give a diamond nugget one time in four, or an emerald three times in a hundred.
- **The void Nether.** New worlds have an empty Nether: an arrival island where your portal comes out, drifting rocks of quartz, gold,
  soul sand, glowstone and, rarely, ancient debris, and floating fortresses and bastions. A fortress can be several hundred blocks off.
  In the Nether the **Fortress Fire** and **Three Skulls** stars show an arrow and the distance to the nearest one.
  Build with Generate Structures on, or there are none.
- **The End.** Craft twelve End Portal Frames (six obsidian, two blaze rods and a diamond each) and set them from inside the ring, so
  they face each other. Sneak and use an empty hand on one with no eye to pick it up.
- **Storage and gems.** The chapter leads through Nexium's storage network and dimensional blocks to Nexium ingots and a Temppad.

## Download

Take the jar from [Releases](https://github.com/darrisbutcher/Starseed-Skies/releases) and put it in your `mods` folder with Fabric API
and Nexium.

## Install with CurseForge

`.\gradlew.bat curseForgeProfile` makes `build\distributions\Starseed-Skies-<version>-CurseForge.zip`. It holds Starseed Skies, Nexium and
Fabric API, and names Minecraft 26.3 and Fabric Loader. In the CurseForge app, open Minecraft, choose Create Custom Profile, then
Import, and pick the zip.

## The title screen

It replaces Minecraft's main menu. The sky, planet and island drift slowly, at the Panorama Scroll Speed set in Accessibility Settings
(zero holds them still). There is no Realms button; Language and Accessibility are under Options.

The same sky stands behind the menus and loading screens outside a world, in place of Minecraft's panorama. Its stars stay sharp there:
Menu Background Blur does not touch it.

## The star chart

Press **N** (rebind it under Controls) or right-click the Star Chart item you are given on joining. The first chapter has 27 stars, the second 25, the third 27 and the fourth 29; click a chapter's name to see its map.

- Click an open star to hand its items in. **They are used up**, tools included.
- Click a lit star to claim its reward. It waits until you have room.
- If a relic is lost before you use it, click the gate that gave it for another.
- Right-click a star to keep it shown along the bottom. Drag or scroll the map if it does not all fit. With Fortress Fire or Three
  Skulls pinned, the arrow to the nearest fortress also stays in the corner of the screen while you are in the Nether.
- The star chart only works in Starseed Skies worlds.
- Nexium's own quest book is switched off in Starseed Skies worlds, and left alone in other worlds.

The stars are listed in `src/main/java/net/starseed/quest/Chart.java`; their words are in `tools/GenData.java`.

Not built yet: chapter V, and the other groups.
