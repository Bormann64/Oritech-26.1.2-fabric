package rearth.oritech.fabric;

/**
 * Oritech's loader-neutral energy bridge for the first Fabric machine tier.
 * Generators push energy into adjacent receivers; pipes will implement the
 * same contract when their Fabric storage adapter is ported.
 */
public interface FabricEnergyReceiver {
    long receiveEnergy(long maxReceive);
}
