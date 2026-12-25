package anightdazingzoroark.prift.server.message;

import anightdazingzoroark.prift.server.effect.RiftStunnedEffect;
import anightdazingzoroark.prift.server.properties.PlayerPartyProperties;
import anightdazingzoroark.riftlib.message.RiftLibMessage;
import io.netty.buffer.ByteBuf;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.server.MinecraftServer;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

public class RiftPartyActionMessage extends RiftLibMessage<RiftPartyActionMessage> {
    private byte action;
    private int firstPosition = -1;
    private int secondPosition = -1;

    public RiftPartyActionMessage() {}

    public RiftPartyActionMessage(Action action) {
        this.action = (byte) action.ordinal();
    }

    public RiftPartyActionMessage(Action action, int firstPosition, int secondPosition) {
        this.action = (byte) action.ordinal();
        this.firstPosition = firstPosition;
        this.secondPosition = secondPosition;
    }

    @Override
    public void fromBytes(ByteBuf buffer) {
        this.action = buffer.readByte();
        this.firstPosition = buffer.readInt();
        this.secondPosition = buffer.readInt();
    }

    @Override
    public void toBytes(ByteBuf buffer) {
        buffer.writeByte(this.action);
        buffer.writeInt(this.firstPosition);
        buffer.writeInt(this.secondPosition);
    }

    @Override
    public void executeOnServer(MinecraftServer server, RiftPartyActionMessage message, EntityPlayer player, MessageContext messageContext) {
        if (RiftStunnedEffect.blocksActions(player)) return;
        if (message.action < 0 || message.action >= Action.values().length) return;

        PlayerPartyProperties playerParty = PlayerPartyProperties.get(player);
        if (playerParty == null) return;

        switch (Action.values()[message.action]) {
            case SELECT_PREVIOUS -> playerParty.selectPreviousPartyMember();
            case SELECT_NEXT -> playerParty.selectNextPartyMember();
            case DEPLOY_OR_DISMISS -> playerParty.toggleSelectedPartyMember();
            case SWAP -> playerParty.swapPartyMembers(message.firstPosition, message.secondPosition);
            case TOGGLE_PARTY_MEMBER -> playerParty.togglePartyMember(message.firstPosition);
            case TELEPORT_SELECTED -> playerParty.teleportPartyMember(playerParty.getSelectedPosition());
            case TELEPORT_PARTY_MEMBER -> playerParty.teleportPartyMember(message.firstPosition);
        }
    }

    @Override
    public void executeOnClient(Minecraft minecraft, RiftPartyActionMessage message, EntityPlayer player, MessageContext messageContext) {}

    public enum Action {
        SELECT_PREVIOUS,
        SELECT_NEXT,
        DEPLOY_OR_DISMISS,
        SWAP,
        TOGGLE_PARTY_MEMBER,
        TELEPORT_SELECTED,
        TELEPORT_PARTY_MEMBER
    }
}
