package rearth.oritech.fabric;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;


/**
 * Item Filter screen using the original Oritech slot and toggle artwork.
 *
 * The 176x166 gui_base texture is drawn at its native texture dimensions.
 * Both the filter grid and the player inventory use Oritech's 18x18 slot
 * frame, while the three options use the original 30x16 toggle sprites.
 */
public final class ItemFilterScreen extends AbstractContainerScreen<ItemFilterMenu> {
    private static final Identifier BACKGROUND =
            OritechFabric.id("textures/gui/modular/gui_base.png");
    private static final Identifier ITEM_SLOT =
            OritechFabric.id("textures/gui/modular/itemslot.png");
    private static final Identifier TOGGLE_ON =
            OritechFabric.id("textures/gui/modular/toggle_on.png");
    private static final Identifier TOGGLE_ON_HOVER =
            OritechFabric.id("textures/gui/modular/toggle_on_hover.png");
    private static final Identifier TOGGLE_OFF =
            OritechFabric.id("textures/gui/modular/toggle_off.png");
    private static final Identifier TOGGLE_OFF_HOVER =
            OritechFabric.id("textures/gui/modular/toggle_off_hover.png");

    private static final int TOGGLE_X = 83;
    private static final int TOGGLE_WIDTH = 30;
    private static final int TOGGLE_HEIGHT = 16;
    private static final int LABEL_GAP = 4;
    private static final int DARK_TEXT = 0xFF33334C;

    private static final int[] TOGGLE_YS = {18, 38, 58};
    private static final String[] TOGGLE_KEYS = {
            "title.oritech.item_filter.whitelist",
            "title.oritech.item_filter.nbt",
            "title.oritech.item_filter.component"
    };

    private final Component panelTitle;

    public ItemFilterScreen(ItemFilterMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, 176, 166);
        this.panelTitle = title;
    }

    @Override
    public void extractContents(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        // Match OritechWidgetScreen: render the panel and decorative widgets
        // first, then let AbstractContainerScreen draw actual slots and items.
        graphics.blit(RenderPipelines.GUI_TEXTURED, BACKGROUND,
                leftPos, topPos, 0, 0, imageWidth, imageHeight, imageWidth, imageHeight);

        drawFilterSlotFrames(graphics);
        drawInventorySlotFrames(graphics);
        drawToggleWidgets(graphics, mouseX, mouseY);

        super.extractContents(graphics, mouseX, mouseY, partialTick);
    }

    private void drawFilterSlotFrames(GuiGraphicsExtractor graphics) {
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 4; column++) {
                int slotX = 5 + column * 20;
                int slotY = 18 + row * 20;
                drawSlotFrame(graphics, slotX, slotY);
            }
        }
    }

    private void drawInventorySlotFrames(GuiGraphicsExtractor graphics) {
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 9; column++) {
                drawSlotFrame(graphics, 8 + column * 18, 84 + row * 18);
            }
        }
        for (int column = 0; column < 9; column++) {
            drawSlotFrame(graphics, 8 + column * 18, 142);
        }
    }

    private void drawSlotFrame(GuiGraphicsExtractor graphics, int slotX, int slotY) {
        graphics.blit(RenderPipelines.GUI_TEXTURED, ITEM_SLOT,
                leftPos + slotX - 1, topPos + slotY - 1,
                0, 0, 18, 18, 18, 18, 18, 18);
    }

    private void drawToggleWidgets(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        for (int index = 0; index < TOGGLE_YS.length; index++) {
            int y = TOGGLE_YS[index];
            Component label = Component.translatable(TOGGLE_KEYS[index]);
            boolean enabled = toggleValue(index);
            boolean hovered = isToggleHovered(index, mouseX, mouseY);

            Identifier texture = enabled
                    ? (hovered ? TOGGLE_ON_HOVER : TOGGLE_ON)
                    : (hovered ? TOGGLE_OFF_HOVER : TOGGLE_OFF);

            int x = leftPos + TOGGLE_X;
            int screenY = topPos + y;
            graphics.blit(RenderPipelines.GUI_TEXTURED, texture,
                    x, screenY, 0, 0,
                    TOGGLE_WIDTH, TOGGLE_HEIGHT,
                    TOGGLE_WIDTH, TOGGLE_HEIGHT,
                    TOGGLE_WIDTH, TOGGLE_HEIGHT);
            graphics.text(Minecraft.getInstance().font, label,
                    x + TOGGLE_WIDTH + LABEL_GAP, screenY + 4, DARK_TEXT, false);
        }
    }

    private boolean toggleValue(int index) {
        return switch (index) {
            case 0 -> menu.useWhitelist();
            case 1 -> menu.useNbt();
            case 2 -> menu.useComponents();
            default -> false;
        };
    }

    private boolean isToggleHovered(int index, int mouseX, int mouseY) {
        int relativeX = mouseX - leftPos;
        int relativeY = mouseY - topPos;
        int width = TOGGLE_WIDTH + LABEL_GAP
                + Minecraft.getInstance().font.width(Component.translatable(TOGGLE_KEYS[index]));
        int y = TOGGLE_YS[index];
        return relativeX >= TOGGLE_X && relativeX < TOGGLE_X + width
                && relativeY >= y && relativeY < y + TOGGLE_HEIGHT;
    }

    private int getHoveredToggle(double mouseX, double mouseY) {
        int relativeX = (int) mouseX - leftPos;
        int relativeY = (int) mouseY - topPos;
        for (int index = 0; index < TOGGLE_YS.length; index++) {
            int width = TOGGLE_WIDTH + LABEL_GAP
                    + Minecraft.getInstance().font.width(Component.translatable(TOGGLE_KEYS[index]));
            int y = TOGGLE_YS[index];
            if (relativeX >= TOGGLE_X && relativeX < TOGGLE_X + width
                    && relativeY >= y && relativeY < y + TOGGLE_HEIGHT) {
                return index;
            }
        }
        return -1;
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        // The original screen has a panel title but no vanilla "Inventory" label.
        // AbstractContainerScreen has already translated the label layer to
        // the panel origin, so use panel-local coordinates here.
        graphics.text(Minecraft.getInstance().font, panelTitle,
                8, 6, DARK_TEXT, false);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (event.button() == 0) {
            int toggle = getHoveredToggle(event.x(), event.y());
            if (toggle >= 0 && minecraft != null && minecraft.gameMode != null) {
                minecraft.gameMode.handleInventoryButtonClick(menu.containerId, toggle);
                return true;
            }
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractRenderState(graphics, mouseX, mouseY, partialTick);
        int toggle = getHoveredToggle(mouseX, mouseY);
        if (toggle < 0) return;

        String tooltipKey = switch (toggle) {
            case 0 -> menu.useWhitelist()
                    ? "tooltip.oritech.item_filter.whitelist"
                    : "tooltip.oritech.item_filter.blacklist";
            case 1 -> menu.useNbt()
                    ? "tooltip.oritech.item_filter.nbt"
                    : "tooltip.oritech.item_filter.no_nbt";
            case 2 -> menu.useComponents()
                    ? "tooltip.oritech.item_filter.component"
                    : "tooltip.oritech.item_filter.no_component";
            default -> null;
        };
        if (tooltipKey != null) {
            var font = Minecraft.getInstance().font;
            int maxWidth = Math.max(80, Math.min(280, graphics.guiWidth() - 24));
            graphics.setTooltipForNextFrame(font,
                    font.split(Component.translatable(tooltipKey), maxWidth), mouseX, mouseY);
        }
    }
}
