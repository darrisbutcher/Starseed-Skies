package net.starseed;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;
import net.fabricmc.fabric.api.item.v1.BlockTransformerHelper;
import net.fabricmc.fabric.api.object.builder.v1.block.type.BlockSetTypeBuilder;
import net.fabricmc.fabric.api.object.builder.v1.block.type.WoodTypeBuilder;
import net.fabricmc.fabric.api.registry.FlammableBlockRegistry;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.dispenser.BoatDispenseItemBehavior;
import net.minecraft.world.level.storage.loot.providers.number.ints.ContextIntProvider;
import net.minecraft.world.entity.vehicle.boat.Boat;
import net.minecraft.world.entity.vehicle.boat.ChestBoat;
import net.minecraft.world.item.BoatItem;
import net.minecraft.world.item.DoubleHighBlockItem;
import net.minecraft.world.item.HangingSignItem;
import net.minecraft.world.item.StandingAndWallBlockItem;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.block.ButtonBlock;
import net.minecraft.world.level.block.CeilingHangingSignBlock;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.PressurePlateBlock;
import net.minecraft.world.level.block.ShelfBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.StandingSignBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.WallHangingSignBlock;
import net.minecraft.world.level.block.WallSignBlock;
import net.minecraft.world.level.block.entity.BlockEntityTypes;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.block.state.properties.WoodType;
import net.minecraft.world.level.storage.loot.providers.number.ints.ContextIntProviders;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.random.WeightedList;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.ToolMaterial;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.TintedParticleLeavesBlock;
import net.minecraft.world.level.block.UntintedParticleLeavesBlock;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.grower.TreeGrower;
import net.minecraft.world.level.block.sounds.AmbientLeavesBlockSoundPlayer;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.nexium.energy.NexusEnergy;
import net.starseed.boss.AltarBlock;
import net.starseed.boss.OfferingBlockEntity;
import net.starseed.boss.Offerings;
import net.starseed.boss.PedestalBlock;
import net.starseed.boss.TitanBoulder;
import net.starseed.boss.TitanEntity;
import net.starseed.machine.AutoSieveBlock;
import net.starseed.machine.AutoSieveBlockEntity;
import net.starseed.machine.AutoSieveMenu;
import net.starseed.quest.StarChartItem;
import net.starseed.resource.CrucibleBlock;
import net.starseed.resource.DewBarrelBlock;
import net.starseed.resource.SieveBlock;
import net.starseed.tree.StarSapling;
import net.starseed.tree.SupernovaHeartBlock;
import net.starseed.tree.SupernovaSapling;
import net.starseed.tree.TrophyBlock;

/** Every block and item of the mod. */
public final class ModContent {
    private static final List<Item> ITEMS = new ArrayList<>();

