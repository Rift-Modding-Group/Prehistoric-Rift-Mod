package anightdazingzoroark.prift.server.entity.creature;

import anightdazingzoroark.riftlib.hitbox.HitboxBounds;
import anightdazingzoroark.riftlib.hitbox.RiftLibCollisionHitbox;
import anightdazingzoroark.riftlib.hitbox.HitboxTicker;
import anightdazingzoroark.prift.api.creature.builder.CreatureMoveBuilder;
import anightdazingzoroark.prift.api.creature.builder.CreatureMoveChargeupBuilder;
import anightdazingzoroark.prift.api.creature.builder.CreatureMoveChargeupBuilder.ChargeupPhase;
import anightdazingzoroark.prift.server.entity.creatureMoves.CreatureMoveHelper;
import anightdazingzoroark.prift.server.effect.RiftParalysisEffect;
import anightdazingzoroark.riftlib.model.AnimatedBoundingBox;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.MoverType;
import net.minecraft.entity.MultiPartEntityPart;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraftforge.event.ForgeEventFactory;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Moves a released rush along its captured heading and resolves front-zone impacts.
 */
public class RiftCreatureChargeHelper {
    @NotNull
    private final RiftCreature creature;
    private boolean active;
    private float heading;
    private double ticks;
    private int maximumTicks;
    @Nullable
    private RushState preparedState;

    public RiftCreatureChargeHelper(@NotNull RiftCreature creature) {
        this.creature = creature;
    }

