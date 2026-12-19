package rearth.oritech.fabric;

import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.fabricmc.fabric.api.transfer.v1.item.ContainerStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.AmethystClusterBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.entity.BlockEntityType;

import java.util.List;

public final class OritechFabricContent {
    private OritechFabricContent() {}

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
            "super_ai_chip",
            "unholy_intelligence",
            "overcharged_crystal",
            "prometheum_ingot",
            "dubious_container",
            "superconductor",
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

    // Oritech fluid blocks are registered by OritechFabricFluids.
    private static Block registerResourceNodeBlock(String path) {
        return Registry.register(BuiltInRegistries.BLOCK, OritechFabric.id(path),
                new Block(BlockBehaviour.Properties.ofFullCopy(Blocks.BEDROCK)));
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

    public static final Block URANITE_CRYSTAL_BLOCK = Registry.register(
            BuiltInRegistries.BLOCK, OritechFabric.id("uranite_crystal"),
            new AmethystClusterBlock(11, 6, BlockBehaviour.Properties.ofFullCopy(Blocks.AMETHYST_CLUSTER)
                    .lightLevel(state -> 5)));

    // Oritech's original natural ore blocks. Their existing blockstates,
    // models and loot tables are kept in the shared resource tree.
    public static final Block NICKEL_ORE_BLOCK = Registry.register(
            BuiltInRegistries.BLOCK, OritechFabric.id("nickel_ore"),
            new Block(BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_ORE)));
    public static final Block DEEPSLATE_NICKEL_ORE_BLOCK = Registry.register(
            BuiltInRegistries.BLOCK, OritechFabric.id("deepslate_nickel_ore"),
            new Block(BlockBehaviour.Properties.ofFullCopy(Blocks.DEEPSLATE_IRON_ORE)));
    public static final Block DEEPSLATE_PLATINUM_ORE_BLOCK = Registry.register(
            BuiltInRegistries.BLOCK, OritechFabric.id("deepslate_platinum_ore"),
            new Block(BlockBehaviour.Properties.ofFullCopy(Blocks.DEEPSLATE_DIAMOND_ORE)));
    public static final Block ENDSTONE_PLATINUM_ORE_BLOCK = Registry.register(
            BuiltInRegistries.BLOCK, OritechFabric.id("endstone_platinum_ore"),
            new Block(BlockBehaviour.Properties.ofFullCopy(Blocks.DIAMOND_ORE)));
    public static final Block DEEPSLATE_URANIUM_ORE_BLOCK = Registry.register(
            BuiltInRegistries.BLOCK, OritechFabric.id("deepslate_uranium_ore"),
            new Block(BlockBehaviour.Properties.ofFullCopy(Blocks.DEEPSLATE_DIAMOND_ORE)));

