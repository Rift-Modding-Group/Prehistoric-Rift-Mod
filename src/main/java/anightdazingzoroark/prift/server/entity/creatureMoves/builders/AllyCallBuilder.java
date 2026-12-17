package anightdazingzoroark.prift.server.entity.creatureMoves.builders;

import anightdazingzoroark.prift.api.PrehistoricRiftAPI;
import anightdazingzoroark.prift.api.creature.Element;
import anightdazingzoroark.prift.api.creature.ICreature;
import anightdazingzoroark.prift.api.creature.RiftCreatureEnums;
import anightdazingzoroark.prift.api.creature.builder.CreatureMoveBuilder;
import anightdazingzoroark.prift.api.creature.builder.MoveRuleBuilder;
import anightdazingzoroark.prift.server.properties.OtherEntityProperties;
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
import net.minecraft.entity.passive.EntityTameable;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ResourceLocation;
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

                    boolean tenontosaurus = "tenontosaurus".equals(user.getCreatureType().getName());
                    if (tenontosaurus) {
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
                    }
                    if (tenontosaurus && user.getEntityWorld().provider.getDimensionType() == DimensionType.OVERWORLD) {
                        callTenontosaurusAllies(user);
                    }
                    else callSameSpeciesAllies(user);
                });
    }

    private static void callTenontosaurusAllies(@NotNull ICreature user) {
        World world = user.getEntityWorld();
        BlockPos position = user.getPosition();
        List<String> pool;
        // Ignore leaf cover when distinguishing a cave from the forest floor.
        if (!world.canSeeSky(position) && world.getTopSolidOrLiquidBlock(position).getY() > position.getY()) {
            pool = List.of(
                    "minecraft:zombie", "minecraft:skeleton", "minecraft:spider", "minecraft:silverfish"
            );
        }
        else if (world.isDaytime()) pool = List.of(
                "prift:utahraptor", "prift:dilophosaurus", "prift:direwolf"
        );
        else {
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

        for (int index = 0; index < 3; index++) {
            String allyId = pool.get(user.getRNG().nextInt(pool.size()));
            EntityCreature ally = spawnAlly(user, allyId, true);
            if (ally == null) continue;
            PrehistoricRiftAPI.applyHypnosis(user, ally);
            if (!PrehistoricRiftAPI.isHypnotized(ally)) {
                ally.setDead();
                continue;
            }
            ally.setAttackTarget(user.getAttackTarget());
        }
    }

    private static void callSameSpeciesAllies(@NotNull ICreature user) {
        String allyId = PrehistoricRiftAPI.MODID + ":" + user.getCreatureType().getName();
        int maximumAllies = 3;
        if (!user.isTamed()) maximumAllies = Math.min(3, user.getPhaseConfiguration().getMaxHerdSize() - 1);

        for (int index = 0; index < maximumAllies; index++) {
            EntityCreature ally = spawnAlly(user, allyId, user.isTamed());
            if (ally == null) continue;
            if (!user.isTamed() && ally instanceof ICreature creature) user.mergeHerdWith(creature);
            ally.setAttackTarget(user.getAttackTarget());
        }
    }

    @Nullable
    private static EntityCreature spawnAlly(@NotNull ICreature user, @NotNull String allyId, boolean temporary) {
        if (!(user instanceof EntityTameable caller) || caller.isTamed() && caller.getOwnerId() == null) return null;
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

        // Natural spider and zombie spawns can create an extra, unbound jockey or mount.
        if (!allyId.equals("minecraft:spider") && !allyId.equals("minecraft:zombie") && !allyId.equals("minecraft:husk")) {
            ally.onInitialSpawn(world.getDifficultyForLocation(ally.getPosition()), null);
        }
        if (ally instanceof ICreature creature && ally instanceof EntityTameable tameable) {
            creature.setLevel(Math.max(1, user.getLevel() - user.getRNG().nextInt(1, 3)));
            creature.applyCreatureStats();
            ally.setHealth(ally.getMaxHealth());
            if (caller.isTamed()) {
                tameable.setTamed(true);
                tameable.setOwnerId(caller.getOwnerId());
                creature.setTameTargeting(RiftCreatureEnums.TameTargeting.ASSIST);
            }
            if (temporary) creature.setTemporaryAllyLifetime(ALLY_LIFETIME);
        }
        else {
            ally.getEntityData().setLong(OtherEntityProperties.ALLY_EXPIRATION, world.getTotalWorldTime() + ALLY_LIFETIME);
        }
        ally.enablePersistence();
        return world.spawnEntity(ally) ? ally : null;
    }

    public static class Rule extends MoveRuleBuilder {
        public Rule() {
            super("ally_call", MoveCategory.STATUS);
            this.setPriorityPredicate((creature, target) -> target != null && target.isEntityAlive())
                    .setDontPathToTarget();
        }
    }
}
