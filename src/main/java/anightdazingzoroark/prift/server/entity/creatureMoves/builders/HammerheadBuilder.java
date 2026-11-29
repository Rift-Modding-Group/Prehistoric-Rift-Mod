package anightdazingzoroark.prift.server.entity.creatureMoves.builders;

import anightdazingzoroark.prift.api.creature.CreatureMoveGraphic;
import anightdazingzoroark.prift.api.creature.Element;
import anightdazingzoroark.prift.api.creature.builder.CreatureMoveBuilder;
import anightdazingzoroark.prift.server.sound.RiftSounds;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.Vec3d;

public class HammerheadBuilder extends CreatureMoveBuilder {
    public HammerheadBuilder() {
        this.setStaminaCost(0.25f)
                .setBasePower(120)
                .setElement(Element.GUARD)
                .setRequireFindTargetToUse()
                .setMoveType(CreatureMoveBuilder.MoveType.PHYSICAL)
                .setCooldown(600)
                .setOnMoveBeginEffect((creature, target) -> creature.createMoveGraphic(
                        new CreatureMoveGraphic(
                                "mallet", "animation.move_graphic.hammerhead",
                                "stompOrigin", CreatureMoveGraphic.Placement.LOCATOR
                        ),
                        target
                ))
                .setOnMoveHitEffect(creature -> {
                    creature.setRecoilDamage(damage -> damage * 0.5D);
                    creature.createOffenseHitboxesByTag("frontZone", 4);

                    Vec3d creaturePos = creature.getPositionVector();
                    creature.getEntityWorld().playSound(
                            null, creaturePos.x, creaturePos.y, creaturePos.z,
                            RiftSounds.getSound("hammerhead.use"),
                            SoundCategory.NEUTRAL, 1f, 1f
                    );
                });
    }
}
