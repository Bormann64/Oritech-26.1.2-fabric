package rearth.oritech.fabric;

import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import java.util.HashMap;
import java.util.Map;

/** Server-authoritative menu for the Item Filter's twelve ghost slots and options. */
public final class ItemFilterMenu extends AbstractContainerMenu {
    public static final int FILTER_SIZE = ItemFilterBlockEntity.FILTER_SIZE;
    private static final int FILTER_START = 0;
    private static final int FILTER_END = FILTER_START + FILTER_SIZE;
    private static final int PLAYER_START = FILTER_END;
    private static final int PLAYER_END = PLAYER_START + Inventory.INVENTORY_SIZE;

    private final BlockPos blockPos;
    private final ItemFilterBlockEntity blockEntity;
    private final SimpleContainer filterSlots = new SimpleContainer(FILTER_SIZE);
    private boolean useNbt;
    private boolean useWhitelist;
    private boolean useComponents;

    public ItemFilterMenu(int containerId, Inventory inventory, OpenData data) {
        this(containerId, inventory, data, null);
    }

    public ItemFilterMenu(int containerId, Inventory inventory, ItemFilterBlockEntity blockEntity) {
        this(containerId, inventory,
                new OpenData(blockEntity.getBlockPos(), blockEntity.getFilterSettings()), blockEntity);
    }

    private ItemFilterMenu(int containerId, Inventory inventory, OpenData data, ItemFilterBlockEntity blockEntity) {
        super(OritechFabricMenus.ITEM_FILTER, containerId);
        this.blockPos = data.pos();
        this.blockEntity = blockEntity;
        this.useNbt = data.settings().useNbt();
        this.useWhitelist = data.settings().useWhitelist();
        this.useComponents = data.settings().useComponents();

        data.settings().items().forEach((slot, stack) -> {
            if (slot >= 0 && slot < FILTER_SIZE && stack != null && !stack.isEmpty()) {
                filterSlots.setItem(slot, stack.copyWithCount(1));
            }
        });

        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 4; column++) {
                int filterSlot = row * 4 + column;
                addSlot(new Slot(filterSlots, filterSlot, 5 + column * 20, 18 + row * 20) {
                    @Override
                    public boolean mayPlace(ItemStack stack) {
                        return false;
                    }

                    @Override
                    public boolean mayPickup(Player player) {
                        return false;
                    }
                });
            }
        }

        addDataSlot(new DataSlot() {
            @Override public int get() { return useNbt ? 1 : 0; }
            @Override public void set(int value) { useNbt = value != 0; }
        });
        addDataSlot(new DataSlot() {
            @Override public int get() { return useWhitelist ? 1 : 0; }
            @Override public void set(int value) { useWhitelist = value != 0; }
        });
        addDataSlot(new DataSlot() {
            @Override public int get() { return useComponents ? 1 : 0; }
            @Override public void set(int value) { useComponents = value != 0; }
        });

        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 9; column++) {
                addSlot(new Slot(inventory, column + row * 9 + 9,
                        8 + column * 18, 84 + row * 18));
            }
        }
        for (int column = 0; column < 9; column++) {
            addSlot(new Slot(inventory, column, 8 + column * 18, 142));
        }
    }

    @Override
    public boolean clickMenuButton(Player player, int buttonId) {
        if (!stillValid(player)) return false;
        switch (buttonId) {
            case 0 -> useWhitelist = !useWhitelist;
            case 1 -> useNbt = !useNbt;
            case 2 -> {
                useComponents = !useComponents;
                if (useComponents) useNbt = true;
            }
            default -> { return false; }
        }
        syncSettingsToBlockEntity();
        return true;
    }

    @Override
    public void clicked(int slotId, int button, ContainerInput containerInput, Player player) {
        if (blockEntity != null && !stillValid(player)) return;
        if (slotId >= FILTER_START && slotId < FILTER_END) {
            if (containerInput == ContainerInput.PICKUP) {
                ItemStack carried = getCarried();
                filterSlots.setItem(slotId,
                        carried.isEmpty() ? ItemStack.EMPTY : carried.copyWithCount(1));
                syncSettingsToBlockEntity();
            }
            return;
        }
        super.clicked(slotId, button, containerInput, player);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int slotIndex) {
        if ((blockEntity != null && !stillValid(player))
                || slotIndex < PLAYER_START || slotIndex >= PLAYER_END) return ItemStack.EMPTY;
        int inventoryIndex = (slotIndex - PLAYER_START + 9) % Inventory.INVENTORY_SIZE;
        ItemStack source = player.getInventory().getItem(inventoryIndex);
        if (source.isEmpty()) return ItemStack.EMPTY;

        ItemStack displayStack = source.copyWithCount(1);
        for (int i = 0; i < FILTER_SIZE; i++) {
            ItemStack current = filterSlots.getItem(i);
            if (!current.isEmpty() && current.is(displayStack.getItem())) return ItemStack.EMPTY;
        }
        for (int i = 0; i < FILTER_SIZE; i++) {
            if (filterSlots.getItem(i).isEmpty()) {
                filterSlots.setItem(i, displayStack);
                syncSettingsToBlockEntity();
                break;
            }
        }
        return ItemStack.EMPTY;
    }

    @Override
    public boolean stillValid(Player player) {
        return blockEntity == null || Container.stillValidBlockEntity(blockEntity, player);
    }

    private void syncSettingsToBlockEntity() {
        if (blockEntity == null) return;
        Map<Integer, ItemStack> items = new HashMap<>();
        for (int i = 0; i < FILTER_SIZE; i++) {
            ItemStack stack = filterSlots.getItem(i);
            if (!stack.isEmpty()) items.put(i, stack.copyWithCount(1));
        }
        blockEntity.setFilterSettings(new ItemFilterBlockEntity.FilterData(
                useNbt, useWhitelist, useComponents, items));
    }

    public ItemStack getFilterSlot(int slot) { return filterSlots.getItem(slot); }
    public boolean useNbt() { return useNbt; }
    public boolean useWhitelist() { return useWhitelist; }
    public boolean useComponents() { return useComponents; }
    public BlockPos blockPos() { return blockPos; }

    public record OpenData(BlockPos pos, ItemFilterBlockEntity.FilterData settings) {
        public static final StreamCodec<RegistryFriendlyByteBuf, OpenData> STREAM_CODEC =
                StreamCodec.composite(
                        BlockPos.STREAM_CODEC, OpenData::pos,
                        ItemFilterBlockEntity.FilterData.STREAM_CODEC, OpenData::settings,
                        OpenData::new);
    }
}
