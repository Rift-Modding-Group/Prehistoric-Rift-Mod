package anightdazingzoroark.prift.server.entity.creature;

import anightdazingzoroark.prift.api.creature.builder.CreaturePhaseBuilder;
import anightdazingzoroark.prift.api.creature.builder.RiftCreatureBuilder;
import anightdazingzoroark.prift.server.config.RiftGeneralConfig;
import anightdazingzoroark.prift.server.entity.creature.info.CreatureAcquisitionInfo;
import anightdazingzoroark.prift.server.entity.creature.info.CreatureMoveStorage;
import anightdazingzoroark.prift.server.entity.creature.info.CreatureNBTKeyword;
import anightdazingzoroark.prift.server.entity.creature.info.CreatureStatsStorage;
import anightdazingzoroark.prift.api.creature.RiftCreatureEnums;
import anightdazingzoroark.riftlib.inventory.RiftLibInventoryHandler;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/**
 * a wrapper for NBTTagCompound for creatures meant for use in UIs and packets
 */
public record CreatureNBT(@NotNull NBTTagCompound nbtTagCompound) implements IRiftCreature {
    public static final CreatureNBT EMPTY_NBT = new CreatureNBT(new NBTTagCompound());

    private float getAttributeValue(String value) {
        NBTTagList attributeList = this.nbtTagCompound.getTagList("Attributes", 10);
        for (int x = 0; x < attributeList.tagCount(); x++) {
            NBTTagCompound tagCompound = attributeList.getCompoundTagAt(x);
            if (!tagCompound.hasKey("Name") || !tagCompound.getString("Name").equals(value)) continue;
            return (float) tagCompound.getDouble("Base");
        }
        return 0;
    }

    //-----so much boilerplate code from IRiftCreature incoming-----
    @Override
    public String getName() {
        return this.getName(true);
    }

    @Override
    public String getName(boolean showLevel) {
        if (this.nbtTagCompound.isEmpty() || this.getCreatureType() == null) return "???";
        String toReturn = this.hasCustomName() ? this.getCustomNameTag() : this.getCreatureType().getLocalizedName();
        if (showLevel) toReturn = toReturn + " (" + this.getLevelOrGrowth(false) + ")";
        return toReturn;
    }

    @Override
    public RiftCreatureBuilder getCreatureType() {
        if (this.nbtTagCompound.isEmpty()) return null;
        return CreatureNBTKeyword.CREATURE_TYPE.getValueFromNBT(this.nbtTagCompound);
    }

    @Override
    public int getLevel() {
        if (this.nbtTagCompound.isEmpty()) return 1;
        if (this.isBaby()) return 1;
        return CreatureNBTKeyword.LEVEL.getValueFromNBT(this.nbtTagCompound);
    }

    @Override
    public void setLevel(int value) {
        CreatureNBTKeyword.LEVEL.setValueInNBT(this.nbtTagCompound, this.isBaby() ? 1 : Math.clamp(value, 1, RiftGeneralConfig.creatures.maxLevel));
    }

    @Override
    public int getXP() {
        if (this.nbtTagCompound.isEmpty() || this.isBaby()) return 0;
        return CreatureNBTKeyword.XP.getValueFromNBT(this.nbtTagCompound);
    }

    @Override
    public void setXP(int value) {
        CreatureNBTKeyword.XP.setValueInNBT(
                this.nbtTagCompound,
                this.isBaby() || this.getLevel() >= RiftGeneralConfig.creatures.maxLevel ? 0 : Math.clamp(value, 0, this.getMaxXP())
        );
    }

    @Override
    public RiftCreatureEnums.Nature getNature() {
        if (this.nbtTagCompound.isEmpty()) return null;
        return CreatureNBTKeyword.NATURE.getValueFromNBT(this.nbtTagCompound);
    }

    @Override
    public void setNature(RiftCreatureEnums.Nature value) {
        CreatureNBTKeyword.NATURE.setValueInNBT(this.nbtTagCompound, value);
    }

    @Override
    public int getPregnancyTicks() {
        if (this.nbtTagCompound.isEmpty()) return 0;
        return this.nbtTagCompound.getInteger("PregnancyTime");
    }