    public static final Block STAR_LOG = block("star_log", RotatedPillarBlock::new,
            BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_LOG), fuel(ContextIntProviders.COOKING_TIME_WOOD_BLOCKS));
    public static final Block STAR_LEAVES = block("star_leaves", p -> new TintedParticleLeavesBlock(0.01F, p),
            BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_LEAVES));
    public static final Block STAR_SAPLING = block("star_sapling", p -> new StarSapling(grower("starwood", "starwood_bees"), p),
            BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_SAPLING));
    public static final Block STONE_LEAVES = block("stone_leaves", p -> new TintedParticleLeavesBlock(0.01F, p),
            BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_LEAVES));
    public static final Block STONE_SAPLING = block("stone_sapling", p -> new StarSapling(grower("stonebloom"), p),
            BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_SAPLING));
    public static final Block SIEVE = block("sieve", SieveBlock::new,
            BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_PLANKS).noOcclusion());

    // Starwood's own wood set: everything oak is made into, behaving as oak does
    public static final BlockSetType STARWOOD_SET = BlockSetTypeBuilder.copyOf(BlockSetType.OAK)
            .register(StarseedSkies.id("starwood"));
    public static final WoodType STARWOOD = WoodTypeBuilder.copyOf(WoodType.OAK)
            .register(StarseedSkies.id("starwood"), STARWOOD_SET);
    public static final Block STRIPPED_STAR_LOG = wooden("stripped_star_log", RotatedPillarBlock::new, Blocks.STRIPPED_OAK_LOG);
    public static final Block STAR_WOOD = wooden("star_wood", RotatedPillarBlock::new, Blocks.OAK_WOOD);
    public static final Block STRIPPED_STAR_WOOD = wooden("stripped_star_wood", RotatedPillarBlock::new, Blocks.STRIPPED_OAK_WOOD);
    public static final Block STAR_PLANKS = wooden("star_planks", Block::new, Blocks.OAK_PLANKS);
    public static final Block STAR_STAIRS = wooden("star_stairs",
            p -> new StairBlock(STAR_PLANKS.defaultBlockState(), p), Blocks.OAK_STAIRS);
    public static final Block STAR_SLAB = block("star_slab", SlabBlock::new, BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_SLAB),
            fuel(ContextIntProviders.COOKING_TIME_WOOD_SLABS));
    public static final Block STAR_FENCE = wooden("star_fence", FenceBlock::new, Blocks.OAK_FENCE);
    public static final Block STAR_FENCE_GATE = wooden("star_fence_gate", p -> new FenceGateBlock(STARWOOD, p),
            Blocks.OAK_FENCE_GATE);
    public static final Block STAR_DOOR = bare("star_door", p -> new DoorBlock(STARWOOD_SET, p),
            BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_DOOR));
    public static final Item STAR_DOOR_ITEM = item("star_door", p -> new DoubleHighBlockItem(STAR_DOOR, p),
            fuel(ContextIntProviders.COOKING_TIME_WOOD_ITEMS_LARGE).useBlockDescriptionPrefix());
    public static final Block STAR_TRAPDOOR = wooden("star_trapdoor", p -> new TrapDoorBlock(STARWOOD_SET, p),
            Blocks.OAK_TRAPDOOR);
    public static final Block STAR_PRESSURE_PLATE = wooden("star_pressure_plate", p -> new PressurePlateBlock(STARWOOD_SET, p),
            Blocks.OAK_PRESSURE_PLATE);
    public static final Block STAR_BUTTON = block("star_button", p -> new ButtonBlock(STARWOOD_SET, 30, p),
            BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_BUTTON), fuel(ContextIntProviders.COOKING_TIME_WOOD_ITEMS_EXTRA_SMALL));
    public static final Block STAR_SIGN = bare("star_sign", p -> new StandingSignBlock(STARWOOD, p),
            BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_SIGN));
    public static final Block STAR_WALL_SIGN = bare("star_wall_sign", p -> new WallSignBlock(STARWOOD, p),
            onWall(Blocks.OAK_SIGN, STAR_SIGN));
    public static final Item STAR_SIGN_ITEM = item("star_sign",
            p -> new StandingAndWallBlockItem(STAR_SIGN, STAR_WALL_SIGN, Direction.DOWN, p),
            fuel(ContextIntProviders.COOKING_TIME_WOOD_ITEMS_LARGE).stacksTo(16).signText().useBlockDescriptionPrefix());
    public static final Block STAR_HANGING_SIGN = bare("star_hanging_sign", p -> new CeilingHangingSignBlock(STARWOOD, p),
            BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_HANGING_SIGN));
    public static final Block STAR_WALL_HANGING_SIGN = bare("star_wall_hanging_sign", p -> new WallHangingSignBlock(STARWOOD, p),
            onWall(Blocks.OAK_HANGING_SIGN, STAR_HANGING_SIGN));
    public static final Item STAR_HANGING_SIGN_ITEM = item("star_hanging_sign",
            p -> new HangingSignItem(STAR_HANGING_SIGN, STAR_WALL_HANGING_SIGN, p),
            fuel(ContextIntProviders.COOKING_TIME_HANGING_SIGNS).stacksTo(16).signText().useBlockDescriptionPrefix());
    public static final Block STAR_SHELF = block("star_shelf", ShelfBlock::new,
            BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_SHELF), fuel(ContextIntProviders.COOKING_TIME_WOOD_BLOCKS)
                    .component(DataComponents.CONTAINER, ItemContainerContents.EMPTY));
    public static final EntityType<Boat> STAR_BOAT_ENTITY = entity("star_boat", boat(
            (type, level) -> new Boat(type, level, () -> ModContent.STAR_BOAT)));
    public static final EntityType<ChestBoat> STAR_CHEST_BOAT_ENTITY = entity("star_chest_boat", boat(
            (type, level) -> new ChestBoat(type, level, () -> ModContent.STAR_CHEST_BOAT)));
    public static final Item STAR_BOAT = item("star_boat", p -> new BoatItem(STAR_BOAT_ENTITY, p),
            fuel(ContextIntProviders.COOKING_TIME_BOATS).stacksTo(1));
    public static final Item STAR_CHEST_BOAT = item("star_chest_boat", p -> new BoatItem(STAR_CHEST_BOAT_ENTITY, p),
            fuel(ContextIntProviders.COOKING_TIME_BOATS).stacksTo(1));

    // Chapter II: the metal trees, and the two blocks that make water and lava
    public static final Block IRON_LEAVES = block("iron_leaves", p -> new TintedParticleLeavesBlock(0.01F, p),
            BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_LEAVES));
    public static final Block IRON_SAPLING = block("iron_sapling", p -> new StarSapling(grower("ironbloom"), p),
            BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_SAPLING));
    public static final Block COPPER_LEAVES = block("copper_leaves", p -> new TintedParticleLeavesBlock(0.01F, p),
            BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_LEAVES));
    public static final Block COPPER_SAPLING = block("copper_sapling", p -> new StarSapling(grower("copperbloom"), p),
            BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_SAPLING));
    public static final Block GOLD_LEAVES = block("gold_leaves", p -> new TintedParticleLeavesBlock(0.01F, p),
            BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_LEAVES));
    public static final Block GOLD_SAPLING = block("gold_sapling", p -> new StarSapling(grower("goldbloom"), p),
            BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_SAPLING));
    public static final Block DEW_BARREL = block("dew_barrel", DewBarrelBlock::new,
            BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_PLANKS).noOcclusion());
    public static final Block CRUCIBLE = block("crucible", CrucibleBlock::new, BlockBehaviour.Properties.of().strength(2.0F)
            .sound(SoundType.STONE).noOcclusion().lightLevel(state -> state.getValue(CrucibleBlock.LAVA) ? 12 : 0));

    // Chapter IV: the gem trees
    public static final Block DIAMOND_LEAVES = block("diamond_leaves", p -> new TintedParticleLeavesBlock(0.01F, p),
            BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_LEAVES));
    public static final Block DIAMOND_SAPLING = block("diamond_sapling", p -> new StarSapling(grower("diamondbloom"), p),
            BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_SAPLING));
    public static final Block EMERALD_LEAVES = block("emerald_leaves", p -> new TintedParticleLeavesBlock(0.01F, p),
            BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_LEAVES));
    public static final Block EMERALD_SAPLING = block("emerald_sapling", p -> new StarSapling(grower("emeraldbloom"), p),
            BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_SAPLING));

    // Chapter V: the last tree, its heart, and the trophy for it
    public static final Block SUPERNOVA_LOG = block("supernova_log", RotatedPillarBlock::new,
            BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_LOG));
    public static final Block SUPERNOVA_LEAVES = block("supernova_leaves",
            p -> new UntintedParticleLeavesBlock(0.02F, ParticleTypes.CHERRY_LEAVES, AmbientLeavesBlockSoundPlayer.noAmbientSound(), p),
            BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_LEAVES).lightLevel(state -> 7));
    public static final Block SUPERNOVA_SAPLING = block("supernova_sapling", p -> new SupernovaSapling(grower("supernova"), p),
            BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_SAPLING).lightLevel(state -> 9), new Item.Properties().rarity(Rarity.RARE));
    public static final Block SUPERNOVA_HEART = block("supernova_heart", SupernovaHeartBlock::new, BlockBehaviour.Properties.of()
            .strength(1.0F, 1200.0F).sound(SoundType.AMETHYST).lightLevel(state -> 15), new Item.Properties().rarity(Rarity.RARE));
    public static final Block SUPERNOVA_TROPHY = block("supernova_trophy", TrophyBlock::new, BlockBehaviour.Properties.of()
            .strength(1.5F, 1200.0F).sound(SoundType.METAL).noOcclusion().lightLevel(state -> 10),
            new Item.Properties().rarity(Rarity.EPIC));

    // The other chapters' trophies, claimed on the Trophies map
    public static final Block DRIFTWOOD_TROPHY = trophy("driftwood_trophy");
    public static final Block EMBER_TROPHY = trophy("ember_trophy");
    public static final Block CURRENT_TROPHY = trophy("current_trophy");
    public static final Block VOID_TROPHY = trophy("void_trophy");

    // Chapter III: the sieve that runs on Nexus Energy
    public static final Block AUTO_SIEVE = block("auto_sieve", AutoSieveBlock::new,
            BlockBehaviour.Properties.of().strength(2.0F).sound(SoundType.METAL).noOcclusion());
    public static final BlockEntityType<AutoSieveBlockEntity> AUTO_SIEVE_ENTITY = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
            StarseedSkies.id("auto_sieve"), FabricBlockEntityTypeBuilder.create(AutoSieveBlockEntity::new, AUTO_SIEVE).build());
    public static final MenuType<AutoSieveMenu> AUTO_SIEVE_MENU = Registry.register(BuiltInRegistries.MENU,
            StarseedSkies.id("auto_sieve"), new MenuType<>(AutoSieveMenu::new, FeatureFlags.VANILLA_SET));

    /** Opens chapter II. The Gate hands it out, and hands out another if it is lost. */
    public static final Item EMBER_RELIC = item("ember_relic", Item::new, new Item.Properties().stacksTo(1).fireResistant());

    /** Opens chapter III. The Ember Gate hands it out. */
    public static final Item CURRENT_RELIC = item("current_relic", Item::new, new Item.Properties().stacksTo(1).fireResistant());

    /** Opens chapter IV. The Current Gate hands it out. */
    public static final Item VOID_RELIC = item("void_relic", Item::new, new Item.Properties().stacksTo(1).fireResistant());

    /** Opens chapter V. The Void Gate hands it out. */
    public static final Item NOVA_RELIC = item("nova_relic", Item::new, new Item.Properties().stacksTo(1).fireResistant());

    // The boss: the altar and pedestals that call the star titan, its arena and its trophy
    public static final Block ALTAR = block("altar", AltarBlock::new, shrine(7), new Item.Properties().rarity(Rarity.RARE));
    public static final Block PEDESTAL = block("pedestal", PedestalBlock::new, shrine(4));
    public static final BlockEntityType<OfferingBlockEntity> OFFERING_ENTITY = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
            StarseedSkies.id("offering"), FabricBlockEntityTypeBuilder.create(OfferingBlockEntity::new, ALTAR, PEDESTAL).build());
    public static final Block ARENA_ROCK = block("arena_rock", Block::new, arena(SoundType.DEEPSLATE, 0));
    public static final Block ARENA_WALL = block("arena_wall", Block::new, arena(SoundType.DEEPSLATE, 4));
    public static final Block ARENA_RING = block("arena_ring", Block::new, arena(SoundType.DEEPSLATE, 9));
    public static final Block ARENA_CRYSTAL = block("arena_crystal", Block::new, arena(SoundType.AMETHYST, 15));
    public static final Block TITAN_TROPHY = block("titan_trophy", TrophyBlock::new, BlockBehaviour.Properties.of()
            .strength(1.5F, 1200.0F).sound(SoundType.METAL).noOcclusion().lightLevel(state -> 10),
            new Item.Properties().rarity(Rarity.EPIC));

    /** A star for each chapter, in the order of the chart: the altar asks for all five and uses none of them up. */
    public static final List<Item> CHAPTER_STARS = Offerings.STARS.stream()
            .map(id -> item(id.substring(id.indexOf(':') + 1), Item::new,
                    new Item.Properties().stacksTo(1).fireResistant().rarity(Rarity.RARE)))
            .toList();

    public static final EntityType<TitanEntity> TITAN = entity("star_titan",
            EntityType.Builder.<TitanEntity>of(TitanEntity::new, MobCategory.MONSTER).sized(3.2F, 5.6F).eyeHeight(5.0F).fireImmune()
                    .clientTrackingRange(10).noLootTable().notInPeaceful());
    public static final EntityType<TitanBoulder> BOULDER = entity("titan_boulder",
            EntityType.Builder.<TitanBoulder>of(TitanBoulder::new, MobCategory.MISC).sized(1.2F, 1.2F).clientTrackingRange(8)
                    .updateInterval(1).noLootTable().noSummon());

    public static final Item STARDUST = item("stardust", Item::new, new Item.Properties());
    public static final Item PEBBLE = item("pebble", Item::new, new Item.Properties());
    public static final Item STRING_MESH = item("string_mesh", Item::new, new Item.Properties());
    public static final Item FLINT_MESH = item("flint_mesh", Item::new, new Item.Properties());
    public static final Item IRON_MESH = item("iron_mesh", Item::new, new Item.Properties());
    public static final Item DIAMOND_MESH = item("diamond_mesh", Item::new, new Item.Properties());
    public static final Item STAR_CHART = item("star_chart", StarChartItem::new, new Item.Properties().stacksTo(1));

    public static final Item WOODEN_CROOK = item("wooden_crook", Item::new, crook(ToolMaterial.WOOD));
    public static final Item STONE_CROOK = item("stone_crook", Item::new, crook(ToolMaterial.STONE));
    public static final Item WOODEN_HAMMER = item("wooden_hammer", Item::new,
            new Item.Properties().pickaxe(ToolMaterial.WOOD, 1.0F, -3.0F));
    public static final Item STONE_HAMMER = item("stone_hammer", Item::new,
            new Item.Properties().pickaxe(ToolMaterial.STONE, 1.0F, -3.0F));

    private static Item.Properties crook(ToolMaterial material) {
        return new Item.Properties().tool(material, BlockTags.LEAVES, 0.0F, -3.0F, 0.0F);
    }

    private static Item.Properties fuel(ResourceKey<ContextIntProvider> time) {
        return new Item.Properties().cookingFuel(time);
    }

    /** A piece of the wood set that burns as long as a plank block does. */
    private static Block wooden(String name, Function<BlockBehaviour.Properties, Block> factory, Block oak) {
        return block(name, factory, BlockBehaviour.Properties.ofFullCopy(oak), fuel(ContextIntProviders.COOKING_TIME_WOOD_BLOCKS));
    }

    /** A sign on a wall drops what the standing one drops and goes by its name. */
    private static BlockBehaviour.Properties onWall(Block oak, Block standing) {
        return BlockBehaviour.Properties.ofFullCopy(oak).overrideLootTable(standing.getLootTable())
                .overrideDescription(standing.getDescriptionId());
    }

    private static <T extends net.minecraft.world.entity.Entity> EntityType.Builder<T> boat(EntityType.EntityFactory<T> make) {
        return EntityType.Builder.of(make, MobCategory.MISC).noLootTable().sized(1.375F, 0.5625F).eyeHeight(0.5625F)
                .clientTrackingRange(10);
    }

    /** What fire and hoppers do not learn from a block's own settings. */
    private static void registerWood() {
        BlockEntityTypes.SIGN.addValidBlock(STAR_SIGN);
        BlockEntityTypes.SIGN.addValidBlock(STAR_WALL_SIGN);
        BlockEntityTypes.HANGING_SIGN.addValidBlock(STAR_HANGING_SIGN);
        BlockEntityTypes.HANGING_SIGN.addValidBlock(STAR_WALL_HANGING_SIGN);
        BlockEntityTypes.SHELF.addValidBlock(STAR_SHELF);
        BlockTransformerHelper.registerStripping(STAR_LOG, STRIPPED_STAR_LOG);
        BlockTransformerHelper.registerStripping(STAR_WOOD, STRIPPED_STAR_WOOD);
        FlammableBlockRegistry fire = FlammableBlockRegistry.getDefaultInstance();
        for (Block log : List.of(STAR_LOG, STRIPPED_STAR_LOG, STAR_WOOD, STRIPPED_STAR_WOOD)) fire.add(log, 5, 5);
        for (Block boards : List.of(STAR_PLANKS, STAR_STAIRS, STAR_SLAB, STAR_FENCE, STAR_FENCE_GATE)) fire.add(boards, 5, 20);
        fire.add(STAR_SHELF, 30, 20);
        DispenserBlock.registerBehavior(STAR_BOAT, new BoatDispenseItemBehavior(STAR_BOAT_ENTITY));
        DispenserBlock.registerBehavior(STAR_CHEST_BOAT, new BoatDispenseItemBehavior(STAR_CHEST_BOAT_ENTITY));
    }

    private static BlockBehaviour.Properties shrine(int light) {
        return BlockBehaviour.Properties.of().strength(3.5F, 1200.0F).sound(SoundType.DEEPSLATE).requiresCorrectToolForDrops()
                .noOcclusion().lightLevel(state -> light);
    }

    /** The arena's blocks cannot be broken or carried off. */
    private static BlockBehaviour.Properties arena(SoundType sound, int light) {
        return BlockBehaviour.Properties.of().strength(-1.0F, 3600000.0F).noLootTable().sound(sound).lightLevel(state -> light);
    }

    private static <T extends net.minecraft.world.entity.Entity> EntityType<T> entity(String name, EntityType.Builder<T> builder) {
        ResourceKey<EntityType<?>> key = ResourceKey.create(Registries.ENTITY_TYPE, StarseedSkies.id(name));
        return Registry.register(BuiltInRegistries.ENTITY_TYPE, key, builder.build(key));
    }

    private static Block trophy(String name) {
        return block(name, TrophyBlock::new, BlockBehaviour.Properties.of().strength(1.5F, 1200.0F).sound(SoundType.METAL)
                .noOcclusion().lightLevel(state -> 7), new Item.Properties().rarity(Rarity.RARE));
    }

    private static TreeGrower grower(String tree) {
        return grower(tree, null);
    }

    private static TreeGrower grower(String tree, String byFlowers) {
        ResourceKey<Feature> feature = ResourceKey.create(Registries.FEATURE, StarseedSkies.id(tree));
        // Trees, two-by-two trees (none), trees near flowers, and the shortest tree
        return new TreeGrower(StarseedSkies.MOD_ID + ":" + tree, WeightedList.of(feature), WeightedList.of(),
                byFlowers == null ? WeightedList.of()
                        : WeightedList.of(ResourceKey.create(Registries.FEATURE, StarseedSkies.id(byFlowers))),
                feature);
    }

    private static Block block(String name, Function<BlockBehaviour.Properties, Block> factory, BlockBehaviour.Properties properties) {
        return block(name, factory, properties, new Item.Properties());
    }

    private static Block block(String name, Function<BlockBehaviour.Properties, Block> factory, BlockBehaviour.Properties properties,
            Item.Properties itemProperties) {
        Block block = bare(name, factory, properties);
        item(name, p -> new BlockItem(block, p), itemProperties.useBlockDescriptionPrefix());
        return block;
    }

    /** A block with no item of its own name: a door's and a sign's are of other kinds. */
    private static Block bare(String name, Function<BlockBehaviour.Properties, Block> factory, BlockBehaviour.Properties properties) {
        ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK, StarseedSkies.id(name));
        return Registry.register(BuiltInRegistries.BLOCK, key, factory.apply(properties.setId(key)));
    }

    private static Item item(String name, Function<Item.Properties, Item> factory, Item.Properties properties) {
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, StarseedSkies.id(name));
        Item item = Registry.register(BuiltInRegistries.ITEM, key, factory.apply(properties.setId(key)));
        ITEMS.add(item);
        return item;
    }

    public static List<Item> items() {
        return List.copyOf(ITEMS);
    }

    public static void register() {
        NexusEnergy.SIDED.registerForBlockEntity((sieve, side) -> sieve.energy(), AUTO_SIEVE_ENTITY);
        registerWood();
        FabricDefaultAttributeRegistry.register(TITAN, TitanEntity.attributes());
        Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, StarseedSkies.id("main"),
                CreativeModeTab.builder(CreativeModeTab.Row.TOP, 0)
                        .title(Component.translatable("itemGroup.starseed_skies"))
                        .icon(() -> new ItemStack(STAR_SAPLING))
                        .displayItems((parameters, output) -> ITEMS.forEach(output::accept))
                        .build());
    }

    private ModContent() {}
}
