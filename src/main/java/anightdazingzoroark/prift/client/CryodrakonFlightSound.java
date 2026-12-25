package anightdazingzoroark.prift.client;

import anightdazingzoroark.prift.api.util.MathUtil;
import anightdazingzoroark.prift.server.entity.creature.RiftCometDiveHelper;
import anightdazingzoroark.prift.server.entity.creature.RiftCometDiveHelper.Pose;
import anightdazingzoroark.prift.server.entity.creature.RiftCreature;
import anightdazingzoroark.riftlib.sounds.RiftLibLoopingSound;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.Entity;
import net.minecraft.util.SoundEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.jetbrains.annotations.NotNull;

@SideOnly(Side.CLIENT)
public class CryodrakonFlightSound extends RiftLibLoopingSound {
    @NotNull
    private final RiftCreature creature;
    @NotNull
    public final Mode mode;
    public final int startTick;

    public CryodrakonFlightSound(@NotNull RiftCreature creature, @NotNull SoundEvent sound, @NotNull Mode mode) {
        super(sound, creature.getSoundCategory(), () -> {
            // Center the warning on the listener so even directional subtitles can't reveal the strike.
            Entity listener = Minecraft.getMinecraft().getRenderViewEntity();
            if (mode == Mode.COMET && listener != null) return listener.getPositionEyes(1f);
            return creature.getPositionVector();
        }, () -> creature.isEntityAlive() && !creature.isSilent()
                && mode(creature.getCometPose(), creature.isSprinting()) == mode);
        this.creature = creature;
        this.mode = mode;
        this.startTick = creature.ticksExisted;
        // Use the flight distances below instead of Minecraft's 16-block cutoff.
        this.attenuationType = AttenuationType.NONE;
    }

    @NotNull
    public static Mode mode(@NotNull Pose pose, boolean sprinting) {
        return switch (pose) {
            case NORMAL -> sprinting ? Mode.SPRINT : Mode.SILENT;
            case ARRIVAL -> Mode.ARRIVAL;
            case WINDUP, ASCENT, SPRINT -> Mode.COMET;
            case WINK, LANDING -> Mode.SILENT;
        };
    }

    @Override
    public float getVolume() {
        Entity listener = Minecraft.getMinecraft().getRenderViewEntity();
        if (listener == null) return 0f;
        double distance = listener.getDistance(this.xPosF, this.yPosF, this.zPosF);
        return super.getVolume() * this.mode.volumeAt(distance);
    }

    @Override
    public float getPitch() {
        return super.getPitch() * pitchAt(this.creature.getCometPose(), this.creature.ticksExisted - this.startTick);
    }

    public static float pitchAt(@NotNull Pose pose, int elapsedTicks) {
        // Keep the same loop running as the wings fold and the launch accelerates.
        return switch (pose) {
            case WINDUP -> MathUtil.slopeResult(elapsedTicks, true, 0f, RiftCometDiveHelper.WINDUP_TICKS, 0.7f, 1.3f);
            case ASCENT -> MathUtil.slopeResult(elapsedTicks - RiftCometDiveHelper.WINDUP_TICKS, true, 0f, 5f, 1.3f, 1.6f);
            default -> 1f;
        };
    }

    public enum Mode {
        SILENT, SPRINT, ARRIVAL, COMET;

        public float volumeAt(double distance) {
            return switch (this) {
                case SILENT -> 0f;
                case SPRINT -> (float) MathUtil.slopeResult(distance, true, 8D, 64D, 0.65D, 0D);
                case ARRIVAL -> 0.8f;
                case COMET -> 1f;
            };
        }
    }
}