    @Override
    public int getAdultAgeTicks() {
        if (this.nbtTagCompound.isEmpty()) return 0;
        RiftCreatureBuilder species = this.getCreatureType();
        if (species == null) return 0;
        // Box slots only need the phase name, not the full move storage on every frame.
        String phase = this.nbtTagCompound.getCompoundTag(CreatureNBTKeyword.CREATURE_MOVES.getName()).getString("CreaturePhase");
        if (!phase.isEmpty()) {
            CreaturePhaseBuilder builder = species.getPhaseBuilderMaps().get(phase);
            if (builder != null) return builder.getDaysUntilAdult() * 24000;
        }
        return species.getDaysUntilAdult() * 24000;
    }

    @Override
    public int getAgeInTicks() {
        if (this.nbtTagCompound.isEmpty()) return 0;
        return CreatureNBTKeyword.AGE_IN_TICKS.getValueFromNBT(this.nbtTagCompound);
    }

    @Override
    public void setAgeInTicks(int value) {
        CreatureNBTKeyword.AGE_IN_TICKS.setValueInNBT(this.nbtTagCompound, value);
    }

    @Override
    public float getHealth() {
        return this.nbtTagCompound.getFloat("Health");
    }

    @Override
    public float getMaxHealth() {
        return this.getAttributeValue("generic.maxHealth");
    }

    @Override
    public float getStamina() {
        if (this.nbtTagCompound.isEmpty()) return 0f;
        return CreatureNBTKeyword.STAMINA.getValueFromNBT(this.nbtTagCompound);
    }

    @Override
    public void setStamina(float value) {
        CreatureNBTKeyword.STAMINA.setValueInNBT(this.nbtTagCompound, value);
    }

    @Override
    public float getMaxStamina() {
        return this.getAttributeValue("rift.stamina");
    }

    @Override
    public RiftLibInventoryHandler getCreatureGear() {
        if (this.nbtTagCompound.isEmpty()) return null;
        if (this.isBaby()) return new RiftLibInventoryHandler(0);
        return CreatureNBTKeyword.GEAR.getValueFromNBT(this.nbtTagCompound);
    }

    @Override
    public void setCreatureGear(RiftLibInventoryHandler value) {
        if (this.isBaby()) return;
        CreatureNBTKeyword.GEAR.setValueInNBT(this.nbtTagCompound, value);
    }

    @Override
    public RiftLibInventoryHandler getCreatureInventory() {
        if (this.nbtTagCompound.isEmpty()) return null;
        return CreatureNBTKeyword.INVENTORY.getValueFromNBT(this.nbtTagCompound);
    }

    @Override
    public void setCreatureInventory(RiftLibInventoryHandler value) {
        CreatureNBTKeyword.INVENTORY.setValueInNBT(this.nbtTagCompound, value);
    }

    @Override
    public CreatureStatsStorage getCreatureStats() {
        if (this.nbtTagCompound.isEmpty()) return null;
        return CreatureNBTKeyword.CREATURE_STATS.getValueFromNBT(this.nbtTagCompound);
    }

    @Override
    public void setCreatureStats(CreatureStatsStorage value) {
        CreatureNBTKeyword.CREATURE_STATS.setValueInNBT(this.nbtTagCompound, value);
    }

    @Override
    public CreatureMoveStorage getCreatureMoves() {
        if (this.nbtTagCompound.isEmpty()) return null;
        CreatureMoveStorage creatureMoves = CreatureNBTKeyword.CREATURE_MOVES.getValueFromNBT(this.nbtTagCompound);
        creatureMoves.setCreatureUser(this.getCreatureType());
        return creatureMoves;
    }

    @Override
    public void setCreatureMoves(CreatureMoveStorage value) {
        CreatureNBTKeyword.CREATURE_MOVES.setValueInNBT(this.nbtTagCompound, value);
    }

    @Override
    public RiftCreatureEnums.TameTargeting getTameTargeting() {
        if (this.nbtTagCompound.isEmpty()) return null;
        if (this.isBaby()) return RiftCreatureEnums.TameTargeting.PASSIVE;
        return CreatureNBTKeyword.TAME_TARGETING.getValueFromNBT(this.nbtTagCompound);
    }

