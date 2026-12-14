package net.starseed;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;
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
            BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_LOG));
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
        ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK, StarseedSkies.id(name));
        Block block = Registry.register(BuiltInRegistries.BLOCK, key, factory.apply(properties.setId(key)));
        item(name, p -> new BlockItem(block, p), itemProperties.useBlockDescriptionPrefix());
        return block;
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
