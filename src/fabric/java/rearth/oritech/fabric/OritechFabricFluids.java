package rearth.oritech.fabric;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.Fluid;

import java.util.ArrayList;
import java.util.List;

/**
 * Registration of Oritech's native fluid pairs and bucket containers.
 */
public final class OritechFabricFluids {
    private OritechFabricFluids() {}

    private static boolean registered;
    private static final List<Fluid> REGISTERED_FLUIDS = new ArrayList<>();
    private static final List<Item> REGISTERED_BUCKETS = new ArrayList<>();

    public static void register() {
        if (registered) return;
        registered = true;

        registerPair("oil", 5, 4, 1, 100.0f, Blocks.WATER);
        registerPair("fuel", 5, 4, 1, 100.0f, Blocks.WATER);
        registerPair("biofuel", 5, 4, 1, 100.0f, Blocks.WATER);
        registerPair("steam", 3, 4, 1, 100.0f, Blocks.WATER);
        registerPair("heavy_oil", 7, 3, 1, 100.0f, Blocks.WATER);
        registerPair("diesel", 5, 4, 1, 100.0f, Blocks.WATER);
        registerPair("naphtha", 4, 5, 1, 100.0f, Blocks.WATER);
        registerPair("sulfuric_acid", 6, 4, 1, 100.0f, Blocks.WATER);
        registerPair("silicon_wash", 5, 4, 1, 100.0f, Blocks.WATER);
        registerPair("mineral_slurry", 8, 3, 1, 100.0f, Blocks.WATER);
        registerPair("sheol_fire", 6, 4, 1, 100.0f, Blocks.LAVA);
        registerPair("strange_matter", 7, 3, 1, 100.0f, Blocks.WATER);

        OritechFabric.LOGGER.info("Registered {} Oritech fluid variants.", REGISTERED_FLUIDS.size());
    }

    private static void registerPair(String path, int tickDelay, int slopeDistance, int dropOff,
                                     float resistance, Block visualTemplate) {
        Identifier sourceId = OritechFabric.id("still_" + path);
        Identifier flowingId = OritechFabric.id("flowing_" + path);
        Identifier blockId = OritechFabric.id("still_" + path + "_block");
        Identifier bucketId = OritechFabric.id("still_" + path + "_bucket");

        var blockProperties = BlockBehaviour.Properties.ofFullCopy(visualTemplate);
        if (visualTemplate == Blocks.WATER) {
            blockProperties = BlockBehaviour.Properties.ofFullCopy(Blocks.WATER).noLootTable();
        }

        OritechFabricFlowingFluid.Source source = new OritechFabricFlowingFluid.Source(
                sourceId, flowingId, blockId, bucketId, tickDelay, slopeDistance, dropOff, resistance);
        OritechFabricFlowingFluid.Flowing flowing = new OritechFabricFlowingFluid.Flowing(
                sourceId, flowingId, blockId, bucketId, tickDelay, slopeDistance, dropOff, resistance);

        Registry.register(BuiltInRegistries.FLUID, sourceId, source);
        Registry.register(BuiltInRegistries.FLUID, flowingId, flowing);

        Block fluidBlock = new OritechLiquidBlock((FlowingFluid) source, blockProperties);
        Registry.register(BuiltInRegistries.BLOCK, blockId, fluidBlock);

        Item bucket = new BucketItem(source, new Item.Properties()
                .craftRemainder(Items.BUCKET).stacksTo(1));
        Registry.register(BuiltInRegistries.ITEM, bucketId, bucket);
        REGISTERED_BUCKETS.add(bucket);

        REGISTERED_FLUIDS.add(source);
        REGISTERED_FLUIDS.add(flowing);
    }

    public static List<Fluid> allFluids() {
        return List.copyOf(REGISTERED_FLUIDS);
    }

    public static Fluid get(String path) {
        return BuiltInRegistries.FLUID.getValue(OritechFabric.id(path));
    }

    public static List<Item> allBuckets() {
        return List.copyOf(REGISTERED_BUCKETS);
    }
}
