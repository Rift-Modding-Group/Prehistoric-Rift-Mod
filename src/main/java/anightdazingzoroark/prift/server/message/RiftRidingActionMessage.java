package anightdazingzoroark.prift.server.message;

import anightdazingzoroark.prift.server.effect.RiftStunnedEffect;
import anightdazingzoroark.prift.server.entity.ai.pathfinding.RiddenLeapRequest;
import anightdazingzoroark.prift.server.entity.creature.RiftCreature;
import anightdazingzoroark.prift.server.entity.largeWeapon.RiftLargeWeapon;
import anightdazingzoroark.riftlib.message.RiftLibMessage;
import io.netty.buffer.ByteBuf;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.server.MinecraftServer;
import net.minecraftforge.event.ForgeEventFactory;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

public class RiftRidingActionMessage extends RiftLibMessage<RiftRidingActionMessage> {
    private byte action;
    private int value;
    private boolean active;

    public RiftRidingActionMessage() {}

    public RiftRidingActionMessage(Action action, int value, boolean active) {
        this.action = (byte) action.ordinal();
        this.value = value;
        this.active = active;
    }

    @Override
    public void fromBytes(ByteBuf buffer) {
        this.action = buffer.readByte();
        this.value = buffer.readInt();
        this.active = buffer.readBoolean();
    }

    @Override
    public void toBytes(ByteBuf buffer) {
        buffer.writeByte(this.action);
        buffer.writeInt(this.value);
        buffer.writeBoolean(this.active);
    }

    @Override
    public void executeOnServer(MinecraftServer server, RiftRidingActionMessage message, EntityPlayer player, MessageContext messageContext) {
        if (RiftStunnedEffect.blocksActions(player)) return;
        if (message.action < 0 || message.action >= Action.values().length) return;
        if (player.getRidingEntity() instanceof RiftLargeWeapon weapon) {
            if (Action.values()[message.action] == Action.FIRE_LARGE_WEAPON) weapon.launchProjectile(player, false);
            return;
        }
        if (!(player.getRidingEntity() instanceof RiftCreature creature) || creature.getControllingPassenger() != player
                || RiftStunnedEffect.blocksActions(creature)) {
            return;
        }

        switch (Action.values()[message.action]) {
            case START_MOVE -> creature.useMoveFromRider(player, message.value);
            case RELEASE_MOVE -> creature.releaseMoveFromRider(player);
            case JUMP -> creature.getCreatureMoveHelper().getLeapHelper().jumpFromRider(player, new RiddenLeapRequest.Charged(message.value, message.active));
            case SET_SPRINTING -> creature.getSprintHelper().setSprintingFromRider(player, message.active);
            case SET_BLOCK_BREAK -> creature.setUseBlockBreak(message.active);
            case SET_SWIM_DIRECTION -> {
                if (creature.riderCanControl() && !creature.isBoxSitting()
                        && (creature.isInSwimmableBlock() || creature.isFlying()
                        || creature.getNavigationBuilder().getCanFly() && !creature.bodyTouchingLiquid())) {
                    creature.setRiddenSwimDirection(message.value);
                    if (!creature.isFlying() && !creature.isInSwimmableBlock()
                            && creature.getNavigationBuilder().getCanFly() && message.value > 0) {
                        creature.setFlying(true);
                    }
                }
                else creature.setRiddenSwimDirection(0);
            }
            case START_BLOCK_BREAK -> {
                if (creature.getUseBlockBreak() && creature.isEntityAlive() && creature.riderCanControl()
                        && !creature.isBoxSitting() && !creature.isLeaping() && !creature.isMoveUseBlocked()
                        && !creature.getBlockBreakAnimations().isEmpty()
                        && (!creature.bodyTouchingLiquid() || creature.getNavigationBuilder() != null && creature.getNavigationBuilder().getCanSwim())
                        && ForgeEventFactory.getMobGriefingEvent(creature.world, creature)) {
                    creature.setBreakingBlocks(true);
                }
            }
            case FIRE_LARGE_WEAPON -> {}
        }
    }

    @Override
    public void executeOnClient(Minecraft minecraft, RiftRidingActionMessage message, EntityPlayer player, MessageContext messageContext) {}

    public enum Action {
        START_MOVE,
        RELEASE_MOVE,
        JUMP,
        SET_SPRINTING,
        SET_BLOCK_BREAK,
        FIRE_LARGE_WEAPON,
        START_BLOCK_BREAK,
        SET_SWIM_DIRECTION
    }
}
