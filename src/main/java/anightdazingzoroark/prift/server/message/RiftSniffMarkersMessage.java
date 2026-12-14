package anightdazingzoroark.prift.server.message;

import anightdazingzoroark.prift.client.rendering.SniffMarkerRenderer;
import anightdazingzoroark.riftlib.message.RiftLibMessage;
import io.netty.buffer.ByteBuf;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.math.Vec3d;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;

public class RiftSniffMarkersMessage extends RiftLibMessage<RiftSniffMarkersMessage> {
    private int dimension;
    private List<List<Vec3d>> markers = List.of(List.of(), List.of());

    public RiftSniffMarkersMessage() {}

    public RiftSniffMarkersMessage(int dimension, @NotNull List<Vec3d> mobs, @NotNull List<Vec3d> chests) {
        this.dimension = dimension;
        this.markers = List.of(List.copyOf(mobs), List.copyOf(chests));
    }

    @Override
    public void fromBytes(@NotNull ByteBuf buffer) {
        this.dimension = buffer.readInt();
        List<List<Vec3d>> groups = new ArrayList<>();
        for (int group = 0; group < 2; group++) {
            int count = buffer.readInt();
            if (count < 0 || count > 65536) throw new IllegalArgumentException("Invalid sniff marker count");
            List<Vec3d> positions = new ArrayList<>();
            for (int index = 0; index < count; index++) {
                positions.add(new Vec3d(buffer.readDouble(), buffer.readDouble(), buffer.readDouble()));
            }
            groups.add(List.copyOf(positions));
        }
        this.markers = List.copyOf(groups);
    }

    @Override
    public void toBytes(@NotNull ByteBuf buffer) {
        buffer.writeInt(this.dimension);
        for (List<Vec3d> positions : this.markers) {
            buffer.writeInt(positions.size());
            for (Vec3d position : positions) {
                buffer.writeDouble(position.x);
                buffer.writeDouble(position.y);
                buffer.writeDouble(position.z);
            }
        }
    }

    @Override
    public void executeOnServer(MinecraftServer server, RiftSniffMarkersMessage message, EntityPlayer player, MessageContext context) {
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void executeOnClient(Minecraft minecraft, RiftSniffMarkersMessage message, EntityPlayer player, MessageContext context) {
        if (minecraft.world == null || minecraft.world.provider.getDimension() != message.dimension) return;
        SniffMarkerRenderer.addMarkers(minecraft.world, message.markers);
    }
}
