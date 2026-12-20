package rearth.oritech.fabric;

import net.minecraft.client.Minecraft;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Player;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Client-side looping audio and scrape sparks for local and server-synchronized zipline riders. */
public final class FabricClientZiplineEffects {
    private static final Map<UUID, FabricZiplineSoundInstance> ACTIVE_SOUNDS = new HashMap<>();

    private FabricClientZiplineEffects() {
    }

    public static void tick() {
        Minecraft minecraft = Minecraft.getInstance();
        var level = minecraft.level;
        if (level == null) {
            stopAllSounds();
            return;
        }

        Set<UUID> activePlayers = new HashSet<>();
        for (Player player : level.players()) {
            if (!FabricClientZiplineHandler.isZiplining(player)) continue;
            activePlayers.add(player.getUUID());
            startLoopingSoundIfNeeded(minecraft, player);
            spawnParticles(player);
        }

        Iterator<Map.Entry<UUID, FabricZiplineSoundInstance>> iterator = ACTIVE_SOUNDS.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<UUID, FabricZiplineSoundInstance> entry = iterator.next();
            if (!activePlayers.contains(entry.getKey()) || entry.getValue().isStopped()) {
                Minecraft.getInstance().getSoundManager().stop(entry.getValue());
                iterator.remove();
            }
        }
    }

    private static void startLoopingSoundIfNeeded(Minecraft minecraft, Player player) {
        FabricZiplineSoundInstance existing = ACTIVE_SOUNDS.get(player.getUUID());
        if (existing != null && !existing.isStopped()) return;

        FabricZiplineSoundInstance sound = new FabricZiplineSoundInstance(player);
        minecraft.getSoundManager().play(sound);
        ACTIVE_SOUNDS.put(player.getUUID(), sound);

        player.level().playLocalSound(player.getX(), player.getY(), player.getZ(),
                SoundEvents.IRON_TRAPDOOR_OPEN, player.getSoundSource(), 0.5F, 0.5F, false);
        player.level().playLocalSound(player.getX(), player.getY(), player.getZ(),
                SoundEvents.CHAIN_PLACE, player.getSoundSource(), 0.2F, 1.0F, false);
    }

    private static void spawnParticles(Player player) {
        var random = player.level().getRandom();
        double speed = player.getDeltaMovement().length();
        if (speed < 0.1 || random.nextFloat() >= speed / 2.0
                || !OritechFabricClientConfig.spawnParticle(random)) return;

        double wireY = player.getY() + FabricClientZiplineHandler.HANG_OFFSET + 0.38;
        var velocity = player.getDeltaMovement();
        player.level().addParticle(ParticleTypes.ELECTRIC_SPARK,
                player.getX(), wireY, player.getZ(),
                velocity.x + (random.nextFloat() - 0.5F) * 0.2F,
                velocity.y + random.nextFloat() * 0.2F,
                velocity.z + (random.nextFloat() - 0.5F) * 0.2F);

        if (random.nextFloat() > 0.85F) {
            player.level().playLocalSound(player.getX(), wireY, player.getZ(),
                    SoundEvents.CHAIN_HIT, player.getSoundSource(), 0.3F, 2.0F, false);
        }
    }

    private static void stopAllSounds() {
        Minecraft minecraft = Minecraft.getInstance();
        for (FabricZiplineSoundInstance sound : ACTIVE_SOUNDS.values()) {
            minecraft.getSoundManager().stop(sound);
        }
        ACTIVE_SOUNDS.clear();
    }
}
