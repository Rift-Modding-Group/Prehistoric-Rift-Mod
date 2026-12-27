package anightdazingzoroark.prift.mixin;

import anightdazingzoroark.prift.client.CameraHandler;
import anightdazingzoroark.riftlib.particle.ParticleCameraMode;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.util.math.Vec3d;
import org.jetbrains.annotations.NotNull;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ParticleCameraMode.class)
public class RiftMixinParticleCameraMode {
    @NotNull
    @ModifyExpressionValue(
            method = "/^lambda/", remap = false,
            at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/Entity;getLook(F)Lnet/minecraft/util/math/Vec3d;", remap = true)
    )
    private static Vec3d useRidingCameraLook(@NotNull Vec3d look) {
        return CameraHandler.getParticleLook(look);
    }
}
