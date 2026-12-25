package anightdazingzoroark.prift.server.properties;

import anightdazingzoroark.prift.api.creature.Element;
import anightdazingzoroark.prift.api.creature.ICreature;
import anightdazingzoroark.prift.server.effect.RiftEffects;
import anightdazingzoroark.prift.server.effect.RiftStunnedEffect;
import anightdazingzoroark.prift.server.entity.RiftDamage;
import anightdazingzoroark.prift.server.entity.ai.RiftAvoidStinkBomb;
import anightdazingzoroark.prift.server.entity.creature.RiftCreature;
import anightdazingzoroark.prift.util.RiftUtil;
import anightdazingzoroark.riftlib.RiftLibMod;
import anightdazingzoroark.riftlib.nbtStorageUser.propertySystem.AbstractEntityProperties;
import anightdazingzoroark.riftlib.nbtStorageUser.propertySystem.RiftLibProperty;
import anightdazingzoroark.riftlib.nbtStorageUser.propertyValue.BooleanPropertyValue;
import anightdazingzoroark.riftlib.nbtStorageUser.propertyValue.DoublePropertyValue;
import anightdazingzoroark.riftlib.nbtStorageUser.propertyValue.IntegerPropertyValue;
import anightdazingzoroark.riftlib.nbtStorageUser.propertyValue.UUIDPropertyValue;
import anightdazingzoroark.riftlib.sounds.RiftLibSoundHelper;
import anightdazingzoroark.riftlib.util.MiscUtils;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.EntityLiving;
import net.minecraft.init.SoundEvents;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.WorldServer;
import org.jetbrains.annotations.NotNull;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

import java.util.Collections;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;

