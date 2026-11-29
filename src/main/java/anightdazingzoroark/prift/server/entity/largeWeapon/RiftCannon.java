package anightdazingzoroark.prift.server.entity.largeWeapon;

import anightdazingzoroark.prift.api.projectile.ProjectileBuilder;
import anightdazingzoroark.prift.server.entity.projectile.RiftProjectile;
import anightdazingzoroark.prift.server.item.RiftItems;
import anightdazingzoroark.riftlib.inventory.RiftLibInventoryHandler;
import anightdazingzoroark.riftlib.core.manager.AnimationDataEntityNonLiving;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.SoundEvents;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.world.World;
import net.minecraftforge.event.ForgeEventFactory;
import org.jetbrains.annotations.NotNull;

public class RiftCannon extends RiftLargeWeapon {
    public static final float MIN_X_ROTATION = -15f;
    public static final float MAX_X_ROTATION = 0f;
    private static final float SCALE = 0.75f;

    public RiftCannon(@NotNull World world) {
        super(world, RiftItems.CANNON, RiftItems.CANNONBALL);
        this.setSize(1f, 1f);
    }

    @Override
    protected void setRotation(float yaw, float pitch) {
        super.setRotation(yaw, Math.clamp(pitch, MIN_X_ROTATION, MAX_X_ROTATION));
    }

    @Override
    public void launchProjectile(@NotNull EntityPlayer player, boolean fromCommandConsole) {
        if (this.world.isRemote || this.isDead || (this.getControllingPassenger() != player && !fromCommandConsole) || this.firingCooldown > 0) {
            return;
        }
        RiftLibInventoryHandler.ItemSearchResult ammo = this.weaponInventory.findItem(
                RiftLibInventoryHandler.ItemSearchDirection.LAST_TO_FIRST, RiftItems.CANNONBALL
        );

        if (!ammo.successful() && !player.isCreative()) {
            player.sendStatusMessage(new TextComponentTranslation("reminder.cannon_no_ammo"), true);
            return;
        }

        if (!this.isRotationLocked() && !fromCommandConsole) this.setRotation(player.rotationYaw, player.rotationPitch);
        Vec3d direction = this.getLookVec();
        RiftProjectile cannonball = new RiftProjectile(
                player, new ProjectileBuilder()
                    .setName("cannonball")
                    .setProjectileModel(ProjectileBuilder.ProjectileModel.CUBE)
                    .setImpactSoundEvent(SoundEvents.ENTITY_GENERIC_EXPLODE)
                    .setOnImpactFromPlayerEffect((shooter, projectile, hitEntity, hitPos) -> {
                        projectile.getEntityWorld().newExplosion(
                                this, hitPos.x, hitPos.y, hitPos.z, 6f, false,
                                ForgeEventFactory.getMobGriefingEvent(projectile.getEntityWorld(), this)
                        );
                    }),
                shooter -> 0D
        );
        cannonball.setPosition(
                this.posX + direction.x * 2.5D,
                this.posY + 0.75D + direction.y * 2.5D,
                this.posZ + direction.z * 2.5D
        );
        cannonball.shoot(direction.x, direction.y, direction.z, 1.6f, 0f);
        if (this.world.spawnEntity(cannonball)) {
            if (ammo.successful() && !player.isCreative()) this.weaponInventory.extractItem(ammo.slot(), 1, false);
            this.firingCooldown = 30;
            this.world.playSound(
                    null, this.posX, this.posY, this.posZ,
                    SoundEvents.ENTITY_GENERIC_EXPLODE, SoundCategory.PLAYERS, 1f, 1f
            );
        }
    }

    public double[] riderOffset() {
        double yaw = Math.toRadians(this.rotationYaw);
        return new double[]{1.5D * Math.sin(yaw) * SCALE, 0, -1.5D * Math.cos(yaw) * SCALE};
    }

    @Override
    public void initializeAnimationData(@NotNull AnimationDataEntityNonLiving animationData) {
        animationData.setScale(SCALE);
        animationData.addAnimation("animation.cannon.look");
    }
}
