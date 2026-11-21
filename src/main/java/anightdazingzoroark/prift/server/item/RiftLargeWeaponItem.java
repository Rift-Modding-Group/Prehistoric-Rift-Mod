package anightdazingzoroark.prift.server.item;

import anightdazingzoroark.prift.server.entity.largeWeapon.RiftLargeWeapon;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import org.jetbrains.annotations.NotNull;

import java.util.function.Function;

public class RiftLargeWeaponItem extends Item {
    @NotNull
    private final Function<World, ? extends RiftLargeWeapon> factory;

    public RiftLargeWeaponItem(@NotNull Function<World, ? extends RiftLargeWeapon> factory) {
        this.factory = factory;
        this.setMaxStackSize(1);
    }

    @Override
    @NotNull
    public EnumActionResult onItemUse(
            @NotNull EntityPlayer player, @NotNull World world, @NotNull BlockPos pos,
            @NotNull EnumHand hand, @NotNull EnumFacing facing, float hitX, float hitY, float hitZ
    ) {
        BlockPos placement = pos.offset(facing);
        if (!player.canPlayerEdit(placement, facing, player.getHeldItem(hand))) return EnumActionResult.FAIL;
        if (world.isRemote) return EnumActionResult.SUCCESS;

        RiftLargeWeapon weapon = this.factory.apply(world);
        weapon.setPositionAndRotation(placement.getX() + 0.5D, placement.getY(), placement.getZ() + 0.5D,
                player.rotationYaw, 0f);
        if (!world.getCollisionBoxes(weapon, weapon.getEntityBoundingBox()).isEmpty()
                || !world.checkNoEntityCollision(weapon.getEntityBoundingBox()) || !world.spawnEntity(weapon)) {
            return EnumActionResult.FAIL;
        }
        if (!player.isCreative()) player.getHeldItem(hand).shrink(1);
        return EnumActionResult.SUCCESS;
    }
}
