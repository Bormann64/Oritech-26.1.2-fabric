package rearth.oritech.fabric;

import com.geckolib.GeckoLibConstants;
import com.geckolib.animatable.GeoAnimatable;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.state.KeyFrameEvent;
import com.geckolib.cache.animation.keyframeevent.SoundKeyframeData;
import com.geckolib.constant.DataTickets;
import com.geckolib.util.ClientUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;

/**
 * Plays GeckoLib sound keyframes for Oritech machines. Kept independent of the
 * NeoForge config classes so the Fabric source set can use the same keyframe data.
 */
public final class FabricMachineSoundHandler<A extends GeoAnimatable>
        implements AnimationController.KeyframeEventHandler<A, SoundKeyframeData> {
    private final Map<Identifier, Long> lastPlayedAt = new HashMap<>();

    @Override
    public void handle(KeyFrameEvent<A, SoundKeyframeData> event) {
        var level = ClientUtil.getLevel();
        if (level == null) return;

        var segments = event.keyframeData().getSound().split("\\|");
        var soundId = Identifier.read(segments[0]).getOrThrow();
        long gameTime = level.getGameTime();
        if (gameTime - lastPlayedAt.getOrDefault(soundId, 0L) < 30L) return;

        BuiltInRegistries.SOUND_EVENT.get(soundId).ifPresent(sound -> {
            var position = event.renderState().getOrDefaultGeckolibData(
                    DataTickets.POSITION,
                    event.renderState() instanceof EntityRenderState entityState
                            ? new Vec3(entityState.x, entityState.y, entityState.z)
                            : null);
            if (position == null) {
                GeckoLibConstants.LOGGER.warn(
                        "Sound keyframe had no position data for animatable: {}",
                        event.renderState().getOrDefaultGeckolibData(
                                DataTickets.ANIMATABLE_CLASS, GeoAnimatable.class).getName());
                return;
            }

            double distance = Math.sqrt(
                    Minecraft.getInstance().gameRenderer.getMainCamera().position().distanceToSqr(position));
            if (distance > 35.0) return;

            RandomSource random = level.getRandom();
            float volume = segments.length > 1 ? Float.parseFloat(segments[1]) : 1.0f;
            float pitch = segments.length > 2 ? Float.parseFloat(segments[2]) : 1.0f;
            volume *= getPitchRandomMultiplier(random);
            pitch *= getPitchRandomMultiplier(random);

            level.playLocalSound(
                    position.x, position.y, position.z, sound.value(),
                    SoundSource.BLOCKS, volume, pitch, false);
            lastPlayedAt.put(soundId, gameTime);
        });
    }

    private static float getPitchRandomMultiplier(RandomSource random) {
        return random.nextFloat() * 0.35f + 1.0f;
    }
}
