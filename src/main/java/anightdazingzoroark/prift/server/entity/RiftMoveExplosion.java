package anightdazingzoroark.prift.server.entity;

import anightdazingzoroark.riftlib.hitbox.HitboxBounds;
import anightdazingzoroark.prift.api.projectile.IProjectile;
import anightdazingzoroark.prift.api.creature.ICreature;
import anightdazingzoroark.prift.api.creature.Element;
import anightdazingzoroark.prift.server.entity.creature.CreatureBlockQuery;
import anightdazingzoroark.prift.server.entity.creature.RiftCreature;
import anightdazingzoroark.prift.server.entity.creatureMoves.CreatureMoveHelper;
import anightdazingzoroark.prift.api.util.MathUtil;
import anightdazingzoroark.prift.server.entity.projectile.RiftProjectile;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.enchantment.EnchantmentProtection;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.MultiPartEntityPart;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.network.play.server.SPacketExplosion;
import net.minecraft.util.DamageSource;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.Explosion;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.event.ForgeEventFactory;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;

/**
 * An explosion powered by a creature move or the move retained by its projectile.
 * */
public class RiftMoveExplosion extends Explosion {
    @NotNull
    private final World world;
    @Nullable
    private final RiftProjectile projectile;
    @Nullable
    private final Entity owner;
    @Nullable
    private final EntityLivingBase directHit;
    @NotNull
    private final Vec3d origin;
    private final float strength;
    private final boolean damagesTerrain;
    private boolean ignoreWaterResistance;
    private final double moveDamage;
    @NotNull
    private final DamageSource damageSource;
    @Nullable
    private Consumer<EntityLivingBase> burstEffect;

    public RiftMoveExplosion(
            @NotNull RiftProjectile projectile, @Nullable EntityLivingBase directHit,
            @NotNull Vec3d origin, float strength, boolean damagesTerrain, boolean ignoreWaterResistance
    ) {
        super(projectile.world, projectile.shootingEntity, origin.x, origin.y, origin.z, strength, false, damagesTerrain);
        this.world = projectile.world;
        this.projectile = projectile;
        this.owner = projectile.shootingEntity;
        this.directHit = directHit;
        this.origin = origin;
        this.strength = strength;
        this.damagesTerrain = damagesTerrain;
        this.ignoreWaterResistance = ignoreWaterResistance;
        this.moveDamage = projectile.getDamage();
        if (projectile.getDamageSource() instanceof RiftDamage.RiftElementDamageSource source) {
            this.damageSource = RiftDamage.getElementDamageSource(
                    "explosion.player", projectile, projectile.shootingEntity, source.element
            ).setExplosion();
        }
        else this.damageSource = DamageSource.causeExplosionDamage(this);
    }

    public RiftMoveExplosion(@NotNull RiftCreature creature, @NotNull Vec3d origin, float strength, boolean damagesTerrain) {
        super(creature.world, creature, origin.x, origin.y, origin.z, strength, false, damagesTerrain);
        this.world = creature.world;
        this.projectile = null;
        this.owner = creature;
        this.directHit = null;
        this.origin = origin;
        this.strength = strength;
        this.damagesTerrain = damagesTerrain;
        this.moveDamage = CreatureMoveHelper.calculateDamage(creature, null);
        this.damageSource = RiftDamage.getElementDamageSource("explosion.mob", creature, creature, Element.NEUTRAL).setExplosion();
    }

    public static boolean create(@NotNull ICreature user, @NotNull Vec3d origin, float strength) {
        if (!(user instanceof RiftCreature creature) || !(creature.world instanceof WorldServer world) || strength <= 0f) return false;
        boolean damagesTerrain = ForgeEventFactory.getMobGriefingEvent(world, creature);
        return detonate(world, new RiftMoveExplosion(creature, origin, strength, damagesTerrain));
    }

