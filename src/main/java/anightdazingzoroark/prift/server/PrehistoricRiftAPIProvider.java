package anightdazingzoroark.prift.server;

import anightdazingzoroark.prift.api.PrehistoricRiftAPI;
import anightdazingzoroark.prift.api.creature.Element;
import anightdazingzoroark.prift.api.creature.ICreature;
import anightdazingzoroark.prift.server.effect.RiftEffects;
import anightdazingzoroark.prift.server.properties.OtherEntityProperties;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.math.Vec3d;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

@ApiStatus.Internal
public class PrehistoricRiftAPIProvider implements PrehistoricRiftAPI.Provider {
    @Override
    public void applyBleed(@Nullable Entity entity, int duration, int amplifier) {
        if (entity == null || entity.world.isRemote) return;
        if (!(entity instanceof EntityLivingBase living)) return;
        OtherEntityProperties properties = OtherEntityProperties.get(living);
        if (properties != null) properties.setBleeding(Math.max(0, amplifier), Math.max(0, duration));
    }

    @Override
    public void applySnowed(@Nullable Entity entity, int duration) {
        if (entity == null || entity.world.isRemote) return;
        if (!(entity instanceof EntityLivingBase living)) return;
        OtherEntityProperties properties = OtherEntityProperties.get(living);
        if (properties != null) properties.setSnowed(Math.max(0, duration));
    }

    @Override
    public void applyFlashbang(@NotNull Entity source, @Nullable Entity hitEntity) {
        if (source.world.isRemote || !(hitEntity instanceof EntityLivingBase target)) return;
        if (target == source || target.world != source.world || !target.isEntityAlive()) return;

        Vec3d origin = source.getPositionVector();
        Vec3d offset = origin.subtract(target.getPositionEyes(1f));
        if (target.getLookVec().dotProduct(offset) <= 0D) return;
        if (target.world.rayTraceBlocks(target.getPositionEyes(1f), origin, false, true, false) != null) return;

        OtherEntityProperties properties = OtherEntityProperties.get(target);
        if (properties == null) return;

        double now = source.world.getTotalWorldTime();
        int resistance = properties.get("FlashResistance");
        if ((double) properties.get("FlashResistanceExpiresAt") <= now) resistance = 0;
        int duration = 300 - Math.clamp(resistance, 0, 3) * 100;
        properties.set("FlashResistance", Math.min(resistance + 1, 3), false);
        properties.set("FlashResistanceExpiresAt", now + 6000D, false);
        if (duration == 0) return;

        target.addPotionEffect(new PotionEffect(RiftEffects.STUNNED, duration, 0, false, false));
        if (target instanceof EntityPlayer) properties.set("FlashDuration", duration);
    }

    @Override
    public void applyTerrainRockHitEffect(@NotNull Element element, @Nullable ICreature source, @Nullable Entity target) {
        if (!(target instanceof EntityLivingBase living) || source != null && source.isRelatedToEntity(target)) return;
        switch (element) {
            case ICE -> {
                if (living.getRNG().nextInt(3) != 0) return;
                OtherEntityProperties properties = OtherEntityProperties.get(living);
                if (properties != null) properties.setSnowed(200);
            }
            case FIRE -> living.setFire(5);
            default -> {}
        }
    }
}