public class OtherEntityProperties extends AbstractEntityProperties<EntityLivingBase> {
    public static final String PROPERTY_NAME = "OtherProperties";
    public static final String HYPNOTIZED_SUMMON = "prift:hypnotized_summon";
    public static final String ALLY_EXPIRATION = "prift:ally_call_expiration";
    private boolean hasAquaRing;
    @Nullable
    private Vec3d frozenPosition;
    @Nullable
    private Set<EntityLiving> hypnotizedMobs;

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
        this.register(new IntegerPropertyValue("FreezeDuration", 0));
        this.register(new IntegerPropertyValue("AquaRingDuration", 0));
        this.register(new IntegerPropertyValue("GlacialShieldDuration", 0));
        this.register(new IntegerPropertyValue("GlacialShieldHitFlashTicks", 0), false);
        this.register(new IntegerPropertyValue("GlacialShieldShatterTicks", 0), false);
        this.register(new IntegerPropertyValue("FlashResistance", 0));
        this.register(new DoublePropertyValue("FlashResistanceExpiresAt", 0D));
        this.register(new IntegerPropertyValue("FlashDuration", 0), false);
        this.register(new BooleanPropertyValue("StunDisabledAI", false));
        this.register(new BooleanPropertyValue("Stunned", false));
        this.register(new UUIDPropertyValue("HypnotizerUUID", RiftUtil.nilUUID));
    }

    @Override
    public void onTickProperty() {
        int flashDuration = this.get("FlashDuration");
        if (flashDuration > 0) this.set("FlashDuration", flashDuration - 1, flashDuration == 1);

        int shieldHitFlashTicks = this.get("GlacialShieldHitFlashTicks");
        if (shieldHitFlashTicks > 0) this.set("GlacialShieldHitFlashTicks", shieldHitFlashTicks - 1, false);
        int shieldShatterTicks = this.get("GlacialShieldShatterTicks");
        if (shieldShatterTicks > 0) this.set("GlacialShieldShatterTicks", shieldShatterTicks - 1, false);

        if (this.getEntityHolder().world.isRemote) {
            int shieldDuration = this.get("GlacialShieldDuration");
            if (shieldDuration > 0) this.set("GlacialShieldDuration", shieldDuration - 1, false);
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

            if (this.getEntityHolder() instanceof EntityLiving mob && this.isHypnotized() && mob.ticksExisted % 20 == 0) {
                for (int heart = 0; heart < 5; heart++) {
                    mob.world.spawnParticle(EnumParticleTypes.HEART,
                            mob.posX + (mob.getRNG().nextDouble() - 0.5D) * mob.width,
                            mob.getEntityBoundingBox().maxY + 0.15D + mob.getRNG().nextDouble() * 0.35D,
                            mob.posZ + (mob.getRNG().nextDouble() - 0.5D) * mob.width,
                            0D, 0D, 0D);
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
            // Correct external pushes after movement without suspending damage and effect timers.
            int freezeTicks = this.get("FreezeDuration");
            if (freezeTicks > 0) {
                EntityLivingBase living = this.getEntityHolder();
                if (this.frozenPosition == null || living.isRiding()) this.frozenPosition = living.getPositionVector();
                else if (living.getPositionVector().squareDistanceTo(this.frozenPosition) > 1E-6D) {
                    living.setPositionAndUpdate(this.frozenPosition.x, this.frozenPosition.y, this.frozenPosition.z);
                }
                living.motionX = 0D;
                living.motionY = 0D;
                living.motionZ = 0D;
                if (freezeTicks == 1) this.setFreeze(0);
                else this.set("FreezeDuration", freezeTicks - 1, false);
            }

            // Stun and freeze share AI suppression. Only restore AI that we disabled.
            boolean stunned = this.getEntityHolder().isPotionActive(RiftEffects.STUNNED);
            if ((boolean) this.get("Stunned") != stunned) this.set("Stunned", stunned);
            if ((boolean) this.get("StunDisabledAI") && !stunned && !this.isFrozen() && this.getEntityHolder() instanceof EntityLiving mob) {
                mob.setNoAI(false);
                this.set("StunDisabledAI", false, false);
            }

            //tick hypnosis
            if (this.getEntityHolder() instanceof EntityLiving mob && this.isHypnotized() && mob.isEntityAlive()) {
                if (!(mob instanceof ICreature)) {
                    long expiresAt = mob.getEntityData().getLong(ALLY_EXPIRATION);
                    if (expiresAt > 0 && mob.world.getTotalWorldTime() >= expiresAt) {
                        mob.setDead();
                        return;
                    }
                }
                RiftCreature hypnotizer = this.getHypnotizer();
                if (hypnotizer == null || !hypnotizer.isEntityAlive()) {
                    mob.onKillCommand();
                    return;
                }

                // Restore the hypnotizer's tracking when either entity reloads.
                trackHypnotizedMob(hypnotizer, mob);
                EntityLivingBase target = hypnotizer.getHypnosisTarget(mob);
                if (mob.getAttackTarget() != target) {
                    mob.getNavigator().clearPath();
                    mob.setAttackTarget(target);
                }
                if (target == null && !stunned && !this.isFrozen()) {
                    if (mob.getDistanceSq(hypnotizer) <= 16D) mob.getNavigator().clearPath();
                    else if (mob.getNavigator().noPath()) mob.getNavigator().tryMoveToEntityLiving(hypnotizer, 1D);
                }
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

            int glacialShieldDuration = this.get("GlacialShieldDuration");
            if (glacialShieldDuration > 0) {
                if (this.getEntityHolder().isBurning() || !this.getEntityHolder().isEntityAlive()) this.setGlacialShield(0);
                else this.set("GlacialShieldDuration", glacialShieldDuration - 1, glacialShieldDuration == 1);
            }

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

    //-----hypnosis-----
    public boolean isHypnotized() {
        return !RiftUtil.nilUUID.equals(this.get("HypnotizerUUID"));
    }

    private static void trackHypnotizedMob(@NotNull RiftCreature source, @NotNull EntityLiving mob) {
        OtherEntityProperties properties = get(source);
        if (properties == null) return;
        if (properties.hypnotizedMobs == null) properties.hypnotizedMobs = Collections.newSetFromMap(new WeakHashMap<>());
        properties.hypnotizedMobs.add(mob);
    }

    public static boolean hasHypnotizedMobs(@NotNull RiftCreature source) {
        OtherEntityProperties properties = get(source);
        if (properties == null || properties.hypnotizedMobs == null) return false;
        properties.hypnotizedMobs.removeIf(mob -> !mob.isEntityAlive() || !mob.isAddedToWorld() || mob.world != source.world);
        return !properties.hypnotizedMobs.isEmpty();
    }

    @Nullable
    public RiftCreature getHypnotizer() {
        UUID id = this.get("HypnotizerUUID");
        if (RiftUtil.nilUUID.equals(id)) return null;

        EntityLivingBase holder = this.getEntityHolder();
        Entity source;
        if (holder.world instanceof WorldServer server) source = server.getEntityFromUuid(id);
        else source = RiftUtil.getEntityWithUUID(holder.world, id);
        return source instanceof RiftCreature creature ? creature : null;
    }

    public void setHypnotizer(@NotNull RiftCreature source) {
        if (!(this.getEntityHolder() instanceof EntityLiving mob) || mob.world.isRemote || this.isHypnotized()) return;
        if (source == mob || source.world != mob.world || !source.isEntityAlive() || !mob.isEntityAlive()) return;
        this.set("HypnotizerUUID", source.getUniqueID());
        trackHypnotizedMob(source, mob);
        mob.getNavigator().clearPath();
        mob.setAttackTarget(source.getHypnosisTarget(mob));
    }

    //-----stink bombing-----
    public boolean isStinkBombed() {
        return this.get("StinkBombed");
    }

    public void setStinkBombed(boolean value) {
        if (value && this.getEntityHolder() instanceof RiftCreature creature && creature.isInvader()
                && !creature.getEntityData().hasKey(RiftAvoidStinkBomb.INVASION_ORIGIN)) {
            NBTTagCompound origin = new NBTTagCompound();
            origin.setDouble("X", creature.posX);
            origin.setDouble("Y", creature.posY);
            origin.setDouble("Z", creature.posZ);
            creature.getEntityData().setTag(RiftAvoidStinkBomb.INVASION_ORIGIN, origin);
        }
        this.set("StinkBombed", value);
        if (value && this.getEntityHolder() instanceof EntityLiving mob) {
            mob.setAttackTarget(null);
            mob.setRevengeTarget(null);
            mob.getNavigator().clearPath();
        }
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

    public boolean isFrozen() {
        return (int) this.get("FreezeDuration") > 0 && this.getEntityHolder().isEntityAlive();
    }

    public void setFreeze(int duration) {
        EntityLivingBase living = this.getEntityHolder();
        if (living.world.isRemote) return;
        if (duration <= 0) {
            this.set("FreezeDuration", 0);
            this.frozenPosition = null;
            return;
        }
        if (!this.isFrozen()) this.frozenPosition = living.getPositionVector();
        this.set("FreezeDuration", Math.max(duration, (int) this.get("FreezeDuration")));
        RiftStunnedEffect.stopActions(living);
        living.velocityChanged = true;
    }

    //-----glacial shield-----
    public boolean hasGlacialShield() {
        return (int) this.get("GlacialShieldDuration") > 0 && this.getEntityHolder().isEntityAlive();
    }

    public void setGlacialShield(int duration) {
        EntityLivingBase entity = this.getEntityHolder();
        if (entity.world.isRemote) return;

        int shieldDuration = Math.max(0, duration);
        if (entity.isBurning() || !entity.isEntityAlive()) shieldDuration = 0;
        int previousDuration = this.get("GlacialShieldDuration");
        this.set("GlacialShieldDuration", shieldDuration);
        if (shieldDuration > 0 && previousDuration <= 0) {
            this.set("GlacialShieldShatterTicks", 0);
            this.set("GlacialShieldHitFlashTicks", 0);
            entity.playSound(SoundEvents.BLOCK_GLASS_PLACE, 1f, 0.8f);
        }
        else if (shieldDuration <= 0 && previousDuration > 0) {
            if (entity.isEntityAlive()) this.set("GlacialShieldShatterTicks", 10);
            entity.playSound(SoundEvents.BLOCK_GLASS_BREAK, 1f, 1f);
        }
    }

    public static float getGlacialShieldDamageMultiplier(@NotNull EntityLivingBase entity, @NotNull DamageSource source) {
        OtherEntityProperties properties = get(entity);
        if (properties == null || !properties.hasGlacialShield()) return 1f;
        if (source.isFireDamage()) {
            properties.setGlacialShield(0);
            return 1f;
        }
        if (!entity.world.isRemote) properties.set("GlacialShieldHitFlashTicks", 6);
        return 0.5f;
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
