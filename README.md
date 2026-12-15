# Starseed Skies (Fabric, Minecraft 26.3)

A skyblock where everything grows from a star-seed. Needs Fabric API and
[Nexium](https://github.com/darrisbutcher/Nexium) 1.39.3 or newer.

Click **New Starseed World** on the title screen, or pick the **Starseed Skies** world type when creating a world.

## The first age

1. The chest on your rock holds two Starseeds, bone meal and bread.
2. Plant a Starseed. Starwood is a wood of its own, with planks, stairs, doors, signs, boats and the rest.
3. A **crook** (sticks) gets more Starseeds, **stardust** and string from the leaves.
4. A Starseed with four stardust makes a **Stonebloom Seed**. Its leaves drop pebbles; four make cobblestone.
5. A **hammer** breaks stone to cobblestone, cobblestone to gravel, gravel to sand, and sand to clay. Nexium's compressed blocks go the
   same way, each into the next one pressed as tightly: compressed cobblestone into compressed gravel, and so on up to triple.
6. A **sieve** with a string mesh: put gravel, sand, dirt or clay in and right-click eight times (fewer after a New Dawn). What each
   holds, and the better meshes, are under [Sieving](#sieving). The heap sinks as you go, and a bar under the crosshair counts while
   you look at the sieve.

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

- **Auto Sieve** (four iron ingots, two redstone, a hopper, a sieve and a copper ingot). With a mesh and power it sifts a block
  of anything the sieve takes every two seconds. Hoppers and conduits feed it and take what it finds. It uses 40 NE/t, one
  Combustion Generator's worth, and like Nexium's machines follows its Machine energy multiplier setting.
- **Sugar cane.** Sieved sand now and then hides some. Nexium's filters and patterns need it.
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

## The last age

Lighting The Void Gate, at the end of the fourth chapter, earns the **Nova Relic**, which opens the fifth.

- **The Supernova Seed.** Iron, copper, gold, diamond and emerald blocks, compressed cobblestone, stardust, a Starseed and a Nether
  Star. Plant it on dirt or grass. It grows slowly, waits while something is in the way, and opens into one great tree.
- **The Supernova Heart** hangs under the crown. Breaking it puts it straight into your inventory.
- **New Dawn.** Give the last star a heart for the **Supernova Trophy**. Every world you finish, up to five, helps the next new one:
  each adds 2 Starseeds, 8 bone meal and 4 bread to the chest, makes the star trees and the Auto Sieve 15% faster, and takes one click
  off the hand sieve. Worlds that already exist do not change. The count is kept in `config/starseed_skies_new_dawn.txt`, so it
  belongs to that installation of the game.

## The Star Titan

A boss for after the story.

- **The altar.** Craft a **Star Altar** (a Nexium ingot, two stardust, four obsidian) and thirteen **Star Pedestals** (a stardust,
  stone bricks). Eight pedestals go in a ring three blocks round the altar and five further out; flint and steel on an altar that is
  still short of something shows where.
- **The offerings.** A Supernova Heart on the altar; four Nether Stars and four Nexium blocks on pedestals; and the five **chapter
  stars**, one for each chapter of the story, given when every star of that chapter is lit. The heart, the Nether Stars and the
  blocks are used up. The chapter stars stay where they are, and an empty-handed click on the altar gives back a lost one.
- **The fight.** Light the altar with flint and steel or a fire charge. Whoever lit it, and anyone within eight blocks, is carried
  to an arena of its own, so the island is never at risk. The titan has 600 health. It slams a ring of light along the ground (jump
  it), throws boulders, and below half health turns angry: faster, with rocks falling.
- **Falling** costs the offerings and nothing else. You wake where you stood, with everything you carried.
- **Winning** gives each player left standing 64 stardust, 8 diamonds, 8 emeralds, 4 netherite scrap and experience, and the
  **Titan Trophy** the first time.
- New Dawn's last star takes a Supernova Heart too, so the titan's is a second one.

## Life in the Star Sea

A Starseed world has its animals and monsters, by the usual rules of the game: nothing appears within 24 blocks of you, so the small
starting rock is safe while you stand on it.

- **Animals.** Cows, sheep, pigs, chickens, horses and frogs appear on grass in daylight. Build a pasture out from your island. They
  are slow to come to a small one: about one group of four every 40 minutes on 16 by 16 blocks, every 11 minutes on 32 by 32, and
  faster the lower in the world it is.
- **Monsters.** Zombies, skeletons, spiders, creepers, endermen, witches and slimes come to dark places. A zombie villager can be cured
  for villagers.
- **Water.** A pool three deep draws cod, salmon and squid. Roof it over for drowned and guardians.
- **Flowers and bees.** Bone meal on grass grows flowers. A Starwood grown beside one now and then carries a bee nest.
- **Rare finds.** Much that nothing else gives comes out of the sieve, cactus, bamboo, moss and amethyst among it.

Worlds made before this get all of it too.

## Star Trees

**Star Trees** in the chart's list shows each tree as a column that grows upward.

- A tree's own star lights by itself once that tree has grown in your world. Point at it for the seed's recipe.
- Above it are three harvests to hand in: Starwood logs, pebbles, or what that tree's leaves hold. They pay bone meal, then four seeds,
  then stardust. The last tree has only its own star.
- A column opens with the chapter that brings in its tree: iron, copper and gold with chapter II, diamond and emerald with chapter IV,
  the last tree with chapter V.

## Sieving

The sieve takes six things, and each holds finds of its own:

| Sieve this | Got by | It holds |
| --- | --- | --- |
| Gravel | Hammering cobblestone | Flint, coal, iron, copper and gold nuggets, redstone, lapis lazuli, amethyst shards, deepslate, heavy cores |
| Sand | Hammering gravel | Sugar cane, cactus, kelp, bamboo, sea pickles, cocoa beans, sponges, diamond nautilus armor |
| Dirt | Hoeing coarse dirt | Pebbles, wheat, beetroot, pumpkin and melon seeds, stardust, sweet berries, moss |
| Clay | Hammering sand | Oak, spruce, birch, jungle, acacia, dark oak and cherry saplings, mangrove propagules |
| Soul sand | Rocks in the Nether | Nether quartz, glowstone dust, bone, nether wart, crimson and warped fungus, breeze rods |
| Soul soil | Hammering soul sand | Gunpowder, blaze powder, weeping and twisting vines, ghast tears, crimson and warped nylium, echo shards |

Deepslate, heavy cores, sponges, nautilus armor, breeze rods and echo shards come from places a sky world does not have, so the
sieve is where they are found. All but deepslate are rare.

**Sieving** and **Deep Sieving** in the chart's list are open from the start: a wheel for each of the six, and on the first a row of
tools along the foot.

- Each wheel has a star for every find: show the block in its middle, then hand in the finds. They pay 16 to 32 more of that block,
  more for the rarer ones, and the rarest add 2 stardust.
- Point at a find to see its chances.
- The row of tools only asks to be shown: hammers, the sieve, the four meshes and the Auto Sieve.
- **Meshes.** The sieve and the Auto Sieve take any of them. To change the mesh on a sieve, break the sieve and place it again.

| Mesh | Made from | Chance of each find |
| --- | --- | --- |
| String | Three string, six sticks | As listed |
| Flint | A string mesh and four flint | A quarter more |
| Iron | A flint mesh and four iron ingots | Half as much again |
| Diamond | An iron mesh and four diamonds | Twice |

For the three better meshes, put the older one in the middle of a crafting table and the material above, below and to both sides.

Dirt can be had again and again: two dirt and two gravel craft four coarse dirt, and a hoe turns each of those back into dirt.

## Trophies

**Trophies** in the chart's list is a wall of fifteen slots that light by themselves. Nothing is handed in.

- **Gates:** one for each chapter's last star. Click a lit one for its trophy, a block to set down, which turns to face you. The
  Supernova Trophy comes from New Dawn.
- **Feats:** kill the Wither, kill the Ender Dragon, grow all seven star trees, get your hands on eight kinds of Nexium farm, and
  build a full beacon.
- **Totals:** sift 10,000 blocks, mine 10,000, grow 100 star trees, travel 100 km and place 5,000 blocks.

Trees and sifting count for everyone in a world, the rest for each player. Every world starts with a dark wall.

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

Press **N** (rebind it under Controls) or right-click the Star Chart item you are given on joining. The five chapters have 27, 25, 27, 29 and 25
stars; click a chapter's name to see its map.

- Click an open star to hand its items in. **They are used up**, tools included.
- Click a lit star to claim its reward. It waits until you have room.
- Some stars only ask to be shown a thing, such as a machine or a tool: nothing is taken, and there is no reward to claim. The stars
  of the [Nexium maps](#the-nexium-maps) are shown too, and do pay.
- If a relic is lost before you use it, click the gate that gave it for another.
- Right-click a star to keep it shown along the bottom. Drag or scroll the map if it does not all fit. With Fortress Fire or Three
  Skulls pinned, the arrow to the nearest fortress also stays in the corner of the screen while you are in the Nether.
- The star chart only works in Starseed Skies worlds.
- Nexium's own quest book is switched off in Starseed Skies worlds, and left alone in other worlds.

The stars are listed in `src/main/java/net/starseed/quest/Chart.java`; their words are in `tools/GenData.java`.

## The Nexium maps

**Nexium** in the chart's list is four maps, changed by the tabs along the top: **Storage**, **Power**, **Farms** and **Gear**, 152
stars in all. Each row is one kind of thing.

- Hold the thing and click its star. It stays yours, with whatever it holds or is enchanted with.
- Click the lit star to claim 2, 4, 8 or 16 stardust.
- Each group of stars opens with a chapter; in a ladder, such as the drawer upgrades, each star then waits for the one before it.
  The Backpack's modules wait for the Backpack, and what is made of Nexium for the first ingot.
- Storage and Gear are open from the start, Power from chapter II and Farms from chapter III.

## The Stardust Shop

**Shop**, under Trade in the chart's list, sells things for stardust. Click one and the stardust is taken from your inventory. Prices
are fixed, everything is on sale from the start, and a price in red is more than you have.

| Tab | On sale | Stardust |
|---|---|---|
| Keepsakes | The 15 armor trims a sky world cannot give | 64 each |
| Keepsakes | All 23 pottery sherds | 16 each |
| Keepsakes | The 7 music discs a sky world cannot give | 48 each |
| Keepsakes | Heart of the Sea | 64 |
| Supplies | Rare sieve finds: deepslate, heavy core, sponge, breeze rod, echo shard and more | 16 to 64 |
| Supplies | The saplings of eight woods | 8 each |
| Supplies | Dirt, gravel, sand, clay, soul sand and soul soil, 64 at a time | 16 to 48 |

Stardust comes from the chart's stars, from the bounty board, from sifting dirt and from star leaves broken with a crook.

## The bounty board

**Bounties**, under Trade, holds six jobs: so many of a thing for so much stardust. Click a job you can fill and the things are
taken and paid for, and another job takes its place. **Swap** changes a job you do not want, for 2 stardust.

Jobs ask only for what the chapters you have reached can supply, and later chapters bring bigger jobs that pay more: from 4
stardust in the first to 40 in the last.

