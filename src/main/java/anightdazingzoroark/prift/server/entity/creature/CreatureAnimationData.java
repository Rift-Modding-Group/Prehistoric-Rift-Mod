package anightdazingzoroark.prift.server.entity.creature;

import anightdazingzoroark.prift.server.entity.creature.CreatureLookHelper;

import anightdazingzoroark.prift.api.util.MathUtil;
import anightdazingzoroark.prift.api.creature.builder.CreatureMoveBuilder;
import anightdazingzoroark.prift.api.creature.builder.CreatureMoveChargeupBuilder;
import anightdazingzoroark.prift.server.effect.RiftParalysisEffect;
import anightdazingzoroark.riftlib.core.controller.AnimationController;
import anightdazingzoroark.riftlib.core.manager.AnimationDataEntityLiving;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import org.jetbrains.annotations.NotNull;

//anim data specifically for rift creatures
public class CreatureAnimationData extends AnimationDataEntityLiving {
    private long lastSyncedAttackMoveUseId = -1L;
    private float lastSyncedAttackPitch;

    public CreatureAnimationData(@NotNull RiftCreature creature) {
        super(creature);
    }

    @Override
    public void updateOnDataTick() {
        super.updateOnDataTick();
        if (this.getWorld() == null || this.getWorld().isRemote) return;
        double speed = RiftParalysisEffect.getSpeedMultiplier(this.getHolder());
        for (AnimationController<?, ?> controller : this.getAnimationControllers().values()) {
            if (controller.getName().startsWith("moveUse") || controller.getName().startsWith("blockBreak")) controller.setAnimationSpeed(speed);
        }
    }

    @Override
    @NotNull
    public NBTTagCompound getNBT() {
        NBTTagCompound data = super.getNBT();
        if (this.getHolder() instanceof RiftCreature creature && creature.getControllingPassenger() == null) {
            CreatureMoveBuilder move = creature.getCreatureLookHelper().getRiddenAimMove(creature.getCurrentMove());
            CreatureMoveChargeupBuilder charge = move == null ? null : move.getMoveChargeupBuilder();
            if (charge != null && charge.getCanLookWhileUsing() && move.getRiddenAimLocator() != null) {
                float[] bounds = move.getRiddenPitchBounds().apply(creature);
                float pitch = (float) Math.clamp(this.getVariable("head_attack_pitch"), bounds[0], bounds[1]);
                long moveUseId = creature.getCreatureMoves().getCurrentMoveUseId();
                float previousPitch = this.lastSyncedAttackMoveUseId == moveUseId ? this.lastSyncedAttackPitch : pitch;
                // RiftLibrary smooths this channel on the render clock, including updates arriving between ticks.
                NBTTagCompound headRotation = data.getCompoundTag("HeadRotation");
                headRotation.setFloat("Pitch", pitch);
                headRotation.setFloat("PreviousPitch", previousPitch);
                this.lastSyncedAttackMoveUseId = moveUseId;
                this.lastSyncedAttackPitch = pitch;
            }
        }
        return data;
    }

    /**
     * Uses a downward pitch for block breaking and bounded aim pitch for ray animations.
     * */
    @Override
    public float getHeadPitch(float partialTicks) {
        if (this.getHolder() instanceof RiftCreature creature) {
            if (creature.isBreakingBlocks()) return CreatureLookHelper.HEAD_PITCH_MAX;
            CreatureMoveBuilder move = creature.getCreatureLookHelper().getRiddenAimMove(creature.getCurrentMove());
            CreatureMoveChargeupBuilder charge = move == null ? null : move.getMoveChargeupBuilder();
            if (charge != null && charge.getCanLookWhileUsing()) {
                float[] bounds = move.getRiddenPitchBounds().apply(creature);
                if (creature.getControllingPassenger() instanceof EntityPlayer rider) {
                    float slopeLookResult = (float) MathUtil.slopeResult(
                            partialTicks, true, 0D, 1D,
                            rider.prevRotationPitch, rider.rotationPitch
                    );
                    return Math.clamp(slopeLookResult, bounds[0], bounds[1]);
                }
                if (move.getRiddenAimLocator() != null) {
                    if (this.getWorld() != null && this.getWorld().isRemote && this.isServerSynced()) {
                        return Math.clamp(super.getHeadPitch(partialTicks), bounds[0], bounds[1]);
                    }
                    return (float) Math.clamp(this.getVariable("head_attack_pitch"), bounds[0], bounds[1]);
                }
            }
        }
        return super.getHeadPitch(partialTicks);
    }
}
