package rearth.oritech.fabric;

import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.fabricmc.fabric.api.transfer.v1.item.ContainerStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import team.reborn.energy.api.EnergyStorage;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.PressurePlateBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.AmethystClusterBlock;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.block.entity.BlockEntityType;

import java.util.List;
import java.util.function.Function;

public final class OritechFabricContent {
    private OritechFabricContent() {}

    public static final DataComponentType<GlobalPos> TARGET_GLOBAL_POSITION = Registry.register(
            BuiltInRegistries.DATA_COMPONENT_TYPE, OritechFabric.id("target_global_position"),
            DataComponentType.<GlobalPos>builder()
                    .persistent(GlobalPos.CODEC)
                    .networkSynchronized(GlobalPos.STREAM_CODEC)
                    .build());

    public static final SoundEvent WRENCH_TURN_SOUND = Registry.register(
            BuiltInRegistries.SOUND_EVENT, OritechFabric.id("wrench_turn"),
            SoundEvent.createVariableRangeEvent(OritechFabric.id("wrench_turn")));

    private static ResourceKey<Block> blockKey(String path) {
        return ResourceKey.create(Registries.BLOCK, OritechFabric.id(path));
    }

    private static ResourceKey<Item> itemKey(String path) {
        return ResourceKey.create(Registries.ITEM, OritechFabric.id(path));
    }

    private static BlockBehaviour.Properties blockProperties(
            String path, BlockBehaviour.Properties properties) {
        return properties.setId(blockKey(path));
    }

    private static Item.Properties itemProperties(String path, Item.Properties properties) {
        return properties.setId(itemKey(path));
    }

    private static <T extends Block> T registerBlock(
            String path, Function<BlockBehaviour.Properties, T> factory,
            BlockBehaviour.Properties properties) {
        ResourceKey<Block> key = blockKey(path);
        T block = factory.apply(properties.setId(key));
        return Registry.register(BuiltInRegistries.BLOCK, key, block);
    }

    private static <T extends Item> T registerItem(
            String path, Function<Item.Properties, T> factory, Item.Properties properties) {
        ResourceKey<Item> key = itemKey(path);
        T item = factory.apply(properties.setId(key));
        return Registry.register(BuiltInRegistries.ITEM, key, item);
    }

    private static final List<String> MATERIAL_ITEMS = List.of(
            "nickel_ingot",
            "raw_nickel",
            "nickel_clump",
            "small_nickel_clump",
            "nickel_dust",
            "small_nickel_dust",
            "nickel_gem",
            "nickel_nugget",
            "platinum_ingot",
            "raw_platinum",
            "platinum_clump",
            "small_platinum_clump",
            "platinum_dust",
            "small_platinum_dust",
            "platinum_gem",
            "platinum_nugget",
            "iron_clump",
            "small_iron_clump",
            "iron_dust",
            "small_iron_dust",
            "iron_gem",
            "copper_clump",
            "small_copper_clump",
            "copper_dust",
            "small_copper_dust",
            "copper_gem",
            "gold_clump",
            "small_gold_clump",
            "gold_dust",
            "small_gold_dust",
            "gold_gem",
            "adamant_ingot",
            "adamant_dust",
            "biosteel_ingot",
            "biosteel_dust",
            "duratium_ingot",
            "duratium_dust",
            "electrum_ingot",
            "electrum_dust",
            "energite_ingot",
            "energite_dust",
            "steel_ingot",
            "steel_dust",
            "coal_dust",
            "carbon_fibre_strands",
            "enderic_compound",
            "magnetic_coil",
            "clay_catalyst_beads",
            "motor",
            "basic_battery",
            "raw_silicon",
            "silicon",
            "raw_biopolymer",
            "polymer_resin",
            "plastic_sheet",
            "processing_unit",
            "reinforced_carbon_sheet",
            "ion_thruster",
            "advanced_computing_engine",
            "silicon_wafer",
            "enderic_lens",
            "flux_gate",
            "advanced_battery",
            "heisenberg_compensator",
            "packed_wheat",
            "quartz_dust",
            "biomass",
            "fluxite",
            "solid_biofuel",
            "raw_uranium",
            "uranium_gem",
            "small_uranium_dust",
            "uranium_dust",
            "small_plutonium_dust",
            "plutonium_dust"
    );

    public static final TagKey<Block> CUTTER_LOGS_TAG = TagKey.create(
            Registries.BLOCK, OritechFabric.id("mineable/cutter_logs"));
    public static final TagKey<Block> CUTTER_LEAVES_TAG = TagKey.create(
            Registries.BLOCK, OritechFabric.id("mineable/cutter_leaves"));

    // Original source-fluid blocks used by oil-spring worldgen and fluid datapacks.
    public static final Block STILL_OIL_BLOCK = OritechFabricFluids.block("oil");
    public static final Block STILL_FUEL_BLOCK = OritechFabricFluids.block("fuel");

    private static Block registerResourceNodeBlock(String path) {
        return registerBlock(path, Block::new, BlockBehaviour.Properties.ofFullCopy(Blocks.BEDROCK));
    }

    public static final Block REDSTONE_RESOURCE_NODE_BLOCK = registerResourceNodeBlock("redstone_resource_node");
    public static final Block LAPIS_RESOURCE_NODE_BLOCK = registerResourceNodeBlock("resource_node_lapis");
    public static final Block IRON_RESOURCE_NODE_BLOCK = registerResourceNodeBlock("iron_resource_node");
    public static final Block COAL_RESOURCE_NODE_BLOCK = registerResourceNodeBlock("coal_resource_node");
    public static final Block GOLD_RESOURCE_NODE_BLOCK = registerResourceNodeBlock("gold_resource_node");
    public static final Block EMERALD_RESOURCE_NODE_BLOCK = registerResourceNodeBlock("emerald_resource_node");
    public static final Block DIAMOND_RESOURCE_NODE_BLOCK = registerResourceNodeBlock("diamond_resource_node");
    public static final Block COPPER_RESOURCE_NODE_BLOCK = registerResourceNodeBlock("copper_resource_node");
    public static final Block NICKEL_RESOURCE_NODE_BLOCK = registerResourceNodeBlock("nickel_resource_node");
    public static final Block PLATINUM_RESOURCE_NODE_BLOCK = registerResourceNodeBlock("platinum_resource_node");
    public static final Block URANIUM_RESOURCE_NODE_BLOCK = registerResourceNodeBlock("uranium_resource_node");

    // Compat nodes are registered too because the shared resource_nodes tag lists them.
    public static final Block ALUMINUM_RESOURCE_NODE_BLOCK = registerResourceNodeBlock("aluminum_resource_node");
    public static final Block LEAD_RESOURCE_NODE_BLOCK = registerResourceNodeBlock("lead_resource_node");
    public static final Block OSMIUM_RESOURCE_NODE_BLOCK = registerResourceNodeBlock("osmium_resource_node");
    public static final Block SILVER_RESOURCE_NODE_BLOCK = registerResourceNodeBlock("silver_resource_node");
    public static final Block TIN_RESOURCE_NODE_BLOCK = registerResourceNodeBlock("tin_resource_node");
    public static final Block ZINC_RESOURCE_NODE_BLOCK = registerResourceNodeBlock("zinc_resource_node");
    public static final Block IRIDIUM_RESOURCE_NODE_BLOCK = registerResourceNodeBlock("iridium_resource_node");
    public static final Block TUNGSTEN_RESOURCE_NODE_BLOCK = registerResourceNodeBlock("tungsten_resource_node");
    public static final Block TITANIUM_RESOURCE_NODE_BLOCK = registerResourceNodeBlock("titanium_resource_node");

    public static final Block URANITE_CRYSTAL_BLOCK = registerBlock("uranite_crystal",
            properties -> new AmethystClusterBlock(11, 6, properties.lightLevel(state -> 5)),
            BlockBehaviour.Properties.ofFullCopy(Blocks.AMETHYST_CLUSTER));

