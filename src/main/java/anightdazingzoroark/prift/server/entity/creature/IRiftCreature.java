package anightdazingzoroark.prift.server.entity.creature;

import anightdazingzoroark.prift.api.creature.builder.AbstractCreatureBuilder;
import anightdazingzoroark.prift.server.ServerProxy;
import anightdazingzoroark.prift.api.creature.config.RiftCreatureConfig;
import anightdazingzoroark.prift.api.creature.builder.RiftCreatureBuilder;
import anightdazingzoroark.prift.server.config.RiftGeneralConfig;
import anightdazingzoroark.prift.server.entity.creature.info.CreatureAcquisitionInfo;
import anightdazingzoroark.prift.server.entity.creature.info.CreatureMoveStorage;
import anightdazingzoroark.prift.server.entity.creature.info.CreatureNBTKeyword;
import anightdazingzoroark.prift.server.entity.creature.info.CreatureStatsStorage;
import anightdazingzoroark.prift.api.creature.RiftCreatureEnums;
import anightdazingzoroark.riftlib.inventory.RiftLibInventoryHandler;
import anightdazingzoroark.prift.api.util.MathUtil;
import net.minecraft.client.resources.I18n;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.nbt.NBTTagCompound;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.UUID;

/**
 * This is more or less a helper interface for creature information.
 * */
public interface IRiftCreature {
    int STAMINA_REGEN_DELAY_TICKS = 100;
    int STAMINA_REFILL_TICKS = 300;

    default CreatureNBTKeyword<?>[] getNBTKeywords() {
        return new CreatureNBTKeyword[]{
                CreatureNBTKeyword.CREATURE_TYPE,
                CreatureNBTKeyword.CREATURE_MOVES,
                CreatureNBTKeyword.AGE_IN_TICKS,
                CreatureNBTKeyword.LEVEL,
                CreatureNBTKeyword.XP,
                CreatureNBTKeyword.NATURE,
                CreatureNBTKeyword.STAMINA,
                CreatureNBTKeyword.GEAR,
                CreatureNBTKeyword.INVENTORY,
                CreatureNBTKeyword.CREATURE_STATS,
                CreatureNBTKeyword.TAME_TARGETING,
                CreatureNBTKeyword.ACQUISITION_INFO,
                CreatureNBTKeyword.DEPLOYMENT_TYPE,
                CreatureNBTKeyword.BASE_DEPLOYMENT_BEHAVIOR,
                CreatureNBTKeyword.EAT_FROM_INVENTORY,
                CreatureNBTKeyword.RIDE_ON_SUMMON,
                CreatureNBTKeyword.LEAP_COOLDOWN,
                CreatureNBTKeyword.SPRINT_COOLDOWN,
                CreatureNBTKeyword.STAMINA_REGEN_DELAY,
                CreatureNBTKeyword.STAGGER_TICKS_REMAINING
        };
    }

    default void writeCreatureNBT(NBTTagCompound nbtTagCompound) {
        for (CreatureNBTKeyword<?> keyword : this.getNBTKeywords()) {
            keyword.writeToNBT(nbtTagCompound, this);
        }
    }

    default void readCreatureNBT(NBTTagCompound nbtTagCompound) {
        for (CreatureNBTKeyword<?> keyword : this.getNBTKeywords()) {
            keyword.readToNBT(nbtTagCompound, this);
        }
    }

    @NotNull
    default RiftCreatureConfig getCreatureConfig() {
        RiftCreatureConfig config = ServerProxy.jsonConfigParser.getCreatureConfig(this.getCreatureType().getName());

        if (config == null) {
            throw new IllegalStateException("No creature config found for creature type " + this.getCreatureType().getName());
        }

        return config;
    }

