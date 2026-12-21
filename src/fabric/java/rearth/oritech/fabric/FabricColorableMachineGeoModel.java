package rearth.oritech.fabric;

import com.geckolib.animatable.GeoAnimatable;
import com.geckolib.model.DefaultedBlockGeoModel;
import com.geckolib.renderer.base.GeoRenderState;
import net.minecraft.resources.Identifier;

/** Uses the original per-machine textures/models/colored/<machine>_<color>.png convention. */
public final class FabricColorableMachineGeoModel<T extends GeoAnimatable> extends DefaultedBlockGeoModel<T> {
    public FabricColorableMachineGeoModel(Identifier assetSubpath) {
        super(assetSubpath);
    }

    @Override
    public Identifier buildFormattedTexturePath(Identifier basePath) {
        if (basePath.getPath().startsWith("models/")) {
            return basePath.withPath("textures/" + basePath.getPath() + ".png");
        }
        return super.buildFormattedTexturePath(basePath);
    }

    @Override
    public Identifier getTextureResource(GeoRenderState renderState) {
        Identifier base = super.getTextureResource(renderState);
        FabricPaintableBlock.ColorVariant color = renderState.getOrDefaultGeckolibData(
                FabricColorableMachineGeoRenderer.TEXTURE_OVERRIDE_TICKET,
                FabricPaintableBlock.ColorVariant.ORANGE);
        if (color == FabricPaintableBlock.ColorVariant.ORANGE) {
            return base;
        }
        String path = base.getPath()
                .replace("models", "models/colored")
                .replace(".png", "_" + color.getSerializedName() + ".png");
        return base.withPath(path);
    }
}