    public static void create(
            @NotNull IProjectile projectile, @Nullable EntityLivingBase directHit,
            @NotNull Vec3d origin, float strength, boolean ignoreWaterResistance
    ) {
        if (!(projectile instanceof RiftProjectile source) || !(source.world instanceof WorldServer world) || strength <= 0f) return;
        // RiftLibrary supplies the projectile's pre-impact position, so recover the contacted surface.
        Vec3d movement = projectile.getMotionVector();
        Vec3d end = origin.add(movement).add(movement.normalize().scale(0.1D));
        RayTraceResult contact;
        if (directHit == null) contact = world.rayTraceBlocks(origin, end, false, true, false);
        else contact = HitboxBounds.of(directHit).grow(0.3D).calculateIntercept(origin, end);
        if (contact != null) origin = contact.hitVec;
        boolean damagesTerrain = ForgeEventFactory.getMobGriefingEvent(world, source.shootingEntity);
        RiftMoveExplosion explosion = new RiftMoveExplosion(source, directHit, origin, strength, damagesTerrain, ignoreWaterResistance);
        detonate(world, explosion);
    }

    public static boolean isBurstTarget(@NotNull ICreature source, @Nullable EntityLivingBase target) {
        if (target == null || !target.isEntityAlive() || target == source || source.isRelatedToEntity(target)) return false;
        if (target instanceof EntityPlayer player && (player.isCreative() || player.isSpectator())) return false;
        return source instanceof Entity owner && !target.isRidingSameEntity(owner) && !target.isImmuneToExplosions();
    }

    /** Apply a stationary projectile's move and status effect without damaging terrain. */
    public static void burst(@NotNull IProjectile projectile, float strength, @NotNull Consumer<EntityLivingBase> effect) {
        if (!(projectile instanceof RiftProjectile source) || !(source.world instanceof WorldServer world)
                || source.getCreatureShooter() == null || strength <= 0f) return;
        RiftMoveExplosion explosion = new RiftMoveExplosion(source, null, source.getPositionVector(), strength, false, false);
        explosion.burstEffect = effect;
        detonate(world, explosion);
    }

    private static boolean detonate(@NotNull WorldServer world, @NotNull RiftMoveExplosion explosion) {
        if (ForgeEventFactory.onExplosionStart(world, explosion)) return false;
        explosion.doExplosionA();
        List<BlockPos> ice = List.of();
        if (explosion.damagesTerrain && explosion.owner instanceof RiftCreature) {
            ice = explosion.getAffectedBlockPositions().stream()
                    .filter(pos -> CreatureBlockQuery.isIce(world.getBlockState(pos))).toList();
        }
        explosion.doExplosionB(false);
        for (BlockPos pos : ice) {
            if (world.isAirBlock(pos)) world.setBlockState(pos, Blocks.FLOWING_WATER.getDefaultState());
        }
        if (!explosion.damagesTerrain) explosion.clearAffectedBlockPositions();
        for (EntityPlayer player : world.playerEntities) {
            if (player instanceof EntityPlayerMP serverPlayer
                    && player.getDistanceSq(explosion.origin.x, explosion.origin.y, explosion.origin.z) < 4096D) {
                serverPlayer.connection.sendPacket(new SPacketExplosion(
                        explosion.origin.x, explosion.origin.y, explosion.origin.z, explosion.strength,
                        explosion.getAffectedBlockPositions(), explosion.getPlayerKnockbackMap().get(player)
                ));
            }
        }
        return true;
    }

