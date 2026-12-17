package anightdazingzoroark.prift.server.entity.creatureMoves.builders;

import anightdazingzoroark.prift.api.PrehistoricRiftAPI;
import anightdazingzoroark.prift.api.creature.Element;
import anightdazingzoroark.prift.api.creature.builder.CreatureMoveBuilder;
import anightdazingzoroark.prift.api.creature.builder.MoveRuleBuilder;
import anightdazingzoroark.prift.server.sound.RiftSounds;
import anightdazingzoroark.riftlib.sounds.RiftLibSoundHelper;
import net.minecraft.init.MobEffects;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.SoundCategory;

public class ScaleShedBuilder extends CreatureMoveBuilder {
    public ScaleShedBuilder() {
        this.setStaminaCost(0.25f)
                .setRequireFindTargetToUse()
                .setElement(Element.GUARD)
                .setMoveType(CreatureMoveBuilder.MoveType.STATUS)
                .setOnMoveBeginEffect((creature, target) -> {
                    RiftLibSoundHelper.playLoopingSound(
                            creature.getAnimationData().getHolder(),
                            RiftSounds.getSound("generic_move.scale_shed"),
                            SoundCategory.NEUTRAL
                    );
                })
                .setOnMoveEndEffect(creature -> {
                    RiftLibSoundHelper.stopLoopingSound(
                            creature.getAnimationData().getHolder(),
                            RiftSounds.getSound("generic_move.scale_shed"),
                            SoundCategory.NEUTRAL
                    );
                    PrehistoricRiftAPI.applyDefenseDown(creature.getAnimationData().getHolder(), 600, 2);
                    creature.addPotionEffect(new PotionEffect(MobEffects.SPEED, 600, 2));
                })
                .setUseLookBasedFacing()
                .setCooldown(900);
    }

    public static class Rule extends MoveRuleBuilder {
        public Rule() {
            super("scale_shed", MoveCategory.STATUS);
            this.setPriorityPredicate((creature, target) -> {
                if (target == null || !target.isEntityAlive()) return false;
                boolean atInterval = creature.getTicksExisted() % 300 == 0;
                boolean canUse = creature.getEntityWorld().rand.nextInt(4) == 0;
                return atInterval && canUse;
            });
        }
    }
}
