package anightdazingzoroark.prift.server.entity.creatureMoves.builders;

import anightdazingzoroark.prift.api.creature.Element;
import anightdazingzoroark.prift.api.creature.builder.CreatureMoveBuilder;
import anightdazingzoroark.prift.api.creature.builder.CreatureMoveChargeupBuilder;
import anightdazingzoroark.prift.api.creature.builder.MoveRuleBuilder;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.WorldServer;

public class AquaJetBuilder extends CreatureMoveBuilder {
    public AquaJetBuilder() {
        this.setMakesContact()
                .setElement(Element.WATER)
                .setMoveType(MoveType.PHYSICAL)
                .setRequireFindTargetToUse()
                .setStaminaCost(0.08f)
                .setStaminaDrainPerSecond(0.025f)
                .setBasePower(60)
                .setRiddenAimingType(RiddenAimingType.CHARGE)
                .setRiddenPitchBounds(0f, 0f)
                .setMoveChargeupBuilder(new CreatureMoveChargeupBuilder()
                        .setChargeType(CreatureMoveChargeupBuilder.ChargeType.CHARGE_UP_WHILE_USE)
                        .setCanRotateWhileCharging()
                        .setMaxChargeUp(60)
                        .setPrereleaseEndEffect(creature -> creature.prepareRush(4D, 60, false, true, null))
                        .setReleaseDuringUseEffect((creature, chargeUp, target) -> {
                            if (creature.getTicksExisted() % 2 != 0) return;
                            Vec3d origin = creature.getLocatorWorldPos("bodyCenter");
                            ((WorldServer) creature.getEntityWorld()).spawnParticle(
                                    EnumParticleTypes.WATER_SPLASH,
                                    origin.x, origin.y, origin.z, 8, 0.4D, 0.2D, 0.4D, 0.1D
                            );
                        })
                );
    }

    public static class Rule extends MoveRuleBuilder {
        public Rule() {
            super("aqua_jet", MoveCategory.MELEE);
            this.setPriorityPredicate((creature, target) -> {
                        return target != null && target.isEntityAlive()
                                && (creature.bodyTouchingLiquid() || creature.isOnGround());
                    })
                    .setDontPathToTarget();
        }
    }
}
