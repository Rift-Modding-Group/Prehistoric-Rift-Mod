package anightdazingzoroark.prift.server.entity.creatureMoves.moveResult;

import anightdazingzoroark.prift.api.creature.builder.MoveRuleBuilder;
import anightdazingzoroark.prift.server.entity.creature.RiftCreature;
import anightdazingzoroark.prift.server.entity.creature.RiftCreatureBurrowHelper;
import org.jetbrains.annotations.NotNull;

public class BurrowMoveResultTicker extends AbstractMoveResultTicker {
    public BurrowMoveResultTicker(@NotNull RiftCreature creature, @NotNull MoveRuleBuilder rule) {
        super(creature, rule);
        RiftCreatureBurrowHelper.begin(creature, creature.getAttackTarget());
    }

    @Override
    public boolean canContinueTicking() {
        return this.creature.isBurrowing();
    }

    @Override
    public void onUpdate() {
        this.creature.getNavigator().clearPath();
    }

    @Override
    public void onEndTicker() {
        this.creature.getBurrowHelper().cancel();
    }

    @Override
    public boolean isOverridableWhileUsed() {
        return false;
    }
}