    /**
     * Travel applies movement on both sides; the living tick advances the server's duration once.
     */
    public boolean updateCharge(@NotNull UpdatePhase phase) {
        CreatureMoveBuilder move = this.creature.getCreatureMoves().getMoveBuilderCurrentMove();
        CreatureMoveChargeupBuilder charge = move == null ? null : move.getMoveChargeupBuilder();
        RushState rushState = this.creature.getRushState();
        if (charge == null || rushState.move().isEmpty() || !rushState.move().equals(this.creature.getCurrentMove())) {
            if (!rushState.move().isEmpty() && !this.creature.world.isRemote) this.creature.setRushState(RushState.EMPTY);
            if (this.active) {
                this.active = false;
                this.creature.motionX = 0D;
                if (this.preparedState != null && this.preparedState.verticalTravel()) this.creature.motionY = 0D;
                this.creature.motionZ = 0D;
            }
            this.preparedState = null;
            return false;
        }
        if (this.preparedState != rushState) {
            this.preparedState = rushState;
            this.active = false;
        }

        this.creature.getNavigator().clearPath();
        this.creature.setAIMoveSpeed(0f);
        this.creature.setMoveForward(0f);
        this.creature.setMoveStrafing(0f);
        this.creature.rotationPitch = this.creature.prevRotationPitch = 0f;
        if (rushState.verticalTravel() && this.creature.getCreatureMoves().currentMoveMatches(this.creature.getCurrentMove(), ChargeupPhase.FINISHING)) {
            this.active = false;
            this.preparedState = null;
            if (!this.creature.world.isRemote) this.creature.setRushState(RushState.EMPTY);
            return false;
        }
        boolean releasing = this.creature.getCreatureMoves().currentMoveMatches(this.creature.getCurrentMove(), ChargeupPhase.RELEASING);
        if (!releasing || !this.creature.isEntityAlive() || this.creature.getIsSleeping()
                || this.creature.isStaggered() || this.creature.isBoxSitting() || this.creature.isLeaping()
        ) {
            this.active = false;
            this.creature.motionX = 0D;
            if (rushState.verticalTravel()) this.creature.motionY = 0D;
            this.creature.motionZ = 0D;
            if (releasing && !this.creature.world.isRemote) this.creature.getCreatureMoves().finishCurrentMoveUse(this.creature);
            return true;
        }

        boolean justStarted = !this.active;
        if (justStarted) {
            this.active = true;
            this.ticks = 0;
            this.heading = rushState.yaw();
            this.maximumTicks = rushState.maxTicks();
        }
        this.creature.rotationYaw = this.creature.prevRotationYaw = this.heading;
        this.creature.renderYawOffset = this.creature.prevRenderYawOffset = this.heading;
        this.creature.rotationYawHead = this.creature.prevRotationYawHead = this.heading;

        if (phase == UpdatePhase.TICK) {
            if (!justStarted) this.ticks += RiftParalysisEffect.getSpeedMultiplier(this.creature);
            if (!this.creature.world.isRemote && (this.ticks >= this.maximumTicks
                    || rushState.stopOnImpact() && (this.creature.collidedHorizontally
                    || rushState.verticalTravel() && this.creature.collidedVertically))
            ) {
                this.creature.getCreatureMoves().finishCurrentMoveUse(this.creature);
                this.active = false;
                this.creature.motionX = 0D;
                if (rushState.verticalTravel()) this.creature.motionY = 0D;
                this.creature.motionZ = 0D;
            }
            return true;
        }

        double speed = this.creature.getEntityAttribute(SharedMonsterAttributes.MOVEMENT_SPEED).getAttributeValue() * rushState.speedMultiplier();
        double radians = Math.toRadians(rushState.travelYaw());
        boolean threeDimensionalRush = rushState.verticalTravel()
                && (this.creature.isInSwimmableBlock() || this.creature.isFlying());
        double pitch = threeDimensionalRush ? Math.toRadians(rushState.travelPitch()) : 0D;
        double verticalMovement = 0D;
        if (threeDimensionalRush) verticalMovement = -Math.sin(pitch) * speed;
        else if (rushState.verticalTravel()) verticalMovement = this.creature.motionY;
        Vec3d movement = new Vec3d(-Math.sin(radians) * Math.cos(pitch) * speed,
                verticalMovement, Math.cos(radians) * Math.cos(pitch) * speed);
        Map<Entity, Double> entities = new HashMap<>();
        Map<Entity, RiftLibCollisionHitbox<?>> struckParts = new HashMap<>();
        Map<BlockPos, Double> blocks = new HashMap<>();
        double firstContact = 2D;
        List<AnimatedBoundingBox> zones = this.creature.getAnimationData().getAnimatedBoundingBoxesByTag().get("frontZone");
        if (!this.creature.world.isRemote && move.getMakesContact() && zones != null) {
            for (AnimatedBoundingBox zone : zones) {
                AxisAlignedBB bounds = this.creature.getAnimationData().getWorldSpaceAABB(zone.getName());
                if (bounds == null) continue;
                AxisAlignedBB sweep = bounds.expand(movement.x, movement.y, movement.z);
                for (Entity entity : HitboxBounds.candidates(this.creature.world, this.creature, sweep, null)) {
                    if (!entity.isEntityAlive() || !entity.canBeCollidedWith()
                            || entity.getLowestRidingEntity() == this.creature.getLowestRidingEntity()
                            || entity instanceof MultiPartEntityPart part && part.parent == this.creature
                    ) {
                        continue;
                    }
                    if (HitboxBounds.of(entity) instanceof HitboxBounds hitboxes) {
                        for (RiftLibCollisionHitbox<?> part : hitboxes.parts()) {
                            if (part.isDisabled()) continue;
                            double progress = part.shape().sweep(bounds, movement);
                            if (progress > 1D || progress >= entities.getOrDefault(entity, 2D)) continue;
                            entities.put(entity, progress);
                            struckParts.put(entity, part);
                            firstContact = Math.min(firstContact, progress);
                        }
                        continue;
                    }
                    double contact = this.contactProgress(bounds, entity.getEntityBoundingBox(), movement);
                    if (contact > 1D) continue;
                    entities.merge(entity, contact, Math::min);
                    firstContact = Math.min(firstContact, contact);
                }
                for (BlockPos position : BlockPos.getAllInBoxMutable(new BlockPos(sweep.minX, sweep.minY, sweep.minZ),
                        new BlockPos(Math.ceil(sweep.maxX) - 1D, Math.ceil(sweep.maxY) - 1D, Math.ceil(sweep.maxZ) - 1D))
                ) {
                    IBlockState state = this.creature.world.getBlockState(position);
                    AxisAlignedBB collision = state.getCollisionBoundingBox(this.creature.world, position);
                    if (collision == null) continue;
                    double contact = this.contactProgress(bounds, collision.offset(position), movement);
                    if (contact > 1D) continue;
                    blocks.merge(position.toImmutable(), contact, Math::min);
                    firstContact = Math.min(firstContact, contact);
                }
            }
        }

        if (!this.creature.world.isRemote && (firstContact <= 1D || !this.creature.isWithinDeploymentRange(
                this.creature.posX + movement.x, this.creature.posY + movement.y, this.creature.posZ + movement.z))
        ) {
            if (firstContact <= 1D) {
                if (rushState.stopOnImpact()) {
                    this.creature.move(MoverType.SELF, movement.x * firstContact, movement.y * firstContact, movement.z * firstContact);
                }
                if (this.creature.getRushImpactEffect() != null) {
                    this.creature.getRushImpactEffect().accept(this.creature);
                }
                Set<Integer> hitVictims = new HashSet<>();

                //attack hit entities
                for (Map.Entry<Entity, Double> hit : entities.entrySet()) {
                    if (rushState.stopOnImpact() && hit.getValue() > firstContact + 1E-6D) continue;
                    Entity entity = hit.getKey();
                    Entity victim = entity instanceof MultiPartEntityPart part ? (Entity) part.parent : entity;
                    if (this.creature.isRelatedToEntity(entity) || !hitVictims.add(victim.getEntityId())) continue;
                    RiftLibCollisionHitbox<?> partHit = struckParts.get(entity);
                    boolean attacked;
                    if (partHit == null) attacked = this.creature.attackEntityWithMove(entity);
                    else attacked = ScopedValue.where(HitboxTicker.STRUCK_PART, partHit).call(() -> this.creature.attackEntityWithMove(entity));
                    if (attacked && rushState.includeKnockback()) {
                        this.creature.knockbackEntity(victim, 2D, 0.5D);
                    }
                }

                boolean canGrief = ForgeEventFactory.getMobGriefingEvent(this.creature.world, this.creature);
                for (Map.Entry<BlockPos, Double> hit : blocks.entrySet()) {
                    if (rushState.stopOnImpact() && hit.getValue() > firstContact + 1E-6D) continue;
                    BlockPos position = hit.getKey();
                    this.creature.applyRecoilDamage(CreatureMoveHelper.calculateDamage(this.creature, null));

                    if (!canGrief || !this.creature.canBreakBlock(position)
                            || this.creature.getCreaturePathNavigate().isBlockBreakTemporarilyDenied(position)) continue;
                    IBlockState state = this.creature.world.getBlockState(position);
                    if (ForgeEventFactory.onEntityDestroyBlock(this.creature, position, state)) {
                        CreatureBlockQuery.destroyBlock(this.creature.world, position, state);
                    }
                    else this.creature.getCreaturePathNavigate().markBlockBreakDenied(position);
                }
                if (canGrief) {
                    this.creature.getCreaturePathNavigate().invalidateBlockBreakPathCache();
                }
            }
            if (rushState.stopOnImpact() || !this.creature.isWithinDeploymentRange(
                    this.creature.posX + movement.x, this.creature.posY + movement.y, this.creature.posZ + movement.z)) {
                this.creature.getCreatureMoves().finishCurrentMoveUse(this.creature);
                this.active = false;
                this.creature.motionX = 0D;
                if (rushState.verticalTravel()) this.creature.motionY = 0D;
                this.creature.motionZ = 0D;
                return true;
            }
        }
        if (this.active) {
            this.creature.motionX = movement.x;
            if (threeDimensionalRush) this.creature.motionY = movement.y;
            this.creature.motionZ = movement.z;
        }
        return true;
    }