    @NotNull
    default String getDisplayString(@NotNull RiftCreatureEnums.Stats stat) {
        return switch (stat) {
            case HEALTH -> Math.round(this.getHealth()) + " / " + Math.round(this.getMaxHealth());
            case MELEE_DAMAGE, SPECIAL_DAMAGE -> String.valueOf(this.getCreatureStats().getValueForStat(stat, this.getLevel(), this.getNature(), true));
            case STAMINA -> Math.round(this.getStamina()) + " / " + Math.round(this.getMaxStamina());
            case SPEED -> {
                double statValue = this.getCreatureStats().getValueForStat(stat, this.getLevel(), this.getNature(), true);
                yield BigDecimal.valueOf(statValue).setScale(2, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString();
            }
        };
    }

    default int getAdultAgeTicks() {
        if (this.getCreatureType() == null) return 0;
        return this.getPhaseConfiguration().getDaysUntilAdult() * 24000;
    }

    default boolean isBaby() {
        return this.getAgeInTicks() < this.getAdultAgeTicks();
    }

    static int growthPercent(int age, int adultAge) {
        if (age >= adultAge || adultAge <= 0) return 100;
        return Math.clamp((int) MathUtil.slopeResult(age, true, 0D, adultAge, 0D, 100D), 0, 99);
    }

    @NotNull
    default String getLevelOrGrowth(boolean summary) {
        if (this.isBaby()) {
            int percent = growthPercent(this.getAgeInTicks(), this.getAdultAgeTicks());
            return I18n.format("info.growth", percent + "%");
        }
        return I18n.format(summary ? "gui.prift.creature_summary.level" : "info.level", this.getLevel());
    }

    default int getGearSlotCount() {
        if (this.isBaby()) return 0;
        return this.supportsPlatformSaddle() ? 2 : 1;
    }

    default boolean canBeRidden() {
        return !this.isBaby() && this.getCreatureType() != null && this.getPhaseConfiguration().getDomestication() != null
                && this.getPhaseConfiguration().getDomestication().getControllerRideLocator() != null;
    }

    //-----boilerplate code incomin... omaga...-----
    default boolean supportsPlatformSaddle() {
        return !this.isBaby() && this.getCreatureType() != null && this.getPhaseConfiguration().getDomestication() != null
                && this.getPhaseConfiguration().getDomestication().getPlatformSaddle() != null;
    }

    @NotNull
    default AbstractCreatureBuilder<?> getPhaseConfiguration() {
        CreatureMoveStorage moves = this.getCreatureMoves();
        if (moves == null || moves.getMoveConfiguration(moves.getCreaturePhase()) == null) return this.getCreatureType();
        return moves.getMoveConfiguration(moves.getCreaturePhase());
    }

    String getName();
    String getName(boolean showLevel);
    RiftCreatureBuilder getCreatureType();
    int getLevel();
    void setLevel(int value);
    int getXP();
    void setXP(int value);
    RiftCreatureEnums.Nature getNature();
    void setNature(RiftCreatureEnums.Nature value);
    int getPregnancyTicks();
    int getAgeInTicks();
    void setAgeInTicks(int value);
    float getHealth();
    float getMaxHealth();
    float getStamina();
    void setStamina(float value);
    float getMaxStamina();
    RiftLibInventoryHandler getCreatureGear();
    void setCreatureGear(RiftLibInventoryHandler value);
    RiftLibInventoryHandler getCreatureInventory();
    void setCreatureInventory(RiftLibInventoryHandler value);
    CreatureStatsStorage getCreatureStats();
    void setCreatureStats(CreatureStatsStorage value);
    CreatureMoveStorage getCreatureMoves();
    void setCreatureMoves(CreatureMoveStorage value);
    RiftCreatureEnums.TameTargeting getTameTargeting();
    void setTameTargeting(@NotNull RiftCreatureEnums.TameTargeting value);
    CreatureAcquisitionInfo getAcquisitionInfo();
    void setAcquisitionInfo(@NotNull CreatureAcquisitionInfo value);
    RiftCreatureEnums.CreatureDeployment getDeploymentType();
    void setDeploymentType(@Nullable RiftCreatureEnums.CreatureDeployment value);
    @NotNull
    RiftCreatureEnums.BaseDeploymentBehavior getBaseDeploymentBehavior();
    void setBaseDeploymentBehavior(@Nullable RiftCreatureEnums.BaseDeploymentBehavior value);
    boolean getEatFromInventory();
    void setEatFromInventory(boolean value);
    boolean getRideOnSummon();
    void setRideOnSummon(boolean value);
    int getLeapCooldown();
    void setLeapCooldown(int value);
    int getSprintCooldown();
    void setSprintCooldown(int value);
    int getStaminaRegenDelay();
    void setStaminaRegenDelay(int value);
    int getStaggerTicksRemaining(); //note: is server only, don't care on client
    void setStaggerTicksRemaining(int value); //same here

    //-----same but these are helpers----
    UUID getUniqueID();
    boolean isTamed();
    boolean isOwner(EntityLivingBase entity);
    boolean hasCustomName();
    String getCustomNameTag();
    void setCustomNameTag(String value);
    default int getMaxXP() {
        if (this.getCreatureType() == null || this.getPhaseConfiguration().getDomestication() == null) return 0;
        return Math.max(1, (int) Math.round(
                Math.max(1, this.getLevel()) * (double) (RiftGeneralConfig.creatures.levelUpFactor) / this.getPhaseConfiguration().getDomestication().getLevelupRate().getRate()
        ));
    }

    default void regenerateStamina(long elapsedTicks) {
        if (elapsedTicks <= 0) return;
        float stamina = this.getStamina();
        float maximum = this.getMaxStamina();
        boolean staggered = this.getStaggerTicksRemaining() > 0;
        int delay = this.getStaminaRegenDelay();
        if (delay > 0) {
            int waited = (int) Math.min(elapsedTicks, delay);
            this.setStaminaRegenDelay(delay - waited);
            elapsedTicks -= waited;
        }

        // Both recovery modes restore the same fraction of maximum stamina per tick.
        double roundingError = Math.ulp(maximum) * STAMINA_REFILL_TICKS / 2D;
        if (elapsedTicks > 0 && stamina < maximum) {
            double restored = MathUtil.slopeResult((double) elapsedTicks, true, 0D, STAMINA_REFILL_TICKS, 0D, maximum);
            stamina = (float) (stamina + restored);
            if (maximum - stamina <= roundingError) stamina = maximum;
            this.setStamina(stamina);
        }

        // Food can shorten or finish a stagger even during the regeneration delay.
        if (staggered) {
            int remaining = 0;
            if (stamina < maximum && maximum > 0f) {
                double missing = Math.max(0D, maximum - stamina - roundingError);
                double ticks = MathUtil.slopeResult(missing, true, 0D, maximum, 0D, STAMINA_REFILL_TICKS);
                remaining = Math.max(1, (int) Math.ceil(ticks));
            }
            this.setStaggerTicksRemaining(remaining);
        }
    }
}
