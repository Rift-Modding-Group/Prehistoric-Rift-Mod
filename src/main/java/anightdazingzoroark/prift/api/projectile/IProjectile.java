package anightdazingzoroark.prift.api.projectile;

import anightdazingzoroark.prift.api.creature.ICreature;
import anightdazingzoroark.riftlib.nbtStorageUser.propertyValue.AbstractPropertyValue;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.SoundEvent;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Random;

/**
 * api version of RiftProjectile
 */
public interface IProjectile {
    World getEntityWorld();

    void playSound(@Nullable SoundEvent sound, @NotNull SoundCategory category, float volume, float pitch);

    Random getRNG();

    boolean isOnGround();

    BlockPos getPosition();

    Vec3d getPositionVector();

    @NotNull
    Vec3d getMotionVector();

    void stop();

    boolean isStopped();

    /** Launches from this projectile's position, retaining its shooter and original move. */
    void launchProjectile(@NotNull ProjectileBuilder builder, @NotNull Entity target, float velocity, float inaccuracy);

    void setDead();

    @Nullable
    ICreature getCreatureShooter();

    @Nullable
    EntityPlayer getPlayerShooter();

    <I extends AbstractPropertyValue<?>> I getProperty(@NotNull String key);

    <I> void setProperty(@NotNull String key, I value);
}
