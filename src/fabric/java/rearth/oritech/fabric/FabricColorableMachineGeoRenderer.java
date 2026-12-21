package rearth.oritech.fabric;

import com.geckolib.animatable.GeoAnimatable;
import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.renderer.GeoBlockRenderer;
import com.geckolib.renderer.base.GeoRenderState;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.jspecify.annotations.Nullable;

/** GeckoLib renderer equivalent of the original MachineRenderer color DataTicket path. */
public final class FabricColorableMachineGeoRenderer<
        T extends BlockEntity & GeoAnimatable,
        R extends BlockEntityRenderState & GeoRenderState> extends GeoBlockRenderer<T, R> {

    public static final DataTicket<FabricPaintableBlock.ColorVariant> TEXTURE_OVERRIDE_TICKET =
            DataTicket.create("machine_color", FabricPaintableBlock.ColorVariant.class);

    public FabricColorableMachineGeoRenderer(BlockEntityRendererProvider.Context context, Identifier modelPath) {
        super(context, new FabricColorableMachineGeoModel<>(modelPath));
    }

    @Override
    public void addRenderData(T animatable, @Nullable Void relatedObject, R renderState, float partialTick) {
        super.addRenderData(animatable, relatedObject, renderState, partialTick);
        if (animatable instanceof FabricColorableMachine machine && machine.supportRecoloring()) {
            FabricPaintableBlock.ColorVariant color = machine.getCurrentColor();
            if (color != FabricPaintableBlock.ColorVariant.ORANGE) {
                renderState.addGeckolibData(TEXTURE_OVERRIDE_TICKET, color);
            }
        }
    }
}
