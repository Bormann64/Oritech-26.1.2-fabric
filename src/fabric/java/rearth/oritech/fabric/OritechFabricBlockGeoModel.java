package rearth.oritech.fabric;

import com.geckolib.animatable.GeoAnimatable;
import com.geckolib.model.DefaultedBlockGeoModel;
import net.minecraft.resources.Identifier;

/**
 * Keeps Oritech's GeckoLib block-machine textures in textures/models/.
 */
public final class OritechFabricBlockGeoModel<T extends GeoAnimatable> extends DefaultedBlockGeoModel<T> {
    public OritechFabricBlockGeoModel(Identifier assetSubpath) {
        super(assetSubpath);
    }

    @Override
    public Identifier buildFormattedTexturePath(Identifier basePath) {
        if (basePath.getPath().startsWith("models/")) {
            return basePath.withPath("textures/" + basePath.getPath() + ".png");
        }
        return super.buildFormattedTexturePath(basePath);
    }
}
