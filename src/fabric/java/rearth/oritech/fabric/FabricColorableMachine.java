package rearth.oritech.fabric;

/** Fabric-side equivalent of the upstream ColorableMachine contract. */
public interface FabricColorableMachine {
    FabricPaintableBlock.ColorVariant getCurrentColor();

    void assignColor(FabricPaintableBlock.ColorVariant color);

    default boolean supportRecoloring() {
        return true;
    }
}
