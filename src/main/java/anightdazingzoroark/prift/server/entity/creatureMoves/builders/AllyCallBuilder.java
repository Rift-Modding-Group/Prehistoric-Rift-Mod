package anightdazingzoroark.prift.server.entity.creatureMoves.builders;

import anightdazingzoroark.prift.api.PrehistoricRiftAPI;
import anightdazingzoroark.prift.api.creature.Element;
import anightdazingzoroark.prift.api.creature.ICreature;
import anightdazingzoroark.prift.api.creature.RiftCreatureEnums;
import anightdazingzoroark.prift.api.creature.builder.CreatureMoveBuilder;
import anightdazingzoroark.prift.api.creature.builder.MoveRuleBuilder;
import anightdazingzoroark.riftlib.core.IAnimatable;
import anightdazingzoroark.riftlib.particle.ParticleBuilder;
import anightdazingzoroark.riftlib.particle.ParticleCameraMode;
import anightdazingzoroark.riftlib.particle.ParticleMaterial;
import anightdazingzoroark.riftlib.particle.RiftLibParticleHelper;
import anightdazingzoroark.riftlib.particle.emitterComponent.emitterLifetime.EmitterLifetimeOnceComponent;
import anightdazingzoroark.riftlib.particle.emitterComponent.emitterRate.EmitterSteadyComponent;
import anightdazingzoroark.riftlib.particle.emitterComponent.emitterShape.EmitterShapeSphereComponent;
import anightdazingzoroark.riftlib.particle.particleComponent.particleAppearance.AppearanceBillboardComponent;
import anightdazingzoroark.riftlib.particle.particleComponent.particleAppearance.AppearanceTintingComponent;
import anightdazingzoroark.riftlib.particle.particleComponent.particleInitialState.ParticleInitialSpeedComponent;
import anightdazingzoroark.riftlib.particle.particleComponent.particleLifetime.ParticleLifetimeExpressionComponent;
import anightdazingzoroark.riftlib.particle.particleComponent.particleMotion.ParticleMotionDynamicComponent;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityCreature;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.passive.EntityTameable;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.DimensionType;
import net.minecraft.world.World;
import net.minecraft.world.biome.Biome;
import net.minecraftforge.common.BiomeDictionary;
import net.minecraftforge.fml.common.registry.EntityEntry;
import net.minecraftforge.fml.common.registry.ForgeRegistries;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class AllyCallBuilder extends CreatureMoveBuilder {
    private static final int ALLY_LIFETIME = 900;

    public AllyCallBuilder() {
        this.setMoveType(MoveType.STATUS)
                .setStaminaCost(0.1f)
                .setElement(Element.NEUTRAL)
                .setCooldown(1800)
                .setCanUse(user -> !user.isTemporaryAlly() && (user.isTamed()
                        || user.canDoHerding() && !user.isInHerd()
                        || "tenontosaurus".equals(user.getCreatureType().getName())
                        && user.getEntityWorld().provider.getDimensionType() == DimensionType.OVERWORLD)
                )
                .setOnMoveHitEffect(user -> {
                    if (user.getEntityWorld().isRemote) return;

                    if ("tenontosaurus".equals(user.getCreatureType().getName())) {
                        float scale = user.getAnimationData().getScale();
                        RiftLibParticleHelper.createParticleByTag(
                                new ParticleBuilder().setIdentifier("prift:ally_call")
                                        .setTexture(new ResourceLocation("textures/particle/particles.png"))
                                        .setMaterial(ParticleMaterial.BLEND)
                                        .addEmitterComponent(new EmitterSteadyComponent.Builder().setSpawnRate(480D).setMaxParticleCount(320D))
                                        .addEmitterComponent(new EmitterLifetimeOnceComponent.Builder().setActiveTime(0.55D))
                                        .addEmitterComponent(new EmitterShapeSphereComponent.Builder().setRadius(0.3D * scale).setDirection("outwards"))
                                        .addParticleComponent(new ParticleLifetimeExpressionComponent.Builder().setMaxLifetime("math.random(0.6, 1.2)"))
                                        .addParticleComponent(new ParticleInitialSpeedComponent.Builder().setInitialSpeed(1.6D * scale))
                                        .addParticleComponent(new ParticleMotionDynamicComponent.Builder().setLinearAcceleration(0D, -1.8D, 0D))
                                        .addParticleComponent(new AppearanceBillboardComponent.Builder()
                                                .setSize(0.09D * scale, 0.09D * scale).setCameraMode(ParticleCameraMode.ROTATE_XYZ)
                                                .setTextureWidth(128).setTextureHeight(128).setUv(16D, 0D).setUvSize(8D, 8D))
                                        .addParticleComponent(new AppearanceTintingComponent.Builder().setColor(0xFF2820, false)
                                                .setAlpha("1 - variable.particle_age / variable.particle_lifetime")),
                                "tailEffectLocator", (Entity & IAnimatable<?>) user.getAnimationData().getHolder()
                        );
                        callTenontosaurusAllies(user);
                    }
                    else callSameSpeciesAllies(user);
                });
    }

    private static void callTenontosaurusAllies(@NotNull ICreature user) {
        World world = user.getEntityWorld();
        BlockPos position = user.getPosition();
        boolean overworld = world.provider.getDimensionType() == DimensionType.OVERWORLD;
        List<String> pool = List.of("prift:utahraptor", "prift:dilophosaurus", "prift:direwolf");
        if (overworld && !world.canSeeSky(position) && world.getTopSolidOrLiquidBlock(position).getY() > position.getY()) {
            pool = List.of(
                    "minecraft:zombie", "minecraft:skeleton", "minecraft:spider", "minecraft:silverfish"
            );
        }
        else if (overworld && !world.isDaytime()) {
            Biome biome = world.getBiome(position);
            boolean desert = BiomeDictionary.hasType(biome, BiomeDictionary.Type.SANDY);
            boolean cold = BiomeDictionary.hasType(biome, BiomeDictionary.Type.COLD);
            pool = List.of(
                    "prift:utahraptor", "prift:direwolf",
                    desert ? "minecraft:husk" : "minecraft:zombie",
                    cold ? "minecraft:stray" : "minecraft:skeleton",
                    "minecraft:spider"
            );
        }

        for (int index = 0; index < 6; index++) {
            String allyId = pool.get(user.getRNG().nextInt(pool.size()));
            EntityCreature ally = createAlly(user, allyId);
            if (ally == null || !world.spawnEntity(ally)) continue;
            PrehistoricRiftAPI.applyHypnosis(user, ally);
            if (!PrehistoricRiftAPI.isHypnotized(ally)) ally.setDead();
        }
    }

    private static void callSameSpeciesAllies(@NotNull ICreature user) {
        if (!(user instanceof EntityTameable caller) || caller.isTamed() && caller.getOwnerId() == null) return;
        String allyId = PrehistoricRiftAPI.MODID + ":" + user.getCreatureType().getName();
        int maximumAllies = 3;
        if (!user.isTamed()) maximumAllies = Math.min(3, user.getPhaseConfiguration().getMaxHerdSize() - 1);

        for (int index = 0; index < maximumAllies; index++) {
            EntityCreature ally = createAlly(user, allyId);
            if (!(ally instanceof ICreature creature) || !(ally instanceof EntityTameable tameable)) continue;
            creature.setLevel(Math.max(1, user.getLevel() - user.getRNG().nextInt(1, 3)));
            creature.applyCreatureStats();
            ally.setHealth(ally.getMaxHealth());
            if (caller.isTamed()) {
                tameable.setTamed(true);
                tameable.setOwnerId(caller.getOwnerId());
                creature.setTameTargeting(RiftCreatureEnums.TameTargeting.ASSIST);
                creature.setTemporaryAllyLifetime(ALLY_LIFETIME);
            }
            if (!caller.world.spawnEntity(ally)) continue;
            if (!caller.isTamed()) user.mergeHerdWith(creature);
            ally.setAttackTarget(user.getAttackTarget());
        }
    }

    @Nullable
    private static EntityCreature createAlly(@NotNull ICreature user, @NotNull String allyId) {
        Entity caller = user.getAnimationData().getHolder();
        World world = caller.world;
        EntityEntry entry = ForgeRegistries.ENTITIES.getValue(new ResourceLocation(allyId));
        if (entry == null || !(entry.newInstance(world) instanceof EntityCreature ally)) return null;

        boolean foundPosition = false;
        for (int attempt = 0; attempt < 24 && !foundPosition; attempt++) {
            double angle = user.getRNG().nextDouble() * Math.TAU;
            double radius = caller.width + ally.width + 1D + user.getRNG().nextDouble() * 3D;
            BlockPos column = new BlockPos(caller.posX + Math.cos(angle) * radius, caller.posY, caller.posZ + Math.sin(angle) * radius);
            for (int heightOffset = 2; heightOffset >= -3; heightOffset--) {
                BlockPos position = column.add(0, heightOffset, 0);
                if (!world.isBlockLoaded(position) || !world.getWorldBorder().contains(position)) continue;
                if (!world.getBlockState(position.down()).isSideSolid(world, position.down(), EnumFacing.UP)) continue;

                ally.setLocationAndAngles(position.getX() + 0.5D, position.getY(), position.getZ() + 0.5D, caller.rotationYaw, 0f);
                if (world.containsAnyLiquid(ally.getEntityBoundingBox())
                        || !world.getCollisionBoxes(ally, ally.getEntityBoundingBox()).isEmpty()
                        || !world.checkNoEntityCollision(ally.getEntityBoundingBox(), ally)) continue;
                foundPosition = true;
                break;
            }
        }
        if (!foundPosition) return null;

        if (!allyId.equals("minecraft:spider") && !allyId.equals("minecraft:zombie") && !allyId.equals("minecraft:husk")) {
            ally.onInitialSpawn(world.getDifficultyForLocation(ally.getPosition()), null);
        }
        ally.enablePersistence();
        return ally;
    }

    @NotNull
    private static List<EntityLiving> nearbyTargets(@NotNull ICreature user) {
        AxisAlignedBB bounds = user.getEntityBoundingBox();
        double volume = hitboxVolume(bounds);
        return user.getEntityWorld().getEntitiesWithinAABB(EntityLiving.class, bounds.grow(3D), mob ->
                mob != null && mob != user && mob.isEntityAlive() && mob.isNonBoss()
                        && hitboxVolume(mob.getEntityBoundingBox()) <= volume
                        && !(mob instanceof ICreature creature && "tyrannosaurus".equals(creature.getCreatureType().getName()))
                        && !PrehistoricRiftAPI.entityInTargetGroup(mob, "human")
                        && !user.isRelatedToEntity(mob) && !PrehistoricRiftAPI.isHypnotized(mob));
    }

    private static double hitboxVolume(@NotNull AxisAlignedBB bounds) {
        return (bounds.maxX - bounds.minX) * (bounds.maxY - bounds.minY) * (bounds.maxZ - bounds.minZ);
    }

    public static class Rule extends MoveRuleBuilder {
        public Rule() {
            super("ally_call", MoveCategory.STATUS);
            this.setPriorityPredicate((creature, target) -> {
                if (target == null || !target.isEntityAlive()) return false;
                if (!"tenontosaurus".equals(creature.getCreatureType().getName())) return true;
                return !PrehistoricRiftAPI.hasHypnotizedMobs(creature)
                        && nearbyTargets(creature).isEmpty();
            }).setDontPathToTarget();
        }
    }
}
