package rearth.oritech.fabric;

import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.block.state.properties.EnumProperty;

import java.util.Locale;

/** Shared color property used by Oritech blocks that support paint cartridges. */
public interface FabricPaintableBlock {
    EnumProperty<ColorVariant> COLOR = EnumProperty.create("color", ColorVariant.class);

    enum ColorVariant implements StringRepresentable {
        ORANGE,
        DIAMOND,
        CAMO,
        FLUXITE,
        WHITE,
        INDUSTRIAL,
        NETHERITE,
        REDSTONE,
        SCULK;

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }
    }
}
