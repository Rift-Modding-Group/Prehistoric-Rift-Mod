package anightdazingzoroark.prift.server.entity.creature.builders;

import anightdazingzoroark.prift.api.PrehistoricRiftAPI;
import anightdazingzoroark.prift.api.creature.Element;
import anightdazingzoroark.prift.api.creature.ICreature;
import anightdazingzoroark.prift.api.creature.RiftCreatureEnums;
import anightdazingzoroark.prift.api.creature.builder.CreatureDomesticationBuilder;
import anightdazingzoroark.prift.api.creature.builder.CreatureMoveSelectorBuilder;
import anightdazingzoroark.prift.api.creature.builder.CreatureNavigationBuilder;
import anightdazingzoroark.prift.api.creature.builder.CreatureSprintBuilder;
import anightdazingzoroark.prift.api.creature.builder.MoveRuleBuilder.MoveCategory;
import anightdazingzoroark.prift.api.creature.builder.RiftCreatureBuilder;
import anightdazingzoroark.prift.api.util.MathUtil;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.SoundEvents;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.WorldServer;
import net.minecraftforge.event.ForgeEventFactory;
import org.jetbrains.annotations.NotNull;

import java.util.Map;

public class CryodrakonBuilder extends RiftCreatureBuilder {
    private static final String PLUME = PrehistoricRiftAPI.MODID + ":cryodrakon_plume";
    private static final String ICICLES = PrehistoricRiftAPI.MODID + ":cryodrakon_icicles";
    private static final int MIN_IMPACT_RADIUS = 4;
    private static final int MAX_IMPACT_RADIUS = 16;
    private static final int COMET_RADIUS = 6;

    public CryodrakonBuilder() {
        this.setName("cryodrakon")
                .setCreatureCategory(RiftCreatureEnums.CreatureCategory.REPTILE)
                .setCreatureDiet(RiftCreatureEnums.CreatureDiet.CARNIVORE)
                .setCreatureElement(Element.ICE)
                .setTributeItemPartName("shard")
                .setStats(7, 6, 9, 8, 5)
                .setScaleRangeForAge(0.75f, 1.75f)
                .setSpawnEggColors(0x172544, 0x74EDFF)
                .setMainHitboxSize(1f, 1.5f)
                .setHitboxInformation()
                .setDaysUntilAdult(7)
                .setNavigation(new CreatureNavigationBuilder().setCanWalk().setCanFly().setCanSprint())
                .setSprint(new CreatureSprintBuilder()
                        .setMaxSprintTicks(300)
                        .setCanTurnWhileSprinting()
                        .setBreakBlocksOnSprint(false)
                        .setOnSprintHitEffect((creature, sprintTicks, hit) -> {
                            int maxTicks = creature.getPhaseConfiguration().getSprint().getMaxSprintTicks();
                            int radius = (int) Math.round(MathUtil.slopeResult(sprintTicks, true, 0D, maxTicks, MIN_IMPACT_RADIUS, MAX_IMPACT_RADIUS));
                            double centerDepth = MathUtil.slopeResult(sprintTicks, true, 0D, maxTicks, 2D, 4D);
                            double particleScale = MathUtil.slopeResult(sprintTicks, true, 0D, maxTicks, 1D, 4D);
                            impact(creature, hit, radius, centerDepth, particleScale);
                        })
                )
                .setDomestication(new CreatureDomesticationBuilder()
                        .setTameFactor(0.15f)
                        .setTamingMethod(RiftCreatureEnums.TamingMethod.TRANQ_THEN_FEED)
                        .setLevelupRate(RiftCreatureEnums.LevelupRate.SLOW)
                        .setControllerRideLocator("controllerPos")
                )
                .addBlockBreakLevel("shovel", 0)
                .addBlockBreakLevel("axe", 2)
                .setBlockBreakAnimations("peck")
                .setCometDive(0.33f, COMET_RADIUS, (creature, hit) ->
                        impact(creature, hit, COMET_RADIUS, 4D, 4D))
                .setSetupAnimations(Map.of("ground", creature -> !creature.isFlying(), "flight", ICreature::isFlying))
                .addParticle("leftVent", PLUME, creature -> creature.isFlying() && creature.isSprinting())
                .addParticle("rightVent", PLUME, creature -> creature.isFlying() && creature.isSprinting())
                .addParticle("leftFrost", ICICLES, ICreature::isEntityAlive)
                .addParticle("rightFrost", ICICLES, ICreature::isEntityAlive)
                .addParticle("chestFrost", ICICLES, ICreature::isEntityAlive)
                .addDefaultTargetWhitelistEntry("human")
                .addDefaultFoodItemWhitelistEntry("meat")
                .setRetaliateWhenAttacked()
                .setMaximumMoveSlots(4)
                .setSpawnMoves("peck", "ice_blade", "icicle_sheet", "ice_beam")
                .setMoveAnimations("peck", "peck")
                .setMoveAnimations("ice_beam", "beam")
                .setMoveAnimations("ice_blade", "ice_blade_left", "ice_blade_right")
                .setMoveAnimations("icicle_sheet", "icicle_sheet")
                .setMoveSelector(new CreatureMoveSelectorBuilder()
                        .setMoveCategorySelector((creature, target) -> {
                            if (target == null || !target.isEntityAlive()) return new MoveCategory[0];
                            if (creature.asEntityLivingBase().getDistanceSq(target) > 16D * 16D) {
                                return new MoveCategory[]{MoveCategory.MELEE};
                            }
                            return new MoveCategory[]{MoveCategory.MELEE, MoveCategory.RANGED};
                        })
                        .setCanSprintToAttack(6D, 32D)
                );
    }

