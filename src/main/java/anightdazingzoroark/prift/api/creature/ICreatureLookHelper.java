package anightdazingzoroark.prift.api.creature;

import anightdazingzoroark.riftlib.core.snapshot.BoneSnapshot;
import anightdazingzoroark.riftlib.model.AnimatedLocator;
import anightdazingzoroark.riftlib.ray.RiftLibRay;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Map;

public interface ICreatureLookHelper {
    @NotNull
    RiftLibRay.RayPose getRayPose(@NotNull AnimatedLocator locator, @NotNull Map<String, BoneSnapshot> pose);

    void initializeRayLook(@Nullable Entity target, @NotNull String locatorName);

    void updateRayLook(@Nullable Entity target, @NotNull String locatorName);

    @NotNull
    LookPose getAttackLookPose();

    void captureHeadAttackLook();

    void captureClawAttackLook(@Nullable EntityLivingBase target);

    void captureTailAttackLook(@Nullable EntityLivingBase target);

    record LookPose(float pitch, float yaw) {}
}
