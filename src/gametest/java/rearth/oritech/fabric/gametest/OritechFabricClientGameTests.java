package rearth.oritech.fabric.gametest;

import java.util.Map;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.server.level.ServerLevel;
import rearth.oritech.fabric.ItemFilterBlockEntity;
import rearth.oritech.fabric.ItemFilterMenu;
import rearth.oritech.fabric.ItemFilterScreen;
import rearth.oritech.fabric.OritechFabricContent;

/**
 * Boots a real Fabric client with an integrated server, opens Item Filter through
 * its registered extended menu provider, verifies synchronized preview data,
 * and saves reproducible screenshots for visual inspection in CI.
 */
@SuppressWarnings("UnstableApiUsage")
public final class OritechFabricClientGameTests implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext context) {
        try (TestSingleplayerContext singleplayer = context.worldBuilder().create()) {
            singleplayer.getClientLevel().waitForChunksRender();
            context.takeScreenshot("oritech-world-runtime");

            BlockPos filterPos = singleplayer.getServer().computeOnServer(server -> {
                ServerPlayer player = server.getPlayerList().getPlayers().stream()
                        .findFirst()
                        .orElseThrow(() -> new AssertionError("Singleplayer client has no server player"));
                ServerLevel level = (ServerLevel) player.level();
                BlockPos pos = player.blockPosition().relative(player.getDirection(), 2);

                level.setBlock(pos, OritechFabricContent.ITEM_FILTER_BLOCK.defaultBlockState(), 3);
                if (!(level.getBlockEntity(pos) instanceof ItemFilterBlockEntity filter)) {
                    throw new AssertionError("Item Filter did not create its BlockEntity in the real client world");
                }

                filter.setFilterSettings(new ItemFilterBlockEntity.FilterData(
                        true, true, true,
                        Map.of(
                                0, new ItemStack(Items.DIAMOND),
                                5, new ItemStack(Items.IRON_INGOT),
                                11, new ItemStack(Items.REDSTONE))));
                player.openMenu(filter);
                return pos;
            });

            context.waitForScreen(ItemFilterScreen.class);
            context.waitTicks(2);
            context.runOnClient(client -> {
                if (client.player == null) {
                    throw new AssertionError("Minecraft client lost its integrated-world player");
                }
                if (!(client.player.containerMenu instanceof ItemFilterMenu menu)) {
                    throw new AssertionError("The Item Filter screen was not backed by ItemFilterMenu");
                }
                if (!menu.blockPos().equals(filterPos)) {
                    throw new AssertionError("Extended menu opening data did not synchronize the block position");
                }
                if (!menu.getFilterSlot(0).is(Items.DIAMOND)
                        || !menu.getFilterSlot(5).is(Items.IRON_INGOT)
                        || !menu.getFilterSlot(11).is(Items.REDSTONE)) {
                    throw new AssertionError("Extended menu opening data did not synchronize ghost item previews");
                }
                if (!menu.useWhitelist() || !menu.useNbt() || !menu.useComponents()) {
                    throw new AssertionError("Extended menu opening data did not synchronize filter options");
                }
            });

            context.takeScreenshot("oritech-item-filter-screen");
        }
    }
}
