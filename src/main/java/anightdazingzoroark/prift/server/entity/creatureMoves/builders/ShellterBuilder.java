package anightdazingzoroark.prift.server.entity.creatureMoves.builders;

import anightdazingzoroark.prift.api.creature.Element;
import anightdazingzoroark.prift.api.creature.builder.CreatureMoveBuilder;
import anightdazingzoroark.prift.api.creature.builder.MoveRuleBuilder;
import anightdazingzoroark.prift.server.sound.RiftSounds;
import net.minecraft.util.SoundCategory;

public class ShellterBuilder extends CreatureMoveBuilder {
    public ShellterBuilder() {
        this.setElement(Element.GUARD)
                .setMoveType(MoveType.STATUS)
                .setPreventMovement()
                .setPhaseTransition()
                .setCooldown(20)
                .setCanUse(creature -> creature.getCreatureType().getPhaseBuilderMaps().containsKey("shell"))
                .setOnMoveBeginEffect((creature, target) -> {
                    String sound = creature.getPhase().equals("shell") ? "ankylosaurus.shellter_out" : "ankylosaurus.shellter_in";
                    creature.playSound(RiftSounds.getSound(sound), SoundCategory.NEUTRAL, 1f, 1f);
                })
                .setOnMoveHitEffect(creature -> {
                    String phase = creature.getCurrentMovePhase().equals("shell") ? "" : "shell";
                    creature.setPhase(phase);
                });
    }

    public static class Rule extends MoveRuleBuilder {
        public Rule() {
            super("shellter", MoveCategory.STATUS);
            this.setPriorityPredicate((creature, target) -> {
                if (creature.getPhase().equals("shell")) return creature.getHealth() >= creature.getMaxHealth() * 0.75f;
                return creature.getHealth() <= creature.getMaxHealth() * 0.25f;
            })
                    .setDontPathToTarget();
        }
    }
}
