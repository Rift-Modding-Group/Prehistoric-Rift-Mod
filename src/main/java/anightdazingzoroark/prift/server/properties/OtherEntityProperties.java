package anightdazingzoroark.prift.server.properties;

import anightdazingzoroark.prift.api.creature.Element;
import anightdazingzoroark.prift.api.creature.ICreature;
import anightdazingzoroark.prift.server.effect.RiftEffects;
import anightdazingzoroark.prift.server.entity.RiftDamage;
import anightdazingzoroark.prift.server.entity.creature.RiftCreature;
import anightdazingzoroark.riftlib.RiftLibMod;
import anightdazingzoroark.riftlib.nbtStorageUser.propertySystem.AbstractEntityProperties;
import anightdazingzoroark.riftlib.nbtStorageUser.propertySystem.RiftLibProperty;
import anightdazingzoroark.riftlib.nbtStorageUser.propertyValue.BooleanPropertyValue;
import anightdazingzoroark.riftlib.nbtStorageUser.propertyValue.DoublePropertyValue;
import anightdazingzoroark.riftlib.nbtStorageUser.propertyValue.IntegerPropertyValue;
import anightdazingzoroark.riftlib.sounds.RiftLibSoundHelper;
import anightdazingzoroark.riftlib.util.MiscUtils;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.EntityLiving;
import net.minecraft.init.SoundEvents;
import net.minecraft.util.DamageSource;
import net.minecraft.util.SoundCategory;
import org.jetbrains.annotations.NotNull;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

public class OtherEntityProperties extends AbstractEntityProperties<EntityLivingBase> {
    public static final String PROPERTY_NAME = "OtherProperties";
    private boolean hasAquaRing;

    public OtherEntityProperties(@NotNull String propertyName, @NonNull EntityLivingBase entityHolder) {
        super(propertyName, entityHolder);
    }

    @Nullable
    public static OtherEntityProperties get(@Nullable EntityLivingBase entity) {
        if (entity == null) return null;
        return RiftLibProperty.getProperty(PROPERTY_NAME, entity);
    }

    @Override
    protected void registerDefaults(@NotNull EntityLivingBase entityLivingBase) {
        this.register(new BooleanPropertyValue("StinkBombed", false), false);
        this.register(new BooleanPropertyValue("HasStinkBombGoal", false), false);
        this.register(new IntegerPropertyValue("BleedingStrength", 0));
        this.register(new IntegerPropertyValue("BleedingDuration", 0));
        this.register(new IntegerPropertyValue("SnowedDuration", 0));
        this.register(new IntegerPropertyValue("AquaRingDuration", 0));
        this.register(new IntegerPropertyValue("FlashResistance", 0));
        this.register(new DoublePropertyValue("FlashResistanceExpiresAt", 0D));
        this.register(new IntegerPropertyValue("FlashDuration", 0), false);
        this.register(new BooleanPropertyValue("StunDisabledAI", false));
        this.register(new BooleanPropertyValue("Stunned", false));
    }

    @Override
    public void onTickProperty() {
        int flashDuration = this.get("FlashDuration");
        if (flashDuration > 0) this.set("FlashDuration", flashDuration - 1, flashDuration == 1);

        if (this.getEntityHolder().world.isRemote) {
            if ((boolean) this.get("Stunned")) {
                for (int star = 0; star < 3; star++) {
                    double angle = this.getEntityHolder().ticksExisted * 0.2D + star * Math.TAU / 3D;
                    double radius = Math.max(0.4D, this.getEntityHolder().width * 0.65D);
                    RiftLibMod.PROXY.spawnParticle(
                            "prift:stunned",
                            this.getEntityHolder().posX + Math.cos(angle) * radius,
                            this.getEntityHolder().posY + this.getEntityHolder().height + 0.3D,
                            this.getEntityHolder().posZ + Math.sin(angle) * radius
                    );
                }
            }

            //show bleeding particles
            if (this.isBleeding() && this.getEntityHolder().ticksExisted % 20 == 0) {
                RiftLibMod.PROXY.spawnParticle(
                        "prift:bleed",
                        this.getEntityHolder().posX,
                        this.getEntityHolder().posY + this.getEntityHolder().height / 2D,
                        this.getEntityHolder().posZ,
                        "variable.emission_radius", Double.toString(this.getEntityHolder().width * 0.75D)
                );
            }

            //show snowed particles
            if (this.isSnowed() && this.getEntityHolder().ticksExisted % 20 == 0) {
                RiftLibMod.PROXY.spawnParticle(
                        "prift:snowed",
                        this.getEntityHolder().posX,
                        this.getEntityHolder().posY + this.getEntityHolder().height / 2D,
                        this.getEntityHolder().posZ,
                        "variable.emission_radius", Double.toString(this.getEntityHolder().width * 0.75D)
                );
            }

            //show aqua ring particles
            if (this.hasAquaRing() && this.getEntityHolder().ticksExisted % 2 == 0) {
                RiftLibMod.PROXY.spawnParticle(
                        "prift:aqua_ring",
                        this.getEntityHolder().posX,
                        this.getEntityHolder().posY + this.getEntityHolder().height / 2D,
                        this.getEntityHolder().posZ,
                        "variable.emission_radius", Double.toString(this.getEntityHolder().width * 1.25D)
                );
            }
        }
        else {
            boolean stunned = this.getEntityHolder().isPotionActive(RiftEffects.STUNNED);
            if ((boolean) this.get("Stunned") != stunned) this.set("Stunned", stunned);

            // Also restore saved AI state if the effect was removed while the entity was unloaded.
            if ((boolean) this.get("StunDisabledAI") && !stunned
                    && this.getEntityHolder() instanceof EntityLiving mob) {
                mob.setNoAI(false);
                this.set("StunDisabledAI", false, false);
            }

            //tick bleeding
            int bleedingDuration = this.get("BleedingDuration");
            if (this.isBleeding()) {
                //deal damage based on if entity was moving horizontally
                if (bleedingDuration % 20 == 0) {
                    float damage = ((int) this.get("BleedingStrength") + 1) * (MiscUtils.getEntityHorizontalSpeed(this.getEntityHolder()) > 0 ? 2 : 1);
                    this.getEntityHolder().attackEntityFrom(RiftDamage.RIFT_BLEED, damage);
                }

                //tick down
                this.set("BleedingDuration", bleedingDuration - 1);
            }

            //tick snowed
            int snowedDuration = this.get("SnowedDuration");
            if (this.isSnowed()) this.set("SnowedDuration", snowedDuration - 1);

            //tick aqua ring
            int aquaRingDuration = this.get("AquaRingDuration");
            if (aquaRingDuration > 0) {
                if (!this.hasAquaRing()) this.setAquaRing(0);
                else {
                    if (aquaRingDuration % 100 == 0) {
                        this.getEntityHolder().heal(this.getEntityHolder().getMaxHealth() / 16f);
                    }
                    int newAquaRingDuration = aquaRingDuration - 1;
                    if (newAquaRingDuration <= 0) {
                        RiftLibSoundHelper.stopLoopingSound(this.getEntityHolder(), SoundEvents.BLOCK_WATER_AMBIENT, SoundCategory.NEUTRAL);
                        this.hasAquaRing = false;
                    }
                    this.set("AquaRingDuration", newAquaRingDuration, aquaRingDuration == 1);
                }
            }
        }
    }

