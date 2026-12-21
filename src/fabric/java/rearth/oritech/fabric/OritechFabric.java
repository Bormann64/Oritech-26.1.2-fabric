package rearth.oritech.fabric;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerChunkEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerBlockEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.EntityTrackingEvents;

import net.fabricmc.api.ModInitializer;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class OritechFabric implements ModInitializer {
    public static final String MOD_ID = "oritech";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MOD_ID, path);
    }

    @Override
    public void onInitialize() {
        OritechFabricConfig.load();
        OritechFabricMenus.initialize();
        PayloadTypeRegistry.serverboundPlay().register(
                ZiplinePlayerUsePayload.TYPE, ZiplinePlayerUsePayload.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(
                ZiplineStatePayload.TYPE, ZiplineStatePayload.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(
                ItemPipeTransferVisualPayload.TYPE, ItemPipeTransferVisualPayload.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(ZiplinePlayerUsePayload.TYPE, (payload, context) ->
                FabricZiplineHandler.receiveKeepAlive(context.player()));
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) ->
                FabricZiplineHandler.clear(handler.player));
        EntityTrackingEvents.START_TRACKING.register((trackedEntity, player) -> {
            if (trackedEntity instanceof net.minecraft.server.level.ServerPlayer trackedPlayer
                    && FabricZiplineHandler.isZiplining(trackedPlayer)) {
                FabricZiplineHandler.sendStateTo(player, trackedPlayer, true);
            }
        });
        EntityTrackingEvents.STOP_TRACKING.register((trackedEntity, player) -> {
            if (trackedEntity instanceof net.minecraft.server.level.ServerPlayer trackedPlayer) {
                FabricZiplineHandler.sendStateTo(player, trackedPlayer, false);
            }
        });
        ServerTickEvents.END_LEVEL_TICK.register(level -> {
            for (var player : level.players()) FabricZiplineHandler.onPlayerTick(player);
        });
        ServerBlockEntityEvents.BLOCK_ENTITY_LOAD.register((blockEntity, world) -> {
            if (blockEntity instanceof FoundryBlockEntity foundry) {
                world.getServer().execute(() -> {
                    if (!foundry.isRemoved() && foundry.getLevel() == world) {
                        foundry.rescanMultiblock();
                    }
                });
            }
        });
        // Runtime network snapshots are rebuilt whenever a chunk enters or leaves the server world.
        ServerChunkEvents.CHUNK_LOAD.register((world, chunk, generated) -> EnergyPipeNetworkCache.invalidate(world));
        ServerChunkEvents.CHUNK_UNLOAD.register((world, chunk) -> EnergyPipeNetworkCache.invalidate(world));
        // Custom fluids must exist before recipe JSON and their liquid blocks are initialized.
        OritechFabricFluids.initialize();
        // Recipe types and serializers must exist before datapack recipes are loaded.
        FabricOritechRecipes.register();
        OritechFabricContent.registerItems();
        OritechFabricWorldgen.register();
        LOGGER.info("Oritech Fabric initialized: {} materials, machines and worldgen features registered.",
                OritechFabricContent.materialItemCount());
    }
}
