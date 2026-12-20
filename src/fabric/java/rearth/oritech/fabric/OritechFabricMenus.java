package rearth.oritech.fabric;

import net.fabricmc.fabric.api.menu.v1.ExtendedMenuType;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;

public final class OritechFabricMenus {
    public static final ExtendedMenuType<ItemFilterMenu, ItemFilterMenu.OpenData> ITEM_FILTER =
            Registry.register(BuiltInRegistries.MENU, OritechFabric.id("item_filter"),
                    new ExtendedMenuType<>(ItemFilterMenu::new, ItemFilterMenu.OpenData.STREAM_CODEC));

    private OritechFabricMenus() { }

    public static void initialize() {
        // Class initialization registers the menu type before the registries are frozen.
    }
}
