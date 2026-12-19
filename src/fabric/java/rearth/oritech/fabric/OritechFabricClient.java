package rearth.oritech.fabric;

import com.geckolib.renderer.GeoBlockRenderer;
import net.fabricmc.api.ClientModInitializer;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;

public final class OritechFabricClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        BlockEntityRenderers.register(OritechFabricContent.ATOMIC_FORGE_TYPE,
                context -> new GeoBlockRenderer<>(context,
                        new OritechFabricBlockGeoModel<>(OritechFabric.id("models/atomic_forge"))));

        BlockEntityRenderers.register(OritechFabricContent.BASIC_GENERATOR_TYPE,
                context -> new GeoBlockRenderer<>(context,
                        new OritechFabricBlockGeoModel<>(OritechFabric.id("models/basic_generator"))));

        BlockEntityRenderers.register(OritechFabricContent.BIO_GENERATOR_TYPE,
                context -> new GeoBlockRenderer<>(context,
                        new OritechFabricBlockGeoModel<>(OritechFabric.id("models/bio_generator"))));

        BlockEntityRenderers.register(OritechFabricContent.LAVA_GENERATOR_TYPE,
                context -> new GeoBlockRenderer<>(context,
                        new OritechFabricBlockGeoModel<>(OritechFabric.id("models/lava_generator"))));

        BlockEntityRenderers.register(OritechFabricContent.PULVERIZER_TYPE,
                context -> new GeoBlockRenderer<>(context,
                        new OritechFabricBlockGeoModel<>(OritechFabric.id("models/pulverizer"))));

        BlockEntityRenderers.register(OritechFabricContent.POWERED_FURNACE_TYPE,
                context -> new GeoBlockRenderer<>(context,
                        new OritechFabricBlockGeoModel<>(OritechFabric.id("models/powered_furnace"))));

        BlockEntityRenderers.register(OritechFabricContent.FOUNDRY_TYPE,
                context -> new GeoBlockRenderer<>(context,
                        new OritechFabricBlockGeoModel<>(OritechFabric.id("models/foundry"))));

        BlockEntityRenderers.register(OritechFabricContent.ASSEMBLER_TYPE,
                context -> new GeoBlockRenderer<>(context,
                        new OritechFabricBlockGeoModel<>(OritechFabric.id("models/assembler"))));

        BlockEntityRenderers.register(OritechFabricContent.TREE_CUTTER_TYPE,
                context -> new GeoBlockRenderer<>(context,
                        new OritechFabricBlockGeoModel<>(OritechFabric.id("models/tree_cutter"))));

        BlockEntityRenderers.register(OritechFabricContent.CENTRIFUGE_TYPE,
                context -> new GeoBlockRenderer<>(context,
                        new OritechFabricBlockGeoModel<>(OritechFabric.id("models/centrifuge"))));

        BlockEntityRenderers.register(OritechFabricContent.BEDROCK_EXTRACTOR_TYPE,
                context -> new GeoBlockRenderer<>(context,
                        new OritechFabricBlockGeoModel<>(OritechFabric.id("models/bedrock_extractor"))));

        BlockEntityRenderers.register(OritechFabricContent.FRAGMENT_FORGE_TYPE,
                context -> new GeoBlockRenderer<>(context,
                        new OritechFabricBlockGeoModel<>(OritechFabric.id("models/fragment_forge"))));

        BlockEntityRenderers.register(OritechFabricContent.REFINERY_TYPE,
                context -> new GeoBlockRenderer<>(context,
                        new OritechFabricBlockGeoModel<>(OritechFabric.id("models/refinery"))));

        BlockEntityRenderers.register(OritechFabricContent.INDUSTRIAL_CHILLER_TYPE,
                context -> new GeoBlockRenderer<>(context,
                        new OritechFabricBlockGeoModel<>(OritechFabric.id("models/industrial_chiller"))));

        BlockEntityRenderers.register(OritechFabricContent.PUMP_TYPE,
                context -> new GeoBlockRenderer<>(context,
                        new OritechFabricBlockGeoModel<>(OritechFabric.id("models/pump"))));

        OritechFabric.LOGGER.info("Registered Oritech Fabric GeckoLib machine renderers.");
    }
}