    //-----stink bombing-----
    public boolean isStinkBombed() {
        return this.get("StinkBombed");
    }

    public void setStinkBombed(boolean value) {
        this.set("StinkBombed", value);
    }

    public boolean hasStinkBombGoal() {
        return this.get("HasStinkBombGoal");
    }

    public void setHasStinkBombGoal(boolean value) {
        this.set("HasStinkBombGoal", value, false);
    }

    //-----bleeding-----
    public boolean isBleeding() {
        return (int) this.get("BleedingDuration") > 0;
    }

    public void setBleeding(int duration) {
        this.setBleeding(0, duration);
    }

    public void setBleeding(int strength, int duration) {
        int bleedStrength = this.get("BleedingStrength");
        this.set("BleedingStrength", Math.max(strength, bleedStrength));
        this.set("BleedingDuration", duration);
    }

    //-----snowed-----
    public boolean isSnowed() {
        return (int) this.get("SnowedDuration") > 0;
    }

    public void setSnowed(int duration) {
        //fire element creatures r immune
        if (this.getEntityHolder() instanceof RiftCreature creature && creature.hasElement(Element.FIRE)) return;

        this.set("SnowedDuration", duration);
        if (duration > 0 && !this.getEntityHolder().world.isRemote) {
            if (this.getEntityHolder() instanceof RiftCreature creature) creature.interruptMoveUse();
        }
    }

    //-----aqua ring-----
    public boolean hasAquaRing() {
        EntityLivingBase entity = this.getEntityHolder();
        return (int) this.get("AquaRingDuration") > 0
                && entity.isEntityAlive()
                && (entity instanceof ICreature creature ? creature.bodyTouchingLiquid() : entity.isInWater());
    }

    public void setAquaRing(int duration) {
        EntityLivingBase entity = this.getEntityHolder();
        boolean touchingLiquid = entity instanceof ICreature creature ? creature.bodyTouchingLiquid() : entity.isInWater();
        if (duration > 0 && !this.hasAquaRing) {
            RiftLibSoundHelper.playLoopingSound(this.getEntityHolder(), SoundEvents.BLOCK_WATER_AMBIENT, SoundCategory.NEUTRAL);
            this.hasAquaRing = true;
        }
        else if (duration <= 0) {
            RiftLibSoundHelper.stopLoopingSound(this.getEntityHolder(), SoundEvents.BLOCK_WATER_AMBIENT, SoundCategory.NEUTRAL);
            this.hasAquaRing = false;
        }
        this.set("AquaRingDuration", touchingLiquid ? duration : 0);
    }

    public static float getAquaRingDamageMultiplier(@NotNull EntityLivingBase entity, @NotNull DamageSource source) {
        OtherEntityProperties properties = get(entity);
        if (properties == null || !properties.hasAquaRing()) return 1f;

        Element attackElement;
        if (source instanceof RiftDamage.RiftElementDamageSource elementalSource) attackElement = elementalSource.element;
        else if (source.isFireDamage()) attackElement = Element.FIRE;
        else if (source == DamageSource.LIGHTNING_BOLT) attackElement = Element.ELECTRIC;
        else return 1f;

        double effectiveness = Element.WATER.damageMultiplierFromAttackElement(attackElement);
        return effectiveness != 1D ? 0.5f : 1f;
    }
}