    @Override
    public void setTameTargeting(@NotNull RiftCreatureEnums.TameTargeting value) {
        if (this.isBaby()) value = RiftCreatureEnums.TameTargeting.PASSIVE;
        CreatureNBTKeyword.TAME_TARGETING.setValueInNBT(this.nbtTagCompound, value);
    }

    @Override
    public CreatureAcquisitionInfo getAcquisitionInfo() {
        if (this.nbtTagCompound.isEmpty()) return CreatureAcquisitionInfo.NONE;
        return CreatureNBTKeyword.ACQUISITION_INFO.getValueFromNBT(this.nbtTagCompound);
    }

    @Override
    public void setAcquisitionInfo(@NotNull CreatureAcquisitionInfo value) {
        CreatureNBTKeyword.ACQUISITION_INFO.setValueInNBT(this.nbtTagCompound, value);
    }

    @Override
    public RiftCreatureEnums.CreatureDeployment getDeploymentType() {
        if (this.nbtTagCompound.isEmpty()) return null;
        return CreatureNBTKeyword.DEPLOYMENT_TYPE.getValueFromNBT(this.nbtTagCompound);
    }

    @Override
    public void setDeploymentType(RiftCreatureEnums.CreatureDeployment value) {
        RiftCreatureEnums.CreatureDeployment previous = this.getDeploymentType();
        CreatureNBTKeyword.DEPLOYMENT_TYPE.setValueInNBT(this.nbtTagCompound, value);
        if (value != RiftCreatureEnums.CreatureDeployment.BASE || previous != RiftCreatureEnums.CreatureDeployment.BASE) {
            this.setBaseDeploymentBehavior(RiftCreatureEnums.BaseDeploymentBehavior.WANDER);
        }
    }

    @Override
    @NotNull
    public RiftCreatureEnums.BaseDeploymentBehavior getBaseDeploymentBehavior() {
        if (this.nbtTagCompound.isEmpty()) return RiftCreatureEnums.BaseDeploymentBehavior.WANDER;
        if (this.getDeploymentType() != RiftCreatureEnums.CreatureDeployment.BASE) return RiftCreatureEnums.BaseDeploymentBehavior.WANDER;
        return CreatureNBTKeyword.BASE_DEPLOYMENT_BEHAVIOR.getValueFromNBT(this.nbtTagCompound);
    }

    @Override
    public void setBaseDeploymentBehavior(@Nullable RiftCreatureEnums.BaseDeploymentBehavior value) {
        if (value == null || this.getDeploymentType() != RiftCreatureEnums.CreatureDeployment.BASE) {
            value = RiftCreatureEnums.BaseDeploymentBehavior.WANDER;
        }
        CreatureNBTKeyword.BASE_DEPLOYMENT_BEHAVIOR.setValueInNBT(this.nbtTagCompound, value);
    }

    @Override
    public boolean getEatFromInventory() {
        if (this.nbtTagCompound.isEmpty()) return false;
        return CreatureNBTKeyword.EAT_FROM_INVENTORY.getValueFromNBT(this.nbtTagCompound);
    }

    @Override
    public void setEatFromInventory(boolean value) {
        CreatureNBTKeyword.EAT_FROM_INVENTORY.setValueInNBT(this.nbtTagCompound, value);
    }

    @Override
    public boolean getRideOnSummon() {
        if (this.nbtTagCompound.isEmpty()) return false;
        return CreatureNBTKeyword.RIDE_ON_SUMMON.getValueFromNBT(this.nbtTagCompound);
    }

    @Override
    public void setRideOnSummon(boolean value) {
        CreatureNBTKeyword.RIDE_ON_SUMMON.setValueInNBT(this.nbtTagCompound, value);
    }

    @Override
    public int getLeapCooldown() {
        if (this.nbtTagCompound.isEmpty()) return 0;
        return CreatureNBTKeyword.LEAP_COOLDOWN.getValueFromNBT(this.nbtTagCompound);
    }