    private static Block registerMachineCore(String path, int tier) {
        return Registry.register(BuiltInRegistries.BLOCK, OritechFabric.id(path),
                new FabricMachineCoreBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_BLOCK).noOcclusion(), tier));
    }

    public static final Block MACHINE_CORE_1_BLOCK = registerMachineCore("machine_core_1", 1);
    public static final Block MACHINE_CORE_2_BLOCK = registerMachineCore("machine_core_2", 2);
    public static final Block MACHINE_CORE_3_BLOCK = registerMachineCore("machine_core_3", 3);
    public static final Block MACHINE_CORE_4_BLOCK = registerMachineCore("machine_core_4", 4);
    public static final Block MACHINE_CORE_5_BLOCK = registerMachineCore("machine_core_5", 5);
    public static final Block MACHINE_CORE_6_BLOCK = registerMachineCore("machine_core_6", 6);
    public static final Block MACHINE_CORE_7_BLOCK = registerMachineCore("machine_core_7", 7);

    public static final Block ATOMIC_FORGE_BLOCK = Registry.register(
            BuiltInRegistries.BLOCK, OritechFabric.id("atomic_forge"),
            new AtomicForgeBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_BLOCK).noOcclusion()));

    public static final Block BIOMASS_BLOCK = Registry.register(
            BuiltInRegistries.BLOCK, OritechFabric.id("biomass_block"),
            new Block(BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_BLOCK).sound(net.minecraft.world.level.block.SoundType.MOSS)));

    public static final Block PULVERIZER_BLOCK = Registry.register(
            BuiltInRegistries.BLOCK, OritechFabric.id("pulverizer"),
            new PulverizerBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_BLOCK).noOcclusion()));

    public static final Block BASIC_GENERATOR_BLOCK = Registry.register(
            BuiltInRegistries.BLOCK, OritechFabric.id("basic_generator"),
            new BasicGeneratorBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_BLOCK).noOcclusion()));

    public static final Block BIO_GENERATOR_BLOCK = Registry.register(
            BuiltInRegistries.BLOCK, OritechFabric.id("bio_generator"),
            new BioGeneratorBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_BLOCK).noOcclusion()));

    public static final Block LAVA_GENERATOR_BLOCK = Registry.register(
            BuiltInRegistries.BLOCK, OritechFabric.id("lava_generator"),
            new LavaGeneratorBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_BLOCK).noOcclusion()));

    public static final Block BIO_GENERATOR_BLOCK = Registry.register(
            BuiltInRegistries.BLOCK, OritechFabric.id("bio_generator"),
            new BioGeneratorBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_BLOCK).noOcclusion()));

    public static final Block LAVA_GENERATOR_BLOCK = Registry.register(
            BuiltInRegistries.BLOCK, OritechFabric.id("lava_generator"),
            new LavaGeneratorBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_BLOCK).noOcclusion()));

    public static final Block ENERGY_PIPE_BLOCK = Registry.register(
            BuiltInRegistries.BLOCK, OritechFabric.id("energy_pipe"),
            new EnergyPipeBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_BARS).strength(1.0f, 2.0f).noOcclusion()));

    public static final Block ITEM_PIPE_BLOCK = Registry.register(
            BuiltInRegistries.BLOCK, OritechFabric.id("item_pipe"),
            new ItemPipeBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_BARS).strength(1.0f, 2.0f).noOcclusion()));

    public static final Block FLUID_PIPE_BLOCK = Registry.register(
            BuiltInRegistries.BLOCK, OritechFabric.id("fluid_pipe"),
            new FluidPipeBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_BARS).strength(1.0f, 2.0f).noOcclusion()));

    public static final Block FLUID_TANK_BLOCK = Registry.register(
            BuiltInRegistries.BLOCK, OritechFabric.id("fluid_tank"),
            new FluidTankBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_BLOCK).strength(3.0f, 6.0f)));

    public static final Block POWERED_FURNACE_BLOCK = Registry.register(
            BuiltInRegistries.BLOCK, OritechFabric.id("powered_furnace"),
            new PoweredFurnaceBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_BLOCK).noOcclusion()));

    public static final Block FOUNDRY_BLOCK = Registry.register(
            BuiltInRegistries.BLOCK, OritechFabric.id("foundry"),
            new FoundryBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_BLOCK).noOcclusion()));

    public static final Block ASSEMBLER_BLOCK = Registry.register(
            BuiltInRegistries.BLOCK, OritechFabric.id("assembler"),
            new AssemblerBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_BLOCK).noOcclusion()));

    public static final Block TREE_CUTTER_BLOCK = Registry.register(
            BuiltInRegistries.BLOCK, OritechFabric.id("tree_cutter"),
            new TreeCutterBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_BLOCK).noOcclusion()));

    public static final Block CENTRIFUGE_BLOCK = Registry.register(
            BuiltInRegistries.BLOCK, OritechFabric.id("centrifuge"),
            new CentrifugeBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_BLOCK).noOcclusion()));

    public static final Block BEDROCK_EXTRACTOR_BLOCK = Registry.register(
            BuiltInRegistries.BLOCK, OritechFabric.id("bedrock_extractor"),
            new BedrockExtractorBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_BLOCK).noOcclusion()));

    public static final Block FRAGMENT_FORGE_BLOCK = Registry.register(
            BuiltInRegistries.BLOCK, OritechFabric.id("fragment_forge"),
            new FragmentForgeBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_BLOCK).noOcclusion()));

    public static final Block REFINERY_BLOCK = Registry.register(
            BuiltInRegistries.BLOCK, OritechFabric.id("refinery"),
            new RefineryBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_BLOCK).noOcclusion()));

    public static final Block REFINERY_CHAMBER_MODULE_BLOCK = Registry.register(
            BuiltInRegistries.BLOCK, OritechFabric.id("refinery_chamber_module"),
            new RefineryChamberModuleBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_BLOCK).noOcclusion()));

    public static final Block INDUSTRIAL_CHILLER_BLOCK = Registry.register(
            BuiltInRegistries.BLOCK, OritechFabric.id("industrial_chiller"),
            new IndustrialChillerBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_BLOCK).noOcclusion()));

    public static final Block PUMP_TRUNK_BLOCK = Registry.register(
            BuiltInRegistries.BLOCK, OritechFabric.id("pump_trunk"),
            new Block(BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_BARS).noOcclusion()));
    public static final Block PUMP_BLOCK = Registry.register(
            BuiltInRegistries.BLOCK, OritechFabric.id("pump"),
            new PumpBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_BLOCK).noOcclusion()));

    public static final BlockEntityType<FabricMachineCoreBlockEntity> MACHINE_CORE_TYPE = Registry.register(
            BuiltInRegistries.BLOCK_ENTITY_TYPE, OritechFabric.id("machine_core"),
            FabricBlockEntityTypeBuilder.create(FabricMachineCoreBlockEntity::new,
                    MACHINE_CORE_1_BLOCK, MACHINE_CORE_2_BLOCK, MACHINE_CORE_3_BLOCK, MACHINE_CORE_4_BLOCK,
                    MACHINE_CORE_5_BLOCK, MACHINE_CORE_6_BLOCK, MACHINE_CORE_7_BLOCK).build());

    public static final BlockEntityType<AtomicForgeBlockEntity> ATOMIC_FORGE_TYPE = Registry.register(
            BuiltInRegistries.BLOCK_ENTITY_TYPE, OritechFabric.id("atomic_forge"),
            FabricBlockEntityTypeBuilder.create(AtomicForgeBlockEntity::new, ATOMIC_FORGE_BLOCK).build());

    public static final BlockEntityType<PulverizerBlockEntity> PULVERIZER_TYPE = Registry.register(
            BuiltInRegistries.BLOCK_ENTITY_TYPE, OritechFabric.id("pulverizer"),
            FabricBlockEntityTypeBuilder.create(PulverizerBlockEntity::new, PULVERIZER_BLOCK).build());

    public static final BlockEntityType<BasicGeneratorBlockEntity> BASIC_GENERATOR_TYPE = Registry.register(
            BuiltInRegistries.BLOCK_ENTITY_TYPE, OritechFabric.id("basic_generator"),
            FabricBlockEntityTypeBuilder.create(BasicGeneratorBlockEntity::new, BASIC_GENERATOR_BLOCK).build());

    public static final BlockEntityType<BioGeneratorBlockEntity> BIO_GENERATOR_TYPE = Registry.register(
            BuiltInRegistries.BLOCK_ENTITY_TYPE, OritechFabric.id("bio_generator"),
            FabricBlockEntityTypeBuilder.create(BioGeneratorBlockEntity::new, BIO_GENERATOR_BLOCK).build());

    public static final BlockEntityType<LavaGeneratorBlockEntity> LAVA_GENERATOR_TYPE = Registry.register(
            BuiltInRegistries.BLOCK_ENTITY_TYPE, OritechFabric.id("lava_generator"),
            FabricBlockEntityTypeBuilder.create(LavaGeneratorBlockEntity::new, LAVA_GENERATOR_BLOCK).build());

    public static final BlockEntityType<BioGeneratorBlockEntity> BIO_GENERATOR_TYPE = Registry.register(
            BuiltInRegistries.BLOCK_ENTITY_TYPE, OritechFabric.id("bio_generator"),
            FabricBlockEntityTypeBuilder.create(BioGeneratorBlockEntity::new, BIO_GENERATOR_BLOCK).build());

    public static final BlockEntityType<LavaGeneratorBlockEntity> LAVA_GENERATOR_TYPE = Registry.register(
            BuiltInRegistries.BLOCK_ENTITY_TYPE, OritechFabric.id("lava_generator"),
            FabricBlockEntityTypeBuilder.create(LavaGeneratorBlockEntity::new, LAVA_GENERATOR_BLOCK).build());

    public static final BlockEntityType<EnergyPipeBlockEntity> ENERGY_PIPE_TYPE = Registry.register(
            BuiltInRegistries.BLOCK_ENTITY_TYPE, OritechFabric.id("energy_pipe"),
            FabricBlockEntityTypeBuilder.create(EnergyPipeBlockEntity::new, ENERGY_PIPE_BLOCK).build());

    public static final BlockEntityType<ItemPipeBlockEntity> ITEM_PIPE_TYPE = Registry.register(
            BuiltInRegistries.BLOCK_ENTITY_TYPE, OritechFabric.id("item_pipe"),
            FabricBlockEntityTypeBuilder.create(ItemPipeBlockEntity::new, ITEM_PIPE_BLOCK).build());

    public static final BlockEntityType<FluidPipeBlockEntity> FLUID_PIPE_TYPE = Registry.register(
            BuiltInRegistries.BLOCK_ENTITY_TYPE, OritechFabric.id("fluid_pipe"),
            FabricBlockEntityTypeBuilder.create(FluidPipeBlockEntity::new, FLUID_PIPE_BLOCK).build());

    public static final BlockEntityType<FluidTankBlockEntity> FLUID_TANK_TYPE = Registry.register(
            BuiltInRegistries.BLOCK_ENTITY_TYPE, OritechFabric.id("fluid_tank"),
            FabricBlockEntityTypeBuilder.create(FluidTankBlockEntity::new, FLUID_TANK_BLOCK).build());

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

    public static final BlockEntityType<FragmentForgeBlockEntity> FRAGMENT_FORGE_TYPE = Registry.register(
            BuiltInRegistries.BLOCK_ENTITY_TYPE, OritechFabric.id("fragment_forge"),
            FabricBlockEntityTypeBuilder.create(FragmentForgeBlockEntity::new, FRAGMENT_FORGE_BLOCK).build());

    public static final BlockEntityType<RefineryBlockEntity> REFINERY_TYPE = Registry.register(
            BuiltInRegistries.BLOCK_ENTITY_TYPE, OritechFabric.id("refinery"),
            FabricBlockEntityTypeBuilder.create(RefineryBlockEntity::new, REFINERY_BLOCK).build());

    public static final BlockEntityType<RefineryChamberModuleBlockEntity> REFINERY_CHAMBER_MODULE_TYPE = Registry.register(
            BuiltInRegistries.BLOCK_ENTITY_TYPE, OritechFabric.id("refinery_chamber_module"),
            FabricBlockEntityTypeBuilder.create(RefineryChamberModuleBlockEntity::new,
                    REFINERY_CHAMBER_MODULE_BLOCK).build());

    public static final BlockEntityType<IndustrialChillerBlockEntity> INDUSTRIAL_CHILLER_TYPE = Registry.register(
            BuiltInRegistries.BLOCK_ENTITY_TYPE, OritechFabric.id("industrial_chiller"),
            FabricBlockEntityTypeBuilder.create(IndustrialChillerBlockEntity::new, INDUSTRIAL_CHILLER_BLOCK).build());

    public static final BlockEntityType<PumpBlockEntity> PUMP_TYPE = Registry.register(
            BuiltInRegistries.BLOCK_ENTITY_TYPE, OritechFabric.id("pump"),
            FabricBlockEntityTypeBuilder.create(PumpBlockEntity::new, PUMP_BLOCK).build());

    private static Item registerResourceNodeItem(String path, Block block) {
        return Registry.register(BuiltInRegistries.ITEM, OritechFabric.id(path),
                new BlockItem(block, new Item.Properties().useBlockDescriptionPrefix()));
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
    public static final Item URANITE_CRYSTAL_ITEM = Registry.register(
            BuiltInRegistries.ITEM, OritechFabric.id("uranite_crystal"),
            new BlockItem(URANITE_CRYSTAL_BLOCK, new Item.Properties().useBlockDescriptionPrefix()));

    public static final Item ALUMINUM_RESOURCE_NODE_ITEM = registerResourceNodeItem("aluminum_resource_node", ALUMINUM_RESOURCE_NODE_BLOCK);
    public static final Item LEAD_RESOURCE_NODE_ITEM = registerResourceNodeItem("lead_resource_node", LEAD_RESOURCE_NODE_BLOCK);
    public static final Item OSMIUM_RESOURCE_NODE_ITEM = registerResourceNodeItem("osmium_resource_node", OSMIUM_RESOURCE_NODE_BLOCK);
    public static final Item SILVER_RESOURCE_NODE_ITEM = registerResourceNodeItem("silver_resource_node", SILVER_RESOURCE_NODE_BLOCK);
    public static final Item TIN_RESOURCE_NODE_ITEM = registerResourceNodeItem("tin_resource_node", TIN_RESOURCE_NODE_BLOCK);
    public static final Item ZINC_RESOURCE_NODE_ITEM = registerResourceNodeItem("zinc_resource_node", ZINC_RESOURCE_NODE_BLOCK);
    public static final Item IRIDIUM_RESOURCE_NODE_ITEM = registerResourceNodeItem("iridium_resource_node", IRIDIUM_RESOURCE_NODE_BLOCK);
    public static final Item TUNGSTEN_RESOURCE_NODE_ITEM = registerResourceNodeItem("tungsten_resource_node", TUNGSTEN_RESOURCE_NODE_BLOCK);
    public static final Item TITANIUM_RESOURCE_NODE_ITEM = registerResourceNodeItem("titanium_resource_node", TITANIUM_RESOURCE_NODE_BLOCK);

    public static final Item NICKEL_ORE_ITEM = Registry.register(
            BuiltInRegistries.ITEM, OritechFabric.id("nickel_ore"),
            new BlockItem(NICKEL_ORE_BLOCK, new Item.Properties().useBlockDescriptionPrefix()));
    public static final Item DEEPSLATE_NICKEL_ORE_ITEM = Registry.register(
            BuiltInRegistries.ITEM, OritechFabric.id("deepslate_nickel_ore"),
            new BlockItem(DEEPSLATE_NICKEL_ORE_BLOCK, new Item.Properties().useBlockDescriptionPrefix()));
    public static final Item DEEPSLATE_PLATINUM_ORE_ITEM = Registry.register(
            BuiltInRegistries.ITEM, OritechFabric.id("deepslate_platinum_ore"),
            new BlockItem(DEEPSLATE_PLATINUM_ORE_BLOCK, new Item.Properties().useBlockDescriptionPrefix()));
    public static final Item ENDSTONE_PLATINUM_ORE_ITEM = Registry.register(
            BuiltInRegistries.ITEM, OritechFabric.id("endstone_platinum_ore"),
            new BlockItem(ENDSTONE_PLATINUM_ORE_BLOCK, new Item.Properties().useBlockDescriptionPrefix()));
    public static final Item DEEPSLATE_URANIUM_ORE_ITEM = Registry.register(
            BuiltInRegistries.ITEM, OritechFabric.id("deepslate_uranium_ore"),
            new BlockItem(DEEPSLATE_URANIUM_ORE_BLOCK, new Item.Properties().useBlockDescriptionPrefix()));

    public static final Item MACHINE_CORE_1_ITEM = Registry.register(
            BuiltInRegistries.ITEM, OritechFabric.id("machine_core_1"), new BlockItem(MACHINE_CORE_1_BLOCK, new Item.Properties()));
    public static final Item MACHINE_CORE_2_ITEM = Registry.register(
            BuiltInRegistries.ITEM, OritechFabric.id("machine_core_2"), new BlockItem(MACHINE_CORE_2_BLOCK, new Item.Properties()));
    public static final Item MACHINE_CORE_3_ITEM = Registry.register(
            BuiltInRegistries.ITEM, OritechFabric.id("machine_core_3"), new BlockItem(MACHINE_CORE_3_BLOCK, new Item.Properties()));
    public static final Item MACHINE_CORE_4_ITEM = Registry.register(
            BuiltInRegistries.ITEM, OritechFabric.id("machine_core_4"), new BlockItem(MACHINE_CORE_4_BLOCK, new Item.Properties()));
    public static final Item MACHINE_CORE_5_ITEM = Registry.register(
            BuiltInRegistries.ITEM, OritechFabric.id("machine_core_5"), new BlockItem(MACHINE_CORE_5_BLOCK, new Item.Properties()));
    public static final Item MACHINE_CORE_6_ITEM = Registry.register(
            BuiltInRegistries.ITEM, OritechFabric.id("machine_core_6"), new BlockItem(MACHINE_CORE_6_BLOCK, new Item.Properties()));
    public static final Item MACHINE_CORE_7_ITEM = Registry.register(
            BuiltInRegistries.ITEM, OritechFabric.id("machine_core_7"), new BlockItem(MACHINE_CORE_7_BLOCK, new Item.Properties()));

    public static final Item ATOMIC_FORGE_ITEM = Registry.register(
            BuiltInRegistries.ITEM, OritechFabric.id("atomic_forge"),
            new FabricGeoBlockItem(ATOMIC_FORGE_BLOCK, new Item.Properties(), "atomic_forge"));

    public static final Item BIOMASS_BLOCK_ITEM = Registry.register(
            BuiltInRegistries.ITEM, OritechFabric.id("biomass_block"),
            new BlockItem(BIOMASS_BLOCK, new Item.Properties().useBlockDescriptionPrefix()));

    public static final Item PULVERIZER_ITEM = Registry.register(
            BuiltInRegistries.ITEM, OritechFabric.id("pulverizer"),
            new FabricGeoBlockItem(PULVERIZER_BLOCK, new Item.Properties(), "pulverizer"));

    public static final Item BASIC_GENERATOR_ITEM = Registry.register(
            BuiltInRegistries.ITEM, OritechFabric.id("basic_generator"),
            new FabricGeoBlockItem(BASIC_GENERATOR_BLOCK, new Item.Properties(), "basic_generator"));

    public static final Item BIO_GENERATOR_ITEM = Registry.register(
            BuiltInRegistries.ITEM, OritechFabric.id("bio_generator"),
            new FabricGeoBlockItem(BIO_GENERATOR_BLOCK, new Item.Properties(), "bio_generator"));

    public static final Item LAVA_GENERATOR_ITEM = Registry.register(
            BuiltInRegistries.ITEM, OritechFabric.id("lava_generator"),
            new FabricGeoBlockItem(LAVA_GENERATOR_BLOCK, new Item.Properties(), "lava_generator"));

    public static final Item BIO_GENERATOR_ITEM = Registry.register(
            BuiltInRegistries.ITEM, OritechFabric.id("bio_generator"),
            new FabricGeoBlockItem(BIO_GENERATOR_BLOCK, new Item.Properties(), "bio_generator"));

    public static final Item LAVA_GENERATOR_ITEM = Registry.register(
            BuiltInRegistries.ITEM, OritechFabric.id("lava_generator"),
            new FabricGeoBlockItem(LAVA_GENERATOR_BLOCK, new Item.Properties(), "lava_generator"));

    public static final Item ENERGY_PIPE_ITEM = Registry.register(
            BuiltInRegistries.ITEM, OritechFabric.id("energy_pipe"),
            new BlockItem(ENERGY_PIPE_BLOCK, new Item.Properties()));

    public static final Item ITEM_PIPE_ITEM = Registry.register(
            BuiltInRegistries.ITEM, OritechFabric.id("item_pipe"),
            new BlockItem(ITEM_PIPE_BLOCK, new Item.Properties()));

    public static final Item FLUID_PIPE_ITEM = Registry.register(
            BuiltInRegistries.ITEM, OritechFabric.id("fluid_pipe"),
            new BlockItem(FLUID_PIPE_BLOCK, new Item.Properties()));

    public static final Item FLUID_TANK_ITEM = Registry.register(
            BuiltInRegistries.ITEM, OritechFabric.id("fluid_tank"),
            new BlockItem(FLUID_TANK_BLOCK, new Item.Properties()));

    public static final Item POWERED_FURNACE_ITEM = Registry.register(
            BuiltInRegistries.ITEM, OritechFabric.id("powered_furnace"),
            new FabricGeoBlockItem(POWERED_FURNACE_BLOCK, new Item.Properties(), "powered_furnace"));

    public static final Item FOUNDRY_ITEM = Registry.register(
            BuiltInRegistries.ITEM, OritechFabric.id("foundry"),
            new FabricGeoBlockItem(FOUNDRY_BLOCK, new Item.Properties(), "foundry"));

    public static final Item ASSEMBLER_ITEM = Registry.register(
            BuiltInRegistries.ITEM, OritechFabric.id("assembler"),
            new FabricGeoBlockItem(ASSEMBLER_BLOCK, new Item.Properties(), "assembler"));

    public static final Item TREE_CUTTER_ITEM = Registry.register(
            BuiltInRegistries.ITEM, OritechFabric.id("tree_cutter"),
            new FabricGeoBlockItem(TREE_CUTTER_BLOCK, new Item.Properties(), "tree_cutter"));

    public static final Item CENTRIFUGE_ITEM = Registry.register(
            BuiltInRegistries.ITEM, OritechFabric.id("centrifuge"),
            new FabricGeoBlockItem(CENTRIFUGE_BLOCK, new Item.Properties(), "centrifuge"));

    public static final Item BEDROCK_EXTRACTOR_ITEM = Registry.register(
            BuiltInRegistries.ITEM, OritechFabric.id("bedrock_extractor"),
            new FabricGeoBlockItem(BEDROCK_EXTRACTOR_BLOCK, new Item.Properties(), "bedrock_extractor"));

    public static final Item FRAGMENT_FORGE_ITEM = Registry.register(
            BuiltInRegistries.ITEM, OritechFabric.id("fragment_forge"),
            new FabricGeoBlockItem(FRAGMENT_FORGE_BLOCK, new Item.Properties(), "fragment_forge"));

    public static final Item REFINERY_ITEM = Registry.register(
            BuiltInRegistries.ITEM, OritechFabric.id("refinery"),
            new FabricGeoBlockItem(REFINERY_BLOCK, new Item.Properties(), "refinery"));

    public static final Item REFINERY_CHAMBER_MODULE_ITEM = Registry.register(
            BuiltInRegistries.ITEM, OritechFabric.id("refinery_chamber_module"),
            new FabricGeoBlockItem(REFINERY_CHAMBER_MODULE_BLOCK, new Item.Properties(), "refinery_chamber_module"));

    public static final Item INDUSTRIAL_CHILLER_ITEM = Registry.register(
            BuiltInRegistries.ITEM, OritechFabric.id("industrial_chiller"),
            new FabricGeoBlockItem(INDUSTRIAL_CHILLER_BLOCK, new Item.Properties(), "industrial_chiller"));

    public static final Item PUMP_ITEM = Registry.register(
            BuiltInRegistries.ITEM, OritechFabric.id("pump"),
            new FabricGeoBlockItem(PUMP_BLOCK, new Item.Properties(), "pump"));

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
                        for (Item bucket : OritechFabricFluids.allBuckets()) {
                            output.accept(bucket);
                        }
                    })
                    .build());

    public static final CreativeModeTab MACHINES_TAB = Registry.register(
            BuiltInRegistries.CREATIVE_MODE_TAB, OritechFabric.id("machine_group"),
            CreativeModeTab.builder(CreativeModeTab.Row.TOP, 0)
                    .title(Component.translatable("itemgroup.oritech.machines"))
                    .icon(() -> new ItemStack(PULVERIZER_ITEM))
                    .displayItems((parameters, output) -> {
                        output.accept(PULVERIZER_ITEM);
                        output.accept(BIOMASS_BLOCK_ITEM);
                        output.accept(BASIC_GENERATOR_ITEM);
                        output.accept(BIO_GENERATOR_ITEM);
                        output.accept(LAVA_GENERATOR_ITEM);
                        output.accept(BIO_GENERATOR_ITEM);
                        output.accept(LAVA_GENERATOR_ITEM);
                        output.accept(ENERGY_PIPE_ITEM);
                        output.accept(ITEM_PIPE_ITEM);
                        output.accept(FLUID_PIPE_ITEM);
                        output.accept(FLUID_TANK_ITEM);
                        output.accept(POWERED_FURNACE_ITEM);
                        output.accept(FOUNDRY_ITEM);
                        output.accept(ASSEMBLER_ITEM);
                        output.accept(TREE_CUTTER_ITEM);
                        output.accept(CENTRIFUGE_ITEM);
                        output.accept(BEDROCK_EXTRACTOR_ITEM);
                        output.accept(FRAGMENT_FORGE_ITEM);
                        output.accept(REFINERY_ITEM);
                        output.accept(REFINERY_CHAMBER_MODULE_ITEM);
                        output.accept(INDUSTRIAL_CHILLER_ITEM);
                        output.accept(ATOMIC_FORGE_ITEM);
                        output.accept(MACHINE_CORE_1_ITEM);
                        output.accept(MACHINE_CORE_2_ITEM);
                        output.accept(MACHINE_CORE_3_ITEM);
                        output.accept(MACHINE_CORE_4_ITEM);
                        output.accept(MACHINE_CORE_5_ITEM);
                        output.accept(MACHINE_CORE_6_ITEM);
                        output.accept(MACHINE_CORE_7_ITEM);
                        output.accept(PUMP_ITEM);
                    })
                    .build());

    public static void registerItems() {
        for (String path : MATERIAL_ITEMS) {
            Registry.register(BuiltInRegistries.ITEM, OritechFabric.id(path), new Item(new Item.Properties()));
        }

        // Hoppers and other Fabric Transfer API consumers can insert fuel/input
        // from the top and extract pulverizer outputs from the bottom.
        ItemStorage.SIDED.registerForBlockEntity(
                (atomicForge, side) -> ContainerStorage.of(atomicForge.getAutomationInventory(), side),
                ATOMIC_FORGE_TYPE);
        ItemStorage.SIDED.registerForBlockEntity(
                (generator, side) -> ContainerStorage.of(generator.getAutomationInventory(), side),
                BASIC_GENERATOR_TYPE);
        ItemStorage.SIDED.registerForBlockEntity(
                (generator, side) -> ContainerStorage.of(generator.getAutomationInventory(), side),
                BIO_GENERATOR_TYPE);
        ItemStorage.SIDED.registerForBlockEntity(
                (generator, side) -> ContainerStorage.of(generator.getAutomationInventory(), side),
                BIO_GENERATOR_TYPE);
        ItemStorage.SIDED.registerForBlockEntity(
                (pulverizer, side) -> ContainerStorage.of(pulverizer.getAutomationInventory(), side),
                PULVERIZER_TYPE);
        ItemStorage.SIDED.registerForBlockEntity(
                (pipe, side) -> ContainerStorage.of(pipe.getAutomationInventory(), side),
                ITEM_PIPE_TYPE);

        FluidStorage.SIDED.registerForBlockEntity(
                (pipe, side) -> pipe.getFluidStorage(),
                FLUID_PIPE_TYPE);
        FluidStorage.SIDED.registerForBlockEntity(
                (tank, side) -> tank.getFluidStorage(),
                FLUID_TANK_TYPE);
        FluidStorage.SIDED.registerForBlockEntity(
                (generator, side) -> generator.getFluidStorage(),
                LAVA_GENERATOR_TYPE);
        FluidStorage.SIDED.registerForBlockEntity(
                (generator, side) -> generator.getFluidStorage(),
                LAVA_GENERATOR_TYPE);
        FluidStorage.SIDED.registerForBlockEntity(
                (refinery, side) -> refinery.getFluidStorage(side),
                REFINERY_TYPE);
        FluidStorage.SIDED.registerForBlockEntity(
                (module, side) -> module.getFluidStorage(),
                REFINERY_CHAMBER_MODULE_TYPE);
        FluidStorage.SIDED.registerForBlockEntity(
                (chiller, side) -> chiller.getFluidInputStorage(),
                INDUSTRIAL_CHILLER_TYPE);
        FluidStorage.SIDED.registerForBlockEntity(
                (pump, side) -> pump.getFluidStorage(),
                PUMP_TYPE);
        ItemStorage.SIDED.registerForBlockEntity(
                (refinery, side) -> ContainerStorage.of(refinery.getAutomationInventory(), side),
                REFINERY_TYPE);
        ItemStorage.SIDED.registerForBlockEntity(
                (chiller, side) -> ContainerStorage.of(chiller.getAutomationInventory(), side),
                INDUSTRIAL_CHILLER_TYPE);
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
    }

    public static int materialItemCount() {
        return MATERIAL_ITEMS.size();
    }
}