    @Override
    public void doExplosionA() {
        // Preserve vanilla block resistance and blast propagation without its fixed damage formula.
        if (this.damagesTerrain) {
            Set<BlockPos> affectedBlocks = new HashSet<>();
            for (int x = 0; x < 16; x++) {
                for (int y = 0; y < 16; y++) {
                    for (int z = 0; z < 16; z++) {
                        if (x != 0 && x != 15 && y != 0 && y != 15 && z != 0 && z != 15) continue;
                        Vec3d direction = new Vec3d(
                                MathUtil.slopeResult(x, true, 0D, 15D, -1D, 1D),
                                MathUtil.slopeResult(y, true, 0D, 15D, -1D, 1D),
                                MathUtil.slopeResult(z, true, 0D, 15D, -1D, 1D)
                        ).normalize();
                        float energy = this.strength * (0.7f + this.world.rand.nextFloat() * 0.6f);
                        Vec3d point = this.origin;
                        while (energy > 0f) {
                            BlockPos position = new BlockPos(point);
                            IBlockState state = this.world.getBlockState(position);
                            boolean ignoresWater = this.ignoreWaterResistance && state.getMaterial() == Material.WATER;
                            if (state.getMaterial() != Material.AIR && !ignoresWater) {
                                float resistance;
                                if (this.owner != null) {
                                    resistance = this.owner.getExplosionResistance(this, this.world, position, state);
                                }
                                else resistance = state.getBlock().getExplosionResistance(this.world, position, null, this);
                                energy -= (resistance + 0.3f) * 0.3f;
                            }
                            if (energy > 0f && !ignoresWater && (this.owner == null
                                    || this.owner.canExplosionDestroyBlock(this, this.world, position, state, energy))) {
                                affectedBlocks.add(position);
                            }
                            point = point.add(direction.scale(0.3D));
                            energy -= 0.22500001f;
                        }
                    }
                }
            }
            this.getAffectedBlockPositions().addAll(affectedBlocks);
        }

        double radius = this.strength * 2D;
        List<Entity> entities = this.world.getEntitiesWithinAABBExcludingEntity(
                this.owner,
                new AxisAlignedBB(this.origin, this.origin).grow(radius + 1D)
        );
        ForgeEventFactory.onExplosionDetonate(this.world, this, entities, radius);
        Set<Entity> affectedEntities = new HashSet<>();
        for (Entity candidate : entities) {
            Entity entity = candidate instanceof MultiPartEntityPart part ? (Entity) part.parent : candidate;
            if (entity == this.projectile || entity == this.owner || entity.isImmuneToExplosions()
                    || !affectedEntities.add(entity)) continue;
            if (this.owner != null && this.owner.isPassenger(entity)) continue;
            if (this.burstEffect != null && (!(entity instanceof EntityLivingBase living)
                    || !(this.owner instanceof ICreature source) || !isBurstTarget(source, living))) continue;
            double distance = entity.getDistance(this.origin.x, this.origin.y, this.origin.z) / radius;
            if (distance >= 1D) continue;
            double exposure = this.world.getBlockDensity(this.origin, entity.getEntityBoundingBox());
            double impact = MathUtil.slopeResult(distance, true, 0D, 1D, 1D, 0D) * exposure;
            if (impact <= 0D) continue;

            // Projectiles apply their direct target's normal move damage after this callback.
            if (entity != this.directHit && (this.burstEffect == null || this.moveDamage > 0D)) {
                entity.attackEntityFrom(this.damageSource, (float) (this.moveDamage * impact));
            }
            if (this.burstEffect != null && entity instanceof EntityLivingBase living) this.burstEffect.accept(living);
            Vec3d direction = entity.getPositionVector().add(0D, entity.getEyeHeight(), 0D).subtract(this.origin).normalize();
            double knockback = impact;
            if (entity instanceof EntityLivingBase living) knockback = EnchantmentProtection.getBlastDamageReduction(living, impact);
            entity.motionX += direction.x * knockback;
            entity.motionY += direction.y * knockback;
            entity.motionZ += direction.z * knockback;
            if (entity instanceof EntityPlayer player && !player.isSpectator()
                    && (!player.isCreative() || !player.capabilities.isFlying)) {
                this.getPlayerKnockbackMap().put(player, direction.scale(impact));
            }
        }
    }
}
