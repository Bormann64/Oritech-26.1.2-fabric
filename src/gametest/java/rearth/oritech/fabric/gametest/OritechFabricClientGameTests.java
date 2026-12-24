package rearth.oritech.fabric.gametest;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Map;
import java.util.List;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import rearth.oritech.fabric.ItemPipeBlock;
import rearth.oritech.fabric.ItemPipeBlockEntity;
import rearth.oritech.fabric.ItemPipeConnectionBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;
import rearth.oritech.fabric.BigSolarPanelBlockEntity;
import rearth.oritech.fabric.FragmentForgeBlockEntity;
import rearth.oritech.fabric.FoundryBlock;
import rearth.oritech.fabric.FoundryBlock;
import rearth.oritech.fabric.FoundryBlockEntity;
import rearth.oritech.fabric.FabricMachineCoreBlockEntity;
import rearth.oritech.fabric.FabricPaintableBlock;
import rearth.oritech.fabric.FabricMachineYieldAddonBlock;
import rearth.oritech.fabric.FabricMachineCoreBlock;
import rearth.oritech.fabric.ItemFilterBlock;
import rearth.oritech.fabric.ItemFilterBlockEntity;
import rearth.oritech.fabric.ItemFilterMenu;
import rearth.oritech.fabric.ItemFilterScreen;
import rearth.oritech.fabric.OritechFabricContent;
import rearth.oritech.fabric.SmartSplitterBlock;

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
            publishScreenshot(context.takeScreenshot("oritech-world-runtime"), "oritech-world-runtime");

            // Render the original Big Solar Panel GeckoLib model in all meaningful
            // controller states: packaged, deployed/idle in daylight, and folded at night.
            // The original NeoForge asset defines these exact animation names and timing.
            BlockPos solarPos = singleplayer.getServer().computeOnServer(server -> {
                ServerPlayer player = server.getPlayerList().getPlayers().stream()
                        .findFirst()
                        .orElseThrow(() -> new AssertionError("Singleplayer client has no server player"));
                ServerLevel level = (ServerLevel) player.level();
                BlockPos pos = player.blockPosition().offset(0, 0, 5);
                server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withLevel(level), "time set 6000");
                level.setBlockAndUpdate(pos, OritechFabricContent.BIG_SOLAR_PANEL_BLOCK.defaultBlockState());
                return pos;
            });
            context.runOnClient(client -> {
                if (client.player == null) throw new AssertionError("Solar panel visual scene has no client player");
                client.player.setPos(solarPos.getX() + 0.5, solarPos.getY() + 2.0, solarPos.getZ() + 6.0);
                client.player.setYRot(180.0F);
                client.player.setYHeadRot(180.0F);
                client.player.setXRot(12.0F);
                client.player.setOldPosAndRot();
            });
            context.waitTicks(8);
            publishScreenshot(context.takeScreenshot("oritech-big-solar-panel-packaged"),
                    "oritech-big-solar-panel-packaged");

            singleplayer.getServer().computeOnServer(server -> {
                ServerLevel level = (ServerLevel) server.getPlayerList().getPlayers().getFirst().level();
                BigSolarPanelBlockEntity panel = (BigSolarPanelBlockEntity) level.getBlockEntity(solarPos);
                for (var offset : BigSolarPanelBlockEntity.CORE_POSITIONS) {
                    BlockPos corePos = solarPos.offset(offset);
                    level.setBlockAndUpdate(corePos, OritechFabricContent.MACHINE_CORE_BLOCK.defaultBlockState());
                }
                if (!panel.assembleMultiblock(level)) {
                    throw new AssertionError("Big Solar Panel could not assemble its 15 original machine cores");
                }
                server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withLevel(level), "time set 6000");
                return null;
            });
            context.waitTicks(50);
            publishScreenshot(context.takeScreenshot("oritech-big-solar-panel-daylight"),
                    "oritech-big-solar-panel-daylight");

            singleplayer.getServer().computeOnServer(server -> {
                ServerLevel level = (ServerLevel) server.getPlayerList().getPlayers().getFirst().level();
                server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withLevel(level), "time set 18000");
                return null;
            });
            context.waitTicks(50);
            publishScreenshot(context.takeScreenshot("oritech-big-solar-panel-folded"),
                    "oritech-big-solar-panel-folded");
            singleplayer.getServer().computeOnServer(server -> {
                ServerLevel level = (ServerLevel) server.getPlayerList().getPlayers().getFirst().level();
                if (!level.getBlockState(solarPos).getValue(rearth.oritech.fabric.BigSolarPanelBlock.ASSEMBLED)
                        || !((BigSolarPanelBlockEntity) level.getBlockEntity(solarPos)).isFolded()) {
                    throw new AssertionError("Big Solar Panel did not enter its folded night state");
                }
                return null;
            });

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
                for (int i = 0; i < OritechFabricContent.PAINT_ITEMS.size(); i++) {
                    player.getInventory().setItem(9 + i,
                            new ItemStack(OritechFabricContent.PAINT_ITEMS.get(i)));
                }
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
                for (int i = 0; i < OritechFabricContent.PAINT_ITEMS.size(); i++) {
                    if (!menu.getSlot(12 + i).getItem().is(OritechFabricContent.PAINT_ITEMS.get(i))) {
                        throw new AssertionError("The original paint cartridge sprite item is missing from player inventory slot " + i);
                    }
                }
            });

            // Keep the visual artifact neutral: the default test cursor otherwise
            // highlights an empty player-inventory slot in the middle of the panel.
            context.getInput().setCursorPos(1, 1);
            context.waitTick();
            publishScreenshot(context.takeScreenshot("oritech-item-filter-screen"), "oritech-item-filter-screen");
            publishScreenshot(context.takeScreenshot("oritech-item-filter-paint-cartridges"),
                    "oritech-item-filter-paint-cartridges");

            double[] paintTooltipCursor = context.computeOnClient(minecraft -> {
                int guiWidth = minecraft.getWindow().getGuiScaledWidth();
                int guiHeight = minecraft.getWindow().getGuiScaledHeight();
                double scaleX = minecraft.getWindow().getWidth() / (double) guiWidth;
                double scaleY = minecraft.getWindow().getHeight() / (double) guiHeight;
                int left = (guiWidth - 176) / 2;
                int top = (guiHeight - 166) / 2;
                return new double[] {
                        (left + 8 + 9) * scaleX,
                        (top + 84 + 9) * scaleY
                };
            });
            context.getInput().setCursorPos(paintTooltipCursor[0], paintTooltipCursor[1]);
            context.waitTicks(15);
            publishScreenshot(context.takeScreenshot("oritech-item-filter-paint-tooltip"),
                    "oritech-item-filter-paint-tooltip");
            context.getInput().setCursorPos(1, 1);
            context.waitTick();

            // Exercise real mouse input on the actual client button -> menu packet -> server BlockEntity path.
            clickButton(context, 18);
            context.runOnClient(client -> {
                if (!(client.player != null && client.player.containerMenu instanceof ItemFilterMenu menu)
                        || menu.useWhitelist()) {
                    throw new AssertionError("Clicking the whitelist button did not update the client menu state");
                }
            });
            boolean whitelistPersisted = singleplayer.getServer().computeOnServer(server ->
                    server.getPlayerList().getPlayers().stream()
                            .findFirst()
                            .map(player -> ((ServerLevel) player.level()).getBlockEntity(filterPos))
                            .filter(ItemFilterBlockEntity.class::isInstance)
                            .map(ItemFilterBlockEntity.class::cast)
                            .map(filter -> !filter.getFilterSettings().useWhitelist())
                            .orElse(false));
            if (!whitelistPersisted) {
                throw new AssertionError("Whitelist button click did not persist through the server menu handler");
            }

            clickButton(context, 58);
            context.runOnClient(client -> {
                if (!(client.player != null && client.player.containerMenu instanceof ItemFilterMenu menu)
                        || menu.useComponents() || !menu.useNbt()) {
                    throw new AssertionError("Component toggle did not update component/NBT mode on the client menu");
                }
            });
            boolean componentsPersisted = singleplayer.getServer().computeOnServer(server ->
                    server.getPlayerList().getPlayers().stream()
                            .findFirst()
                            .map(player -> ((ServerLevel) player.level()).getBlockEntity(filterPos))
                            .filter(ItemFilterBlockEntity.class::isInstance)
                            .map(ItemFilterBlockEntity.class::cast)
                            .map(filter -> !filter.getFilterSettings().useComponents()
                                    && filter.getFilterSettings().useNbt())
                            .orElse(false));
            if (!componentsPersisted) {
                throw new AssertionError("Component toggle did not persist its settings on the server");
            }

            // Compare all nine original NeoForge block-model variants in one fixed,
            // real Minecraft camera scene. Each frame is rendered by the client.
            context.runOnClient(minecraft -> minecraft.setScreen(null));
            context.waitTicks(3);
            BlockPos modelPos = singleplayer.getServer().computeOnServer(server -> {
                ServerPlayer player = server.getPlayerList().getPlayers().stream()
                        .findFirst()
                        .orElseThrow(() -> new AssertionError("Singleplayer client has no server player"));
                ServerLevel level = (ServerLevel) player.level();
                var facing = player.getDirection();
                BlockPos pos = player.blockPosition().relative(facing, 4).above();
                level.setBlockAndUpdate(pos.below(), Blocks.STONE.defaultBlockState());
                level.setBlockAndUpdate(pos, OritechFabricContent.ITEM_FILTER_BLOCK.defaultBlockState()
                        .setValue(BlockStateProperties.FACING, facing)
                        .setValue(ItemFilterBlock.COLOR, FabricPaintableBlock.ColorVariant.ORANGE));
                return pos;
            });

            singleplayer.getClientLevel().waitForChunksRender();
            for (FabricPaintableBlock.ColorVariant variant : FabricPaintableBlock.ColorVariant.values()) {
                singleplayer.getServer().computeOnServer(server -> {
                    ServerPlayer player = server.getPlayerList().getPlayers().stream()
                            .findFirst()
                            .orElseThrow(() -> new AssertionError("Singleplayer client has no server player"));
                    ServerLevel level = (ServerLevel) player.level();
                    var current = level.getBlockState(modelPos);
                    level.setBlockAndUpdate(modelPos, current.setValue(ItemFilterBlock.COLOR, variant));
                    return true;
                });
                context.waitTicks(3);
                context.runOnClient(minecraft -> {
                    if (minecraft.level == null
                            || !minecraft.level.getBlockState(modelPos).is(OritechFabricContent.ITEM_FILTER_BLOCK)
                            || minecraft.level.getBlockState(modelPos).getValue(ItemFilterBlock.COLOR) != variant) {
                        throw new AssertionError("Client did not receive Item Filter block color variant "
                                + variant.getSerializedName());
                    }
                });
                String frameName = "oritech-item-filter-model-" + variant.getSerializedName();
                publishScreenshot(context.takeScreenshot(frameName), frameName);
            }

            // Let the recipe-unlock toast expire before comparing the splitter models.
            context.waitTicks(100);
            singleplayer.getServer().computeOnServer(server -> {
                ServerPlayer player = server.getPlayerList().getPlayers().stream()
                        .findFirst()
                        .orElseThrow(() -> new AssertionError("Singleplayer client has no server player"));
                ServerLevel level = (ServerLevel) player.level();
                level.setBlockAndUpdate(modelPos, OritechFabricContent.SMART_SPLITTER_BLOCK.defaultBlockState());
                return true;
            });
            singleplayer.getClientLevel().waitForChunksRender();

            // All nine paint variants are rendered as the original closed/base assembly
            // in the same world position, facing and camera as the preceding Item Filter pass.
            for (FabricPaintableBlock.ColorVariant splitterColor : FabricPaintableBlock.ColorVariant.values()) {
                singleplayer.getServer().computeOnServer(server -> {
                    ServerPlayer player = server.getPlayerList().getPlayers().stream()
                            .findFirst()
                            .orElseThrow(() -> new AssertionError("Singleplayer client has no server player"));
                    ServerLevel level = (ServerLevel) player.level();
                    BlockState state = OritechFabricContent.SMART_SPLITTER_BLOCK.defaultBlockState()
                            .setValue(FabricPaintableBlock.COLOR, splitterColor);
                    level.setBlockAndUpdate(modelPos, state);
                    return true;
                });
                context.waitTicks(4);
                context.runOnClient(minecraft -> {
                    if (minecraft.level == null) {
                        throw new AssertionError("Client level is unavailable during Smart Splitter base render");
                    }
                    BlockState state = minecraft.level.getBlockState(modelPos);
                    if (!state.is(OritechFabricContent.SMART_SPLITTER_BLOCK)
                            || state.getValue(FabricPaintableBlock.COLOR) != splitterColor) {
                        throw new AssertionError("Client did not receive Smart Splitter color "
                                + splitterColor.getSerializedName());
                    }
                    for (Direction direction : new Direction[] {
                            Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST
                    }) {
                        if (SmartSplitterBlock.getSideMode(state, direction) != SmartSplitterBlock.SideMode.CLOSED) {
                            throw new AssertionError("A base color frame must have all four side overlays closed");
                        }
                    }
                });
                String frameName = "oritech-smart-splitter-base-" + splitterColor.getSerializedName();
                publishScreenshot(context.takeScreenshot(frameName), frameName);
            }

            // Compare every horizontal side's INPUT/OUTPUT overlay separately. Only the
            // selected side changes; all other properties stay CLOSED and the camera is fixed.
            for (Direction direction : new Direction[] {
                    Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST
            }) {
                for (SmartSplitterBlock.SideMode sideMode : new SmartSplitterBlock.SideMode[] {
                        SmartSplitterBlock.SideMode.INPUT, SmartSplitterBlock.SideMode.OUTPUT
                }) {
                    singleplayer.getServer().computeOnServer(server -> {
                        ServerPlayer player = server.getPlayerList().getPlayers().stream()
                                .findFirst()
                                .orElseThrow(() -> new AssertionError("Singleplayer client has no server player"));
                        ServerLevel level = (ServerLevel) player.level();
                        BlockState state = SmartSplitterBlock.setSideMode(
                                OritechFabricContent.SMART_SPLITTER_BLOCK.defaultBlockState()
                                        .setValue(FabricPaintableBlock.COLOR, FabricPaintableBlock.ColorVariant.ORANGE),
                                direction,
                                sideMode);
                        level.setBlockAndUpdate(modelPos, state);

                        // Move the real client camera to the face being tested. Without this,
                        // EAST/SOUTH/WEST overlays are on the hidden sides of the model and a
                        // north-facing screenshot can only verify that those blockstates synced.
                        float yaw = direction.getOpposite().toYRot();
                        double cameraX = modelPos.getX() + 0.5 + direction.getStepX() * 4.0;
                        double cameraY = modelPos.getY() - 1.12;
                        double cameraZ = modelPos.getZ() + 0.5 + direction.getStepZ() * 4.0;
                        player.setPos(cameraX, cameraY, cameraZ);
                        player.setYRot(yaw);
                        player.setYHeadRot(yaw);
                        player.yHeadRotO = yaw;
                        player.setXRot(0.0F);
                        player.setOldPosAndRot();
                        return new double[] {cameraX, cameraY, cameraZ, yaw};
                    });
                    double[] cameraPose = singleplayer.getServer().computeOnServer(server -> {
                        ServerPlayer player = server.getPlayerList().getPlayers().stream()
                                .findFirst()
                                .orElseThrow(() -> new AssertionError("Singleplayer client has no server player"));
                        return new double[] {
                                player.getX(), player.getY(), player.getZ(), player.getYRot()
                        };
                    });
                    context.runOnClient(minecraft -> {
                        if (minecraft.player == null) {
                            throw new AssertionError("Local client player is unavailable during Smart Splitter side render");
                        }
                        var cameraPlayer = minecraft.player;
                        cameraPlayer.setPos(cameraPose[0], cameraPose[1], cameraPose[2]);
                        cameraPlayer.setYRot((float) cameraPose[3]);
                        cameraPlayer.setYHeadRot((float) cameraPose[3]);
                        cameraPlayer.yHeadRotO = (float) cameraPose[3];
                        cameraPlayer.setXRot(0.0F);
                        cameraPlayer.setOldPosAndRot();

                        Vec3 toBlock = Vec3.atCenterOf(modelPos)
                                .subtract(cameraPlayer.getEyePosition(1.0F)).normalize();
                        Vec3 view = cameraPlayer.getViewVector(1.0F).normalize();
                        if (view.dot(toBlock) < 0.98) {
                            throw new AssertionError("Local camera is not facing the Smart Splitter "
                                    + direction.getName() + " side");
                        }
                    });
                    context.waitTicks(10);
                    context.runOnClient(minecraft -> {
                        if (minecraft.level == null) {
                            throw new AssertionError("Client level is unavailable during Smart Splitter side render");
                        }
                        BlockState state = minecraft.level.getBlockState(modelPos);
                        if (!state.is(OritechFabricContent.SMART_SPLITTER_BLOCK)
                                || state.getValue(FabricPaintableBlock.COLOR) != FabricPaintableBlock.ColorVariant.ORANGE
                                || SmartSplitterBlock.getSideMode(state, direction) != sideMode) {
                            throw new AssertionError("Client did not receive Smart Splitter "
                                    + direction.getName() + " " + sideMode.getSerializedName() + " state");
                        }
                        for (Direction other : new Direction[] {
                                Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST
                        }) {
                            if (other != direction
                                    && SmartSplitterBlock.getSideMode(state, other) != SmartSplitterBlock.SideMode.CLOSED) {
                                throw new AssertionError("A directional overlay frame must leave the other three sides closed");
                            }
                        }
                    });
                    String frameName = "oritech-smart-splitter-side-" + direction.getName()
                            + "-" + sideMode.getSerializedName();
                    publishScreenshot(context.takeScreenshot(frameName), frameName);
                }
            }
            // Earlier solar-panel coverage deliberately leaves the world at night.
            // Reset the scene to a fixed clear noon so all nine paint variants are visually comparable.
            singleplayer.getServer().computeOnServer(server -> {
                ServerPlayer player = server.getPlayerList().getPlayers().stream()
                        .findFirst()
                        .orElseThrow(() -> new AssertionError("Singleplayer client has no server player"));
                ServerLevel level = (ServerLevel) player.level();
                var source = server.createCommandSourceStack().withLevel(level);
                server.getCommands().performPrefixedCommand(source, "time set 6000");
                server.getCommands().performPrefixedCommand(source, "weather clear");
                return null;
            });
            context.waitTicks(3);
            singleplayer.getClientLevel().waitForChunksRender();

            // Build the real seven-core Fragment Forge structure through its normal assembly lifecycle.
            BlockPos forgePos = modelPos.west(2);
            BlockPos interactionCorePos = forgePos.above();
            BlockPos addonPos = singleplayer.getServer().computeOnServer(server -> {
                ServerPlayer player = server.getPlayerList().getPlayers().stream()
                        .findFirst()
                        .orElseThrow(() -> new AssertionError("Singleplayer client has no server player"));
                ServerLevel level = (ServerLevel) player.level();
                level.setBlockAndUpdate(forgePos, OritechFabricContent.FRAGMENT_FORGE_BLOCK.defaultBlockState());
                FragmentForgeBlockEntity forge = (FragmentForgeBlockEntity) level.getBlockEntity(forgePos);
                BlockPos socket = forge.getPotentialYieldAddonPositions().get(2);
                level.setBlockAndUpdate(socket, OritechFabricContent.MACHINE_YIELD_ADDON_BLOCK.defaultBlockState()
                        .setValue(FabricMachineYieldAddonBlock.FACING, Direction.WEST)
                        .setValue(FabricPaintableBlock.COLOR, FabricPaintableBlock.ColorVariant.SCULK));
                List<BlockPos> requiredCorePositions = forge.getRequiredCorePositions();
                if (requiredCorePositions.size() != 7) {
                    throw new AssertionError("Fragment Forge did not expose exactly seven core positions");
                }
                for (BlockPos corePos : requiredCorePositions) {
                    level.setBlockAndUpdate(corePos, OritechFabricContent.MACHINE_CORE_BLOCK.defaultBlockState());
                }
                if (!forge.assembleMultiblock(level)) {
                    throw new AssertionError("Fragment Forge did not assemble its seven-core visual test structure");
                }
                FabricMachineCoreBlockEntity core = (FabricMachineCoreBlockEntity) level.getBlockEntity(interactionCorePos);
                if (core == null || !core.getControllerPos().equals(forgePos)
                        || !level.getBlockState(interactionCorePos).getValue(FabricMachineCoreBlock.USED)) {
                    throw new AssertionError("The assembled Machine Core did not receive its persisted controller link");
                }
                if (!forge.getConnectedPaintableAddons().contains(socket)) {
                    throw new AssertionError("Fragment Forge did not discover the connected Yield Addon");
                }
                return socket;
            });
            singleplayer.getClientLevel().waitForChunksRender();

            Item[] paintItems = {
                    OritechFabricContent.ORANGE_PAINT_ITEM,
                    OritechFabricContent.DIAMOND_PAINT_ITEM,
                    OritechFabricContent.CAMO_PAINT_ITEM,
                    OritechFabricContent.FLUXITE_PAINT_ITEM,
                    OritechFabricContent.WHITE_PAINT_ITEM,
                    OritechFabricContent.INDUSTRIAL_PAINT_ITEM,
                    OritechFabricContent.NETHERITE_PAINT_ITEM,
                    OritechFabricContent.REDSTONE_PAINT_ITEM,
                    OritechFabricContent.SCULK_PAINT_ITEM
            };
            for (int i = 0; i < paintItems.length; i++) {
                Item paint = paintItems[i];
                FabricPaintableBlock.ColorVariant variant = FabricPaintableBlock.ColorVariant.values()[i];
                singleplayer.getServer().computeOnServer(server -> {
                    ServerPlayer player = server.getPlayerList().getPlayers().stream()
                            .findFirst()
                            .orElseThrow(() -> new AssertionError("Singleplayer client has no server player"));
                    ServerLevel level = (ServerLevel) player.level();
                    player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new ItemStack(paint, 2));
                    var hit = new net.minecraft.world.phys.BlockHitResult(
                            Vec3.atCenterOf(interactionCorePos), Direction.UP, interactionCorePos, false);
                    var result = paint.useOn(new net.minecraft.world.item.context.UseOnContext(
                            player, net.minecraft.world.InteractionHand.MAIN_HAND, hit));
                    if (result != net.minecraft.world.InteractionResult.SUCCESS
                            || level.getBlockState(addonPos).getValue(FabricPaintableBlock.COLOR) != variant
                            || player.getItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND).getCount() != 1) {
                        throw new AssertionError("Color Cartridge did not propagate "
                                + variant.getSerializedName() + " through the Machine Core controller link");
                    }
                    return null;
                });
                context.waitTicks(6);
                context.runOnClient(minecraft -> {
                    if (minecraft.level == null) {
                        throw new AssertionError("Client level is unavailable during machine yield addon render");
                    }
                    BlockState state = minecraft.level.getBlockState(addonPos);
                    if (!state.is(OritechFabricContent.MACHINE_YIELD_ADDON_BLOCK)
                            || state.getValue(FabricPaintableBlock.COLOR) != variant) {
                        throw new AssertionError("Client did not receive machine yield addon color "
                                + variant.getSerializedName());
                    }
                });
                String frameName = "oritech-machine-yield-addon-" + variant.getSerializedName();
                publishScreenshot(context.takeScreenshot(frameName), frameName);
            }
        }
        runTransparentPipeVisualTest(context);
        runFragmentForgePaintVisualTest(context);
        runFoundryPaintVisualTest(context);
    }


    private static void runFragmentForgePaintVisualTest(ClientGameTestContext context) {
        try (TestSingleplayerContext singleplayer = context.worldBuilder().create()) {
            BlockPos[] positions = singleplayer.getServer().computeOnServer(server -> {
                ServerPlayer player = server.getPlayerList().getPlayers().stream()
                        .findFirst().orElseThrow(() -> new AssertionError("Fragment Forge visual scene has no player"));
                ServerLevel level = (ServerLevel) player.level();
                BlockPos forgePos = player.blockPosition().relative(Direction.NORTH, 8);
                level.setBlockAndUpdate(forgePos.below(), Blocks.STONE.defaultBlockState());
                level.setBlockAndUpdate(forgePos, OritechFabricContent.FRAGMENT_FORGE_BLOCK.defaultBlockState()
                        .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH));
                FragmentForgeBlockEntity forge = (FragmentForgeBlockEntity) level.getBlockEntity(forgePos);
                BlockPos addonPos = forge.getPotentialYieldAddonPositions().get(2);
                level.setBlockAndUpdate(addonPos, OritechFabricContent.MACHINE_YIELD_ADDON_BLOCK.defaultBlockState()
                        .setValue(FabricMachineYieldAddonBlock.FACING, Direction.WEST)
                        .setValue(FabricPaintableBlock.COLOR, FabricPaintableBlock.ColorVariant.SCULK));
                for (BlockPos corePos : forge.getRequiredCorePositions()) {
                    level.setBlockAndUpdate(corePos, OritechFabricContent.MACHINE_CORE_BLOCK.defaultBlockState());
                }
                if (!forge.assembleMultiblock(level)) {
                    throw new AssertionError("Fragment Forge visual scene failed to assemble its seven original cores");
                }
                var source = server.createCommandSourceStack().withLevel(level);
                server.getCommands().performPrefixedCommand(source, "time set 6000");
                server.getCommands().performPrefixedCommand(source, "weather clear");
                player.setPos(forgePos.getX() + 0.5, forgePos.getY() + 1.2, forgePos.getZ() + 5.5);
                // Keep the full machine in frame while aiming just off the core selection outline.
                player.setYRot(175.0F);
                player.setYHeadRot(175.0F);
                player.yHeadRotO = 175.0F;
                player.setXRot(15.0F);
                player.setOldPosAndRot();
                return new BlockPos[] { forgePos, forgePos.above(), addonPos };
            });
            BlockPos forgePos = positions[0];
            BlockPos interactionCorePos = positions[1];
            BlockPos addonPos = positions[2];
            singleplayer.getClientLevel().waitForChunksRender();
            context.waitTicks(8);
            context.runOnClient(minecraft -> {
                if (minecraft.player == null || minecraft.level == null
                        || !(minecraft.level.getBlockEntity(forgePos) instanceof FragmentForgeBlockEntity)) {
                    throw new AssertionError("Fragment Forge renderer/BlockEntity is unavailable in the actual client");
                }
                Vec3 toForge = Vec3.atCenterOf(forgePos)
                        .subtract(minecraft.player.getEyePosition(1.0F)).normalize();
                    if (minecraft.player.getViewVector(1.0F).normalize().dot(toForge) < 0.97) {
                    throw new AssertionError("Fragment Forge visual camera is not aimed at the machine");
                }
            });

            Item[] paints = {
                    OritechFabricContent.ORANGE_PAINT_ITEM, OritechFabricContent.DIAMOND_PAINT_ITEM,
                    OritechFabricContent.CAMO_PAINT_ITEM, OritechFabricContent.FLUXITE_PAINT_ITEM,
                    OritechFabricContent.WHITE_PAINT_ITEM, OritechFabricContent.INDUSTRIAL_PAINT_ITEM,
                    OritechFabricContent.NETHERITE_PAINT_ITEM, OritechFabricContent.REDSTONE_PAINT_ITEM,
                    OritechFabricContent.SCULK_PAINT_ITEM
            };
            for (int i = 0; i < paints.length; i++) {
                Item paint = paints[i];
                FabricPaintableBlock.ColorVariant variant = FabricPaintableBlock.ColorVariant.values()[i];
                singleplayer.getServer().computeOnServer(server -> {
                    ServerPlayer player = server.getPlayerList().getPlayers().stream()
                            .findFirst().orElseThrow(() -> new AssertionError("Fragment Forge client player disappeared"));
                    ServerLevel level = (ServerLevel) player.level();
                    player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new ItemStack(paint, 2));
                    var hit = new net.minecraft.world.phys.BlockHitResult(
                            Vec3.atCenterOf(interactionCorePos), Direction.UP, interactionCorePos, false);
                    var result = paint.useOn(new net.minecraft.world.item.context.UseOnContext(
                            player, net.minecraft.world.InteractionHand.MAIN_HAND, hit));
                    FragmentForgeBlockEntity forge = (FragmentForgeBlockEntity) level.getBlockEntity(forgePos);
                    if (result != net.minecraft.world.InteractionResult.SUCCESS
                            || forge.getCurrentColor() != variant
                            || level.getBlockState(addonPos).getValue(FabricPaintableBlock.COLOR) != variant
                            || player.getItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND).getCount() != 1) {
                        throw new AssertionError("Cartridge did not paint both Fragment Forge and connected Yield Addon: "
                                + variant.getSerializedName());
                    }
                    return null;
                });
                context.waitTicks(6);
                context.runOnClient(minecraft -> {
                    if (minecraft.level == null
                            || !(minecraft.level.getBlockEntity(forgePos) instanceof FragmentForgeBlockEntity forge)
                            || forge.getCurrentColor() != variant
                            || !minecraft.level.getBlockState(addonPos).is(OritechFabricContent.MACHINE_YIELD_ADDON_BLOCK)
                            || minecraft.level.getBlockState(addonPos).getValue(FabricPaintableBlock.COLOR) != variant) {
                        throw new AssertionError("Client did not receive Fragment Forge/addon color "
                                + variant.getSerializedName());
                    }
                });
                // GUST particles are part of the original cartridge effect; let them clear so the
                // comparison frame measures the baked machine texture rather than transient FX.
                context.waitTicks(30);
                context.runOnClient(minecraft -> minecraft.getToastManager().clear());
                String frameName = "oritech-fragment-forge-machine-" + variant.getSerializedName();
                publishScreenshot(context.takeScreenshot(frameName), frameName);
            }
        }
    }


    private static void runFoundryPaintVisualTest(ClientGameTestContext context) {
        try (TestSingleplayerContext singleplayer = context.worldBuilder().create()) {
            BlockPos foundryPos = singleplayer.getServer().computeOnServer(server -> {
                ServerPlayer player = server.getPlayerList().getPlayers().stream().findFirst()
                        .orElseThrow(() -> new AssertionError("Foundry visual scene has no player"));
                ServerLevel level = (ServerLevel) player.level();
                BlockPos pos = player.blockPosition().relative(Direction.NORTH, 8);
                level.setBlockAndUpdate(pos.below(), Blocks.STONE.defaultBlockState());
                // Match normal placement: the Foundry's front faces the player standing south of it.
                level.setBlockAndUpdate(pos, OritechFabricContent.FOUNDRY_BLOCK.defaultBlockState()
                        .setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING,
                                Direction.SOUTH));
                FoundryBlockEntity foundry = (FoundryBlockEntity) level.getBlockEntity(pos);
                if (foundry == null || !foundry.supportRecoloring()) {
                    throw new AssertionError("Foundry is missing its colorable BlockEntity contract");
                }
                foundry.assignColor(FabricPaintableBlock.ColorVariant.SCULK);

                for (BlockPos corePos : foundry.getRequiredCorePositions()) {
                    level.setBlockAndUpdate(corePos, OritechFabricContent.MACHINE_CORE_BLOCK.defaultBlockState());
                }
                BlockPos addonPos = foundry.getPotentialYieldAddonPositions().get(0);
                level.setBlockAndUpdate(addonPos, OritechFabricContent.MACHINE_YIELD_ADDON_BLOCK.defaultBlockState());
                if (!foundry.assembleMultiblock(level)) {
                    throw new AssertionError("Foundry visual scene could not assemble its original three Machine Cores");
                }
                if (foundry.getConnectedCorePositions().size() != 3
                        || foundry.getConnectedPaintableAddons().size() != 1
                        || !level.getBlockState(addonPos).getValue(FabricMachineYieldAddonBlock.ADDON_USED)) {
                    throw new AssertionError("Foundry visual scene did not link its cores and Yield Addon");
                }

                var source = server.createCommandSourceStack().withLevel(level);
                server.getCommands().performPrefixedCommand(source, "time set 6000");
                server.getCommands().performPrefixedCommand(source, "weather clear");
                player.setPos(pos.getX() + 0.5, pos.getY() + 1.2, pos.getZ() + 5.5);
                player.setYRot(175.0F);
                player.setYHeadRot(175.0F);
                player.yHeadRotO = 175.0F;
                player.setXRot(15.0F);
                player.setOldPosAndRot();
                return pos;
            });
            // SOUTH-facing Foundry: first core socket is west, first addon socket is east.
            BlockPos interactionCorePos = foundryPos.offset(-1, 0, 0);
            BlockPos addonPos = foundryPos.offset(1, 0, 0);
            singleplayer.getClientLevel().waitForChunksRender();
            context.waitTicks(8);
            context.runOnClient(minecraft -> {
                if (minecraft.player == null || minecraft.level == null
                        || !(minecraft.level.getBlockEntity(foundryPos) instanceof FoundryBlockEntity foundry)
                        || !minecraft.level.getBlockState(foundryPos).getValue(FoundryBlock.ASSEMBLED)
                        || minecraft.level.getBlockState(foundryPos).getValue(
                                net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING)
                                != Direction.SOUTH
                        || foundry.getConnectedCorePositions().size() != 3
                        || foundry.getConnectedPaintableAddons().size() != 1) {
                    throw new AssertionError("Assembled Foundry controller links are unavailable in the real client");
                }
                if (!minecraft.level.getBlockState(interactionCorePos).getValue(FabricMachineCoreBlock.USED)) {
                    throw new AssertionError("The Foundry interaction core did not synchronize as USED");
                }
                Vec3 toFoundry = Vec3.atCenterOf(foundryPos)
                        .subtract(minecraft.player.getEyePosition(1.0F)).normalize();
                if (minecraft.player.getViewVector(1.0F).normalize().dot(toFoundry) < 0.97) {
                    throw new AssertionError("Foundry visual camera is not aimed at the machine model");
                }
            });

            Item[] paints = {
                    OritechFabricContent.ORANGE_PAINT_ITEM, OritechFabricContent.DIAMOND_PAINT_ITEM,
                    OritechFabricContent.CAMO_PAINT_ITEM, OritechFabricContent.FLUXITE_PAINT_ITEM,
                    OritechFabricContent.WHITE_PAINT_ITEM, OritechFabricContent.INDUSTRIAL_PAINT_ITEM,
                    OritechFabricContent.NETHERITE_PAINT_ITEM, OritechFabricContent.REDSTONE_PAINT_ITEM,
                    OritechFabricContent.SCULK_PAINT_ITEM
            };
            for (int i = 0; i < paints.length; i++) {
                Item paint = paints[i];
                FabricPaintableBlock.ColorVariant variant = FabricPaintableBlock.ColorVariant.values()[i];
                singleplayer.getServer().computeOnServer(server -> {
                    ServerPlayer player = server.getPlayerList().getPlayers().stream().findFirst()
                            .orElseThrow(() -> new AssertionError("Foundry visual player disappeared"));
                    ServerLevel level = (ServerLevel) player.level();
                    player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new ItemStack(paint, 2));
                    var hit = new net.minecraft.world.phys.BlockHitResult(
                            Vec3.atCenterOf(interactionCorePos), Direction.UP, interactionCorePos, false);
                    var result = paint.useOn(new net.minecraft.world.item.context.UseOnContext(
                            player, net.minecraft.world.InteractionHand.MAIN_HAND, hit));
                    FoundryBlockEntity foundry = (FoundryBlockEntity) level.getBlockEntity(foundryPos);
                    BlockState addonState = level.getBlockState(addonPos);
                    if (result != net.minecraft.world.InteractionResult.SUCCESS
                            || foundry.getCurrentColor() != variant
                            || addonState.getValue(FabricPaintableBlock.COLOR) != variant
                            || player.getItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND).getCount() != 1) {
                        throw new AssertionError("Painting the USED Foundry core did not propagate "
                                + variant.getSerializedName() + " to the machine and addon");
                    }
                    return null;
                });
                context.waitTicks(6);
                context.runOnClient(minecraft -> {
                    if (minecraft.level == null
                            || !(minecraft.level.getBlockEntity(foundryPos) instanceof FoundryBlockEntity foundry)
                            || foundry.getCurrentColor() != variant
                            || minecraft.level.getBlockState(addonPos).getValue(FabricPaintableBlock.COLOR) != variant) {
                        throw new AssertionError("Client did not receive Foundry/addon color " + variant.getSerializedName());
                    }
                });
                context.waitTicks(30);
                context.runOnClient(minecraft -> minecraft.getToastManager().clear());
                String frameName = "oritech-foundry-machine-" + variant.getSerializedName();
                publishScreenshot(context.takeScreenshot(frameName), frameName);
            }

            // The paint loop ends on SCULK. Restore ORANGE before comparing the
            // tonelle faces so both oblique diagnostic frames match the reference.
            singleplayer.getServer().computeOnServer(server -> {
                ServerPlayer player = server.getPlayerList().getPlayers().stream().findFirst()
                        .orElseThrow(() -> new AssertionError("Foundry visual player disappeared before tonelle capture"));
                player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,
                        new ItemStack(OritechFabricContent.ORANGE_PAINT_ITEM, 1));
                var hit = new net.minecraft.world.phys.BlockHitResult(
                        Vec3.atCenterOf(interactionCorePos), Direction.UP, interactionCorePos, false);
                var result = OritechFabricContent.ORANGE_PAINT_ITEM.useOn(
                        new net.minecraft.world.item.context.UseOnContext(
                                player, net.minecraft.world.InteractionHand.MAIN_HAND, hit));
                FoundryBlockEntity foundry = (FoundryBlockEntity) player.level().getBlockEntity(foundryPos);
                if (result != net.minecraft.world.InteractionResult.SUCCESS
                        || foundry.getCurrentColor() != FabricPaintableBlock.ColorVariant.ORANGE) {
                    throw new AssertionError("Could not restore orange Foundry before tonelle diagnostic");
                }
                return null;
            });
            context.waitTicks(8);
            context.runOnClient(minecraft -> {
                if (minecraft.level == null
                        || !(minecraft.level.getBlockEntity(foundryPos) instanceof FoundryBlockEntity foundry)
                        || foundry.getCurrentColor() != FabricPaintableBlock.ColorVariant.ORANGE
                        || minecraft.level.getBlockState(addonPos).getValue(FabricPaintableBlock.COLOR)
                                != FabricPaintableBlock.ColorVariant.ORANGE) {
                    throw new AssertionError("Orange Foundry/addon state did not synchronize before tonelle captures");
                }
                minecraft.getToastManager().clear();
            });

            // Tonelle is a zero-X-thickness YZ plane. Capture close 3/4 views from
            // both sides with the same orange finish as the reference screenshot.
            captureFoundryObliqueView(singleplayer, context, foundryPos,
                    foundryPos.getX() + 1.2, foundryPos.getZ() + 4.0,
                    163.0F, "oritech-foundry-tonelle-south-east");
            captureFoundryObliqueView(singleplayer, context, foundryPos,
                    foundryPos.getX() - 1.2, foundryPos.getZ() + 4.0,
                    -163.0F, "oritech-foundry-tonelle-south-west");
        }
    }

    private static void captureFoundryObliqueView(
            TestSingleplayerContext singleplayer,
            ClientGameTestContext context,
            BlockPos foundryPos,
            double cameraX,
            double cameraZ,
            float yaw,
            String frameName
    ) {
        double[] cameraPose = singleplayer.getServer().computeOnServer(server -> {
            ServerPlayer player = server.getPlayerList().getPlayers().stream().findFirst()
                    .orElseThrow(() -> new AssertionError("Foundry oblique camera player disappeared"));
            double cameraY = foundryPos.getY() + 1.2;
            player.setPos(cameraX, cameraY, cameraZ);
            player.setYRot(yaw);
            player.setYHeadRot(yaw);
            player.yHeadRotO = yaw;
            player.setXRot(15.0F);
            player.setOldPosAndRot();
            return new double[] {cameraX, cameraY, cameraZ, yaw};
        });
        // Match the proven Smart Splitter visual-test path: update the authoritative
        // player pose, then place the integrated client's camera at the same pose.
        // Updating only ServerPlayer leaves the TestSingleplayerContext camera fixed.
        context.runOnClient(minecraft -> {
            if (minecraft.player == null || minecraft.level == null) {
                throw new AssertionError("Foundry oblique camera has no client world/player");
            }
            var cameraPlayer = minecraft.player;
            cameraPlayer.setPos(cameraPose[0], cameraPose[1], cameraPose[2]);
            cameraPlayer.setYRot((float) cameraPose[3]);
            cameraPlayer.setYHeadRot((float) cameraPose[3]);
            cameraPlayer.yHeadRotO = (float) cameraPose[3];
            cameraPlayer.setXRot(15.0F);
            cameraPlayer.setOldPosAndRot();
            Vec3 toFoundry = Vec3.atCenterOf(foundryPos)
                    .subtract(cameraPlayer.getEyePosition(1.0F)).normalize();
            if (cameraPlayer.getViewVector(1.0F).normalize().dot(toFoundry) < 0.97) {
                throw new AssertionError("Foundry oblique camera is not aimed at the machine: " + frameName);
            }
        });
        singleplayer.getClientLevel().waitForChunksRender();
        context.waitTicks(10);
        publishScreenshot(context.takeScreenshot(frameName), frameName);
    }

    private static void runTransparentPipeVisualTest(ClientGameTestContext context) {
        try (TestSingleplayerContext pipeScene = context.worldBuilder().create()) {
            pipeScene.getClientLevel().waitForChunksRender();
            BlockPos[] positions = pipeScene.getServer().computeOnServer(server -> {
                ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
                ServerLevel level = (ServerLevel) player.level();
                BlockPos playerPosition = player.blockPosition();
                int chunkBaseX = Math.floorDiv(playerPosition.getX(), 16) * 16;
                int chunkBaseZ = Math.floorDiv(playerPosition.getZ(), 16) * 16;
                // Keep the entire pipe scene in the player's currently tracked chunk
                // so the chunk-tracking payload is delivered during this same test tick.
                BlockPos sourceMachine = new BlockPos(
                        chunkBaseX + 2, playerPosition.getY(), chunkBaseZ + 2);
                BlockPos sourcePipePos = sourceMachine.east();
                BlockPos firstMiddlePipe = sourceMachine.offset(2, 0, 0);
                BlockPos secondMiddlePipe = sourceMachine.offset(3, 0, 0);
                BlockPos destinationPipePos = sourceMachine.offset(4, 0, 0);
                BlockPos destinationMachine = sourceMachine.offset(5, 0, 0);

                level.setBlockAndUpdate(sourceMachine, Blocks.BARREL.defaultBlockState());
                level.setBlockAndUpdate(destinationMachine, Blocks.BARREL.defaultBlockState());
                ItemPipeBlock transparentPipe = (ItemPipeBlock) OritechFabricContent.TRANSPARENT_ITEM_PIPE_BLOCK;
                level.setBlockAndUpdate(sourcePipePos,
                        transparentPipe.getPlacementState(level, sourcePipePos));
                level.setBlockAndUpdate(firstMiddlePipe,
                        transparentPipe.getPlacementState(level, firstMiddlePipe));
                level.setBlockAndUpdate(secondMiddlePipe,
                        transparentPipe.getPlacementState(level, secondMiddlePipe));
                level.setBlockAndUpdate(destinationPipePos,
                        transparentPipe.getPlacementState(level, destinationPipePos));

                if (!level.getBlockState(sourcePipePos).is(
                        OritechFabricContent.TRANSPARENT_ITEM_PIPE_CONNECTION_BLOCK)
                        || !level.getBlockState(firstMiddlePipe).is(
                        OritechFabricContent.TRANSPARENT_ITEM_PIPE_BLOCK)
                        || !level.getBlockState(secondMiddlePipe).is(
                        OritechFabricContent.TRANSPARENT_ITEM_PIPE_BLOCK)
                        || !level.getBlockState(destinationPipePos).is(
                        OritechFabricContent.TRANSPARENT_ITEM_PIPE_CONNECTION_BLOCK)) {
                    throw new AssertionError("The complete animation route did not promote to transparent pipe variants");
                }
                if (!(level.getBlockEntity(sourceMachine) instanceof BarrelBlockEntity source)
                        || !(level.getBlockEntity(destinationMachine) instanceof BarrelBlockEntity destination)
                        || !(level.getBlockEntity(sourcePipePos) instanceof ItemPipeBlockEntity sourcePipe)) {
                    throw new AssertionError("Transparent Item Pipe visual scene is missing an inventory or source interface");
                }

                // Return the fully placed scene first. The client must receive the
                // chunk's block states and BlockEntities before the server emits the
                // one-shot visual payload, otherwise the client receiver can race the
                // chunk update and legitimately discard a payload for an unknown BE.
                return new BlockPos[] { sourceMachine, sourcePipePos, destinationPipePos, destinationMachine };
            });

            context.runOnClient(client -> {
                if (client.player == null) throw new AssertionError("Transparent Item Pipe scene has no client player");
                BlockPos pipe = positions[1];
                client.player.setPos(pipe.getX() + 2.5, pipe.getY() + 1.5, pipe.getZ() + 6.5);
                client.player.setYRot(180.0F);
                client.player.setYHeadRot(180.0F);
                client.player.setXRot(23.0F);
                client.player.setOldPosAndRot();
            });
            context.waitTicks(10);
            context.runOnClient(client -> {
                if (client.level == null
                        || !client.level.getBlockState(positions[1]).is(
                        OritechFabricContent.TRANSPARENT_ITEM_PIPE_CONNECTION_BLOCK)
                        || !(client.level.getBlockEntity(positions[1]) instanceof ItemPipeBlockEntity)) {
                    throw new AssertionError("Transparent pipe interface BlockEntity was not synchronized before transfer");
                }
            });
            pipeScene.getServer().computeOnServer(server -> {
                ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
                ServerLevel level = (ServerLevel) player.level();
                if (!(level.getBlockEntity(positions[0]) instanceof BarrelBlockEntity source)
                        || !(level.getBlockEntity(positions[3]) instanceof BarrelBlockEntity destination)
                        || !(level.getBlockEntity(positions[1]) instanceof ItemPipeBlockEntity sourcePipe)) {
                    throw new AssertionError("Transparent Item Pipe visual scene lost an inventory or source interface");
                }
                ItemPipeConnectionBlock transparentInterface =
                        (ItemPipeConnectionBlock) OritechFabricContent.TRANSPARENT_ITEM_PIPE_CONNECTION_BLOCK;
                if (!transparentInterface.toggleExtractSide(level, positions[1], Direction.WEST)) {
                    throw new AssertionError("Could not set the transparent source interface to EXTRACT");
                }
                source.setItem(0, new ItemStack(Items.IRON_INGOT, 8));
                long cycleTime = Math.floorMod(positions[1].hashCode(),
                        ItemPipeBlockEntity.TRANSFER_INTERVAL_TICKS);
                sourcePipe.serverTick(level, cycleTime);
                if (!source.getItem(0).isEmpty() || destination.getItem(0).getCount() != 8) {
                    throw new AssertionError("The real pipe transaction did not deliver eight iron ingots");
                }
                return null;
            });
            int previousFrameAge = 0;
            int frameNumber = 1;
            // Capture the item across the full transparent route before destination delivery.
            for (int frameAge : new int[] { 6, 8, 10, 12 }) {
                context.waitTicks(frameAge - previousFrameAge);
                previousFrameAge = frameAge;
                context.runOnClient(client -> {
                    if (client.level == null) {
                        throw new AssertionError("Client level is unavailable for pipe visual validation");
                    }
                    if (!client.level.getBlockState(positions[1]).is(
                            OritechFabricContent.TRANSPARENT_ITEM_PIPE_CONNECTION_BLOCK)) {
                        throw new AssertionError("The client did not receive the transparent source interface state");
                    }
                    if (!(client.level.getBlockEntity(positions[1]) instanceof ItemPipeBlockEntity pipe)
                            || pipe.getActiveTransfers().isEmpty()) {
                        throw new AssertionError("No server-authoritative moving-item payload reached the transparent pipe");
                    }
                    ItemPipeBlockEntity.ActiveTransfer active = pipe.getActiveTransfers().getFirst();
                    if (!active.stack().is(Items.IRON_INGOT)
                            || !active.path().getFirst().equals(positions[0])
                            || !active.path().getLast().equals(positions[3])) {
                        throw new AssertionError("Moving-item payload did not preserve its stack and endpoint route");
                    }
                    int renderedPathLength = 0;
                    for (int index = 1; index < active.path().size(); index++) {
                        renderedPathLength += active.path().get(index - 1).distManhattan(active.path().get(index));
                    }
                    if (active.pathLength() != renderedPathLength || active.pathLength() < 5) {
                        throw new AssertionError("Moving-item payload path length does not match the original edge-distance contract");
                    }
                    double elapsed = client.level.getGameTime() - active.startedAt();
                    if (elapsed < 0 || elapsed >= Math.pow(active.pathLength() * 32.0, 0.6)) {
                        throw new AssertionError("Moving item was not active at the expected animation frame");
                    }
                });
                String frameName = "oritech-item-pipe-transparent-transport-frame-" + frameNumber++;
                publishScreenshot(context.takeScreenshot(frameName), frameName);
            }
        }
    }

    private static void clickButton(ClientGameTestContext context, int buttonY) {
        double[] cursor = context.computeOnClient(client -> {
            int guiWidth = client.getWindow().getGuiScaledWidth();
            int guiHeight = client.getWindow().getGuiScaledHeight();
            double scaleX = client.getWindow().getWidth() / (double) guiWidth;
            double scaleY = client.getWindow().getHeight() / (double) guiHeight;
            int left = (guiWidth - 176) / 2;
            int top = (guiHeight - 166) / 2;
            return new double[] {
                    (left + 83 + 42) * scaleX,
                    (top + buttonY + 9) * scaleY
            };
        });
        context.getInput().setCursorPos(cursor[0], cursor[1]);
        context.getInput().pressMouse(0);
        context.waitTick();
    }

    private static void publishScreenshot(Path source, String name) {
        Path directory = Path.of(System.getProperty(
                "oritech.visual.screenshotDirectory",
                Path.of("build", "client-test-artifacts", "screenshots").toAbsolutePath().toString()));
        Path destination = directory.resolve(name + ".png");
        try {
            if (!Files.isRegularFile(source) || Files.size(source) == 0) {
                throw new IOException("Fabric did not produce a non-empty screenshot at " + source);
            }
            Files.createDirectories(directory);
            Files.copy(source, destination, StandardCopyOption.REPLACE_EXISTING);
            if (!Files.isRegularFile(destination) || Files.size(destination) == 0) {
                throw new IOException("Screenshot artifact copy is empty: " + destination);
            }
            System.out.println("[Oritech Client GameTest] Screenshot exported: "
                    + source.toAbsolutePath() + " -> " + destination.toAbsolutePath()
                    + " (" + Files.size(destination) + " bytes)");
        } catch (IOException exception) {
            throw new AssertionError("Failed to export " + name + " screenshot", exception);
        }
    }
}
