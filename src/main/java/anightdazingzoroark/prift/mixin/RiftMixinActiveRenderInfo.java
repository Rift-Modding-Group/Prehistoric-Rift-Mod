package anightdazingzoroark.prift.mixin;

import anightdazingzoroark.prift.client.CameraHandler;
import net.minecraft.client.renderer.ActiveRenderInfo;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ActiveRenderInfo.class)
public class RiftMixinActiveRenderInfo {
    @ModifyExpressionValue(
            method = "updateRenderInfo(Lnet/minecraft/entity/Entity;Z)V", remap = false,
            at = @At(value = "FIELD", target = "Lnet/minecraft/entity/Entity;rotationYaw:F", remap = true)
    )
    private static float useRidingCameraYaw(float yaw) {
        CameraHandler.RidingCameraAngles camera = CameraHandler.getParticleCamera();
        return camera == null ? yaw : camera.yaw();
    }

    @ModifyExpressionValue(
            method = "updateRenderInfo(Lnet/minecraft/entity/Entity;Z)V", remap = false,
            at = @At(value = "FIELD", target = "Lnet/minecraft/entity/Entity;rotationPitch:F", remap = true)
    )
    private static float useRidingCameraPitch(float pitch) {
        CameraHandler.RidingCameraAngles camera = CameraHandler.getParticleCamera();
        return camera == null ? pitch : camera.pitch();
    }
}