    @Override
    public void setLeapCooldown(int value) {
        CreatureNBTKeyword.LEAP_COOLDOWN.setValueInNBT(this.nbtTagCompound, Math.max(0, value));
    }

    @Override
    public int getSprintCooldown() {
        if (this.nbtTagCompound.isEmpty()) return 0;
        return CreatureNBTKeyword.SPRINT_COOLDOWN.getValueFromNBT(this.nbtTagCompound);
    }

    @Override
    public void setSprintCooldown(int value) {
        CreatureNBTKeyword.SPRINT_COOLDOWN.setValueInNBT(this.nbtTagCompound, Math.max(0, value));
    }

    @Override
    public int getStaminaRegenDelay() {
        if (this.nbtTagCompound.isEmpty()) return 0;
        return CreatureNBTKeyword.STAMINA_REGEN_DELAY.getValueFromNBT(this.nbtTagCompound);
    }

    @Override
    public void setStaminaRegenDelay(int value) {
        CreatureNBTKeyword.STAMINA_REGEN_DELAY.setValueInNBT(this.nbtTagCompound, Math.max(0, value));
    }

    @Override
    public int getStaggerTicksRemaining() {
        if (this.nbtTagCompound.isEmpty()) return 0;
        return CreatureNBTKeyword.STAGGER_TICKS_REMAINING.getValueFromNBT(this.nbtTagCompound);
    }

    @Override
    public void setStaggerTicksRemaining(int value) {
        CreatureNBTKeyword.STAGGER_TICKS_REMAINING.setValueInNBT(this.nbtTagCompound, value);
    }

    // Batch storage snapshots while stamina changes every tick, but always send the final value.
    public boolean shouldSyncStamina(long tick) {
        return tick % 5 == 0 || this.getStamina() >= this.getMaxStamina();
    }

    //-----helper nbt code incoming-----
    /**
     * Advances stored recovery in one operation, including long periods spent in closed boxes.
     * */
    public boolean advanceInactiveTicks(long elapsedTicks) {
        if (this.nbtTagCompound.isEmpty() || elapsedTicks <= 0) return false;
        float previousStamina = this.getStamina();
        this.regenerateStamina(elapsedTicks);
        this.setLeapCooldown((int) Math.max(0L, this.getLeapCooldown() - elapsedTicks));
        this.setSprintCooldown((int) Math.max(0L, this.getSprintCooldown() - elapsedTicks));
        CreatureMoveStorage moves = this.getCreatureMoves();
        if (moves != null) {
            moves.tickCooldowns(elapsedTicks);
            this.setCreatureMoves(moves);
        }
        return previousStamina != this.getStamina();
    }

    @Override
    public UUID getUniqueID() {
        return this.nbtTagCompound.getUniqueId("UUID");
    }

    @Override
    public boolean isTamed() {
        if (this.nbtTagCompound.isEmpty()) return false;
        return this.nbtTagCompound.hasKey("OwnerUUID");
    }

    @Override
    public boolean isOwner(EntityLivingBase entity) {
        if (this.nbtTagCompound.isEmpty() || entity == null) return false;
        if (!this.nbtTagCompound.hasKey("OwnerUUID", 8)) return false;
        return entity.getUniqueID().toString().equals(this.nbtTagCompound.getString("OwnerUUID"));
    }

    @Override
    public boolean hasCustomName() {
        if (this.nbtTagCompound.isEmpty()) return false;
        return this.nbtTagCompound.hasKey("CustomName") && !this.nbtTagCompound.getString("CustomName").isEmpty();
    }

    @Override
    public String getCustomNameTag() {
        if (this.nbtTagCompound.isEmpty()) return "???";
        return this.nbtTagCompound.getString("CustomName");
    }

    @Override
    public void setCustomNameTag(String value) {
        this.nbtTagCompound.setString("CustomName", value);
    }

    public boolean hasPlatformInOtherDimension(int dimension) {
        if (this.nbtTagCompound.isEmpty()) return false;
        NBTTagCompound platform = this.nbtTagCompound.getCompoundTag("ForgeData").getCompoundTag("PlatformSaddle");
        return platform.hasUniqueId("Ship") && platform.getInteger("Dimension") != dimension;
    }
}
