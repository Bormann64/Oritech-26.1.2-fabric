package rearth.oritech.fabric;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;

/** Screen for the Item Filter's twelve ghost slots and three matching options. */
public final class ItemFilterScreen extends AbstractContainerScreen<ItemFilterMenu> {
    private static final Identifier BACKGROUND = OritechFabric.id("textures/gui/modular/gui_base.png");
    private static final Identifier ITEM_SLOT = OritechFabric.id("textures/gui/modular/itemslot.png");
    private Button whitelistButton;
    private Button nbtButton;
    private Button componentsButton;

    public ItemFilterScreen(ItemFilterMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, 176, 166);
    }

    @Override
    protected void init() {
        super.init();
        whitelistButton = addRenderableWidget(Button.builder(Component.empty(), button ->
                        minecraft.gameMode.handleInventoryButtonClick(menu.containerId, 0))
                .bounds(leftPos + 83, topPos + 18, 84, 18).build());
        nbtButton = addRenderableWidget(Button.builder(Component.empty(), button ->
                        minecraft.gameMode.handleInventoryButtonClick(menu.containerId, 1))
                .bounds(leftPos + 83, topPos + 38, 84, 18).build());
        componentsButton = addRenderableWidget(Button.builder(Component.empty(), button ->
                        minecraft.gameMode.handleInventoryButtonClick(menu.containerId, 2))
                .bounds(leftPos + 83, topPos + 58, 84, 18).build());
        updateButtonLabels();
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        super.extractBackground(graphics, mouseX, mouseY, delta);
        graphics.blit(RenderPipelines.GUI_TEXTURED, BACKGROUND, leftPos, topPos,
                0.0F, 0.0F, imageWidth, imageHeight, 256, 256);

        // Match the original Oritech ItemSlotWidget frames around the 4x3 ghost grid.
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 4; column++) {
                int slotX = 5 + column * 20;
                int slotY = 18 + row * 20;
                graphics.blit(RenderPipelines.GUI_TEXTURED, ITEM_SLOT,
                        leftPos + slotX - 1, topPos + slotY - 1,
                        0, 0, 18, 18, 18, 18, 18, 18);
            }
        }
        updateButtonLabels();
    }

    private void updateButtonLabels() {
        if (whitelistButton == null) return;
        whitelistButton.setMessage(Component.translatable("title.oritech.item_filter.whitelist")
                .append(Component.literal(menu.useWhitelist() ? "  ✓" : "  ✕")));
        nbtButton.setMessage(Component.translatable("title.oritech.item_filter.nbt")
                .append(Component.literal(menu.useNbt() ? "  ✓" : "  ✕")));
        componentsButton.setMessage(Component.translatable("title.oritech.item_filter.component")
                .append(Component.literal(menu.useComponents() ? "  ✓" : "  ✕")));
    }
}
