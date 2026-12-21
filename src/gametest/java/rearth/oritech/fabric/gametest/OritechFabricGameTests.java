package rearth.oritech.fabric.gametest;

import java.lang.reflect.Field;
import java.nio.file.Path;
import java.lang.reflect.Method;
import java.util.List;

import net.fabricmc.fabric.api.gametest.v1.CustomTestMethodInvoker;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerChunkEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerBlockEntityEvents;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.base.SingleFluidStorage;
import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.base.SingleItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.SlottedStorage;
import net.fabricmc.fabric.api.transfer.v1.storage.base.SingleSlotStorage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.Vec3i;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.Container;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.PressurePlateBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.storage.SavedDataStorage;

import rearth.oritech.fabric.FabricFluidTank;
import rearth.oritech.fabric.FabricZiplineHandler;
import rearth.oritech.fabric.FabricCableMath;
import rearth.oritech.fabric.FabricOritechRecipeInput;
import rearth.oritech.fabric.FabricOritechRecipes;
import rearth.oritech.fabric.FabricMachineCoreBlock;
import rearth.oritech.fabric.BigSolarPanelBlock;
import rearth.oritech.fabric.BigSolarPanelBlockEntity;
import rearth.oritech.fabric.FabricMachineCoreBlockEntity;
import rearth.oritech.fabric.FluidPipeBlockEntity;
import rearth.oritech.fabric.FluidPipeBlock;
import rearth.oritech.fabric.FluidPipeConnectionBlock;
import rearth.oritech.fabric.FluidPipeDuctBlock;
import rearth.oritech.fabric.FluidPipeNetworkCache;
import rearth.oritech.fabric.EnergyPipeBlockEntity;
import rearth.oritech.fabric.EnergyPipeNetworkCache;
import rearth.oritech.fabric.EnergyPipeBlock;
import rearth.oritech.fabric.EnergyTransmissionPoleBlock;
import rearth.oritech.fabric.EnergyTransmissionPoleBlockEntity;
import rearth.oritech.fabric.EnergyTransmissionPoleNetworkData;
import rearth.oritech.fabric.OritechFabricWrench;
import rearth.oritech.fabric.OritechFabricConfig;
import rearth.oritech.fabric.ItemPipeBlock;
import rearth.oritech.fabric.ItemPipeBlockEntity;
import rearth.oritech.fabric.ItemFilterBlock;
import rearth.oritech.fabric.SmartSplitterBlock;
import rearth.oritech.fabric.SmartSplitterBlockEntity;
import rearth.oritech.fabric.SmartSplitterBlockItem;
import rearth.oritech.fabric.ItemFilterBlockEntity;
import rearth.oritech.fabric.FabricMachineYieldAddonBlockEntity;
import rearth.oritech.fabric.FabricMachineYieldAddonBlock;
import rearth.oritech.fabric.FragmentForgeBlockEntity;
import rearth.oritech.fabric.FragmentForgeBlock;
import rearth.oritech.fabric.FoundryBlock;
import rearth.oritech.fabric.FoundryBlock;
import rearth.oritech.fabric.FoundryBlockEntity;
import rearth.oritech.fabric.ItemFilterStorage;
import rearth.oritech.fabric.ItemFilterMenu;
import rearth.oritech.fabric.FabricPaintableBlock;
import rearth.oritech.fabric.ItemPipeNetworkCache;
import rearth.oritech.fabric.ItemPipeConnectionBlock;
import rearth.oritech.fabric.PipeTransferBackoff;
import rearth.oritech.fabric.PipeBoosterBlock;
import rearth.oritech.fabric.PipeBoosterBlockEntity;
import rearth.oritech.fabric.ItemPipeDuctBlock;
import rearth.oritech.fabric.OritechFabricContent;
import rearth.oritech.fabric.OritechFabricFluids;
import rearth.oritech.fabric.OritechFabric;
import rearth.oritech.fabric.PumpBlockEntity;
import rearth.oritech.fabric.RefineryBlock;
import rearth.oritech.fabric.RefineryBlockEntity;
import rearth.oritech.fabric.RefineryChamberModuleBlock;
import rearth.oritech.fabric.RefineryChamberModuleBlockEntity;
import team.reborn.energy.api.EnergyStorage;
import team.reborn.energy.api.base.SimpleEnergyStorage;
import net.fabricmc.fabric.api.transfer.v1.storage.base.SingleSlotStorage;

/**
 * Server-side integration tests for the Fabric port.
 *
 * These tests run inside a real Minecraft server through Fabric GameTest.
 * They deliberately cover the currently ported fluid and multiblock systems
 * before the project adds tests for the remaining machines and recipes.
 */
public final class OritechFabricGameTests implements CustomTestMethodInvoker {
    private static final long BUCKET = 81_000L;
    private static final FluidVariant WATER = FluidVariant.of(Fluids.WATER);
    private static final FluidVariant LAVA = FluidVariant.of(Fluids.LAVA);


    /**
     * Test-only source that simulates a full extraction, then returns only half
     * of the amount during the real extraction in the same root transaction.
     */
    private static final class MisbehavingFluidSource extends SingleFluidStorage {
        private int extractionCalls;

        private MisbehavingFluidSource(long initialAmount) {
            try (Transaction transaction = Transaction.openOuter()) {
                if (insert(WATER, initialAmount, transaction) != initialAmount) {
                    throw new IllegalStateException("Could not initialize adversarial fluid source");
                }
                transaction.commit();
            }
        }

        @Override
        protected long getCapacity(FluidVariant variant) {
            return BUCKET * 4L;
        }

        @Override
        public long extract(FluidVariant extractedVariant, long maxAmount, TransactionContext transaction) {
            extractionCalls++;
            long permittedAmount = extractionCalls == 2 ? maxAmount / 2L : maxAmount;
            return super.extract(extractedVariant, permittedAmount, transaction);
        }

        @Override
        protected void onFinalCommit() {
        }

        private int extractionCalls() {
            return extractionCalls;
        }

        private long amount() {
            return getAmount();
        }
    }


    /**
     * Test-only item handler that simulates the requested amount, accepts one
     * real extraction, then violates the contract on the next target.
     */
    private static final class MisbehavingItemSource extends SingleItemStorage {
        private int extractionCalls;

        private MisbehavingItemSource(long initialAmount) {
            try (Transaction transaction = Transaction.openOuter()) {
                long inserted = insert(ItemVariant.of(Items.IRON_INGOT), initialAmount, transaction);
                if (inserted != initialAmount) {
                    throw new IllegalStateException("Could not initialize adversarial item source");
                }
                transaction.commit();
            }
        }

        @Override
        protected long getCapacity(ItemVariant variant) {
            return 64L;
        }

        @Override
        public long extract(ItemVariant extractedVariant, long maxAmount, TransactionContext transaction) {
            extractionCalls++;
            long permittedAmount = extractionCalls == 3 ? maxAmount / 2L : maxAmount;
            return super.extract(extractedVariant, permittedAmount, transaction);
        }

        @Override
        protected void onFinalCommit() {
        }

        private int extractionCalls() {
            return extractionCalls;
        }

        private long amount() {
            return getAmount();
        }
    }

    /**
     * Test source that deliberately returns less energy on its second real extraction.
     */
    private static final class MisbehavingEnergySource extends SimpleEnergyStorage {
        private int extractionCalls;

        private MisbehavingEnergySource(long initialAmount) {
            super(2_000L, 2_000L, 2_000L);
            amount = initialAmount;
        }

        @Override
        public long extract(long maxAmount, TransactionContext transaction) {
            extractionCalls++;
            long permittedAmount = extractionCalls == 2 ? maxAmount / 2L : maxAmount;
            return super.extract(permittedAmount, transaction);
        }

        @Override
        protected void onFinalCommit() {
        }

        private int extractionCalls() {
            return extractionCalls;
        }
    }

    private static int energyPipeNextTargetIndex(EnergyPipeBlockEntity pipe) {
        try {
            Field field = EnergyPipeBlockEntity.class.getDeclaredField("nextTargetIndex");
            field.setAccessible(true);
            return field.getInt(pipe);
        } catch (ReflectiveOperationException exception) {
            throw new AssertionError("Could not inspect Energy Pipe round-robin state", exception);
        }
    }

    private static int getPipeSideValue(BlockState state, Direction side) {
        return switch (side) {
            case NORTH -> state.getValue(ItemPipeBlock.NORTH);
            case EAST -> state.getValue(ItemPipeBlock.EAST);
            case SOUTH -> state.getValue(ItemPipeBlock.SOUTH);
            case WEST -> state.getValue(ItemPipeBlock.WEST);
            case UP -> state.getValue(ItemPipeBlock.UP);
            case DOWN -> state.getValue(ItemPipeBlock.DOWN);
        };
    }

    private static long pipeCycleTime(ItemPipeBlockEntity pipe, long cycle) {
        return Math.floorMod(pipe.getBlockPos().hashCode(), ItemPipeBlockEntity.TRANSFER_INTERVAL_TICKS)
                + cycle * ItemPipeBlockEntity.TRANSFER_INTERVAL_TICKS;
    }

    @GameTest
    public void itemPipeTransferBackoffUsesUpstreamIntervalsAndResetsAfterSuccess(GameTestHelper helper) {
        PipeTransferBackoff backoff = new PipeTransferBackoff(100, 40, 3);

        helper.assertTrue(backoff.shouldAttempt(3, 5),
                "A pipe must first run on its stable position-based tick offset");
        helper.assertTrue(!backoff.shouldAttempt(4, 5),
                "The pipe must not run on every game tick when the interval is five ticks");
        backoff.recordAttempt(3, 5, false);
        backoff.recordAttempt(8, 5, false);

        helper.assertTrue(backoff.shouldAttempt(103, 5),
                "The pipe must resume checking after the configured 100-tick idle threshold");
        backoff.recordAttempt(103, 5, false);
        helper.assertTrue(!backoff.shouldAttempt(112, 5) && backoff.shouldAttempt(113, 5),
                "The first idle retry interval must double from five to ten ticks");

        backoff.recordAttempt(113, 5, false);
        helper.assertTrue(!backoff.shouldAttempt(132, 5) && backoff.shouldAttempt(133, 5),
                "The second idle retry interval must increase to twenty ticks");

        backoff.recordAttempt(133, 5, false);
        helper.assertTrue(!backoff.shouldAttempt(172, 5) && backoff.shouldAttempt(173, 5),
                "Idle retries must grow to the configured forty-tick maximum");

        backoff.recordAttempt(173, 5, true);
        helper.assertTrue(backoff.shouldAttempt(178, 5) && !backoff.shouldAttempt(174, 5),
                "A successful transfer must reset idle backoff and restore the normal interval");
        helper.succeed();
    }

    @GameTest
    public void basePlatingBlocksRegisterAndPopulateOriginalTag(GameTestHelper helper) {
        var platingTag = TagKey.create(Registries.ITEM, OritechFabric.id("plating"));

        helper.assertTrue(BuiltInRegistries.BLOCK.getValue(OritechFabric.id("copper_reinforced_plating"))
                        == OritechFabricContent.COPPER_REINFORCED_PLATING_BLOCK
                        && BuiltInRegistries.ITEM.getValue(OritechFabric.id("copper_reinforced_plating"))
                        == OritechFabricContent.COPPER_REINFORCED_PLATING_ITEM
                        && new ItemStack(OritechFabricContent.COPPER_REINFORCED_PLATING_ITEM).is(platingTag),
                "Copper Reinforced Plating must register and be included in the original plating item tag");
        helper.assertTrue(BuiltInRegistries.BLOCK.getValue(OritechFabric.id("iron_plating"))
                        == OritechFabricContent.IRON_PLATING_BLOCK
                        && BuiltInRegistries.ITEM.getValue(OritechFabric.id("iron_plating"))
                        == OritechFabricContent.IRON_PLATING_ITEM
                        && new ItemStack(OritechFabricContent.IRON_PLATING_ITEM).is(platingTag),
                "Iron Plating must register and be included in the original plating item tag");
        helper.assertTrue(BuiltInRegistries.BLOCK.getValue(OritechFabric.id("carbon_plating"))
                        == OritechFabricContent.CARBON_PLATING_BLOCK
                        && BuiltInRegistries.ITEM.getValue(OritechFabric.id("carbon_plating"))
                        == OritechFabricContent.CARBON_PLATING_ITEM
                        && new ItemStack(OritechFabricContent.CARBON_PLATING_ITEM).is(platingTag),
                "Carbon Plating must register and be included in the original plating item tag");
        helper.assertTrue(BuiltInRegistries.BLOCK.getValue(OritechFabric.id("nickel_plating"))
                        == OritechFabricContent.NICKEL_PLATING_BLOCK
                        && BuiltInRegistries.ITEM.getValue(OritechFabric.id("nickel_plating"))
                        == OritechFabricContent.NICKEL_PLATING_ITEM
                        && new ItemStack(OritechFabricContent.NICKEL_PLATING_ITEM).is(platingTag),
                "Nickel Plating must register and be included in the original plating item tag");
        helper.succeed();
    }

    @GameTest
    public void platingVariantsRegisterWithVanillaBlockTypesAndBlockItems(GameTestHelper helper) {
        assertPlatingVariant(helper, "copper_reinforced_plating_slab",
                OritechFabricContent.COPPER_REINFORCED_PLATING_SLAB_BLOCK,
                OritechFabricContent.COPPER_REINFORCED_PLATING_SLAB_ITEM, SlabBlock.class);
        assertPlatingVariant(helper, "copper_reinforced_plating_stairs",
                OritechFabricContent.COPPER_REINFORCED_PLATING_STAIRS_BLOCK,
                OritechFabricContent.COPPER_REINFORCED_PLATING_STAIRS_ITEM, StairBlock.class);
        assertPlatingVariant(helper, "copper_reinforced_plating_pressure_plate",
                OritechFabricContent.COPPER_REINFORCED_PLATING_PRESSURE_PLATE_BLOCK,
                OritechFabricContent.COPPER_REINFORCED_PLATING_PRESSURE_PLATE_ITEM, PressurePlateBlock.class);

        assertPlatingVariant(helper, "iron_plating_slab",
                OritechFabricContent.IRON_PLATING_SLAB_BLOCK,
                OritechFabricContent.IRON_PLATING_SLAB_ITEM, SlabBlock.class);
        assertPlatingVariant(helper, "iron_plating_stairs",
                OritechFabricContent.IRON_PLATING_STAIRS_BLOCK,
                OritechFabricContent.IRON_PLATING_STAIRS_ITEM, StairBlock.class);
        assertPlatingVariant(helper, "iron_plating_pressure_plate",
                OritechFabricContent.IRON_PLATING_PRESSURE_PLATE_BLOCK,
                OritechFabricContent.IRON_PLATING_PRESSURE_PLATE_ITEM, PressurePlateBlock.class);

        assertPlatingVariant(helper, "carbon_plating_slab",
                OritechFabricContent.CARBON_PLATING_SLAB_BLOCK,
                OritechFabricContent.CARBON_PLATING_SLAB_ITEM, SlabBlock.class);
        assertPlatingVariant(helper, "carbon_plating_stairs",
                OritechFabricContent.CARBON_PLATING_STAIRS_BLOCK,
                OritechFabricContent.CARBON_PLATING_STAIRS_ITEM, StairBlock.class);
        assertPlatingVariant(helper, "carbon_plating_pressure_plate",
                OritechFabricContent.CARBON_PLATING_PRESSURE_PLATE_BLOCK,
                OritechFabricContent.CARBON_PLATING_PRESSURE_PLATE_ITEM, PressurePlateBlock.class);

        assertPlatingVariant(helper, "nickel_plating_slab",
                OritechFabricContent.NICKEL_PLATING_SLAB_BLOCK,
                OritechFabricContent.NICKEL_PLATING_SLAB_ITEM, SlabBlock.class);
        assertPlatingVariant(helper, "nickel_plating_stairs",
                OritechFabricContent.NICKEL_PLATING_STAIRS_BLOCK,
                OritechFabricContent.NICKEL_PLATING_STAIRS_ITEM, StairBlock.class);
        assertPlatingVariant(helper, "nickel_plating_pressure_plate",
                OritechFabricContent.NICKEL_PLATING_PRESSURE_PLATE_BLOCK,
                OritechFabricContent.NICKEL_PLATING_PRESSURE_PLATE_ITEM, PressurePlateBlock.class);
        helper.succeed();
    }

    private static void assertPlatingVariant(
            GameTestHelper helper,
            String path,
            Block block,
            net.minecraft.world.item.Item item,
            Class<? extends Block> expectedBlockType) {
        helper.assertTrue(BuiltInRegistries.BLOCK.getValue(OritechFabric.id(path)) == block
                        && expectedBlockType.isInstance(block),
                "Plating variant block must be registered under oritech:" + path
                        + " with the expected vanilla block type");
        helper.assertTrue(BuiltInRegistries.ITEM.getValue(OritechFabric.id(path)) == item
                        && item instanceof net.minecraft.world.item.BlockItem,
                "Plating variant BlockItem must be registered under oritech:" + path);
    }

    @GameTest
    public void itemPipeVariantsRegisterAndPreserveTheirFamily(GameTestHelper helper) {
        helper.assertTrue(BuiltInRegistries.BLOCK.getValue(OritechFabric.id("framed_item_pipe"))
                        == OritechFabricContent.FRAMED_ITEM_PIPE_BLOCK
                        && BuiltInRegistries.ITEM.getValue(OritechFabric.id("framed_item_pipe"))
                        == OritechFabricContent.FRAMED_ITEM_PIPE_ITEM
                        && BuiltInRegistries.BLOCK.getValue(OritechFabric.id("framed_item_pipe_connection"))
                        == OritechFabricContent.FRAMED_ITEM_PIPE_CONNECTION_BLOCK,
                "Framed Item Pipe and its inventory interface must use their original registry IDs");
        helper.assertTrue(BuiltInRegistries.BLOCK.getValue(OritechFabric.id("transparent_item_pipe"))
                        == OritechFabricContent.TRANSPARENT_ITEM_PIPE_BLOCK
                        && BuiltInRegistries.ITEM.getValue(OritechFabric.id("transparent_item_pipe"))
                        == OritechFabricContent.TRANSPARENT_ITEM_PIPE_ITEM
                        && BuiltInRegistries.BLOCK.getValue(OritechFabric.id("transparent_item_pipe_connection"))
                        == OritechFabricContent.TRANSPARENT_ITEM_PIPE_CONNECTION_BLOCK,
                "Transparent Item Pipe and its inventory interface must use their original registry IDs");

        BlockPos framedInventory = new BlockPos(2, 2, 2);
        BlockPos framedPipe = framedInventory.south();
        helper.setBlock(framedInventory, Blocks.BARREL);
        helper.setBlock(framedPipe, OritechFabricContent.FRAMED_ITEM_PIPE_BLOCK);
        BlockPos absoluteFramedPipe = helper.absolutePos(framedPipe);
        helper.assertTrue(helper.getLevel().getBlockState(absoluteFramedPipe).is(
                        OritechFabricContent.FRAMED_ITEM_PIPE_CONNECTION_BLOCK)
                        && helper.getLevel().getBlockEntity(absoluteFramedPipe) instanceof ItemPipeBlockEntity,
                "Framed Item Pipe must promote to its own interface variant with the shared transport entity");
        helper.setBlock(framedInventory, Blocks.AIR);
        helper.assertTrue(helper.getLevel().getBlockState(absoluteFramedPipe).is(
                        OritechFabricContent.FRAMED_ITEM_PIPE_BLOCK),
                "Framed Item Pipe interface must demote to its framed normal segment when the inventory is removed");

        BlockPos transparentInventory = new BlockPos(6, 2, 2);
        BlockPos transparentPipe = transparentInventory.south();
        helper.setBlock(transparentInventory, Blocks.BARREL);
        helper.setBlock(transparentPipe, OritechFabricContent.TRANSPARENT_ITEM_PIPE_BLOCK);
        BlockPos absoluteTransparentPipe = helper.absolutePos(transparentPipe);
        helper.assertTrue(helper.getLevel().getBlockState(absoluteTransparentPipe).is(
                        OritechFabricContent.TRANSPARENT_ITEM_PIPE_CONNECTION_BLOCK)
                        && helper.getLevel().getBlockEntity(absoluteTransparentPipe) instanceof ItemPipeBlockEntity,
                "Transparent Item Pipe must promote to its own interface variant with the shared transport entity");
        helper.setBlock(transparentInventory, Blocks.AIR);
        helper.assertTrue(helper.getLevel().getBlockState(absoluteTransparentPipe).is(
                        OritechFabricContent.TRANSPARENT_ITEM_PIPE_BLOCK),
                "Transparent Item Pipe interface must demote to its transparent normal segment when the inventory is removed");

        var level = helper.getLevel();
        double thinWidth = ((ItemPipeBlock) OritechFabricContent.ITEM_PIPE_BLOCK).getShape(
                OritechFabricContent.ITEM_PIPE_BLOCK.defaultBlockState(), level,
                helper.absolutePos(new BlockPos(0, 0, 0)), CollisionContext.empty()).bounds().getXsize();
        double thickWidth = ((ItemPipeBlock) OritechFabricContent.TRANSPARENT_ITEM_PIPE_BLOCK).getShape(
                OritechFabricContent.TRANSPARENT_ITEM_PIPE_BLOCK.defaultBlockState(), level,
                helper.absolutePos(new BlockPos(0, 0, 0)), CollisionContext.empty()).bounds().getXsize();
        double framedWidth = ((ItemPipeBlock) OritechFabricContent.FRAMED_ITEM_PIPE_BLOCK).getShape(
                OritechFabricContent.FRAMED_ITEM_PIPE_BLOCK.defaultBlockState(), level,
                helper.absolutePos(new BlockPos(0, 0, 0)), CollisionContext.empty()).bounds().getXsize();
        helper.assertTrue(thinWidth < thickWidth && thickWidth < framedWidth && framedWidth == 1.0,
                "Pipe geometry must preserve the original thin, thick-transparent and full-cube framed shapes");
        helper.succeed();
    }

    @GameTest
    public void itemFilterActsAsDirectionalInventoryProxyAndAppliesWhitelistBlacklist(GameTestHelper helper) {
        BlockPos filterPos = new BlockPos(0, 1, 0);
        BlockPos backingPos = new BlockPos(1, 1, 0);
        helper.setBlock(backingPos, Blocks.BARREL);
        helper.setBlock(filterPos, OritechFabricContent.ITEM_FILTER_BLOCK.defaultBlockState()
                .setValue(BlockStateProperties.FACING, Direction.EAST));

        ItemFilterBlockEntity filter = helper.getBlockEntity(filterPos, ItemFilterBlockEntity.class);
        BarrelBlockEntity backing = helper.getBlockEntity(backingPos, BarrelBlockEntity.class);
        helper.assertTrue(filter != null && backing != null,
                "Item Filter placement must create its BlockEntity beside the backing barrel");

        Storage<ItemVariant> proxy = ItemStorage.SIDED.find(
                helper.getLevel(), helper.absolutePos(filterPos), Direction.UP);
        helper.assertTrue(proxy instanceof ItemFilterStorage,
                "Item Filter must expose its filtered Storage wrapper through Fabric ItemStorage");

        filter.setFilterSettings(new ItemFilterBlockEntity.FilterData(true, true, false,
                java.util.Map.of(0, new ItemStack(Items.IRON_INGOT))));
        try (Transaction transaction = Transaction.openOuter()) {
            long inserted = proxy.insert(ItemVariant.of(Items.IRON_INGOT), 4, transaction);
            helper.assertTrue(inserted == 4L,
                    "Whitelist must accept the configured item and forward insertion to the backing inventory");
            transaction.commit();
        }
        try (Transaction transaction = Transaction.openOuter()) {
            long inserted = proxy.insert(ItemVariant.of(Items.DIAMOND), 3, transaction);
            helper.assertTrue(inserted == 0L,
                    "Whitelist must reject items that are not present in its filter slots");
        }

        backing.setItem(1, new ItemStack(Items.DIAMOND, 5));
        try (Transaction transaction = Transaction.openOuter()) {
            long extracted = proxy.extract(ItemVariant.of(Items.DIAMOND), 2, transaction);
            helper.assertTrue(extracted == 2L,
                    "Item Filter must not apply its insertion rule to extraction from the backing inventory");
            transaction.commit();
        }
        helper.assertTrue(backing.getItem(1).getCount() == 3
                        && backing.getItem(0).getCount() == 4,
                "Accepted insertions and unfiltered extractions must mutate the backing barrel");

        filter.setFilterSettings(new ItemFilterBlockEntity.FilterData(false, false, false,
                java.util.Map.of(0, new ItemStack(Items.IRON_INGOT))));
        try (Transaction transaction = Transaction.openOuter()) {
            long blocked = proxy.insert(ItemVariant.of(Items.IRON_INGOT), 1, transaction);
            helper.assertTrue(blocked == 0L,
                    "Blacklist must reject its configured item");
        }
        try (Transaction transaction = Transaction.openOuter()) {
            long accepted = proxy.insert(ItemVariant.of(Items.DIAMOND), 2, transaction);
            helper.assertTrue(accepted == 2L,
                    "Blacklist must allow items that are not present in its filter slots");
            transaction.commit();
        }

        var saved = filter.saveWithFullMetadata(helper.getLevel().registryAccess());
        BlockEntity restoredEntity = BlockEntity.loadStatic(
                filter.getBlockPos(), filter.getBlockState(), saved, helper.getLevel().registryAccess());
        helper.assertTrue(restoredEntity instanceof ItemFilterBlockEntity,
                "Full BlockEntity metadata must recreate the Item Filter");
        ItemFilterBlockEntity.FilterData persisted =
                ((ItemFilterBlockEntity) restoredEntity).getFilterSettings();
        helper.assertTrue(!persisted.useWhitelist() && !persisted.useNbt()
                        && !persisted.useComponents()
                        && persisted.items().get(0).is(Items.IRON_INGOT),
                "Filter mode and configured item entries must survive serialization");
        helper.succeed();
    }

    @GameTest
    public void itemFilterItemIsRegisteredAndDropsCorrectly(GameTestHelper helper) {
        BlockPos filterPos = new BlockPos(1, 1, 1);
        helper.setBlock(filterPos, OritechFabricContent.ITEM_FILTER_BLOCK);

        helper.assertTrue(OritechFabricContent.ITEM_FILTER_ITEM instanceof BlockItem
                        && ((BlockItem) OritechFabricContent.ITEM_FILTER_ITEM).getBlock()
                        == OritechFabricContent.ITEM_FILTER_BLOCK,
                "Item Filter must have a registered BlockItem bound to its block");

        ItemFilterBlockEntity filter = helper.getBlockEntity(filterPos, ItemFilterBlockEntity.class);
        List<ItemStack> drops = Block.getDrops(
                filter.getBlockState(), helper.getLevel(), helper.absolutePos(filterPos), filter);
        helper.assertTrue(drops.size() == 1
                        && drops.get(0).is(OritechFabricContent.ITEM_FILTER_ITEM),
                "The curated Item Filter loot table must drop exactly its registered block item");
        helper.succeed();
    }

    @GameTest
    public void itemFilterOriginalCraftingRecipeAndAdvancementAreLoaded(GameTestHelper helper) {
        var server = helper.getLevel().getServer();
        var resourceManager = server.getResourceManager();

        helper.assertTrue(resourceManager.getResource(
                        OritechFabric.id("recipe/crafting/itemfilter.json")).isPresent(),
                "The original Item Filter crafting recipe must be copied into the runtime resource manager");
        helper.assertTrue(resourceManager.getResource(
                        OritechFabric.id("advancement/recipes/misc/crafting/itemfilter.json")).isPresent(),
                "The original Item Filter recipe advancement JSON must be copied into the runtime resource manager");

        var advancement = server.getAdvancements().get(
                OritechFabric.id("recipes/misc/crafting/itemfilter"));
        helper.assertTrue(advancement != null,
                "The original Item Filter recipe-unlock advancement must be loaded by the server");

        ItemStack processingUnit = new ItemStack(
                BuiltInRegistries.ITEM.getValue(OritechFabric.id("processing_unit")));
        helper.assertTrue(!processingUnit.isEmpty(),
                "The original Item Filter recipe processing_unit ingredient must be registered");

        // Exact upstream 3x3 pattern:
        // f f f
        // f c f
        // s b s
        // f/s = #minecraft:planks, c = processing_unit, b = #oritech:plating.
        CraftingInput input = CraftingInput.of(3, 3, List.of(
                new ItemStack(Items.OAK_PLANKS),
                new ItemStack(Items.OAK_PLANKS),
                new ItemStack(Items.OAK_PLANKS),
                new ItemStack(Items.OAK_PLANKS),
                processingUnit,
                new ItemStack(Items.OAK_PLANKS),
                new ItemStack(Items.OAK_PLANKS),
                new ItemStack(OritechFabricContent.IRON_PLATING_ITEM),
                new ItemStack(Items.OAK_PLANKS)));

        var recipe = helper.getLevel().recipeAccess()
                .getRecipeFor(RecipeType.CRAFTING, input, helper.getLevel())
                .orElse(null);
        helper.assertTrue(recipe != null,
                "Minecraft RecipeManager must find the original shaped Item Filter recipe for its upstream ingredient pattern");
        helper.assertTrue(recipe.value().matches(input, helper.getLevel()),
                "The loaded Item Filter recipe must accept the exact original shaped crafting input");

        ItemStack result = recipe.value().assemble(input);
        helper.assertTrue(result.is(OritechFabricContent.ITEM_FILTER_ITEM) && result.getCount() == 1,
                "The original shaped recipe must craft exactly one registered Item Filter block item");
        helper.succeed();
    }

    @GameTest
    public void originalIndustrialGlassRecipeAndLootAreAvailable(GameTestHelper helper) {
        var server = helper.getLevel().getServer();
        helper.assertTrue(server.getResourceManager().getResource(
                        OritechFabric.id("recipe/industrial_glass.json")).isPresent(),
                "The original industrial glass crafting recipe must be copied into the runtime resource manager");
        helper.assertTrue(server.getResourceManager().getResource(
                        OritechFabric.id("advancement/recipes/redstone/industrial_glass.json")).isPresent(),
                "The original industrial glass recipe advancement JSON must be present at runtime");
        helper.assertTrue(server.getAdvancements().get(
                        OritechFabric.id("recipes/redstone/industrial_glass")) != null,
                "The original industrial glass recipe-unlock advancement must be loaded by the server");

        CraftingInput input = CraftingInput.of(3, 3, List.of(
                new ItemStack(Items.GLASS),
                new ItemStack(item("steel_ingot")),
                new ItemStack(Items.GLASS),
                new ItemStack(item("steel_ingot")),
                new ItemStack(OritechFabricContent.IRON_PLATING_ITEM),
                new ItemStack(item("steel_ingot")),
                new ItemStack(Items.GLASS),
                new ItemStack(item("steel_ingot")),
                new ItemStack(Items.GLASS)));
        var recipe = helper.getLevel().recipeAccess()
                .getRecipeFor(RecipeType.CRAFTING, input, helper.getLevel())
                .orElse(null);
        helper.assertTrue(recipe != null && recipe.value().matches(input, helper.getLevel()),
                "The original industrial glass recipe must match its 3x3 upstream ingredient pattern");
        ItemStack result = recipe.value().assemble(input);
        helper.assertTrue(result.is(OritechFabricContent.INDUSTRIAL_GLASS_ITEM) && result.getCount() == 4,
                "Industrial glass recipe must produce four registered industrial glass blocks");

        BlockPos glassLocalPos = new BlockPos(1, 1, 1);
        helper.setBlock(glassLocalPos, OritechFabricContent.INDUSTRIAL_GLASS_BLOCK);
        BlockPos glassPos = helper.absolutePos(glassLocalPos);
        List<ItemStack> drops = Block.getDrops(
                helper.getLevel().getBlockState(glassPos), helper.getLevel(), glassPos, null);
        helper.assertTrue(drops.size() == 1 && drops.get(0).is(OritechFabricContent.INDUSTRIAL_GLASS_ITEM),
                "The original industrial glass loot table must drop its registered BlockItem");
        helper.succeed();
    }

    @GameTest
    public void allOriginalPaintRecipesAndAdvancementsAreLoaded(GameTestHelper helper) {
        var server = helper.getLevel().getServer();
        TagKey<Item> paintTag = TagKey.create(Registries.ITEM, OritechFabric.id("paint"));
        List<PaintRecipeCase> cases = List.of(
                new PaintRecipeCase("orange_paint", item("electrum_dust"), item("copper_dust"), OritechFabricContent.ORANGE_PAINT_ITEM),
                new PaintRecipeCase("diamond_paint", item("adamant_dust"), Items.CYAN_DYE, OritechFabricContent.DIAMOND_PAINT_ITEM),
                new PaintRecipeCase("camo_paint", item("biomass"), Items.GREEN_DYE, OritechFabricContent.CAMO_PAINT_ITEM),
                new PaintRecipeCase("fluxite_paint", item("fluxite"), Items.MAGENTA_DYE, OritechFabricContent.FLUXITE_PAINT_ITEM),
                new PaintRecipeCase("white_paint", item("quartz_dust"), Items.WHITE_DYE, OritechFabricContent.WHITE_PAINT_ITEM),
                new PaintRecipeCase("industrial_paint", OritechFabricContent.INDUSTRIAL_GLASS_ITEM, Items.YELLOW_DYE, OritechFabricContent.INDUSTRIAL_PAINT_ITEM),
                new PaintRecipeCase("netherite_paint", item("carbon_fibre_strands"), Items.NETHERITE_INGOT, OritechFabricContent.NETHERITE_PAINT_ITEM),
                new PaintRecipeCase("redstone_paint", Items.REDSTONE, Items.RED_DYE, OritechFabricContent.REDSTONE_PAINT_ITEM),
                new PaintRecipeCase("sculk_paint", item("enderic_compound"), Items.SCULK, OritechFabricContent.SCULK_PAINT_ITEM));

        Item plasticPlate = item("plastic_sheet");
        for (PaintRecipeCase paint : cases) {
            helper.assertTrue(server.getResourceManager().getResource(
                            OritechFabric.id("recipe/" + paint.name() + ".json")).isPresent(),
                    "Original paint recipe JSON must be available at runtime: " + paint.name());
            helper.assertTrue(server.getAdvancements().get(
                            OritechFabric.id("recipes/misc/" + paint.name())) != null,
                    "Original paint recipe advancement must be loaded: " + paint.name());
            helper.assertTrue(new ItemStack(paint.output()).is(paintTag),
                    "Every original paint cartridge must be present in #oritech:paint: " + paint.name());

            CraftingInput input = CraftingInput.of(3, 3, List.of(
                    ItemStack.EMPTY, new ItemStack(paint.dye()), ItemStack.EMPTY,
                    new ItemStack(plasticPlate), new ItemStack(paint.base()), new ItemStack(plasticPlate),
                    ItemStack.EMPTY, new ItemStack(paint.dye()), ItemStack.EMPTY));
            var recipe = helper.getLevel().recipeAccess()
                    .getRecipeFor(RecipeType.CRAFTING, input, helper.getLevel())
                    .orElse(null);
            helper.assertTrue(recipe != null && recipe.value().matches(input, helper.getLevel()),
                    "Original shaped paint recipe must match its exact upstream inputs: " + paint.name());
            ItemStack result = recipe.value().assemble(input);
            helper.assertTrue(result.is(paint.output()) && result.getCount() == 4,
                    "Original paint recipe must craft four registered cartridges: " + paint.name());
        }
        helper.succeed();
    }

    @GameTest
    public void allOriginalPaintCartridgesRecolorItemFilterAndConsumeOneEach(GameTestHelper helper) {
        BlockPos localPos = new BlockPos(1, 1, 1);
        helper.setBlock(localPos, OritechFabricContent.ITEM_FILTER_BLOCK.defaultBlockState()
                .setValue(ItemFilterBlock.COLOR, FabricPaintableBlock.ColorVariant.SCULK));
        BlockPos pos = helper.absolutePos(localPos);
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        player.setPos(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false);

        Item[] paints = {
                OritechFabricContent.ORANGE_PAINT_ITEM,
                OritechFabricContent.DIAMOND_PAINT_ITEM,
                OritechFabricContent.CAMO_PAINT_ITEM,
                OritechFabricContent.FLUXITE_PAINT_ITEM,
                OritechFabricContent.WHITE_PAINT_ITEM,
                OritechFabricContent.INDUSTRIAL_PAINT_ITEM,
                OritechFabricContent.NETHERITE_PAINT_ITEM,
                OritechFabricContent.REDSTONE_PAINT_ITEM,
                OritechFabricContent.SCULK_PAINT_ITEM
        };
        FabricPaintableBlock.ColorVariant[] variants = FabricPaintableBlock.ColorVariant.values();

        for (int i = 0; i < paints.length; i++) {
            ItemStack paintStack = new ItemStack(paints[i], 2);
            player.setItemInHand(InteractionHand.MAIN_HAND, paintStack);
            InteractionResult applied = paints[i].useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, hit));
            helper.assertTrue(applied == InteractionResult.SUCCESS
                            && helper.getLevel().getBlockState(pos).getValue(ItemFilterBlock.COLOR) == variants[i]
                            && player.getItemInHand(InteractionHand.MAIN_HAND).getCount() == 1,
                    "Applying " + variants[i].getSerializedName() + " paint must recolor the filter and consume exactly one cartridge");

            ItemStack sameColorStack = new ItemStack(paints[i], 2);
            player.setItemInHand(InteractionHand.MAIN_HAND, sameColorStack);
            InteractionResult sameColor = paints[i].useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, hit));
            helper.assertTrue(sameColor == InteractionResult.PASS
                            && player.getItemInHand(InteractionHand.MAIN_HAND).getCount() == 2,
                    "Applying an already-present paint color must pass without consuming a cartridge");
        }

        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(OritechFabricContent.DIAMOND_PAINT_ITEM));
        BlockPos stoneLocalPos = localPos.relative(Direction.EAST);
        helper.setBlock(stoneLocalPos, Blocks.STONE);
        BlockPos stonePos = helper.absolutePos(stoneLocalPos);
        BlockHitResult stoneHit = new BlockHitResult(Vec3.atCenterOf(stonePos), Direction.UP, stonePos, false);
        InteractionResult unsupported = OritechFabricContent.DIAMOND_PAINT_ITEM.useOn(
                new UseOnContext(player, InteractionHand.MAIN_HAND, stoneHit));
        helper.assertTrue(unsupported == InteractionResult.PASS
                        && player.getItemInHand(InteractionHand.MAIN_HAND).getCount() == 1,
                "Paint cartridges must pass through on blocks without the shared paintable state property");
        helper.succeed();
    }


    @GameTest
    public void allOriginalPaintCartridgesRecolorAssembledFoundryThroughMachineCoreAndPersistLinks(GameTestHelper helper) {
        BlockPos localPos = new BlockPos(1, 1, 1);
        helper.setBlock(localPos, OritechFabricContent.FOUNDRY_BLOCK.defaultBlockState());
        BlockPos foundryPos = helper.absolutePos(localPos);
        FoundryBlockEntity foundry = helper.getBlockEntity(localPos, FoundryBlockEntity.class);
        helper.assertTrue(foundry.supportRecoloring(),
                "Foundry must opt into the upstream ColorableMachine contract");

        List<BlockPos> requiredCores = foundry.getRequiredCorePositions();
        for (BlockPos corePos : requiredCores) {
            helper.getLevel().setBlockAndUpdate(corePos, OritechFabricContent.MACHINE_CORE_BLOCK.defaultBlockState());
        }
        BlockPos addonPos = foundry.getPotentialYieldAddonPositions().get(0);
        helper.getLevel().setBlockAndUpdate(addonPos, OritechFabricContent.MACHINE_YIELD_ADDON_BLOCK.defaultBlockState());
        helper.assertTrue(foundry.assembleMultiblock(helper.getLevel()),
                "Foundry must assemble from all three original Machine Core positions");
        helper.assertTrue(foundry.getConnectedCorePositions().equals(requiredCores)
                        && foundry.getConnectedPaintableAddons().equals(List.of(addonPos)),
                "Foundry must own its three cores and discover the first original addon socket");

        for (BlockPos corePos : requiredCores) {
            BlockState coreState = helper.getLevel().getBlockState(corePos);
            FabricMachineCoreBlockEntity core =
                    (FabricMachineCoreBlockEntity) helper.getLevel().getBlockEntity(corePos);
            helper.assertTrue(coreState.getValue(FabricMachineCoreBlock.USED)
                            && core.getControllerPos().equals(foundryPos),
                    "Every assembled Foundry core must be USED and linked to the controller");
        }

        foundry.assignColor(FabricPaintableBlock.ColorVariant.SCULK);
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        BlockPos interactionCorePos = requiredCores.get(0);
        player.setPos(interactionCorePos.getX() + 0.5, interactionCorePos.getY() + 0.5, interactionCorePos.getZ() + 0.5);
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(interactionCorePos), Direction.UP, interactionCorePos, false);
        Item[] paints = {
                OritechFabricContent.ORANGE_PAINT_ITEM,
                OritechFabricContent.DIAMOND_PAINT_ITEM,
                OritechFabricContent.CAMO_PAINT_ITEM,
                OritechFabricContent.FLUXITE_PAINT_ITEM,
                OritechFabricContent.WHITE_PAINT_ITEM,
                OritechFabricContent.INDUSTRIAL_PAINT_ITEM,
                OritechFabricContent.NETHERITE_PAINT_ITEM,
                OritechFabricContent.REDSTONE_PAINT_ITEM,
                OritechFabricContent.SCULK_PAINT_ITEM
        };
        FabricPaintableBlock.ColorVariant[] variants = FabricPaintableBlock.ColorVariant.values();

        for (int i = 0; i < paints.length; i++) {
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(paints[i], 2));
            InteractionResult applied = paints[i].useOn(
                    new UseOnContext(player, InteractionHand.MAIN_HAND, hit));
            helper.assertTrue(applied == InteractionResult.SUCCESS
                            && foundry.getCurrentColor() == variants[i]
                            && helper.getLevel().getBlockState(addonPos).getValue(FabricPaintableBlock.COLOR) == variants[i]
                            && player.getItemInHand(InteractionHand.MAIN_HAND).getCount() == 1,
                    "Painting through a USED Foundry core must recolor the machine and its linked Yield Addon to "
                            + variants[i].getSerializedName());

            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(paints[i], 2));
            InteractionResult sameColor = paints[i].useOn(
                    new UseOnContext(player, InteractionHand.MAIN_HAND, hit));
            helper.assertTrue(sameColor == InteractionResult.PASS
                            && player.getItemInHand(InteractionHand.MAIN_HAND).getCount() == 2,
                    "Reapplying Foundry's current " + variants[i].getSerializedName()
                            + " color must not consume a cartridge");
        }

        var saved = foundry.saveWithFullMetadata(helper.getLevel().registryAccess());
        BlockEntity restoredEntity = BlockEntity.loadStatic(
                foundryPos, foundry.getBlockState(), saved, helper.getLevel().registryAccess());
        helper.assertTrue(restoredEntity instanceof FoundryBlockEntity
                        && ((FoundryBlockEntity) restoredEntity).getCurrentColor() == FabricPaintableBlock.ColorVariant.SCULK
                        && ((FoundryBlockEntity) restoredEntity).getConnectedCorePositions().equals(requiredCores)
                        && ((FoundryBlockEntity) restoredEntity).getConnectedPaintableAddons().equals(List.of(addonPos)),
                "Foundry must persist color, three core links and the Yield Addon link");
        helper.succeed();
    }

    @GameTest
    public void allOriginalPaintCartridgesRecolorConnectedYieldAddonThroughMachineCore(GameTestHelper helper) {
        BlockPos forgeLocalPos = new BlockPos(1, 1, 1);
        helper.setBlock(forgeLocalPos, OritechFabricContent.FRAGMENT_FORGE_BLOCK.defaultBlockState());

        BlockPos forgePos = helper.absolutePos(forgeLocalPos);
        FragmentForgeBlockEntity forge = helper.getBlockEntity(forgeLocalPos, FragmentForgeBlockEntity.class);
        BlockPos addonPos = forge.getPotentialYieldAddonPositions().get(2);
        helper.getLevel().setBlockAndUpdate(addonPos,
                OritechFabricContent.MACHINE_YIELD_ADDON_BLOCK.defaultBlockState()
                        .setValue(FabricPaintableBlock.COLOR, FabricPaintableBlock.ColorVariant.SCULK));
        List<BlockPos> requiredCorePositions = forge.getRequiredCorePositions();
        helper.assertTrue(requiredCorePositions.size() == 7,
                "Fragment Forge must expose exactly seven orientation-adjusted core positions");

        for (BlockPos corePos : requiredCorePositions) {
            helper.getLevel().setBlockAndUpdate(corePos,
                    OritechFabricContent.MACHINE_CORE_BLOCK.defaultBlockState());
        }
        helper.assertTrue(forge.assembleMultiblock(helper.getLevel()),
                "Fragment Forge must assemble through its normal seven-core lifecycle");
        helper.assertTrue(helper.getBlockState(forgeLocalPos).getValue(FragmentForgeBlock.ASSEMBLED),
                "Fragment Forge must enter its assembled state after linking all seven cores");

        BlockPos interactionCorePos = forgePos.above();
        helper.assertTrue(requiredCorePositions.contains(interactionCorePos),
                "The interaction target must be one of the seven assembled cores");
        for (BlockPos corePos : requiredCorePositions) {
            BlockState state = helper.getLevel().getBlockState(corePos);
            FabricMachineCoreBlockEntity core = (FabricMachineCoreBlockEntity) helper.getLevel().getBlockEntity(corePos);
            helper.assertTrue(state.getValue(FabricMachineCoreBlock.USED)
                            && core != null && core.getControllerPos().equals(forgePos),
                    "Every assembled core must be marked USED and persist its owning Fragment Forge position");
        }

        helper.assertTrue(forge.getConnectedPaintableAddons().equals(List.of(addonPos)),
                "The assembled Fragment Forge must discover its connected paintable Yield Addon");
        FabricMachineYieldAddonBlockEntity addon = (FabricMachineYieldAddonBlockEntity)
                helper.getLevel().getBlockEntity(addonPos);
        helper.assertTrue(addon.getControllerPos().equals(forgePos)
                        && helper.getLevel().getBlockState(addonPos).getValue(FabricMachineYieldAddonBlock.ADDON_USED),
                "Assembly must persist the addon-to-controller link and mark the addon as used");

        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        player.setPos(interactionCorePos.getX() + 0.5, interactionCorePos.getY() + 0.5, interactionCorePos.getZ() + 0.5);
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(interactionCorePos), Direction.UP, interactionCorePos, false);
        Item[] paints = {
                OritechFabricContent.ORANGE_PAINT_ITEM,
                OritechFabricContent.DIAMOND_PAINT_ITEM,
                OritechFabricContent.CAMO_PAINT_ITEM,
                OritechFabricContent.FLUXITE_PAINT_ITEM,
                OritechFabricContent.WHITE_PAINT_ITEM,
                OritechFabricContent.INDUSTRIAL_PAINT_ITEM,
                OritechFabricContent.NETHERITE_PAINT_ITEM,
                OritechFabricContent.REDSTONE_PAINT_ITEM,
                OritechFabricContent.SCULK_PAINT_ITEM
        };
        FabricPaintableBlock.ColorVariant[] variants = FabricPaintableBlock.ColorVariant.values();

        for (int i = 0; i < paints.length; i++) {
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(paints[i], 2));
            InteractionResult applied = paints[i].useOn(
                    new UseOnContext(player, InteractionHand.MAIN_HAND, hit));
            helper.assertTrue(applied == InteractionResult.SUCCESS
                            && forge.getCurrentColor() == variants[i]
                    && helper.getLevel().getBlockState(addonPos).getValue(FabricPaintableBlock.COLOR) == variants[i]
                            && player.getItemInHand(InteractionHand.MAIN_HAND).getCount() == 1,
                    "Painting through an assembled Machine Core must recolor the connected addon and consume one cartridge");

            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(paints[i], 2));
            InteractionResult sameColor = paints[i].useOn(
                    new UseOnContext(player, InteractionHand.MAIN_HAND, hit));
            helper.assertTrue(sameColor == InteractionResult.PASS
                            && player.getItemInHand(InteractionHand.MAIN_HAND).getCount() == 2,
                    "Reapplying the current color through the assembled core must pass without consuming a cartridge");
        }
        helper.succeed();
    }

    @GameTest
    public void foundryPlacesThreeCoresFromMainHandBeforeAssemblingOnEmptyHandInteraction(GameTestHelper helper) {
        BlockPos localPos = new BlockPos(1, 1, 1);
        helper.setBlock(localPos, OritechFabricContent.FOUNDRY_BLOCK.defaultBlockState());
        BlockPos foundryPos = helper.absolutePos(localPos);
        FoundryBlockEntity foundry = helper.getBlockEntity(localPos, FoundryBlockEntity.class);
        List<BlockPos> requiredCores = foundry.getRequiredCorePositions();
        // makeMockServerPlayerInLevel() is always creative in Minecraft 26.1.2;
        // use survival so the test verifies the original core-item consumption behavior.
        var player = helper.makeMockPlayer(net.minecraft.world.level.GameType.SURVIVAL);
        helper.assertTrue(!player.isCreative(),
                "The Foundry interaction test player must have survival inventory semantics");
        player.setPos(foundryPos.getX() + 0.5, foundryPos.getY() + 0.5, foundryPos.getZ() + 0.5);
        player.setItemInHand(InteractionHand.MAIN_HAND,
                new ItemStack(OritechFabricContent.MACHINE_CORE_ITEM, 3));
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(foundryPos), Direction.UP, foundryPos, false);

        for (int i = 0; i < requiredCores.size(); i++) {
            InteractionResult result = ((FoundryBlock) OritechFabricContent.FOUNDRY_BLOCK).useItemOn(
                    player.getItemInHand(InteractionHand.MAIN_HAND),
                    helper.getLevel().getBlockState(foundryPos), helper.getLevel(), foundryPos,
                    player, InteractionHand.MAIN_HAND, hit);
            helper.assertTrue(result == InteractionResult.SUCCESS
                            && helper.getLevel().getBlockState(requiredCores.get(i)).getBlock()
                            == OritechFabricContent.MACHINE_CORE_BLOCK
                            && player.getItemInHand(InteractionHand.MAIN_HAND).getCount() == 2 - i,
                    "Empty-hand Foundry interaction must place and consume one held core into socket " + i);
            helper.assertTrue(!helper.getBlockState(localPos).getValue(FoundryBlock.ASSEMBLED),
                    "Foundry must remain unassembled while its final core is being placed");
        }

        helper.assertTrue(player.getItemInHand(InteractionHand.MAIN_HAND).isEmpty(),
                "The third core placement must empty the consumed main-hand stack");
        InteractionResult assembled = ((FoundryBlock) OritechFabricContent.FOUNDRY_BLOCK).useWithoutItem(
                helper.getLevel().getBlockState(foundryPos), helper.getLevel(), foundryPos, player, hit);
        helper.assertTrue(assembled == InteractionResult.SUCCESS
                        && helper.getLevel().getBlockState(foundryPos).getValue(FoundryBlock.ASSEMBLED)
                        && foundry.getConnectedCorePositions().equals(requiredCores),
                "The next empty-hand interaction must assemble the complete three-core Foundry");
        helper.succeed();
    }

    @GameTest
    public void foundryRejectsIncompleteStructureWithoutMutatingAnyCore(GameTestHelper helper) {
        BlockPos localPos = new BlockPos(1, 1, 1);
        helper.setBlock(localPos, OritechFabricContent.FOUNDRY_BLOCK.defaultBlockState());
        BlockPos foundryPos = helper.absolutePos(localPos);
        FoundryBlockEntity foundry = helper.getBlockEntity(localPos, FoundryBlockEntity.class);
        List<BlockPos> cores = foundry.getRequiredCorePositions();
        ItemStack unassembledInput = new ItemStack(Items.DIAMOND);
        helper.assertTrue(!foundry.insertInput(helper.getLevel(), unassembledInput)
                        && unassembledInput.getCount() == 1
                        && !foundry.getAutomationInventory().canPlaceItem(0, unassembledInput),
                "An unassembled Foundry must reject manual and automated recipe inputs");

        for (int i = 0; i < cores.size() - 1; i++) {
            helper.getLevel().setBlockAndUpdate(cores.get(i), OritechFabricContent.MACHINE_CORE_BLOCK.defaultBlockState());
        }
        helper.assertTrue(!foundry.assembleMultiblock(helper.getLevel()),
                "Foundry assembly must reject a structure missing any original core");
        helper.assertTrue(!helper.getBlockState(localPos).getValue(FoundryBlock.ASSEMBLED)
                        && foundry.getConnectedCorePositions().isEmpty(),
                "Rejected assembly must not mark the controller assembled or record partial links");
        for (int i = 0; i < cores.size() - 1; i++) {
            BlockState state = helper.getLevel().getBlockState(cores.get(i));
            FabricMachineCoreBlockEntity core =
                    (FabricMachineCoreBlockEntity) helper.getLevel().getBlockEntity(cores.get(i));
            helper.assertTrue(!state.getValue(FabricMachineCoreBlock.USED)
                            && core.getControllerPos().equals(cores.get(i)),
                    "Rejected assembly must leave each existing Machine Core untouched");
        }

        helper.getLevel().setBlockAndUpdate(cores.getLast(), OritechFabricContent.MACHINE_CORE_BLOCK.defaultBlockState());
        helper.assertTrue(foundry.assembleMultiblock(helper.getLevel())
                        && helper.getBlockState(localPos).getValue(FoundryBlock.ASSEMBLED)
                        && foundry.getConnectedCorePositions().equals(cores),
                "Adding the final core must allow complete Foundry assembly");
        helper.assertTrue(foundry.insertInput(helper.getLevel(), unassembledInput)
                        && unassembledInput.isEmpty()
                        && foundry.getAutomationInventory().canPlaceItem(0, new ItemStack(Items.IRON_INGOT)),
                "An assembled Foundry must accept manual and automated recipe inputs");
        helper.succeed();
    }

    @GameTest
    public void foundryCoreAndAddonSocketsRotateForAllHorizontalFacings(GameTestHelper helper) {
        BlockPos localPos = new BlockPos(1, 1, 1);
        helper.setBlock(localPos, OritechFabricContent.FOUNDRY_BLOCK.defaultBlockState());
        BlockPos foundryPos = helper.absolutePos(localPos);
        FoundryBlockEntity foundry = helper.getBlockEntity(localPos, FoundryBlockEntity.class);

        Direction[] facings = {Direction.NORTH, Direction.WEST, Direction.SOUTH, Direction.EAST};
        List<List<BlockPos>> expectedCores = List.of(
                List.of(new BlockPos(1, 0, 0), new BlockPos(0, 1, 0), new BlockPos(1, 1, 0)),
                List.of(new BlockPos(0, 0, -1), new BlockPos(0, 1, 0), new BlockPos(0, 1, -1)),
                List.of(new BlockPos(-1, 0, 0), new BlockPos(0, 1, 0), new BlockPos(-1, 1, 0)),
                List.of(new BlockPos(0, 0, 1), new BlockPos(0, 1, 0), new BlockPos(0, 1, 1))
        );
        List<List<BlockPos>> expectedAddons = List.of(
                List.of(new BlockPos(-1, 0, 0), new BlockPos(2, 0, 0)),
                List.of(new BlockPos(0, 0, 1), new BlockPos(0, 0, -2)),
                List.of(new BlockPos(1, 0, 0), new BlockPos(-2, 0, 0)),
                List.of(new BlockPos(0, 0, -1), new BlockPos(0, 0, 2))
        );

        for (int i = 0; i < facings.length; i++) {
            BlockState state = helper.getLevel().getBlockState(foundryPos)
                    .setValue(BlockStateProperties.HORIZONTAL_FACING, facings[i]);
            helper.getLevel().setBlockAndUpdate(foundryPos, state);
            helper.assertTrue(foundry.getRequiredCorePositions().equals(
                            expectedCores.get(i).stream().map(foundryPos::offset).toList()),
                    "Foundry's three original core offsets must rotate correctly for " + facings[i]);
            helper.assertTrue(foundry.getPotentialYieldAddonPositions().equals(
                            expectedAddons.get(i).stream().map(foundryPos::offset).toList()),
                    "Foundry's two original addon offsets must rotate correctly for " + facings[i]);
        }
        helper.succeed();
    }

    @GameTest
    public void foundryBrokenCoreAndControllerReleaseAllRemainingLinks(GameTestHelper helper) {
        BlockPos localPos = new BlockPos(1, 1, 1);
        helper.setBlock(localPos, OritechFabricContent.FOUNDRY_BLOCK.defaultBlockState());
        BlockPos foundryPos = helper.absolutePos(localPos);
        FoundryBlockEntity foundry = helper.getBlockEntity(localPos, FoundryBlockEntity.class);
        List<BlockPos> cores = foundry.getRequiredCorePositions();
        BlockPos addonPos = foundry.getPotentialYieldAddonPositions().get(0);
        for (BlockPos corePos : cores) {
            helper.getLevel().setBlockAndUpdate(corePos, OritechFabricContent.MACHINE_CORE_BLOCK.defaultBlockState());
        }
        helper.getLevel().setBlockAndUpdate(addonPos, OritechFabricContent.MACHINE_YIELD_ADDON_BLOCK.defaultBlockState());
        helper.assertTrue(foundry.assembleMultiblock(helper.getLevel()),
                "Teardown fixture must assemble the complete Foundry");
        helper.assertTrue(helper.getLevel().getBlockState(addonPos)
                        .getValue(FabricMachineYieldAddonBlock.ADDON_USED),
                "Foundry assembly must link the Yield Addon in its original socket");

        helper.getLevel().destroyBlock(cores.get(0), false);
        helper.assertTrue(!helper.getLevel().getBlockState(foundryPos).getValue(FoundryBlock.ASSEMBLED)
                        && foundry.getConnectedCorePositions().isEmpty()
                        && foundry.getConnectedPaintableAddons().isEmpty(),
                "Breaking one used core must disassemble the Foundry and clear both controller link lists");
        for (int i = 1; i < cores.size(); i++) {
            BlockPos corePos = cores.get(i);
            BlockState state = helper.getLevel().getBlockState(corePos);
            FabricMachineCoreBlockEntity core =
                    (FabricMachineCoreBlockEntity) helper.getLevel().getBlockEntity(corePos);
            helper.assertTrue(!state.getValue(FabricMachineCoreBlock.USED)
                            && core.getControllerPos().equals(corePos),
                    "Breaking one core must release every surviving core");
        }
        FabricMachineYieldAddonBlockEntity addon =
                (FabricMachineYieldAddonBlockEntity) helper.getLevel().getBlockEntity(addonPos);
        helper.assertTrue(!helper.getLevel().getBlockState(addonPos).getValue(FabricMachineYieldAddonBlock.ADDON_USED)
                        && addon.getControllerPos().equals(addonPos),
                "Core break teardown must release the attached Yield Addon");

        helper.getLevel().setBlockAndUpdate(cores.get(0), OritechFabricContent.MACHINE_CORE_BLOCK.defaultBlockState());
        helper.assertTrue(foundry.assembleMultiblock(helper.getLevel()),
                "Foundry must be reassemblable after all prior links were released");
        helper.getLevel().destroyBlock(foundryPos, false);
        for (BlockPos corePos : cores) {
            BlockState state = helper.getLevel().getBlockState(corePos);
            FabricMachineCoreBlockEntity core =
                    (FabricMachineCoreBlockEntity) helper.getLevel().getBlockEntity(corePos);
            helper.assertTrue(!state.getValue(FabricMachineCoreBlock.USED)
                            && core.getControllerPos().equals(corePos),
                    "Breaking the controller must release every remaining Machine Core");
        }
        helper.assertTrue(!helper.getLevel().getBlockState(addonPos).getValue(FabricMachineYieldAddonBlock.ADDON_USED)
                        && addon.getControllerPos().equals(addonPos),
                "Breaking the controller must also release its linked Yield Addon");
        helper.succeed();
    }

    @GameTest
    public void fragmentForgeCoreAndYieldAddonControllerLinksSurviveSaveLoad(GameTestHelper helper) {
        BlockPos forgeLocalPos = new BlockPos(1, 1, 1);
        helper.setBlock(forgeLocalPos, OritechFabricContent.FRAGMENT_FORGE_BLOCK.defaultBlockState());

        BlockPos forgePos = helper.absolutePos(forgeLocalPos);
        FragmentForgeBlockEntity forge = helper.getBlockEntity(forgeLocalPos, FragmentForgeBlockEntity.class);
        BlockPos addonPos = forge.getPotentialYieldAddonPositions().get(2);
        helper.getLevel().setBlockAndUpdate(addonPos,
                OritechFabricContent.MACHINE_YIELD_ADDON_BLOCK.defaultBlockState()
                        .setValue(FabricPaintableBlock.COLOR, FabricPaintableBlock.ColorVariant.FLUXITE));
        List<BlockPos> requiredCores = forge.getRequiredCorePositions();
        helper.assertTrue(requiredCores.size() == 7,
                "Fragment Forge must define seven original multiblock core positions");
        for (BlockPos corePos : requiredCores) {
            helper.getLevel().setBlockAndUpdate(corePos, OritechFabricContent.MACHINE_CORE_BLOCK.defaultBlockState());
        }
        helper.assertTrue(forge.assembleMultiblock(helper.getLevel()),
                "The persistence fixture must assemble using the normal Fragment Forge lifecycle");
        forge.assignColor(FabricPaintableBlock.ColorVariant.FLUXITE);

        List<BlockPos> connectedCores = forge.getConnectedCorePositions();
        List<BlockPos> connectedAddons = forge.getConnectedPaintableAddons();
        helper.assertTrue(connectedCores.equals(requiredCores)
                        && connectedAddons.equals(List.of(addonPos)),
                "The live controller must own all seven core links and the discovered Yield Addon link");

        BlockPos corePos = forgePos.above();
        FabricMachineCoreBlockEntity core = (FabricMachineCoreBlockEntity) helper.getLevel().getBlockEntity(corePos);
        FabricMachineYieldAddonBlockEntity addon =
                (FabricMachineYieldAddonBlockEntity) helper.getLevel().getBlockEntity(addonPos);
        helper.assertTrue(core != null && addon != null
                        && core.getControllerPos().equals(forgePos)
                        && addon.getControllerPos().equals(forgePos),
                "The live core and addon must both point to the Fragment Forge controller");

        var forgeTag = forge.saveWithFullMetadata(helper.getLevel().registryAccess());
        BlockEntity restoredForgeEntity = BlockEntity.loadStatic(
                forgePos, forge.getBlockState(), forgeTag, helper.getLevel().registryAccess());
        helper.assertTrue(restoredForgeEntity instanceof FragmentForgeBlockEntity,
                "Full metadata must recreate the Fragment Forge controller");
        FragmentForgeBlockEntity restoredForge = (FragmentForgeBlockEntity) restoredForgeEntity;
        helper.assertTrue(restoredForge.getConnectedCorePositions().equals(connectedCores)
                        && restoredForge.getConnectedPaintableAddons().equals(connectedAddons)
                        && restoredForge.getCurrentColor() == FabricPaintableBlock.ColorVariant.FLUXITE,
                "Fragment Forge must restore core/addon links and its serialized machine color");

        for (BlockPos connectedCorePos : connectedCores) {
            FabricMachineCoreBlockEntity originalCore = (FabricMachineCoreBlockEntity)
                    helper.getLevel().getBlockEntity(connectedCorePos);
            var coreTag = originalCore.saveWithFullMetadata(helper.getLevel().registryAccess());
            BlockEntity restoredCoreEntity = BlockEntity.loadStatic(
                    connectedCorePos, originalCore.getBlockState(), coreTag, helper.getLevel().registryAccess());
            helper.assertTrue(restoredCoreEntity instanceof FabricMachineCoreBlockEntity
                            && ((FabricMachineCoreBlockEntity) restoredCoreEntity).getControllerPos().equals(forgePos),
                    "Every Machine Core must restore its controller offset after save/load");
        }

        var addonTag = addon.saveWithFullMetadata(helper.getLevel().registryAccess());
        BlockEntity restoredAddonEntity = BlockEntity.loadStatic(
                addonPos, addon.getBlockState(), addonTag, helper.getLevel().registryAccess());
        helper.assertTrue(restoredAddonEntity instanceof FabricMachineYieldAddonBlockEntity
                        && ((FabricMachineYieldAddonBlockEntity) restoredAddonEntity).getControllerPos().equals(forgePos),
                "Yield Addon must restore its controller offset after save/load");
        helper.assertTrue(((FabricMachineYieldAddonBlockEntity) restoredAddonEntity).getBlockPos().equals(addonPos),
                "Restored addon position must remain the original world position");
        helper.succeed();
    }

    @GameTest
    public void fragmentForgeCoreAndAddonSocketsRotateForAllHorizontalFacings(GameTestHelper helper) {
        BlockPos localPos = new BlockPos(1, 1, 1);
        helper.setBlock(localPos, OritechFabricContent.FRAGMENT_FORGE_BLOCK.defaultBlockState());
        BlockPos forgePos = helper.absolutePos(localPos);
        FragmentForgeBlockEntity forge = helper.getBlockEntity(localPos, FragmentForgeBlockEntity.class);

        Direction[] facings = { Direction.NORTH, Direction.WEST, Direction.SOUTH, Direction.EAST };
        List<List<BlockPos>> expectedAddonOffsets = List.of(
                List.of(new BlockPos(2, 0, 0), new BlockPos(2, 0, 1), new BlockPos(0, 0, 2),
                        new BlockPos(-1, 0, 1), new BlockPos(1, 0, -1)),
                List.of(new BlockPos(0, 0, -2), new BlockPos(1, 0, -2), new BlockPos(2, 0, 0),
                        new BlockPos(1, 0, 1), new BlockPos(-1, 0, -1)),
                List.of(new BlockPos(-2, 0, 0), new BlockPos(-2, 0, -1), new BlockPos(0, 0, -2),
                        new BlockPos(1, 0, -1), new BlockPos(-1, 0, 1)),
                List.of(new BlockPos(0, 0, 2), new BlockPos(-1, 0, 2), new BlockPos(-2, 0, 0),
                        new BlockPos(-1, 0, -1), new BlockPos(1, 0, 1))
        );
        List<List<BlockPos>> expectedCoreOffsets = List.of(
                List.of(new BlockPos(0, 1, 0), new BlockPos(1, 0, 0), new BlockPos(1, 1, 0),
                        new BlockPos(1, 0, 1), new BlockPos(1, 1, 1), new BlockPos(0, 0, 1),
                        new BlockPos(0, 1, 1)),
                List.of(new BlockPos(0, 1, 0), new BlockPos(0, 0, -1), new BlockPos(0, 1, -1),
                        new BlockPos(1, 0, -1), new BlockPos(1, 1, -1), new BlockPos(1, 0, 0),
                        new BlockPos(1, 1, 0)),
                List.of(new BlockPos(0, 1, 0), new BlockPos(-1, 0, 0), new BlockPos(-1, 1, 0),
                        new BlockPos(-1, 0, -1), new BlockPos(-1, 1, -1), new BlockPos(0, 0, -1),
                        new BlockPos(0, 1, -1)),
                List.of(new BlockPos(0, 1, 0), new BlockPos(0, 0, 1), new BlockPos(0, 1, 1),
                        new BlockPos(-1, 0, 1), new BlockPos(-1, 1, 1), new BlockPos(-1, 0, 0),
                        new BlockPos(-1, 1, 0))
        );

        for (int i = 0; i < facings.length; i++) {
            BlockState oriented = helper.getLevel().getBlockState(forgePos)
                    .setValue(BlockStateProperties.HORIZONTAL_FACING, facings[i]);
            helper.getLevel().setBlockAndUpdate(forgePos, oriented);
            List<BlockPos> expectedAddons = expectedAddonOffsets.get(i).stream().map(forgePos::offset).toList();
            List<BlockPos> expectedCores = expectedCoreOffsets.get(i).stream().map(forgePos::offset).toList();
            helper.assertTrue(forge.getPotentialYieldAddonPositions().equals(expectedAddons),
                    "Fragment Forge addon sockets must match original " + facings[i] + " geometry");
            helper.assertTrue(forge.getRequiredCorePositions().equals(expectedCores),
                    "Fragment Forge cores must match original " + facings[i] + " geometry");
        }
        helper.succeed();
    }

    @GameTest
    public void smartSplitterClosedSideBecomesInputOnlyAfterRootTransactionCommit(GameTestHelper helper) {
        BlockPos localPos = new BlockPos(1, 1, 1);
        helper.setBlock(localPos, OritechFabricContent.SMART_SPLITTER_BLOCK);
        BlockPos pos = helper.absolutePos(localPos);
        SmartSplitterBlockEntity splitter = helper.getBlockEntity(localPos, SmartSplitterBlockEntity.class);
        SingleSlotStorage<ItemVariant> north = splitter.getStorage(Direction.NORTH);
        ItemVariant diamonds = ItemVariant.of(new ItemStack(Items.DIAMOND));

        try (Transaction transaction = Transaction.openOuter()) {
            helper.assertTrue(north.insert(diamonds, 3, transaction) == 3,
                    "A CLOSED horizontal side must accept an insertion");
            helper.assertTrue(splitter.hasPendingInputSide(Direction.NORTH),
                    "Insertion through CLOSED must be staged in the transaction journal");
            helper.assertTrue(helper.getLevel().getBlockState(pos).getValue(SmartSplitterBlock.NORTH)
                            == SmartSplitterBlock.SideMode.CLOSED,
                    "The blockstate must remain CLOSED before the root transaction commits");
            transaction.commit();
        }

        helper.assertTrue(helper.getLevel().getBlockState(pos).getValue(SmartSplitterBlock.NORTH)
                        == SmartSplitterBlock.SideMode.INPUT
                        && !splitter.hasPendingInputSide(Direction.NORTH),
                "Root commit must apply INPUT and clear the pending input-side journal");
        helper.assertTrue(splitter.getStoredStack().getCount() == 3,
                "Committed insertion must store all three diamonds");

        try (Transaction transaction = Transaction.openOuter()) {
            helper.assertTrue(north.insert(diamonds, 2, transaction) == 2,
                    "A side already marked INPUT must continue to accept matching items");
            helper.assertTrue(splitter.getStoredStack().getCount() == 5,
                    "The uncommitted storage view must include the staged insertion");
            // Deliberately do not commit: closing the transaction must roll everything back.
        }

        helper.assertTrue(splitter.getStoredStack().getCount() == 3
                        && helper.getLevel().getBlockState(pos).getValue(SmartSplitterBlock.NORTH)
                                == SmartSplitterBlock.SideMode.INPUT,
                "Rollback must restore the inventory and keep the previously committed INPUT state");
        helper.succeed();
    }

    @GameTest
    public void smartSplitterRollbackLeavesClosedSideClosedAndDoesNotStoreItems(GameTestHelper helper) {
        BlockPos localPos = new BlockPos(1, 1, 1);
        helper.setBlock(localPos, OritechFabricContent.SMART_SPLITTER_BLOCK);
        BlockPos pos = helper.absolutePos(localPos);
        SmartSplitterBlockEntity splitter = helper.getBlockEntity(localPos, SmartSplitterBlockEntity.class);
        Storage<ItemVariant> west = splitter.getStorage(Direction.WEST);
        ItemVariant iron = ItemVariant.of(new ItemStack(Items.IRON_INGOT));

        try (Transaction outer = Transaction.openOuter()) {
            helper.assertTrue(west.insert(iron, 4, outer) == 4,
                    "A CLOSED side must stage insertion in an outer transaction");
            try (Transaction nested = outer.openNested()) {
                helper.assertTrue(west.insert(iron, 2, nested) == 2,
                        "A nested transaction must see the parent insertion");
                // Nested transaction is intentionally rolled back.
            }
            helper.assertTrue(splitter.getStoredStack().getCount() == 4,
                    "Nested rollback must restore the parent transaction's four items");
            // Outer transaction is intentionally rolled back too.
        }

        helper.assertTrue(splitter.getStoredStack().isEmpty()
                        && helper.getLevel().getBlockState(pos).getValue(SmartSplitterBlock.WEST)
                                == SmartSplitterBlock.SideMode.CLOSED
                        && !splitter.hasPendingInputSide(Direction.WEST),
                "Root rollback must restore inventory and pending side state without changing CLOSED to INPUT");
        helper.succeed();
    }

    @GameTest
    public void smartSplitterHorizontalExtractionProbeConfiguresOutputEvenWhenEmpty(GameTestHelper helper) {
        BlockPos localPos = new BlockPos(1, 1, 1);
        helper.setBlock(localPos, OritechFabricContent.SMART_SPLITTER_BLOCK);
        BlockPos pos = helper.absolutePos(localPos);
        SmartSplitterBlockEntity splitter = helper.getBlockEntity(localPos, SmartSplitterBlockEntity.class);

        ItemVariant emptyProbe = splitter.getStorage(Direction.NORTH).getResource();
        helper.assertTrue(emptyProbe.isBlank()
                        && helper.getLevel().getBlockState(pos).getValue(SmartSplitterBlock.NORTH)
                                == SmartSplitterBlock.SideMode.OUTPUT,
                "A horizontal extraction probe must configure OUTPUT even while the slot is empty");

        splitter.getStorage(Direction.UP).getResource();
        helper.assertTrue(helper.getLevel().getBlockState(pos).getValue(SmartSplitterBlock.NORTH)
                        == SmartSplitterBlock.SideMode.OUTPUT
                        && helper.getLevel().getBlockState(pos).getValue(SmartSplitterBlock.EAST)
                                == SmartSplitterBlock.SideMode.CLOSED,
                "An unsided vertical extraction probe must not configure any horizontal output");

        ItemVariant diamonds = ItemVariant.of(new ItemStack(Items.DIAMOND));
        try (Transaction transaction = Transaction.openOuter()) {
            helper.assertTrue(splitter.getStorage(Direction.NORTH).insert(diamonds, 1, transaction) == 0,
                    "An OUTPUT side must reject insertion even though extraction is currently empty");
            transaction.commit();
        }
        helper.assertTrue(splitter.getStoredStack().isEmpty(),
                "Rejected output-side insertion must leave the one-slot inventory empty");
        helper.succeed();
    }

    @GameTest
    public void smartSplitterStrictReservationsRebalanceAndRoundRobinRollsBackCursor(GameTestHelper helper) {
        BlockPos strictLocalPos = new BlockPos(1, 1, 1);
        BlockState strictState = OritechFabricContent.SMART_SPLITTER_BLOCK.defaultBlockState()
                .setValue(SmartSplitterBlock.NORTH, SmartSplitterBlock.SideMode.OUTPUT)
                .setValue(SmartSplitterBlock.EAST, SmartSplitterBlock.SideMode.OUTPUT)
                .setValue(SmartSplitterBlock.SOUTH, SmartSplitterBlock.SideMode.OUTPUT);
        helper.setBlock(strictLocalPos, strictState);
        SmartSplitterBlockEntity strict = helper.getBlockEntity(strictLocalPos, SmartSplitterBlockEntity.class);
        Storage<ItemVariant> unsided = strict.getStorage(null);
        ItemVariant diamonds = ItemVariant.of(new ItemStack(Items.DIAMOND));

        try (Transaction transaction = Transaction.openOuter()) {
            helper.assertTrue(unsided.insert(diamonds, 10, transaction) == 10,
                    "The unsided inventory API must accept one item resource");
            transaction.commit();
        }
        helper.assertTrue(strict.getReservation(Direction.NORTH) == 4
                        && strict.getReservation(Direction.EAST) == 3
                        && strict.getReservation(Direction.SOUTH) == 3,
                "Strict mode must split ten items evenly and allocate its first remainder NORTH");
        helper.assertTrue(strict.getStoredStack().getCount() == 10,
                "Strict reservations must not duplicate or consume stored items");

        try (Transaction transaction = Transaction.openOuter()) {
            helper.assertTrue(unsided.insert(diamonds, 1, transaction) == 1,
                    "A subsequent single-item insertion must be distributed using the persisted remainder cursor");
            transaction.commit();
        }
        try (Transaction transaction = Transaction.openOuter()) {
            helper.assertTrue(unsided.insert(diamonds, 1, transaction) == 1,
                    "The second remainder must advance to the next configured output");
            transaction.commit();
        }
        try (Transaction transaction = Transaction.openOuter()) {
            helper.assertTrue(unsided.insert(diamonds, 1, transaction) == 1,
                    "The third remainder must wrap through the fixed NORTH/EAST/SOUTH order");
            transaction.commit();
        }
        helper.assertTrue(strict.getStoredStack().getCount() == 13
                        && strict.getReservation(Direction.NORTH) == 5
                        && strict.getReservation(Direction.EAST) == 4
                        && strict.getReservation(Direction.SOUTH) == 4
                        && strict.getRemainderCursor() == 1,
                "Strict remainder allocations must rotate through the fixed cardinal cursor, skipping inactive WEST and wrapping to NORTH");

        SingleSlotStorage<ItemVariant> strictNorth = strict.getStorage(Direction.NORTH);
        try (Transaction simulated = Transaction.openOuter()) {
            helper.assertTrue(strictNorth.extract(diamonds, 64, simulated) == 5,
                    "A Strict output must never extract more than its own reservation");
            // Simulate a downstream rejection.
        }
        helper.assertTrue(strict.getStoredStack().getCount() == 13
                        && strict.getReservation(Direction.NORTH) == 5,
                "Rolling back a Strict extraction must restore the reservation and shared inventory");
        try (Transaction committed = Transaction.openOuter()) {
            helper.assertTrue(strictNorth.extract(diamonds, 64, committed) == 5,
                    "NORTH must extract exactly its reserved share on commit");
            committed.commit();
        }
        helper.assertTrue(strict.getStoredStack().getCount() == 8
                        && strict.getReservation(Direction.NORTH) == 0,
                "Committed Strict extraction must consume exactly the reserved share");

        BlockPos strictPos = helper.absolutePos(strictLocalPos);
        helper.getLevel().setBlock(strictPos,
                strict.getBlockState().setValue(SmartSplitterBlock.NORTH, SmartSplitterBlock.SideMode.CLOSED),
                Block.UPDATE_ALL);
        strict.onOutputConfigurationChanged();
        helper.assertTrue(strict.getReservation(Direction.NORTH) == 0
                        && strict.getReservation(Direction.EAST) == 4
                        && strict.getReservation(Direction.SOUTH) == 4,
                "Changing the output set must rebalance the remaining eight stored items across the remaining outputs");

        BlockPos rrLocalPos = new BlockPos(4, 1, 1);
        BlockState rrState = OritechFabricContent.SMART_SPLITTER_BLOCK.defaultBlockState()
                .setValue(SmartSplitterBlock.NORTH, SmartSplitterBlock.SideMode.OUTPUT)
                .setValue(SmartSplitterBlock.EAST, SmartSplitterBlock.SideMode.OUTPUT);
        helper.setBlock(rrLocalPos, rrState);
        SmartSplitterBlockEntity roundRobin = helper.getBlockEntity(rrLocalPos, SmartSplitterBlockEntity.class);
        roundRobin.cycleMode(); // OVERFLOW
        roundRobin.cycleMode(); // ROUND_ROBIN
        Storage<ItemVariant> rrUnslotted = roundRobin.getStorage(null);
        try (Transaction transaction = Transaction.openOuter()) {
            helper.assertTrue(rrUnslotted.insert(diamonds, 3, transaction) == 3,
                    "Round Robin mode must accept items without assigning strict reservations");
            transaction.commit();
        }

        helper.assertTrue(roundRobin.getReservation(Direction.NORTH) == 0
                        && roundRobin.getReservation(Direction.EAST) == 0
                        && roundRobin.getRoundRobinCursor() == 0,
                "Round Robin must begin with NORTH and must not create per-output quantity reservations");

        Storage<ItemVariant> north = roundRobin.getStorage(Direction.NORTH);
        try (Transaction simulated = Transaction.openOuter()) {
            helper.assertTrue(north.extract(diamonds, 1, simulated) == 1,
                    "The currently selected Round Robin output may simulate one extraction");
            // Rollback simulates a downstream rejection.
        }
        helper.assertTrue(roundRobin.getStoredStack().getCount() == 3
                        && roundRobin.getRoundRobinCursor() == 0,
                "A rolled-back extraction must restore both inventory and Round Robin cursor");

        try (Transaction committed = Transaction.openOuter()) {
            helper.assertTrue(north.extract(diamonds, 1, committed) == 1,
                    "NORTH must extract the first committed Round Robin turn");
            committed.commit();
        }
        helper.assertTrue(roundRobin.getStoredStack().getCount() == 2
                        && roundRobin.getRoundRobinCursor() == 1,
                "A committed NORTH extraction must advance the Round Robin cursor to EAST");

        try (Transaction blocked = Transaction.openOuter()) {
            helper.assertTrue(north.extract(diamonds, 1, blocked) == 0,
                    "NORTH must not extract again while EAST owns the Round Robin turn");
            blocked.commit();
        }
        try (Transaction committed = Transaction.openOuter()) {
            helper.assertTrue(roundRobin.getStorage(Direction.EAST).extract(diamonds, 1, committed) == 1,
                    "EAST must extract the next Round Robin turn");
            committed.commit();
        }
        helper.assertTrue(roundRobin.getStoredStack().getCount() == 1
                        && roundRobin.getRoundRobinCursor() == 0,
                "A committed EAST extraction must advance the cursor back to NORTH");
        helper.succeed();
    }

    @GameTest(maxTicks = 40)
    public void smartSplitterOverflowReclaimsOnlyStaleReservationAtTwentyTickBoundary(GameTestHelper helper) {
        BlockPos localPos = new BlockPos(1, 1, 1);
        BlockState state = OritechFabricContent.SMART_SPLITTER_BLOCK.defaultBlockState()
                .setValue(SmartSplitterBlock.NORTH, SmartSplitterBlock.SideMode.OUTPUT)
                .setValue(SmartSplitterBlock.EAST, SmartSplitterBlock.SideMode.OUTPUT);
        helper.setBlock(localPos, state);
        SmartSplitterBlockEntity splitter = helper.getBlockEntity(localPos, SmartSplitterBlockEntity.class);
        splitter.cycleMode(); // STRICT -> OVERFLOW

        ItemVariant diamonds = ItemVariant.of(new ItemStack(Items.DIAMOND));
        try (Transaction transaction = Transaction.openOuter()) {
            helper.assertTrue(splitter.getStorage(null).insert(diamonds, 10, transaction) == 10,
                    "Overflow mode must accept the full input stack before its outputs make progress");
            transaction.commit();
        }
        helper.assertTrue(splitter.getReservation(Direction.NORTH) == 5
                        && splitter.getReservation(Direction.EAST) == 5,
                "Overflow mode must begin with the same even reservations as Strict mode");

        helper.runAfterDelay(15, () -> {
            try (Transaction transaction = Transaction.openOuter()) {
                helper.assertTrue(splitter.getStorage(Direction.EAST).extract(diamonds, 1, transaction) == 1,
                        "EAST must be able to make progress while NORTH remains blocked");
                transaction.commit();
            }
            helper.assertTrue(splitter.getReservation(Direction.NORTH) == 5
                            && splitter.getReservation(Direction.EAST) == 4,
                    "Progress on EAST must reduce only EAST's own reservation");
        });

        helper.runAfterDelay(19, () -> helper.assertTrue(splitter.getReservation(Direction.NORTH) == 5
                        && splitter.getReservation(Direction.EAST) == 4,
                "The blocked NORTH reservation must not be reclaimed before twenty ticks have elapsed"));

        helper.runAfterDelay(27, () -> {
            helper.assertTrue(splitter.getReservation(Direction.NORTH) == 0
                            && splitter.getReservation(Direction.EAST) == 9,
                    "After the twenty-tick timeout, only NORTH's stale share must be reassigned to active EAST");
            helper.assertTrue(splitter.getStoredStack().getCount() == 9,
                    "Overflow reassignment must preserve the exact shared item count");
            helper.succeed();
        });
    }

    @GameTest(maxTicks = 15)
    public void smartSplitterPersistsInventoryReservationsTimersAndBothCursors(GameTestHelper helper) {
        BlockPos localPos = new BlockPos(1, 1, 1);
        BlockState state = OritechFabricContent.SMART_SPLITTER_BLOCK.defaultBlockState()
                .setValue(SmartSplitterBlock.NORTH, SmartSplitterBlock.SideMode.OUTPUT)
                .setValue(SmartSplitterBlock.EAST, SmartSplitterBlock.SideMode.OUTPUT);
        helper.setBlock(localPos, state);
        BlockPos pos = helper.absolutePos(localPos);
        SmartSplitterBlockEntity splitter = helper.getBlockEntity(localPos, SmartSplitterBlockEntity.class);

        splitter.cycleMode(); // OVERFLOW
        ItemVariant diamonds = ItemVariant.of(new ItemStack(Items.DIAMOND));
        try (Transaction transaction = Transaction.openOuter()) {
            helper.assertTrue(splitter.getStorage(null).insert(diamonds, 7, transaction) == 7,
                    "The splitter must accept seven diamonds before persistence is tested");
            transaction.commit();
        }
        helper.assertTrue(splitter.getReservation(Direction.NORTH) == 4
                        && splitter.getReservation(Direction.EAST) == 3
                        && splitter.getRemainderCursor() == 1,
                "The initial saved state must include two reservations and a non-zero remainder cursor");

        splitter.cycleMode(); // OVERFLOW -> ROUND_ROBIN; the original implementation preserves reservation data.
        helper.assertTrue(splitter.getMode() == SmartSplitterBlockEntity.SplitMode.ROUND_ROBIN,
                "The mode must advance to Round Robin before saving");
        helper.runAfterDelay(2, () -> {
            try (Transaction transaction = Transaction.openOuter()) {
                helper.assertTrue(splitter.getStorage(Direction.NORTH).extract(diamonds, 1, transaction) == 1,
                        "The first Round Robin turn must extract from NORTH");
                transaction.commit();
            }
            helper.assertTrue(splitter.getRoundRobinCursor() == 1
                            && splitter.getStoredStack().getCount() == 6,
                    "The saved Round Robin cursor must point to EAST after NORTH commits");

            var saved = splitter.saveWithFullMetadata(helper.getLevel().registryAccess());
            BlockEntity restoredEntity = BlockEntity.loadStatic(
                    pos, splitter.getBlockState(), saved, helper.getLevel().registryAccess());
            helper.assertTrue(restoredEntity instanceof SmartSplitterBlockEntity,
                    "BlockEntity full metadata must recreate a Smart Splitter");
            SmartSplitterBlockEntity restored = (SmartSplitterBlockEntity) restoredEntity;

            helper.assertTrue(restored.getStoredStack().is(Items.DIAMOND)
                            && restored.getStoredStack().getCount() == 6
                            && restored.getMode() == SmartSplitterBlockEntity.SplitMode.ROUND_ROBIN,
                    "The shared inventory and split mode must survive save/load");
            helper.assertTrue(restored.getReservation(Direction.NORTH) == 4
                            && restored.getReservation(Direction.EAST) == 3
                            && restored.getRemainderCursor() == 1
                            && restored.getRoundRobinCursor() == 1,
                    "All reservation amounts and both scheduler cursors must survive save/load");
            helper.assertTrue(restored.getLastProgress(Direction.NORTH) == splitter.getLastProgress(Direction.NORTH)
                            && restored.getLastProgress(Direction.EAST) == splitter.getLastProgress(Direction.EAST)
                            && restored.getLastProgress(Direction.NORTH) > restored.getLastProgress(Direction.EAST),
                    "Per-output progress timestamps must retain their distinct committed values");

            var corrupted = saved.copy();
            corrupted.putInt("split_mode", 99);
            corrupted.putInt("remainder_cursor", -1);
            corrupted.putInt("round_robin_cursor", 7);
            corrupted.putInt("reserved_north", -8);
            BlockEntity clampedEntity = BlockEntity.loadStatic(
                    pos, splitter.getBlockState(), corrupted, helper.getLevel().registryAccess());
            SmartSplitterBlockEntity clamped = (SmartSplitterBlockEntity) clampedEntity;
            helper.assertTrue(clamped.getMode() == SmartSplitterBlockEntity.SplitMode.ROUND_ROBIN
                            && clamped.getRemainderCursor() == 3
                            && clamped.getRoundRobinCursor() == 3
                            && clamped.getReservation(Direction.NORTH) == 0,
                    "Invalid persisted mode/cursors/reservations must be safely clamped on load");
            helper.succeed();
        });
    }

    @GameTest
    public void smartSplitterOriginalRecipeAdvancementAndRegistrationAreAvailable(GameTestHelper helper) {
        var server = helper.getLevel().getServer();
        helper.assertTrue(server.getResourceManager().getResource(
                        OritechFabric.id("recipe/crafting/smart_splitter.json")).isPresent(),
                "The original Smart Splitter shaped recipe must be copied into the runtime resource manager");
        helper.assertTrue(server.getResourceManager().getResource(
                        OritechFabric.id("advancement/recipes/misc/crafting/smart_splitter.json")).isPresent(),
                "The original Smart Splitter recipe advancement JSON must be copied into runtime resources");
        helper.assertTrue(server.getAdvancements().get(
                        OritechFabric.id("recipes/misc/crafting/smart_splitter")) != null,
                "The original Smart Splitter recipe-unlock advancement must be loaded");
        helper.assertTrue(BuiltInRegistries.BLOCK.getValue(OritechFabric.id("smart_splitter"))
                        == OritechFabricContent.SMART_SPLITTER_BLOCK
                        && BuiltInRegistries.ITEM.getValue(OritechFabric.id("smart_splitter"))
                        == OritechFabricContent.SMART_SPLITTER_ITEM,
                "Smart Splitter block and BlockItem must both be registered under their original IDs");

        ItemStack pipe = new ItemStack(item("item_pipe"));
        ItemStack filter = new ItemStack(OritechFabricContent.ITEM_FILTER_ITEM);
        CraftingInput input = CraftingInput.of(3, 3, List.of(
                ItemStack.EMPTY, pipe.copy(), ItemStack.EMPTY,
                pipe.copy(), filter, pipe.copy(),
                ItemStack.EMPTY, pipe.copy(), ItemStack.EMPTY));
        var recipe = helper.getLevel().recipeAccess()
                .getRecipeFor(RecipeType.CRAFTING, input, helper.getLevel())
                .orElse(null);
        helper.assertTrue(recipe != null && recipe.value().matches(input, helper.getLevel()),
                "The runtime RecipeManager must match the exact original p/f/p shaped pattern");
        ItemStack result = recipe.value().assemble(input);
        helper.assertTrue(result.is(OritechFabricContent.SMART_SPLITTER_ITEM) && result.getCount() == 1,
                "The original crafting pattern must produce one registered Smart Splitter");
        helper.succeed();
    }

    @GameTest
    public void smartSplitterBreakDropsItsBlockItemAndStoredInventoryExactlyOnce(GameTestHelper helper) {
        BlockPos localPos = new BlockPos(1, 1, 1);
        helper.setBlock(localPos, OritechFabricContent.SMART_SPLITTER_BLOCK);
        BlockPos pos = helper.absolutePos(localPos);
        SmartSplitterBlockEntity splitter = helper.getBlockEntity(localPos, SmartSplitterBlockEntity.class);
        ItemVariant diamonds = ItemVariant.of(new ItemStack(Items.DIAMOND));
        try (Transaction transaction = Transaction.openOuter()) {
            helper.assertTrue(splitter.getStorage(null).insert(diamonds, 5, transaction) == 5,
                    "A Smart Splitter must store items before it is broken");
            transaction.commit();
        }

        List<ItemStack> drops = Block.getDrops(
                helper.getLevel().getBlockState(pos), helper.getLevel(), pos, splitter);
        long blockItems = drops.stream().filter(stack -> stack.is(OritechFabricContent.SMART_SPLITTER_ITEM)).count();
        long storedStacks = drops.stream().filter(stack -> stack.is(Items.DIAMOND)).count();
        helper.assertTrue(blockItems == 1 && storedStacks == 1
                        && drops.stream().filter(stack -> stack.is(Items.DIAMOND))
                                .findFirst().orElse(ItemStack.EMPTY).getCount() == 5,
                "Breaking a Smart Splitter must drop one block item and its exact stored stack once");

        List<ItemStack> repeatedDrops = Block.getDrops(
                helper.getLevel().getBlockState(pos), helper.getLevel(), pos, splitter);
        helper.assertTrue(repeatedDrops.stream().noneMatch(stack -> stack.is(Items.DIAMOND)),
                "Repeated loot generation must not duplicate already-dropped inventory");
        helper.succeed();
    }

    @GameTest
    public void smartSplitterStorageIsDiscoverableThroughFabricItemStorageForExternalMods(GameTestHelper helper) {
        BlockPos localPos = new BlockPos(1, 1, 1);
        helper.setBlock(localPos, OritechFabricContent.SMART_SPLITTER_BLOCK);
        BlockPos pos = helper.absolutePos(localPos);
        SmartSplitterBlockEntity splitter = helper.getBlockEntity(localPos, SmartSplitterBlockEntity.class);
        ItemVariant diamonds = ItemVariant.of(new ItemStack(Items.DIAMOND));

        Storage<ItemVariant> foundNorth = ItemStorage.SIDED.find(
                helper.getLevel(), pos, Direction.NORTH);
        helper.assertTrue(foundNorth instanceof SingleSlotStorage<?>,
                "Third-party Fabric Transfer API lookups must discover Smart Splitter's horizontal one-slot storage");
        @SuppressWarnings("unchecked")
        SingleSlotStorage<ItemVariant> north = (SingleSlotStorage<ItemVariant>) foundNorth;
        helper.assertTrue(north.getResource().isBlank()
                        && helper.getLevel().getBlockState(pos).getValue(SmartSplitterBlock.NORTH)
                                == SmartSplitterBlock.SideMode.OUTPUT,
                "An external getResource probe on an empty horizontal side must configure it as OUTPUT");

        try (Transaction transaction = Transaction.openOuter()) {
            helper.assertTrue(north.insert(diamonds, 1, transaction) == 0,
                    "External storage consumers must not insert through a configured OUTPUT side");
            transaction.commit();
        }

        Storage<ItemVariant> foundEast = ItemStorage.SIDED.find(
                helper.getLevel(), pos, Direction.EAST);
        helper.assertTrue(foundEast instanceof SingleSlotStorage<?>,
                "External side lookup must also expose the CLOSED EAST storage");
        @SuppressWarnings("unchecked")
        SingleSlotStorage<ItemVariant> east = (SingleSlotStorage<ItemVariant>) foundEast;
        try (Transaction transaction = Transaction.openOuter()) {
            helper.assertTrue(east.insert(diamonds, 2, transaction) == 2,
                    "An external Fabric Transfer API consumer must be able to insert from a CLOSED side");
            transaction.commit();
        }
        helper.assertTrue(splitter.getStoredStack().getCount() == 2
                        && helper.getLevel().getBlockState(pos).getValue(SmartSplitterBlock.EAST)
                                == SmartSplitterBlock.SideMode.INPUT,
                "External root commit must store the items and mark the successful insertion side INPUT");

        Storage<ItemVariant> foundUp = ItemStorage.SIDED.find(
                helper.getLevel(), pos, Direction.UP);
        helper.assertTrue(foundUp instanceof SingleSlotStorage<?>,
                "Unconfigured vertical sides must remain available through the external sided-storage lookup");
        ItemVariant verticalProbe = ((SingleSlotStorage<ItemVariant>) foundUp).getResource();
        helper.assertTrue(verticalProbe.equals(diamonds)
                        && helper.getLevel().getBlockState(pos).getValue(SmartSplitterBlock.NORTH)
                                == SmartSplitterBlock.SideMode.OUTPUT
                        && helper.getLevel().getBlockState(pos).getValue(SmartSplitterBlock.EAST)
                                == SmartSplitterBlock.SideMode.INPUT
                        && helper.getLevel().getBlockState(pos).getValue(SmartSplitterBlock.SOUTH)
                                == SmartSplitterBlock.SideMode.CLOSED
                        && helper.getLevel().getBlockState(pos).getValue(SmartSplitterBlock.WEST)
                                == SmartSplitterBlock.SideMode.CLOSED,
                "A vertical external storage probe must expose the stored variant without configuring any horizontal output");
        helper.succeed();
    }

    @GameTest
    public void smartSplitterSupportsSharedPaintCartridgesWithoutChangingSideConfiguration(GameTestHelper helper) {
        BlockPos localPos = new BlockPos(1, 1, 1);
        BlockState initial = OritechFabricContent.SMART_SPLITTER_BLOCK.defaultBlockState()
                .setValue(SmartSplitterBlock.NORTH, SmartSplitterBlock.SideMode.OUTPUT)
                .setValue(SmartSplitterBlock.SOUTH, SmartSplitterBlock.SideMode.INPUT);
        helper.setBlock(localPos, initial);
        BlockPos pos = helper.absolutePos(localPos);
        SmartSplitterBlockEntity splitter = helper.getBlockEntity(localPos, SmartSplitterBlockEntity.class);
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        player.setPos(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);
        player.setItemInHand(InteractionHand.MAIN_HAND,
                new ItemStack(OritechFabricContent.DIAMOND_PAINT_ITEM, 2));
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false);

        InteractionResult painted = OritechFabricContent.DIAMOND_PAINT_ITEM.useOn(
                new UseOnContext(player, InteractionHand.MAIN_HAND, hit));
        BlockState paintedState = helper.getLevel().getBlockState(pos);
        helper.assertTrue(painted == InteractionResult.SUCCESS
                        && paintedState.getValue(FabricPaintableBlock.COLOR) == FabricPaintableBlock.ColorVariant.DIAMOND
                        && paintedState.getValue(SmartSplitterBlock.NORTH) == SmartSplitterBlock.SideMode.OUTPUT
                        && paintedState.getValue(SmartSplitterBlock.SOUTH) == SmartSplitterBlock.SideMode.INPUT
                        && player.getItemInHand(InteractionHand.MAIN_HAND).getCount() == 1
                        && helper.getBlockEntity(localPos, SmartSplitterBlockEntity.class) == splitter,
                "A shared color cartridge must recolor Smart Splitter while preserving its BE and directional side configuration");

        InteractionResult sameColor = OritechFabricContent.DIAMOND_PAINT_ITEM.useOn(
                new UseOnContext(player, InteractionHand.MAIN_HAND, hit));
        helper.assertTrue(sameColor == InteractionResult.PASS
                        && player.getItemInHand(InteractionHand.MAIN_HAND).getCount() == 1,
                "Applying the same color again must pass without consuming the remaining cartridge");
        helper.succeed();
    }

    @GameTest
    public void smartSplitterHorizontalClicksToggleOutputsAndSneakOrVerticalClicksCycleModes(GameTestHelper helper) {
        BlockPos localPos = new BlockPos(1, 1, 1);
        helper.setBlock(localPos, OritechFabricContent.SMART_SPLITTER_BLOCK);
        BlockPos pos = helper.absolutePos(localPos);
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        player.setPos(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);

        BlockHitResult eastHit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.EAST, pos, false);
        InteractionResult enabled = invokeSmartSplitterUseWithoutItem(
                helper.getLevel().getBlockState(pos), helper.getLevel(), pos, player, eastHit);
        helper.assertTrue(enabled == InteractionResult.SUCCESS
                        && helper.getLevel().getBlockState(pos).getValue(SmartSplitterBlock.EAST)
                                == SmartSplitterBlock.SideMode.OUTPUT,
                "A normal right-click on an EAST face must enable that output");

        InteractionResult disabled = invokeSmartSplitterUseWithoutItem(
                helper.getLevel().getBlockState(pos), helper.getLevel(), pos, player, eastHit);
        helper.assertTrue(disabled == InteractionResult.SUCCESS
                        && helper.getLevel().getBlockState(pos).getValue(SmartSplitterBlock.EAST)
                                == SmartSplitterBlock.SideMode.CLOSED,
                "A second normal right-click on the same output must close it");

        player.setShiftKeyDown(true);
        BlockHitResult westHit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.WEST, pos, false);
        InteractionResult sneakMode = invokeSmartSplitterUseWithoutItem(
                helper.getLevel().getBlockState(pos), helper.getLevel(), pos, player, westHit);
        SmartSplitterBlockEntity splitter = helper.getBlockEntity(localPos, SmartSplitterBlockEntity.class);
        helper.assertTrue(sneakMode == InteractionResult.SUCCESS
                        && splitter.getMode() == SmartSplitterBlockEntity.SplitMode.OVERFLOW
                        && helper.getLevel().getBlockState(pos).getValue(SmartSplitterBlock.WEST)
                                == SmartSplitterBlock.SideMode.CLOSED,
                "Sneak-right-click on a horizontal side must cycle mode without changing that side");

        player.setShiftKeyDown(false);
        BlockHitResult verticalHit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false);
        InteractionResult verticalMode = invokeSmartSplitterUseWithoutItem(
                helper.getLevel().getBlockState(pos), helper.getLevel(), pos, player, verticalHit);
        helper.assertTrue(verticalMode == InteractionResult.SUCCESS
                        && splitter.getMode() == SmartSplitterBlockEntity.SplitMode.ROUND_ROBIN
                        && helper.getLevel().getBlockState(pos).getValue(SmartSplitterBlock.WEST)
                                == SmartSplitterBlock.SideMode.CLOSED,
                "A normal click on a vertical face must cycle mode and leave every horizontal side unchanged");

        helper.succeed();
    }

    @GameTest
    public void itemFilterMenuPreservesGhostSlotsAndSynchronizesOptions(GameTestHelper helper) {
        BlockPos filterPos = new BlockPos(1, 1, 1);
        helper.setBlock(filterPos, OritechFabricContent.ITEM_FILTER_BLOCK);

        ItemFilterBlockEntity filter = helper.getBlockEntity(filterPos, ItemFilterBlockEntity.class);
        helper.assertTrue(filter != null, "Item Filter must create its menu provider BlockEntity");

        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        BlockPos absoluteFilterPos = helper.absolutePos(filterPos);
        player.setPos(absoluteFilterPos.getX() + 0.5, absoluteFilterPos.getY() + 0.5,
                absoluteFilterPos.getZ() + 0.5);
        ItemFilterMenu menu = new ItemFilterMenu(17, player.getInventory(), filter);
        helper.assertTrue(menu.getSlot(0).mayPlace(new ItemStack(Items.DIAMOND))
                        && menu.getSlot(0).mayPickup(player),
                "Ghost slots must accept client pointer input so vanilla sends clicks to the custom menu handler");

        player.getInventory().setItem(0, new ItemStack(Items.DIAMOND, 8));
        menu.quickMoveStack(player, 12 + 27);
        helper.assertTrue(menu.getFilterSlot(0).is(Items.DIAMOND)
                        && menu.getFilterSlot(0).getCount() == 1
                        && player.getInventory().getItem(0).getCount() == 8,
                "Shift-click must add a one-item ghost entry without consuming inventory items");

        menu.setCarried(new ItemStack(Items.IRON_INGOT, 32));
        menu.clicked(1, 0, ContainerInput.PICKUP, player);
        helper.assertTrue(menu.getFilterSlot(1).is(Items.IRON_INGOT)
                        && menu.getFilterSlot(1).getCount() == 1
                        && menu.getCarried().getCount() == 32,
                "Clicking a ghost slot must copy one configured item while keeping the cursor stack");

        menu.setCarried(ItemStack.EMPTY);
        menu.clicked(1, 0, ContainerInput.PICKUP, player);
        helper.assertTrue(menu.getFilterSlot(1).isEmpty(),
                "Clicking a configured ghost slot with an empty cursor must clear it");

        helper.assertTrue(menu.clickMenuButton(player, 0) && !filter.getFilterSettings().useWhitelist(),
                "The whitelist button must switch to blacklist mode on the server");
        helper.assertTrue(menu.clickMenuButton(player, 2)
                        && filter.getFilterSettings().useComponents()
                        && filter.getFilterSettings().useNbt(),
                "Enabling component matching must also enable custom-data matching");

        ItemFilterMenu.OpenData openingData = filter.getScreenOpeningData(player);
        helper.assertTrue(openingData.pos().equals(absoluteFilterPos)
                        && openingData.settings().useComponents()
                        && openingData.settings().items().get(0).is(Items.DIAMOND),
                "Extended menu opening data must contain the live position and filter configuration");

        player.setPos(absoluteFilterPos.getX() + 20.5, absoluteFilterPos.getY() + 0.5,
                absoluteFilterPos.getZ() + 0.5);
        helper.assertTrue(!menu.clickMenuButton(player, 0),
                "A player outside the block interaction range must not change filter modes");
        menu.setCarried(new ItemStack(Items.EMERALD, 4));
        menu.clicked(2, 0, ContainerInput.PICKUP, player);
        helper.assertTrue(menu.getFilterSlot(2).isEmpty()
                        && filter.getFilterSettings().items().get(0).is(Items.DIAMOND),
                "A remote player must not edit ghost filter slots");
        player.getInventory().setItem(1, new ItemStack(Items.GOLD_INGOT, 5));
        menu.quickMoveStack(player, 12 + 28);
        helper.assertTrue(menu.getFilterSlot(1).isEmpty()
                        && player.getInventory().getItem(1).getCount() == 5,
                "A remote player must not edit ghost slots by shift-click");
        helper.succeed();
    }

    @GameTest
    public void itemPipeCanExtractThroughItemFilterWithoutApplyingInsertRules(GameTestHelper helper) {
        BlockPos sourcePos = new BlockPos(0, 1, 0);
        BlockPos filterPos = new BlockPos(1, 1, 0);
        BlockPos interfacePos = new BlockPos(2, 1, 0);
        BlockPos secondPipePos = new BlockPos(2, 1, 1);
        BlockPos destinationPos = new BlockPos(2, 1, 2);

        helper.setBlock(sourcePos, Blocks.BARREL);
        helper.setBlock(filterPos, OritechFabricContent.ITEM_FILTER_BLOCK.defaultBlockState()
                .setValue(BlockStateProperties.FACING, Direction.WEST));
        helper.setBlock(destinationPos, Blocks.BARREL);

        BarrelBlockEntity source = helper.getBlockEntity(sourcePos, BarrelBlockEntity.class);
        BarrelBlockEntity destination = helper.getBlockEntity(destinationPos, BarrelBlockEntity.class);
        ItemFilterBlockEntity filter = helper.getBlockEntity(filterPos, ItemFilterBlockEntity.class);
        helper.assertTrue(source != null && destination != null && filter != null,
                "Filter, source barrel and destination barrel must be present");

        // An empty whitelist rejects every insertion, but must not block extraction.
        filter.setFilterSettings(new ItemFilterBlockEntity.FilterData(false, true, false, java.util.Map.of()));
        source.setItem(0, new ItemStack(Items.IRON_INGOT, 16));

        ItemPipeBlock itemPipeBlock = (ItemPipeBlock) OritechFabricContent.ITEM_PIPE_BLOCK;
        BlockState interfacePlacement = itemPipeBlock.getPlacementState(
                helper.getLevel(), helper.absolutePos(interfacePos));
        helper.assertTrue(interfacePlacement.is(OritechFabricContent.ITEM_PIPE_CONNECTION_BLOCK),
                "The pipe must discover Item Filter as an inventory endpoint");
        helper.setBlock(interfacePos, interfacePlacement);
        helper.setBlock(secondPipePos, itemPipeBlock.getPlacementState(
                helper.getLevel(), helper.absolutePos(secondPipePos)));

        ItemPipeBlockEntity pipe =
                helper.getBlockEntity(interfacePos, ItemPipeBlockEntity.class);
        helper.assertTrue(pipe != null, "The interface pipe beside Item Filter must create its BlockEntity");
        ItemPipeConnectionBlock connectionBlock =
                (ItemPipeConnectionBlock) OritechFabricContent.ITEM_PIPE_CONNECTION_BLOCK;
        helper.assertTrue(connectionBlock.toggleExtractSide(
                        helper.getLevel(), helper.absolutePos(interfacePos), Direction.WEST),
                "The pipe must be able to select Item Filter as its extraction source");

        pipe.serverTick(helper.getLevel(), pipeCycleTime(pipe, 0));
        helper.assertTrue(source.getItem(0).getCount() == 8
                        && destination.getItem(0).getCount() == 8,
                "Item Pipe must unwrap the Filter proxy for source extraction and deliver eight items");
        helper.succeed();
    }

    @GameTest
    public void itemPipeNetworkTraversesMixedFramedAndTransparentVariants(GameTestHelper helper) {
        BlockPos firstPipe = new BlockPos(1, 2, 2);
        BlockPos framedPipe = firstPipe.east();
        BlockPos transparentPipe = framedPipe.east();
        BlockPos barrelPos = transparentPipe.east();

        helper.setBlock(firstPipe, OritechFabricContent.ITEM_PIPE_BLOCK);
        helper.setBlock(framedPipe, OritechFabricContent.FRAMED_ITEM_PIPE_BLOCK);
        helper.setBlock(transparentPipe, OritechFabricContent.TRANSPARENT_ITEM_PIPE_BLOCK);
        helper.setBlock(barrelPos, Blocks.BARREL);

        BlockPos absoluteFirstPipe = helper.absolutePos(firstPipe);
        BlockPos absoluteTransparentPipe = helper.absolutePos(transparentPipe);
        helper.assertTrue(helper.getLevel().getBlockState(absoluteTransparentPipe).is(
                        OritechFabricContent.TRANSPARENT_ITEM_PIPE_CONNECTION_BLOCK),
                "A transparent segment facing an inventory must promote to the transparent interface variant");

        ItemPipeNetworkCache.NetworkSnapshot network =
                ItemPipeNetworkCache.getNetworkSnapshot(helper.getLevel(), absoluteFirstPipe);
        helper.assertTrue(network.nodes().size() == 3 && network.targets().size() == 1,
                "One Item Pipe network must traverse normal, framed and transparent variants to the barrel endpoint");
        helper.succeed();
    }

    @GameTest
    public void fluidTankCapacityMixingAndRollback(GameTestHelper helper) {
        FabricFluidTank tank = new FabricFluidTank(1_000L, () -> {});

        try (Transaction transaction = Transaction.openOuter()) {
            long inserted = tank.insert(WATER, 800L, transaction);
            helper.assertTrue(inserted == 800L, "Tank should accept the initial 800 droplets");
            transaction.commit();
        }

        try (Transaction transaction = Transaction.openOuter()) {
            long inserted = tank.insert(WATER, 500L, transaction);
            helper.assertTrue(inserted == 200L, "Tank should accept only its remaining capacity");
            transaction.commit();
        }

        try (Transaction transaction = Transaction.openOuter()) {
            long inserted = tank.insert(LAVA, 1L, transaction);
            helper.assertTrue(inserted == 0L, "A tank containing water must reject lava");
        }

        try (Transaction transaction = Transaction.openOuter()) {
            long extracted = tank.extract(WATER, 400L, transaction);
            helper.assertTrue(extracted == 400L, "A transaction should be able to simulate extraction");
            // Intentionally do not commit: closing the transaction must roll it back.
        }

        helper.assertTrue(tank.amount() == 1_000L, "An uncommitted extraction must leave the tank unchanged");
        helper.succeed();
    }

    @GameTest
    public void pumpBlockEntityAndEnergyInput(GameTestHelper helper) {
        helper.setBlock(0, 0, 0, OritechFabricContent.PUMP_BLOCK);

        PumpBlockEntity pump = helper.getBlockEntity(new BlockPos(0, 0, 0), PumpBlockEntity.class);
        helper.assertTrue(pump != null, "Placing Pump must create PumpBlockEntity");

        long firstReceive = pump.receiveEnergy(5_000L);
        long secondReceive = pump.receiveEnergy(5_000L);
        helper.assertTrue(firstReceive == PumpBlockEntity.MAX_ENERGY_RECEIVE_PER_TICK,
                "Pump must enforce its per-call energy intake limit");
        helper.assertTrue(secondReceive == PumpBlockEntity.MAX_ENERGY_RECEIVE_PER_TICK,
                "Pump must accept a second bounded energy transfer");
        helper.assertTrue(pump.getStoredEnergy() == 2_000L,
                "Pump must retain received energy in its internal buffer");
        helper.succeed();
    }

    @GameTest
    public void fluidPipeTransfersIntoPumpTank(GameTestHelper helper) {
        helper.setBlock(0, 0, 0, OritechFabricContent.PUMP_BLOCK);
        helper.setBlock(1, 0, 0, OritechFabricContent.FLUID_PIPE_BLOCK);

        PumpBlockEntity pump = helper.getBlockEntity(new BlockPos(0, 0, 0), PumpBlockEntity.class);
        FluidPipeBlockEntity pipe = helper.getBlockEntity(new BlockPos(1, 0, 0), FluidPipeBlockEntity.class);
        helper.assertTrue(pump != null, "Pump block entity must exist beside the pipe");
        helper.assertTrue(pipe != null, "Fluid pipe block entity must exist");

        try (Transaction transaction = Transaction.openOuter()) {
            long inserted = pipe.getFluidStorage().insert(WATER, 8_100L, transaction);
            helper.assertTrue(inserted == 8_100L, "Test fluid must be loaded into the pipe buffer");
            transaction.commit();
        }

        pipe.serverTick(helper.getLevel());

        helper.assertTrue(pump.getFluidStorage().amount() == 8_100L,
                "The pipe network must deliver 100 mB to the adjacent Pump");
        helper.assertTrue(pipe.getFluidStorage().amount() == 0L,
                "Delivered fluid must leave the pipe buffer");
        helper.succeed();
    }

    @GameTest
    public void refineryExposesSeparateInputAndOutputPorts(GameTestHelper helper) {
        helper.setBlock(0, 0, 0, OritechFabricContent.REFINERY_BLOCK);

        RefineryBlockEntity refinery =
                helper.getBlockEntity(new BlockPos(0, 0, 0), RefineryBlockEntity.class);
        helper.assertTrue(refinery != null, "Placing Refinery must create RefineryBlockEntity");

        Storage<FluidVariant> topPort = FluidStorage.SIDED.find(
                helper.getLevel(), refinery.getBlockPos(), Direction.UP);
        Storage<FluidVariant> sidePort = FluidStorage.SIDED.find(
                helper.getLevel(), refinery.getBlockPos(), Direction.NORTH);

        helper.assertTrue(topPort != null && sidePort != null,
                "Refinery must expose fluid storage on its input and output sides");

        try (Transaction transaction = Transaction.openOuter()) {
            long inserted = topPort.insert(WATER, 8_100L, transaction);
            helper.assertTrue(inserted == 8_100L, "The top port must accept fluid into the input buffer");
            transaction.commit();
        }
        helper.assertTrue(refinery.getInputFluidTank().amount() == 8_100L,
                "Fluid inserted through the top port must reach the dedicated input tank");

        try (Transaction transaction = Transaction.openOuter()) {
            long inserted = sidePort.insert(LAVA, 8_100L, transaction);
            helper.assertTrue(inserted == 8_100L, "A horizontal port must accept fluid into the output buffer");
            transaction.commit();
        }
        helper.assertTrue(refinery.getOutputFluidTank().amount() == 8_100L
                        && refinery.getOutputFluidTank().fluid().equals(LAVA),
                "Fluid inserted through a horizontal port must reach the dedicated output tank");
        helper.assertTrue(refinery.getInputFluidTank().fluid().equals(WATER),
                "The output port must not redirect its contents into the input tank");
        helper.succeed();
    }

    @GameTest
    public void refineryChamberLinksToItsOwnBuffer(GameTestHelper helper) {
        helper.setBlock(0, 0, 0, OritechFabricContent.REFINERY_BLOCK);
        BlockState chamberState = OritechFabricContent.REFINERY_CHAMBER_MODULE_BLOCK.defaultBlockState()
                .setValue(RefineryChamberModuleBlock.ASSEMBLED, true);
        helper.setBlock(0, 2, 0, chamberState);

        RefineryBlockEntity refinery =
                helper.getBlockEntity(new BlockPos(0, 0, 0), RefineryBlockEntity.class);
        RefineryChamberModuleBlockEntity chamber =
                helper.getBlockEntity(new BlockPos(0, 2, 0), RefineryChamberModuleBlockEntity.class);
        helper.assertTrue(refinery != null && chamber != null,
                "Refinery and chamber block entities must both be created");

        refinery.refreshModules(helper.getLevel());

        helper.assertTrue(refinery.getModuleCount() == 1,
                "An assembled chamber above Refinery must be detected");
        helper.assertTrue(chamber.getFluidStorage() == refinery.getModuleTank(0),
                "The chamber must expose module tank A, not the main input or output tank");

        Storage<FluidVariant> chamberPort = FluidStorage.SIDED.find(
                helper.getLevel(), chamber.getBlockPos(), Direction.NORTH);
        helper.assertTrue(chamberPort != null,
                "Fabric FluidStorage lookup must expose the chamber's linked buffer");
        try (Transaction transaction = Transaction.openOuter()) {
            long inserted = chamberPort.insert(WATER, 8_100L, transaction);
            helper.assertTrue(inserted == 8_100L,
                    "The chamber port must accept fluid into its linked module buffer");
            transaction.commit();
        }
        helper.assertTrue(refinery.getModuleTank(0).amount() == 8_100L
                        && refinery.getModuleTank(1).amount() == 0L,
                "The chamber port must route fluid into tank A only");
        helper.succeed();
    }

    @GameTest
    public void refineryNineCoreMultiblockAssembles(GameTestHelper helper) {
        BlockState refineryState = OritechFabricContent.REFINERY_BLOCK.defaultBlockState()
                .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.WEST);
        helper.setBlock(1, 1, 1, refineryState);

        // Refinery's original nine-core pattern rotated to WEST so every
        // relative position remains inside the positive GameTest coordinates.
        int[][] corePositions = {
                {1, 2, 1},
                {1, 1, 2},
                {1, 2, 2},
                {2, 1, 2},
                {2, 2, 2},
                {2, 1, 1},
                {2, 2, 1},
                {3, 1, 2},
                {3, 2, 2}
        };

        for (int[] position : corePositions) {
            helper.setBlock(position[0], position[1], position[2],
                    OritechFabricContent.MACHINE_CORE_BLOCK);
        }

        RefineryBlockEntity refinery =
                helper.getBlockEntity(new BlockPos(1, 1, 1), RefineryBlockEntity.class);
        helper.assertTrue(refinery != null, "Refinery controller block entity must exist");
        helper.assertTrue(refinery.assembleMultiblock(helper.getLevel()),
                "All nine valid machine cores must assemble the Refinery");

        helper.assertTrue(helper.getBlockState(new BlockPos(1, 1, 1))
                        .getValue(RefineryBlock.ASSEMBLED),
                "Refinery controller must switch to assembled state");

        for (int[] position : corePositions) {
            BlockState coreState = helper.getBlockState(new BlockPos(position[0], position[1], position[2]));
            helper.assertTrue(coreState.getValue(FabricMachineCoreBlock.USED),
                    "Every core in the assembled structure must be marked as used");
            FabricMachineCoreBlockEntity core = helper.getBlockEntity(
                    new BlockPos(position[0], position[1], position[2]), FabricMachineCoreBlockEntity.class);
            helper.assertTrue(core != null && core.getControllerPos().equals(refinery.getBlockPos()),
                    "Every core must be linked back to the Refinery controller");
        }
        helper.succeed();
    }

    @GameTest
    public void refineryProcessesLiquidOnlyLavaRecipe(GameTestHelper helper) {
        BlockState refineryState = OritechFabricContent.REFINERY_BLOCK.defaultBlockState()
                .setValue(RefineryBlock.ASSEMBLED, true);
        helper.setBlock(0, 0, 0, refineryState);

        RefineryBlockEntity refinery =
                helper.getBlockEntity(new BlockPos(0, 0, 0), RefineryBlockEntity.class);
        helper.assertTrue(refinery != null, "Refinery block entity must exist");

        try (Transaction transaction = Transaction.openOuter()) {
            long inserted = refinery.getInputFluidTank().insert(LAVA, BUCKET, transaction);
            helper.assertTrue(inserted == BUCKET, "Refinery must accept one bucket of lava");
            transaction.commit();
        }

        helper.assertTrue(BuiltInRegistries.RECIPE_SERIALIZER.containsKey(OritechFabric.id("refinery")),
                "The Fabric Refinery recipe serializer must be registered before datapack loading");
        helper.assertTrue(helper.getLevel().getServer().getResourceManager()
                        .getResource(OritechFabric.id("recipe/refinery/lava.json")).isPresent(),
                "Minecraft ResourceManager must expose the original Refinery lava recipe JSON");

        FabricOritechRecipeInput recipeInput = new FabricOritechRecipeInput(
                List.of(ItemStack.EMPTY), refinery.getInputFluidTank().fluid(),
                refinery.getInputFluidTank().amount());
        var recipeHolder = helper.getLevel().recipeAccess().getRecipeFor(
                FabricOritechRecipes.type("refinery"), recipeInput, helper.getLevel()).orElse(null);
        helper.assertTrue(recipeHolder != null,
                "RecipeManager must load and find the Oritech Refinery lava recipe");
        helper.assertTrue(recipeHolder.value().matches(recipeInput, helper.getLevel()),
                "The loaded Refinery lava recipe must match the tank's fluid-only input");

        // The upstream lava recipe has no item inputs. It consumes one bucket
        // of lava and, without chamber modules, returns twice its primary
        // 4,000 mB steam result into the main output tank.
        for (int tick = 0; tick < 50; tick++) {
            helper.assertTrue(refinery.receiveEnergy(RefineryBlockEntity.ENERGY_PER_TICK)
                            == RefineryBlockEntity.ENERGY_PER_TICK,
                    "Refinery must accept enough energy for every processing tick");
            refinery.serverTick(helper.getLevel());
        }

        helper.assertTrue(refinery.getInputFluidTank().amount() == 0L,
                "A completed liquid-only recipe must consume its fluid input");
        helper.assertTrue(refinery.getOutputFluidTank().amount() == 8L * BUCKET,
                "Without chambers, the primary 4,000 mB steam output must be doubled");
        helper.assertTrue(refinery.getOutputFluidTank().fluid()
                        .equals(FluidVariant.of(OritechFabricFluids.source("steam"))),
                "The main output tank must contain Oritech steam");
        helper.succeed();
    }

    @GameTest
    public void refineryRoutesThreeFluidOutputsAcrossTwoChambers(GameTestHelper helper) {
        BlockState refineryState = OritechFabricContent.REFINERY_BLOCK.defaultBlockState()
                .setValue(RefineryBlock.ASSEMBLED, true);
        BlockState chamberState = OritechFabricContent.REFINERY_CHAMBER_MODULE_BLOCK.defaultBlockState()
                .setValue(RefineryChamberModuleBlock.ASSEMBLED, true);
        helper.setBlock(0, 0, 0, refineryState);
        helper.setBlock(0, 2, 0, chamberState);
        helper.setBlock(0, 3, 0, chamberState);

        RefineryBlockEntity refinery =
                helper.getBlockEntity(new BlockPos(0, 0, 0), RefineryBlockEntity.class);
        RefineryChamberModuleBlockEntity moduleA =
                helper.getBlockEntity(new BlockPos(0, 2, 0), RefineryChamberModuleBlockEntity.class);
        RefineryChamberModuleBlockEntity moduleB =
                helper.getBlockEntity(new BlockPos(0, 3, 0), RefineryChamberModuleBlockEntity.class);
        helper.assertTrue(refinery != null && moduleA != null && moduleB != null,
                "Refinery and both chamber block entities must exist");

        refinery.refreshModules(helper.getLevel());
        helper.assertTrue(refinery.getModuleCount() == 2,
                "Both assembled chambers must be detected before processing");

        try (Transaction transaction = Transaction.openOuter()) {
            long inserted = refinery.getInputFluidTank().insert(LAVA, BUCKET, transaction);
            helper.assertTrue(inserted == BUCKET, "Refinery must accept one bucket of lava");
            transaction.commit();
        }

        helper.assertTrue(OritechFabric.class.getClassLoader()
                        .getResource("data/oritech/recipe/refinery/lava.json") != null,
                "The original Refinery lava recipe JSON must be present in the built test runtime");
        helper.assertTrue(BuiltInRegistries.RECIPE_SERIALIZER.containsKey(OritechFabric.id("refinery")),
                "The Fabric Refinery recipe serializer must be registered before datapack loading");

        FabricOritechRecipeInput recipeInput = new FabricOritechRecipeInput(
                List.of(ItemStack.EMPTY), refinery.getInputFluidTank().fluid(),
                refinery.getInputFluidTank().amount());
        var recipeHolder = helper.getLevel().recipeAccess().getRecipeFor(
                FabricOritechRecipes.type("refinery"), recipeInput, helper.getLevel()).orElse(null);
        helper.assertTrue(recipeHolder != null,
                "RecipeManager must load and find the three-output Oritech Refinery lava recipe");
        helper.assertTrue(recipeHolder.value().matches(recipeInput, helper.getLevel()),
                "The three-output Refinery recipe must match the current fluid input");

        for (int tick = 0; tick < 50; tick++) {
            helper.assertTrue(refinery.receiveEnergy(RefineryBlockEntity.ENERGY_PER_TICK)
                            == RefineryBlockEntity.ENERGY_PER_TICK,
                    "Refinery must accept enough energy for every processing tick");
            refinery.serverTick(helper.getLevel());
        }

        helper.assertTrue(refinery.getInputFluidTank().amount() == 0L,
                "The three-output recipe must consume its lava input");
        helper.assertTrue(refinery.getOutputFluidTank().amount() == 4_000L * 81L
                        && refinery.getOutputFluidTank().fluid()
                        .equals(FluidVariant.of(OritechFabricFluids.source("steam"))),
                "The primary steam output must go into the refinery's main tank");
        helper.assertTrue(refinery.getModuleTank(0).amount() == 100L * 81L
                        && refinery.getModuleTank(0).fluid()
                        .equals(FluidVariant.of(OritechFabricFluids.source("sulfuric_acid"))),
                "The second recipe output must go into chamber A");
        helper.assertTrue(refinery.getModuleTank(1).amount() == 200L * 81L
                        && refinery.getModuleTank(1).fluid()
                        .equals(FluidVariant.of(OritechFabricFluids.source("sheol_fire"))),
                "The third recipe output must go into chamber B");
        helper.succeed();
    }

    @GameTest
    public void itemPipeInterfaceTogglesExtractionOnEachInventorySide(GameTestHelper helper) {
        BlockPos interfacePos = new BlockPos(2, 2, 2);
        helper.setBlock(1, 2, 2, Blocks.BARREL);
        helper.setBlock(3, 2, 2, Blocks.BARREL);
        helper.setBlock(2, 2, 1, Blocks.BARREL);
        helper.setBlock(2, 2, 3, Blocks.BARREL);
        helper.setBlock(2, 3, 2, Blocks.BARREL);
        helper.setBlock(2, 1, 2, Blocks.BARREL);

        BlockState interfaceState = OritechFabricContent.ITEM_PIPE_CONNECTION_BLOCK.defaultBlockState()
                .setValue(ItemPipeBlock.NORTH, 1)
                .setValue(ItemPipeBlock.EAST, 1)
                .setValue(ItemPipeBlock.SOUTH, 1)
                .setValue(ItemPipeBlock.WEST, 1)
                .setValue(ItemPipeBlock.UP, 1)
                .setValue(ItemPipeBlock.DOWN, 1);
        helper.setBlock(2, 2, 2, interfaceState);

        ItemPipeConnectionBlock interfaceBlock =
                (ItemPipeConnectionBlock) OritechFabricContent.ITEM_PIPE_CONNECTION_BLOCK;
        BlockPos absolutePos = helper.absolutePos(interfacePos);

        for (Direction side : Direction.values()) {
            helper.assertTrue(interfaceBlock.toggleExtractSide(helper.getLevel(), absolutePos, side),
                    "Every connected inventory side must be switchable to EXTRACT: " + side);
            BlockState extractingState = helper.getLevel().getBlockState(absolutePos);
            helper.assertTrue(interfaceBlock.isSideExtracting(extractingState, side),
                    "The selected side must store EXTRACT=2: " + side);

            helper.assertTrue(interfaceBlock.toggleExtractSide(helper.getLevel(), absolutePos, side),
                    "Every extracting side must be switchable back to CONNECTION: " + side);
            BlockState normalState = helper.getLevel().getBlockState(absolutePos);
            helper.assertTrue(!interfaceBlock.isSideExtracting(normalState, side)
                            && getPipeSideValue(normalState, side) == 1,
                    "The selected side must return to CONNECTION=1 without changing the others: " + side);
        }
        helper.succeed();
    }


    @GameTest
    public void itemPipeOnlyExtractsFromSelectedSideAndDoesNotPullFromOutput(GameTestHelper helper) {
        helper.setBlock(0, 0, 0, Blocks.BARREL);
        helper.setBlock(2, 0, 2, Blocks.BARREL);

        ItemPipeBlock itemPipeBlock = (ItemPipeBlock) OritechFabricContent.ITEM_PIPE_BLOCK;
        BlockPos sourceInterfacePos = new BlockPos(1, 0, 0);
        BlockPos middlePipePos = new BlockPos(1, 0, 1);
        BlockPos destinationInterfacePos = new BlockPos(1, 0, 2);
        helper.setBlock(sourceInterfacePos, itemPipeBlock.getPlacementState(
                helper.getLevel(), helper.absolutePos(sourceInterfacePos)));
        helper.setBlock(middlePipePos, itemPipeBlock.getPlacementState(
                helper.getLevel(), helper.absolutePos(middlePipePos)));
        helper.setBlock(destinationInterfacePos, itemPipeBlock.getPlacementState(
                helper.getLevel(), helper.absolutePos(destinationInterfacePos)));

        BarrelBlockEntity source =
                helper.getBlockEntity(new BlockPos(0, 0, 0), BarrelBlockEntity.class);
        BarrelBlockEntity destination =
                helper.getBlockEntity(new BlockPos(2, 0, 2), BarrelBlockEntity.class);
        ItemPipeBlockEntity sourcePipe =
                helper.getBlockEntity(sourceInterfacePos, ItemPipeBlockEntity.class);
        ItemPipeBlockEntity destinationPipe =
                helper.getBlockEntity(destinationInterfacePos, ItemPipeBlockEntity.class);
        helper.assertTrue(source != null && destination != null
                        && sourcePipe != null && destinationPipe != null,
                "Both inventories and both interface block entities must exist");

        ItemPipeConnectionBlock interfaceBlock =
                (ItemPipeConnectionBlock) OritechFabricContent.ITEM_PIPE_CONNECTION_BLOCK;
        BlockPos absoluteSourcePos = helper.absolutePos(sourceInterfacePos);
        BlockPos absoluteDestinationPos = helper.absolutePos(destinationInterfacePos);
        BlockState sourceState = helper.getLevel().getBlockState(absoluteSourcePos);
        BlockState destinationState = helper.getLevel().getBlockState(absoluteDestinationPos);
        helper.assertTrue(sourceState.is(OritechFabricContent.ITEM_PIPE_CONNECTION_BLOCK)
                        && sourceState.getValue(ItemPipeBlock.WEST) == 1,
                "The source inventory must initially be a normal connection");
        helper.assertTrue(destinationState.is(OritechFabricContent.ITEM_PIPE_CONNECTION_BLOCK)
                        && destinationState.getValue(ItemPipeBlock.EAST) == 1,
                "The destination inventory must remain a normal output connection");

        source.setItem(0, new ItemStack(Items.IRON_INGOT, 16));
        sourcePipe.serverTick(helper.getLevel(), pipeCycleTime(sourcePipe, 0));
        helper.assertTrue(source.getItem(0).getCount() == 16
                        && destination.getItem(0).isEmpty(),
                "A CONNECTION side must not extract items");

        helper.assertTrue(interfaceBlock.toggleExtractSide(
                        helper.getLevel(), absoluteSourcePos, Direction.WEST),
                "The source-facing side must switch to EXTRACT");
        sourcePipe.serverTick(helper.getLevel(), pipeCycleTime(sourcePipe, 1));
        helper.assertTrue(source.getItem(0).getCount() == 8
                        && destination.getItem(0).getCount() == 8
                        && sourcePipe.getAutomationInventory().getItem(0).isEmpty(),
                "The selected EXTRACT side must transfer eight items directly to the network output");

        sourcePipe.serverTick(helper.getLevel(), pipeCycleTime(sourcePipe, 2));
        helper.assertTrue(source.getItem(0).isEmpty()
                        && destination.getItem(0).getCount() == 16,
                "The next source transaction must deliver the remaining eight items without staging");

        destinationPipe.serverTick(helper.getLevel(), pipeCycleTime(destinationPipe, 0));
        helper.assertTrue(destination.getItem(0).getCount() == 16
                        && destinationPipe.getAutomationInventory().getItem(0).isEmpty(),
                "A destination interface left in CONNECTION mode must not pull items back out");
        helper.succeed();
    }

    @GameTest
    public void itemPipeTransfersSourceItemsDirectlyBetweenInventories(GameTestHelper helper) {
        helper.setBlock(0, 0, 0, Blocks.BARREL);
        helper.setBlock(1, 0, 2, Blocks.BARREL);

        BarrelBlockEntity source =
                helper.getBlockEntity(new BlockPos(0, 0, 0), BarrelBlockEntity.class);
        BarrelBlockEntity destination =
                helper.getBlockEntity(new BlockPos(1, 0, 2), BarrelBlockEntity.class);
        helper.assertTrue(source != null && destination != null,
                "Both barrel block entities must be present before pipe placement");

        ItemPipeBlock itemPipeBlock = (ItemPipeBlock) OritechFabricContent.ITEM_PIPE_BLOCK;
        BlockPos interfacePos = new BlockPos(1, 0, 0);
        BlockPos secondPipePos = new BlockPos(1, 0, 1);
        BlockState interfacePlacement = itemPipeBlock.getPlacementState(
                helper.getLevel(), helper.absolutePos(interfacePos));
        helper.assertTrue(interfacePlacement.is(OritechFabricContent.ITEM_PIPE_CONNECTION_BLOCK),
                "A pipe adjacent to a loaded item inventory must select the interface block during placement");
        helper.setBlock(interfacePos, interfacePlacement);
        helper.setBlock(secondPipePos, itemPipeBlock.getPlacementState(
                helper.getLevel(), helper.absolutePos(secondPipePos)));

        ItemPipeBlockEntity pipe =
                helper.getBlockEntity(interfacePos, ItemPipeBlockEntity.class);
        ItemPipeBlockEntity secondPipe =
                helper.getBlockEntity(secondPipePos, ItemPipeBlockEntity.class);
        BlockState interfaceState = helper.getLevel().getBlockState(helper.absolutePos(interfacePos));
        helper.assertTrue(pipe != null && secondPipe != null,
                "Both item pipe block entities must be created");
        helper.assertTrue(interfaceState.is(OritechFabricContent.ITEM_PIPE_CONNECTION_BLOCK)
                        && interfaceState.getValue(ItemPipeBlock.WEST) == 1
                        && interfaceState.getValue(ItemPipeBlock.SOUTH) == 1,
                "The interface segment must expose its inventory and pipe connections");

        ItemPipeConnectionBlock interfaceBlock =
                (ItemPipeConnectionBlock) OritechFabricContent.ITEM_PIPE_CONNECTION_BLOCK;
        helper.assertTrue(interfaceBlock.toggleExtractSide(
                        helper.getLevel(), helper.absolutePos(interfacePos), Direction.WEST),
                "The source-facing interface side must be explicitly set to EXTRACT");

        source.setItem(0, new ItemStack(Items.IRON_INGOT, 24));

        pipe.serverTick(helper.getLevel(), pipeCycleTime(pipe, 0));
        helper.assertTrue(source.getItem(0).getCount() == 16
                        && destination.getItem(0).getCount() == 8,
                "The first source transaction must extract and deliver eight items in one pass");
        helper.assertTrue(pipe.getAutomationInventory().getItem(0).isEmpty(),
                "A new source-side transfer must not stage items in the local pipe buffer");

        pipe.serverTick(helper.getLevel(), pipeCycleTime(pipe, 1));
        helper.assertTrue(source.getItem(0).getCount() == 8
                        && destination.getItem(0).getCount() == 16,
                "The second transaction must deliver the next eight items directly");

        pipe.serverTick(helper.getLevel(), pipeCycleTime(pipe, 2));
        helper.assertTrue(source.getItem(0).isEmpty()
                        && destination.getItem(0).getCount() == 24,
                "The final transaction must deliver the remaining eight items directly");
        helper.assertTrue(pipe.getAutomationInventory().getItem(0).isEmpty(),
                "No items should remain in the legacy pipe buffer after direct delivery");
        helper.succeed();
    }

    @GameTest
    public void itemPipeScansLargeInventoriesInEightSlotWindows(GameTestHelper helper) {
        helper.setBlock(0, 0, 0, Blocks.CHEST);
        helper.setBlock(1, 0, 2, Blocks.BARREL);

        ChestBlockEntity source =
                helper.getBlockEntity(new BlockPos(0, 0, 0), ChestBlockEntity.class);
        BarrelBlockEntity destination =
                helper.getBlockEntity(new BlockPos(1, 0, 2), BarrelBlockEntity.class);
        helper.assertTrue(source != null && destination != null,
                "The large source chest and output barrel must be present");

        Storage<?> sourceStorage = ItemStorage.SIDED.find(
                helper.getLevel(), helper.absolutePos(new BlockPos(0, 0, 0)), Direction.EAST);
        helper.assertTrue(sourceStorage instanceof SlottedStorage<?>,
                "The source chest must expose indexed Fabric item slots");
        SlottedStorage<?> sourceSlots = (SlottedStorage<?>) sourceStorage;
        helper.assertTrue(sourceSlots.getSlotCount() > 16,
                "The test source must expose more than the sixteen-slot window threshold");

        ItemPipeBlock itemPipeBlock = (ItemPipeBlock) OritechFabricContent.ITEM_PIPE_BLOCK;
        BlockPos interfacePos = new BlockPos(1, 0, 0);
        BlockPos outputPipePos = new BlockPos(1, 0, 1);
        BlockState interfacePlacement = itemPipeBlock.getPlacementState(
                helper.getLevel(), helper.absolutePos(interfacePos));
        helper.assertTrue(interfacePlacement.is(OritechFabricContent.ITEM_PIPE_CONNECTION_BLOCK),
                "The source-facing pipe must be placed as an inventory interface");
        helper.setBlock(interfacePos, interfacePlacement);
        helper.setBlock(outputPipePos, itemPipeBlock.getPlacementState(
                helper.getLevel(), helper.absolutePos(outputPipePos)));

        ItemPipeBlockEntity pipe =
                helper.getBlockEntity(interfacePos, ItemPipeBlockEntity.class);
        helper.assertTrue(pipe != null,
                "The source-facing item pipe block entity must be present");

        ItemPipeConnectionBlock interfaceBlock =
                (ItemPipeConnectionBlock) OritechFabricContent.ITEM_PIPE_CONNECTION_BLOCK;
        helper.assertTrue(interfaceBlock.toggleExtractSide(
                        helper.getLevel(), helper.absolutePos(interfacePos), Direction.WEST),
                "The chest-facing side must be switched to EXTRACT");

        source.setItem(8, new ItemStack(Items.IRON_INGOT, 8));
        source.setItem(26, new ItemStack(Items.GOLD_INGOT, 8));

        pipe.serverTick(helper.getLevel(), pipeCycleTime(pipe, 0));
        helper.assertTrue(source.getItem(8).getCount() == 8
                        && source.getItem(26).getCount() == 8
                        && destination.getItem(0).isEmpty()
                        && pipe.getAutomationInventory().getItem(0).isEmpty(),
                "The initial window must not touch populated slots eight or twenty-six");

        pipe.serverTick(helper.getLevel(), pipeCycleTime(pipe, 1));
        helper.assertTrue(source.getItem(8).isEmpty()
                        && destination.getItem(0).is(Items.IRON_INGOT)
                        && destination.getItem(0).getCount() == 8
                        && pipe.getAutomationInventory().getItem(0).isEmpty(),
                "After an unsuccessful first window, the next window must route slot eight directly");

        pipe.serverTick(helper.getLevel(), pipeCycleTime(pipe, 2));
        helper.assertTrue(source.getItem(26).getCount() == 8
                        && destination.getItem(0).getCount() == 8,
                "After a successful window, the same eight-slot range remains selected until a later empty scan");

        pipe.serverTick(helper.getLevel(), pipeCycleTime(pipe, 3));
        helper.assertTrue(source.getItem(26).getCount() == 8,
                "The window beginning at sixteen must still leave slot twenty-six untouched");

        pipe.serverTick(helper.getLevel(), pipeCycleTime(pipe, 4));
        helper.assertTrue(source.getItem(26).isEmpty()
                        && destination.getItem(1).is(Items.GOLD_INGOT)
                        && destination.getItem(1).getCount() == 8
                        && pipe.getAutomationInventory().getItem(0).isEmpty(),
                "The final partial window must include slot twenty-six and deliver it directly");

        source.setItem(0, new ItemStack(Items.DIAMOND, 8));
        pipe.serverTick(helper.getLevel(), pipeCycleTime(pipe, 5));
        helper.assertTrue(source.getItem(0).getCount() == 8,
                "The successful final window must stay selected until its next unsuccessful scan");

        pipe.serverTick(helper.getLevel(), pipeCycleTime(pipe, 6));
        helper.assertTrue(source.getItem(0).isEmpty()
                        && destination.getItem(2).is(Items.DIAMOND)
                        && destination.getItem(2).getCount() == 8
                        && pipe.getAutomationInventory().getItem(0).isEmpty(),
                "After wrap-around, the first window must route slot zero directly");
        helper.succeed();
    }

    @GameTest
    public void itemPipeRoutesItemsThroughDuct(GameTestHelper helper) {
        helper.setBlock(0, 0, 0, Blocks.BARREL);
        helper.setBlock(1, 0, 3, Blocks.BARREL);
        helper.setBlock(1, 0, 1, OritechFabricContent.ITEM_PIPE_DUCT_BLOCK);

        BarrelBlockEntity source =
                helper.getBlockEntity(new BlockPos(0, 0, 0), BarrelBlockEntity.class);
        BarrelBlockEntity destination =
                helper.getBlockEntity(new BlockPos(1, 0, 3), BarrelBlockEntity.class);
        helper.assertTrue(source != null && destination != null,
                "Both barrel inventories must be present");

        ItemPipeBlock itemPipeBlock = (ItemPipeBlock) OritechFabricContent.ITEM_PIPE_BLOCK;
        BlockPos firstPipePos = new BlockPos(1, 0, 0);
        BlockPos secondPipePos = new BlockPos(1, 0, 2);
        helper.setBlock(firstPipePos, itemPipeBlock.getPlacementState(
                helper.getLevel(), helper.absolutePos(firstPipePos)));
        helper.setBlock(secondPipePos, itemPipeBlock.getPlacementState(
                helper.getLevel(), helper.absolutePos(secondPipePos)));

        ItemPipeBlockEntity firstPipe =
                helper.getBlockEntity(firstPipePos, ItemPipeBlockEntity.class);
        ItemPipeBlockEntity secondPipe =
                helper.getBlockEntity(secondPipePos, ItemPipeBlockEntity.class);
        BlockState firstState = helper.getLevel().getBlockState(helper.absolutePos(firstPipePos));
        BlockState secondState = helper.getLevel().getBlockState(helper.absolutePos(secondPipePos));
        BlockPos absoluteDuctPos = helper.absolutePos(new BlockPos(1, 0, 1));

        helper.assertTrue(firstPipe != null && secondPipe != null,
                "Regular item pipe segments must keep their own block entities");
        helper.assertTrue(helper.getLevel().getBlockEntity(absoluteDuctPos) == null,
                "The duct must remain a full-cube bridge without a block entity");
        helper.assertTrue(helper.getLevel().getBlockState(absoluteDuctPos).is(OritechFabricContent.ITEM_PIPE_DUCT_BLOCK),
                "The middle network node must be the registered item-pipe duct");
        helper.assertTrue(firstState.getValue(ItemPipeBlock.SOUTH) == 1
                        && secondState.getValue(ItemPipeBlock.NORTH) == 1,
                "Both regular pipe segments must connect to the duct");

        ItemPipeConnectionBlock interfaceBlock =
                (ItemPipeConnectionBlock) OritechFabricContent.ITEM_PIPE_CONNECTION_BLOCK;
        helper.assertTrue(interfaceBlock.toggleExtractSide(
                        helper.getLevel(), helper.absolutePos(firstPipePos), Direction.WEST),
                "The source-facing interface must be switched to EXTRACT before pulling");

        source.setItem(0, new ItemStack(Items.IRON_INGOT, 16));
        firstPipe.serverTick(helper.getLevel(), pipeCycleTime(firstPipe, 0));
        helper.assertTrue(source.getItem(0).getCount() == 8
                        && destination.getItem(0).getCount() == 8,
                "The first source transaction must deliver eight items through the duct");
        helper.assertTrue(firstPipe.getAutomationInventory().getItem(0).isEmpty(),
                "The duct route must not stage newly extracted items in a local buffer");

        firstPipe.serverTick(helper.getLevel(), pipeCycleTime(firstPipe, 1));
        helper.assertTrue(destination.getItem(0).getCount() == 16
                        && source.getItem(0).isEmpty(),
                "The second transaction must deliver the remaining items through the duct");
        helper.assertTrue(firstPipe.getAutomationInventory().getItem(0).isEmpty(),
                "Directly delivered items must leave no residual buffer contents");
        helper.succeed();
    }

    @GameTest
    public void itemPipeSourceTransactionDistributesMultipleSlotsAcrossTargets(GameTestHelper helper) {
        BlockPos pipePos = new BlockPos(2, 2, 2);
        BlockPos sourcePos = pipePos.west();
        BlockPos northTargetPos = pipePos.north();
        BlockPos eastTargetPos = pipePos.east();
        helper.setBlock(sourcePos, Blocks.BARREL);
        helper.setBlock(northTargetPos, Blocks.BARREL);
        helper.setBlock(eastTargetPos, Blocks.BARREL);
        helper.setBlock(pipePos, OritechFabricContent.ITEM_PIPE_BLOCK);

        BarrelBlockEntity source = helper.getBlockEntity(sourcePos, BarrelBlockEntity.class);
        BarrelBlockEntity northTarget = helper.getBlockEntity(northTargetPos, BarrelBlockEntity.class);
        BarrelBlockEntity eastTarget = helper.getBlockEntity(eastTargetPos, BarrelBlockEntity.class);
        ItemPipeBlockEntity pipe = helper.getBlockEntity(pipePos, ItemPipeBlockEntity.class);
        helper.assertTrue(source != null && northTarget != null && eastTarget != null && pipe != null,
                "The source, both output barrels and Item Pipe interface must exist");

        ItemPipeConnectionBlock interfaceBlock =
                (ItemPipeConnectionBlock) OritechFabricContent.ITEM_PIPE_CONNECTION_BLOCK;
        helper.assertTrue(interfaceBlock.toggleExtractSide(
                        helper.getLevel(), helper.absolutePos(pipePos), Direction.WEST),
                "The west-facing source port must be set to EXTRACT");

        source.setItem(0, new ItemStack(Items.IRON_INGOT, 4));
        source.setItem(1, new ItemStack(Items.GOLD_INGOT, 4));
        northTarget.setItem(0, new ItemStack(Items.IRON_INGOT, 62));
        northTarget.setItem(1, new ItemStack(Items.GOLD_INGOT, 62));
        eastTarget.setItem(0, new ItemStack(Items.IRON_INGOT, 62));
        eastTarget.setItem(1, new ItemStack(Items.GOLD_INGOT, 62));
        for (int slot = 2; slot < northTarget.getContainerSize(); slot++) {
            northTarget.setItem(slot, new ItemStack(Items.COBBLESTONE, 64));
            eastTarget.setItem(slot, new ItemStack(Items.COBBLESTONE, 64));
        }

        ItemPipeNetworkCache.NetworkSnapshot network =
                ItemPipeNetworkCache.getNetworkSnapshot(helper.getLevel(), helper.absolutePos(pipePos));
        helper.assertTrue(network.targets().size() == 2,
                "The network target cache must contain both separate destination inventories");

        pipe.serverTick(helper.getLevel(), pipeCycleTime(pipe, 0));
        helper.assertTrue(source.getItem(0).isEmpty() && source.getItem(1).isEmpty(),
                "One source transaction must process multiple resource slots within its eight-item budget");
        helper.assertTrue(northTarget.getItem(0).getCount() == 64
                        && northTarget.getItem(1).getCount() == 64
                        && eastTarget.getItem(0).getCount() == 64
                        && eastTarget.getItem(1).getCount() == 64,
                "The same source transaction must distribute partial item stacks across both targets");
        helper.assertTrue(pipe.getAutomationInventory().getItem(0).isEmpty(),
                "Direct multi-target transfers must not stage any items in the pipe buffer");
        helper.succeed();
    }



    @GameTest
    public void itemPipeRollsBackMultipleTargetInsertsWhenSourceMisreportsExtraction(GameTestHelper helper) {
        BlockPos pipePos = new BlockPos(2, 2, 2);
        BlockPos sourcePos = pipePos.west();
        BlockPos northTargetPos = pipePos.north();
        BlockPos eastTargetPos = pipePos.east();
        helper.setBlock(sourcePos, Blocks.BARREL);
        helper.setBlock(northTargetPos, Blocks.BARREL);
        helper.setBlock(eastTargetPos, Blocks.BARREL);

        ItemPipeBlock itemPipeBlock = (ItemPipeBlock) OritechFabricContent.ITEM_PIPE_BLOCK;
        BlockState placementState = itemPipeBlock.getPlacementState(
                helper.getLevel(), helper.absolutePos(pipePos));
        helper.assertTrue(placementState.getBlock() instanceof ItemPipeConnectionBlock,
                "Three adjacent inventories must promote the source pipe to an Item Pipe interface");
        helper.setBlock(pipePos, placementState);

        BarrelBlockEntity northTarget =
                helper.getBlockEntity(northTargetPos, BarrelBlockEntity.class);
        BarrelBlockEntity eastTarget =
                helper.getBlockEntity(eastTargetPos, BarrelBlockEntity.class);
        ItemPipeBlockEntity pipe = helper.getBlockEntity(pipePos, ItemPipeBlockEntity.class);
        helper.assertTrue(northTarget != null && eastTarget != null && pipe != null,
                "The two output barrels and Item Pipe interface must exist");

        ItemPipeConnectionBlock interfaceBlock =
                (ItemPipeConnectionBlock) OritechFabricContent.ITEM_PIPE_CONNECTION_BLOCK;
        helper.assertTrue(interfaceBlock.toggleExtractSide(
                        helper.getLevel(), helper.absolutePos(pipePos), Direction.WEST),
                "The west-facing source side must be explicitly configured as EXTRACT");

        for (int slot = 0; slot < northTarget.getContainerSize(); slot++) {
            northTarget.setItem(slot, new ItemStack(Items.COBBLESTONE, 64));
            eastTarget.setItem(slot, new ItemStack(Items.COBBLESTONE, 64));
        }
        northTarget.setItem(0, new ItemStack(Items.IRON_INGOT, 32));
        eastTarget.setItem(0, new ItemStack(Items.IRON_INGOT, 32));

        ItemPipeNetworkCache.NetworkSnapshot network =
                ItemPipeNetworkCache.getNetworkSnapshot(helper.getLevel(), helper.absolutePos(pipePos));
        helper.assertTrue(network.targets().size() == 2
                        && network.targets().stream().anyMatch(target ->
                                target.machinePos().equals(helper.absolutePos(northTargetPos)))
                        && network.targets().stream().anyMatch(target ->
                                target.machinePos().equals(helper.absolutePos(eastTargetPos))),
                "Both partially available output barrels must be present as separate network targets");

        MisbehavingItemSource source = new MisbehavingItemSource(64L);
        Object result;
        try {
            Method transferMethod = ItemPipeBlockEntity.class.getDeclaredMethod(
                    "transferSourceToNetwork",
                    net.minecraft.server.level.ServerLevel.class,
                    BlockPos.class,
                    Storage.class,
                    Direction.class,
                    List.class,
                    int.class);
            transferMethod.setAccessible(true);
            result = transferMethod.invoke(
                    pipe,
                    helper.getLevel(),
                    helper.absolutePos(sourcePos),
                    source,
                    Direction.WEST,
                    network.targets(),
                    64);
        } catch (ReflectiveOperationException exception) {
            throw new AssertionError("Could not invoke the Item Pipe source transaction for its adversarial test", exception);
        }

        try {
            Method movedAccessor = result.getClass().getDeclaredMethod("moved");
            Method misbehavedAccessor = result.getClass().getDeclaredMethod("handlerMisbehaved");
            movedAccessor.setAccessible(true);
            misbehavedAccessor.setAccessible(true);
            long moved = (long) movedAccessor.invoke(result);
            boolean handlerMisbehaved = (boolean) misbehavedAccessor.invoke(result);

            helper.assertTrue(handlerMisbehaved && moved == 0L,
                    "A source mismatch after the first target must abort the entire per-source transfer");
        } catch (ReflectiveOperationException exception) {
            throw new AssertionError("Could not inspect the Item Pipe source transaction result", exception);
        }

        helper.assertTrue(source.extractionCalls() == 3,
                "The source must simulate once, fulfill the first target, then misreport the second extraction");
        helper.assertTrue(source.amount() == 64L,
                "The uncommitted root transaction must restore the complete source stack");
        helper.assertTrue(northTarget.getItem(0).getCount() == 32
                        && eastTarget.getItem(0).getCount() == 32,
                "Both target insertions must roll back, including the earlier successful partial insert");
        helper.assertTrue(pipe.getAutomationInventory().getItem(0).isEmpty(),
                "A failed direct source transfer must not stage items in the pipe buffer");
        helper.succeed();
    }


    @GameTest
    public void itemPipeNetworkCacheInvalidatesOnEndpointTopologyChanges(GameTestHelper helper) {
        BlockPos firstPipePos = new BlockPos(2, 2, 2);
        BlockPos secondPipePos = firstPipePos.east();
        BlockPos ductPos = secondPipePos.east();
        BlockPos thirdPipePos = ductPos.east();
        BlockPos sourcePos = firstPipePos.west();
        BlockPos firstTargetPos = thirdPipePos.east();
        BlockPos secondTargetPos = secondPipePos.north();

        helper.setBlock(sourcePos, Blocks.BARREL);
        helper.setBlock(firstTargetPos, Blocks.BARREL);
        helper.setBlock(firstPipePos, OritechFabricContent.ITEM_PIPE_BLOCK);
        helper.setBlock(secondPipePos, OritechFabricContent.ITEM_PIPE_BLOCK);
        helper.setBlock(ductPos, OritechFabricContent.ITEM_PIPE_DUCT_BLOCK);
        helper.setBlock(thirdPipePos, OritechFabricContent.ITEM_PIPE_BLOCK);

        ItemPipeConnectionBlock interfaceBlock =
                (ItemPipeConnectionBlock) OritechFabricContent.ITEM_PIPE_CONNECTION_BLOCK;
        helper.assertTrue(interfaceBlock.toggleExtractSide(
                        helper.getLevel(), helper.absolutePos(firstPipePos), Direction.WEST),
                "The west source port must be marked EXTRACT so it is excluded from output targets");

        ItemPipeNetworkCache.NetworkSnapshot firstSnapshot =
                ItemPipeNetworkCache.getNetworkSnapshot(helper.getLevel(), helper.absolutePos(firstPipePos));
        int firstBuildCount = ItemPipeNetworkCache.getBuildCount(helper.getLevel());
        ItemPipeNetworkCache.NetworkSnapshot sharedSnapshot =
                ItemPipeNetworkCache.getNetworkSnapshot(helper.getLevel(), helper.absolutePos(thirdPipePos));
        helper.assertTrue(firstSnapshot == sharedSnapshot,
                "Pipe segments connected through a duct must share one immutable network snapshot");
        helper.assertTrue(firstSnapshot.nodes().contains(helper.absolutePos(ductPos))
                        && firstSnapshot.targets().size() == 1
                        && firstSnapshot.targets().get(0).machinePos().equals(helper.absolutePos(firstTargetPos)),
                "The initial network must include the duct node and only the east output barrel");

        helper.setBlock(secondTargetPos, Blocks.BARREL);
        ItemPipeNetworkCache.NetworkSnapshot afterAddition =
                ItemPipeNetworkCache.getNetworkSnapshot(helper.getLevel(), helper.absolutePos(secondPipePos));
        int afterAdditionBuildCount = ItemPipeNetworkCache.getBuildCount(helper.getLevel());
        helper.assertTrue(afterAddition != firstSnapshot
                        && afterAdditionBuildCount > firstBuildCount
                        && afterAddition.targets().size() == 2,
                "Adding an endpoint must invalidate and rebuild the shared target cache");

        helper.setBlock(secondTargetPos, Blocks.AIR);
        ItemPipeNetworkCache.NetworkSnapshot afterRemoval =
                ItemPipeNetworkCache.getNetworkSnapshot(helper.getLevel(), helper.absolutePos(firstPipePos));
        helper.assertTrue(afterRemoval != afterAddition
                        && ItemPipeNetworkCache.getBuildCount(helper.getLevel()) > afterAdditionBuildCount
                        && afterRemoval.targets().size() == 1,
                "Removing an endpoint must invalidate the snapshot without leaving a stale target");
        helper.succeed();
    }


    @GameTest
    public void itemPipeNetworkCacheKeepsDifferentFacesOfOneMachine(GameTestHelper helper) {
        BlockPos barrelPos = new BlockPos(3, 2, 3);
        BlockPos westInterfacePos = barrelPos.west();
        BlockPos westBridgePos = westInterfacePos.south();
        BlockPos ductPos = westBridgePos.east();
        BlockPos eastBridgePos = ductPos.east();
        BlockPos eastInterfacePos = barrelPos.east();

        helper.setBlock(barrelPos, Blocks.BARREL);
        helper.setBlock(westInterfacePos, OritechFabricContent.ITEM_PIPE_BLOCK);
        helper.setBlock(westBridgePos, OritechFabricContent.ITEM_PIPE_BLOCK);
        helper.setBlock(ductPos, OritechFabricContent.ITEM_PIPE_DUCT_BLOCK);
        helper.setBlock(eastBridgePos, OritechFabricContent.ITEM_PIPE_BLOCK);
        helper.setBlock(eastInterfacePos, OritechFabricContent.ITEM_PIPE_BLOCK);

        BlockState westState = helper.getLevel().getBlockState(helper.absolutePos(westInterfacePos));
        BlockState eastState = helper.getLevel().getBlockState(helper.absolutePos(eastInterfacePos));
        helper.assertTrue(westState.getBlock() instanceof ItemPipeConnectionBlock
                        && eastState.getBlock() instanceof ItemPipeConnectionBlock,
                "Both sides of the same barrel must promote to separate item-pipe interfaces");

        ItemPipeBlockEntity westPipe =
                helper.getBlockEntity(westInterfacePos, ItemPipeBlockEntity.class);
        helper.assertTrue(westPipe != null, "The west-facing interface BlockEntity must exist");
        ItemPipeNetworkCache.NetworkSnapshot network =
                ItemPipeNetworkCache.getNetworkSnapshot(helper.getLevel(), helper.absolutePos(westInterfacePos));
        helper.assertTrue(network.targets().size() == 2
                        && network.targets().stream().allMatch(target -> target.machinePos().equals(helper.absolutePos(barrelPos)))
                        && network.targets().stream().anyMatch(target -> target.insertedFrom() == Direction.WEST)
                        && network.targets().stream().anyMatch(target -> target.insertedFrom() == Direction.EAST),
                "The same machine must retain separate WEST and EAST item-storage ports in the target cache");
        helper.succeed();
    }

    @GameTest
    public void itemPipeBufferedLegacyContentsDistributeAcrossMultipleTargets(GameTestHelper helper) {
        BlockPos pipePos = new BlockPos(2, 2, 2);
        BlockPos northTargetPos = pipePos.north();
        BlockPos eastTargetPos = pipePos.east();
        helper.setBlock(northTargetPos, Blocks.BARREL);
        helper.setBlock(eastTargetPos, Blocks.BARREL);
        helper.setBlock(pipePos, OritechFabricContent.ITEM_PIPE_BLOCK);

        BarrelBlockEntity northTarget = helper.getBlockEntity(northTargetPos, BarrelBlockEntity.class);
        BarrelBlockEntity eastTarget = helper.getBlockEntity(eastTargetPos, BarrelBlockEntity.class);
        ItemPipeBlockEntity pipe = helper.getBlockEntity(pipePos, ItemPipeBlockEntity.class);
        helper.assertTrue(northTarget != null && eastTarget != null && pipe != null,
                "Both target barrels and the buffered pipe segment must exist");

        northTarget.setItem(0, new ItemStack(Items.IRON_INGOT, 60));
        eastTarget.setItem(0, new ItemStack(Items.IRON_INGOT, 60));
        for (int slot = 1; slot < northTarget.getContainerSize(); slot++) {
            northTarget.setItem(slot, new ItemStack(Items.COBBLESTONE, 64));
            eastTarget.setItem(slot, new ItemStack(Items.COBBLESTONE, 64));
        }
        pipe.getAutomationInventory().setItem(0, new ItemStack(Items.IRON_INGOT, 8));

        ItemPipeNetworkCache.NetworkSnapshot network =
                ItemPipeNetworkCache.getNetworkSnapshot(helper.getLevel(), helper.absolutePos(pipePos));
        helper.assertTrue(network.targets().size() == 2,
                "The legacy buffer route must see both cached output targets");

        pipe.serverTick(helper.getLevel(), pipeCycleTime(pipe, 0));
        helper.assertTrue(northTarget.getItem(0).getCount() == 64
                        && eastTarget.getItem(0).getCount() == 64,
                "Legacy buffered items must distribute the same transfer budget across both partial outputs");
        helper.assertTrue(pipe.getAutomationInventory().getItem(0).isEmpty(),
                "The buffered transfer must commit only after both target insertions complete");
        helper.succeed();
    }
    @GameTest
    public void pipeBoosterExposesBoundedSidedEnergyStorage(GameTestHelper helper) {
        BlockPos boosterPos = new BlockPos(1, 1, 1);
        helper.setBlock(boosterPos, OritechFabricContent.PIPE_BOOSTER_BLOCK);

        PipeBoosterBlockEntity booster =
                helper.getBlockEntity(boosterPos, PipeBoosterBlockEntity.class);
        helper.assertTrue(booster != null,
                "Placing Pipe Booster must create its block entity");

        EnergyStorage storage = EnergyStorage.SIDED.find(
                helper.getLevel(), helper.absolutePos(boosterPos), Direction.UP);
        helper.assertTrue(storage != null && storage.supportsInsertion(),
                "Pipe Booster must expose Team Reborn Energy through the sided block lookup");
        helper.assertTrue(!storage.supportsExtraction(),
                "Pipe Booster energy must not be externally extracted");
        helper.assertTrue(storage.getCapacity() == PipeBoosterBlockEntity.ENERGY_CAPACITY,
                "Pipe Booster must retain the upstream 50,000 energy capacity");

        try (Transaction transaction = Transaction.openOuter()) {
            long inserted = storage.insert(5_000L, transaction);
            helper.assertTrue(inserted == PipeBoosterBlockEntity.MAX_ENERGY_RECEIVE_PER_OPERATION,
                    "Pipe Booster must limit a single incoming energy operation to 4,000");
            transaction.commit();
        }

        try (Transaction transaction = Transaction.openOuter()) {
            long extracted = storage.extract(1L, transaction);
            helper.assertTrue(extracted == 0L,
                    "External storage providers must not be able to extract Pipe Booster energy");
        }

        helper.assertTrue(booster.getStoredEnergy() == 4_000L,
                "The committed energy insertion must be persisted in the Booster storage");
        helper.succeed();
    }


    @GameTest
    public void pipeBoosterEnergySurvivesBlockEntitySerialization(GameTestHelper helper) {
        BlockPos boosterPos = new BlockPos(1, 1, 1);
        helper.setBlock(boosterPos, OritechFabricContent.PIPE_BOOSTER_BLOCK);

        PipeBoosterBlockEntity booster =
                helper.getBlockEntity(boosterPos, PipeBoosterBlockEntity.class);
        helper.assertTrue(booster != null, "Placing Pipe Booster must create its block entity");
        helper.assertTrue(booster.receiveEnergy(2_375L) == 2_375L,
                "The Booster must accept the test charge before serialization");

        var saved = booster.saveWithFullMetadata(helper.getLevel().registryAccess());
        BlockEntity restoredEntity = BlockEntity.loadStatic(
                booster.getBlockPos(), booster.getBlockState(), saved, helper.getLevel().registryAccess());
        helper.assertTrue(restoredEntity instanceof PipeBoosterBlockEntity,
                "Full BlockEntity metadata must recreate a Pipe Booster instance");

        PipeBoosterBlockEntity restored = (PipeBoosterBlockEntity) restoredEntity;
        helper.assertTrue(restored.getStoredEnergy() == 2_375L,
                "The Booster energy amount must survive a full save/load round trip");

        saved.putLong("energy_stored", PipeBoosterBlockEntity.ENERGY_CAPACITY + 1L);
        BlockEntity clampedEntity = BlockEntity.loadStatic(
                booster.getBlockPos(), booster.getBlockState(), saved, helper.getLevel().registryAccess());
        helper.assertTrue(clampedEntity instanceof PipeBoosterBlockEntity
                        && ((PipeBoosterBlockEntity) clampedEntity).getStoredEnergy()
                        == PipeBoosterBlockEntity.ENERGY_CAPACITY,
                "Loaded energy data above capacity must be clamped to the Booster's maximum");
        helper.succeed();
    }

    @GameTest
    public void existingMachinesExposeTheirOriginalEnergyInsertionLimits(GameTestHelper helper) {
        BlockPos pumpPos = new BlockPos(2, 2, 2);
        BlockPos pulverizerPos = pumpPos.east();
        helper.setBlock(pumpPos, OritechFabricContent.PUMP_BLOCK);
        helper.setBlock(pulverizerPos, OritechFabricContent.PULVERIZER_BLOCK);

        EnergyStorage pumpStorage = EnergyStorage.SIDED.find(
                helper.getLevel(), helper.absolutePos(pumpPos), Direction.WEST);
        EnergyStorage pulverizerStorage = EnergyStorage.SIDED.find(
                helper.getLevel(), helper.absolutePos(pulverizerPos), Direction.WEST);
        helper.assertTrue(pumpStorage != null && pulverizerStorage != null,
                "Pump and Pulverizer must both expose their existing Oritech buffers through the sided Energy API");

        try (Transaction transaction = Transaction.openOuter()) {
            helper.assertTrue(pumpStorage.insert(5_000L, transaction) == PumpBlockEntity.MAX_ENERGY_RECEIVE_PER_TICK,
                    "The Pump Energy API adapter must preserve its 1,000-per-operation insertion limit");
            helper.assertTrue(pulverizerStorage.insert(5_000L, transaction) == 256L,
                    "The Pulverizer Energy API adapter must preserve its 256-per-operation insertion limit");
            transaction.commit();
        }

        helper.assertTrue(pumpStorage.getAmount() == PumpBlockEntity.MAX_ENERGY_RECEIVE_PER_TICK
                        && pulverizerStorage.getAmount() == 256L,
                "Committed sided API transfers must update the machines' original energy buffers");
        helper.succeed();
    }

    @GameTest
    public void energyPipeSharesNetworkCacheAndRotatesTargets(GameTestHelper helper) {
        BlockPos firstPipePos = new BlockPos(2, 2, 2);
        BlockPos secondPipePos = firstPipePos.east();
        BlockPos firstTargetPos = firstPipePos.north();
        BlockPos secondTargetPos = secondPipePos.north();

        helper.setBlock(firstPipePos, OritechFabricContent.ENERGY_PIPE_BLOCK);
        helper.setBlock(secondPipePos, OritechFabricContent.ENERGY_PIPE_BLOCK);
        helper.setBlock(firstTargetPos, OritechFabricContent.PIPE_BOOSTER_BLOCK);
        helper.setBlock(secondTargetPos, OritechFabricContent.PIPE_BOOSTER_BLOCK);

        EnergyPipeBlockEntity firstPipe =
                helper.getBlockEntity(firstPipePos, EnergyPipeBlockEntity.class);
        EnergyPipeBlockEntity secondPipe =
                helper.getBlockEntity(secondPipePos, EnergyPipeBlockEntity.class);
        PipeBoosterBlockEntity firstTarget =
                helper.getBlockEntity(firstTargetPos, PipeBoosterBlockEntity.class);
        PipeBoosterBlockEntity secondTarget =
                helper.getBlockEntity(secondTargetPos, PipeBoosterBlockEntity.class);
        helper.assertTrue(firstPipe != null && secondPipe != null
                        && firstTarget != null && secondTarget != null,
                "Both Energy Pipe segments and both sided energy targets must exist");

        EnergyPipeNetworkCache.NetworkSnapshot snapshot =
                EnergyPipeNetworkCache.getNetworkSnapshot(helper.getLevel(), helper.absolutePos(firstPipePos));
        EnergyPipeNetworkCache.NetworkSnapshot sharedSnapshot =
                EnergyPipeNetworkCache.getNetworkSnapshot(helper.getLevel(), helper.absolutePos(secondPipePos));
        helper.assertTrue(snapshot == sharedSnapshot && snapshot.nodes().size() == 2
                        && snapshot.targets().size() == 2,
                "Connected Energy Pipe segments must share one cache snapshot with both separate output targets");

        EnergyStorage firstTargetStorage = EnergyStorage.SIDED.find(
                helper.getLevel(), helper.absolutePos(firstTargetPos), Direction.SOUTH);
        EnergyStorage secondTargetStorage = EnergyStorage.SIDED.find(
                helper.getLevel(), helper.absolutePos(secondTargetPos), Direction.SOUTH);
        helper.assertTrue(firstTargetStorage != null && secondTargetStorage != null,
                "Both Boosters must be exposed through the standard sided Energy API");

        firstTarget.getEnergyStorage().amount = PipeBoosterBlockEntity.ENERGY_CAPACITY;
        secondTarget.getEnergyStorage().amount = PipeBoosterBlockEntity.ENERGY_CAPACITY;
        helper.assertTrue(firstPipe.receiveEnergy(4_000L) == 4_000L,
                "The source pipe must accept one normal transfer budget");

        int initialStart = Math.floorMod(firstPipe.getBlockPos().hashCode(), snapshot.targets().size());
        firstPipe.serverTick(helper.getLevel(), 0L);
        int rotatedStart = Math.floorMod(initialStart + 1, snapshot.targets().size());
        helper.assertTrue(firstTarget.getStoredEnergy() == PipeBoosterBlockEntity.ENERGY_CAPACITY
                        && secondTarget.getStoredEnergy() == PipeBoosterBlockEntity.ENERGY_CAPACITY
                        && firstPipe.getStoredEnergy() == 4_000L,
                "A blocked attempt must preserve source energy and both full outputs");
        helper.assertTrue(energyPipeNextTargetIndex(firstPipe) == rotatedStart,
                "When every receiver rejects energy, the next attempt must rotate its starting endpoint");

        EnergyPipeNetworkCache.Target nextTarget = snapshot.targets().get(rotatedStart);
        EnergyPipeNetworkCache.Target otherTarget = snapshot.targets().get((rotatedStart + 1) % 2);
        PipeBoosterBlockEntity nextBooster = nextTarget.machinePos().equals(helper.absolutePos(firstTargetPos))
                ? firstTarget : secondTarget;
        PipeBoosterBlockEntity otherBooster = otherTarget.machinePos().equals(helper.absolutePos(firstTargetPos))
                ? firstTarget : secondTarget;
        nextBooster.getEnergyStorage().amount = PipeBoosterBlockEntity.ENERGY_CAPACITY - 1_000L;
        otherBooster.getEnergyStorage().amount = PipeBoosterBlockEntity.ENERGY_CAPACITY - 2_000L;

        firstPipe.serverTick(helper.getLevel(), 1L);
        helper.assertTrue(nextBooster.getStoredEnergy() == PipeBoosterBlockEntity.ENERGY_CAPACITY
                        && otherBooster.getStoredEnergy() == PipeBoosterBlockEntity.ENERGY_CAPACITY
                        && firstPipe.getStoredEnergy() == 1_000L,
                "One transaction must fill two partially available targets in the rotated order");
        helper.assertTrue(energyPipeNextTargetIndex(firstPipe) == rotatedStart,
                "After the last successful endpoint, the next cycle must continue after that endpoint");

        otherBooster.getEnergyStorage().amount = PipeBoosterBlockEntity.ENERGY_CAPACITY - 1_000L;
        firstPipe.serverTick(helper.getLevel(), 2L);
        helper.assertTrue(otherBooster.getStoredEnergy() == PipeBoosterBlockEntity.ENERGY_CAPACITY
                        && firstPipe.getStoredEnergy() == 0L,
                "The next transfer cycle must deliver the remaining source energy");
        helper.succeed();
    }

    @GameTest
    public void energyPipeRollsBackEarlierTargetsWhenSourceMisreportsExtraction(GameTestHelper helper) {
        BlockPos pipePos = new BlockPos(2, 2, 2);
        BlockPos firstTargetPos = pipePos.north();
        BlockPos secondTargetPos = pipePos.east();
        helper.setBlock(pipePos, OritechFabricContent.ENERGY_PIPE_BLOCK);
        helper.setBlock(firstTargetPos, OritechFabricContent.PIPE_BOOSTER_BLOCK);
        helper.setBlock(secondTargetPos, OritechFabricContent.PIPE_BOOSTER_BLOCK);

        EnergyPipeBlockEntity pipe = helper.getBlockEntity(pipePos, EnergyPipeBlockEntity.class);
        PipeBoosterBlockEntity firstTarget = helper.getBlockEntity(firstTargetPos, PipeBoosterBlockEntity.class);
        PipeBoosterBlockEntity secondTarget = helper.getBlockEntity(secondTargetPos, PipeBoosterBlockEntity.class);
        helper.assertTrue(pipe != null && firstTarget != null && secondTarget != null,
                "The source Energy Pipe and both Booster targets must exist");

        firstTarget.getEnergyStorage().amount = PipeBoosterBlockEntity.ENERGY_CAPACITY - 1_000L;
        secondTarget.getEnergyStorage().amount = PipeBoosterBlockEntity.ENERGY_CAPACITY - 1_000L;
        MisbehavingEnergySource source = new MisbehavingEnergySource(2_000L);
        EnergyPipeNetworkCache.NetworkSnapshot network =
                EnergyPipeNetworkCache.getNetworkSnapshot(helper.getLevel(), helper.absolutePos(pipePos));
        helper.assertTrue(network.targets().size() == 2,
                "Both partially available Booster endpoints must be included in the network snapshot");

        Object result;
        try {
            Method transferMethod = EnergyPipeBlockEntity.class.getDeclaredMethod(
                    "transferSourceToNetwork",
                    net.minecraft.server.level.ServerLevel.class,
                    EnergyStorage.class,
                    List.class,
                    int.class);
            transferMethod.setAccessible(true);
            result = transferMethod.invoke(pipe, helper.getLevel(), source, network.targets(), 0);
        } catch (ReflectiveOperationException exception) {
            throw new AssertionError("Could not invoke the Energy Pipe source transaction for its adversarial test", exception);
        }

        try {
            Method movedAccessor = result.getClass().getDeclaredMethod("moved");
            Method misbehavedAccessor = result.getClass().getDeclaredMethod("handlerMisbehaved");
            movedAccessor.setAccessible(true);
            misbehavedAccessor.setAccessible(true);
            helper.assertTrue((boolean) misbehavedAccessor.invoke(result)
                            && (long) movedAccessor.invoke(result) == 0L,
                    "A second extraction mismatch must abort the complete per-source transaction");
        } catch (ReflectiveOperationException exception) {
            throw new AssertionError("Could not inspect the Energy Pipe transaction result", exception);
        }

        helper.assertTrue(source.extractionCalls() == 2 && source.getAmount() == 2_000L,
                "The adversarial source must be restored after its second extraction returns only half");
        helper.assertTrue(firstTarget.getStoredEnergy() == PipeBoosterBlockEntity.ENERGY_CAPACITY - 1_000L
                        && secondTarget.getStoredEnergy() == PipeBoosterBlockEntity.ENERGY_CAPACITY - 1_000L,
                "Both target inserts must roll back, including the first successful partial insert");
        helper.succeed();
    }

    @GameTest
    public void energyPipeNetworkCacheInvalidatesWhenEndpointsChange(GameTestHelper helper) {
        BlockPos firstPipePos = new BlockPos(2, 2, 2);
        BlockPos secondPipePos = firstPipePos.east();
        BlockPos firstTargetPos = firstPipePos.north();
        BlockPos secondTargetPos = firstPipePos.south();

        helper.setBlock(firstPipePos, OritechFabricContent.ENERGY_PIPE_BLOCK);
        helper.setBlock(secondPipePos, OritechFabricContent.ENERGY_PIPE_BLOCK);
        helper.setBlock(firstTargetPos, OritechFabricContent.PIPE_BOOSTER_BLOCK);

        EnergyPipeNetworkCache.NetworkSnapshot initial =
                EnergyPipeNetworkCache.getNetworkSnapshot(helper.getLevel(), helper.absolutePos(firstPipePos));
        int firstBuildCount = EnergyPipeNetworkCache.getBuildCount(helper.getLevel());
        helper.assertTrue(initial.targets().size() == 1,
                "The initial Energy Pipe network must contain exactly one output endpoint");

        helper.setBlock(secondTargetPos, OritechFabricContent.PIPE_BOOSTER_BLOCK);
        helper.assertTrue(helper.getBlockEntity(firstPipePos, EnergyPipeBlockEntity.class) != null
                        && helper.getLevel().getBlockEntity(helper.absolutePos(secondPipePos)) == null,
                "Only the machine-facing connection variant may own an energy buffer; ordinary segments remain node-only");
        EnergyPipeNetworkCache.NetworkSnapshot afterAddition =
                EnergyPipeNetworkCache.getNetworkSnapshot(helper.getLevel(), helper.absolutePos(firstPipePos));
        int afterAdditionBuildCount = EnergyPipeNetworkCache.getBuildCount(helper.getLevel());
        helper.assertTrue(afterAddition != initial && afterAddition.targets().size() == 2
                        && afterAdditionBuildCount > firstBuildCount,
                "Adding an endpoint beside any component node must invalidate the shared cache");

        helper.setBlock(secondTargetPos, Blocks.AIR);
        EnergyPipeNetworkCache.NetworkSnapshot afterRemoval =
                EnergyPipeNetworkCache.getNetworkSnapshot(helper.getLevel(), helper.absolutePos(firstPipePos));
        helper.assertTrue(afterRemoval != afterAddition && afterRemoval.targets().size() == 1
                        && EnergyPipeNetworkCache.getBuildCount(helper.getLevel()) > afterAdditionBuildCount,
                "Removing an endpoint must rebuild the snapshot without its stale target");
        helper.succeed();
    }

    @GameTest
    public void energyPipeCanChargePipeBooster(GameTestHelper helper) {
        helper.setBlock(0, 0, 0, OritechFabricContent.ENERGY_PIPE_BLOCK);
        helper.setBlock(1, 0, 0, OritechFabricContent.PIPE_BOOSTER_BLOCK);

        EnergyPipeBlockEntity energyPipe =
                helper.getBlockEntity(new BlockPos(0, 0, 0), EnergyPipeBlockEntity.class);
        PipeBoosterBlockEntity booster =
                helper.getBlockEntity(new BlockPos(1, 0, 0), PipeBoosterBlockEntity.class);
        helper.assertTrue(energyPipe != null && booster != null,
                "Energy Pipe and Pipe Booster block entities must both be present");

        helper.assertTrue(energyPipe.receiveEnergy(8_000L) == 8_000L,
                "The test Energy Pipe must accept the initial eight-thousand energy buffer");
        energyPipe.serverTick(helper.getLevel());

        helper.assertTrue(booster.getStoredEnergy() == PipeBoosterBlockEntity.MAX_ENERGY_RECEIVE_PER_OPERATION,
                "Oritech's existing energy network must charge the Booster up to its four-thousand input limit");
        helper.assertTrue(energyPipe.getStoredEnergy() == 4_000L,
                "Energy that the Booster cannot accept in one operation must remain buffered in the Energy Pipe");
        helper.succeed();
    }


    @GameTest
    public void fluidPipeInterfaceTracksSixIndependentExtractSides(GameTestHelper helper) {
        BlockPos interfacePos = new BlockPos(3, 3, 3);
        for (Direction side : Direction.values()) {
            helper.setBlock(interfacePos.relative(side), OritechFabricContent.PUMP_BLOCK);
        }
        helper.setBlock(interfacePos, OritechFabricContent.FLUID_PIPE_BLOCK);

        BlockPos absoluteInterfacePos = helper.absolutePos(interfacePos);
        BlockState interfaceState = helper.getLevel().getBlockState(absoluteInterfacePos);
        helper.assertTrue(interfaceState.getBlock() instanceof FluidPipeConnectionBlock,
                "A Fluid Pipe next to a fluid handler must promote to its dedicated interface block");

        FluidPipeConnectionBlock interfaceBlock =
                (FluidPipeConnectionBlock) OritechFabricContent.FLUID_PIPE_CONNECTION_BLOCK;
        for (Direction side : Direction.values()) {
            helper.assertTrue(interfaceBlock.toggleExtractSide(
                            helper.getLevel(), absoluteInterfacePos, side),
                    "Every connected fluid handler side must be independently switchable to EXTRACT: " + side);
            interfaceState = helper.getLevel().getBlockState(absoluteInterfacePos);
            for (Direction checkedSide : Direction.values()) {
                int expected = interfaceBlock.isSideExtracting(interfaceState, checkedSide)
                        ? FluidPipeConnectionBlock.EXTRACT : FluidPipeBlock.CONNECTION;
                helper.assertTrue(interfaceState.getValue(FluidPipeBlock.property(checkedSide)) == expected,
                        "Changing " + side + " must not alter the state on " + checkedSide);
            }
        }

        for (Direction side : Direction.values()) {
            helper.assertTrue(interfaceBlock.isSideExtracting(
                            helper.getLevel().getBlockState(absoluteInterfacePos), side),
                    "All six directions must retain their independently selected EXTRACT state");
        }

        for (Direction side : Direction.values()) {
            helper.assertTrue(interfaceBlock.toggleExtractSide(
                            helper.getLevel(), absoluteInterfacePos, side),
                    "Every EXTRACT side must be switchable back to CONNECTION: " + side);
        }
        interfaceState = helper.getLevel().getBlockState(absoluteInterfacePos);
        for (Direction side : Direction.values()) {
            helper.assertTrue(interfaceState.getValue(FluidPipeBlock.property(side)) == FluidPipeBlock.CONNECTION,
                    "Toggling all sides off must restore ordinary connections");
        }
        helper.succeed();
    }


    @GameTest
    public void fluidPipeExtractsOnlyFromSelectedExtractSides(GameTestHelper helper) {
        BlockPos interfacePos = new BlockPos(2, 2, 2);
        BlockPos westSourcePos = interfacePos.relative(Direction.WEST);
        BlockPos northConnectionPos = interfacePos.relative(Direction.NORTH);
        BlockPos southOutputPos = interfacePos.relative(Direction.SOUTH);
        helper.setBlock(westSourcePos, OritechFabricContent.PUMP_BLOCK);
        helper.setBlock(northConnectionPos, OritechFabricContent.PUMP_BLOCK);
        helper.setBlock(southOutputPos, OritechFabricContent.PUMP_BLOCK);
        helper.setBlock(interfacePos, OritechFabricContent.FLUID_PIPE_BLOCK);

        PumpBlockEntity westSource =
                helper.getBlockEntity(westSourcePos, PumpBlockEntity.class);
        PumpBlockEntity northConnection =
                helper.getBlockEntity(northConnectionPos, PumpBlockEntity.class);
        PumpBlockEntity southOutput =
                helper.getBlockEntity(southOutputPos, PumpBlockEntity.class);
        FluidPipeBlockEntity pipe =
                helper.getBlockEntity(interfacePos, FluidPipeBlockEntity.class);
        helper.assertTrue(westSource != null && northConnection != null
                        && southOutput != null && pipe != null,
                "Both source candidates, the output Pump and the Fluid Pipe interface must exist");

        try (Transaction transaction = Transaction.openOuter()) {
            helper.assertTrue(westSource.getFluidStorage().insert(WATER, 20_000L, transaction) == 20_000L,
                    "The west source must receive its test fluid");
            helper.assertTrue(northConnection.getFluidStorage().insert(
                            WATER, PumpBlockEntity.FLUID_CAPACITY, transaction)
                            == PumpBlockEntity.FLUID_CAPACITY,
                    "The unselected north CONNECTION must be full so it cannot receive fluid");
            transaction.commit();
        }

        BlockPos absoluteInterfacePos = helper.absolutePos(interfacePos);
        FluidPipeConnectionBlock interfaceBlock =
                (FluidPipeConnectionBlock) OritechFabricContent.FLUID_PIPE_CONNECTION_BLOCK;
        helper.assertTrue(interfaceBlock.toggleExtractSide(
                        helper.getLevel(), absoluteInterfacePos, Direction.WEST),
                "The west side must be configured as an extraction source");

        BlockState state = helper.getLevel().getBlockState(absoluteInterfacePos);
        helper.assertTrue(interfaceBlock.isSideExtracting(state, Direction.WEST)
                        && !interfaceBlock.isSideExtracting(state, Direction.NORTH),
                "Only the selected west side may be configured for extraction");

        pipe.serverTick(helper.getLevel());
        helper.assertTrue(pipe.getFluidStorage().amount() == 0L,
                "A source transfer must go directly to its network output instead of staging a new buffer");
        helper.assertTrue(westSource.getFluidStorage().amount()
                        == 20_000L - FluidPipeBlockEntity.TRANSFER_PER_TICK,
                "The selected west EXTRACT side must be the only side that drains fluid");
        helper.assertTrue(northConnection.getFluidStorage().amount() == PumpBlockEntity.FLUID_CAPACITY,
                "The neighboring north CONNECTION side must never be used as an extraction source");
        helper.assertTrue(southOutput.getFluidStorage().amount() == FluidPipeBlockEntity.TRANSFER_PER_TICK,
                "The accepted source fluid must be delivered to the south output in the same transfer");
        helper.succeed();
    }

    @GameTest
    public void fluidPipeDoesNotRouteIntoExtractingInterfaces(GameTestHelper helper) {
        BlockPos sourcePos = new BlockPos(0, 1, 1);
        BlockPos firstPipePos = new BlockPos(1, 1, 1);
        BlockPos middlePipePos = new BlockPos(2, 1, 1);
        BlockPos lastPipePos = new BlockPos(3, 1, 1);
        BlockPos fullConnectionPos = new BlockPos(2, 1, 0);
        BlockPos extractOnlyConnectionPos = new BlockPos(4, 1, 1);

        helper.setBlock(sourcePos, OritechFabricContent.PUMP_BLOCK);
        helper.setBlock(fullConnectionPos, OritechFabricContent.PUMP_BLOCK);
        helper.setBlock(extractOnlyConnectionPos, OritechFabricContent.PUMP_BLOCK);
        helper.setBlock(firstPipePos, OritechFabricContent.FLUID_PIPE_BLOCK);
        helper.setBlock(middlePipePos, OritechFabricContent.FLUID_PIPE_BLOCK);
        helper.setBlock(lastPipePos, OritechFabricContent.FLUID_PIPE_BLOCK);

        PumpBlockEntity source = helper.getBlockEntity(sourcePos, PumpBlockEntity.class);
        PumpBlockEntity fullConnection = helper.getBlockEntity(fullConnectionPos, PumpBlockEntity.class);
        PumpBlockEntity extractOnlyConnection =
                helper.getBlockEntity(extractOnlyConnectionPos, PumpBlockEntity.class);
        FluidPipeBlockEntity firstPipe = helper.getBlockEntity(firstPipePos, FluidPipeBlockEntity.class);
        helper.assertTrue(source != null && fullConnection != null && extractOnlyConnection != null && firstPipe != null,
                "The source, network interfaces and both output candidates must exist");

        try (Transaction transaction = Transaction.openOuter()) {
            helper.assertTrue(source.getFluidStorage().insert(WATER, 20_000L, transaction) == 20_000L,
                    "The extraction source must contain water");
            helper.assertTrue(fullConnection.getFluidStorage().insert(
                            WATER, PumpBlockEntity.FLUID_CAPACITY, transaction)
                            == PumpBlockEntity.FLUID_CAPACITY,
                    "The ordinary CONNECTION endpoint must start full and reject further fluid");
            transaction.commit();
        }

        FluidPipeConnectionBlock interfaceBlock =
                (FluidPipeConnectionBlock) OritechFabricContent.FLUID_PIPE_CONNECTION_BLOCK;
        helper.assertTrue(interfaceBlock.toggleExtractSide(
                        helper.getLevel(), helper.absolutePos(firstPipePos), Direction.WEST),
                "The first interface must mark the source side as EXTRACT");
        helper.assertTrue(interfaceBlock.toggleExtractSide(
                        helper.getLevel(), helper.absolutePos(lastPipePos), Direction.EAST),
                "The remote pump must be marked as EXTRACT-only");

        firstPipe.serverTick(helper.getLevel());
        helper.assertTrue(firstPipe.getFluidStorage().amount() == 0L,
                "A failed source-side attempt must not stage fluid in the pipe buffer");
        helper.assertTrue(source.getFluidStorage().amount() == 20_000L,
                "When every ordinary endpoint is full and the other endpoint is EXTRACT-only, the source transaction must roll back");
        helper.assertTrue(fullConnection.getFluidStorage().amount() == PumpBlockEntity.FLUID_CAPACITY,
                "The full ordinary endpoint must remain unchanged");
        helper.assertTrue(extractOnlyConnection.getFluidStorage().amount() == 0L,
                "A remote EXTRACT interface must not be treated as an output target");
        helper.succeed();
    }
    @GameTest
    public void fluidPipeDistributesOneTransferAcrossMultipleTargets(GameTestHelper helper) {
        BlockPos pipePos = new BlockPos(2, 2, 2);
        BlockPos northPumpPos = pipePos.relative(Direction.NORTH);
        BlockPos eastPumpPos = pipePos.relative(Direction.EAST);
        helper.setBlock(northPumpPos, OritechFabricContent.PUMP_BLOCK);
        helper.setBlock(eastPumpPos, OritechFabricContent.PUMP_BLOCK);
        helper.setBlock(pipePos, OritechFabricContent.FLUID_PIPE_BLOCK);

        PumpBlockEntity northPump = helper.getBlockEntity(northPumpPos, PumpBlockEntity.class);
        PumpBlockEntity eastPump = helper.getBlockEntity(eastPumpPos, PumpBlockEntity.class);
        FluidPipeBlockEntity pipe = helper.getBlockEntity(pipePos, FluidPipeBlockEntity.class);
        helper.assertTrue(northPump != null && eastPump != null && pipe != null,
                "Both output Pumps and their shared Fluid Pipe interface must exist");
        helper.assertTrue(helper.getLevel().getBlockState(helper.absolutePos(pipePos)).getBlock()
                        instanceof FluidPipeConnectionBlock,
                "The multi-output pipe must be promoted to a Fluid Pipe interface");

        long halfTransfer = FluidPipeBlockEntity.TRANSFER_PER_TICK / 2L;
        try (Transaction transaction = Transaction.openOuter()) {
            helper.assertTrue(northPump.getFluidStorage().insert(
                            WATER, PumpBlockEntity.FLUID_CAPACITY - halfTransfer, transaction)
                            == PumpBlockEntity.FLUID_CAPACITY - halfTransfer,
                    "The north output must have exactly half a transfer of free capacity");
            helper.assertTrue(eastPump.getFluidStorage().insert(
                            WATER, PumpBlockEntity.FLUID_CAPACITY - halfTransfer, transaction)
                            == PumpBlockEntity.FLUID_CAPACITY - halfTransfer,
                    "The east output must have exactly half a transfer of free capacity");
            helper.assertTrue(pipe.getFluidStorage().insert(
                            WATER, FluidPipeBlockEntity.TRANSFER_PER_TICK, transaction)
                            == FluidPipeBlockEntity.TRANSFER_PER_TICK,
                    "The pipe buffer must contain one complete normal transfer");
            transaction.commit();
        }

        FluidPipeNetworkCache.NetworkSnapshot network =
                FluidPipeNetworkCache.getNetworkSnapshot(helper.getLevel(), helper.absolutePos(pipePos));
        helper.assertTrue(network.targets().size() == 2,
                "The network cache must preserve both machine endpoints");

        pipe.serverTick(helper.getLevel());
        helper.assertTrue(northPump.getFluidStorage().amount()
                        == PumpBlockEntity.FLUID_CAPACITY
                        && eastPump.getFluidStorage().amount() == PumpBlockEntity.FLUID_CAPACITY,
                "One shared pipe transaction must split its 8,100-droplet budget across both outputs");
        helper.assertTrue(pipe.getFluidStorage().amount() == 0L,
                "The full transfer budget must leave the pipe buffer after both inserts commit");
        helper.succeed();
    }


    @GameTest
    public void fluidPipeSourceTransferDistributesAcrossMultipleTargets(GameTestHelper helper) {
        BlockPos pipePos = new BlockPos(2, 2, 2);
        BlockPos sourcePos = pipePos.west();
        BlockPos northOutputPos = pipePos.north();
        BlockPos eastOutputPos = pipePos.east();
        helper.setBlock(sourcePos, OritechFabricContent.PUMP_BLOCK);
        helper.setBlock(northOutputPos, OritechFabricContent.PUMP_BLOCK);
        helper.setBlock(eastOutputPos, OritechFabricContent.PUMP_BLOCK);
        helper.setBlock(pipePos, OritechFabricContent.FLUID_PIPE_BLOCK);

        PumpBlockEntity source = helper.getBlockEntity(sourcePos, PumpBlockEntity.class);
        PumpBlockEntity northOutput = helper.getBlockEntity(northOutputPos, PumpBlockEntity.class);
        PumpBlockEntity eastOutput = helper.getBlockEntity(eastOutputPos, PumpBlockEntity.class);
        FluidPipeBlockEntity pipe = helper.getBlockEntity(pipePos, FluidPipeBlockEntity.class);
        helper.assertTrue(source != null && northOutput != null && eastOutput != null && pipe != null,
                "The source, both output Pumps and Fluid Pipe interface must exist");

        FluidPipeConnectionBlock interfaceBlock =
                (FluidPipeConnectionBlock) OritechFabricContent.FLUID_PIPE_CONNECTION_BLOCK;
        helper.assertTrue(interfaceBlock.toggleExtractSide(
                        helper.getLevel(), helper.absolutePos(pipePos), Direction.WEST),
                "The west source port must be set to EXTRACT");

        long halfTransfer = FluidPipeBlockEntity.TRANSFER_PER_TICK / 2L;
        try (Transaction transaction = Transaction.openOuter()) {
            helper.assertTrue(source.getFluidStorage().insert(
                            WATER, FluidPipeBlockEntity.TRANSFER_PER_TICK, transaction)
                            == FluidPipeBlockEntity.TRANSFER_PER_TICK,
                    "The source must contain exactly one normal transfer");
            helper.assertTrue(northOutput.getFluidStorage().insert(
                            WATER, PumpBlockEntity.FLUID_CAPACITY - halfTransfer, transaction)
                            == PumpBlockEntity.FLUID_CAPACITY - halfTransfer,
                    "The north output must have exactly half a transfer of free capacity");
            helper.assertTrue(eastOutput.getFluidStorage().insert(
                            WATER, PumpBlockEntity.FLUID_CAPACITY - halfTransfer, transaction)
                            == PumpBlockEntity.FLUID_CAPACITY - halfTransfer,
                    "The east output must have exactly half a transfer of free capacity");
            transaction.commit();
        }

        FluidPipeNetworkCache.NetworkSnapshot network =
                FluidPipeNetworkCache.getNetworkSnapshot(helper.getLevel(), helper.absolutePos(pipePos));
        helper.assertTrue(network.targets().size() == 2,
                "The source-side network snapshot must contain both output endpoints and exclude the EXTRACT source");

        pipe.serverTick(helper.getLevel());
        helper.assertTrue(source.getFluidStorage().amount() == 0L,
                "The source must be extracted only after both outputs accepted the complete transfer");
        helper.assertTrue(northOutput.getFluidStorage().amount() == PumpBlockEntity.FLUID_CAPACITY
                        && eastOutput.getFluidStorage().amount() == PumpBlockEntity.FLUID_CAPACITY,
                "A single source transaction must distribute its 8,100-droplet budget across both targets");
        helper.assertTrue(pipe.getFluidStorage().amount() == 0L,
                "Direct source-side routing must not use the legacy segment buffer");
        helper.succeed();
    }
    @GameTest
    public void fluidPipeRollsBackTargetInsertsWhenSourceMisreportsExtraction(GameTestHelper helper) {
        BlockPos pipePos = new BlockPos(2, 2, 2);
        BlockPos sourcePos = pipePos.west();
        BlockPos northOutputPos = pipePos.north();
        BlockPos eastOutputPos = pipePos.east();
        helper.setBlock(sourcePos, OritechFabricContent.PUMP_BLOCK);
        helper.setBlock(northOutputPos, OritechFabricContent.PUMP_BLOCK);
        helper.setBlock(eastOutputPos, OritechFabricContent.PUMP_BLOCK);
        helper.setBlock(pipePos, OritechFabricContent.FLUID_PIPE_BLOCK);

        PumpBlockEntity northOutput = helper.getBlockEntity(northOutputPos, PumpBlockEntity.class);
        PumpBlockEntity eastOutput = helper.getBlockEntity(eastOutputPos, PumpBlockEntity.class);
        FluidPipeBlockEntity pipe = helper.getBlockEntity(pipePos, FluidPipeBlockEntity.class);
        helper.assertTrue(northOutput != null && eastOutput != null && pipe != null,
                "Both output Pumps and the Fluid Pipe interface must exist");
        helper.assertTrue(helper.getLevel().getBlockState(helper.absolutePos(pipePos)).getBlock()
                        instanceof FluidPipeConnectionBlock,
                "The source pipe must be promoted to its dedicated interface");

        FluidPipeConnectionBlock interfaceBlock =
                (FluidPipeConnectionBlock) OritechFabricContent.FLUID_PIPE_CONNECTION_BLOCK;
        helper.assertTrue(interfaceBlock.toggleExtractSide(
                        helper.getLevel(), helper.absolutePos(pipePos), Direction.WEST),
                "The west side must be configured as the extraction source");

        long halfTransfer = FluidPipeBlockEntity.TRANSFER_PER_TICK / 2L;
        long expectedTargetAmount = PumpBlockEntity.FLUID_CAPACITY - halfTransfer;
        try (Transaction transaction = Transaction.openOuter()) {
            helper.assertTrue(northOutput.getFluidStorage().insert(
                            WATER, expectedTargetAmount, transaction) == expectedTargetAmount,
                    "The north output must have exactly half a transfer of free capacity");
            helper.assertTrue(eastOutput.getFluidStorage().insert(
                            WATER, expectedTargetAmount, transaction) == expectedTargetAmount,
                    "The east output must have exactly half a transfer of free capacity");
            transaction.commit();
        }

        MisbehavingFluidSource source = new MisbehavingFluidSource(
                FluidPipeBlockEntity.TRANSFER_PER_TICK);
        FluidPipeNetworkCache.NetworkSnapshot network =
                FluidPipeNetworkCache.getNetworkSnapshot(helper.getLevel(), helper.absolutePos(pipePos));
        helper.assertTrue(network.targets().size() == 2
                        && network.targets().stream().anyMatch(target -> target.machinePos().equals(helper.absolutePos(northOutputPos)))
                        && network.targets().stream().anyMatch(target -> target.machinePos().equals(helper.absolutePos(eastOutputPos))),
                "The source transaction must attempt both partially available output targets");

        long moved;
        try {
            Method transferMethod = FluidPipeBlockEntity.class.getDeclaredMethod(
                    "transferSourceToNetwork",
                    net.minecraft.server.level.ServerLevel.class,
                    BlockPos.class,
                    Storage.class,
                    List.class,
                    int.class,
                    long.class);
            transferMethod.setAccessible(true);
            moved = (long) transferMethod.invoke(
                    pipe,
                    helper.getLevel(),
                    helper.absolutePos(sourcePos),
                    source,
                    network.targets(),
                    0,
                    FluidPipeBlockEntity.TRANSFER_PER_TICK);
        } catch (ReflectiveOperationException exception) {
            throw new AssertionError("Could not invoke the source-side transaction for its adversarial test", exception);
        }

        helper.assertTrue(source.extractionCalls() == 2,
                "The handler must first simulate extraction and then misreport the real extraction");
        helper.assertTrue(moved == 0L && source.amount() == FluidPipeBlockEntity.TRANSFER_PER_TICK,
                "A source mismatch must abort the transaction without consuming any source fluid");
        helper.assertTrue(northOutput.getFluidStorage().amount() == expectedTargetAmount
                        && eastOutput.getFluidStorage().amount() == expectedTargetAmount,
                "All target inserts made before the mismatch must roll back together");
        helper.assertTrue(pipe.getFluidStorage().amount() == 0L,
                "A failed source-side transaction must not stage fluid in the pipe buffer");
        helper.succeed();
    }

    @GameTest
    public void fluidPipeRotatesCachedTargetsBetweenTransferAttempts(GameTestHelper helper) {
        BlockPos pipePos = new BlockPos(2, 2, 2);
        BlockPos northPumpPos = pipePos.relative(Direction.NORTH);
        BlockPos eastPumpPos = pipePos.relative(Direction.EAST);
        helper.setBlock(northPumpPos, OritechFabricContent.PUMP_BLOCK);
        helper.setBlock(eastPumpPos, OritechFabricContent.PUMP_BLOCK);
        helper.setBlock(pipePos, OritechFabricContent.FLUID_PIPE_BLOCK);

        PumpBlockEntity northPump = helper.getBlockEntity(northPumpPos, PumpBlockEntity.class);
        PumpBlockEntity eastPump = helper.getBlockEntity(eastPumpPos, PumpBlockEntity.class);
        FluidPipeBlockEntity pipe = helper.getBlockEntity(pipePos, FluidPipeBlockEntity.class);
        helper.assertTrue(northPump != null && eastPump != null && pipe != null,
                "Both output Pumps and the Fluid Pipe interface must exist");

        for (int transfer = 0; transfer < 2; transfer++) {
            try (Transaction transaction = Transaction.openOuter()) {
                helper.assertTrue(pipe.getFluidStorage().insert(
                                WATER, FluidPipeBlockEntity.TRANSFER_PER_TICK, transaction)
                                == FluidPipeBlockEntity.TRANSFER_PER_TICK,
                        "Each round-robin attempt must start with one complete transfer in the buffer");
                transaction.commit();
            }
            pipe.serverTick(helper.getLevel());
        }

        helper.assertTrue(northPump.getFluidStorage().amount() == FluidPipeBlockEntity.TRANSFER_PER_TICK
                        && eastPump.getFluidStorage().amount() == FluidPipeBlockEntity.TRANSFER_PER_TICK,
                "The transfer cursor must rotate so two available destinations each receive one cycle");
        helper.succeed();
    }

    @GameTest
    public void fluidPipeKeepsDifferentFacesOfOneMachineAsSeparateTargets(GameTestHelper helper) {
        BlockPos refineryPos = new BlockPos(3, 3, 3);
        BlockPos sideInterfacePos = refineryPos.west();
        BlockPos middlePipePos = sideInterfacePos.above();
        BlockPos topInterfacePos = refineryPos.above();

        helper.setBlock(refineryPos, OritechFabricContent.REFINERY_BLOCK);
        helper.setBlock(sideInterfacePos, OritechFabricContent.FLUID_PIPE_BLOCK);
        helper.setBlock(middlePipePos, OritechFabricContent.FLUID_PIPE_BLOCK);
        helper.setBlock(topInterfacePos, OritechFabricContent.FLUID_PIPE_BLOCK);

        RefineryBlockEntity refinery = helper.getBlockEntity(refineryPos, RefineryBlockEntity.class);
        FluidPipeBlockEntity sidePipe =
                helper.getBlockEntity(sideInterfacePos, FluidPipeBlockEntity.class);
        helper.assertTrue(refinery != null && sidePipe != null,
                "The Refinery and its side-facing Fluid Pipe interface must exist");
        helper.assertTrue(helper.getLevel().getBlockState(helper.absolutePos(sideInterfacePos)).getBlock()
                        instanceof FluidPipeConnectionBlock
                        && helper.getLevel().getBlockState(helper.absolutePos(topInterfacePos)).getBlock()
                        instanceof FluidPipeConnectionBlock,
                "Both Refinery ports must have dedicated Fluid Pipe interfaces");

        try (Transaction transaction = Transaction.openOuter()) {
            helper.assertTrue(refinery.getInputFluidTank().insert(
                            WATER, refinery.getInputFluidTank().capacity(), transaction)
                            == refinery.getInputFluidTank().capacity(),
                    "The top-facing input port must be full so it cannot accept the test transfer");
            helper.assertTrue(sidePipe.getFluidStorage().insert(
                            WATER, FluidPipeBlockEntity.TRANSFER_PER_TICK, transaction)
                            == FluidPipeBlockEntity.TRANSFER_PER_TICK,
                    "The side interface buffer must contain one transfer");
            transaction.commit();
        }

        FluidPipeNetworkCache.NetworkSnapshot network =
                FluidPipeNetworkCache.getNetworkSnapshot(helper.getLevel(), helper.absolutePos(sideInterfacePos));
        helper.assertTrue(network.targets().size() == 2,
                "Both Refinery fluid ports must be represented in the network target cache");
        helper.assertTrue(network.targets().stream().allMatch(target -> target.machinePos().equals(helper.absolutePos(refineryPos)))
                        && network.targets().stream().anyMatch(target -> target.insertedFrom() == Direction.UP)
                        && network.targets().stream().anyMatch(target -> target.insertedFrom() == Direction.WEST),
                "The same machine position must retain distinct UP and WEST target faces");

        sidePipe.serverTick(helper.getLevel());
        helper.assertTrue(refinery.getOutputFluidTank().amount()
                        == FluidPipeBlockEntity.TRANSFER_PER_TICK,
                "When the UP input port is full, routing must continue to the WEST output port");
        helper.assertTrue(refinery.getInputFluidTank().amount()
                        == refinery.getInputFluidTank().capacity(),
                "The full input port must remain unchanged");
        helper.succeed();
    }

    @GameTest
    public void fluidPipeNetworkCacheInvalidatesOnEndpointTopologyChanges(GameTestHelper helper) {
        BlockPos firstPipePos = new BlockPos(2, 2, 2);
        BlockPos secondPipePos = firstPipePos.east();
        BlockPos westPumpPos = firstPipePos.west();
        BlockPos northPumpPos = firstPipePos.north();

        helper.setBlock(westPumpPos, OritechFabricContent.PUMP_BLOCK);
        helper.setBlock(firstPipePos, OritechFabricContent.FLUID_PIPE_BLOCK);
        helper.setBlock(secondPipePos, OritechFabricContent.FLUID_PIPE_BLOCK);

        FluidPipeNetworkCache.NetworkSnapshot firstSnapshot =
                FluidPipeNetworkCache.getNetworkSnapshot(helper.getLevel(), helper.absolutePos(firstPipePos));
        int firstBuildCount = FluidPipeNetworkCache.getBuildCount(helper.getLevel());
        FluidPipeNetworkCache.NetworkSnapshot sharedSnapshot =
                FluidPipeNetworkCache.getNetworkSnapshot(helper.getLevel(), helper.absolutePos(secondPipePos));
        helper.assertTrue(firstSnapshot == sharedSnapshot,
                "Every pipe segment in the same component must reuse one shared network snapshot");
        helper.assertTrue(firstSnapshot.targets().size() == 1,
                "The initial network must contain exactly the west Pump endpoint");

        helper.setBlock(northPumpPos, OritechFabricContent.PUMP_BLOCK);
        BlockState withNewEndpoint = helper.getLevel().getBlockState(helper.absolutePos(firstPipePos));
        helper.assertTrue(withNewEndpoint.getValue(FluidPipeBlock.NORTH) != FluidPipeBlock.NO_CONNECTION,
                "Adding a neighboring Pump must update the interface's north connection");
        FluidPipeNetworkCache.NetworkSnapshot afterAddition =
                FluidPipeNetworkCache.getNetworkSnapshot(helper.getLevel(), helper.absolutePos(secondPipePos));
        int afterAdditionBuildCount = FluidPipeNetworkCache.getBuildCount(helper.getLevel());
        helper.assertTrue(afterAddition != firstSnapshot
                        && afterAdditionBuildCount > firstBuildCount
                        && afterAddition.targets().size() == 2,
                "Adding an endpoint must invalidate and rebuild the shared network target cache");

        helper.setBlock(northPumpPos, Blocks.AIR);
        BlockState afterRemovalState = helper.getLevel().getBlockState(helper.absolutePos(firstPipePos));
        helper.assertTrue(afterRemovalState.getValue(FluidPipeBlock.NORTH) == FluidPipeBlock.NO_CONNECTION,
                "Removing the neighboring Pump must clear its interface connection");
        FluidPipeNetworkCache.NetworkSnapshot afterRemoval =
                FluidPipeNetworkCache.getNetworkSnapshot(helper.getLevel(), helper.absolutePos(firstPipePos));
        helper.assertTrue(afterRemoval != afterAddition
                        && FluidPipeNetworkCache.getBuildCount(helper.getLevel()) > afterAdditionBuildCount
                        && afterRemoval.targets().size() == 1,
                "Removing an endpoint must invalidate and rebuild the network cache without the stale target");
        helper.succeed();
    }


    @GameTest
    public void fluidPipeDuctBridgesNetworkAndTransfersFluidWithoutBlockEntity(GameTestHelper helper) {
        BlockPos sourcePumpPos = new BlockPos(1, 2, 2);
        BlockPos firstPipePos = sourcePumpPos.east();
        BlockPos ductPos = firstPipePos.east();
        BlockPos secondPipePos = ductPos.east();
        BlockPos targetPumpPos = secondPipePos.east();

        helper.setBlock(sourcePumpPos, OritechFabricContent.PUMP_BLOCK);
        helper.setBlock(targetPumpPos, OritechFabricContent.PUMP_BLOCK);
        helper.setBlock(firstPipePos, OritechFabricContent.FLUID_PIPE_BLOCK);
        helper.setBlock(ductPos, OritechFabricContent.FLUID_PIPE_DUCT_BLOCK);
        helper.setBlock(secondPipePos, OritechFabricContent.FLUID_PIPE_BLOCK);

        var level = helper.getLevel();
        BlockPos absoluteFirstPipe = helper.absolutePos(firstPipePos);
        BlockPos absoluteDuct = helper.absolutePos(ductPos);
        BlockPos absoluteSecondPipe = helper.absolutePos(secondPipePos);
        PumpBlockEntity sourcePump = helper.getBlockEntity(sourcePumpPos, PumpBlockEntity.class);
        PumpBlockEntity targetPump = helper.getBlockEntity(targetPumpPos, PumpBlockEntity.class);
        FluidPipeBlockEntity sourcePipe = helper.getBlockEntity(firstPipePos, FluidPipeBlockEntity.class);
        helper.assertTrue(sourcePump != null && targetPump != null && sourcePipe != null,
                "Both Pump endpoints and the source Fluid Pipe BlockEntity must be present");

        helper.assertTrue(BuiltInRegistries.BLOCK.getValue(OritechFabric.id("fluid_pipe_duct"))
                        == OritechFabricContent.FLUID_PIPE_DUCT_BLOCK
                        && BuiltInRegistries.ITEM.getValue(OritechFabric.id("fluid_pipe_duct"))
                        == OritechFabricContent.FLUID_PIPE_DUCT_ITEM,
                "Fluid Pipe Duct must register its original block and item identifiers");
        helper.assertTrue(level.getBlockEntity(absoluteDuct) == null
                        && level.getBlockState(absoluteDuct).getBlock() instanceof FluidPipeDuctBlock
                        && !(level.getBlockState(absoluteDuct).getBlock() instanceof EntityBlock)
                        && Math.abs(level.getBlockState(absoluteDuct)
                                .getShape(level, absoluteDuct, CollisionContext.empty()).bounds().getXsize() - 1.0) < 1.0E-6
                        && Math.abs(level.getBlockState(absoluteDuct)
                                .getShape(level, absoluteDuct, CollisionContext.empty()).bounds().getYsize() - 1.0) < 1.0E-6
                        && Math.abs(level.getBlockState(absoluteDuct)
                                .getShape(level, absoluteDuct, CollisionContext.empty()).bounds().getZsize() - 1.0) < 1.0E-6,
                "Fluid Pipe Duct must remain a full-cube transit block without a BlockEntity");

        try (Transaction transaction = Transaction.openOuter()) {
            helper.assertTrue(sourcePump.getFluidStorage().insert(WATER, 20_000L, transaction) == 20_000L,
                    "The source Pump must receive the test fluid");
            transaction.commit();
        }

        FluidPipeConnectionBlock sourceInterface =
                (FluidPipeConnectionBlock) level.getBlockState(absoluteFirstPipe).getBlock();
        helper.assertTrue(sourceInterface.toggleExtractSide(level, absoluteFirstPipe, Direction.WEST),
                "The source-facing Fluid Pipe interface must be configured for extraction");
        FluidPipeBlockEntity sourcePipeEntity =
                helper.getBlockEntity(firstPipePos, FluidPipeBlockEntity.class);
        FluidPipeNetworkCache.NetworkSnapshot network =
                FluidPipeNetworkCache.getNetworkSnapshot(level, absoluteFirstPipe);
        helper.assertTrue(network.nodes().size() == 3 && network.nodes().contains(absoluteDuct)
                        && network.targets().size() == 1,
                "Fluid network discovery must traverse the duct and retain only the target Pump endpoint");

        sourcePipeEntity.serverTick(level);
        helper.assertTrue(sourcePump.getFluidStorage().amount()
                        == 20_000L - FluidPipeBlockEntity.TRANSFER_PER_TICK
                        && targetPump.getFluidStorage().amount() == FluidPipeBlockEntity.TRANSFER_PER_TICK
                        && sourcePipeEntity.getFluidStorage().amount() == 0L,
                "Fluid must transfer from the EXTRACT Pump through the duct directly into the remote Pump");

        level.setBlockAndUpdate(absoluteDuct, Blocks.AIR.defaultBlockState());
        BlockState firstAfterRemoval = level.getBlockState(absoluteFirstPipe);
        BlockState secondAfterRemoval = level.getBlockState(absoluteSecondPipe);
        FluidPipeNetworkCache.NetworkSnapshot leftAfterRemoval =
                FluidPipeNetworkCache.getNetworkSnapshot(level, absoluteFirstPipe);
        FluidPipeNetworkCache.NetworkSnapshot rightAfterRemoval =
                FluidPipeNetworkCache.getNetworkSnapshot(level, absoluteSecondPipe);
        helper.assertTrue(firstAfterRemoval.getValue(FluidPipeBlock.EAST) == FluidPipeBlock.NO_CONNECTION
                        && secondAfterRemoval.getValue(FluidPipeBlock.WEST) == FluidPipeBlock.NO_CONNECTION
                        && leftAfterRemoval.nodes().size() == 1
                        && leftAfterRemoval.targets().isEmpty()
                        && rightAfterRemoval.nodes().size() == 1
                        && rightAfterRemoval.targets().size() == 1,
                "Removing the duct must disconnect both adjacent pipes and rebuild the two separated network snapshots");
        helper.succeed();
    }

    @GameTest
    public void fluidPipeBoosterAcceleratesOnlySuccessfulFluidDelivery(GameTestHelper helper) {
        helper.setBlock(0, 0, 0, OritechFabricContent.PUMP_BLOCK);
        helper.setBlock(1, 0, 0, OritechFabricContent.FLUID_PIPE_BLOCK);
        helper.setBlock(1, 0, 1, OritechFabricContent.FLUID_PIPE_BLOCK);
        helper.setBlock(1, 0, 2, OritechFabricContent.PUMP_BLOCK);

        BlockPos fluidPipePos = new BlockPos(1, 0, 0);
        BlockPos boosterPos = new BlockPos(2, 0, 0);
        BlockState boosterState = OritechFabricContent.PIPE_BOOSTER_BLOCK.defaultBlockState()
                .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.EAST);
        helper.setBlock(boosterPos, boosterState);

        PumpBlockEntity source =
                helper.getBlockEntity(new BlockPos(0, 0, 0), PumpBlockEntity.class);
        FluidPipeBlockEntity fluidPipe =
                helper.getBlockEntity(fluidPipePos, FluidPipeBlockEntity.class);
        PumpBlockEntity destination =
                helper.getBlockEntity(new BlockPos(1, 0, 2), PumpBlockEntity.class);
        PipeBoosterBlockEntity booster =
                helper.getBlockEntity(boosterPos, PipeBoosterBlockEntity.class);
        helper.assertTrue(source != null && fluidPipe != null && destination != null && booster != null,
                "Source Pump, Fluid Pipe segments, destination Pump and Booster must all be present");

        FluidPipeConnectionBlock sourceInterface =
                (FluidPipeConnectionBlock) OritechFabricContent.FLUID_PIPE_CONNECTION_BLOCK;
        helper.assertTrue(sourceInterface.toggleExtractSide(
                        helper.getLevel(), helper.absolutePos(fluidPipePos), Direction.WEST),
                "The Booster regression source must be explicitly configured as an EXTRACT interface");

        try (Transaction transaction = Transaction.openOuter()) {
            helper.assertTrue(source.getFluidStorage().insert(WATER, 400_000L, transaction) == 400_000L,
                    "The source Pump must receive enough water for an accelerated transfer");
            helper.assertTrue(destination.getFluidStorage().insert(
                            WATER, PumpBlockEntity.FLUID_CAPACITY, transaction) == PumpBlockEntity.FLUID_CAPACITY,
                    "The destination Pump must start completely full to block fluid delivery");
            transaction.commit();
        }

        helper.assertTrue(booster.receiveEnergy(PipeBoosterBlockEntity.BOOST_ENERGY_COST)
                        == PipeBoosterBlockEntity.BOOST_ENERGY_COST,
                "The Booster must accept one charge before the fluid transfer test");
        booster.serverTick(helper.getLevel(), 0L);
        helper.assertTrue(fluidPipe.isBoostAvailable(helper.getLevel()),
                "A Booster facing east must attach to the Fluid Pipe directly behind it");
        helper.assertTrue(FluidPipeBlockEntity.BOOST_TRANSFER_AMOUNT
                        == FluidPipeBlockEntity.UPSTREAM_DEFAULT_TRANSFER_AMOUNT * 100L,
                "Boosted fluid amount must preserve the upstream one-hundred-times multiplier");

        fluidPipe.serverTick(helper.getLevel());
        helper.assertTrue(fluidPipe.getFluidStorage().amount() == 0L
                        && source.getFluidStorage().amount() == 400_000L,
                "A full destination must reject the source transfer without extracting or staging fluid");
        helper.assertTrue(booster.getStoredEnergy() == PipeBoosterBlockEntity.BOOST_ENERGY_COST,
                "A blocked source-side transfer must not consume Booster energy");

        try (Transaction transaction = Transaction.openOuter()) {
            helper.assertTrue(destination.getFluidStorage().extract(WATER, BUCKET, transaction) == BUCKET,
                    "Freeing one bucket in the destination must succeed");
            transaction.commit();
        }
        fluidPipe.serverTick(helper.getLevel());
        helper.assertTrue(destination.getFluidStorage().amount() == PumpBlockEntity.FLUID_CAPACITY
                        && source.getFluidStorage().amount() == 400_000L - BUCKET,
                "The boosted source-side transaction must refill one available bucket directly");
        helper.assertTrue(fluidPipe.getFluidStorage().amount() == 0L,
                "Successful boosted delivery must leave no intermediate fluid in the pipe buffer");
        helper.assertTrue(booster.getStoredEnergy() == 0L,
                "Exactly 32 energy must be spent after successful boosted source delivery");

        try (Transaction transaction = Transaction.openOuter()) {
            helper.assertTrue(destination.getFluidStorage().extract(WATER, BUCKET, transaction) == BUCKET,
                    "The destination must free another bucket for the unboosted regression");
            transaction.commit();
        }
        fluidPipe.serverTick(helper.getLevel());
        helper.assertTrue(destination.getFluidStorage().amount()
                        == PumpBlockEntity.FLUID_CAPACITY - BUCKET + FluidPipeBlockEntity.TRANSFER_PER_TICK,
                "After the Booster charge is exhausted, source routing must return to its existing 8,100-droplet tick limit");
        helper.assertTrue(source.getFluidStorage().amount()
                        == 400_000L - BUCKET - FluidPipeBlockEntity.TRANSFER_PER_TICK,
                "The unboosted transaction must withdraw only the amount actually accepted by the target");

        helper.setBlock(boosterPos, Blocks.AIR);
        helper.assertTrue(!fluidPipe.isBoostAvailable(helper.getLevel()),
                "Removing the Booster must invalidate the Fluid Pipe's cached boost link");
        helper.succeed();
    }

    @GameTest
    public void pipeBoosterAcceleratesOnlySuccessfulItemPipeDelivery(GameTestHelper helper) {
        BlockPos samplePos = new BlockPos(4, 4, 4);
        for (Direction facing : List.of(Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST)) {
            helper.assertTrue(
                    PipeBoosterBlock.getTargetPipePos(samplePos, facing)
                            .equals(samplePos.relative(facing.getOpposite())),
                    "Booster facing " + facing + " must select the pipe directly behind it");
        }

        helper.setBlock(0, 0, 0, Blocks.BARREL);
        helper.setBlock(1, 0, 2, Blocks.BARREL);

        BarrelBlockEntity source =
                helper.getBlockEntity(new BlockPos(0, 0, 0), BarrelBlockEntity.class);
        BarrelBlockEntity destination =
                helper.getBlockEntity(new BlockPos(1, 0, 2), BarrelBlockEntity.class);
        helper.assertTrue(source != null && destination != null,
                "The test source and output barrels must exist");

        ItemPipeBlock itemPipeBlock = (ItemPipeBlock) OritechFabricContent.ITEM_PIPE_BLOCK;
        BlockPos interfacePos = new BlockPos(1, 0, 0);
        BlockPos outputPipePos = new BlockPos(1, 0, 1);
        BlockState interfacePlacement = itemPipeBlock.getPlacementState(
                helper.getLevel(), helper.absolutePos(interfacePos));
        helper.assertTrue(interfacePlacement.is(OritechFabricContent.ITEM_PIPE_CONNECTION_BLOCK),
                "The source-facing pipe must use the Item Pipe interface block");
        helper.setBlock(interfacePos, interfacePlacement);
        helper.setBlock(outputPipePos, itemPipeBlock.getPlacementState(
                helper.getLevel(), helper.absolutePos(outputPipePos)));

        ItemPipeBlockEntity pipe =
                helper.getBlockEntity(interfacePos, ItemPipeBlockEntity.class);
        helper.assertTrue(pipe != null,
                "The source-facing Item Pipe block entity must exist");
        ItemPipeConnectionBlock interfaceBlock =
                (ItemPipeConnectionBlock) OritechFabricContent.ITEM_PIPE_CONNECTION_BLOCK;
        helper.assertTrue(interfaceBlock.toggleExtractSide(
                        helper.getLevel(), helper.absolutePos(interfacePos), Direction.WEST),
                "The source-facing side must be explicitly set to EXTRACT");

        BlockPos boosterPos = new BlockPos(2, 0, 0);
        BlockState boosterState = OritechFabricContent.PIPE_BOOSTER_BLOCK.defaultBlockState()
                .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.EAST);
        helper.setBlock(boosterPos, boosterState);
        PipeBoosterBlockEntity booster =
                helper.getBlockEntity(boosterPos, PipeBoosterBlockEntity.class);
        helper.assertTrue(booster != null,
                "Placing Pipe Booster beside the interface must create its block entity");

        EnergyStorage energy = EnergyStorage.SIDED.find(
                helper.getLevel(), helper.absolutePos(boosterPos), Direction.WEST);
        helper.assertTrue(energy != null,
                "Pipe Booster must be discoverable through the standard Energy API");
        try (Transaction transaction = Transaction.openOuter()) {
            helper.assertTrue(energy.insert(PipeBoosterBlockEntity.BOOST_ENERGY_COST, transaction)
                            == PipeBoosterBlockEntity.BOOST_ENERGY_COST,
                    "The Booster must accept enough energy for one boost");
            transaction.commit();
        }

        booster.serverTick(helper.getLevel(), 0L);
        helper.assertTrue(pipe.isBoostAvailable(helper.getLevel()),
                "A Booster facing east must attach to the interface immediately west of it");

        for (int slot = 0; slot < destination.getContainerSize(); slot++) {
            destination.setItem(slot, new ItemStack(Items.COBBLESTONE, 64));
        }
        source.setItem(0, new ItemStack(Items.IRON_INGOT, 64));

        long firstCycle = Math.floorMod(pipe.getBlockPos().hashCode(),
                ItemPipeBlockEntity.TRANSFER_INTERVAL_TICKS);
        pipe.serverTick(helper.getLevel(), firstCycle);
        helper.assertTrue(source.getItem(0).getCount() == 64
                        && pipe.getAutomationInventory().getItem(0).isEmpty(),
                "A fully blocked network must not extract or stage source items");
        helper.assertTrue(booster.getStoredEnergy() == PipeBoosterBlockEntity.BOOST_ENERGY_COST,
                "A blocked source-side transaction must not spend the boost delivery charge");

        pipe.serverTick(helper.getLevel(), firstCycle + 1L);
        helper.assertTrue(source.getItem(0).getCount() == 64
                        && pipe.getAutomationInventory().getItem(0).isEmpty()
                        && booster.getStoredEnergy() == PipeBoosterBlockEntity.BOOST_ENERGY_COST,
                "Repeated blocked output attempts must leave the source and Booster unchanged");

        destination.setItem(0, ItemStack.EMPTY);
        ItemPipeNetworkCache.NetworkSnapshot outputNetwork =
                ItemPipeNetworkCache.getNetworkSnapshot(helper.getLevel(), helper.absolutePos(interfacePos));
        helper.assertTrue(outputNetwork.targets().size() == 1
                        && outputNetwork.targets().get(0).machinePos().equals(helper.absolutePos(new BlockPos(1, 0, 2)))
                        && outputNetwork.targets().get(0).insertedFrom() == Direction.NORTH,
                "The source interface must retain the destination barrel's north-facing output port");

        Storage<ItemVariant> freshOutput = ItemStorage.SIDED.find(
                helper.getLevel(), helper.absolutePos(new BlockPos(1, 0, 2)), Direction.NORTH);
        helper.assertTrue(freshOutput != null,
                "The destination's sided item storage must remain available after its first slot is cleared");
        try (Transaction probe = Transaction.openOuter()) {
            long accepted = freshOutput.insert(ItemVariant.of(Items.IRON_INGOT), 64L, probe);
            helper.assertTrue(accepted == 64L,
                    "A fresh destination storage lookup must accept the full boosted stack after unblocking; accepted="
                            + accepted);
        }

        Storage<ItemVariant> cachedOutput = outputNetwork.targets().get(0).resolveStorage(helper.getLevel());
        helper.assertTrue(cachedOutput != null,
                "The cached destination handler must still resolve after the inventory contents change");
        try (Transaction probe = Transaction.openOuter()) {
            long accepted = cachedOutput.insert(ItemVariant.of(Items.IRON_INGOT), 64L, probe);
            helper.assertTrue(accepted == 64L,
                    "The cached destination handler must see the newly freed slot; accepted=" + accepted);
        }

        Storage<ItemVariant> freshSourceStorage = ItemStorage.SIDED.find(
                helper.getLevel(), helper.absolutePos(new BlockPos(0, 0, 0)), Direction.EAST);
        helper.assertTrue(freshSourceStorage instanceof SlottedStorage<?>,
                "The source barrel must expose its sided storage as a slotted inventory");
        @SuppressWarnings("unchecked")
        SlottedStorage<ItemVariant> slottedSource =
                (SlottedStorage<ItemVariant>) freshSourceStorage;
        helper.assertTrue(slottedSource.getSlotCount() > 0
                        && slottedSource.getSlot(0).getResource().equals(ItemVariant.of(Items.IRON_INGOT))
                        && slottedSource.getSlot(0).getAmount() == 64L,
                "The source-facing handler must still expose the expected iron stack before extraction");
        try (Transaction probe = Transaction.openOuter()) {
            long simulated = slottedSource.getSlot(0).extract(
                    ItemVariant.of(Items.IRON_INGOT), 64L, probe);
            helper.assertTrue(simulated == 64L,
                    "The source-facing slot must simulate extraction of the complete boosted stack; simulated="
                            + simulated);
        }
        helper.assertTrue(pipe.isBoostAvailable(helper.getLevel()),
                "The pipe must still resolve the charged Booster immediately before its next attempt");

        pipe.serverTick(helper.getLevel(), firstCycle + 2L);
        helper.assertTrue(source.getItem(0).getCount() == 64
                        && destination.getItem(0).isEmpty()
                        && booster.getStoredEnergy() == PipeBoosterBlockEntity.BOOST_ENERGY_COST,
                "The boosted source scan must finish its current eight-slot window before reaching slot zero again");
        pipe.serverTick(helper.getLevel(), firstCycle + 3L);
        helper.assertTrue(source.getItem(0).getCount() == 64
                        && destination.getItem(0).isEmpty()
                        && booster.getStoredEnergy() == PipeBoosterBlockEntity.BOOST_ENERGY_COST,
                "The final partial source window must wrap without extracting from an earlier slot");
        pipe.serverTick(helper.getLevel(), firstCycle + 4L);
        helper.assertTrue(source.getItem(0).isEmpty()
                        && destination.getItem(0).getCount() == 64
                        && pipe.getAutomationInventory().getItem(0).isEmpty(),
                "After the source window wraps, the boosted transfer must deliver all sixty-four items directly");
        helper.assertTrue(booster.getStoredEnergy() == 0L,
                "Exactly one 32-energy charge must be consumed for the successful boosted source transaction");

        destination.setItem(1, ItemStack.EMPTY);
        source.setItem(0, new ItemStack(Items.DIAMOND, 16));
        pipe.serverTick(helper.getLevel(), firstCycle + 5L);
        helper.assertTrue(source.getItem(0).getCount() == 8
                        && destination.getItem(1).getCount() == 8
                        && pipe.getAutomationInventory().getItem(0).isEmpty(),
                "Without boost energy, the next source transaction must return to the normal eight-item limit");
        pipe.serverTick(helper.getLevel(), firstCycle + 6L);
        helper.assertTrue(source.getItem(0).getCount() == 8
                        && destination.getItem(1).getCount() == 8,
                "Without boost energy, the original five-tick transfer cadence must be restored");

        helper.setBlock(boosterPos, Blocks.AIR);
        pipe.serverTick(helper.getLevel(), firstCycle + 7L);
        helper.assertTrue(!pipe.isBoostAvailable(helper.getLevel()),
                "A removed Booster block entity must no longer accelerate its linked pipe");

        helper.setBlock(boosterPos, boosterState);
        PipeBoosterBlockEntity replacement =
                helper.getBlockEntity(boosterPos, PipeBoosterBlockEntity.class);
        helper.assertTrue(replacement != null,
                "Replacing Pipe Booster must create a fresh block entity instance");
        EnergyStorage replacementEnergy = EnergyStorage.SIDED.find(
                helper.getLevel(), helper.absolutePos(boosterPos), Direction.WEST);
        try (Transaction transaction = Transaction.openOuter()) {
            helper.assertTrue(replacementEnergy != null
                            && replacementEnergy.insert(31L, transaction) == 31L,
                    "The replacement Booster must accept a partial charge below the boost threshold");
            transaction.commit();
        }
        replacement.serverTick(helper.getLevel(), 32L);
        helper.assertTrue(!pipe.isBoostAvailable(helper.getLevel()),
                "Thirty-one stored energy must not activate boost mode after relinking");
        try (Transaction transaction = Transaction.openOuter()) {
            helper.assertTrue(replacementEnergy.insert(1L, transaction) == 1L,
                    "The final energy unit must be accepted");
            transaction.commit();
        }
        helper.assertTrue(pipe.isBoostAvailable(helper.getLevel()),
                "A newly discovered Booster must restore the boost link with a sufficient charge");
        helper.succeed();
    }
    @GameTest
    public void energyPipeDuctsJoinOnlyTheirOwnTier(GameTestHelper helper) {
        BlockPos energyLeftPos = new BlockPos(1, 2, 2);
        BlockPos energyLeftSegmentPos = energyLeftPos.east();
        BlockPos energyDuctPos = energyLeftSegmentPos.east();
        BlockPos energyRightSegmentPos = energyDuctPos.east();
        BlockPos energyRightPos = energyRightSegmentPos.east();
        BlockPos energyLeftTargetPos = energyLeftPos.north();
        BlockPos energyRightTargetPos = energyRightPos.north();

        BlockPos superLeftPos = energyLeftPos.south();
        BlockPos superLeftSegmentPos = superLeftPos.east();
        BlockPos superDuctPos = superLeftSegmentPos.east();
        BlockPos superRightSegmentPos = superDuctPos.east();
        BlockPos superRightPos = superRightSegmentPos.east();
        BlockPos superLeftTargetPos = superLeftPos.south();
        BlockPos superRightTargetPos = superRightPos.south();

        helper.setBlock(energyLeftPos, OritechFabricContent.ENERGY_PIPE_BLOCK);
        helper.setBlock(energyLeftSegmentPos, OritechFabricContent.ENERGY_PIPE_BLOCK);
        helper.setBlock(energyDuctPos, OritechFabricContent.ENERGY_PIPE_DUCT_BLOCK);
        helper.setBlock(energyRightSegmentPos, OritechFabricContent.ENERGY_PIPE_BLOCK);
        helper.setBlock(energyRightPos, OritechFabricContent.ENERGY_PIPE_BLOCK);
        helper.setBlock(energyLeftTargetPos, OritechFabricContent.PIPE_BOOSTER_BLOCK);
        helper.setBlock(energyRightTargetPos, OritechFabricContent.PIPE_BOOSTER_BLOCK);

        helper.setBlock(superLeftPos, OritechFabricContent.SUPERCONDUCTOR_BLOCK);
        helper.setBlock(superLeftSegmentPos, OritechFabricContent.SUPERCONDUCTOR_BLOCK);
        helper.setBlock(superDuctPos, OritechFabricContent.SUPERCONDUCTOR_DUCT_BLOCK);
        helper.setBlock(superRightSegmentPos, OritechFabricContent.SUPERCONDUCTOR_BLOCK);
        helper.setBlock(superRightPos, OritechFabricContent.SUPERCONDUCTOR_BLOCK);
        helper.setBlock(superLeftTargetPos, OritechFabricContent.PIPE_BOOSTER_BLOCK);
        helper.setBlock(superRightTargetPos, OritechFabricContent.PIPE_BOOSTER_BLOCK);

        EnergyPipeBlockEntity energyLeft = helper.getBlockEntity(energyLeftPos, EnergyPipeBlockEntity.class);
        EnergyPipeBlockEntity energyRight = helper.getBlockEntity(energyRightPos, EnergyPipeBlockEntity.class);
        EnergyPipeBlockEntity superLeft = helper.getBlockEntity(superLeftPos, EnergyPipeBlockEntity.class);
        EnergyPipeBlockEntity superRight = helper.getBlockEntity(superRightPos, EnergyPipeBlockEntity.class);
        helper.assertTrue(energyLeft != null && energyRight != null
                        && superLeft != null && superRight != null,
                "Both pipe tiers must promote only their machine-facing ends to interface block entities");

        EnergyPipeNetworkCache.NetworkSnapshot energyNetwork =
                EnergyPipeNetworkCache.getNetworkSnapshot(helper.getLevel(), helper.absolutePos(energyLeftPos));
        EnergyPipeNetworkCache.NetworkSnapshot energyShared =
                EnergyPipeNetworkCache.getNetworkSnapshot(helper.getLevel(), helper.absolutePos(energyRightPos));
        EnergyPipeNetworkCache.NetworkSnapshot superNetwork =
                EnergyPipeNetworkCache.getNetworkSnapshot(helper.getLevel(), helper.absolutePos(superLeftPos));
        EnergyPipeNetworkCache.NetworkSnapshot superShared =
                EnergyPipeNetworkCache.getNetworkSnapshot(helper.getLevel(), helper.absolutePos(superRightPos));

        helper.assertTrue(energyNetwork == energyShared && superNetwork == superShared,
                "Each tier must share one snapshot across both ends of its duct-connected network");
        helper.assertTrue(!(helper.getBlockState(energyLeftSegmentPos).getBlock() instanceof EntityBlock)
                        && !(helper.getBlockState(energyRightSegmentPos).getBlock() instanceof EntityBlock)
                        && !(helper.getBlockState(energyDuctPos).getBlock() instanceof EntityBlock)
                        && helper.getLevel().getBlockEntity(helper.absolutePos(energyDuctPos)) == null
                        && helper.getLevel().getBlockEntity(helper.absolutePos(energyLeftSegmentPos)) == null
                        && helper.getLevel().getBlockEntity(helper.absolutePos(energyRightSegmentPos)) == null,
                "Energy Pipe ducts and ordinary segments must be plain node blocks without EntityBlock or BlockEntity support");
        helper.assertTrue(helper.getLevel().getBlockEntity(helper.absolutePos(superDuctPos)) == null
                        && helper.getLevel().getBlockEntity(helper.absolutePos(superLeftSegmentPos)) == null
                        && helper.getLevel().getBlockEntity(helper.absolutePos(superRightSegmentPos)) == null,
                "SuperConductor ducts and ordinary intermediate segments must remain buffer-free network nodes");
        helper.assertTrue(energyNetwork.nodes().size() == 5 && energyNetwork.targets().size() == 2
                        && energyNetwork.nodes().contains(helper.absolutePos(energyDuctPos)),
                "The Energy Pipe network must traverse a duct and ordinary segments to find both machine ports");
        helper.assertTrue(superNetwork.nodes().size() == 5 && superNetwork.targets().size() == 2
                        && superNetwork.nodes().contains(helper.absolutePos(superDuctPos)),
                "The SuperConductor network must traverse its own duct and segments to find both machine ports");
        helper.assertTrue(energyNetwork != superNetwork
                        && !energyNetwork.superConductor() && superNetwork.superConductor()
                        && !energyNetwork.nodes().contains(helper.absolutePos(superLeftPos))
                        && !superNetwork.nodes().contains(helper.absolutePos(energyLeftPos)),
                "Physically adjacent Energy Pipe and SuperConductor tiers must never merge");
        helper.succeed();
    }

    @GameTest
    public void energyPipeTiersUseTheirConfiguredCapacityAndPersistEnergy(GameTestHelper helper) {
        BlockPos energyPos = new BlockPos(2, 2, 2);
        BlockPos energyTargetPos = energyPos.north();
        BlockPos superPos = energyPos.east();
        BlockPos superTargetPos = superPos.north();

        helper.setBlock(energyPos, OritechFabricContent.ENERGY_PIPE_BLOCK);
        helper.setBlock(energyTargetPos, OritechFabricContent.PIPE_BOOSTER_BLOCK);
        helper.setBlock(superPos, OritechFabricContent.SUPERCONDUCTOR_BLOCK);
        helper.setBlock(superTargetPos, OritechFabricContent.PIPE_BOOSTER_BLOCK);

        EnergyPipeBlockEntity energy = helper.getBlockEntity(energyPos, EnergyPipeBlockEntity.class);
        EnergyPipeBlockEntity superConductor = helper.getBlockEntity(superPos, EnergyPipeBlockEntity.class);
        helper.assertTrue(energy != null && superConductor != null,
                "Both tier-specific interface entities must be created beside energy-capable machines");
        helper.assertTrue(energy.getEnergyStorage().getCapacity() == OritechFabricConfig.energyPipeTransferRate()
                        && superConductor.getEnergyStorage().getCapacity()
                        == OritechFabricConfig.superConductorTransferRate(),
                "Each tier's storage capacity and transfer limit must follow the matching config property");
        helper.assertTrue(energy.getEnergyStorage().getCapacity()
                        == OritechFabricConfig.DEFAULT_ENERGY_PIPE_TRANSFER_RATE
                        && superConductor.getEnergyStorage().getCapacity()
                        == OritechFabricConfig.DEFAULT_SUPERCONDUCTOR_TRANSFER_RATE,
                "Default capacities must match the original Oritech values of 25,000 and 4,194,304");

        helper.assertTrue(superConductor.receiveEnergy(2_375L) == 2_375L,
                "The SuperConductor interface must accept a persisted energy buffer");
        var saved = superConductor.saveWithFullMetadata(helper.getLevel().registryAccess());
        BlockEntity restoredEntity = BlockEntity.loadStatic(
                superConductor.getBlockPos(), superConductor.getBlockState(), saved,
                helper.getLevel().registryAccess());
        helper.assertTrue(restoredEntity instanceof EnergyPipeBlockEntity
                        && ((EnergyPipeBlockEntity) restoredEntity).isSuperConductor()
                        && ((EnergyPipeBlockEntity) restoredEntity).getStoredEnergy() == 2_375L,
                "SuperConductor tier identity and stored energy must survive a full BlockEntity save/load");
        helper.succeed();
    }

    @GameTest
    public void energyPipeWrenchTogglesOnlyTheSelectedMachineFace(GameTestHelper helper) {
        BlockPos pipePos = new BlockPos(2, 2, 2);
        BlockPos northBoosterPos = pipePos.north();
        BlockPos southBoosterPos = pipePos.south();

        helper.setBlock(northBoosterPos, OritechFabricContent.PIPE_BOOSTER_BLOCK);
        helper.setBlock(southBoosterPos, OritechFabricContent.PIPE_BOOSTER_BLOCK);
        helper.setBlock(pipePos, OritechFabricContent.ENERGY_PIPE_BLOCK);

        BlockState initial = helper.getLevel().getBlockState(helper.absolutePos(pipePos));
        helper.assertTrue(initial.getBlock() == OritechFabricContent.ENERGY_PIPE_CONNECTION_BLOCK
                        && initial.getValue(EnergyPipeBlock.NORTH) == 1
                        && initial.getValue(EnergyPipeBlock.SOUTH) == 1,
                "Placing an Energy Pipe beside sided energy handlers must promote it to an interface with both faces enabled");

        EnergyPipeBlock interfaceBlock = (EnergyPipeBlock) initial.getBlock();
        helper.assertTrue(interfaceBlock.toggleSideConnection(helper.getLevel(),
                        helper.absolutePos(pipePos), Direction.NORTH),
                "The wrench action must be able to disable one connected machine face");
        BlockState oneSideOff = helper.getLevel().getBlockState(helper.absolutePos(pipePos));
        helper.assertTrue(oneSideOff.getBlock() == OritechFabricContent.ENERGY_PIPE_CONNECTION_BLOCK
                        && oneSideOff.getValue(EnergyPipeBlock.NORTH) == 0
                        && oneSideOff.getValue(EnergyPipeBlock.SOUTH) == 1,
                "Disabling the north face must preserve the south interface and its connection state");

        interfaceBlock = (EnergyPipeBlock) oneSideOff.getBlock();
        helper.assertTrue(interfaceBlock.toggleSideConnection(helper.getLevel(),
                        helper.absolutePos(pipePos), Direction.SOUTH),
                "The remaining machine face must be independently switchable");
        BlockState allMachineFacesOff = helper.getLevel().getBlockState(helper.absolutePos(pipePos));
        helper.assertTrue(allMachineFacesOff.getBlock() == OritechFabricContent.ENERGY_PIPE_BLOCK
                        && allMachineFacesOff.getValue(EnergyPipeBlock.NORTH) == 0
                        && allMachineFacesOff.getValue(EnergyPipeBlock.SOUTH) == 0
                        && helper.getLevel().getBlockEntity(helper.absolutePos(pipePos)) == null,
                "Disconnecting the last machine face must demote the interface to a node-only Energy Pipe segment");

        EnergyPipeBlock segmentBlock = (EnergyPipeBlock) allMachineFacesOff.getBlock();
        helper.assertTrue(segmentBlock.toggleSideConnection(helper.getLevel(),
                        helper.absolutePos(pipePos), Direction.NORTH),
                "A previously disconnected compatible machine face must be re-enableable from the ordinary segment");
        BlockState reconnected = helper.getLevel().getBlockState(helper.absolutePos(pipePos));
        helper.assertTrue(reconnected.getBlock() == OritechFabricContent.ENERGY_PIPE_CONNECTION_BLOCK
                        && reconnected.getValue(EnergyPipeBlock.NORTH) == 1
                        && helper.getBlockEntity(pipePos, EnergyPipeBlockEntity.class) != null,
                "Re-enabling a machine face must restore the interface variant and its energy buffer");

        EnergyPipeBlock currentBlock = (EnergyPipeBlock) reconnected.getBlock();
        helper.assertTrue(!currentBlock.toggleSideConnection(helper.getLevel(),
                        helper.absolutePos(pipePos), Direction.EAST)
                        && helper.getLevel().getBlockState(helper.absolutePos(pipePos)).getValue(EnergyPipeBlock.EAST) == 0,
                "The wrench must reject opening a side that has neither a compatible pipe nor an energy endpoint");
        helper.succeed();
    }

    @GameTest
    public void energyPipeWrenchCanReconnectAPreviouslyDisabledPipeFace(GameTestHelper helper) {
        BlockPos leftPipePos = new BlockPos(1, 2, 2);
        BlockPos rightPipePos = leftPipePos.east();
        BlockPos machinePos = leftPipePos.north();

        helper.setBlock(machinePos, OritechFabricContent.PIPE_BOOSTER_BLOCK);
        helper.setBlock(rightPipePos, OritechFabricContent.ENERGY_PIPE_BLOCK);
        helper.setBlock(leftPipePos, OritechFabricContent.ENERGY_PIPE_BLOCK);

        BlockState initialLeft = helper.getLevel().getBlockState(helper.absolutePos(leftPipePos));
        BlockState initialRight = helper.getLevel().getBlockState(helper.absolutePos(rightPipePos));
        helper.assertTrue(initialLeft.getBlock() == OritechFabricContent.ENERGY_PIPE_CONNECTION_BLOCK
                        && initialLeft.getValue(EnergyPipeBlock.EAST) == 1
                        && initialRight.getValue(EnergyPipeBlock.WEST) == 1,
                "A newly placed pipe must connect to its same-tier neighbor on both sides");

        EnergyPipeBlock leftInterface = (EnergyPipeBlock) initialLeft.getBlock();
        helper.assertTrue(leftInterface.toggleSideConnection(helper.getLevel(),
                        helper.absolutePos(leftPipePos), Direction.EAST),
                "The wrench must be able to disconnect one pipe-to-pipe side");
        BlockState disconnectedLeft = helper.getLevel().getBlockState(helper.absolutePos(leftPipePos));
        BlockState disconnectedRight = helper.getLevel().getBlockState(helper.absolutePos(rightPipePos));
        helper.assertTrue(disconnectedLeft.getValue(EnergyPipeBlock.EAST) == 0,
                "The wrench must leave the selected interface face disconnected; actual value="
                        + disconnectedLeft.getValue(EnergyPipeBlock.EAST));
        helper.assertTrue(disconnectedRight.getValue(EnergyPipeBlock.WEST) == 0,
                "The adjacent pipe's reciprocal face must also disconnect; actual value="
                        + disconnectedRight.getValue(EnergyPipeBlock.WEST));

        EnergyPipeBlock currentLeft = (EnergyPipeBlock) disconnectedLeft.getBlock();
        helper.assertTrue(currentLeft.toggleSideConnection(helper.getLevel(),
                        helper.absolutePos(leftPipePos), Direction.EAST),
                "A compatible same-tier pipe face must be reconnectable through the wrench");
        BlockState reconnectedLeft = helper.getLevel().getBlockState(helper.absolutePos(leftPipePos));
        BlockState reconnectedRight = helper.getLevel().getBlockState(helper.absolutePos(rightPipePos));
        helper.assertTrue(reconnectedLeft.getValue(EnergyPipeBlock.EAST) == 1
                        && reconnectedRight.getValue(EnergyPipeBlock.WEST) == 1,
                "Re-enabling one face must force the connection and restore the neighbor's reciprocal state");
        helper.succeed();
    }

    @GameTest
    public void superConductorWrenchPreservesTierIsolation(GameTestHelper helper) {
        BlockPos superPos = new BlockPos(2, 2, 2);
        BlockPos energyPos = superPos.east();
        BlockPos boosterPos = superPos.north();

        helper.setBlock(boosterPos, OritechFabricContent.PIPE_BOOSTER_BLOCK);
        helper.setBlock(superPos, OritechFabricContent.SUPERCONDUCTOR_BLOCK);
        helper.setBlock(energyPos, OritechFabricContent.ENERGY_PIPE_BLOCK);

        BlockState initial = helper.getLevel().getBlockState(helper.absolutePos(superPos));
        helper.assertTrue(initial.getBlock() == OritechFabricContent.SUPERCONDUCTOR_CONNECTION_BLOCK
                        && initial.getValue(EnergyPipeBlock.NORTH) == 1,
                "SuperConductor must promote to its own interface variant beside an energy-capable machine");

        EnergyPipeBlock superBlock = (EnergyPipeBlock) initial.getBlock();
        helper.assertTrue(!superBlock.toggleSideConnection(helper.getLevel(),
                        helper.absolutePos(superPos), Direction.EAST)
                        && helper.getLevel().getBlockState(helper.absolutePos(superPos))
                        .getValue(EnergyPipeBlock.EAST) == 0,
                "SuperConductor wrenching must reject an adjacent ordinary Energy Pipe node");

        helper.assertTrue(superBlock.toggleSideConnection(helper.getLevel(),
                        helper.absolutePos(superPos), Direction.NORTH),
                "The SuperConductor interface must support independently disabling its own machine face");
        BlockState disconnected = helper.getLevel().getBlockState(helper.absolutePos(superPos));
        helper.assertTrue(disconnected.getBlock() == OritechFabricContent.SUPERCONDUCTOR_BLOCK
                        && disconnected.getValue(EnergyPipeBlock.NORTH) == 0
                        && helper.getLevel().getBlockEntity(helper.absolutePos(superPos)) == null,
                "Disabling the last SuperConductor machine face must demote only to its own node-only segment");
        helper.succeed();
    }

    @GameTest
    public void energyPipeWrenchItemHasItsToolRuleAndSingletonStack(GameTestHelper helper) {
        ItemStack wrench = OritechFabricContent.WRENCH_ITEM.getDefaultInstance();
        helper.assertTrue(wrench.getCount() == 1 && wrench.get(DataComponents.TOOL) != null,
                "The registered Oritech wrench must be a singleton item carrying its pipe-mining Tool component");
        helper.assertTrue(OritechFabricContent.WRENCH_ITEM instanceof OritechFabricWrench,
                "The registered wrench item must use the Fabric server interaction implementation");
        helper.succeed();
    }

    @GameTest
    public void energyPipeCacheRebuildsAcrossChunkLifecycleCallbacks(GameTestHelper helper) {
        BlockPos pipePos = new BlockPos(2, 2, 2);
        BlockPos boosterPos = pipePos.north();
        helper.setBlock(boosterPos, OritechFabricContent.PIPE_BOOSTER_BLOCK);
        helper.setBlock(pipePos, OritechFabricContent.ENERGY_PIPE_BLOCK);

        EnergyPipeBlockEntity pipe = helper.getBlockEntity(pipePos, EnergyPipeBlockEntity.class);
        helper.assertTrue(pipe != null && pipe.receiveEnergy(2_345L) == 2_345L,
                "The interface must retain an energy buffer before chunk lifecycle callbacks are processed");

        var level = helper.getLevel();
        var absolutePipePos = helper.absolutePos(pipePos);
        var chunk = level.getChunkAt(absolutePipePos);
        EnergyPipeNetworkCache.NetworkSnapshot beforeUnload =
                EnergyPipeNetworkCache.getNetworkSnapshot(level, absolutePipePos);
        helper.assertTrue(beforeUnload.targets().size() == 1,
                "The initial cached snapshot must contain the adjacent Booster endpoint");

        ServerChunkEvents.CHUNK_UNLOAD.invoker().onChunkUnload(level, chunk);
        EnergyPipeNetworkCache.NetworkSnapshot afterUnload =
                EnergyPipeNetworkCache.getNetworkSnapshot(level, absolutePipePos);
        helper.assertTrue(afterUnload != beforeUnload && afterUnload.targets().size() == 1,
                "The registered chunk-unload callback must discard the old snapshot and rebuild its endpoint set");

        ServerChunkEvents.CHUNK_LOAD.invoker().onChunkLoad(level, chunk, false);
        EnergyPipeNetworkCache.NetworkSnapshot afterLoad =
                EnergyPipeNetworkCache.getNetworkSnapshot(level, absolutePipePos);
        helper.assertTrue(afterLoad != afterUnload && afterLoad.targets().size() == 1,
                "The registered chunk-load callback must trigger another clean topology rebuild");
        helper.assertTrue(pipe.getStoredEnergy() == 2_345L,
                "Invalidating transient topology snapshots must not change the saved interface energy buffer");
        helper.succeed();
    }


    @GameTest
    public void energyPipeWrenchUseOnSelectsRayHitFaceAndHonorsCooldown(GameTestHelper helper) {
        BlockPos pipePos = new BlockPos(2, 2, 2);
        BlockPos boosterPos = pipePos.east();
        helper.setBlock(boosterPos, OritechFabricContent.PIPE_BOOSTER_BLOCK);
        helper.setBlock(pipePos, OritechFabricContent.ENERGY_PIPE_BLOCK);

        var level = helper.getLevel();
        BlockPos absolutePipePos = helper.absolutePos(pipePos);
        BlockState initial = level.getBlockState(absolutePipePos);
        helper.assertTrue(initial.getBlock() == OritechFabricContent.ENERGY_PIPE_CONNECTION_BLOCK
                        && initial.getValue(EnergyPipeBlock.EAST) == 1,
                "The test requires an active east-facing machine interface before wrench interaction");

        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        player.setPos(absolutePipePos.getX() + 2.0, absolutePipePos.getY() - 1.12,
                absolutePipePos.getZ() + 0.5);
        player.setYRot(90.0F);
        player.setYHeadRot(90.0F);
        player.yHeadRotO = 90.0F;
        player.setXRot(0.0F);
        // LivingEntity derives its view yaw from the interpolated head rotation.
        // Set both head-yaw endpoints so the server-side zero-tick ray is deterministic.
        player.setOldPosAndRot();
        helper.assertTrue(player.getViewVector(0.0F).x < -0.99
                        && player.getEyePosition(0.0F).x > absolutePipePos.getX() + 1.0,
                "The mock player must have an east-side, west-facing zero-tick view: yaw="
                        + player.getYRot() + ", head=" + player.getYHeadRot()
                        + ", headOld=" + player.yHeadRotO + ", view=" + player.getViewVector(0.0F));
        ItemStack wrench = OritechFabricContent.WRENCH_ITEM.getDefaultInstance();
        player.setItemInHand(InteractionHand.MAIN_HAND, wrench);

        BlockHitResult hit = new BlockHitResult(
                Vec3.atCenterOf(absolutePipePos), Direction.EAST, absolutePipePos, false);
        UseOnContext context = new UseOnContext(player, InteractionHand.MAIN_HAND, hit);

        InteractionResult firstUse = OritechFabricContent.WRENCH_ITEM.useOn(context);
        BlockState disconnected = level.getBlockState(absolutePipePos);
        helper.assertTrue(firstUse == InteractionResult.SUCCESS
                        && disconnected.getBlock() == OritechFabricContent.ENERGY_PIPE_BLOCK
                        && disconnected.getValue(EnergyPipeBlock.EAST) == 0,
                "useOn must ray-select the east cable arm and disconnect that exact machine face");
        helper.assertTrue(player.getCooldowns().isOnCooldown(wrench),
                "A successful wrench interaction must start the eight-tick item cooldown");

        InteractionResult blockedUse = OritechFabricContent.WRENCH_ITEM.useOn(context);
        helper.assertTrue(blockedUse == InteractionResult.FAIL
                        && level.getBlockState(absolutePipePos).getValue(EnergyPipeBlock.EAST) == 0,
                "A second useOn during cooldown must fail without changing the pipe");

        for (int tick = 0; tick < OritechFabricWrench.ACTION_COOLDOWN; tick++) {
            player.getCooldowns().tick();
        }
        helper.assertTrue(!player.getCooldowns().isOnCooldown(wrench),
                "The wrench cooldown must expire after exactly eight cooldown ticks");

        InteractionResult reconnectUse = OritechFabricContent.WRENCH_ITEM.useOn(context);
        BlockState reconnected = level.getBlockState(absolutePipePos);
        helper.assertTrue(reconnectUse == InteractionResult.SUCCESS
                        && reconnected.getBlock() == OritechFabricContent.ENERGY_PIPE_CONNECTION_BLOCK
                        && reconnected.getValue(EnergyPipeBlock.EAST) == 1,
                "The same player ray must reconnect the previously disabled east endpoint after cooldown");
        helper.assertTrue(OritechFabric.id("wrench_turn")
                        .equals(BuiltInRegistries.SOUND_EVENT.getKey(OritechFabricContent.WRENCH_TURN_SOUND)),
                "The successful interaction path must reference the registered wrench-turn sound event");
        helper.succeed();
    }

    @GameTest
    public void energyPipeWrenchUseOnNeighborAndShiftBreakDropsPipe(GameTestHelper helper) {
        BlockPos pipePos = new BlockPos(2, 2, 2);
        BlockPos boosterPos = pipePos.east();
        helper.setBlock(boosterPos, OritechFabricContent.PIPE_BOOSTER_BLOCK);
        helper.setBlock(pipePos, OritechFabricContent.ENERGY_PIPE_BLOCK);

        var level = helper.getLevel();
        BlockPos absolutePipePos = helper.absolutePos(pipePos);
        BlockPos absoluteBoosterPos = helper.absolutePos(boosterPos);
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        ItemStack wrench = OritechFabricContent.WRENCH_ITEM.getDefaultInstance();
        player.setItemInHand(InteractionHand.MAIN_HAND, wrench);

        BlockHitResult neighborHit = new BlockHitResult(
                Vec3.atCenterOf(absoluteBoosterPos), Direction.WEST, absoluteBoosterPos, false);
        InteractionResult neighborUse = OritechFabricContent.WRENCH_ITEM.useOn(
                new UseOnContext(player, InteractionHand.MAIN_HAND, neighborHit));
        BlockState disconnected = level.getBlockState(absolutePipePos);
        helper.assertTrue(neighborUse == InteractionResult.SUCCESS
                        && disconnected.getBlock() == OritechFabricContent.ENERGY_PIPE_BLOCK
                        && disconnected.getValue(EnergyPipeBlock.EAST) == 0,
                "Clicking the adjacent Booster's west face must address the pipe's east face");

        for (int tick = 0; tick < OritechFabricWrench.ACTION_COOLDOWN; tick++) {
            player.getCooldowns().tick();
        }
        player.setShiftKeyDown(true);
        BlockHitResult pipeHit = new BlockHitResult(
                Vec3.atCenterOf(absolutePipePos), Direction.UP, absolutePipePos, false);
        InteractionResult breakUse = OritechFabricContent.WRENCH_ITEM.useOn(
                new UseOnContext(player, InteractionHand.MAIN_HAND, pipeHit));

        helper.assertTrue(breakUse == InteractionResult.SUCCESS
                        && level.getBlockState(absolutePipePos).isAir(),
                "Shift-useOn must break the selected pipe block");
        boolean droppedPipe = level.getEntitiesOfClass(ItemEntity.class,
                        new AABB(absolutePipePos).inflate(3.0))
                .stream().anyMatch(item -> item.getItem().is(OritechFabricContent.ENERGY_PIPE_BLOCK.asItem()));
        helper.assertTrue(droppedPipe,
                "Shift-breaking an Energy Pipe with the wrench must drop the pipe item");
        helper.succeed();
    }

    @GameTest(maxTicks = 400)
    public void energyPipeCacheRebuildsAfterPhysicalChunkUnloadAndReload(GameTestHelper helper) {
        var level = helper.getLevel();
        BlockPos testOrigin = helper.absolutePos(BlockPos.ZERO);
        int chunkX = Math.floorDiv(testOrigin.getX(), 16) + 48;
        int chunkZ = Math.floorDiv(testOrigin.getZ(), 16) + 48;
        BlockPos remotePipePos = new BlockPos((chunkX << 4) + 4, 80, (chunkZ << 4) + 4);
        BlockPos remoteBoosterPos = remotePipePos.north();

        helper.assertTrue(level.setChunkForced(chunkX, chunkZ, true),
                "The test must acquire a force-load ticket for a remote chunk");
        level.getChunkAt(remotePipePos);
        level.setBlock(remoteBoosterPos, OritechFabricContent.PIPE_BOOSTER_BLOCK.defaultBlockState(), 3);
        level.setBlock(remotePipePos, OritechFabricContent.ENERGY_PIPE_BLOCK.defaultBlockState(), 3);

        EnergyPipeBlockEntity originalPipe = (EnergyPipeBlockEntity) level.getBlockEntity(remotePipePos);
        helper.assertTrue(originalPipe != null && originalPipe.receiveEnergy(2_345L) == 2_345L,
                "The remote pipe interface must accept energy before being unloaded");
        EnergyPipeNetworkCache.NetworkSnapshot beforeUnload =
                EnergyPipeNetworkCache.getNetworkSnapshot(level, remotePipePos);
        helper.assertTrue(beforeUnload.nodes().contains(remotePipePos)
                        && beforeUnload.targets().size() == 1,
                "The first real chunk load must build a snapshot containing its machine endpoint");

        // Listen after initial creation so these counters capture only the real unload/reload cycle.
        int[] interfaceUnloads = {0};
        int[] interfaceLoads = {0};
        ServerBlockEntityEvents.BLOCK_ENTITY_UNLOAD.register((blockEntity, eventLevel) -> {
            if (eventLevel == level && blockEntity.getBlockPos().equals(remotePipePos)
                    && blockEntity instanceof EnergyPipeBlockEntity) {
                interfaceUnloads[0]++;
            }
        });
        ServerBlockEntityEvents.BLOCK_ENTITY_LOAD.register((blockEntity, eventLevel) -> {
            if (eventLevel == level && blockEntity.getBlockPos().equals(remotePipePos)
                    && blockEntity instanceof EnergyPipeBlockEntity) {
                interfaceLoads[0]++;
            }
        });

        // Flush the chunk's BlockEntity data before removing the only ticket that keeps it loaded.
        level.getChunkSource().save(true);
        helper.assertTrue(level.setChunkForced(chunkX, chunkZ, false),
                "The test must release the remote chunk's force-load ticket");

        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(interfaceUnloads[0] > 0,
                        "The ServerBlockEntityEvents unload callback must fire for the remote pipe interface"))
                .thenWaitUntil(() -> helper.assertTrue(!level.hasChunkAt(remotePipePos),
                        "The remote chunk must become inaccessible after the real interface unload"))
                .thenExecute(() -> {
                    helper.assertTrue(level.setChunkForced(chunkX, chunkZ, true),
                            "The test must reacquire a force-load ticket to reload the chunk");
                })
                .thenWaitUntil(() -> helper.assertTrue(interfaceLoads[0] > 0
                                && level.hasChunkAt(remotePipePos),
                        "The real reload must re-register the remote pipe interface in its ServerLevel"))
                .thenExecute(() -> {
                    EnergyPipeBlockEntity reloadedPipe =
                            (EnergyPipeBlockEntity) level.getBlockEntity(remotePipePos);
                    helper.assertTrue(reloadedPipe != null,
                            "The reloaded chunk must expose its Energy Pipe interface BlockEntity");
                    helper.assertTrue(reloadedPipe.getStoredEnergy() == 2_345L,
                            "The interface's committed energy buffer must survive the real chunk unload/reload");

                    EnergyPipeNetworkCache.NetworkSnapshot afterReload =
                            EnergyPipeNetworkCache.getNetworkSnapshot(level, remotePipePos);
                    helper.assertTrue(afterReload != beforeUnload
                                    && afterReload.nodes().contains(remotePipePos)
                                    && afterReload.targets().size() == 1,
                            "A physical reload must rebuild a fresh topology snapshot with the machine endpoint");
                    helper.assertTrue(afterReload.targets().getFirst().resolveStorage(level) != null,
                            "The rebuilt endpoint must resolve to a live sided energy storage");
                    level.setChunkForced(chunkX, chunkZ, false);
                    helper.succeed();
                });
    }


    @GameTest
    public void itemPipeWrenchUseOnTogglesInventoryFaceAndDropsItem(GameTestHelper helper) {
        BlockPos pipePos = new BlockPos(2, 2, 2);
        BlockPos barrelPos = pipePos.east();
        helper.setBlock(barrelPos, Blocks.BARREL);
        ItemPipeBlock itemPipe = (ItemPipeBlock) OritechFabricContent.ITEM_PIPE_BLOCK;
        helper.setBlock(pipePos, itemPipe.getPlacementState(
                helper.getLevel(), helper.absolutePos(pipePos)));

        var level = helper.getLevel();
        BlockPos absolutePipePos = helper.absolutePos(pipePos);
        BlockPos absoluteBarrelPos = helper.absolutePos(barrelPos);
        BlockState initial = level.getBlockState(absolutePipePos);
        helper.assertTrue(initial.getBlock() == OritechFabricContent.ITEM_PIPE_CONNECTION_BLOCK
                        && initial.getValue(ItemPipeBlock.EAST) == 1,
                "The Item Pipe must promote to an inventory-facing interface beside the barrel");
        helper.assertTrue(ItemPipeNetworkCache.getNetworkSnapshot(level, absolutePipePos).targets().size() == 1,
                "The initial Item Pipe snapshot must include the barrel inventory endpoint");

        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        player.setPos(absolutePipePos.getX() + 2.0, absolutePipePos.getY() - 1.12,
                absolutePipePos.getZ() + 0.5);
        player.setYRot(90.0F);
        player.setYHeadRot(90.0F);
        player.yHeadRotO = 90.0F;
        player.setXRot(0.0F);
        player.setOldPosAndRot();
        ItemStack wrench = OritechFabricContent.WRENCH_ITEM.getDefaultInstance();
        player.setItemInHand(InteractionHand.MAIN_HAND, wrench);

        BlockHitResult pipeHit = new BlockHitResult(
                Vec3.atCenterOf(absolutePipePos), Direction.EAST, absolutePipePos, false);
        InteractionResult disconnect = OritechFabricContent.WRENCH_ITEM.useOn(
                new UseOnContext(player, InteractionHand.MAIN_HAND, pipeHit));
        BlockState disconnected = level.getBlockState(absolutePipePos);
        ItemPipeNetworkCache.NetworkSnapshot disconnectedNetwork =
                ItemPipeNetworkCache.getNetworkSnapshot(level, absolutePipePos);
        helper.assertTrue(disconnect == InteractionResult.SUCCESS
                        && disconnected.getValue(ItemPipeBlock.EAST) == 0
                        && disconnectedNetwork.targets().isEmpty(),
                "Wrench useOn must disconnect the selected Item Pipe inventory face and remove its cached output target");

        for (int tick = 0; tick < OritechFabricWrench.ACTION_COOLDOWN; tick++) {
            player.getCooldowns().tick();
        }
        BlockHitResult barrelHit = new BlockHitResult(
                Vec3.atCenterOf(absoluteBarrelPos), Direction.WEST, absoluteBarrelPos, false);
        InteractionResult reconnect = OritechFabricContent.WRENCH_ITEM.useOn(
                new UseOnContext(player, InteractionHand.MAIN_HAND, barrelHit));
        BlockState reconnected = level.getBlockState(absolutePipePos);
        ItemPipeNetworkCache.NetworkSnapshot reconnectedNetwork =
                ItemPipeNetworkCache.getNetworkSnapshot(level, absolutePipePos);
        helper.assertTrue(reconnect == InteractionResult.SUCCESS
                        && reconnected.getValue(ItemPipeBlock.EAST) == 1
                        && reconnectedNetwork.targets().size() == 1,
                "Clicking the adjacent barrel's west face must reconnect the Item Pipe east endpoint");

        for (int tick = 0; tick < OritechFabricWrench.ACTION_COOLDOWN; tick++) {
            player.getCooldowns().tick();
        }
        player.setShiftKeyDown(true);
        InteractionResult breakUse = OritechFabricContent.WRENCH_ITEM.useOn(
                new UseOnContext(player, InteractionHand.MAIN_HAND, pipeHit));
        helper.assertTrue(breakUse == InteractionResult.SUCCESS && level.getBlockState(absolutePipePos).isAir(),
                "Shift-useOn must break the Item Pipe interface");
        boolean droppedPipe = level.getEntitiesOfClass(ItemEntity.class, new AABB(absolutePipePos).inflate(3.0))
                .stream().anyMatch(entity -> entity.getItem().is(OritechFabricContent.ITEM_PIPE_ITEM));
        helper.assertTrue(droppedPipe, "Breaking an Item Pipe with Wrench must drop its registered pipe item");
        helper.succeed();
    }

    @GameTest
    public void itemPipeWrenchDisconnectsAndReconnectsReciprocalNetworkFaces(GameTestHelper helper) {
        BlockPos leftPos = new BlockPos(1, 2, 2);
        BlockPos rightPos = leftPos.east();
        BlockPos barrelPos = rightPos.east();
        helper.setBlock(barrelPos, Blocks.BARREL);
        ItemPipeBlock itemPipe = (ItemPipeBlock) OritechFabricContent.ITEM_PIPE_BLOCK;
        helper.setBlock(rightPos, itemPipe.getPlacementState(helper.getLevel(), helper.absolutePos(rightPos)));
        helper.setBlock(leftPos, itemPipe.getPlacementState(helper.getLevel(), helper.absolutePos(leftPos)));

        var level = helper.getLevel();
        BlockPos absoluteLeft = helper.absolutePos(leftPos);
        BlockPos absoluteRight = helper.absolutePos(rightPos);
        BlockState leftInitial = level.getBlockState(absoluteLeft);
        BlockState rightInitial = level.getBlockState(absoluteRight);
        helper.assertTrue(leftInitial.getValue(ItemPipeBlock.EAST) == 1
                        && rightInitial.getValue(ItemPipeBlock.WEST) == 1,
                "Adjacent Item Pipe segments must begin with reciprocal active faces");
        ItemPipeNetworkCache.NetworkSnapshot initial =
                ItemPipeNetworkCache.getNetworkSnapshot(level, absoluteLeft);
        helper.assertTrue(initial.nodes().size() == 2 && initial.targets().size() == 1,
                "The initial route must traverse both pipe nodes and reach the barrel endpoint");

        helper.assertTrue(itemPipe.toggleSideConnection(level, absoluteLeft, Direction.EAST),
                "Wrench must be able to disable one Item Pipe segment face");
        BlockState leftOff = level.getBlockState(absoluteLeft);
        BlockState rightOff = level.getBlockState(absoluteRight);
        ItemPipeNetworkCache.NetworkSnapshot disconnected =
                ItemPipeNetworkCache.getNetworkSnapshot(level, absoluteLeft);
        helper.assertTrue(leftOff.getValue(ItemPipeBlock.EAST) == 0
                        && rightOff.getValue(ItemPipeBlock.WEST) == 0
                        && disconnected.nodes().size() == 1
                        && disconnected.targets().isEmpty(),
                "Disabling one Item Pipe segment face must sync its opposite and split the cached network");

        helper.assertTrue(itemPipe.toggleSideConnection(level, absoluteLeft, Direction.EAST),
                "The Item Pipe segment face must be reconnectable");
        BlockState leftOn = level.getBlockState(absoluteLeft);
        BlockState rightOn = level.getBlockState(absoluteRight);
        ItemPipeNetworkCache.NetworkSnapshot reconnected =
                ItemPipeNetworkCache.getNetworkSnapshot(level, absoluteLeft);
        helper.assertTrue(leftOn.getValue(ItemPipeBlock.EAST) == 1
                        && rightOn.getValue(ItemPipeBlock.WEST) == 1
                        && reconnected.nodes().size() == 2
                        && reconnected.targets().size() == 1,
                "Reconnecting one Item Pipe face must restore its reciprocal state and full network route");
        helper.succeed();
    }

    @GameTest
    public void fluidPipeWrenchUseOnTogglesMachineFaceAndDropsPipe(GameTestHelper helper) {
        BlockPos pipePos = new BlockPos(2, 2, 2);
        BlockPos pumpPos = pipePos.east();
        helper.setBlock(pumpPos, OritechFabricContent.PUMP_BLOCK);
        helper.setBlock(pipePos, OritechFabricContent.FLUID_PIPE_BLOCK);

        var level = helper.getLevel();
        BlockPos absolutePipePos = helper.absolutePos(pipePos);
        BlockPos absolutePumpPos = helper.absolutePos(pumpPos);
        BlockState initial = level.getBlockState(absolutePipePos);
        helper.assertTrue(initial.getBlock() == OritechFabricContent.FLUID_PIPE_CONNECTION_BLOCK
                        && initial.getValue(FluidPipeBlock.EAST) == FluidPipeBlock.CONNECTION,
                "A Fluid Pipe beside a Pump must promote to a connected fluid interface");
        helper.assertTrue(FluidPipeNetworkCache.getNetworkSnapshot(level, absolutePipePos).targets().size() == 1,
                "The initial Fluid Pipe snapshot must include the Pump fluid storage endpoint");

        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        player.setPos(absolutePipePos.getX() + 2.0, absolutePipePos.getY() - 1.12,
                absolutePipePos.getZ() + 0.5);
        player.setYRot(90.0F);
        player.setYHeadRot(90.0F);
        player.yHeadRotO = 90.0F;
        player.setXRot(0.0F);
        player.setOldPosAndRot();
        ItemStack wrench = OritechFabricContent.WRENCH_ITEM.getDefaultInstance();
        player.setItemInHand(InteractionHand.MAIN_HAND, wrench);

        BlockHitResult pipeHit = new BlockHitResult(
                Vec3.atCenterOf(absolutePipePos), Direction.EAST, absolutePipePos, false);
        InteractionResult disconnect = OritechFabricContent.WRENCH_ITEM.useOn(
                new UseOnContext(player, InteractionHand.MAIN_HAND, pipeHit));
        BlockState disconnected = level.getBlockState(absolutePipePos);
        FluidPipeNetworkCache.NetworkSnapshot disconnectedNetwork =
                FluidPipeNetworkCache.getNetworkSnapshot(level, absolutePipePos);
        helper.assertTrue(disconnect == InteractionResult.SUCCESS
                        && disconnected.getValue(FluidPipeBlock.EAST) == FluidPipeBlock.NO_CONNECTION
                        && disconnectedNetwork.targets().isEmpty(),
                "Wrench useOn must disconnect the selected Fluid Pipe machine face and remove its cached endpoint");

        for (int tick = 0; tick < OritechFabricWrench.ACTION_COOLDOWN; tick++) {
            player.getCooldowns().tick();
        }
        BlockHitResult pumpHit = new BlockHitResult(
                Vec3.atCenterOf(absolutePumpPos), Direction.WEST, absolutePumpPos, false);
        InteractionResult reconnect = OritechFabricContent.WRENCH_ITEM.useOn(
                new UseOnContext(player, InteractionHand.MAIN_HAND, pumpHit));
        BlockState reconnected = level.getBlockState(absolutePipePos);
        FluidPipeNetworkCache.NetworkSnapshot reconnectedNetwork =
                FluidPipeNetworkCache.getNetworkSnapshot(level, absolutePipePos);
        helper.assertTrue(reconnect == InteractionResult.SUCCESS
                        && reconnected.getValue(FluidPipeBlock.EAST) == FluidPipeBlock.CONNECTION
                        && reconnectedNetwork.targets().size() == 1,
                "Clicking the adjacent Pump's west face must reconnect the Fluid Pipe east endpoint");

        for (int tick = 0; tick < OritechFabricWrench.ACTION_COOLDOWN; tick++) {
            player.getCooldowns().tick();
        }
        player.setShiftKeyDown(true);
        InteractionResult breakUse = OritechFabricContent.WRENCH_ITEM.useOn(
                new UseOnContext(player, InteractionHand.MAIN_HAND, pipeHit));
        helper.assertTrue(breakUse == InteractionResult.SUCCESS && level.getBlockState(absolutePipePos).isAir(),
                "Shift-useOn must break the Fluid Pipe interface");
        boolean droppedPipe = level.getEntitiesOfClass(ItemEntity.class, new AABB(absolutePipePos).inflate(3.0))
                .stream().anyMatch(entity -> entity.getItem().is(OritechFabricContent.FLUID_PIPE_ITEM));
        helper.assertTrue(droppedPipe, "Breaking a Fluid Pipe with Wrench must drop its registered pipe item");
        helper.succeed();
    }

    @GameTest
    public void fluidPipeWrenchDisconnectsAndReconnectsReciprocalNetworkFaces(GameTestHelper helper) {
        BlockPos leftPos = new BlockPos(1, 2, 2);
        BlockPos rightPos = leftPos.east();
        BlockPos pumpPos = rightPos.east();
        helper.setBlock(pumpPos, OritechFabricContent.PUMP_BLOCK);
        helper.setBlock(rightPos, OritechFabricContent.FLUID_PIPE_BLOCK);
        helper.setBlock(leftPos, OritechFabricContent.FLUID_PIPE_BLOCK);

        var level = helper.getLevel();
        BlockPos absoluteLeft = helper.absolutePos(leftPos);
        BlockPos absoluteRight = helper.absolutePos(rightPos);
        BlockState leftInitial = level.getBlockState(absoluteLeft);
        BlockState rightInitial = level.getBlockState(absoluteRight);
        helper.assertTrue(leftInitial.getValue(FluidPipeBlock.EAST) == FluidPipeBlock.CONNECTION
                        && rightInitial.getValue(FluidPipeBlock.WEST) == FluidPipeBlock.CONNECTION
                        && rightInitial.getValue(FluidPipeBlock.EAST) == FluidPipeBlock.CONNECTION,
                "Adjacent Fluid Pipe segments must connect reciprocally and expose the Pump endpoint");
        FluidPipeNetworkCache.NetworkSnapshot initial =
                FluidPipeNetworkCache.getNetworkSnapshot(level, absoluteLeft);
        helper.assertTrue(initial.nodes().size() == 2 && initial.targets().size() == 1,
                "The initial route must traverse both Fluid Pipe nodes and reach the Pump endpoint");

        FluidPipeBlock fluidPipe = (FluidPipeBlock) OritechFabricContent.FLUID_PIPE_BLOCK;
        helper.assertTrue(fluidPipe.toggleSideConnection(level, absoluteLeft, Direction.EAST),
                "Wrench must be able to disable one Fluid Pipe segment face");
        BlockState leftOff = level.getBlockState(absoluteLeft);
        BlockState rightOff = level.getBlockState(absoluteRight);
        FluidPipeNetworkCache.NetworkSnapshot disconnected =
                FluidPipeNetworkCache.getNetworkSnapshot(level, absoluteLeft);
        helper.assertTrue(leftOff.getValue(FluidPipeBlock.EAST) == FluidPipeBlock.NO_CONNECTION
                        && rightOff.getValue(FluidPipeBlock.WEST) == FluidPipeBlock.NO_CONNECTION
                        && disconnected.nodes().size() == 1
                        && disconnected.targets().isEmpty(),
                "Disabling one Fluid Pipe segment face must sync its opposite and split the cached route");

        helper.assertTrue(fluidPipe.toggleSideConnection(level, absoluteLeft, Direction.EAST),
                "The Fluid Pipe segment face must be reconnectable");
        BlockState leftOn = level.getBlockState(absoluteLeft);
        BlockState rightOn = level.getBlockState(absoluteRight);
        FluidPipeNetworkCache.NetworkSnapshot reconnected =
                FluidPipeNetworkCache.getNetworkSnapshot(level, absoluteLeft);
        helper.assertTrue(leftOn.getValue(FluidPipeBlock.EAST) == FluidPipeBlock.CONNECTION
                        && rightOn.getValue(FluidPipeBlock.WEST) == FluidPipeBlock.CONNECTION
                        && reconnected.nodes().size() == 2
                        && reconnected.targets().size() == 1,
                "Reconnecting one Fluid Pipe face must restore its reciprocal state and full network route");
        helper.succeed();
    }

    @GameTest
    public void fluidPipeDuctWrenchOnlyBreaksWhenShiftIsHeld(GameTestHelper helper) {
        BlockPos ductPos = new BlockPos(2, 2, 2);
        helper.setBlock(ductPos, OritechFabricContent.FLUID_PIPE_DUCT_BLOCK);
        BlockPos absoluteDuctPos = helper.absolutePos(ductPos);
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        ItemStack wrench = OritechFabricContent.WRENCH_ITEM.getDefaultInstance();
        player.setItemInHand(InteractionHand.MAIN_HAND, wrench);
        BlockHitResult hit = new BlockHitResult(
                Vec3.atCenterOf(absoluteDuctPos), Direction.UP, absoluteDuctPos, false);

        InteractionResult ordinaryUse = OritechFabricContent.WRENCH_ITEM.useOn(
                new UseOnContext(player, InteractionHand.MAIN_HAND, hit));
        helper.assertTrue(ordinaryUse == InteractionResult.PASS
                        && !helper.getLevel().getBlockState(absoluteDuctPos).isAir(),
                "Wrench use on a Fluid Pipe duct without Shift must pass through without changing the duct");

        player.setShiftKeyDown(true);
        InteractionResult shiftUse = OritechFabricContent.WRENCH_ITEM.useOn(
                new UseOnContext(player, InteractionHand.MAIN_HAND, hit));
        helper.assertTrue(shiftUse == InteractionResult.SUCCESS
                        && helper.getLevel().getBlockState(absoluteDuctPos).isAir(),
                "Shift-Wrench use must break a Fluid Pipe duct");
        boolean droppedDuct = helper.getLevel().getEntitiesOfClass(ItemEntity.class,
                        new AABB(absoluteDuctPos).inflate(3.0))
                .stream().anyMatch(entity -> entity.getItem().is(OritechFabricContent.FLUID_PIPE_DUCT_ITEM));
        helper.assertTrue(droppedDuct,
                "Breaking a Fluid Pipe duct with Wrench must drop its registered item");
        helper.succeed();
    }

    @GameTest
    public void itemPipeDuctWrenchOnlyBreaksWhenShiftIsHeld(GameTestHelper helper) {
        BlockPos ductPos = new BlockPos(2, 2, 2);
        helper.setBlock(ductPos, OritechFabricContent.ITEM_PIPE_DUCT_BLOCK);
        BlockPos absoluteDuctPos = helper.absolutePos(ductPos);
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        ItemStack wrench = OritechFabricContent.WRENCH_ITEM.getDefaultInstance();
        player.setItemInHand(InteractionHand.MAIN_HAND, wrench);
        BlockHitResult hit = new BlockHitResult(
                Vec3.atCenterOf(absoluteDuctPos), Direction.UP, absoluteDuctPos, false);

        InteractionResult ordinaryUse = OritechFabricContent.WRENCH_ITEM.useOn(
                new UseOnContext(player, InteractionHand.MAIN_HAND, hit));
        helper.assertTrue(ordinaryUse == InteractionResult.PASS
                        && !helper.getLevel().getBlockState(absoluteDuctPos).isAir(),
                "Wrench use on an Item Pipe duct without Shift must pass through without changing the duct");

        player.setShiftKeyDown(true);
        InteractionResult shiftUse = OritechFabricContent.WRENCH_ITEM.useOn(
                new UseOnContext(player, InteractionHand.MAIN_HAND, hit));
        helper.assertTrue(shiftUse == InteractionResult.SUCCESS
                        && helper.getLevel().getBlockState(absoluteDuctPos).isAir(),
                "Shift-Wrench use must break an Item Pipe duct");
        boolean droppedDuct = helper.getLevel().getEntitiesOfClass(ItemEntity.class,
                        new AABB(absoluteDuctPos).inflate(3.0))
                .stream().anyMatch(entity -> entity.getItem().is(OritechFabricContent.ITEM_PIPE_DUCT_ITEM));
        helper.assertTrue(droppedDuct, "Breaking an Item Pipe duct with Wrench must drop its duct item");
        helper.succeed();
    }


    @GameTest
    public void energyTransmissionPoleNetworkSharesEnergyAndSplitsOnDisconnect(GameTestHelper helper) {
        var level = helper.getLevel();
        EnergyTransmissionPoleNetworkData data = EnergyTransmissionPoleNetworkData.get(level);
        BlockPos first = helper.absolutePos(new BlockPos(1, 2, 1));
        BlockPos second = helper.absolutePos(new BlockPos(2, 2, 1));
        BlockPos third = helper.absolutePos(new BlockPos(3, 2, 1));

        data.connect(first, second);
        var initialNetwork = data.getNetwork(first);
        try (Transaction transaction = Transaction.openOuter()) {
            helper.assertTrue(initialNetwork.insert(900L, transaction) == 900L,
                    "A linked pole network must accept energy into its shared buffer");
            transaction.commit();
        }
        data.connect(second, third);
        helper.assertTrue(data.getNetwork(first) == data.getNetwork(third)
                        && data.getNetwork(first).getAmount() == 900L,
                "Connecting two components must merge their membership and preserve shared energy");

        data.disconnect(second, third);
        var leftNetwork = data.getNetwork(first);
        var rightNetwork = data.getNetwork(third);
        helper.assertTrue(leftNetwork != rightNetwork
                        && leftNetwork.getAmount() == 450L
                        && rightNetwork.getAmount() == 450L,
                "Disconnecting the only bridge must split the topology and divide stored energy evenly");
        helper.succeed();
    }

    @GameTest
    public void energyTransmissionPoleNetworkTransactionsRollback(GameTestHelper helper) {
        var level = helper.getLevel();
        BlockPos polePos = helper.absolutePos(new BlockPos(1, 2, 1));
        var network = EnergyTransmissionPoleNetworkData.get(level).getNetwork(polePos);

        try (Transaction transaction = Transaction.openOuter()) {
            helper.assertTrue(network.insert(1_250L, transaction) == 1_250L,
                    "The network must permit an insert");
        }
        helper.assertTrue(network.getAmount() == 0L,
                "Closing an uncommitted root transaction must restore the shared network buffer");

        try (Transaction transaction = Transaction.openOuter()) {
            helper.assertTrue(network.insert(1_250L, transaction) == 1_250L,
                    "The network must permit a committed insert");
            transaction.commit();
        }
        try (Transaction transaction = Transaction.openOuter()) {
            helper.assertTrue(network.extract(750L, transaction) == 750L,
                    "The network must permit an extraction");
        }
        helper.assertTrue(network.getAmount() == 1_250L,
                "Rolling back extraction must restore the original energy amount");
        helper.succeed();
    }

    @GameTest
    public void energyTransmissionPoleRegistersAndAssemblesTwoCores(GameTestHelper helper) {
        BlockPos polePos = new BlockPos(3, 2, 3);
        helper.setBlock(polePos, OritechFabricContent.ENERGY_TRANSMISSION_POLE_BLOCK);
        var level = helper.getLevel();
        BlockPos absolutePolePos = helper.absolutePos(polePos);
        helper.assertTrue(level.getBlockEntity(absolutePolePos) instanceof EnergyTransmissionPoleBlockEntity,
                "Placing the Energy Transmission Pole must create its registered BlockEntity");

        EnergyTransmissionPoleBlockEntity pole =
                (EnergyTransmissionPoleBlockEntity) level.getBlockEntity(absolutePolePos);
        Direction facing = pole.getFacingForMultiblock();
        for (Vec3i offset : pole.getCorePositions()) {
            BlockPos corePos = absolutePolePos.offset(rotatePoleCorePosition(offset, facing));
            level.setBlockAndUpdate(corePos, OritechFabricContent.MACHINE_CORE_BLOCK.defaultBlockState());
        }

        helper.assertTrue(pole.assembleMultiblock(level),
                "The pole must assemble when both original machine-core positions are valid");
        helper.assertTrue(level.getBlockState(absolutePolePos).getValue(EnergyTransmissionPoleBlock.ASSEMBLED),
                "Successful pole assembly must update the machine_assembled blockstate");

        BlockPos brokenCorePos = pole.getConnectedCores().getFirst();
        helper.assertTrue(level.getBlockState(brokenCorePos).getValue(FabricMachineCoreBlock.USED)
                        && ((FabricMachineCoreBlockEntity) level.getBlockEntity(brokenCorePos))
                        .getControllerPos().equals(absolutePolePos),
                "Assembled pole cores must store their controller link and USED state");

        pole.onCoreBroken(brokenCorePos);
        helper.assertTrue(!level.getBlockState(absolutePolePos).getValue(EnergyTransmissionPoleBlock.ASSEMBLED)
                        && pole.getConnectedCores().isEmpty(),
                "Breaking one pole core must unassemble the pole and release the core list");
        helper.assertTrue(!level.getBlockState(brokenCorePos).getValue(FabricMachineCoreBlock.USED),
                "Core teardown must clear USED on connected pole cores");
        helper.succeed();
    }


    @GameTest
    public void energyTransmissionPoleTargetDesignatorLinksAndUnlinksThroughItemUseOn(GameTestHelper helper) {
        BlockPos firstPos = new BlockPos(1, 2, 1);
        BlockPos secondPos = new BlockPos(4, 2, 1);
        helper.setBlock(firstPos, OritechFabricContent.ENERGY_TRANSMISSION_POLE_BLOCK);
        helper.setBlock(secondPos, OritechFabricContent.ENERGY_TRANSMISSION_POLE_BLOCK);

        var level = helper.getLevel();
        BlockPos absoluteFirst = helper.absolutePos(firstPos);
        BlockPos absoluteSecond = helper.absolutePos(secondPos);
        EnergyTransmissionPoleBlockEntity firstPole =
                helper.getBlockEntity(firstPos, EnergyTransmissionPoleBlockEntity.class);
        EnergyTransmissionPoleBlockEntity secondPole =
                helper.getBlockEntity(secondPos, EnergyTransmissionPoleBlockEntity.class);
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        ItemStack designator = OritechFabricContent.TARGET_DESIGNATOR_ITEM.getDefaultInstance();
        player.setItemInHand(InteractionHand.MAIN_HAND, designator);

        Field minRangeField;
        int originalMinRange;
        try {
            minRangeField = OritechFabricConfig.class.getDeclaredField("energyTransmissionPoleMinRange");
            minRangeField.setAccessible(true);
            originalMinRange = minRangeField.getInt(null);
            minRangeField.setInt(null, 1);
        } catch (ReflectiveOperationException exception) {
            throw new AssertionError("Could not configure the pole link range for the in-world test", exception);
        }

        try {
            helper.assertTrue(firstPole != null && secondPole != null,
                    "Both placed Energy Transmission Poles must create their BlockEntities");

            BlockHitResult firstHit = new BlockHitResult(
                    Vec3.atCenterOf(absoluteFirst), Direction.UP, absoluteFirst, false);
            InteractionResult storeResult = OritechFabricContent.TARGET_DESIGNATOR_ITEM.useOn(
                    new UseOnContext(player, InteractionHand.MAIN_HAND, firstHit));
            GlobalPos storedTarget = designator.get(OritechFabricContent.TARGET_GLOBAL_POSITION);
            helper.assertTrue(storeResult == InteractionResult.SUCCESS
                            && storedTarget != null
                            && storedTarget.dimension().equals(level.dimension())
                            && storedTarget.pos().equals(absoluteFirst),
                    "The first real Target Designator useOn must store the clicked pole as a dimension-aware target");

            BlockHitResult secondHit = new BlockHitResult(
                    Vec3.atCenterOf(absoluteSecond), Direction.UP, absoluteSecond, false);
            InteractionResult linkResult = OritechFabricContent.TARGET_DESIGNATOR_ITEM.useOn(
                    new UseOnContext(player, InteractionHand.MAIN_HAND, secondHit));
            EnergyTransmissionPoleNetworkData data = EnergyTransmissionPoleNetworkData.get(level);
            helper.assertTrue(linkResult == InteractionResult.SUCCESS
                            && designator.get(OritechFabricContent.TARGET_GLOBAL_POSITION) == null
                            && data.isConnected(absoluteFirst, absoluteSecond)
                            && firstPole.getConnections().stream().anyMatch(target -> target.pos().equals(absoluteSecond))
                            && secondPole.getConnections().stream().anyMatch(target -> target.pos().equals(absoluteFirst)),
                    "The second real useOn must create reciprocal pole links and merge their shared network");

            helper.assertTrue(OritechFabricContent.TARGET_DESIGNATOR_ITEM.useOn(
                            new UseOnContext(player, InteractionHand.MAIN_HAND, secondHit))
                            == InteractionResult.SUCCESS,
                    "A fresh first click must select the pole again for unlinking");
            InteractionResult unlinkResult = OritechFabricContent.TARGET_DESIGNATOR_ITEM.useOn(
                    new UseOnContext(player, InteractionHand.MAIN_HAND, firstHit));
            helper.assertTrue(unlinkResult == InteractionResult.SUCCESS
                            && !data.isConnected(absoluteFirst, absoluteSecond)
                            && firstPole.getConnections().stream().noneMatch(target -> target.pos().equals(absoluteSecond))
                            && secondPole.getConnections().stream().noneMatch(target -> target.pos().equals(absoluteFirst)),
                    "Using the designator on the linked pair again must remove both reciprocal links and split the network");
        } finally {
            try {
                minRangeField.setInt(null, originalMinRange);
            } catch (IllegalAccessException exception) {
                throw new AssertionError("Could not restore the configured pole link range", exception);
            }
        }
        helper.succeed();
    }

    @GameTest
    public void energyTransmissionPoleSavedDataPersistsMultipleComponentsAcrossDiskReload(GameTestHelper helper) {
        var level = helper.getLevel();
        EnergyTransmissionPoleNetworkData data = EnergyTransmissionPoleNetworkData.get(level);

        BlockPos first = helper.absolutePos(new BlockPos(80, 2, 80));
        BlockPos second = helper.absolutePos(new BlockPos(81, 2, 80));
        BlockPos third = helper.absolutePos(new BlockPos(85, 2, 80));
        BlockPos fourth = helper.absolutePos(new BlockPos(86, 2, 80));
        data.connect(first, second);
        data.connect(third, fourth);

        try (Transaction transaction = Transaction.openOuter()) {
            helper.assertTrue(data.getNetwork(first).insert(15_000L, transaction) == 15_000L
                            && data.getNetwork(third).insert(23_000L, transaction) == 23_000L,
                    "Both disconnected pole components must accept independent energy before saving");
            transaction.commit();
        }

        SavedDataStorage currentStorage = level.getDataStorage();
        currentStorage.saveAndJoin();

        SavedDataStorage reloadedStorage;
        EnergyTransmissionPoleNetworkData restored;
        try {
            Path dataDirectory = (Path) readPrivateField(currentStorage, "dataFolder");
            com.mojang.datafixers.DataFixer dataFixer =
                    (com.mojang.datafixers.DataFixer) readPrivateField(currentStorage, "fixerUpper");
            HolderLookup.Provider registries =
                    (HolderLookup.Provider) readPrivateField(currentStorage, "registries");
            reloadedStorage = new SavedDataStorage(dataDirectory, dataFixer, registries);
            restored = reloadedStorage.computeIfAbsent(EnergyTransmissionPoleNetworkData.TYPE);
        } catch (ReflectiveOperationException exception) {
            throw new AssertionError("Could not create an independent SavedDataStorage for disk reload", exception);
        }

        try {
            helper.assertTrue(restored.isConnected(first, second)
                            && restored.isConnected(third, fourth)
                            && restored.getNetwork(first) != restored.getNetwork(third),
                    "Disk reload must reconstruct both independent pole network topologies");
            helper.assertTrue(restored.getNetwork(first).getAmount() == 15_000L
                            && restored.getNetwork(third).getAmount() == 23_000L,
                    "Disk reload must restore each network's separate stored energy buffer");
        } finally {
            reloadedStorage.close();
        }
        helper.succeed();
    }

    @GameTest
    public void energyTransmissionPoleTransfersEnergyToAdjacentSidedStorage(GameTestHelper helper) {
        BlockPos polePos = new BlockPos(2, 2, 2);
        helper.setBlock(polePos, OritechFabricContent.ENERGY_TRANSMISSION_POLE_BLOCK);
        EnergyTransmissionPoleBlockEntity pole =
                helper.getBlockEntity(polePos, EnergyTransmissionPoleBlockEntity.class);
        helper.assertTrue(pole != null, "The Energy Transmission Pole must be placed before testing output");

        Direction outputDirection = pole.getFacingForMultiblock().getCounterClockWise();
        BlockPos pumpPos = polePos.relative(outputDirection);
        helper.setBlock(pumpPos, OritechFabricContent.PUMP_BLOCK);
        PumpBlockEntity pump = helper.getBlockEntity(pumpPos, PumpBlockEntity.class);
        helper.assertTrue(pump != null, "The pole's adjacent output target must create a Pump BlockEntity");

        EnergyTransmissionPoleNetworkData.PoleNetwork network = pole.getNetworkStorage();
        try (Transaction transaction = Transaction.openOuter()) {
            helper.assertTrue(network.insert(2_500L, transaction) == 2_500L,
                    "The pole network must accept energy before its output tick");
            transaction.commit();
        }

        EnergyStorage discoveredTarget = EnergyStorage.SIDED.find(
                helper.getLevel(), helper.absolutePos(pumpPos), outputDirection.getOpposite());
        helper.assertTrue(discoveredTarget != null,
                "Team Reborn sided lookup must discover the adjacent Pump through the pole output face");

        pole.serverTick(helper.getLevel());
        helper.assertTrue(pump.getStoredEnergy() == PumpBlockEntity.MAX_ENERGY_RECEIVE_PER_TICK
                        && network.getAmount() == 1_500L,
                "One pole tick must transfer the Pump's accepted 1,000 FE and debit exactly that amount from the shared network");
        helper.succeed();
    }

    @GameTest
    public void energyTransmissionPoleMachineCoreForwardsSidedEnergyStorage(GameTestHelper helper) {
        BlockPos polePos = new BlockPos(3, 2, 3);
        helper.setBlock(polePos, OritechFabricContent.ENERGY_TRANSMISSION_POLE_BLOCK);
        var level = helper.getLevel();
        BlockPos absolutePole = helper.absolutePos(polePos);
        EnergyTransmissionPoleBlockEntity pole =
                (EnergyTransmissionPoleBlockEntity) level.getBlockEntity(absolutePole);
        Direction outputDirection = pole.getFacingForMultiblock().getCounterClockWise();

        for (Vec3i offset : pole.getCorePositions()) {
            BlockPos corePos = absolutePole.offset(rotatePoleCorePosition(offset, pole.getFacingForMultiblock()));
            level.setBlockAndUpdate(corePos, OritechFabricContent.MACHINE_CORE_BLOCK.defaultBlockState());
        }
        helper.assertTrue(pole.assembleMultiblock(level),
                "The pole must assemble its two machine cores before exposing their energy capability");

        BlockPos corePos = pole.getConnectedCores().getFirst();
        EnergyStorage inputSide = EnergyStorage.SIDED.find(level, corePos, Direction.NORTH);
        EnergyStorage outputSide = EnergyStorage.SIDED.find(level, corePos, outputDirection);
        helper.assertTrue(inputSide != null && outputSide != null,
                "The used machine core must expose Team Reborn energy lookup on its sides");

        EnergyTransmissionPoleNetworkData.PoleNetwork network = pole.getNetworkStorage();
        try (Transaction transaction = Transaction.openOuter()) {
            helper.assertTrue(inputSide.insert(640L, transaction) == 640L,
                    "The core's ordinary sides must insert into the pole's shared network");
            transaction.commit();
        }
        helper.assertTrue(inputSide.supportsInsertion()
                        && !outputSide.supportsInsertion()
                        && outputSide.supportsExtraction(),
                "The used machine core must forward the pole's sided input/output storage contracts");

        try (Transaction transaction = Transaction.openOuter()) {
            helper.assertTrue(outputSide.extract(240L, transaction) == 240L,
                    "The core's pole output side must extract from the same shared network");
            transaction.commit();
        }
        helper.assertTrue(network.getAmount() == 400L,
                "Energy inserted and extracted through machine-core sided lookup must update the pole's shared buffer");
        helper.succeed();
    }

    @GameTest
    public void ziplineLeaseProtectsPlayerFromFallAndAntiFlyingChecks(GameTestHelper helper) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        FabricZiplineHandler.clear(player.getUUID());

        player.fallDistance = 8.0F;
        setPrivateIntField(player.connection, "aboveGroundTickCount", 5);
        FabricZiplineHandler.onPlayerTick(player);
        helper.assertTrue(player.fallDistance == 8.0F && readPrivateIntField(player.connection, "aboveGroundTickCount") == 5,
                "A player without a recent zipline packet must not receive fall or anti-flying protection");

        FabricZiplineHandler.receiveKeepAlive(player);
        player.fallDistance = 8.0F;
        setPrivateIntField(player.connection, "aboveGroundTickCount", 5);
        FabricZiplineHandler.onPlayerTick(player);
        helper.assertTrue(FabricZiplineHandler.isZiplining(player),
                "A valid C2S keepalive must activate the server-visible zipline state");
        helper.assertTrue(player.fallDistance == 0.0F && readPrivateIntField(player.connection, "aboveGroundTickCount") == 0,
                "A live zipline lease must reset fall distance and the server anti-flying counter");
        helper.succeed();
    }

    @GameTest(maxTicks = 30)
    public void ziplineLeaseExpiresAfterTwentyTicks(GameTestHelper helper) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        FabricZiplineHandler.clear(player.getUUID());
        FabricZiplineHandler.receiveKeepAlive(player);
        helper.runAfterDelay(21, () -> {
            player.fallDistance = 9.0F;
            setPrivateIntField(player.connection, "aboveGroundTickCount", 4);
            FabricZiplineHandler.onPlayerTick(player);
            helper.assertTrue(!FabricZiplineHandler.isZiplining(player),
                    "The server-visible zipline state must clear as soon as the lease expires");
            helper.assertTrue(player.fallDistance == 9.0F && readPrivateIntField(player.connection, "aboveGroundTickCount") == 4,
                    "A zipline lease must expire after more than twenty ticks without a keepalive packet");
            helper.succeed();
        });
    }

    @GameTest(maxTicks = 30)
    public void ziplineLeaseRemainsActiveAtTwentyTickBoundary(GameTestHelper helper) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        FabricZiplineHandler.clear(player.getUUID());
        FabricZiplineHandler.receiveKeepAlive(player);
        helper.runAfterDelay(20, () -> {
            player.fallDistance = 7.0F;
            setPrivateIntField(player.connection, "aboveGroundTickCount", 2);
            FabricZiplineHandler.onPlayerTick(player);
            helper.assertTrue(FabricZiplineHandler.isZiplining(player),
                    "The client-visible zipline state must remain active through tick twenty");
            helper.assertTrue(player.fallDistance == 0.0F
                            && readPrivateIntField(player.connection, "aboveGroundTickCount") == 0,
                    "The twenty-tick keepalive boundary must remain protected; expiration starts after tick twenty");
            helper.succeed();
        });
    }

    @GameTest
    public void ziplineLeaseCleanupStopsProtectionImmediately(GameTestHelper helper) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        FabricZiplineHandler.clear(player.getUUID());
        FabricZiplineHandler.receiveKeepAlive(player);
        FabricZiplineHandler.clear(player.getUUID());

        helper.assertTrue(!FabricZiplineHandler.isZiplining(player),
                "Disconnect cleanup must clear the server-visible zipline state immediately");
        player.fallDistance = 6.0F;
        setPrivateIntField(player.connection, "aboveGroundTickCount", 3);
        FabricZiplineHandler.onPlayerTick(player);
        helper.assertTrue(player.fallDistance == 6.0F
                        && readPrivateIntField(player.connection, "aboveGroundTickCount") == 3,
                "Clearing a disconnected player's lease must immediately stop fall and anti-flying protection");
        helper.succeed();
    }

    private static int readPrivateIntField(Object instance, String name) {
        try {
            Field field = instance.getClass().getDeclaredField(name);
            field.setAccessible(true);
            return field.getInt(instance);
        } catch (ReflectiveOperationException exception) {
            throw new AssertionError("Could not read test field " + name, exception);
        }
    }


    @GameTest
    public void cableMathPreservesEndpointsSymmetricSagAndPolePairing(GameTestHelper helper) {
        Vec3 shortStart = new Vec3(0.0, 64.0, 0.0);
        Vec3 shortEnd = new Vec3(20.0, 64.0, 0.0);
        Vec3 atStart = FabricCableMath.getAt(shortStart, shortEnd, 0.0F);
        Vec3 atEnd = FabricCableMath.getAt(shortStart, shortEnd, 1.0F);
        Vec3 quarter = FabricCableMath.getAt(shortStart, shortEnd, 0.25F);
        Vec3 midpoint = FabricCableMath.getAt(shortStart, shortEnd, 0.5F);
        Vec3 threeQuarter = FabricCableMath.getAt(shortStart, shortEnd, 0.75F);

        helper.assertTrue(atStart.distanceToSqr(shortStart) < 1.0E-9
                        && atEnd.distanceToSqr(shortEnd) < 1.0E-9,
                "Cable sag must leave both pole attachment endpoints unchanged");
        helper.assertTrue(Math.abs(midpoint.y - 63.0) < 1.0E-9
                        && Math.abs(quarter.y - threeQuarter.y) < 1.0E-9,
                "Cable sag must be symmetric and reach the expected one-block midpoint drop");

        Vec3 longStart = new Vec3(0.0, 64.0, 0.0);
        Vec3 longEnd = new Vec3(200.0, 64.0, 0.0);
        helper.assertTrue(Math.abs(FabricCableMath.getAt(longStart, longEnd, 0.5F).y - 60.0) < 1.0E-9,
                "Cable sag must retain the original four-block maximum for long spans");

        FabricCableMath.CablePair pair = FabricCableMath.createCablePair(
                new BlockPos(0, 64, 0), Direction.WEST,
                new BlockPos(30, 64, 0), Direction.EAST);
        helper.assertTrue(pair.firstStart().distanceToSqr(new Vec3(-0.5, 64.5, 0.5)) < 1.0E-9
                        && pair.firstEnd().distanceToSqr(new Vec3(29.5, 64.5, 0.5)) < 1.0E-9
                        && pair.secondStart().distanceToSqr(new Vec3(1.5, 64.5, 0.5)) < 1.0E-9
                        && pair.secondEnd().distanceToSqr(new Vec3(31.5, 64.5, 0.5)) < 1.0E-9,
                "Cable pairing must cross opposite-facing pole endpoints to keep parallel wires aligned");
        helper.succeed();
    }

    @GameTest
    public void industrialDecorativeBlocksRegisterOriginalShapesAndBlockItems(GameTestHelper helper) {
        var level = helper.getLevel();
        BlockPos lightPos = new BlockPos(1, 1, 1);
        BlockPos hangingLightPos = new BlockPos(2, 1, 1);
        BlockPos buttonPos = new BlockPos(3, 1, 1);
        BlockPos leverPos = new BlockPos(4, 1, 1);

        helper.assertTrue(BuiltInRegistries.BLOCK.getValue(OritechFabric.id("industrial_light"))
                        == OritechFabricContent.INDUSTRIAL_LIGHT_BLOCK
                        && BuiltInRegistries.BLOCK.getValue(OritechFabric.id("industrial_light_hanging"))
                        == OritechFabricContent.INDUSTRIAL_LIGHT_HANGING_BLOCK
                        && BuiltInRegistries.BLOCK.getValue(OritechFabric.id("industrial_button"))
                        == OritechFabricContent.INDUSTRIAL_BUTTON_BLOCK
                        && BuiltInRegistries.BLOCK.getValue(OritechFabric.id("industrial_lever"))
                        == OritechFabricContent.INDUSTRIAL_LEVER_BLOCK,
                "All four industrial decorative blocks must be registered under their original identifiers");

        helper.assertTrue(BuiltInRegistries.ITEM.getValue(OritechFabric.id("industrial_light")) instanceof net.minecraft.world.item.BlockItem lightItem
                        && lightItem.getBlock() == OritechFabricContent.INDUSTRIAL_LIGHT_BLOCK
                        && BuiltInRegistries.ITEM.getValue(OritechFabric.id("industrial_light_hanging")) instanceof net.minecraft.world.item.BlockItem hangingItem
                        && hangingItem.getBlock() == OritechFabricContent.INDUSTRIAL_LIGHT_HANGING_BLOCK
                        && BuiltInRegistries.ITEM.getValue(OritechFabric.id("industrial_button")) instanceof net.minecraft.world.item.BlockItem buttonItem
                        && buttonItem.getBlock() == OritechFabricContent.INDUSTRIAL_BUTTON_BLOCK
                        && BuiltInRegistries.ITEM.getValue(OritechFabric.id("industrial_lever")) instanceof net.minecraft.world.item.BlockItem leverItem
                        && leverItem.getBlock() == OritechFabricContent.INDUSTRIAL_LEVER_BLOCK,
                "Every industrial decorative block must have its matching BlockItem");

        var lightState = OritechFabricContent.INDUSTRIAL_LIGHT_BLOCK.defaultBlockState();
        var hangingLightState = OritechFabricContent.INDUSTRIAL_LIGHT_HANGING_BLOCK.defaultBlockState();
        double lightHeight = lightState
                .getShape(level, lightPos, CollisionContext.empty()).bounds().getYsize();
        double hangingHeight = hangingLightState
                .getShape(level, hangingLightPos, CollisionContext.empty()).bounds().getYsize();
        helper.assertTrue(Math.abs(lightHeight - 2.0 / 16.0) < 1.0E-6
                        && Math.abs(hangingHeight - 12.0 / 16.0) < 1.0E-6,
                "Industrial wall lights must preserve their original two-pixel and twelve-pixel floor thicknesses");

        helper.assertTrue(OritechFabricContent.INDUSTRIAL_BUTTON_BLOCK instanceof net.minecraft.world.level.block.ButtonBlock
                        && !OritechFabricContent.INDUSTRIAL_BUTTON_BLOCK.defaultBlockState()
                                .getShape(level, buttonPos, CollisionContext.empty()).isEmpty()
                        && OritechFabricContent.INDUSTRIAL_LEVER_BLOCK instanceof net.minecraft.world.level.block.LeverBlock
                        && !OritechFabricContent.INDUSTRIAL_LEVER_BLOCK.defaultBlockState()
                                .getShape(level, leverPos, CollisionContext.empty()).isEmpty(),
                "Industrial button and lever must retain vanilla redstone behavior with non-empty custom geometry");

        helper.assertTrue(OritechFabricContent.INDUSTRIAL_BUTTON_BLOCK.defaultBlockState()
                        .getValue(BlockStateProperties.POWERED) == false
                        && OritechFabricContent.INDUSTRIAL_LEVER_BLOCK.defaultBlockState()
                        .getValue(BlockStateProperties.POWERED) == false,
                "Industrial redstone controls must start unpowered");
        helper.succeed();
    }

    @GameTest
    public void bigSolarPanelPlacesAndAssemblesAllCoresAndTearsDownOnCoreBreak(GameTestHelper helper) {
        var level = helper.getLevel();
        BlockPos panelPos = new BlockPos(3, 2, 3);
        helper.setBlock(panelPos, OritechFabricContent.BIG_SOLAR_PANEL_BLOCK);
        BlockPos absolutePanelPos = helper.absolutePos(panelPos);
        BigSolarPanelBlockEntity panel = (BigSolarPanelBlockEntity) level.getBlockEntity(absolutePanelPos);
        helper.assertTrue(panel != null,
                "Placing the Big Solar Panel must create its registered BlockEntity");

        // makeMockServerPlayerInLevel() is always creative in this Minecraft version.
        // makeMockPlayer(GameType) exposes the requested mode through Player.gameMode().
        var player = helper.makeMockPlayer(net.minecraft.world.level.GameType.SURVIVAL);
        helper.assertTrue(!player.isCreative(),
                "The solar-panel test player must have survival inventory semantics");

        ItemStack cores = new ItemStack(OritechFabricContent.MACHINE_CORE_ITEM,
                BigSolarPanelBlockEntity.CORE_POSITIONS.size());
        player.setItemInHand(InteractionHand.MAIN_HAND, cores);
        for (int index = 0; index < BigSolarPanelBlockEntity.CORE_POSITIONS.size(); index++) {
            helper.assertTrue(panel.placeNextCore(level, player.getItemInHand(InteractionHand.MAIN_HAND), player),
                    "Every requested machine core must be placeable at the next original solar-panel offset");
        }
        helper.assertTrue(cores.isEmpty() && player.getItemInHand(InteractionHand.MAIN_HAND).isEmpty(),
                "Placing the full solar multiblock must consume exactly fifteen machine cores from the held stack");

        helper.assertTrue(panel.assembleMultiblock(level),
                "The Big Solar Panel must assemble when all fifteen original core positions are valid");
        helper.assertTrue(level.getBlockState(absolutePanelPos).getValue(BigSolarPanelBlock.ASSEMBLED)
                        && panel.getConnectedCores().size() == BigSolarPanelBlockEntity.CORE_POSITIONS.size(),
                "Successful solar-panel assembly must mark its controller and retain all fifteen cores");

        for (BlockPos corePos : panel.getConnectedCores()) {
            helper.assertTrue(level.getBlockState(corePos).getValue(FabricMachineCoreBlock.USED)
                            && level.getBlockEntity(corePos) instanceof FabricMachineCoreBlockEntity core
                            && core.getControllerPos().equals(absolutePanelPos),
                    "Every solar-panel core must store the controller position and USED state");
        }

        BlockPos brokenCorePos = panel.getConnectedCores().getFirst();
        BlockState brokenCoreState = level.getBlockState(brokenCorePos);
        OritechFabricContent.MACHINE_CORE_BLOCK.playerWillDestroy(
                level, brokenCorePos, brokenCoreState, player);
        level.setBlockAndUpdate(brokenCorePos, Blocks.AIR.defaultBlockState());

        helper.assertTrue(!level.getBlockState(absolutePanelPos).getValue(BigSolarPanelBlock.ASSEMBLED)
                        && panel.getConnectedCores().isEmpty() && !panel.isWorking(),
                "Breaking any used solar-panel core must unassemble the controller and clear its core list");
        for (Vec3i offset : BigSolarPanelBlockEntity.CORE_POSITIONS) {
            BlockPos corePos = absolutePanelPos.offset(offset);
            if (corePos.equals(brokenCorePos)) continue;
            helper.assertTrue(level.getBlockEntity(corePos) instanceof FabricMachineCoreBlockEntity core
                            && !level.getBlockState(corePos).getValue(FabricMachineCoreBlock.USED)
                            && core.getControllerPos().equals(corePos),
                    "Solar-panel teardown must release every remaining core and clear its controller link");
        }
        helper.succeed();
    }

    @GameTest
    public void bigSolarPanelRejectsIncompleteMultiblockWithoutPartialCoreMutation(GameTestHelper helper) {
        var level = helper.getLevel();
        BlockPos panelPos = new BlockPos(3, 2, 3);
        helper.setBlock(panelPos, OritechFabricContent.BIG_SOLAR_PANEL_BLOCK);
        BlockPos absolutePanelPos = helper.absolutePos(panelPos);
        BigSolarPanelBlockEntity panel = (BigSolarPanelBlockEntity) level.getBlockEntity(absolutePanelPos);
        helper.assertTrue(panel != null,
                "Placing the Big Solar Panel must create its registered BlockEntity");

        List<Vec3i> expectedCores = BigSolarPanelBlockEntity.CORE_POSITIONS;
        for (int index = 0; index < expectedCores.size() - 1; index++) {
            level.setBlockAndUpdate(absolutePanelPos.offset(expectedCores.get(index)),
                    OritechFabricContent.MACHINE_CORE_BLOCK.defaultBlockState());
        }

        helper.assertTrue(!panel.assembleMultiblock(level),
                "The solar panel must reject assembly when even one required machine core is missing");
        helper.assertTrue(!level.getBlockState(absolutePanelPos).getValue(BigSolarPanelBlock.ASSEMBLED)
                        && panel.getConnectedCores().isEmpty(),
                "An incomplete solar assembly must leave the controller unassembled with no partial core list");

        for (int index = 0; index < expectedCores.size() - 1; index++) {
            BlockPos corePos = absolutePanelPos.offset(expectedCores.get(index));
            helper.assertTrue(!level.getBlockState(corePos).getValue(FabricMachineCoreBlock.USED)
                            && level.getBlockEntity(corePos) instanceof FabricMachineCoreBlockEntity core
                            && core.getControllerPos().equals(corePos),
                    "Rejecting an incomplete solar assembly must not mutate any core state or controller link");
        }
        helper.succeed();
    }

    private static InteractionResult invokeSmartSplitterUseWithoutItem(
            BlockState state,
            Level level,
            BlockPos pos,
            ServerPlayer player,
            BlockHitResult hit) {
        try {
            Method method = SmartSplitterBlock.class.getDeclaredMethod(
                    "useWithoutItem", BlockState.class, Level.class, BlockPos.class, Player.class, BlockHitResult.class);
            method.setAccessible(true);
            return (InteractionResult) method.invoke(
                    OritechFabricContent.SMART_SPLITTER_BLOCK, state, level, pos, player, hit);
        } catch (ReflectiveOperationException exception) {
            throw new AssertionError("Could not invoke the registered Smart Splitter block interaction", exception);
        }
    }

    private static void setPrivateIntField(Object instance, String name, int value) {
        try {
            Field field = instance.getClass().getDeclaredField(name);
            field.setAccessible(true);
            field.setInt(instance, value);
        } catch (ReflectiveOperationException exception) {
            throw new AssertionError("Could not set test field " + name, exception);
        }
    }

    private static Object readPrivateField(Object instance, String name) throws ReflectiveOperationException {
        Field field = instance.getClass().getDeclaredField(name);
        field.setAccessible(true);
        return field.get(instance);
    }

    private static Vec3i rotatePoleCorePosition(Vec3i relative, Direction facing) {
        return switch (facing) {
            case NORTH -> new BlockPos(relative.getZ(), relative.getY(), relative.getX());
            case WEST -> new BlockPos(relative.getX(), relative.getY(), -relative.getZ());
            case SOUTH -> new BlockPos(-relative.getZ(), relative.getY(), -relative.getX());
            case EAST -> new BlockPos(-relative.getX(), relative.getY(), relative.getZ());
            default -> relative;
        };
    }

    private static Item item(String path) {
        Item registered = BuiltInRegistries.ITEM.getValue(OritechFabric.id(path));
        if (registered == Items.AIR) {
            throw new AssertionError("Required original crafting ingredient is not registered: " + path);
        }
        return registered;
    }

    private record PaintRecipeCase(String name, Item base, Item dye, Item output) {
    }

    @Override
    public void invokeTestMethod(GameTestHelper context, Method method) throws ReflectiveOperationException {
        context.setBlock(0, 0, 0, net.minecraft.world.level.block.Blocks.AIR);
        method.invoke(this, context);
    }
}