    private double contactProgress(@NotNull AxisAlignedBB zone, @NotNull AxisAlignedBB collider, @NotNull Vec3d movement) {
        if (!zone.expand(movement.x, movement.y, movement.z).intersects(collider)) return 2D;
        if (zone.intersects(collider)) return 0D;
        Vec3d center = zone.getCenter();
        AxisAlignedBB expanded = collider.grow((zone.maxX - zone.minX) * 0.5D,
                (zone.maxY - zone.minY) * 0.5D, (zone.maxZ - zone.minZ) * 0.5D);
        RayTraceResult contact = expanded.calculateIntercept(center, center.add(movement));
        if (contact == null || movement.lengthSquared() <= 1E-8D) return 2D;
        return Math.clamp(center.distanceTo(contact.hitVec) / Math.sqrt(movement.lengthSquared()), 0D, 1D);
    }

    public enum UpdatePhase {
        TICK,
        TRAVEL
    }

    //transient data between server and client
    public record RushState(
            @NotNull String move, double speedMultiplier, int maxTicks, float yaw, float travelYaw,
            float travelPitch, boolean verticalTravel,
            boolean includeKnockback, boolean stopOnImpact
    ) {
        @NotNull
        public static final RushState EMPTY = new RushState("", 0D, 0, 0f, 0f, 0f, false, false, true);
    }
}
