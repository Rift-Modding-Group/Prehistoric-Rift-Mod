package anightdazingzoroark.prift.mixin;

import anightdazingzoroark.prift.client.CameraHandler;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.client.particle.ParticleManager;
import net.minecraft.client.renderer.ActiveRenderInfo;
import net.minecraft.util.math.Vec3d;
import org.jetbrains.annotations.NotNull;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArgs;
import org.spongepowered.asm.mixin.injection.invoke.arg.Args;

@Mixin(ParticleManager.class)
public class RiftMixinParticleManager {
    @ModifyArgs(
            method = "renderLitParticles",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/particle/Particle;renderParticle(Lnet/minecraft/client/renderer/BufferBuilder;Lnet/minecraft/entity/Entity;FFFFFF)V")
    )
    private void useRidingCameraAxes(@NotNull Args args) {
        if (CameraHandler.getParticleCamera() == null) return;
        args.set(3, ActiveRenderInfo.getRotationX());
        args.set(4, ActiveRenderInfo.getRotationXZ());
        args.set(5, ActiveRenderInfo.getRotationZ());
        args.set(6, ActiveRenderInfo.getRotationYZ());
        args.set(7, ActiveRenderInfo.getRotationXY());
    }

    @NotNull
    @ModifyExpressionValue(
            method = "renderParticles",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/Entity;getLook(F)Lnet/minecraft/util/math/Vec3d;", remap = true)
    )
    private Vec3d useRidingCameraLook(@NotNull Vec3d look) {
        return CameraHandler.getParticleLook(look);
    }
}