    // Oritech's original natural ore blocks. Their existing blockstates,
    // models and loot tables are kept in the shared resource tree.
    public static final Block NICKEL_ORE_BLOCK = registerBlock("nickel_ore", Block::new, BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_ORE));
    public static final Block DEEPSLATE_NICKEL_ORE_BLOCK = registerBlock("deepslate_nickel_ore", Block::new, BlockBehaviour.Properties.ofFullCopy(Blocks.DEEPSLATE_IRON_ORE));
    public static final Block DEEPSLATE_PLATINUM_ORE_BLOCK = registerBlock("deepslate_platinum_ore", Block::new, BlockBehaviour.Properties.ofFullCopy(Blocks.DEEPSLATE_DIAMOND_ORE));
    public static final Block ENDSTONE_PLATINUM_ORE_BLOCK = registerBlock("endstone_platinum_ore", Block::new, BlockBehaviour.Properties.ofFullCopy(Blocks.DIAMOND_ORE));
    public static final Block DEEPSLATE_URANIUM_ORE_BLOCK = registerBlock("deepslate_uranium_ore", Block::new, BlockBehaviour.Properties.ofFullCopy(Blocks.DEEPSLATE_DIAMOND_ORE));

    // Original decorative base plating blocks. Slabs, stairs and pressure plates
    // remain unregistered until their own complete resource/test pass.
    public static final Block COPPER_REINFORCED_PLATING_BLOCK = registerBlock(
            "copper_reinforced_plating", Block::new, BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_BLOCK));
    public static final Block IRON_PLATING_BLOCK = registerBlock(
            "iron_plating", Block::new, BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_BLOCK));
    public static final Block CARBON_PLATING_BLOCK = registerBlock(
            "carbon_plating", Block::new, BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_BLOCK));
    public static final Block NICKEL_PLATING_BLOCK = registerBlock(
            "nickel_plating", Block::new, BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_BLOCK));

    public static final Block COPPER_REINFORCED_PLATING_SLAB_BLOCK = registerBlock(
            "copper_reinforced_plating_slab", SlabBlock::new,
            BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_BLOCK));
    public static final Block COPPER_REINFORCED_PLATING_STAIRS_BLOCK = registerBlock(
            "copper_reinforced_plating_stairs",
            properties -> new StairBlock(COPPER_REINFORCED_PLATING_BLOCK.defaultBlockState(), properties),
            BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_BLOCK));
    public static final Block COPPER_REINFORCED_PLATING_PRESSURE_PLATE_BLOCK = registerBlock(
            "copper_reinforced_plating_pressure_plate",
            properties -> new PressurePlateBlock(BlockSetType.IRON, properties),
            BlockBehaviour.Properties.ofFullCopy(Blocks.STONE_BUTTON));

    public static final Block IRON_PLATING_SLAB_BLOCK = registerBlock(
            "iron_plating_slab", SlabBlock::new,
            BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_BLOCK));
    public static final Block IRON_PLATING_STAIRS_BLOCK = registerBlock(
            "iron_plating_stairs",
            properties -> new StairBlock(IRON_PLATING_BLOCK.defaultBlockState(), properties),
            BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_BLOCK));
    public static final Block IRON_PLATING_PRESSURE_PLATE_BLOCK = registerBlock(
            "iron_plating_pressure_plate",
            properties -> new PressurePlateBlock(BlockSetType.IRON, properties),
            BlockBehaviour.Properties.ofFullCopy(Blocks.STONE_BUTTON));

    public static final Block CARBON_PLATING_SLAB_BLOCK = registerBlock(
            "carbon_plating_slab", SlabBlock::new,
            BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_BLOCK));
    public static final Block CARBON_PLATING_STAIRS_BLOCK = registerBlock(
            "carbon_plating_stairs",
            properties -> new StairBlock(CARBON_PLATING_BLOCK.defaultBlockState(), properties),
            BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_BLOCK));
    public static final Block CARBON_PLATING_PRESSURE_PLATE_BLOCK = registerBlock(
            "carbon_plating_pressure_plate",
            properties -> new PressurePlateBlock(BlockSetType.IRON, properties),
            BlockBehaviour.Properties.ofFullCopy(Blocks.STONE_BUTTON));

    public static final Block NICKEL_PLATING_SLAB_BLOCK = registerBlock(
            "nickel_plating_slab", SlabBlock::new,
            BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_BLOCK));
    public static final Block NICKEL_PLATING_STAIRS_BLOCK = registerBlock(
            "nickel_plating_stairs",
            properties -> new StairBlock(NICKEL_PLATING_BLOCK.defaultBlockState(), properties),
            BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_BLOCK));
    public static final Block NICKEL_PLATING_PRESSURE_PLATE_BLOCK = registerBlock(
            "nickel_plating_pressure_plate",
            properties -> new PressurePlateBlock(BlockSetType.IRON, properties),
            BlockBehaviour.Properties.ofFullCopy(Blocks.STONE_BUTTON));

    public static final Block INDUSTRIAL_LIGHT_BLOCK = registerBlock(
            "industrial_light", properties -> new FabricWallMountedLightBlock(properties, 2),
            BlockBehaviour.Properties.ofFullCopy(Blocks.GLOWSTONE).noOcclusion());
    public static final Block INDUSTRIAL_LIGHT_HANGING_BLOCK = registerBlock(
            "industrial_light_hanging", properties -> new FabricWallMountedLightBlock(properties, 12),
            BlockBehaviour.Properties.ofFullCopy(Blocks.GLOWSTONE).noOcclusion());
    public static final Block INDUSTRIAL_BUTTON_BLOCK = registerBlock(
            "industrial_button", properties -> new FabricIndustrialButtonBlock(BlockSetType.IRON, 80, properties),
            BlockBehaviour.Properties.ofFullCopy(Blocks.STONE_BUTTON));
    public static final Block INDUSTRIAL_LEVER_BLOCK = registerBlock(
            "industrial_lever", FabricIndustrialLeverBlock::new,
            BlockBehaviour.Properties.ofFullCopy(Blocks.STONE_BUTTON));

    // Original decorative glass ingredient used by industrial_paint.
    public static final Block INDUSTRIAL_GLASS_BLOCK = registerBlock(
            "industrial_glass", Block::new,
            BlockBehaviour.Properties.ofFullCopy(Blocks.GLASS)
                    .requiresCorrectToolForDrops().strength(7.0F, 8.0F).noOcclusion());

    public static final Block PULVERIZER_BLOCK = registerBlock(
            "pulverizer", PulverizerBlock::new, BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_BLOCK).noOcclusion());

    public static final Block BASIC_GENERATOR_BLOCK = registerBlock(
            "basic_generator", BasicGeneratorBlock::new, BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_BLOCK).noOcclusion());

    public static final Block BIG_SOLAR_PANEL_BLOCK = registerBlock(
            "big_solar_panel", BigSolarPanelBlock::new, BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_BLOCK).noOcclusion());

    public static final Block ENERGY_PIPE_BLOCK = registerBlock(
            "energy_pipe", EnergyPipeBlock::new, BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_BARS).strength(1.0f, 2.0f).noOcclusion());
    public static final Block ENERGY_PIPE_CONNECTION_BLOCK = registerBlock(
            "energy_pipe_connection", EnergyPipeConnectionBlock::new,
            BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_BARS).strength(1.0f, 2.0f).noOcclusion());
    public static final Block ENERGY_PIPE_DUCT_BLOCK = registerBlock(
            "energy_pipe_duct", EnergyPipeDuctBlock::new,
            BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_BLOCK));
    public static final Block SUPERCONDUCTOR_BLOCK = registerBlock(
            "superconductor", SuperConductorBlock::new,
            BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_BARS).strength(1.0f, 2.0f).noOcclusion());
    public static final Block SUPERCONDUCTOR_CONNECTION_BLOCK = registerBlock(
            "superconductor_connection", SuperConductorConnectionBlock::new,
            BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_BARS).strength(1.0f, 2.0f).noOcclusion());
    public static final Block SUPERCONDUCTOR_DUCT_BLOCK = registerBlock(
            "superconductor_duct", SuperConductorDuctBlock::new,
            BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_BLOCK));

    public static final Block ITEM_FILTER_BLOCK = registerBlock(
            "item_filter", ItemFilterBlock::new,
            BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_BARS).strength(1.0f, 2.0f).noOcclusion());

    public static final Block SMART_SPLITTER_BLOCK = registerBlock(
            "smart_splitter", SmartSplitterBlock::new,
            BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_BLOCK).strength(1.0f, 2.0f));

    public static final Block ITEM_PIPE_BLOCK = registerBlock(
            "item_pipe", ItemPipeBlock::new, BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_BARS).strength(1.0f, 2.0f).noOcclusion());
    public static final Block FRAMED_ITEM_PIPE_BLOCK = registerBlock(
            "framed_item_pipe", ItemPipeBlock.FramedItemPipeBlock::new,
            BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_BARS).strength(1.0f, 2.0f).noOcclusion());
    public static final Block TRANSPARENT_ITEM_PIPE_BLOCK = registerBlock(
            "transparent_item_pipe", ItemPipeBlock.TransparentItemPipeBlock::new,
            BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_BARS).strength(1.0f, 2.0f).noOcclusion());

    public static final Block ITEM_PIPE_CONNECTION_BLOCK = registerBlock(
            "item_pipe_connection", ItemPipeConnectionBlock::new,
            BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_BARS).strength(1.0f, 2.0f).noOcclusion());
    public static final Block FRAMED_ITEM_PIPE_CONNECTION_BLOCK = registerBlock(
            "framed_item_pipe_connection", ItemPipeConnectionBlock.FramedItemPipeConnectionBlock::new,
            BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_BARS).strength(1.0f, 2.0f).noOcclusion());
    public static final Block TRANSPARENT_ITEM_PIPE_CONNECTION_BLOCK = registerBlock(
            "transparent_item_pipe_connection", ItemPipeConnectionBlock.TransparentItemPipeConnectionBlock::new,
            BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_BARS).strength(1.0f, 2.0f).noOcclusion());

    public static final Block ITEM_PIPE_DUCT_BLOCK = registerBlock(
            "item_pipe_duct", ItemPipeDuctBlock::new,
            BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_BLOCK));

    public static final Block PIPE_BOOSTER_BLOCK = registerBlock(
            "pipe_booster", PipeBoosterBlock::new,
            BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_BLOCK).noOcclusion());

    public static final Block FLUID_PIPE_BLOCK = registerBlock(
            "fluid_pipe", FluidPipeBlock::new, BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_BARS).strength(1.0f, 2.0f).noOcclusion());
    public static final Block FLUID_PIPE_CONNECTION_BLOCK = registerBlock(
            "fluid_pipe_connection", FluidPipeConnectionBlock::new,
            BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_BARS).strength(1.0f, 2.0f).noOcclusion());
    public static final Block FLUID_PIPE_DUCT_BLOCK = registerBlock(
            "fluid_pipe_duct", FluidPipeDuctBlock::new,
            BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_BLOCK));

    public static final Block PUMP_BLOCK = registerBlock(
            "pump", PumpBlock::new, BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_BLOCK).noOcclusion());

    public static final Block PUMP_TRUNK_BLOCK = registerBlock(
            "pump_trunk", Block::new, BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_CHAIN).noOcclusion());

    public static final Block POWERED_FURNACE_BLOCK = registerBlock(
            "powered_furnace", PoweredFurnaceBlock::new, BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_BLOCK).noOcclusion());

    public static final Block FOUNDRY_BLOCK = registerBlock(
            "foundry", FoundryBlock::new, BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_BLOCK).noOcclusion());

    public static final Block ASSEMBLER_BLOCK = registerBlock(
            "assembler", AssemblerBlock::new, BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_BLOCK).noOcclusion());

    public static final Block TREE_CUTTER_BLOCK = registerBlock(
            "tree_cutter", TreeCutterBlock::new, BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_BLOCK).noOcclusion());

    public static final Block CENTRIFUGE_BLOCK = registerBlock(
            "centrifuge", CentrifugeBlock::new, BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_BLOCK).noOcclusion());

    public static final Block BEDROCK_EXTRACTOR_BLOCK = registerBlock(
            "bedrock_extractor", BedrockExtractorBlock::new, BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_BLOCK).noOcclusion());

    public static final Block MACHINE_YIELD_ADDON_BLOCK = registerBlock(
            "machine_yield_addon", FabricMachineYieldAddonBlock::new, BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_BLOCK).noOcclusion());

    public static final Block MACHINE_CORE_BLOCK = registerBlock(
            "machine_core_1", FabricMachineCoreBlock::new, BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_BLOCK).noOcclusion());

    public static final Block ENERGY_TRANSMISSION_POLE_BLOCK = registerBlock(
            "energy_transmission_pole", EnergyTransmissionPoleBlock::new,
            BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_BLOCK).noOcclusion());

    public static final Block FRAGMENT_FORGE_BLOCK = registerBlock(
            "fragment_forge", FragmentForgeBlock::new, BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_BLOCK).noOcclusion());

    public static final Block REFINERY_BLOCK = registerBlock(
            "refinery", RefineryBlock::new, BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_BLOCK).noOcclusion());

    public static final Block REFINERY_CHAMBER_MODULE_BLOCK = registerBlock(
            "refinery_chamber_module", RefineryChamberModuleBlock::new, BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_BLOCK).noOcclusion());

    public static final BlockEntityType<PulverizerBlockEntity> PULVERIZER_TYPE = Registry.register(
            BuiltInRegistries.BLOCK_ENTITY_TYPE, OritechFabric.id("pulverizer"),
            FabricBlockEntityTypeBuilder.create(PulverizerBlockEntity::new, PULVERIZER_BLOCK).build());

    public static final BlockEntityType<BasicGeneratorBlockEntity> BASIC_GENERATOR_TYPE = Registry.register(
            BuiltInRegistries.BLOCK_ENTITY_TYPE, OritechFabric.id("basic_generator"),
            FabricBlockEntityTypeBuilder.create(BasicGeneratorBlockEntity::new, BASIC_GENERATOR_BLOCK).build());

    public static final BlockEntityType<BigSolarPanelBlockEntity> BIG_SOLAR_PANEL_TYPE = Registry.register(
            BuiltInRegistries.BLOCK_ENTITY_TYPE, OritechFabric.id("big_solar_panel"),
            FabricBlockEntityTypeBuilder.create(BigSolarPanelBlockEntity::new, BIG_SOLAR_PANEL_BLOCK).build());

    public static final BlockEntityType<EnergyPipeBlockEntity> ENERGY_PIPE_TYPE = Registry.register(
            BuiltInRegistries.BLOCK_ENTITY_TYPE, OritechFabric.id("energy_pipe"),
            FabricBlockEntityTypeBuilder.create(EnergyPipeBlockEntity::new,
                    ENERGY_PIPE_CONNECTION_BLOCK, SUPERCONDUCTOR_CONNECTION_BLOCK).build());

    public static final BlockEntityType<ItemPipeBlockEntity> ITEM_PIPE_TYPE = Registry.register(
            BuiltInRegistries.BLOCK_ENTITY_TYPE, OritechFabric.id("item_pipe"),
            FabricBlockEntityTypeBuilder.create(ItemPipeBlockEntity::new,
                    ITEM_PIPE_BLOCK, ITEM_PIPE_CONNECTION_BLOCK,
                    FRAMED_ITEM_PIPE_BLOCK, FRAMED_ITEM_PIPE_CONNECTION_BLOCK,
                    TRANSPARENT_ITEM_PIPE_BLOCK, TRANSPARENT_ITEM_PIPE_CONNECTION_BLOCK).build());

    public static final BlockEntityType<ItemFilterBlockEntity> ITEM_FILTER_TYPE = Registry.register(
            BuiltInRegistries.BLOCK_ENTITY_TYPE, OritechFabric.id("item_filter"),
            FabricBlockEntityTypeBuilder.create(ItemFilterBlockEntity::new, ITEM_FILTER_BLOCK).build());

    public static final BlockEntityType<SmartSplitterBlockEntity> SMART_SPLITTER_TYPE = Registry.register(
            BuiltInRegistries.BLOCK_ENTITY_TYPE, OritechFabric.id("smart_splitter"),
            FabricBlockEntityTypeBuilder.create(SmartSplitterBlockEntity::new, SMART_SPLITTER_BLOCK).build());

    public static final BlockEntityType<PipeBoosterBlockEntity> PIPE_BOOSTER_TYPE = Registry.register(
            BuiltInRegistries.BLOCK_ENTITY_TYPE, OritechFabric.id("pipe_booster"),
            FabricBlockEntityTypeBuilder.create(PipeBoosterBlockEntity::new, PIPE_BOOSTER_BLOCK).build());

    public static final BlockEntityType<FluidPipeBlockEntity> FLUID_PIPE_TYPE = Registry.register(
            BuiltInRegistries.BLOCK_ENTITY_TYPE, OritechFabric.id("fluid_pipe"),
            FabricBlockEntityTypeBuilder.create(
                    FluidPipeBlockEntity::new, FLUID_PIPE_BLOCK, FLUID_PIPE_CONNECTION_BLOCK).build());

    public static final BlockEntityType<PumpBlockEntity> PUMP_TYPE = Registry.register(
            BuiltInRegistries.BLOCK_ENTITY_TYPE, OritechFabric.id("pump"),
            FabricBlockEntityTypeBuilder.create(PumpBlockEntity::new, PUMP_BLOCK).build());

    public static final BlockEntityType<PoweredFurnaceBlockEntity> POWERED_FURNACE_TYPE = Registry.register(
            BuiltInRegistries.BLOCK_ENTITY_TYPE, OritechFabric.id("powered_furnace"),
            FabricBlockEntityTypeBuilder.create(PoweredFurnaceBlockEntity::new, POWERED_FURNACE_BLOCK).build());

    public static final BlockEntityType<FoundryBlockEntity> FOUNDRY_TYPE = Registry.register(
            BuiltInRegistries.BLOCK_ENTITY_TYPE, OritechFabric.id("foundry"),
            FabricBlockEntityTypeBuilder.create(FoundryBlockEntity::new, FOUNDRY_BLOCK).build());

    public static final BlockEntityType<AssemblerBlockEntity> ASSEMBLER_TYPE = Registry.register(
            BuiltInRegistries.BLOCK_ENTITY_TYPE, OritechFabric.id("assembler"),
            FabricBlockEntityTypeBuilder.create(AssemblerBlockEntity::new, ASSEMBLER_BLOCK).build());

    public static final BlockEntityType<TreeCutterBlockEntity> TREE_CUTTER_TYPE = Registry.register(
            BuiltInRegistries.BLOCK_ENTITY_TYPE, OritechFabric.id("tree_cutter"),
            FabricBlockEntityTypeBuilder.create(TreeCutterBlockEntity::new, TREE_CUTTER_BLOCK).build());

    public static final BlockEntityType<CentrifugeBlockEntity> CENTRIFUGE_TYPE = Registry.register(
            BuiltInRegistries.BLOCK_ENTITY_TYPE, OritechFabric.id("centrifuge"),
            FabricBlockEntityTypeBuilder.create(CentrifugeBlockEntity::new, CENTRIFUGE_BLOCK).build());

    public static final BlockEntityType<BedrockExtractorBlockEntity> BEDROCK_EXTRACTOR_TYPE = Registry.register(
            BuiltInRegistries.BLOCK_ENTITY_TYPE, OritechFabric.id("bedrock_extractor"),
            FabricBlockEntityTypeBuilder.create(BedrockExtractorBlockEntity::new, BEDROCK_EXTRACTOR_BLOCK).build());

    public static final BlockEntityType<FabricMachineYieldAddonBlockEntity> MACHINE_YIELD_ADDON_TYPE = Registry.register(
            BuiltInRegistries.BLOCK_ENTITY_TYPE, OritechFabric.id("addon"),
            FabricBlockEntityTypeBuilder.create(FabricMachineYieldAddonBlockEntity::new, MACHINE_YIELD_ADDON_BLOCK).build());

    public static final BlockEntityType<FabricMachineCoreBlockEntity> MACHINE_CORE_TYPE = Registry.register(
            BuiltInRegistries.BLOCK_ENTITY_TYPE, OritechFabric.id("machine_core"),
            FabricBlockEntityTypeBuilder.create(FabricMachineCoreBlockEntity::new, MACHINE_CORE_BLOCK).build());

    public static final BlockEntityType<EnergyTransmissionPoleBlockEntity> ENERGY_TRANSMISSION_POLE_TYPE = Registry.register(
            BuiltInRegistries.BLOCK_ENTITY_TYPE, OritechFabric.id("energy_transmission_pole"),
            FabricBlockEntityTypeBuilder.create(EnergyTransmissionPoleBlockEntity::new,
                    ENERGY_TRANSMISSION_POLE_BLOCK).build());

    public static final BlockEntityType<FragmentForgeBlockEntity> FRAGMENT_FORGE_TYPE = Registry.register(
            BuiltInRegistries.BLOCK_ENTITY_TYPE, OritechFabric.id("fragment_forge"),
            FabricBlockEntityTypeBuilder.create(FragmentForgeBlockEntity::new, FRAGMENT_FORGE_BLOCK).build());

    public static final BlockEntityType<RefineryBlockEntity> REFINERY_TYPE = Registry.register(
            BuiltInRegistries.BLOCK_ENTITY_TYPE, OritechFabric.id("refinery"),
            FabricBlockEntityTypeBuilder.create(RefineryBlockEntity::new, REFINERY_BLOCK).build());

    public static final BlockEntityType<RefineryChamberModuleBlockEntity> REFINERY_CHAMBER_MODULE_TYPE = Registry.register(
            BuiltInRegistries.BLOCK_ENTITY_TYPE, OritechFabric.id("refinery_chamber_module"),
            FabricBlockEntityTypeBuilder.create(RefineryChamberModuleBlockEntity::new, REFINERY_CHAMBER_MODULE_BLOCK).build());

    private static Item registerResourceNodeItem(String path, Block block) {
        return registerItem(path, properties -> new BlockItem(block, properties.useBlockDescriptionPrefix()),
                new Item.Properties());
    }
    public static final Item REDSTONE_RESOURCE_NODE_ITEM = registerResourceNodeItem("redstone_resource_node", REDSTONE_RESOURCE_NODE_BLOCK);
    public static final Item LAPIS_RESOURCE_NODE_ITEM = registerResourceNodeItem("resource_node_lapis", LAPIS_RESOURCE_NODE_BLOCK);
    public static final Item IRON_RESOURCE_NODE_ITEM = registerResourceNodeItem("iron_resource_node", IRON_RESOURCE_NODE_BLOCK);
    public static final Item COAL_RESOURCE_NODE_ITEM = registerResourceNodeItem("coal_resource_node", COAL_RESOURCE_NODE_BLOCK);
    public static final Item GOLD_RESOURCE_NODE_ITEM = registerResourceNodeItem("gold_resource_node", GOLD_RESOURCE_NODE_BLOCK);
    public static final Item EMERALD_RESOURCE_NODE_ITEM = registerResourceNodeItem("emerald_resource_node", EMERALD_RESOURCE_NODE_BLOCK);
    public static final Item DIAMOND_RESOURCE_NODE_ITEM = registerResourceNodeItem("diamond_resource_node", DIAMOND_RESOURCE_NODE_BLOCK);
    public static final Item COPPER_RESOURCE_NODE_ITEM = registerResourceNodeItem("copper_resource_node", COPPER_RESOURCE_NODE_BLOCK);
    public static final Item NICKEL_RESOURCE_NODE_ITEM = registerResourceNodeItem("nickel_resource_node", NICKEL_RESOURCE_NODE_BLOCK);
    public static final Item PLATINUM_RESOURCE_NODE_ITEM = registerResourceNodeItem("platinum_resource_node", PLATINUM_RESOURCE_NODE_BLOCK);
    public static final Item URANIUM_RESOURCE_NODE_ITEM = registerResourceNodeItem("uranium_resource_node", URANIUM_RESOURCE_NODE_BLOCK);
    public static final Item URANITE_CRYSTAL_ITEM = registerItem("uranite_crystal",
            properties -> new BlockItem(URANITE_CRYSTAL_BLOCK, properties.useBlockDescriptionPrefix()), new Item.Properties());

    public static final Item ALUMINUM_RESOURCE_NODE_ITEM = registerResourceNodeItem("aluminum_resource_node", ALUMINUM_RESOURCE_NODE_BLOCK);
    public static final Item LEAD_RESOURCE_NODE_ITEM = registerResourceNodeItem("lead_resource_node", LEAD_RESOURCE_NODE_BLOCK);
    public static final Item OSMIUM_RESOURCE_NODE_ITEM = registerResourceNodeItem("osmium_resource_node", OSMIUM_RESOURCE_NODE_BLOCK);
    public static final Item SILVER_RESOURCE_NODE_ITEM = registerResourceNodeItem("silver_resource_node", SILVER_RESOURCE_NODE_BLOCK);
    public static final Item TIN_RESOURCE_NODE_ITEM = registerResourceNodeItem("tin_resource_node", TIN_RESOURCE_NODE_BLOCK);
    public static final Item ZINC_RESOURCE_NODE_ITEM = registerResourceNodeItem("zinc_resource_node", ZINC_RESOURCE_NODE_BLOCK);
    public static final Item IRIDIUM_RESOURCE_NODE_ITEM = registerResourceNodeItem("iridium_resource_node", IRIDIUM_RESOURCE_NODE_BLOCK);
    public static final Item TUNGSTEN_RESOURCE_NODE_ITEM = registerResourceNodeItem("tungsten_resource_node", TUNGSTEN_RESOURCE_NODE_BLOCK);
    public static final Item TITANIUM_RESOURCE_NODE_ITEM = registerResourceNodeItem("titanium_resource_node", TITANIUM_RESOURCE_NODE_BLOCK);

    public static final Item NICKEL_ORE_ITEM = registerItem("nickel_ore",
            properties -> new BlockItem(NICKEL_ORE_BLOCK, properties.useBlockDescriptionPrefix()), new Item.Properties());
    public static final Item DEEPSLATE_NICKEL_ORE_ITEM = registerItem("deepslate_nickel_ore",
            properties -> new BlockItem(DEEPSLATE_NICKEL_ORE_BLOCK, properties.useBlockDescriptionPrefix()), new Item.Properties());
    public static final Item DEEPSLATE_PLATINUM_ORE_ITEM = registerItem("deepslate_platinum_ore",
            properties -> new BlockItem(DEEPSLATE_PLATINUM_ORE_BLOCK, properties.useBlockDescriptionPrefix()), new Item.Properties());
    public static final Item ENDSTONE_PLATINUM_ORE_ITEM = registerItem("endstone_platinum_ore",
            properties -> new BlockItem(ENDSTONE_PLATINUM_ORE_BLOCK, properties.useBlockDescriptionPrefix()), new Item.Properties());
    public static final Item DEEPSLATE_URANIUM_ORE_ITEM = registerItem("deepslate_uranium_ore",
            properties -> new BlockItem(DEEPSLATE_URANIUM_ORE_BLOCK, properties.useBlockDescriptionPrefix()), new Item.Properties());

    public static final Item INDUSTRIAL_LIGHT_ITEM = registerItem("industrial_light",
            properties -> new BlockItem(INDUSTRIAL_LIGHT_BLOCK, properties.useBlockDescriptionPrefix()), new Item.Properties());
    public static final Item INDUSTRIAL_LIGHT_HANGING_ITEM = registerItem("industrial_light_hanging",
            properties -> new BlockItem(INDUSTRIAL_LIGHT_HANGING_BLOCK, properties.useBlockDescriptionPrefix()), new Item.Properties());
    public static final Item INDUSTRIAL_BUTTON_ITEM = registerItem("industrial_button",
            properties -> new BlockItem(INDUSTRIAL_BUTTON_BLOCK, properties.useBlockDescriptionPrefix()), new Item.Properties());
    public static final Item INDUSTRIAL_LEVER_ITEM = registerItem("industrial_lever",
            properties -> new BlockItem(INDUSTRIAL_LEVER_BLOCK, properties.useBlockDescriptionPrefix()), new Item.Properties());
    public static final Item INDUSTRIAL_GLASS_ITEM = registerItem("industrial_glass",
            properties -> new BlockItem(INDUSTRIAL_GLASS_BLOCK, properties.useBlockDescriptionPrefix()),
            new Item.Properties());

    public static final Item COPPER_REINFORCED_PLATING_ITEM = registerItem("copper_reinforced_plating",
            properties -> new BlockItem(COPPER_REINFORCED_PLATING_BLOCK, properties.useBlockDescriptionPrefix()), new Item.Properties());
    public static final Item IRON_PLATING_ITEM = registerItem("iron_plating",
            properties -> new BlockItem(IRON_PLATING_BLOCK, properties.useBlockDescriptionPrefix()), new Item.Properties());
    public static final Item CARBON_PLATING_ITEM = registerItem("carbon_plating",
            properties -> new BlockItem(CARBON_PLATING_BLOCK, properties.useBlockDescriptionPrefix()), new Item.Properties());
    public static final Item NICKEL_PLATING_ITEM = registerItem("nickel_plating",
            properties -> new BlockItem(NICKEL_PLATING_BLOCK, properties.useBlockDescriptionPrefix()), new Item.Properties());

    public static final Item COPPER_REINFORCED_PLATING_SLAB_ITEM = registerItem("copper_reinforced_plating_slab",
            properties -> new BlockItem(COPPER_REINFORCED_PLATING_SLAB_BLOCK, properties.useBlockDescriptionPrefix()), new Item.Properties());
    public static final Item COPPER_REINFORCED_PLATING_STAIRS_ITEM = registerItem("copper_reinforced_plating_stairs",
            properties -> new BlockItem(COPPER_REINFORCED_PLATING_STAIRS_BLOCK, properties.useBlockDescriptionPrefix()), new Item.Properties());
    public static final Item COPPER_REINFORCED_PLATING_PRESSURE_PLATE_ITEM = registerItem("copper_reinforced_plating_pressure_plate",
            properties -> new BlockItem(COPPER_REINFORCED_PLATING_PRESSURE_PLATE_BLOCK, properties.useBlockDescriptionPrefix()), new Item.Properties());

    public static final Item IRON_PLATING_SLAB_ITEM = registerItem("iron_plating_slab",
            properties -> new BlockItem(IRON_PLATING_SLAB_BLOCK, properties.useBlockDescriptionPrefix()), new Item.Properties());
    public static final Item IRON_PLATING_STAIRS_ITEM = registerItem("iron_plating_stairs",
            properties -> new BlockItem(IRON_PLATING_STAIRS_BLOCK, properties.useBlockDescriptionPrefix()), new Item.Properties());
    public static final Item IRON_PLATING_PRESSURE_PLATE_ITEM = registerItem("iron_plating_pressure_plate",
            properties -> new BlockItem(IRON_PLATING_PRESSURE_PLATE_BLOCK, properties.useBlockDescriptionPrefix()), new Item.Properties());

    public static final Item CARBON_PLATING_SLAB_ITEM = registerItem("carbon_plating_slab",
            properties -> new BlockItem(CARBON_PLATING_SLAB_BLOCK, properties.useBlockDescriptionPrefix()), new Item.Properties());
    public static final Item CARBON_PLATING_STAIRS_ITEM = registerItem("carbon_plating_stairs",
            properties -> new BlockItem(CARBON_PLATING_STAIRS_BLOCK, properties.useBlockDescriptionPrefix()), new Item.Properties());
    public static final Item CARBON_PLATING_PRESSURE_PLATE_ITEM = registerItem("carbon_plating_pressure_plate",
            properties -> new BlockItem(CARBON_PLATING_PRESSURE_PLATE_BLOCK, properties.useBlockDescriptionPrefix()), new Item.Properties());

    public static final Item NICKEL_PLATING_SLAB_ITEM = registerItem("nickel_plating_slab",
            properties -> new BlockItem(NICKEL_PLATING_SLAB_BLOCK, properties.useBlockDescriptionPrefix()), new Item.Properties());
    public static final Item NICKEL_PLATING_STAIRS_ITEM = registerItem("nickel_plating_stairs",
            properties -> new BlockItem(NICKEL_PLATING_STAIRS_BLOCK, properties.useBlockDescriptionPrefix()), new Item.Properties());
    public static final Item NICKEL_PLATING_PRESSURE_PLATE_ITEM = registerItem("nickel_plating_pressure_plate",
            properties -> new BlockItem(NICKEL_PLATING_PRESSURE_PLATE_BLOCK, properties.useBlockDescriptionPrefix()), new Item.Properties());

    public static final Item PULVERIZER_ITEM = registerItem("pulverizer",
            properties -> new FabricGeoBlockItem(PULVERIZER_BLOCK, properties, "pulverizer"), new Item.Properties());

    public static final Item BASIC_GENERATOR_ITEM = registerItem("basic_generator",
            properties -> new FabricGeoBlockItem(BASIC_GENERATOR_BLOCK, properties, "basic_generator"), new Item.Properties());

    public static final Item BIG_SOLAR_PANEL_ITEM = registerItem("big_solar_panel",
            properties -> new FabricGeoBlockItem(BIG_SOLAR_PANEL_BLOCK, properties, "big_solar_panel"), new Item.Properties());

    public static final Item WRENCH_ITEM = registerItem("wrench", OritechFabricWrench::new,
            new Item.Properties().stacksTo(1)
                    .component(DataComponents.TOOL, OritechFabricWrench.createToolComponent()));

    public static final Item ENERGY_PIPE_ITEM = registerItem("energy_pipe",
            properties -> new BlockItem(ENERGY_PIPE_BLOCK, properties), new Item.Properties());
    public static final Item ENERGY_PIPE_DUCT_ITEM = registerItem("energy_pipe_duct",
            properties -> new BlockItem(ENERGY_PIPE_DUCT_BLOCK, properties), new Item.Properties());
    public static final Item SUPERCONDUCTOR_ITEM = registerItem("superconductor",
            properties -> new BlockItem(SUPERCONDUCTOR_BLOCK, properties), new Item.Properties());
    public static final Item SUPERCONDUCTOR_DUCT_ITEM = registerItem("superconductor_duct",
            properties -> new BlockItem(SUPERCONDUCTOR_DUCT_BLOCK, properties), new Item.Properties());

    public static final Item ITEM_PIPE_ITEM = registerItem("item_pipe",
            properties -> new BlockItem(ITEM_PIPE_BLOCK, properties), new Item.Properties());
    public static final Item FRAMED_ITEM_PIPE_ITEM = registerItem("framed_item_pipe",
            properties -> new BlockItem(FRAMED_ITEM_PIPE_BLOCK, properties), new Item.Properties());
    public static final Item TRANSPARENT_ITEM_PIPE_ITEM = registerItem("transparent_item_pipe",
            properties -> new BlockItem(TRANSPARENT_ITEM_PIPE_BLOCK, properties), new Item.Properties());

    public static final Item ITEM_PIPE_DUCT_ITEM = registerItem("item_pipe_duct",
            properties -> new BlockItem(ITEM_PIPE_DUCT_BLOCK, properties), new Item.Properties());

    public static final Item ITEM_FILTER_ITEM = registerItem("item_filter",
            properties -> new ItemFilterBlockItem(ITEM_FILTER_BLOCK, properties.useBlockDescriptionPrefix()),
            new Item.Properties());

    public static final Item SMART_SPLITTER_ITEM = registerItem("smart_splitter",
            properties -> new SmartSplitterBlockItem(SMART_SPLITTER_BLOCK, properties.useBlockDescriptionPrefix()),
            new Item.Properties());

    public static final Item DIAMOND_PAINT_ITEM = registerItem("diamond_paint",
            properties -> new FabricColorCartridgeItem(properties, FabricPaintableBlock.ColorVariant.DIAMOND),
            new Item.Properties());
    public static final Item REDSTONE_PAINT_ITEM = registerItem("redstone_paint",
            properties -> new FabricColorCartridgeItem(properties, FabricPaintableBlock.ColorVariant.REDSTONE),
            new Item.Properties());
    public static final Item ORANGE_PAINT_ITEM = registerItem("orange_paint",
            properties -> new FabricColorCartridgeItem(properties, FabricPaintableBlock.ColorVariant.ORANGE),
            new Item.Properties());
    public static final Item CAMO_PAINT_ITEM = registerItem("camo_paint",
            properties -> new FabricColorCartridgeItem(properties, FabricPaintableBlock.ColorVariant.CAMO),
            new Item.Properties());
    public static final Item FLUXITE_PAINT_ITEM = registerItem("fluxite_paint",
            properties -> new FabricColorCartridgeItem(properties, FabricPaintableBlock.ColorVariant.FLUXITE),
            new Item.Properties());
    public static final Item WHITE_PAINT_ITEM = registerItem("white_paint",
            properties -> new FabricColorCartridgeItem(properties, FabricPaintableBlock.ColorVariant.WHITE),
            new Item.Properties());
    public static final Item INDUSTRIAL_PAINT_ITEM = registerItem("industrial_paint",
            properties -> new FabricColorCartridgeItem(properties, FabricPaintableBlock.ColorVariant.INDUSTRIAL),
            new Item.Properties());
    public static final Item NETHERITE_PAINT_ITEM = registerItem("netherite_paint",
            properties -> new FabricColorCartridgeItem(properties, FabricPaintableBlock.ColorVariant.NETHERITE),
            new Item.Properties());
    public static final Item SCULK_PAINT_ITEM = registerItem("sculk_paint",
            properties -> new FabricColorCartridgeItem(properties, FabricPaintableBlock.ColorVariant.SCULK),
            new Item.Properties());

    public static final List<Item> PAINT_ITEMS = List.of(
            DIAMOND_PAINT_ITEM, REDSTONE_PAINT_ITEM, ORANGE_PAINT_ITEM,
            CAMO_PAINT_ITEM, FLUXITE_PAINT_ITEM, WHITE_PAINT_ITEM,
            INDUSTRIAL_PAINT_ITEM, NETHERITE_PAINT_ITEM, SCULK_PAINT_ITEM);

    public static final Item PIPE_BOOSTER_ITEM = registerItem("pipe_booster",
            properties -> new FabricGeoBlockItem(PIPE_BOOSTER_BLOCK, properties, "pipe_booster"), new Item.Properties());

    public static final Item FLUID_PIPE_ITEM = registerItem("fluid_pipe",
            properties -> new BlockItem(FLUID_PIPE_BLOCK, properties), new Item.Properties());
    public static final Item FLUID_PIPE_DUCT_ITEM = registerItem("fluid_pipe_duct",
            properties -> new BlockItem(FLUID_PIPE_DUCT_BLOCK, properties), new Item.Properties());

    public static final Item PUMP_ITEM = registerItem("pump",
            properties -> new FabricGeoBlockItem(PUMP_BLOCK, properties, "pump"), new Item.Properties());

    public static final Item POWERED_FURNACE_ITEM = registerItem("powered_furnace",
            properties -> new FabricGeoBlockItem(POWERED_FURNACE_BLOCK, properties, "powered_furnace"), new Item.Properties());

    public static final Item FOUNDRY_ITEM = registerItem("foundry",
            properties -> new FabricGeoBlockItem(FOUNDRY_BLOCK, properties, "foundry"), new Item.Properties());

    public static final Item ASSEMBLER_ITEM = registerItem("assembler",
            properties -> new FabricGeoBlockItem(ASSEMBLER_BLOCK, properties, "assembler"), new Item.Properties());

    public static final Item TREE_CUTTER_ITEM = registerItem("tree_cutter",
            properties -> new FabricGeoBlockItem(TREE_CUTTER_BLOCK, properties, "tree_cutter"), new Item.Properties());

    public static final Item CENTRIFUGE_ITEM = registerItem("centrifuge",
            properties -> new FabricGeoBlockItem(CENTRIFUGE_BLOCK, properties, "centrifuge"), new Item.Properties());

    public static final Item BEDROCK_EXTRACTOR_ITEM = registerItem("bedrock_extractor",
            properties -> new FabricGeoBlockItem(BEDROCK_EXTRACTOR_BLOCK, properties, "bedrock_extractor"), new Item.Properties());

    public static final Item MACHINE_YIELD_ADDON_ITEM = registerItem("machine_yield_addon",
            properties -> new BlockItem(MACHINE_YIELD_ADDON_BLOCK, properties), new Item.Properties());

    public static final Item MACHINE_CORE_ITEM = registerItem("machine_core_1",
            properties -> new BlockItem(MACHINE_CORE_BLOCK, properties.useBlockDescriptionPrefix()), new Item.Properties());

    public static final Item ENERGY_TRANSMISSION_POLE_ITEM = registerItem("energy_transmission_pole",
            properties -> new BlockItem(ENERGY_TRANSMISSION_POLE_BLOCK, properties), new Item.Properties());

    public static final Item TARGET_DESIGNATOR_ITEM = registerItem("target_designator",
            TargetDesignatorItem::new, new Item.Properties());

    public static final Item FRAGMENT_FORGE_ITEM = registerItem("fragment_forge",
            properties -> new FabricGeoBlockItem(FRAGMENT_FORGE_BLOCK, properties, "fragment_forge"), new Item.Properties());

    public static final Item REFINERY_ITEM = registerItem("refinery",
            properties -> new FabricGeoBlockItem(REFINERY_BLOCK, properties, "refinery"), new Item.Properties());

    public static final Item REFINERY_CHAMBER_MODULE_ITEM = registerItem("refinery_chamber_module",
            properties -> new FabricGeoBlockItem(REFINERY_CHAMBER_MODULE_BLOCK, properties, "refinery_chamber_module"), new Item.Properties());

    public static final CreativeModeTab COMPONENTS_TAB = Registry.register(
            BuiltInRegistries.CREATIVE_MODE_TAB, OritechFabric.id("component_group"),
            CreativeModeTab.builder(CreativeModeTab.Row.TOP, 1)
                    .title(Component.translatable("itemgroup.oritech.components"))
                    .icon(() -> new ItemStack(BuiltInRegistries.ITEM.getValue(OritechFabric.id("nickel_ingot"))))
                    .displayItems((parameters, output) -> {
                        for (String path : MATERIAL_ITEMS) {
                            output.accept(BuiltInRegistries.ITEM.getValue(OritechFabric.id(path)));
                        }
                        output.accept(NICKEL_ORE_ITEM);
                        output.accept(DEEPSLATE_NICKEL_ORE_ITEM);
                        output.accept(DEEPSLATE_PLATINUM_ORE_ITEM);
                        output.accept(ENDSTONE_PLATINUM_ORE_ITEM);
                        output.accept(DEEPSLATE_URANIUM_ORE_ITEM);
                        output.accept(REDSTONE_RESOURCE_NODE_ITEM);
                        output.accept(LAPIS_RESOURCE_NODE_ITEM);
                        output.accept(IRON_RESOURCE_NODE_ITEM);
                        output.accept(COAL_RESOURCE_NODE_ITEM);
                        output.accept(GOLD_RESOURCE_NODE_ITEM);
                        output.accept(EMERALD_RESOURCE_NODE_ITEM);
                        output.accept(DIAMOND_RESOURCE_NODE_ITEM);
                        output.accept(COPPER_RESOURCE_NODE_ITEM);
                        output.accept(NICKEL_RESOURCE_NODE_ITEM);
                        output.accept(PLATINUM_RESOURCE_NODE_ITEM);
                        output.accept(URANIUM_RESOURCE_NODE_ITEM);
                        output.accept(ALUMINUM_RESOURCE_NODE_ITEM);
                        output.accept(LEAD_RESOURCE_NODE_ITEM);
                        output.accept(OSMIUM_RESOURCE_NODE_ITEM);
                        output.accept(SILVER_RESOURCE_NODE_ITEM);
                        output.accept(TIN_RESOURCE_NODE_ITEM);
                        output.accept(ZINC_RESOURCE_NODE_ITEM);
                        output.accept(IRIDIUM_RESOURCE_NODE_ITEM);
                        output.accept(TUNGSTEN_RESOURCE_NODE_ITEM);
                        output.accept(TITANIUM_RESOURCE_NODE_ITEM);
                        output.accept(URANITE_CRYSTAL_ITEM);
                        output.accept(INDUSTRIAL_GLASS_ITEM);
                        output.accept(COPPER_REINFORCED_PLATING_ITEM);
                        output.accept(COPPER_REINFORCED_PLATING_SLAB_ITEM);
                        output.accept(COPPER_REINFORCED_PLATING_STAIRS_ITEM);
                        output.accept(COPPER_REINFORCED_PLATING_PRESSURE_PLATE_ITEM);
                        output.accept(IRON_PLATING_ITEM);
                        output.accept(IRON_PLATING_SLAB_ITEM);
                        output.accept(IRON_PLATING_STAIRS_ITEM);
                        output.accept(IRON_PLATING_PRESSURE_PLATE_ITEM);
                        output.accept(CARBON_PLATING_ITEM);
                        output.accept(CARBON_PLATING_SLAB_ITEM);
                        output.accept(CARBON_PLATING_STAIRS_ITEM);
                        output.accept(CARBON_PLATING_PRESSURE_PLATE_ITEM);
                        output.accept(NICKEL_PLATING_ITEM);
                        output.accept(NICKEL_PLATING_SLAB_ITEM);
                        output.accept(NICKEL_PLATING_STAIRS_ITEM);
                        output.accept(NICKEL_PLATING_PRESSURE_PLATE_ITEM);
                        OritechFabricFluids.buckets().forEach(output::accept);
                    })
                    .build());

    public static final CreativeModeTab MACHINES_TAB = Registry.register(
            BuiltInRegistries.CREATIVE_MODE_TAB, OritechFabric.id("machine_group"),
            CreativeModeTab.builder(CreativeModeTab.Row.TOP, 0)
                    .title(Component.translatable("itemgroup.oritech.machines"))
                    .icon(() -> new ItemStack(PULVERIZER_ITEM))
                    .displayItems((parameters, output) -> {
                        output.accept(PULVERIZER_ITEM);
                        output.accept(BASIC_GENERATOR_ITEM);
                        output.accept(BIG_SOLAR_PANEL_ITEM);
                        output.accept(INDUSTRIAL_LIGHT_ITEM);
                        output.accept(INDUSTRIAL_LIGHT_HANGING_ITEM);
                        output.accept(INDUSTRIAL_BUTTON_ITEM);
                        output.accept(INDUSTRIAL_LEVER_ITEM);
                        output.accept(WRENCH_ITEM);
                        output.accept(TARGET_DESIGNATOR_ITEM);
                        output.accept(ENERGY_TRANSMISSION_POLE_ITEM);
                        output.accept(ENERGY_PIPE_ITEM);
                        output.accept(ENERGY_PIPE_DUCT_ITEM);
                        output.accept(SUPERCONDUCTOR_ITEM);
                        output.accept(SUPERCONDUCTOR_DUCT_ITEM);
                        output.accept(ITEM_PIPE_ITEM);
                        output.accept(FRAMED_ITEM_PIPE_ITEM);
                        output.accept(TRANSPARENT_ITEM_PIPE_ITEM);
                        output.accept(ITEM_PIPE_DUCT_ITEM);
                        output.accept(ITEM_FILTER_ITEM);
                        output.accept(SMART_SPLITTER_ITEM);
                        output.accept(PIPE_BOOSTER_ITEM);
                        output.accept(FLUID_PIPE_ITEM);
                        output.accept(FLUID_PIPE_DUCT_ITEM);
                        output.accept(PUMP_ITEM);
                        output.accept(POWERED_FURNACE_ITEM);
                        output.accept(FOUNDRY_ITEM);
                        output.accept(ASSEMBLER_ITEM);
                        output.accept(TREE_CUTTER_ITEM);
                        output.accept(CENTRIFUGE_ITEM);
                        output.accept(BEDROCK_EXTRACTOR_ITEM);
                        output.accept(FRAGMENT_FORGE_ITEM);
                        output.accept(REFINERY_ITEM);
                        output.accept(REFINERY_CHAMBER_MODULE_ITEM);
                        output.accept(MACHINE_CORE_ITEM);
                        output.accept(MACHINE_YIELD_ADDON_ITEM);
                    })
                    .build());

    public static void registerItems() {
        for (String path : MATERIAL_ITEMS) {
            registerItem(path, Item::new, new Item.Properties());
        }

        // Hoppers and other Fabric Transfer API consumers can insert fuel/input
        // from the top and extract pulverizer outputs from the bottom.
        ItemStorage.SIDED.registerForBlockEntity(
                (generator, side) -> ContainerStorage.of(generator.getAutomationInventory(), side),
                BASIC_GENERATOR_TYPE);
        ItemStorage.SIDED.registerForBlockEntity(
                (pulverizer, side) -> ContainerStorage.of(pulverizer.getAutomationInventory(), side),
                PULVERIZER_TYPE);
        ItemStorage.SIDED.registerForBlockEntity(
                (pipe, side) -> ContainerStorage.of(pipe.getAutomationInventory(), side),
                ITEM_PIPE_TYPE);
        ItemStorage.SIDED.registerForBlockEntity(
                (filter, side) -> filter.getItemStorage(),
                ITEM_FILTER_TYPE);
        ItemStorage.SIDED.registerForBlockEntity(
                (splitter, side) -> splitter.getStorage(side),
                SMART_SPLITTER_TYPE);
        EnergyStorage.SIDED.registerForBlockEntity(
                (booster, side) -> booster.getEnergyStorage(),
                PIPE_BOOSTER_TYPE);
        EnergyStorage.SIDED.registerForBlockEntity(
                (pole, side) -> pole.getEnergyStorage(side),
                ENERGY_TRANSMISSION_POLE_TYPE);
        EnergyStorage.SIDED.registerForBlockEntity(
                (core, side) -> core.getEnergyStorage(side),
                MACHINE_CORE_TYPE);
        EnergyStorage.SIDED.registerForBlockEntity(
                (pipe, side) -> pipe.getEnergyStorage(),
                ENERGY_PIPE_TYPE);
        EnergyStorage.SIDED.registerForBlockEntity(
                (generator, side) -> generator.getEnergyStorage(),
                BASIC_GENERATOR_TYPE);
        EnergyStorage.SIDED.registerForBlockEntity(
                (generator, side) -> generator.getEnergyStorage(),
                BIG_SOLAR_PANEL_TYPE);
        EnergyStorage.SIDED.registerForBlockEntity(
                (pump, side) -> pump.getEnergyStorage(),
                PUMP_TYPE);
        EnergyStorage.SIDED.registerForBlockEntity(
                (furnace, side) -> furnace.getEnergyStorage(),
                POWERED_FURNACE_TYPE);
        EnergyStorage.SIDED.registerForBlockEntity(
                (pulverizer, side) -> pulverizer.getEnergyStorage(),
                PULVERIZER_TYPE);
        EnergyStorage.SIDED.registerForBlockEntity(
                (foundry, side) -> foundry.getEnergyStorage(),
                FOUNDRY_TYPE);
        EnergyStorage.SIDED.registerForBlockEntity(
                (assembler, side) -> assembler.getEnergyStorage(),
                ASSEMBLER_TYPE);
        EnergyStorage.SIDED.registerForBlockEntity(
                (cutter, side) -> cutter.getEnergyStorage(),
                TREE_CUTTER_TYPE);
        EnergyStorage.SIDED.registerForBlockEntity(
                (centrifuge, side) -> centrifuge.getEnergyStorage(),
                CENTRIFUGE_TYPE);
        EnergyStorage.SIDED.registerForBlockEntity(
                (extractor, side) -> extractor.getEnergyStorage(),
                BEDROCK_EXTRACTOR_TYPE);
        EnergyStorage.SIDED.registerForBlockEntity(
                (forge, side) -> forge.getEnergyStorage(),
                FRAGMENT_FORGE_TYPE);
        EnergyStorage.SIDED.registerForBlockEntity(
                (refinery, side) -> refinery.getEnergyStorage(),
                REFINERY_TYPE);
        net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage.SIDED.registerForBlockEntity(
                (pipe, side) -> pipe.getFluidStorage(),
                FLUID_PIPE_TYPE);
        net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage.SIDED.registerForBlockEntity(
                (pump, side) -> pump.getFluidStorage(),
                PUMP_TYPE);
        ItemStorage.SIDED.registerForBlockEntity(
                (furnace, side) -> ContainerStorage.of(furnace.getAutomationInventory(), side),
                POWERED_FURNACE_TYPE);
        ItemStorage.SIDED.registerForBlockEntity(
                (foundry, side) -> ContainerStorage.of(foundry.getAutomationInventory(), side),
                FOUNDRY_TYPE);
        ItemStorage.SIDED.registerForBlockEntity(
                (assembler, side) -> ContainerStorage.of(assembler.getAutomationInventory(), side),
                ASSEMBLER_TYPE);
        ItemStorage.SIDED.registerForBlockEntity(
                (cutter, side) -> ContainerStorage.of(cutter.getAutomationInventory(), side),
                TREE_CUTTER_TYPE);
        ItemStorage.SIDED.registerForBlockEntity(
                (centrifuge, side) -> ContainerStorage.of(centrifuge.getAutomationInventory(), side),
                CENTRIFUGE_TYPE);
        ItemStorage.SIDED.registerForBlockEntity(
                (extractor, side) -> ContainerStorage.of(extractor.getAutomationInventory(), side),
                BEDROCK_EXTRACTOR_TYPE);
        ItemStorage.SIDED.registerForBlockEntity(
                (forge, side) -> ContainerStorage.of(forge.getAutomationInventory(), side),
                FRAGMENT_FORGE_TYPE);
        ItemStorage.SIDED.registerForBlockEntity(
                (refinery, side) -> ContainerStorage.of(refinery.getAutomationInventory(), side),
                REFINERY_TYPE);
        net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage.SIDED.registerForBlockEntity(
                RefineryBlockEntity::getFluidStorage,
                REFINERY_TYPE);
        net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage.SIDED.registerForBlockEntity(
                (module, side) -> module.getFluidStorage(),
                REFINERY_CHAMBER_MODULE_TYPE);
    }

    public static int materialItemCount() {
        return MATERIAL_ITEMS.size();
    }
}
