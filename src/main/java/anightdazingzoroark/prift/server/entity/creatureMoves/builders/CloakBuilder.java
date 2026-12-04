package anightdazingzoroark.prift.server.entity.creatureMoves.builders;

import anightdazingzoroark.prift.api.creature.Element;
import anightdazingzoroark.prift.api.creature.RiftCreatureEnums.CreatureDeployment;
import anightdazingzoroark.prift.api.creature.builder.CreatureMoveBuilder;
import anightdazingzoroark.prift.api.creature.builder.MoveRuleBuilder;
import anightdazingzoroark.prift.server.sound.RiftSounds;
import net.minecraft.util.SoundCategory;

public class CloakBuilder extends CreatureMoveBuilder {
    public CloakBuilder() {
        this.setElement(Element.DARK)
                .setMoveType(MoveType.STATUS)
                .setPreventMovement()
                .setOnMoveHitEffect(creature -> creature.setCloaked(!creature.isCloaked()))
                .setCooldown(creature -> creature.isCloaked() ? 0 : 200);
    }

    public static class Rule extends MoveRuleBuilder {
        public Rule() {
            super("cloak", MoveCategory.STATUS);
            this.setPriorityPredicate((creature, target) -> {
                if (target != null && target.isEntityAlive()) return false;
                if (!creature.isTamed()) return !creature.isCloaked() && !creature.getWasRecentlyHit();
                if (creature.isCloaked()) return creature.getDeploymentType() == CreatureDeployment.PARTY;
                return creature.getDeploymentType() == CreatureDeployment.BASE && !creature.getWasRecentlyHit();
            });
        }
    }
}
