package anightdazingzoroark.prift.client.rendering.entity;

import anightdazingzoroark.prift.server.config.RiftGeneralConfig;
import anightdazingzoroark.prift.server.entity.creature.RiftCometDiveHelper;
import anightdazingzoroark.prift.server.entity.creature.RiftCreature;
import anightdazingzoroark.riftlib.geo.GeoBone;
import anightdazingzoroark.riftlib.geo.GeoModel;
import anightdazingzoroark.riftlib.renderers.geo.GeoModelRenderCache;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

public class CreatureRenderCache {
    private static final Map<GeoModel, CreatureRenderCache> models = new WeakHashMap<>();
    private final List<GeoBone> saddleBones;
    private final List<GeoBone> hiddenBySaddle;
    private boolean saddled;
    private boolean hasSaddleState;

    private CreatureRenderCache(@NotNull GeoModel model) {
        this.saddleBones = model.getBonesByTag("saddle");
        this.hiddenBySaddle = model.getBonesByTag("hiddenBySaddle");
    }

    public static int getAnimationUpdateInterval(@NotNull RiftCreature creature, double distanceSq) {
        if (!RiftGeneralConfig.creatures.distanceBasedAnimations || distanceSq <= 32D * 32D
                || !creature.getCurrentMove().isEmpty() || creature.isBreakingBlocks() || creature.isEnteringPhase()
                || creature.isLeaping() || creature.isBurrowing() || creature.isStaggered()
                || creature.getCometPose() != RiftCometDiveHelper.Pose.NORMAL || creature.hurtTime > 0
                || creature.deathTime > 0 || !creature.isEntityAlive()) return 0;
        return distanceSq > 64D * 64D ? 2 : 1;
    }

    public static void applySaddle(@NotNull GeoModel model, boolean saddled) {
        CreatureRenderCache cache = models.computeIfAbsent(model, CreatureRenderCache::new);
        if (cache.hasSaddleState && cache.saddled == saddled) return;
        cache.hasSaddleState = true;
        cache.saddled = saddled;
        GeoModelRenderCache.invalidateGeometry(model);
        for (GeoBone bone : cache.saddleBones) bone.setHidden(!saddled);
        for (GeoBone bone : cache.hiddenBySaddle) bone.setHidden(saddled);
    }

    public record PoseKey(@NotNull String phase, boolean sleeping) {}
}
