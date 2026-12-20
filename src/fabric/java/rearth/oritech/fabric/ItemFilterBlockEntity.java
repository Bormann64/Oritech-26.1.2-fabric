package rearth.oritech.fabric;

import net.fabricmc.fabric.api.menu.v1.ExtendedMenuProvider;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import java.util.HashMap;
import java.util.Map;

public final class ItemFilterBlockEntity extends BlockEntity implements ExtendedMenuProvider<ItemFilterMenu.OpenData> {
    public static final int FILTER_SIZE = 12;

    private FilterData filterSettings = new FilterData(false, true, false, Map.of());
    private final ItemFilterStorage itemStorage = new ItemFilterStorage(this);

    public ItemFilterBlockEntity(BlockPos pos, BlockState state) {
        super(OritechFabricContent.ITEM_FILTER_TYPE, pos, state);
    }

    public FilterData getFilterSettings() {
        return filterSettings;
    }

    public void setFilterSettings(FilterData settings) {
        Map<Integer, ItemStack> items = new HashMap<>();
        settings.items().forEach((slot, stack) -> {
            if (slot >= 0 && slot < FILTER_SIZE && stack != null && !stack.isEmpty()) {
                items.put(slot, stack.copyWithCount(1));
            }
        });
        filterSettings = new FilterData(
                settings.useNbt(), settings.useWhitelist(), settings.useComponents(), Map.copyOf(items));
        setChanged();
    }

    public ItemFilterStorage getItemStorage() {
        return itemStorage;
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("block.oritech.item_filter");
    }

    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player player) {
        return new ItemFilterMenu(containerId, inventory, this);
    }

    @Override
    public ItemFilterMenu.OpenData getScreenOpeningData(ServerPlayer player) {
        return new ItemFilterMenu.OpenData(worldPosition, filterSettings);
    }

    @Override
    public boolean stillValid(Player player) {
        return Container.stillValidBlockEntity(this, player);
    }

    /**
     * Resolves the inventory immediately in front of the filter. The filter is
     * a proxy, not an inventory of its own, and intentionally exposes no slots
     * while its target is unavailable.
     */
    public Storage<ItemVariant> getBackingStorage() {
        if (level == null || level.isClientSide()) return null;
        Direction facing = getBlockState().getValue(BlockStateProperties.FACING);
        BlockPos targetPos = worldPosition.relative(facing);
        return ItemStorage.SIDED.find(level, targetPos, facing.getOpposite());
    }

    boolean allowsInsertion(ItemVariant resource) {
        if (resource.isBlank()) return false;
        ItemStack incoming = resource.toStack(1);
        boolean matchesFilterItems = false;

        for (ItemStack filterItem : filterSettings.items().values()) {
            if (filterItem.isEmpty() || !incoming.is(filterItem.getItem())) continue;

            if (filterSettings.useComponents()
                    && !incoming.getComponentsPatch().equals(filterItem.getComponentsPatch())) {
                // Preserve the original Oritech matching order and first
                // same-item mismatch behavior.
                break;
            }

            if (filterSettings.useNbt()) {
                boolean incomingHasData = incoming.has(DataComponents.CUSTOM_DATA);
                boolean filterHasData = filterItem.has(DataComponents.CUSTOM_DATA);
                if (incomingHasData && filterHasData) {
                    if (incoming.get(DataComponents.CUSTOM_DATA)
                            .equals(filterItem.get(DataComponents.CUSTOM_DATA))) {
                        matchesFilterItems = true;
                        break;
                    }
                } else if (!incomingHasData && !filterHasData) {
                    matchesFilterItems = true;
                    break;
                }
            } else {
                matchesFilterItems = true;
                break;
            }
        }

        return filterSettings.useWhitelist() ? matchesFilterItems : !matchesFilterItems;
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putBoolean("whitelist", filterSettings.useWhitelist());
        output.putBoolean("useNbt", filterSettings.useNbt());
        output.putBoolean("useComponents", filterSettings.useComponents());

        var filterItems = output.childrenList("filterItems");
        filterSettings.items().forEach((slot, stack) -> {
            var entry = filterItems.addChild();
            entry.putInt("slot", slot);
            entry.store("stack", ItemStack.OPTIONAL_CODEC, stack);
        });
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        boolean whitelist = input.getBooleanOr("whitelist", true);
        boolean useNbt = input.getBooleanOr("useNbt", false);
        boolean useComponents = input.getBooleanOr("useComponents", false);

        Map<Integer, ItemStack> items = new HashMap<>();
        for (var entry : input.childrenListOrEmpty("filterItems")) {
            int slot = entry.getIntOr("slot", items.size());
            ItemStack stack = entry.read("stack", ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY);
            if (!stack.isEmpty() && slot >= 0 && slot < FILTER_SIZE) {
                items.put(slot, stack.copyWithCount(1));
            }
        }
        filterSettings = new FilterData(useNbt, whitelist, useComponents, Map.copyOf(items));
    }

    public record FilterData(
            boolean useNbt, boolean useWhitelist, boolean useComponents, Map<Integer, ItemStack> items) {
        public static final StreamCodec<RegistryFriendlyByteBuf, FilterData> STREAM_CODEC =
                StreamCodec.composite(
                        ByteBufCodecs.BOOL, FilterData::useNbt,
                        ByteBufCodecs.BOOL, FilterData::useWhitelist,
                        ByteBufCodecs.BOOL, FilterData::useComponents,
                        ByteBufCodecs.map(HashMap::new, ByteBufCodecs.INT, ItemStack.STREAM_CODEC),
                        FilterData::items,
                        FilterData::new);

        public FilterData {
            items = Map.copyOf(items);
        }
    }
}
