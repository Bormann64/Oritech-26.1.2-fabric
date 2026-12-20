package rearth.oritech.fabric;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.FlowingFluid;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * Source/flowing fluid pairs registered under the identifiers referenced by
 * Oritech's original recipe JSON and fluid blockstates.
 */
public final class OritechFabricFluids {
    private static final List<String> PATHS = List.of(
            "oil", "fuel", "biofuel", "steam", "heavy_oil", "diesel",
            "naphtha", "sulfuric_acid", "silicon_wash", "mineral_slurry",
            "sheol_fire", "strange_matter"
    );

    private static final Map<String, FlowingFluid> SOURCES = new LinkedHashMap<>();
    private static final Map<String, FlowingFluid> FLOWING = new LinkedHashMap<>();
    private static final Map<String, Block> BLOCKS = new LinkedHashMap<>();
    private static final Map<String, Item> BUCKETS = new LinkedHashMap<>();

    static {
        for (String path : PATHS) {
            FlowingFluid source = new OritechFluid.Source(path);
            FlowingFluid flowing = new OritechFluid.Flowing(path);
            Registry.register(BuiltInRegistries.FLUID, OritechFabric.id("still_" + path), source);
            Registry.register(BuiltInRegistries.FLUID, OritechFabric.id("flowing_" + path), flowing);
            SOURCES.put(path, source);
            FLOWING.put(path, flowing);
        }

        for (String path : PATHS) {
            FlowingFluid source = SOURCES.get(path);
            ResourceKey<Block> blockKey = ResourceKey.create(
                    Registries.BLOCK, OritechFabric.id("still_" + path + "_block"));
            Block block = Registry.register(
                    BuiltInRegistries.BLOCK,
                    blockKey,
                    new LiquidBlock(source, BlockBehaviour.Properties.ofFullCopy(Blocks.WATER).setId(blockKey))
            );
            BLOCKS.put(path, block);

            ResourceKey<Item> bucketKey = ResourceKey.create(
                    Registries.ITEM, OritechFabric.id("still_" + path + "_bucket"));
            Item bucket = Registry.register(
                    BuiltInRegistries.ITEM,
                    bucketKey,
                    new BucketItem(source, new Item.Properties()
                            .setId(bucketKey)
                            .craftRemainder(Items.BUCKET)
                            .stacksTo(1))
            );
            BUCKETS.put(path, bucket);
        }
    }

    private OritechFabricFluids() {}

    public static void initialize() {
        // Calling this method forces static registry initialization.
    }

    public static FlowingFluid source(String path) {
        return Objects.requireNonNull(SOURCES.get(path), "Unknown Oritech source fluid: " + path);
    }

    public static FlowingFluid flowing(String path) {
        return Objects.requireNonNull(FLOWING.get(path), "Unknown Oritech flowing fluid: " + path);
    }

    public static Block block(String path) {
        return Objects.requireNonNull(BLOCKS.get(path), "Unknown Oritech fluid block: " + path);
    }

    public static Item bucket(String path) {
        return Objects.requireNonNull(BUCKETS.get(path), "Unknown Oritech fluid bucket: " + path);
    }

    public static List<Item> buckets() {
        return List.copyOf(BUCKETS.values());
    }

    private abstract static class OritechFluid extends FlowingFluid {
        private final String path;

        private OritechFluid(String path) {
            this.path = path;
        }

        @Override
        public Fluid getFlowing() {
            return OritechFabricFluids.flowing(path);
        }

        @Override
        public Fluid getSource() {
            return OritechFabricFluids.source(path);
        }

        @Override
        public boolean isSame(Fluid fluid) {
            return fluid == OritechFabricFluids.source(path)
                    || fluid == OritechFabricFluids.flowing(path);
        }

        @Override
        public Item getBucket() {
            return OritechFabricFluids.bucket(path);
        }

        @Override
        protected BlockState createLegacyBlock(FluidState state) {
            return OritechFabricFluids.block(path).defaultBlockState()
                    .setValue(LiquidBlock.LEVEL, getLegacyLevel(state));
        }

        @Override
        protected boolean canConvertToSource(ServerLevel level) {
            return false;
        }

        @Override
        protected void beforeDestroyingBlock(LevelAccessor level, BlockPos pos, BlockState state) {
            BlockEntity blockEntity = state.hasBlockEntity() ? level.getBlockEntity(pos) : null;
            Block.dropResources(state, level, pos, blockEntity);
        }

        @Override
        protected int getSlopeFindDistance(LevelReader level) {
            return 4;
        }

        @Override
        public int getDropOff(LevelReader level) {
            return 1;
        }

        @Override
        public int getTickDelay(LevelReader level) {
            return path.equals("steam") ? 3 : 5;
        }

        @Override
        public boolean canBeReplacedWith(FluidState state, BlockGetter level, BlockPos pos,
                                         Fluid fluid, Direction direction) {
            return direction == Direction.DOWN && !isSame(fluid);
        }

        @Override
        protected float getExplosionResistance() {
            return path.equals("sheol_fire") ? 4.0F : 100.0F;
        }

        @Override
        public Optional<SoundEvent> getPickupSound() {
            return Optional.of(SoundEvents.BUCKET_FILL);
        }

        private static final class Source extends OritechFluid {
            private Source(String path) {
                super(path);
            }

            @Override
            public int getAmount(FluidState state) {
                return 8;
            }

            @Override
            public boolean isSource(FluidState state) {
                return true;
            }
        }

        private static final class Flowing extends OritechFluid {
            private Flowing(String path) {
                super(path);
            }

            @Override
            protected void createFluidStateDefinition(StateDefinition.Builder<Fluid, FluidState> builder) {
                super.createFluidStateDefinition(builder);
                builder.add(LEVEL);
            }

            @Override
            public int getAmount(FluidState state) {
                return state.getValue(LEVEL);
            }

            @Override
            public boolean isSource(FluidState state) {
                return false;
            }
        }
    }
}
