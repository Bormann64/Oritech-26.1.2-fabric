package rearth.oritech.fabric;

import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;

/** Speed-sensitive looping minecart sound used while a player rides an Oritech cable. */
public final class FabricZiplineSoundInstance extends AbstractTickableSoundInstance {
    private final Player player;

    public FabricZiplineSoundInstance(Player player) {
        super(SoundEvents.MINECART_RIDING, SoundSource.PLAYERS, SoundInstance.createUnseededRandom());
        this.player = player;
        this.looping = true;
        this.delay = 0;
        this.volume = 0.1F;
        this.pitch = 0.5F;
        this.relative = false;
    }

    @Override
    public void tick() {
        if (!FabricClientZiplineHandler.isZiplining(player) || player.isRemoved()) {
            stop();
            return;
        }

        this.x = player.getX();
        this.y = player.getY() + 2.0;
        this.z = player.getZ();

        float speed = (float) player.getDeltaMovement().length();
        float targetPitch = Mth.clamp(speed / 1.5F, 0.5F, 1.8F);
        float targetVolume = Mth.clamp(speed * 0.6F, 0.0F, 0.8F);
        this.pitch = Mth.lerp(0.35F, this.pitch, targetPitch);
        this.volume = Mth.lerp(0.35F, this.volume, targetVolume);
    }
}
