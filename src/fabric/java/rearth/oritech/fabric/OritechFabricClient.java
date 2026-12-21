package rearth.oritech.fabric;

import com.geckolib.renderer.GeoBlockRenderer;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;
import net.minecraft.client.gui.screens.MenuScreens;

public final class OritechFabricClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        OritechFabricClientConfig.load();
        MenuScreens.register(OritechFabricMenus.ITEM_FILTER, ItemFilterScreen::new);
        OritechFabricWrench.registerClientUseHandler(FabricClientZiplineHandler::handleWrenchUse);
        ClientPlayNetworking.registerGlobalReceiver(ZiplineStatePayload.TYPE, (payload, context) ->
                FabricClientZiplineHandler.setRemoteZiplining(payload.entityId(), payload.active()));
        ClientPlayNetworking.registerGlobalReceiver(ItemPipeTransferVisualPayload.TYPE, (payload, context) ->
                FabricItemPipeTransferClient.receive(payload));
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) ->
                FabricClientZiplineHandler.clearRemoteZipliners());
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            FabricClientZiplineHandler.onClientTick();
            FabricClientZiplineEffects.tick();
        });
        LevelRenderEvents.END_MAIN.register(FabricActiveCableRenderer::render);
        BlockEntityRenderers.register(OritechFabricContent.ENERGY_TRANSMISSION_POLE_TYPE,
                FabricEnergyTransmissionPoleCableRenderer::new);
        BlockEntityRenderers.register(OritechFabricContent.ITEM_PIPE_TYPE,
                FabricItemPipeTransferRenderer::new);
        BlockEntityRenderers.register(OritechFabricContent.BASIC_GENERATOR_TYPE,
                context -> new GeoBlockRenderer<>(context,
                        new OritechFabricBlockGeoModel<>(OritechFabric.id("models/basic_generator"))));
        BlockEntityRenderers.register(OritechFabricContent.BIG_SOLAR_PANEL_TYPE,
                context -> new GeoBlockRenderer<>(context,
                        new OritechFabricBlockGeoModel<>(OritechFabric.id("models/big_solar_panel"))));

        BlockEntityRenderers.register(OritechFabricContent.PUMP_TYPE,
                context -> new GeoBlockRenderer<>(context,
                        new OritechFabricBlockGeoModel<>(OritechFabric.id("models/pump"))));

        BlockEntityRenderers.register(OritechFabricContent.PULVERIZER_TYPE,
                context -> new GeoBlockRenderer<>(context,
                        new OritechFabricBlockGeoModel<>(OritechFabric.id("models/pulverizer"))));

        BlockEntityRenderers.register(OritechFabricContent.POWERED_FURNACE_TYPE,
                context -> new GeoBlockRenderer<>(context,
                        new OritechFabricBlockGeoModel<>(OritechFabric.id("models/powered_furnace"))));

        // Use the original MachineRenderer color texture override for Foundry.
        BlockEntityRenderers.register(OritechFabricContent.FOUNDRY_TYPE,
                context -> new FabricColorableMachineGeoRenderer<>(context,
                        OritechFabric.id("models/foundry")));

        // Match the original MachineRenderer with its saved paint-color texture override.
        BlockEntityRenderers.register(OritechFabricContent.FRAGMENT_FORGE_TYPE,
                context -> new FabricColorableMachineGeoRenderer<>(context,
                        OritechFabric.id("models/fragment_forge")));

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

        BlockEntityRenderers.register(OritechFabricContent.REFINERY_TYPE,
                context -> new GeoBlockRenderer<>(context,
                        new OritechFabricBlockGeoModel<>(OritechFabric.id("models/refinery"))));

        BlockEntityRenderers.register(OritechFabricContent.REFINERY_CHAMBER_MODULE_TYPE,
                context -> new GeoBlockRenderer<>(context,
                        new OritechFabricBlockGeoModel<>(OritechFabric.id("models/refinery_chamber_module"))));

        BlockEntityRenderers.register(OritechFabricContent.PIPE_BOOSTER_TYPE,
                context -> new GeoBlockRenderer<>(context,
                        new OritechFabricBlockGeoModel<>(OritechFabric.id("models/pipe_booster"))));

        OritechFabric.LOGGER.info("Registered Oritech Fabric GeckoLib machine renderers.");
    }
}