    private static void impact(@NotNull ICreature creature, @NotNull RayTraceResult hit, int radius, double centerDepth, double particleScale) {
        if (!(creature.getEntityWorld() instanceof WorldServer world)) return;
        int radiusSq = radius * radius;
        EntityLivingBase source = creature.asEntityLivingBase();
        Vec3d impact = hit.hitVec;
        BlockPos surface = hit.getBlockPos();
        EnumFacing inward = EnumFacing.DOWN;
        double spread = 0.5D;
        double verticalSpread = 0.35D;

        //freeze entities hit directly by cryodrakon
        if (hit.entityHit instanceof EntityLivingBase target) {
            PrehistoricRiftAPI.applyFreeze(target, 60);
            surface = new BlockPos(target.posX, target.getEntityBoundingBox().minY - 0.01D, target.posZ);
            spread = Math.max(0.35D, target.width * 0.5D);
            verticalSpread = target.height * 0.35D;
        }
        else if (hit.sideHit != null) inward = hit.sideHit.getOpposite();

        //freeze entities within impact area
        AxisAlignedBB area = new AxisAlignedBB(impact, impact).grow(radius);
        for (EntityLivingBase nearby : world.getEntitiesWithinAABB(EntityLivingBase.class, area)) {
            if (nearby == hit.entityHit || !nearby.isEntityAlive()
                    || nearby.getLowestRidingEntity() == source.getLowestRidingEntity()
                    || creature.isRelatedToEntity(nearby)
                    || nearby instanceof EntityPlayer player && (player.isCreative() || player.isSpectator())
            ) {
                continue;
            }
            if (nearby.getEntityBoundingBox().getCenter().squareDistanceTo(impact) <= radiusSq) {
                PrehistoricRiftAPI.applyFreeze(nearby, 60);
            }
        }

        // Keep the ice shards concentrated inside a wider burst of frost and sparks.
        spread *= 1.5D * particleScale;
        verticalSpread *= 1.5D * particleScale;
        world.spawnParticle(
                EnumParticleTypes.BLOCK_CRACK, impact.x, impact.y, impact.z,
                (int) Math.round(112 * particleScale), spread, verticalSpread, spread,
                0.7D, Block.getStateId(Blocks.PACKED_ICE.getDefaultState())
        );
        world.spawnParticle(
                EnumParticleTypes.SNOW_SHOVEL, impact.x, impact.y, impact.z,
                (int) Math.round(80 * particleScale), spread * 1.5D, 0.5D * particleScale, spread * 1.5D, 0.6D
        );
        world.spawnParticle(
                EnumParticleTypes.CLOUD, impact.x, impact.y, impact.z,
                (int) Math.round(12 * particleScale), spread * 1.5D, 0.4D * particleScale, spread * 1.5D, 0.25D
        );
        world.spawnParticle(
                EnumParticleTypes.FIREWORKS_SPARK, true, impact.x, impact.y, impact.z,
                (int) Math.round(48 * particleScale), spread * 2D, 0.6D * particleScale, spread * 2D, 0.5D
        );
        world.playSound(null, impact.x, impact.y, impact.z, SoundEvents.BLOCK_GLASS_BREAK, SoundCategory.HOSTILE, 1.7f, 0.65f);

        // Carve from the struck face, respecting griefing and block protections.
        if (surface == null || !ForgeEventFactory.getMobGriefingEvent(world, source)) return;
        for (int u = -radius; u <= radius; u++) {
            for (int v = -radius; v <= radius; v++) {
                int distanceSq = u * u + v * v;
                if (distanceSq > radiusSq) continue;
                BlockPos position = switch (inward.getAxis()) {
                    case X -> surface.add(0, u, v);
                    case Y -> surface.add(u, 0, v);
                    case Z -> surface.add(u, v, 0);
                };
                int depth = (int) Math.round(MathUtil.slopeResult(distanceSq, true, 0D, radiusSq, centerDepth, 0D));
                for (int layer = 0; layer <= depth; layer++) {
                    if (!world.isBlockLoaded(position) || !world.getWorldBorder().contains(position)) break;
                    IBlockState state = world.getBlockState(position);
                    Block block = state.getBlock();
                    if (!state.isFullCube() || block.hasTileEntity(state) || state.getBlockHardness(world, position) < 0f
                            || !block.canEntityDestroy(state, world, position, source)
                            || !ForgeEventFactory.onEntityDestroyBlock(source, position, state)) break;
                    BlockPos next = position.offset(inward);
                    if (layer == depth || !world.isBlockLoaded(next) || !world.getBlockState(next).isFullCube()) {
                        world.setBlockState(position, Blocks.PACKED_ICE.getDefaultState(), 3);
                        break;
                    }
                    if (state.getMaterial() == Material.ICE || state.getMaterial() == Material.PACKED_ICE) {
                        if (!world.setBlockState(position, Blocks.FLOWING_WATER.getDefaultState())) break;
                    }
                    else if (!world.setBlockToAir(position)) break;
                    position = next;
                }
            }
        }
    }
}
