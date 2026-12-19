package rearth.oritech.fabric;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;
import java.util.Optional;

final class FabricWeightedBlockPool {
    private final List<Entry> entries;
    private final int totalWeight;

    FabricWeightedBlockPool(List<FabricWeightedBlock> blocks) {
        this.entries = blocks.stream().map(FabricWeightedBlockPool::resolve).flatMap(Optional::stream).toList();
        if (entries.isEmpty()) {
            throw new IllegalStateException("Oritech resource node has no valid block entries");
        }
        this.totalWeight = entries.stream().mapToInt(Entry::weight).sum();
    }

    private static Optional<Entry> resolve(FabricWeightedBlock weighted) {
        Block block = BuiltInRegistries.BLOCK.getValue(weighted.block());
        if (block == null || block == net.minecraft.world.level.block.Blocks.AIR) {
            if (weighted.required()) {
                throw new IllegalStateException("Required Oritech resource-node block is missing: " + weighted.block());
            }
            return Optional.empty();
        }

        boolean requirementsMet = weighted.requiresAny().isEmpty()
                || weighted.requiresAny().stream().anyMatch(id -> {
                    Block required = BuiltInRegistries.BLOCK.getValue(id);
                    return required != null && required != net.minecraft.world.level.block.Blocks.AIR;
                });
        if (!requirementsMet) {
            if (weighted.required()) {
                throw new IllegalStateException("Resource-node block requirements were not met: " + weighted.block());
            }
            return Optional.empty();
        }

        return Optional.of(new Entry(block.defaultBlockState(), weighted.weight()));
    }

    BlockState getRandom(RandomSource random) {
        int roll = random.nextInt(totalWeight);
        for (Entry entry : entries) {
            roll -= entry.weight();
            if (roll < 0) return entry.state();
        }
        return entries.getLast().state();
    }

    private record Entry(BlockState state, int weight) {}
}
