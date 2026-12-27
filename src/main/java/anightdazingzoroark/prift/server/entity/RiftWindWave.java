package anightdazingzoroark.prift.server.entity;

import anightdazingzoroark.prift.RiftInitialize;
import anightdazingzoroark.prift.api.creature.Element;
import anightdazingzoroark.prift.api.creature.ICreature;
import anightdazingzoroark.prift.api.util.TriConsumer;
import anightdazingzoroark.prift.api.creature.builder.CreatureMoveBuilder;
import anightdazingzoroark.prift.server.entity.creature.CreatureBlockQuery;
import anightdazingzoroark.prift.server.entity.creature.RiftCreature;
import anightdazingzoroark.prift.server.entity.creatureMoves.CreatureMoveHelper;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.DamageSource;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraftforge.event.ForgeEventFactory;
import net.minecraftforge.event.world.WorldEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * A moving gust that retains its damage after the casting animation ends.
 * */
@Mod.EventBusSubscriber(modid = RiftInitialize.MODID)
public class RiftWindWave {
    public static double WIDTH = 6D;
    public static double HEIGHT = 1.875D;
    public static double DEPTH = 0.6D;
    public static double RANGE = 6D;
    public static double SPEED = 0.3D;
    private static final List<RiftWindWave> activeWaves = new ArrayList<>();

    @NotNull
    private final RiftCreature creator;
    @NotNull
    private final World world;
    @NotNull
    private AxisAlignedBB bounds;
    @NotNull
    private final Vec3d direction;
    @NotNull
    private final DamageSource damageSource;
    private final float damage;
    private double remainingDistance;
    @NotNull
    private final Set<UUID> hitEntities = new HashSet<>();
    @NotNull
    private final TriConsumer<ICreature, EntityLivingBase, Vec3d> hitEffect;
    private final boolean breaksWeakBlocks;

    private RiftWindWave(
            @NotNull RiftCreature creator, @NotNull CreatureMoveBuilder move,
            @NotNull TriConsumer<ICreature, EntityLivingBase, Vec3d> hitEffect, boolean breaksWeakBlocks
    ) {
        this.creator = creator;
        this.hitEffect = hitEffect;
        this.breaksWeakBlocks = breaksWeakBlocks;
        this.world = creator.world;
        double scale = creator.getAnimationData().getScale();
        double yaw = Math.toRadians(creator.getAnimationData().getModelYaw());
        this.direction = new Vec3d(-Math.sin(yaw), 0D, Math.cos(yaw));
        this.bounds = createBounds(creator.getPositionVector(), this.direction, scale);
        this.remainingDistance = RANGE * scale;
        this.damage = (float) CreatureMoveHelper.calculateDamage(creator, null, move);
        Element element;
        if (move.getElementProvider() != null) {
            element = move.getElementProvider().apply(creator);
        }
        else element = move.getElement();
        this.damageSource = RiftDamage.getElementDamageSource("mob", creator, creator, element);
    }

    public static void spawn(
            @NotNull ICreature source, @NotNull TriConsumer<ICreature, EntityLivingBase, Vec3d> hitEffect,
            boolean breaksWeakBlocks
    ) {
        if (!(source.asEntityLivingBase() instanceof RiftCreature creator) || creator.world.isRemote) return;
        CreatureMoveBuilder move = creator.getCreatureMoves().getMoveBuilderCurrentMove();
        if (move != null) activeWaves.add(new RiftWindWave(creator, move, hitEffect, breaksWeakBlocks));
    }

    @NotNull
    public static AxisAlignedBB createBounds(@NotNull Vec3d position, @NotNull Vec3d direction, double scale) {
        Vec3d center = position.add(direction.scale((0.5D + DEPTH * 0.5D) * scale));
        double halfX = (Math.abs(direction.z) * WIDTH + Math.abs(direction.x) * DEPTH) * scale * 0.5D;
        double halfZ = (Math.abs(direction.x) * WIDTH + Math.abs(direction.z) * DEPTH) * scale * 0.5D;
        return new AxisAlignedBB(
                center.x - halfX, position.y, center.z - halfZ,
                center.x + halfX, position.y + HEIGHT * scale, center.z + halfZ
        );
    }

    @SubscribeEvent
    public static void onWorldTick(@NotNull TickEvent.WorldTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.world.isRemote) return;
        Iterator<RiftWindWave> iterator = activeWaves.iterator();
        while (iterator.hasNext()) {
            RiftWindWave wave = iterator.next();
            if (wave.world != event.world) continue;
            if (wave.creator.isDead || wave.creator.world != wave.world || wave.remainingDistance <= 0D) {
                iterator.remove();
                continue;
            }
            double distance = Math.min(SPEED, wave.remainingDistance);
            Vec3d movement = wave.direction.scale(distance);
            AxisAlignedBB swept = wave.bounds.expand(movement.x, movement.y, movement.z);
            for (EntityLivingBase target : event.world.getEntitiesWithinAABB(EntityLivingBase.class, swept)) {
                if (!target.isEntityAlive() || wave.creator.isRelatedToEntity(target)
                        || target.getLowestRidingEntity() == wave.creator.getLowestRidingEntity()
                        || wave.hitEntities.contains(target.getUniqueID())
                        || RiftSwirler.contactProgress(wave.bounds, target.getEntityBoundingBox(), movement) > 1D) continue;
                wave.hitEntities.add(target.getUniqueID());
                if (wave.damage > 0f) target.attackEntityFrom(wave.damageSource, wave.damage);
                wave.hitEffect.accept(wave.creator, target, wave.direction);
            }
            if (wave.breaksWeakBlocks && ForgeEventFactory.getMobGriefingEvent(event.world, wave.creator)) {
                for (BlockPos position : BlockPos.getAllInBoxMutable(new BlockPos(swept.minX, swept.minY, swept.minZ),
                        new BlockPos(Math.ceil(swept.maxX) - 1D, Math.ceil(swept.maxY) - 1D, Math.ceil(swept.maxZ) - 1D))) {
                    if (RiftSwirler.contactProgress(wave.bounds, new AxisAlignedBB(position), movement) > 1D) continue;
                    IBlockState state = event.world.getBlockState(position);
                    float hardness = state.getBlockHardness(event.world, position);
                    if (hardness > 0f && hardness <= 1f
                            && state.getBlock().canEntityDestroy(state, event.world, position, wave.creator)) {
                        CreatureBlockQuery.destroyBlock(event.world, position, state);
                    }
                }
            }
            wave.bounds = wave.bounds.offset(movement);
            wave.remainingDistance = Math.max(0D, wave.remainingDistance - distance);
            if (wave.remainingDistance <= 0D) iterator.remove();
        }
    }

    @SubscribeEvent
    public static void onWorldUnload(@NotNull WorldEvent.Unload event) {
        activeWaves.removeIf(wave -> wave.world == event.getWorld());
    }
}
