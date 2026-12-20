package rearth.oritech.fabric;

import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public final class TreeCutterBlockEntity extends FabricPoweredBlockEntity {
    public static final long CAPACITY = 50_000L;
    public static final long MAX_INSERTION_PER_TICK = 4_000L;
    private static final int LOG_COST = 100;
    private static final int LEAF_COST = 10;
    private static final int MAX_BLOCKS_PER_TICK = 6;
    private static final int MAX_TREE_SCAN = 8_000;

    private final SimpleContainer inventory = new SimpleContainer(6) {
        @Override
        public boolean canPlaceItem(int slot, ItemStack stack) {
            return false;
        }

        @Override
        public void setChanged() {
            TreeCutterBlockEntity.this.setChanged();
        }
    };
    private final Deque<BlockPos> pendingBlocks = new ArrayDeque<>();
    private long lastWorkedAt;

    private static final RawAnimation TREE_IDLE = RawAnimation.begin().thenLoop("idle");
    private static final RawAnimation TREE_WORKING = RawAnimation.begin().thenLoop("working");

    public TreeCutterBlockEntity(BlockPos pos, BlockState state) {
        super(OritechFabricContent.TREE_CUTTER_TYPE, pos, state, CAPACITY);
    }

    @Override
    protected long getMaxEnergyInsertion() {
        return MAX_INSERTION_PER_TICK;
    }

    @Override
    public long receiveEnergy(long maxReceive) {
        return super.receiveEnergy(Math.min(maxReceive, MAX_INSERTION_PER_TICK));
    }

    public SimpleContainer getAutomationInventory() {
        return inventory;
    }

    public boolean extractOutputs(Player player) {
        boolean moved = false;
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            ItemStack stack = inventory.removeItemNoUpdate(slot);
            if (stack.isEmpty()) continue;
            if (!player.getInventory().add(stack)) player.drop(stack, false);
            moved = true;
        }
        if (moved) inventory.setChanged();
        return moved;
    }

    public void serverTick(ServerLevel level) {
        if (storedEnergy >= LOG_COST) {
            if (pendingBlocks.isEmpty() && level.getGameTime() % 20 == 0) {
                findTarget(level);
            }

            for (int i = 0; i < MAX_BLOCKS_PER_TICK && !pendingBlocks.isEmpty(); i++) {
                BlockPos candidate = pendingBlocks.peekLast();
                BlockState candidateState = level.getBlockState(candidate);
                boolean isLog = candidateState.is(OritechFabricContent.CUTTER_LOGS_TAG);
                int energyCost = isLog ? LOG_COST : LEAF_COST;
                if (energyCost > storedEnergy) break;

                int result = breakTreeBlock(level, candidateState, candidate);
                if (result < 0) break; // output inventory is full
                pendingBlocks.pollLast();
                if (result == 0) continue; // stale candidate

                storedEnergy -= energyCost;
                lastWorkedAt = level.getGameTime();
                setChanged();

                if (isLog) break; // original machine cuts one log per tick
            }
        }

        setWorking(level.getGameTime() - lastWorkedAt < 20);
    }

    /**
     * @return -1 if output is full, 0 if stale/invalid, 1 if harvested.
     */
    private int breakTreeBlock(ServerLevel level, BlockState state, BlockPos pos) {
        if (!state.is(OritechFabricContent.CUTTER_LOGS_TAG)
                && !state.is(OritechFabricContent.CUTTER_LEAVES_TAG)) return 0;

        List<ItemStack> drops = Block.getDrops(state, level, pos, null);
        if (!canFitAll(drops)) return -1;

        level.levelEvent(2001, pos, Block.getId(state));
        level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());

        for (ItemStack stack : drops) {
            if (stack.isEmpty()) continue;
            ItemStack remainder = inventory.addItem(stack.copy());
            if (!remainder.isEmpty()) {
                // Keep any unexpected remainder rather than silently deleting it.
                net.minecraft.world.entity.item.ItemEntity itemEntity =
                        new net.minecraft.world.entity.item.ItemEntity(level,
                                pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, remainder);
                level.addFreshEntity(itemEntity);
            }
        }
        inventory.setChanged();
        return 1;
    }

    private boolean canFitAll(List<ItemStack> drops) {
        SimpleContainer simulated = new SimpleContainer(inventory.getContainerSize());
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            simulated.setItem(slot, inventory.getItem(slot).copy());
        }
        for (ItemStack drop : drops) {
            if (drop.isEmpty()) continue;
            if (!simulated.addItem(drop.copy()).isEmpty()) return false;
        }
        return true;
    }

    private void findTarget(ServerLevel level) {
        Direction facing = getBlockState().getValue(BlockStateProperties.HORIZONTAL_FACING);
        BlockPos front = worldPosition.relative(facing);
        pendingBlocks.addAll(getTreeBlocks(front, level));
    }

    private static Deque<BlockPos> getTreeBlocks(BlockPos start, ServerLevel level) {
        if (!level.getBlockState(start).is(OritechFabricContent.CUTTER_LOGS_TAG)) {
            return new ArrayDeque<>();
        }

        Set<BlockPos> checked = new HashSet<>();
        Set<BlockPos> logs = new HashSet<>();
        Deque<BlockPos> ordered = new ArrayDeque<>();
        Deque<BlockPos> pending = new ArrayDeque<>();

        checked.add(start);
        logs.add(start);
        ordered.add(start);
        pending.addAll(neighbors(start));

        while (!pending.isEmpty() && checked.size() < MAX_TREE_SCAN) {
            BlockPos candidate = pending.pollFirst();
            if (candidate.getY() < start.getY() || !checked.add(candidate)) continue;

            BlockState state = level.getBlockState(candidate);
            boolean isLog = state.is(OritechFabricContent.CUTTER_LOGS_TAG);
            boolean isLeaf = state.is(OritechFabricContent.CUTTER_LEAVES_TAG)
                    && !state.getOptionalValue(BlockStateProperties.PERSISTENT).orElse(false);
            if (!isLog && !isLeaf) continue;

            int range = isLog ? 3 : state.getOptionalValue(BlockStateProperties.DISTANCE).orElse(4) + 2;
            if (!nearLog(candidate, logs, range)) continue;

            if (isLog) logs.add(candidate);
            ordered.add(candidate);
            pending.addAll(neighbors(candidate));
        }

        // Do not destroy lone trunks or supports with no canopy.
        if (logs.size() == ordered.size()) return new ArrayDeque<>();
        return ordered;
    }

    private static boolean nearLog(BlockPos pos, Set<BlockPos> logs, int range) {
        for (BlockPos log : logs) {
            if (log.distManhattan(pos) <= range) return true;
        }
        return false;
    }

    private static List<BlockPos> neighbors(BlockPos origin) {
        List<BlockPos> result = new ArrayList<>();
        for (BlockPos pos : BlockPos.withinManhattan(origin, 1, 1, 1)) {
            if (!pos.equals(origin)) result.add(pos.immutable());
        }
        return result;
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            output.store("Slot" + i, ItemStack.OPTIONAL_CODEC, inventory.getItem(i));
        }
        output.putLong("LastWorkedAt", lastWorkedAt);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            inventory.setItem(i, input.read("Slot" + i, ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY));
        }
        lastWorkedAt = Math.max(0, input.getLongOr("LastWorkedAt", 0L));
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<TreeCutterBlockEntity>(
                "machine", 0,
                state -> state.setAndContinue(isWorking() ? TREE_WORKING : TREE_IDLE)));
    }
}
