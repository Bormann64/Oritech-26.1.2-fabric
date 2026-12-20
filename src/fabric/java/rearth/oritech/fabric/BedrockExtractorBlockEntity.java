package rearth.oritech.fabric;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import java.util.ArrayList;
import java.util.List;

public final class BedrockExtractorBlockEntity extends FabricPoweredBlockEntity {
    public static final long CAPACITY = 20_000L;
    public static final int ENERGY_PER_STEP = 1_024;
    public static final int STEPS_PER_ORE = 20;
    private static final int TARGET_SCAN_INTERVAL = 60;
    private static final TagKey<net.minecraft.world.level.block.Block> RESOURCE_NODES =
            TagKey.create(Registries.BLOCK, OritechFabric.id("resource_nodes"));

    private final SimpleContainer inventory = new SimpleContainer(1) {
        @Override
        public boolean canPlaceItem(int slot, ItemStack stack) {
            return false;
        }

        @Override
        public void setChanged() {
            BedrockExtractorBlockEntity.this.setChanged();
        }
    };
    private final List<Item> targetOutputs = new ArrayList<>();
    private int progress;
    private long lastScanTick = Long.MIN_VALUE;

    public BedrockExtractorBlockEntity(BlockPos pos, BlockState state) {
        super(OritechFabricContent.BEDROCK_EXTRACTOR_TYPE, pos, state, CAPACITY);
    }

    @Override
    protected long getMaxEnergyInsertion() {
        return CAPACITY;
    }

    @Override
    public long receiveEnergy(long maxReceive) {
        return super.receiveEnergy(Math.min(maxReceive, CAPACITY));
    }

    public SimpleContainer getAutomationInventory() {
        return inventory;
    }

    public int getProgress() {
        return progress;
    }

    public int getRequiredProgress() {
        return STEPS_PER_ORE;
    }

    public int getTargetCount() {
        return targetOutputs.size();
    }

    public boolean extractOutput(Player player) {
        ItemStack stack = inventory.removeItemNoUpdate(0);
        if (stack.isEmpty()) return false;
        if (!player.getInventory().add(stack)) player.drop(stack, false);
        inventory.setChanged();
        return true;
    }

    public void serverTick(ServerLevel level) {
        if (targetOutputs.isEmpty() || lastScanTick == Long.MIN_VALUE
                || level.getGameTime() - lastScanTick >= TARGET_SCAN_INTERVAL) {
            scanResourceNodes(level);
        }

        ItemStack output = inventory.getItem(0);
        List<Item> compatibleTargets = targetOutputs.stream()
                .filter(candidate -> output.isEmpty()
                        || output.getItem() == candidate
                        && output.getCount() < output.getMaxStackSize())
                .toList();
        if (compatibleTargets.isEmpty() || storedEnergy < ENERGY_PER_STEP) {
            setWorking(false);
            return;
        }

        storedEnergy -= ENERGY_PER_STEP;
        progress++;
        setWorking(true);
        setChanged();

        if (progress >= STEPS_PER_ORE) {
            Item selected = compatibleTargets.get(level.getRandom().nextInt(compatibleTargets.size()));
            ItemStack produced = new ItemStack(selected);
            if (output.isEmpty()) {
                inventory.setItem(0, produced);
            } else {
                output.grow(1);
            }
            progress = 0;
            setChanged();
        }
    }

    private boolean canAcceptOutput(ItemStack current) {
        return current.isEmpty() || current.getCount() < current.getMaxStackSize();
    }

    private void scanResourceNodes(ServerLevel level) {
        targetOutputs.clear();
        lastScanTick = level.getGameTime();

        // The vanilla-Fabric port uses a one-block controller rather than
        // Oritech's original assembled 3x3 bedrock multiblock. Search the
        // surrounding 3x3 columns immediately below the controller.
        BlockPos center = worldPosition.below();
        for (int x = -1; x <= 1; x++) {
            for (int z = -1; z <= 1; z++) {
                for (int y = 0; y >= -2; y--) {
                    BlockPos target = center.offset(x, y, z);
                    BlockState state = level.getBlockState(target);
                    if (state.is(RESOURCE_NODES)) {
                        Item output = outputForNode(state.getBlock());
                        if (output != null && output != net.minecraft.world.item.Items.AIR) {
                            targetOutputs.add(output);
                        }
                        break;
                    }
                    if (!state.isAir()) break;
                }
            }
        }
    }

    private static Item outputForNode(net.minecraft.world.level.block.Block block) {
        String path = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(block).getPath();
        return switch (path) {
            case "iron_resource_node" -> net.minecraft.world.item.Items.RAW_IRON;
            case "copper_resource_node" -> net.minecraft.world.item.Items.RAW_COPPER;
            case "nickel_resource_node" -> item("raw_nickel");
            case "coal_resource_node" -> net.minecraft.world.item.Items.COAL;
            case "gold_resource_node" -> net.minecraft.world.item.Items.RAW_GOLD;
            case "emerald_resource_node" -> net.minecraft.world.item.Items.EMERALD;
            case "diamond_resource_node" -> net.minecraft.world.item.Items.DIAMOND;
            case "resource_node_lapis" -> net.minecraft.world.item.Items.LAPIS_LAZULI;
            case "redstone_resource_node" -> net.minecraft.world.item.Items.REDSTONE;
            case "platinum_resource_node" -> item("raw_platinum");
            case "uranium_resource_node" -> item("raw_uranium");
            default -> net.minecraft.world.item.Items.AIR;
        };
    }

    private static Item item(String path) {
        return net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(OritechFabric.id(path));
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.store("Output", ItemStack.OPTIONAL_CODEC, inventory.getItem(0));
        output.putInt("Progress", progress);
        output.putLong("LastScanTick", lastScanTick);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        inventory.setItem(0, input.read("Output", ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY));
        progress = Math.max(0, Math.min(STEPS_PER_ORE - 1, input.getIntOr("Progress", 0)));
        lastScanTick = input.getLongOr("LastScanTick", Long.MIN_VALUE);
    }

    @Override
    public void registerControllers(com.geckolib.animatable.manager.AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new com.geckolib.animation.AnimationController<BedrockExtractorBlockEntity>(
                "machine", 0,
                state -> state.setAndContinue(isWorking()
                        ? com.geckolib.animation.RawAnimation.begin().thenLoop("working")
                        : com.geckolib.animation.RawAnimation.begin().thenLoop("idle"))));
    }
}
