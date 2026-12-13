package net.starseed;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.random.WeightedList;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ToolMaterial;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SaplingBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.TintedParticleLeavesBlock;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.grower.TreeGrower;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.nexium.energy.NexusEnergy;
import net.starseed.machine.AutoSieveBlock;
import net.starseed.machine.AutoSieveBlockEntity;
import net.starseed.machine.AutoSieveMenu;
import net.starseed.quest.StarChartItem;
import net.starseed.resource.CrucibleBlock;
import net.starseed.resource.DewBarrelBlock;
import net.starseed.resource.SieveBlock;

/** Every block and item of the mod. */
public final class ModContent {
    private static final List<Item> ITEMS = new ArrayList<>();

    public static final Block STAR_LOG = block("star_log", RotatedPillarBlock::new,
            BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_LOG));
    public static final Block STAR_LEAVES = block("star_leaves", p -> new TintedParticleLeavesBlock(0.01F, p),
            BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_LEAVES));
    public static final Block STAR_SAPLING = block("star_sapling", p -> new Sapling(grower("starwood"), p),
            BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_SAPLING));
    public static final Block STONE_LEAVES = block("stone_leaves", p -> new TintedParticleLeavesBlock(0.01F, p),
            BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_LEAVES));
    public static final Block STONE_SAPLING = block("stone_sapling", p -> new Sapling(grower("stonebloom"), p),
            BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_SAPLING));
    public static final Block SIEVE = block("sieve", SieveBlock::new,
            BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_PLANKS).noOcclusion());

    // Chapter II: the metal trees, and the two blocks that make water and lava
    public static final Block IRON_LEAVES = block("iron_leaves", p -> new TintedParticleLeavesBlock(0.01F, p),
            BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_LEAVES));
    public static final Block IRON_SAPLING = block("iron_sapling", p -> new Sapling(grower("ironbloom"), p),
            BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_SAPLING));
    public static final Block COPPER_LEAVES = block("copper_leaves", p -> new TintedParticleLeavesBlock(0.01F, p),
            BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_LEAVES));
    public static final Block COPPER_SAPLING = block("copper_sapling", p -> new Sapling(grower("copperbloom"), p),
            BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_SAPLING));
    public static final Block GOLD_LEAVES = block("gold_leaves", p -> new TintedParticleLeavesBlock(0.01F, p),
            BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_LEAVES));
    public static final Block GOLD_SAPLING = block("gold_sapling", p -> new Sapling(grower("goldbloom"), p),
            BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_SAPLING));
    public static final Block DEW_BARREL = block("dew_barrel", DewBarrelBlock::new,
            BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_PLANKS).noOcclusion());
    public static final Block CRUCIBLE = block("crucible", CrucibleBlock::new, BlockBehaviour.Properties.of().strength(2.0F)
            .sound(SoundType.STONE).noOcclusion().lightLevel(state -> state.getValue(CrucibleBlock.LAVA) ? 12 : 0));

    // Chapter IV: the gem trees
    public static final Block DIAMOND_LEAVES = block("diamond_leaves", p -> new TintedParticleLeavesBlock(0.01F, p),
            BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_LEAVES));
    public static final Block DIAMOND_SAPLING = block("diamond_sapling", p -> new Sapling(grower("diamondbloom"), p),
            BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_SAPLING));
    public static final Block EMERALD_LEAVES = block("emerald_leaves", p -> new TintedParticleLeavesBlock(0.01F, p),
            BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_LEAVES));
    public static final Block EMERALD_SAPLING = block("emerald_sapling", p -> new Sapling(grower("emeraldbloom"), p),
            BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_SAPLING));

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

    /** For chapter V. The Void Gate hands it out. */
    public static final Item NOVA_RELIC = item("nova_relic", Item::new, new Item.Properties().stacksTo(1).fireResistant());

    public static final Item STARDUST = item("stardust", Item::new, new Item.Properties());
    public static final Item PEBBLE = item("pebble", Item::new, new Item.Properties());
    public static final Item STRING_MESH = item("string_mesh", Item::new, new Item.Properties());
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

    /** SaplingBlock's constructor is protected. */
    private static final class Sapling extends SaplingBlock {
        Sapling(TreeGrower grower, Properties properties) {
            super(grower, properties);
        }
    }

    private static TreeGrower grower(String tree) {
        ResourceKey<Feature> feature = ResourceKey.create(Registries.FEATURE, StarseedSkies.id(tree));
        // Trees, two-by-two trees (none), trees near flowers (none), and the shortest tree
        return new TreeGrower(StarseedSkies.MOD_ID + ":" + tree,
                WeightedList.of(feature), WeightedList.of(), WeightedList.of(), feature);
    }

    private static Block block(String name, Function<BlockBehaviour.Properties, Block> factory, BlockBehaviour.Properties properties) {
        ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK, StarseedSkies.id(name));
        Block block = Registry.register(BuiltInRegistries.BLOCK, key, factory.apply(properties.setId(key)));
        item(name, p -> new BlockItem(block, p), new Item.Properties().useBlockDescriptionPrefix());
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
        Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, StarseedSkies.id("main"),
                CreativeModeTab.builder(CreativeModeTab.Row.TOP, 0)
                        .title(Component.translatable("itemGroup.starseed_skies"))
                        .icon(() -> new ItemStack(STAR_SAPLING))
                        .displayItems((parameters, output) -> ITEMS.forEach(output::accept))
                        .build());
    }

    private ModContent() {}
}
