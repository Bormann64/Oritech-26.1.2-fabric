package rearth.oritech.fabric;

import net.minecraft.core.BlockPos;

import java.util.List;

/**
 * Exposes only addon positions already owned by a Fabric multiblock controller.
 * Implementations must return server-authoritative links, not inferred neighbors.
 */
public interface FabricMachineAddonController {
    List<BlockPos> getConnectedPaintableAddons();

    /** Server-authoritative multiblock cores associated with this controller. */
    default List<BlockPos> getConnectedCorePositions() {
        return List.of();
    }
}
