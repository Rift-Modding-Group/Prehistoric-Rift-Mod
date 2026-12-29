package anightdazingzoroark.prift.server.entity.creature;

import anightdazingzoroark.riftlib.hitbox.HitboxBounds;
import anightdazingzoroark.riftlib.hitbox.HitboxTicker;
import anightdazingzoroark.riftlib.hitbox.RiftLibCollisionHitbox;
import anightdazingzoroark.prift.api.creature.*;
import anightdazingzoroark.prift.api.creature.AttackGeometry.HitboxTagAttackGeometry;
import anightdazingzoroark.prift.api.creature.AttackGeometry.LocatorAttackGeometry;
import anightdazingzoroark.prift.api.creature.CreatureMoveRegistry.MoveDefinition;
import anightdazingzoroark.prift.server.message.RiftCreateMoveGraphicMessage;
import anightdazingzoroark.prift.server.message.RiftMessages;
import net.minecraft.util.*;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.common.network.NetworkRegistry;

import anightdazingzoroark.prift.api.projectile.ProjectileBuilder;
import anightdazingzoroark.prift.api.swirler.RiftSwirlerBuilder;
import anightdazingzoroark.prift.server.entity.RiftSwirler;
import anightdazingzoroark.prift.client.ui.RiftCreatureUI;
import anightdazingzoroark.prift.client.rendering.block.CreatureBoxRangeRenderer;
import anightdazingzoroark.prift.server.config.RiftGeneralConfig;
import anightdazingzoroark.prift.server.spawning.RiftCreatureSpawning;
import anightdazingzoroark.prift.server.spawning.RiftInvasion;
import anightdazingzoroark.prift.server.entity.ai.RiftAvoidStinkBomb;
import anightdazingzoroark.prift.server.effect.RiftParalysisEffect;
import anightdazingzoroark.prift.server.effect.RiftStunnedEffect;
import anightdazingzoroark.prift.server.creatureBox.CreatureBoxRange;
import anightdazingzoroark.prift.server.creatureBox.CreatureBoxTileEntity;
import anightdazingzoroark.prift.server.entity.RiftDamage;
import anightdazingzoroark.prift.server.entity.projectile.RiftProjectile;
import anightdazingzoroark.riftlib.core.manager.AnimationDataEntityLiving;
import anightdazingzoroark.riftlib.particle.RiftLibParticleHelper;
import anightdazingzoroark.riftlib.nbtStorageUser.propertyValue.BooleanPropertyValue;
import anightdazingzoroark.riftlib.nbtStorageUser.propertyValue.DoublePropertyValue;
import anightdazingzoroark.riftlib.nbtStorageUser.propertyValue.IntegerPropertyValue;
import anightdazingzoroark.riftlib.ridePositionLogic.DynamicRidePosList;
import anightdazingzoroark.riftlib.ridePositionLogic.IDynamicRideUser;
import com.cleanroommc.modularui.api.IGuiHolder;
import com.cleanroommc.modularui.screen.ModularPanel;
import com.cleanroommc.modularui.screen.UISettings;
import com.cleanroommc.modularui.value.sync.PanelSyncManager;
import io.netty.buffer.ByteBuf;
import anightdazingzoroark.prift.RiftInitialize;
import anightdazingzoroark.prift.api.creature.builder.CreatureDomesticationBuilder;
import anightdazingzoroark.prift.api.creature.config.RiftCreatureFood;
import anightdazingzoroark.prift.api.creature.config.RiftCreatureConfig;
import anightdazingzoroark.prift.api.creature.builder.CreaturePhaseBuilder;
import anightdazingzoroark.prift.server.entity.ai.IdleAiRate;
import anightdazingzoroark.prift.server.entity.ai.RiftFollowHerdLeader;
import anightdazingzoroark.prift.server.entity.ai.RiftFollowBoxOwner;
import anightdazingzoroark.prift.server.entity.ai.RiftFollowBoxShip;
import anightdazingzoroark.prift.server.entity.ai.RiftFollowOwner;
import anightdazingzoroark.prift.server.entity.ai.RiftCreatureLookHelper;
import anightdazingzoroark.prift.server.entity.ai.RiftGoToLandFromWater;
import anightdazingzoroark.prift.server.entity.ai.RiftWander;
import anightdazingzoroark.prift.server.entity.ai.RiftHurtByTarget;
import anightdazingzoroark.prift.server.entity.ai.RiftOwnerMountTarget;
import anightdazingzoroark.prift.server.entity.creature.info.CreatureAcquisitionInfo;
import anightdazingzoroark.prift.server.entity.creature.info.CreatureMoveStorage;
import anightdazingzoroark.prift.server.entity.creature.info.CreatureMoveStorage.ActiveMove;
import anightdazingzoroark.prift.server.entity.creature.info.CreatureStatsStorage;
import anightdazingzoroark.prift.server.entity.creature.RiftCreatureChargeHelper.RushState;
import anightdazingzoroark.prift.server.entity.creature.RiftCometDiveHelper.Pose;
import anightdazingzoroark.prift.server.dataSerializers.RiftDataSerializers;
import anightdazingzoroark.prift.server.entity.ai.RiftFindTarget;
import anightdazingzoroark.prift.server.entity.ai.RiftUnmountedUseMove;
import anightdazingzoroark.prift.server.entity.ai.RiftBreakBlocks;
import anightdazingzoroark.prift.server.entity.ai.pathfinding.RiftCreatureMoveHelperBase;
import anightdazingzoroark.prift.server.entity.ai.pathfinding.RiftCreatureMoveHelper;
import anightdazingzoroark.prift.server.entity.ai.pathfinding.RiftCreatureLeapHelper;
import anightdazingzoroark.prift.server.entity.ai.pathfinding.RiftCreaturePathNavigate;
import anightdazingzoroark.prift.server.entity.ai.pathfinding.RiftCreaturePathNavigate.BlockBreakPlanEntry;
import anightdazingzoroark.prift.api.creature.builder.CreatureNavigationBuilder;
import anightdazingzoroark.prift.api.creature.builder.CreatureMoveBuilder;
import anightdazingzoroark.prift.api.util.CreatureMoveUtil;
import anightdazingzoroark.prift.api.creature.builder.CreatureMoveBuilder.RiddenAimingType;
import anightdazingzoroark.prift.api.creature.builder.CreatureMoveBuilder.RiddenCrosshairType;
import anightdazingzoroark.prift.api.creature.builder.CreatureMoveChargeupBuilder;
import anightdazingzoroark.prift.api.creature.builder.CreatureMoveChargeupBuilder.ChargeType;
import anightdazingzoroark.prift.api.creature.builder.CreatureMoveChargeupBuilder.ChargeupPhase;
import anightdazingzoroark.prift.server.entity.creatureMoves.CreatureMoveHelper;
import anightdazingzoroark.prift.server.entity.creatureMoves.moveResult.MoveResult;
import anightdazingzoroark.prift.server.ServerProxy;
import anightdazingzoroark.prift.server.config.RiftListsConfig;
import anightdazingzoroark.prift.server.item.RiftItems;
import anightdazingzoroark.prift.server.properties.OtherEntityProperties;
import anightdazingzoroark.prift.server.properties.PlayerPartyProperties;
import anightdazingzoroark.prift.server.properties.PlayerJournalProperties;
import anightdazingzoroark.prift.server.properties.PlayerCreatureBoxProperties;
import anightdazingzoroark.prift.server.sound.RiftSounds;
import anightdazingzoroark.prift.api.creature.builder.RiftCreatureBuilder;
import anightdazingzoroark.prift.api.util.MathUtil;
import anightdazingzoroark.prift.server.entity.creatureMoves.aiming.ProjectileAimUtil;
import anightdazingzoroark.prift.server.entity.creatureMoves.aiming.RiddenAimArea;
import anightdazingzoroark.prift.server.entity.creatureMoves.aiming.RiddenAimTrace;
import anightdazingzoroark.prift.server.entity.creatureMoves.aiming.RiddenAimTarget;
import anightdazingzoroark.prift.api.creature.builder.AbstractCreatureBuilder;
import anightdazingzoroark.prift.api.creature.builder.MoveRuleBuilder;
import anightdazingzoroark.prift.api.creature.builder.detectionRule.DetectionRule;
import anightdazingzoroark.prift.api.creature.builder.detectionRule.AnimatedHitboxDetectionRule;
import anightdazingzoroark.prift.util.RiftUtil;
import anightdazingzoroark.riftlib.core.AnimatableRunValue;
import anightdazingzoroark.riftlib.core.IAnimatable;
import anightdazingzoroark.riftlib.core.controller.AnimationController;
import anightdazingzoroark.riftlib.core.controller.AnimationControllerState;
import anightdazingzoroark.riftlib.core.easing.EasingType;
import anightdazingzoroark.riftlib.inventory.RiftLibInventoryHandler;
import anightdazingzoroark.riftlib.hitbox.IOffenseHitboxUser;
import anightdazingzoroark.riftlib.hitbox.OffenseHitboxList;
import anightdazingzoroark.riftlib.model.AnimatedBoundingBox;
import anightdazingzoroark.riftlib.model.AnimatedLocator;
import anightdazingzoroark.riftlib.nbtStorageUser.propertyValue.AbstractPropertyValue;
import anightdazingzoroark.riftlib.particle.ParticleBuilder;
import anightdazingzoroark.riftlib.ray.RiftLibRayBuilder;
import anightdazingzoroark.riftlib.ray.RiftLibRayHelper;
import anightdazingzoroark.riftlib.ray.rayShape.impact.RiftLibRayEllipsoidImpactShape;
import anightdazingzoroark.riftlib.util.QuaternionUtils;
import anightdazingzoroark.riftlib.util.VectorUtils;
import net.minecraft.block.Block;
import net.minecraft.block.BlockFence;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.*;
import net.minecraft.entity.ai.*;
import net.minecraft.entity.ai.attributes.AttributeModifier;
import net.minecraft.entity.ai.attributes.IAttribute;
import net.minecraft.entity.ai.attributes.IAttributeInstance;
import net.minecraft.entity.ai.attributes.RangedAttribute;
import net.minecraft.entity.passive.EntityTameable;
import net.minecraft.entity.passive.EntityAnimal;
import anightdazingzoroark.prift.server.entity.RiftBreeding;
import anightdazingzoroark.prift.server.entity.RiftIncubation;
import anightdazingzoroark.prift.server.entity.ai.RiftMate;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.projectile.EntityFireball;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.init.MobEffects;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.network.datasync.DataParameter;
import net.minecraft.network.datasync.DataSerializers;
import net.minecraft.network.datasync.EntityDataManager;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.util.text.TextComponentKeybind;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.World;
import net.minecraftforge.event.ForgeEventFactory;
import net.minecraftforge.fml.common.network.ByteBufUtils;
import net.minecraftforge.fml.common.registry.IEntityAdditionalSpawnData;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.apache.commons.lang3.tuple.ImmutablePair;
import org.apache.commons.lang3.tuple.Pair;
import anightdazingzoroark.riftlib.core.builder.Animation;
import anightdazingzoroark.riftlib.core.processor.IBone;
import anightdazingzoroark.riftlib.core.snapshot.BoneSnapshot;
import anightdazingzoroark.riftlib.model.AnimationPoseSampler;
import org.jetbrains.annotations.NotNull;
import org.joml.Quaternionf;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;
import valkyrienwarfare.api.RiftedValkyriumAPI;

import java.util.*;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.stream.Stream;

/**
 * le heart and soul of this mod
 * */
public class RiftCreature extends EntityTameable implements IAnimatable<AnimationDataEntityLiving>, IDynamicRideUser<RiftCreature>, IOffenseHitboxUser<RiftCreature>, IRiftCreature, ICreature, IEntityAdditionalSpawnData, IGuiHolder<RiftCreatureGuiData> {
    @Nullable
    private BlockPos creatureBoxHome;
    @Nullable
    private CreatureBoxRange creatureBoxRange;
    private long creatureBoxRangeTick;
    private long nextDeckSearchTick;
    @NotNull
    private RiftCreatureBuilder creatureType;
    @NotNull
    private final CreatureGearInventoryHandler creatureGear;
    @NotNull
    private final RiftLibInventoryHandler creatureInventory;
    @NotNull
    private AnimationDataEntityLiving animData;
    @NotNull
    private DynamicRidePosList dynamicRidePosList;
    @NotNull
    private final OffenseHitboxList<RiftCreature> offenseHitboxes = new OffenseHitboxList<>(this);

    public static final IAttribute ELEMENTAL_DAMAGE_ATTRIBUTE = new RangedAttribute(null, "rift.elementalDamage", 2.0, 0.0, 2048.0).setShouldWatch(true);
    public static final IAttribute STAMINA_ATTRIBUTE = new RangedAttribute(null, "rift.stamina", 2.0, 0.0, 2048.0).setShouldWatch(true);

    private static final UUID NOCTURNAL_DAY_PENALTY = UUID.fromString("833cbb48-a778-4d37-8e84-c1036409b486");

    private static final DataParameter<Integer> LEVEL = EntityDataManager.createKey(RiftCreature.class, DataSerializers.VARINT);
    private static final DataParameter<Integer> XP = EntityDataManager.createKey(RiftCreature.class, DataSerializers.VARINT);
    private static final DataParameter<Byte> NATURE = EntityDataManager.createKey(RiftCreature.class, DataSerializers.BYTE);
    private static final DataParameter<Integer> AGE_TICKS = EntityDataManager.createKey(RiftCreature.class, DataSerializers.VARINT);
    private static final DataParameter<Float> STAMINA_CURRENT = EntityDataManager.createKey(RiftCreature.class, DataSerializers.FLOAT);
    private static final DataParameter<Boolean> STAGGERED = EntityDataManager.createKey(RiftCreature.class, DataSerializers.BOOLEAN);
    private static final DataParameter<Boolean> CLOAKED = EntityDataManager.createKey(RiftCreature.class, DataSerializers.BOOLEAN);
    private static final DataParameter<CreatureMoveStorage> CREATURE_MOVES = EntityDataManager.createKey(RiftCreature.class, RiftDataSerializers.CREATURE_MOVE_STORAGE);
    private static final DataParameter<CreatureStatsStorage> CREATURE_STATS = EntityDataManager.createKey(RiftCreature.class, RiftDataSerializers.CREATURE_STATS_STORAGE);
    private static final DataParameter<Boolean> LEAPING = EntityDataManager.createKey(RiftCreature.class, DataSerializers.BOOLEAN);
    private static final DataParameter<Boolean> FLYING = EntityDataManager.createKey(RiftCreature.class, DataSerializers.BOOLEAN);
    private static final DataParameter<Boolean> BURROWING = EntityDataManager.createKey(RiftCreature.class, DataSerializers.BOOLEAN);
    private static final DataParameter<Boolean> BREAKING_BLOCKS = EntityDataManager.createKey(RiftCreature.class, DataSerializers.BOOLEAN);
    private static final DataParameter<Boolean> USE_BLOCK_BREAK = EntityDataManager.createKey(RiftCreature.class, DataSerializers.BOOLEAN);
    private static final DataParameter<Boolean> SLEEPING = EntityDataManager.createKey(RiftCreature.class, DataSerializers.BOOLEAN);
    private static final DataParameter<Boolean> NOCTURNAL_DAYTIME = EntityDataManager.createKey(RiftCreature.class, DataSerializers.BOOLEAN);
    private static final DataParameter<Boolean> TEMPORARY_ALLY = EntityDataManager.createKey(RiftCreature.class, DataSerializers.BOOLEAN);
    private static final DataParameter<Float> TAMING_PROGRESS = EntityDataManager.createKey(RiftCreature.class, DataSerializers.FLOAT);
    private static final DataParameter<Integer> PREGNANCY_TICKS = EntityDataManager.createKey(RiftCreature.class, DataSerializers.VARINT);
    private static final DataParameter<Byte> TAME_TARGETING = EntityDataManager.createKey(RiftCreature.class, DataSerializers.BYTE);
    private static final DataParameter<Byte> DEPLOYMENT_TYPE = EntityDataManager.createKey(RiftCreature.class, DataSerializers.BYTE);
    private static final DataParameter<Byte> BASE_DEPLOYMENT_BEHAVIOR = EntityDataManager.createKey(RiftCreature.class, DataSerializers.BYTE);
    private static final DataParameter<Boolean> EAT_FROM_INVENTORY = EntityDataManager.createKey(RiftCreature.class, DataSerializers.BOOLEAN);
    private static final DataParameter<Boolean> RIDE_ON_SUMMON = EntityDataManager.createKey(RiftCreature.class, DataSerializers.BOOLEAN);
    private static final DataParameter<Integer> LEAP_COOLDOWN = EntityDataManager.createKey(RiftCreature.class, DataSerializers.VARINT);
    private static final DataParameter<Integer> SPRINT_COOLDOWN = EntityDataManager.createKey(RiftCreature.class, DataSerializers.VARINT);
    private static final DataParameter<Boolean> RIDDEN_AIMING = EntityDataManager.createKey(RiftCreature.class, DataSerializers.BOOLEAN);
    private static final DataParameter<Integer> RIDDEN_SWIM_DIRECTION = EntityDataManager.createKey(RiftCreature.class, DataSerializers.VARINT);
    private static final DataParameter<RushState> RUSH_STATE = EntityDataManager.createKey(RiftCreature.class, RiftDataSerializers.RUSH_STATE);
    private static final DataParameter<NBTTagCompound> PROPERTIES = EntityDataManager.createKey(RiftCreature.class, DataSerializers.COMPOUND_TAG);
    private static final DataParameter<com.google.common.base.Optional<UUID>> PLATFORM_SHIP_ID = EntityDataManager.createKey(RiftCreature.class, DataSerializers.OPTIONAL_UNIQUE_ID);
    private static final DataParameter<ActiveMove> ACTIVE_MOVE = EntityDataManager.createKey(RiftCreature.class, RiftDataSerializers.ACTIVE_MOVE);

    private int ageInTicks;

    //--custom property values, which can be called and manipulated from a creature builder--
    @NotNull
    private final Map<String, AbstractPropertyValue<?>> propertyValueMap = new HashMap<>();

    //---remembered player targets (server only)---
    @NotNull
    private final List<UUID> rememberedPlayerTargetUUIDs = new ArrayList<>();

    //--server side primitive params and objects--
    @NotNull
    private CreatureLookHelper creatureLookHelper = new CreatureLookHelper(this);

    @NotNull
    private final RiftCreatureSprintHelper sprintHelper;
    @NotNull
    private final RiftCometDiveHelper cometDiveHelper = new RiftCometDiveHelper();
    @NotNull
    private final RiftCreatureChargeHelper chargeHelper;
    @NotNull
    private final RiftCreatureBurrowHelper burrowHelper = new RiftCreatureBurrowHelper(this);
    private int staminaDrainTicks;
    private float pendingStaminaDrain;
    @Nullable
    private ChargeupPhase riddenMoveChargeupPhase;
    private double riddenMoveChargeupPhaseTicks;
    @NotNull
    private String riddenAimingMoveName = "";
    @Nullable
    private RiddenAimTarget riddenAimTarget;
    private int lastAttackTimeBeforeRide;
    private double riddenMeleeAimReach;
    @Nullable
    private RiddenAimArea riddenAimArea;
    private boolean riddenAreaAttackActive;
    @NotNull
    private final Set<Integer> riddenAreaHitEntities = new HashSet<>();
    //when a creature fails to use a move or takes too long to pathfind for melee move,
    //this counts up, which then makes them use a ranged move or their sprint move
    private int frustration;
    private int attackTargetHitCount;
    @Nullable
    private Function<Double, Double> recoilDamage;
    private long lastRecoilMoveUseId = -1L;
    @Nullable
    private Consumer<ICreature> rushImpactEffect;
    //tiredness of creature from tranq bombs. counts down every 0.5 seconds
    private int tiredness;
    private int tirednessCountdown;
    private int nocturnalWakeTicks;
    private int staminaRegenDelay;
    private int staggerTicksRemaining;
    private int baseFollowOutOfRangeTicks;
    @NotNull
    private CreatureAcquisitionInfo acquisitionInfo = CreatureAcquisitionInfo.NONE;
    private RiftCreatureEnums.@Nullable SleepCause sleepCause;
    //herd helper
    @Nullable
    private RiftCreatureHerdHelper herdHelper;
    private int recentlyHitTimer;
    private long temporaryAllyExpiration;
    private long invasionExpiresAt;
    @Nullable
    private UUID invasionTarget;

    //target pathing state
    private boolean unableToPathToTarget;
    private boolean blockBreakApplied;
    private long lastStartedMoveUseId = -1L;
    private boolean phaseAiUpdatePending;
    @NotNull
    private String appliedPhase = "";
    private static final String PHASE_ENTRY = "PhaseEntry";
    private final Map<BlockPos, BlockBreakPlanEntry> activeBlockBreakPlan = new HashMap<>();

    //fall impact state
    private boolean trackingFallImpact;
    private double highestAirborneY;
    private double lastFallImpactYDelta;
    @Nullable
    private RiftLibRayBuilder fallImpactRayBuilder;

    //body pitch interpolation history
    private float previousAquaticBodyPitch;
    private float aquaticBodyPitch;

    //flight state
    private int aiAirborneTicksRemaining;
    private int aiGroundRestTicks;
    @Nullable
    private Vec3d deckRestOrigin;
    private int aiLandingAttemptTicks;
    private boolean aiLandingRequested;
    private long nextFlightThreatSearch;
    private int takeoffLiftTicks;

    @NotNull
    private IdleAiRate nearbyPlayerRate = IdleAiRate.FULL;
    private long nextPlayerDistanceCheck;

    public RiftCreature(World worldIn) {
        this(worldIn, RiftCreatureRegistry.PLACEHOLDER_CREATURE);
    }

    public RiftCreature(World worldIn, String creatureName) {
        super(worldIn);
        this.creatureType = resolveCreatureBuilder(creatureName);
        this.sprintHelper = new RiftCreatureSprintHelper(this);
        this.creatureGear = new CreatureGearInventoryHandler(this);
        CreatureDomesticationBuilder domestication = this.getPhaseConfiguration().getDomestication();
        this.creatureInventory = new RiftLibInventoryHandler(domestication == null ? 1 : domestication.getInventorySize());
        this.lookHelper = new RiftCreatureLookHelper(this);
        this.chargeHelper = new RiftCreatureChargeHelper(this);
        this.moveHelper = new RiftCreatureMoveHelper(this);
        this.navigator = new RiftCreaturePathNavigate(this, worldIn);
        this.applyCreatureTypeSettings();
        this.animData = new CreatureAnimationData(this);
        this.dynamicRidePosList = new CreatureRidePosList();
        this.combatTracker = new CombatTracker(this) {
            @Override
            @NotNull
            public ITextComponent getDeathMessage() {
                ITextComponent message = super.getDeathMessage();
                if (!RiftCreature.this.isTamed()) return message;
                return new TextComponentTranslation("party.warning.creature_died", message);
            }
        };

        if (worldIn != null && !worldIn.isRemote) {
            this.bindMoveSync(this.getCreatureMoves());
            this.herdHelper = this.canDoHerding() ? new RiftCreatureHerdHelper(this) : null;
            this.initCreatureAI();
        }
    }

    @NotNull
    private static RiftCreatureBuilder resolveCreatureBuilder(String creatureName) {
        RiftCreatureBuilder builder = RiftCreatureRegistry.getCreatureBuilder(creatureName);
        if (builder == null) builder = RiftCreatureRegistry.getCreatureBuilder(RiftCreatureRegistry.PLACEHOLDER_CREATURE);
        if (builder == null) throw new IllegalStateException("Creature type " + creatureName + " is not registered!");
        return builder;
    }

    private void applyCreatureTypeSettings() {
        this.appliedPhase = this.getPhase();
        this.setSize(this.getPhaseConfiguration().getMainHitboxSize()[0], this.getPhaseConfiguration().getMainHitboxSize()[1]);
        this.setScale(1f);
        this.setPosition(this.posX, this.posY, this.posZ);

        this.getEntityAttribute(SharedMonsterAttributes.KNOCKBACK_RESISTANCE).setBaseValue(this.getPhaseConfiguration().getCanBeKnockedBack() ? 0D : 1D);
        this.getEntityAttribute(EntityLivingBase.SWIM_SPEED).setBaseValue(this.getNavigationBuilder().getSwimSpeed());

        this.trackingFallImpact = false;
        this.lastFallImpactYDelta = 0D;
        this.fallImpactRayBuilder = null;
        if (this.getPhaseConfiguration().getFallCreatesImpact()) {
            String rayName = "prift:fall_impact/" + this.creatureType.getName();
            this.fallImpactRayBuilder = RiftLibRayBuilder.getByName(rayName);
            if (this.fallImpactRayBuilder == null) {
                this.fallImpactRayBuilder = new RiftLibRayBuilder(rayName)
                        .setImpactOnly()
                        .setImpactShape(() -> new RiftLibRayEllipsoidImpactShape(1D, 0.2D, 1D).topOnly())
                        .setMaxMotionDistance(Math.max(1D, this.width * 1.5D))
                        .setOnlyOneSegment()
                        .setMotionSpeed(1.5D)
                        .setHitHandler((rayCreator, rayOrigin, rayHitResult) -> {
                            if (!(rayCreator instanceof RiftCreature creature)) return;
                            for (Entity hitEntity : rayHitResult.hitEntities()) {
                                if (hitEntity instanceof EntityLivingBase) {
                                    creature.attackEntityFromFallImpact(hitEntity, creature.lastFallImpactYDelta);
                                }
                            }
                        });
            }
        }
    }

    private void changeCreatureType(RiftCreatureBuilder builder) {
        if (this.creatureType == builder) return;

        this.offenseHitboxes.clear();

        this.leaveHerd();
        this.creatureType = builder;
        this.getCreatureMoves().setCreatureUser(builder);
        CreatureDomesticationBuilder domestication = this.getPhaseConfiguration().getDomestication();
        this.creatureInventory.setSize(domestication == null ? 1 : domestication.getInventorySize());
        this.creatureGear.setSize(this.getGearSlotCount());
        this.applyCreatureTypeSettings();
        this.animData = new CreatureAnimationData(this);
        this.dynamicRidePosList = new CreatureRidePosList();
        this.onCreatureTypeChanged();

        if (this.world != null && !this.world.isRemote) {
            this.tasks.taskEntries.clear();
            this.targetTasks.taskEntries.clear();
            this.herdHelper = this.canDoHerding() ? new RiftCreatureHerdHelper(this) : null;
            this.initCreatureAI();
        }
    }

    protected void onCreatureTypeChanged() {}

    @Override
    protected void entityInit() {
        super.entityInit();
        this.dataManager.register(LEVEL, 1);
        this.dataManager.register(XP, 0);
        this.dataManager.register(NATURE, (byte) 0);
        this.dataManager.register(AGE_TICKS, 0);
        this.dataManager.register(STAMINA_CURRENT, 0f);
        this.dataManager.register(STAGGERED, false);
        this.dataManager.register(CLOAKED, false);
        this.dataManager.register(CreatureGearInventoryHandler.SADDLED, false);
        this.dataManager.register(CreatureGearInventoryHandler.PLATFORM_EQUIPPED, false);
        this.dataManager.register(PLATFORM_SHIP_ID, com.google.common.base.Optional.absent());
        this.dataManager.register(CREATURE_MOVES, new CreatureMoveStorage());
        this.dataManager.register(ACTIVE_MOVE, this.getCreatureMoves().getActiveMove());
        this.dataManager.register(CREATURE_STATS, new CreatureStatsStorage());
        this.dataManager.register(LEAPING, false);
        this.dataManager.register(FLYING, false);
        this.dataManager.register(BURROWING, false);
        this.dataManager.register(USE_BLOCK_BREAK, false);
        this.dataManager.register(BREAKING_BLOCKS, false);
        this.dataManager.register(SLEEPING, false);
        this.dataManager.register(NOCTURNAL_DAYTIME, false);
        this.dataManager.register(TEMPORARY_ALLY, false);
        this.dataManager.register(TAMING_PROGRESS, 0f);
        this.dataManager.register(PREGNANCY_TICKS, 0);
        this.dataManager.register(TAME_TARGETING, (byte) 0);
        this.dataManager.register(DEPLOYMENT_TYPE, (byte) -1);
        this.dataManager.register(BASE_DEPLOYMENT_BEHAVIOR, (byte) RiftCreatureEnums.BaseDeploymentBehavior.WANDER.ordinal());
        this.dataManager.register(EAT_FROM_INVENTORY, false);
        this.dataManager.register(RIDE_ON_SUMMON, false);
        this.dataManager.register(LEAP_COOLDOWN, 0);
        this.dataManager.register(SPRINT_COOLDOWN, 0);
        this.dataManager.register(RIDDEN_AIMING, false);
        this.dataManager.register(RIDDEN_SWIM_DIRECTION, 0);
        this.dataManager.register(RUSH_STATE, RushState.EMPTY);
        this.dataManager.register(PROPERTIES, new NBTTagCompound());
    }

    //this is gonna be mostly for registering the custom attributes
    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        //vanilla ATTACK_DAMAGE is to be used for melee damage attribute
        this.getAttributeMap().registerAttribute(SharedMonsterAttributes.ATTACK_DAMAGE);
        this.getAttributeMap().registerAttribute(ELEMENTAL_DAMAGE_ATTRIBUTE);
        this.getAttributeMap().registerAttribute(STAMINA_ATTRIBUTE);
        this.getAttributeMap().getAttributeInstance(SharedMonsterAttributes.FOLLOW_RANGE).setBaseValue(32D);
    }

    @Override
    public IEntityLivingData onInitialSpawn(DifficultyInstance difficulty, @Nullable IEntityLivingData livingdata) {
        //creature is to be an adult
        this.setAgeInTicks(this.getAdultAgeTicks());

        if (livingdata instanceof RiftInvasion.Spawn invasion) {
            this.invasionExpiresAt = this.world.getTotalWorldTime() + RiftInvasion.LIFETIME;
            this.invasionTarget = invasion.player();
            this.cometDiveHelper.startArrival(this, invasion.arrival());
            this.enablePersistence();
            this.herdHelper = null;
            if (this.getNavigationBuilder().getCanFly()) this.setFlying(true);
        }
        this.setLevel(RiftCreatureSpawning.spawnLevel(this.posX, this.posZ, RiftGeneralConfig.creatures.maxLevel, this.isInvader()));

        this.initializeStatsAndMoves();

        //play the first idle sound immediately
        this.playLivingSound();

        //return value
        return super.onInitialSpawn(difficulty, livingdata);
    }

    public void initializeStatsAndMoves() {
        //initialize creature nature
        int randNatureIndex = this.rand.nextInt(RiftCreatureEnums.Nature.values().length);
        this.setNature(RiftCreatureEnums.Nature.values()[randNatureIndex]);

        //initialize creature stats
        CreatureStatsStorage creatureStatsStorage = this.getCreatureStats();
        creatureStatsStorage.initializeIndividualValues(this.world.rand);
        creatureStatsStorage.parseStats(this.getPhaseConfiguration().getStats());
        creatureStatsStorage.applyStatsToCreature(this);
        this.setCreatureStats(creatureStatsStorage);

        //initialize creature moves
        CreatureMoveStorage creatureMoveStorage = this.getCreatureMoves();
        creatureMoveStorage.setCreatureUser(this.creatureType);
    }

    /**
     * better than EntityLiving.initEntityAI() :tm:
     * */
    private void initCreatureAI() {
        if (this.getPhaseConfiguration().getRetaliateWhenAttacked() != null) {
            this.targetTasks.addTask(1, new RiftHurtByTarget(this));
        }
        if (this.getPhaseConfiguration().getDomestication() != null) {
            this.targetTasks.addTask(1, new EntityAIOwnerHurtTarget(this) {
                @Override
                public boolean shouldExecute() {
                    return !RiftCreature.this.getIsSleeping()
                            && !RiftCreature.this.isBeingRidden()
                            && RiftCreature.this.getTameTargeting() == RiftCreatureEnums.TameTargeting.ASSIST
                            && super.shouldExecute();
                }
            });
            this.targetTasks.addTask(1, new EntityAIOwnerHurtByTarget(this) {
                @Override
                public boolean shouldExecute() {
                    return !RiftCreature.this.getIsSleeping()
                            && !RiftCreature.this.isBeingRidden()
                            && RiftCreature.this.getTameTargeting() == RiftCreatureEnums.TameTargeting.DEFENSIVE
                            && super.shouldExecute();
                }
            });
            this.targetTasks.addTask(1, new RiftOwnerMountTarget(this));
        }
        this.targetTasks.addTask(2, new RiftFindTarget(this, true));

        if (this.creatureType.getPanicOnHit()) {
            this.tasks.addTask(0, new EntityAIPanic(this, 1.25D) {
                @Override
                public boolean shouldExecute() {
                    if (RiftCreature.this.isTamed() || RiftCreature.this.isInvader() || RiftCreature.this.isStaggered() || !RiftCreature.this.canLeadHerdBehavior()) return false;

                    //special case for herders
                    if (RiftCreature.this.herdHelper != null) {
                        return RiftCreature.this.herdHelper.getMembers().stream().anyMatch(member -> {
                            return member.canDoHerding() && member.getRevengeTarget() != null;
                        }) && this.findRandomPosition();
                    }

                    //other
                    return super.shouldExecute();
                }

                @Override
                public boolean shouldContinueExecuting() {
                    return !RiftCreature.this.isTamed() && !RiftCreature.this.isStaggered()
                            && RiftCreature.this.canLeadHerdBehavior() && super.shouldContinueExecuting();
                }
            });
        }
        this.tasks.addTask(0, new EntityAIAvoidEntity<EntityLivingBase>(
                this, EntityLivingBase.class,
                this::shouldFleeFrom, this.creatureType.getFleeSearchDistance(),
                1D, 1D
        ) {
            private long nextThreatSearch;

            @Override
            public boolean shouldExecute() {
                if (RiftCreature.this.isTamed() || RiftCreature.this.isInvader() || RiftCreature.this.isStaggered()) return false;
                long now = RiftCreature.this.world.getTotalWorldTime();
                if (now < this.nextThreatSearch) return false;
                RiftCreatureConfig config = RiftCreature.this.getCreatureConfig();
                if (RiftCreature.this.creatureType.getFleePredicate() == null
                        && (config.fleeWhitelist == null || config.fleeWhitelist.isEmpty())) return false;
                if (!RiftCreature.this.getIdleAiRate().allowsTask(now, RiftCreature.this.getEntityId(), 6)) return false;
                if (super.shouldExecute()) return true;
                this.nextThreatSearch = now + 6 - Math.floorMod(now + RiftCreature.this.getEntityId(), 6);
                return false;
            }

            @Override
            public boolean shouldContinueExecuting() {
                return this.closestLivingEntity != null
                        && RiftCreature.this.shouldFleeFrom(this.closestLivingEntity)
                        && !RiftCreature.this.isTamed()
                        && !RiftCreature.this.isStaggered()
                        && super.shouldContinueExecuting();
            }

            @Override
            public void startExecuting() {
                RiftCreature.this.setAttackTarget(null);
                super.startExecuting();
            }
        });
        this.tasks.addTask(0, new RiftBreakBlocks(this));
        this.tasks.addTask(1, new RiftUnmountedUseMove(this));
        if (this.creatureType.getBreeding() != null) this.tasks.addTask(2, new RiftMate(this));
        if (this.getNavigationBuilder().getCanWalk() && !this.getNavigationBuilder().getCanSwim()) {
            this.tasks.addTask(2, new RiftGoToLandFromWater(this));
        }
        if (this.getPhaseConfiguration().isHerder()) {
            this.tasks.addTask(3, new RiftFollowHerdLeader(this));
        }
        CreatureDomesticationBuilder domestication = this.getPhaseConfiguration().getDomestication();
        if (domestication != null) {
            if (ServerProxy.valkyriumLoaded) this.tasks.addTask(2, new RiftFollowBoxShip(this));
            this.tasks.addTask(3, new RiftFollowBoxOwner(this, domestication));
            this.tasks.addTask(3, new RiftFollowOwner(this, domestication));
        }
        this.tasks.addTask(4, new RiftWander(this));
        this.tasks.addTask(5, new EntityAILookIdle(this) {
            @Override
            public boolean shouldExecute() {
                return RiftCreature.this.canStartIdleTask()
                        && !RiftCreature.this.getPhaseConfiguration().getPreventLookingAround()
                        && RiftCreature.this.getAttackTarget() == null && !RiftCreature.this.getIsSleeping()
                        && !RiftCreature.this.isBeingRidden() && !RiftCreature.this.isStaggered()
                        && RiftCreature.this.getRNG().nextFloat() < 0.15f
                        && !RiftCreature.this.isPlatformEquipped();
            }

            @Override
            public boolean shouldContinueExecuting() {
                return !RiftCreature.this.getPhaseConfiguration().getPreventLookingAround()
                        && RiftCreature.this.getAttackTarget() == null && !RiftCreature.this.getIsSleeping()
                        && !RiftCreature.this.isBeingRidden() && !RiftCreature.this.isStaggered()
                        && !RiftCreature.this.isPlatformEquipped()
                        && super.shouldContinueExecuting();
            }

            @Override
            public void resetTask() {
                this.idleTime = 0;
            }
        });
    }

    @Override
    public boolean canBreatheUnderwater() {
        return true;
    }

    //mostly for block breathing stuff
    @Override
    public void onEntityUpdate() {
        int previousAir = this.getAir();
        super.onEntityUpdate();
        if (this.world.isRemote || !this.isEntityAlive()) return;

        Vec3d breathingPoint = new Vec3d(this.posX, this.posY + this.getEyeHeight(), this.posZ);
        BlockPos breathingPos = new BlockPos(breathingPoint);
        IBlockState breathingBlock = this.world.getBlockState(breathingPos);
        String[] breathableBlocks = this.getPhaseConfiguration().getBreathableBlocks();
        boolean breathingAir = false;
        if (!breathingBlock.getMaterial().isLiquid() && RiftUtil.blockMatchesWhitelist(Blocks.AIR.getDefaultState(), breathableBlocks)) {
            AxisAlignedBB collisionBox = breathingBlock.getCollisionBoundingBox(this.world, breathingPos);
            breathingAir = collisionBox == null || !collisionBox.offset(breathingPos).contains(breathingPoint);
        }
        if (breathingAir || RiftUtil.blockMatchesWhitelist(breathingBlock, breathableBlocks)
                || breathingBlock.getMaterial() == Material.WATER && this.isPotionActive(MobEffects.WATER_BREATHING)) {
            this.setAir(300);
        }
        else {
            this.setAir(this.decreaseAirSupply(previousAir));
            if (this.getAir() <= -20) {
                this.setAir(0);
                if (breathingBlock.getMaterial() == Material.WATER) {
                    for (int particle = 0; particle < 8; particle++) {
                        this.world.spawnParticle(
                                EnumParticleTypes.WATER_BUBBLE,
                                this.posX + this.rand.nextFloat() - this.rand.nextFloat(),
                                this.posY + this.rand.nextFloat() - this.rand.nextFloat(),
                                this.posZ + this.rand.nextFloat() - this.rand.nextFloat(),
                                this.motionX, this.motionY, this.motionZ
                        );
                    }
                }
                this.attackEntityFrom(DamageSource.DROWN, 2f);
            }
        }
    }

    @Override
    public void onLivingUpdate() {
        super.onLivingUpdate();

        //disable default growth system
        if (this.getGrowingAge() < 0) this.setGrowingAge(0);

        //for slow fall entities, reduce fall speed
        if (this.getPhaseConfiguration().getFallSlowly() && !this.onGround && this.motionY < 0D) {
            this.motionY *= 0.6D;
        }

        //server only operations
        if (!this.world.isRemote) {
            if (this.ticksExisted % 20 == 0 && !this.getCreatureName().equals(RiftCreatureRegistry.PLACEHOLDER_CREATURE)) {
                for (EntityPlayer player : this.world.getEntitiesWithinAABB(EntityPlayer.class, this.getEntityBoundingBox().grow(12, 8, 12))) {
                    PlayerJournalProperties journal = PlayerJournalProperties.get(player);
                    if (journal != null) {
                        boolean firstEncounter = !journal.hasDiscovered(this.getCreatureName());
                        boolean unlocked = this.getCreatureType().getDomestication() == null;
                        journal.discover(this.getCreatureName(), unlocked);
                        if (firstEncounter) {
                            player.sendStatusMessage(new TextComponentTranslation(
                                    unlocked ? "reminder.unlocked_journal_entry" : "reminder.discovered_journal_entry",
                                    new TextComponentTranslation("entity." + this.getCreatureName() + ".name"),
                                    new TextComponentKeybind("key." + RiftInitialize.MODID + ".open_party_menu")
                            ), false);
                        }
                    }
                }
            }
            this.burrowHelper.tick();

            if (this.isCloaked()) {
                CreatureMoveBuilder move = this.getCreatureMoves().getMoveBuilderCurrentMove();
                if (this.getWasRecentlyHit() || move != null && move.getMoveType() != CreatureMoveBuilder.MoveType.STATUS) {
                    this.setCloaked(false);
                    this.getCreatureMoves().setMoveCooldown("cloak", 200);
                }
            }
            if (!this.riderCanControl() || this.isBoxSitting()
                    || !this.isInSwimmableBlock() && !this.isFlying()
                    && (!this.getNavigationBuilder().getCanFly() || this.bodyTouchingLiquid())) {
                this.setRiddenSwimDirection(0);
            }
            if (this.isFlopping() && this.onGround && this.isEntityAlive() && !this.isAIDisabled()
                    && !this.getIsSleeping() && !this.isStaggered() && !this.isMovementLocked()) {
                this.motionX += (this.rand.nextDouble() * 2D - 1D) * 0.05D;
                this.motionY = 0.4D;
                this.motionZ += (this.rand.nextDouble() * 2D - 1D) * 0.05D;
                this.rotationYaw = this.rand.nextFloat() * 360f;
                this.onGround = false;
                this.isAirBorne = true;
                SoundEvent flopSound = RiftSounds.getSound("creature.flop");
                if (flopSound != null) this.playSound(flopSound, this.getSoundVolume(), this.getSoundPitch());
            }
            if (this.phaseAiUpdatePending && this.getCurrentMove().isEmpty()) {
                this.phaseAiUpdatePending = false;
                this.getNavigator().clearPath();
                this.tasks.taskEntries.stream().map(entry -> entry.action).toList().forEach(this.tasks::removeTask);
                this.targetTasks.taskEntries.stream().map(entry -> entry.action).toList().forEach(this.targetTasks::removeTask);
                this.leaveHerd();
                this.herdHelper = this.canDoHerding() ? new RiftCreatureHerdHelper(this) : null;
                this.initCreatureAI();
                if (this.isInvader()) this.tasks.addTask(-1, new RiftAvoidStinkBomb(this));
            }
            if (this.isInvader() && this.isEntityAlive()) {
                if (this.world.getTotalWorldTime() >= this.invasionExpiresAt) {
                    RiftInvasion.depart(this);
                    return;
                }
                OtherEntityProperties properties = OtherEntityProperties.get(this);
                if (properties != null && this.getEntityData().hasKey(RiftAvoidStinkBomb.INVASION_FLEE_AT)
                        && this.world.getTotalWorldTime() >= this.getEntityData().getLong(RiftAvoidStinkBomb.INVASION_FLEE_AT)) {
                    this.getEntityData().removeTag(RiftAvoidStinkBomb.INVASION_FLEE_AT);
                    properties.setStinkBombed(true);
                }
                if (!this.cometDiveHelper.isActive() && !this.getIsSleeping() && !RiftStunnedEffect.blocksActions(this)
                        && (properties == null || !properties.isStinkBombed())) {
                    EntityPlayer focus = null;
                    if (this.invasionTarget != null) focus = this.world.getPlayerEntityByUUID(this.invasionTarget);
                    if (!RiftInvasion.canHunt(focus)) {
                        focus = this.world.playerEntities.stream().filter(RiftInvasion::canHunt)
                                .min(Comparator.comparingDouble(player -> this.getDistanceSq(player))).orElse(null);
                        this.invasionTarget = focus == null ? null : focus.getUniqueID();
                    }

                    // Re-enter near distant players instead of building a path cache across unloaded terrain.
                    if (focus != null && this.getDistanceSq(focus) > RiftInvasion.PURSUIT_RANGE_SQ) {
                        BlockPos entry = null;
                        if (this.ticksExisted % 20 == 0) entry = RiftInvasion.findPosition(this, focus);
                        if (entry == null) focus = null;
                        else {
                            this.getNavigator().clearPath();
                            this.setPositionAndUpdate(entry.getX() + 0.5D, entry.getY(), entry.getZ() + 0.5D);
                        }
                    }
                    if (this.getAttackTarget() != focus) this.setAttackTarget(focus);
                }
            }
            if (this.isTemporaryAlly() && this.world.getTotalWorldTime() >= this.temporaryAllyExpiration) {
                this.setDead();
                return;
            }

            if (this.getDeploymentType() == RiftCreatureEnums.CreatureDeployment.PARTY_INACTIVE) {
                this.setDead();
                return;
            }

            if (this.isMoveUseBlocked()) this.interruptMoveUse();

            //go back to wandering when owner is out of range after some time
            if (this.getDeploymentType() == RiftCreatureEnums.CreatureDeployment.BASE
                    && this.getBaseDeploymentBehavior() == RiftCreatureEnums.BaseDeploymentBehavior.FOLLOW
            ) {
                EntityLivingBase owner = this.getOwner();
                CreatureBoxRange range = this.getDeploymentRange();
                if (owner != null && owner.isEntityAlive() && owner.world == this.world
                        && range != null && range.bounds().contains(range.toLocal(owner.getPositionVector()))
                ) {
                    this.baseFollowOutOfRangeTicks = 0;
                }
                else if (++this.baseFollowOutOfRangeTicks >= 10) {
                    this.setBaseDeploymentBehavior(RiftCreatureEnums.BaseDeploymentBehavior.WANDER);
                }
            }
            else this.baseFollowOutOfRangeTicks = 0;
            this.enforceCreatureBoxRange();

            this.getCreatureMoveHelper().getLeapHelper().updateLeap(RiftCreatureLeapHelper.UpdatePhase.TICK);

            if (this.isBeingRidden()) {
                if (!this.isSaddled()) this.removePassengers();
                else {
                    if (this.getCurrentMove().isEmpty()) this.setAttackTarget(null);
                    this.getNavigator().clearPath();
                }
            }
            if (!this.cometDiveHelper.isActive() || this.getCometPose() == Pose.LANDING) {
                this.sprintHelper.updateSprint(RiftCreatureSprintHelper.UpdatePhase.TICK);
            }

            if (this.isBreakingBlocks() && (!this.isEntityAlive() || this.getIsSleeping() || this.isStaggered()
                    || this.isBoxSitting() || this.isMoveUseBlocked() || this.isLeaping()
                    || !this.getCurrentMove().isEmpty() || this.getBlockBreakAnimations().isEmpty())) {
                this.setBreakingBlocks(false);
            }

            //sleep and tiredness from tranq bombs
            if (this.sleepCause != RiftCreatureEnums.SleepCause.TRANQ_BOMB && this.tiredness >= 100) {
                this.sleepCause = RiftCreatureEnums.SleepCause.TRANQ_BOMB;
                this.setIsSleeping(true);
            }
            if (this.tiredness > 0) {
                this.tirednessCountdown++;
                //as good as 0.5 seconds
                if (this.tirednessCountdown >= 10) {
                    this.tiredness--;
                    this.tirednessCountdown = 0;
                }
            }
            //wake up
            if (this.tiredness <= 0 && this.sleepCause == RiftCreatureEnums.SleepCause.TRANQ_BOMB) {
                this.sleepCause = null;
                this.setIsSleeping(false);
            }

            if (this.getIsSleeping() && this.sleepCause == RiftCreatureEnums.SleepCause.TRANQ_BOMB
                    && this.isEntityAlive() && this.ticksExisted % 20 == 0) {
                RiftLibParticleHelper.createParticle("prift:tranq_sleep_cloud",
                        this.posX, this.posY + this.height * 0.5D, this.posZ,
                        "variable.emission_half_width", Double.toString(this.width * 0.5D),
                        "variable.emission_half_height", Double.toString(this.height * 0.25D)
                );
            }

            //nocturnalism ticking
            boolean nocturnalDaytime = !this.isInvader() && this.isNocturnalSleepPosition(this.getPosition());
            this.setNocturnalDaytime(nocturnalDaytime);
            if (!nocturnalDaytime) this.nocturnalWakeTicks = 0;
            else if (this.nocturnalWakeTicks > 0 && (this.getAttackTarget() == null || !this.getAttackTarget().isEntityAlive())) {
                this.nocturnalWakeTicks--;
            }
            if (this.sleepCause != RiftCreatureEnums.SleepCause.TRANQ_BOMB) {
                if (nocturnalDaytime && this.nocturnalWakeTicks <= 0) {
                    this.sleepCause = RiftCreatureEnums.SleepCause.NOCTURNALISM;
                    this.setIsSleeping(true);
                }
                else if (this.sleepCause == RiftCreatureEnums.SleepCause.NOCTURNALISM) {
                    this.sleepCause = null;
                    this.setIsSleeping(false);
                }
            }
            //make norcturnalism half some critical stats when awake in the day for some reason
            List<IAttribute> attributesToNerfNoct = List.of(
                    SharedMonsterAttributes.MOVEMENT_SPEED,
                    SharedMonsterAttributes.ATTACK_DAMAGE,
                    ELEMENTAL_DAMAGE_ATTRIBUTE
            );
            for (IAttribute attribute : attributesToNerfNoct) {
                IAttributeInstance attributeInstance = this.getEntityAttribute(attribute);
                AttributeModifier modifier = attributeInstance.getModifier(NOCTURNAL_DAY_PENALTY);
                if (nocturnalDaytime && modifier == null) {
                    attributeInstance.applyModifier(new AttributeModifier(
                            NOCTURNAL_DAY_PENALTY,
                            "Nocturnal daytime penalty", -0.5D, 2).setSaved(false)
                    );
                }
                else if (!nocturnalDaytime && modifier != null) attributeInstance.removeModifier(modifier);
            }

            //tick herding
            if (this.herdHelper != null && this.canDoHerding()) this.herdHelper.onUpdate();

            //tick recently hit timer
            if (this.recentlyHitTimer >= 0) this.recentlyHitTimer--;

            //drop threats configured for fleeing and entities aboard this creature's platform
            if (this.shouldFleeFrom(this.getAttackTarget()) || this.isEntityOnPlatform(this.getAttackTarget())) this.setAttackTarget(null);

            //flight lifecycle
            if (this.isFlying() && (!this.isEntityAlive() || !this.getNavigationBuilder().getCanFly()
                    || this.getIsSleeping() || this.isStaggered() || RiftStunnedEffect.blocksActions(this)
                    || this.isBoxSitting() || this.bodyTouchingLiquid() && !this.getNavigationBuilder().getCanSwim())) {
                this.setFlying(false);
                this.setRiddenSwimDirection(0);
            }
            else if (this.isBeingRidden()) {
                if (this.riderCanControl() && !this.isBoxSitting()) {
                    if (!this.isFlying() && !this.isInSwimmableBlock()
                            && this.getNavigationBuilder().getCanFly() && !this.bodyTouchingLiquid()
                            && this.getRiddenSwimDirection() > 0) {
                        this.setFlying(true);
                    }
                    else if (this.isFlying() && this.takeoffLiftTicks <= 0 && this.getRiddenSwimDirection() < 0
                            && (this.onGround || this.world.collidesWithAnyBlock(this.getEntityBoundingBox().offset(0D, -0.08D, 0D)))) {
                        this.setFlying(false);
                    }
                }
            }
            else if (this.getNavigationBuilder().getCanFly() && this.isEntityAlive()
                    && !this.getIsSleeping() && !this.isStaggered() && !RiftStunnedEffect.blocksActions(this)
                    && !this.isBoxSitting() && !this.bodyTouchingLiquid()) {
                EntityLivingBase attackTarget = this.getAttackTarget();
                EntityLivingBase owner = this.isTamed() ? this.getOwner() : null;
                CreatureDomesticationBuilder domestication = this.getPhaseConfiguration().getDomestication();
                double followStart = domestication == null ? 10D : domestication.getOwnerFollowStartDistance();
                double landingRange = domestication == null ? 6D : domestication.getOwnerFollowDistance() + 2D;
                CreatureBoxRange range = this.getDeploymentRange();
                boolean wanderingOnShip = range != null && range.ship() != null
                        && this.getBaseDeploymentBehavior() == RiftCreatureEnums.BaseDeploymentBehavior.WANDER;
                boolean ownerNeedsFlight = !wanderingOnShip && owner != null && owner.isEntityAlive() && owner.world == this.world
                        && (this.getDistanceSq(owner) > followStart * followStart || owner.posY - this.posY > 3D);
                boolean urgentFlight = attackTarget != null && attackTarget.isEntityAlive()
                        || this.getRevengeTarget() != null && this.getRevengeTarget().isEntityAlive()
                        || RiftAvoidStinkBomb.shouldSprintAway(this)
                        || ownerNeedsFlight;
                if (!urgentFlight && (!this.isFlying() || this.aiLandingRequested) && !this.isTamed()
                        && this.creatureType.getFleeSearchDistance() > 0f && this.world.getTotalWorldTime() >= this.nextFlightThreatSearch) {
                    long now = this.world.getTotalWorldTime();
                    this.nextFlightThreatSearch = now + 5 - Math.floorMod(now + this.getEntityId(), 5);
                    RiftCreatureConfig config = this.getCreatureConfig();
                    if (this.getIdleAiRate().allowsTick(now, this.getEntityId(), 5)
                            && (this.creatureType.getFleePredicate() != null || config.fleeWhitelist != null && !config.fleeWhitelist.isEmpty())) {
                        AxisAlignedBB fleeBounds = this.getEntityBoundingBox().grow(this.creatureType.getFleeSearchDistance());
                        for (EntityLivingBase candidate : this.world.getEntitiesWithinAABB(EntityLivingBase.class, fleeBounds)) {
                            if (this.shouldFleeFrom(candidate)) {
                                urgentFlight = true;
                                break;
                            }
                        }
                    }
                }
                if (urgentFlight) {
                    this.aiLandingRequested = false;
                    this.aiLandingAttemptTicks = 0;
                    if (!this.isFlying()) this.setFlying(true);
                }
                else if (this.isTamed() && this.getDeploymentType() == RiftCreatureEnums.CreatureDeployment.PARTY) {
                    if (this.isFlying() && owner != null && owner.world == this.world && owner.onGround
                            && this.getDistanceSq(owner) <= landingRange * landingRange) {
                        if (this.onGround || this.world.collidesWithAnyBlock(this.getEntityBoundingBox().offset(0D, -0.15D, 0D))) {
                            this.setFlying(false);
                        }
                        else {
                            this.aiLandingRequested = true;
                            if (this.getNavigator().noPath()) {
                                this.getMoveHelper().setMoveTo(this.posX, owner.getEntityBoundingBox().minY, this.posZ, 1D);
                            }
                        }
                    }
                }
                else if (!this.isFlying()) {
                    // After a range return, let the creature walk while its deck is still travelling.
                    // An idle flight path has fixed world waypoints and will be left behind again.
                    if (wanderingOnShip && this.deckRestOrigin != null && this.creatureBoxHome != null) {
                        Vec3d box = range.toWorld(new Vec3d(this.creatureBoxHome));
                        if (box.squareDistanceTo(this.deckRestOrigin) >= 1D) {
                            this.deckRestOrigin = box;
                            this.aiGroundRestTicks = Math.max(this.aiGroundRestTicks, 60);
                        }
                    }
                    if (this.aiGroundRestTicks > 0) this.aiGroundRestTicks--;
                    if (this.aiGroundRestTicks <= 0) this.setFlying(true);
                }
                else if (this.aiLandingRequested) {
                    this.aiLandingAttemptTicks++;
                    if (this.onGround) {
                        this.setFlying(false);
                    }
                    else if (this.aiLandingAttemptTicks >= 200) {
                        this.aiLandingRequested = false;
                        this.aiLandingAttemptTicks = 0;
                        this.aiAirborneTicksRemaining = this.rand.nextInt(1200, 2401);
                    }
                }
                else {
                    if (this.aiAirborneTicksRemaining > 0) this.aiAirborneTicksRemaining--;
                    if (this.aiAirborneTicksRemaining <= 0) {
                        this.aiLandingRequested = true;
                        this.aiLandingAttemptTicks = 0;
                        this.getNavigator().clearPath();
                    }
                }
            }

            this.getCometDiveHelper().updateCometDive(this, this.invasionTarget);

            //tick fall impacts
            if (this.isBaby() || this.getIsSleeping() || !this.getPhaseConfiguration().getFallCreatesImpact() || this.bodyTouchingLiquid()) {
                this.trackingFallImpact = false;
            }
            else if (!this.onGround) {
                if (!this.trackingFallImpact) this.highestAirborneY = this.posY;
                else this.highestAirborneY = Math.max(this.highestAirborneY, this.posY);
                this.trackingFallImpact = true;
            }
            else if (this.trackingFallImpact) {
                this.trackingFallImpact = false;
                double landingYDelta = this.highestAirborneY - this.posY;
                if (landingYDelta > 2D) { //falling down more than 2 blocks should create fall impacts
                    this.lastFallImpactYDelta = landingYDelta;
                    if (this.fallImpactRayBuilder != null) {
                        this.createRay(this.fallImpactRayBuilder, "centerPoint");
                    }
                }
            }

            int pregnancy = this.getPregnancyTicks();
            if (pregnancy > 1) this.setPregnancyTicks(pregnancy - 1);
            else if (pregnancy == 1 && RiftBreeding.deliver(this, this.creatureType,
                    this.getOwner() instanceof EntityPlayer owner ? owner : null)) {
                this.setPregnancyTicks(0);
            }

            // Keep exact age for server effects. Correct growth once a second and at adulthood.
            this.ageInTicks++;
            int adultAge = this.getAdultAgeTicks();
            if (this.ageInTicks == adultAge || this.ageInTicks < adultAge && this.ageInTicks % 20 == 0) {
                this.dataManager.set(AGE_TICKS, this.ageInTicks);
            }

            //-----tick creature move storage-----
            CreatureMoveStorage creatureMoveStorage = this.getCreatureMoves();
            creatureMoveStorage.unlockLevelupMoves(this.getLevel());
            creatureMoveStorage.updateUsableMoves(this, this.getAttackTarget());
            creatureMoveStorage.tickCooldowns();
            boolean cancelCurrentMoveForMissingTarget = creatureMoveStorage.shouldCancelCurrentMoveForMissingTarget(this);
            if (cancelCurrentMoveForMissingTarget) creatureMoveStorage.finishCurrentMoveUse(this);

            CreatureMoveBuilder currentMoveBuilder = creatureMoveStorage.getMoveBuilderCurrentMove();
            CreatureMoveChargeupBuilder currentMoveChargeupBuilder = currentMoveBuilder == null
                    ? null : currentMoveBuilder.getMoveChargeupBuilder();

            ChargeupPhase currentRiddenChargeupPhase;
            if (creatureMoveStorage.currentMoveMatches(this.getCurrentMove(), ChargeupPhase.WINDUP)) {
                currentRiddenChargeupPhase = ChargeupPhase.WINDUP;
            }
            else if (creatureMoveStorage.currentMoveMatches(this.getCurrentMove(), ChargeupPhase.PRERELEASING)) {
                currentRiddenChargeupPhase = ChargeupPhase.PRERELEASING;
            }
            else currentRiddenChargeupPhase = null;

            if (this.isBeingRidden()
                    && currentMoveChargeupBuilder != null
                    && currentMoveChargeupBuilder.getChargeType() == ChargeType.CHARGE_UP_WHILE_USE
                    && currentRiddenChargeupPhase != null
            ) {
                if (this.riddenMoveChargeupPhase != currentRiddenChargeupPhase) {
                    this.riddenMoveChargeupPhase = currentRiddenChargeupPhase;
                    this.riddenMoveChargeupPhaseTicks = 0;
                }
                this.riddenMoveChargeupPhaseTicks += RiftParalysisEffect.getSpeedMultiplier(this);
                if (this.riddenMoveChargeupPhaseTicks >= 7) {
                    creatureMoveStorage.finishCurrentMoveChargeupPhase(this, currentRiddenChargeupPhase);
                    this.riddenMoveChargeupPhase = null;
                    this.riddenMoveChargeupPhaseTicks = 0;
                }
            }
            else {
                this.riddenMoveChargeupPhase = null;
                this.riddenMoveChargeupPhaseTicks = 0;
            }

            //-----stamina consumption-----
            float staminaDrainPerSecond = 0f;
            int staminaConsumptionInterval = 0;

            //stamina consumption when moving
            boolean movingForStamina;
            if (this.isFlying()) {
                movingForStamina = this.isBeingRidden()
                        && (this.animData.isMoving()
                        || Math.abs(this.posY - this.prevPosY) > 1E-3D
                        || this.getRiddenSwimDirection() != 0);
            }
            else {
                movingForStamina = this.animData.isMoving();
            }
            if (movingForStamina) {
                if (this.isSprinting()) {
                    staminaDrainPerSecond = MoveResult.SPRINT.staminaConsumption();
                    staminaConsumptionInterval = MoveResult.SPRINT.staminaConsumptionInterval();
                }
                //stamina consumption when moving normally only applies on tamed creatures
                //that are being ridden controlled by a player
                else if (this.isTamed() && this.getControllingPassenger() != null && !this.isInSwimmableBlock()) {
                    staminaDrainPerSecond = 0.01f;
                    staminaConsumptionInterval = 60;
                }
            }
            boolean currentMoveDrainsStamina = currentMoveBuilder != null
                    && currentMoveBuilder.getStaminaDrainPerSecond() > 0f
                    && creatureMoveStorage.currentMoveMatches(this.getCurrentMove(), ChargeupPhase.RELEASING);
            if (currentMoveDrainsStamina) {
                staminaDrainPerSecond += currentMoveBuilder.getStaminaDrainPerSecond();
                int moveStaminaConsumptionInterval = MoveResult.USE_MOVE.staminaConsumptionInterval();
                staminaConsumptionInterval = staminaConsumptionInterval == 0
                        ? moveStaminaConsumptionInterval
                        : Math.min(staminaConsumptionInterval, moveStaminaConsumptionInterval);
            }

            boolean staminaStoppedCurrentMove = false;
            if (staminaDrainPerSecond > 0f && !this.isInvader()) {
                float staminaDrainThisTick = staminaDrainPerSecond / 20f;
                if (this.getStamina() > 0) {
                    this.pendingStaminaDrain += staminaDrainThisTick;
                    this.staminaDrainTicks++;
                    if (this.staminaDrainTicks >= staminaConsumptionInterval) {
                        if (!this.useStamina(this.pendingStaminaDrain)) {
                            this.sprintHelper.endSprint();
                            if (currentMoveDrainsStamina) {
                                creatureMoveStorage.finishCurrentMoveUse(this);
                                staminaStoppedCurrentMove = true;
                            }
                        }
                        this.pendingStaminaDrain = 0f;
                        this.staminaDrainTicks = 0;
                    }
                }
                else {
                    if (this.pendingStaminaDrain > 0f) this.useStamina(this.pendingStaminaDrain);
                    this.pendingStaminaDrain = 0f;
                    this.staminaDrainTicks = 0;
                    this.sprintHelper.endSprint();
                    if (currentMoveDrainsStamina) {
                        creatureMoveStorage.finishCurrentMoveUse(this);
                        staminaStoppedCurrentMove = true;
                    }
                }
            }
            else {
                if (this.pendingStaminaDrain > 0f) this.useStamina(this.pendingStaminaDrain);
                this.pendingStaminaDrain = 0f;
                this.staminaDrainTicks = 0;
            }

            if (!cancelCurrentMoveForMissingTarget && !staminaStoppedCurrentMove) {
                creatureMoveStorage.tickCurrentMove(this, this.getAttackTarget());
            }
            this.chargeHelper.updateCharge(RiftCreatureChargeHelper.UpdatePhase.TICK);

            // Stay staggered until stamina is full.
            if (this.getStamina() <= 0f && !this.isStaggered()) {
                this.sprintHelper.endSprint();
                if (this.getCurrentMove().isEmpty() && !this.isLeaping()) {
                    this.setStaggerTicksRemaining(STAMINA_REFILL_TICKS);
                    this.getNavigator().clearPath();
                    this.getCreatureMoveHelper().stopMovement();
                    if (!this.isBeingRidden()) this.setUseBlockBreak(false);
                    this.pendingStaminaDrain = 0f;
                    this.staminaDrainTicks = 0;
                }
            }

            //-----stamina regen-----
            if (this.staminaRegenDelay > 0) {
                // Upfront costs can be paid well before a move, leap or burrow ends.
                boolean paidMoveActive = currentMoveBuilder != null && currentMoveBuilder.getStaminaCost() > 0f
                        && !this.getCurrentMove().isEmpty();
                if (!paidMoveActive && !this.isLeaping() && !this.isBurrowing() && this.pendingStaminaDrain <= 0f) {
                    this.regenerateStamina(1L);
                }
            }
            else if (this.isStaggered()) this.regenerateStamina(1L);
            else if (this.getStamina() < this.getMaxStamina()) {
                boolean canRegenWhileMoving = this.isFlying() && !this.isBeingRidden();
                boolean blockedByRiddenFlight = this.isFlying() && this.isBeingRidden();
                boolean inactive = !blockedByRiddenFlight
                        && (!this.animData.isMoving() || canRegenWhileMoving)
                        && this.getAttackTarget() == null
                        && this.getCurrentMove().isEmpty() && !this.isSprinting() && !this.isLeaping();
                if (inactive) this.regenerateStamina(1L);
            }

            //-----eat one useful food item from the inventory every 3 seconds when enabled-----
            if (this.isTamed() && this.getEatFromInventory() && this.ticksExisted % 60 == 0
                    && (this.getHealth() < this.getMaxHealth() || this.getStamina() < this.getMaxStamina())
            ) {
                RiftLibInventoryHandler.ItemSearchResult foodSearchResult = this.creatureInventory.findItem(
                        RiftLibInventoryHandler.ItemSearchDirection.LAST_TO_FIRST,
                        foodStack -> {
                            RiftCreatureFood creatureFood = this.getCreatureFood(foodStack);
                            if (creatureFood == null) return false;

                            boolean restoresHealth = creatureFood.percentHealed != null && creatureFood.percentHealed > 0f
                                    && this.getHealth() < this.getMaxHealth();
                            boolean restoresStamina = creatureFood.percentReenergized != null && creatureFood.percentReenergized > 0f
                                    && this.getStamina() < this.getMaxStamina();
                            return restoresHealth || restoresStamina;
                        }
                );
                if (foodSearchResult.successful()) {
                    ItemStack foodStack = foodSearchResult.foundStack();
                    RiftCreatureFood creatureFood = this.getCreatureFood(foodStack);
                    if (creatureFood != null) {
                        if (creatureFood.percentHealed != null && creatureFood.percentHealed > 0f) {
                            this.heal(this.getMaxHealth() * creatureFood.percentHealed);
                        }
                        if (creatureFood.percentReenergized != null && creatureFood.percentReenergized > 0f) {
                            this.setStamina(this.getStamina() + this.getMaxStamina() * creatureFood.percentReenergized);
                        }
                        if (creatureFood.foodEffects != null) {
                            for (RiftCreatureFood.FoodEffect foodEffect : creatureFood.foodEffects) {
                                if (foodEffect.effectId == null || foodEffect.effectDuration == null || foodEffect.effectStrength == null) continue;

                                Potion potion = Potion.getPotionFromResourceLocation(foodEffect.effectId);
                                if (potion != null && foodEffect.effectDuration > 0) {
                                    this.addPotionEffect(new PotionEffect(
                                            potion, foodEffect.effectDuration * 20, Math.max(0, foodEffect.effectStrength)
                                    ));
                                }
                            }
                        }

                        this.creatureInventory.extractItem(foodSearchResult.slot(), 1, false);
                        this.playSound(SoundEvents.ENTITY_GENERIC_EAT, this.getSoundVolume(), this.getSoundPitch());
                    }
                }
            }

            //tick the creature on tick lambda
            if (this.creatureType.getUpdateEffect() != null) this.creatureType.getUpdateEffect().accept(this);

            //tick platform related stuff
            if (Loader.isModLoaded("valkyrienskies")) CreaturePlatformUtils.tick(this);
        }
        else {
            // Let the server confirm adulthood before changing size and gear slots.
            if (this.ageInTicks != this.getAdultAgeTicks() - 1) this.ageInTicks++;
            this.getCreatureMoves().tickCooldowns();
        }

        if (this.world.isRemote && this.getPregnancyTicks() > 0 && this.isEntityAlive() && this.ticksExisted % 3 == 0) {
            double angle = this.rand.nextDouble(Math.TAU);
            double radius = this.width * 0.6D;
            this.world.spawnParticle(
                    EnumParticleTypes.SPELL_MOB,
                    this.posX + Math.cos(angle) * radius,
                    this.posY + this.height * this.rand.nextDouble(0.2D, 0.8D),
                    this.posZ + Math.sin(angle) * radius,
                    210D / 255D, 165D / 255D, 116D / 255D
            );
        }

        if (this.takeoffLiftTicks > 0) this.takeoffLiftTicks--;

        float targetBodyPitch = 0f;
        if (this.isEntityAlive() && (this.isInSwimmableBlock() || this.isFlying()) && !this.getIsSleeping()
                && !this.isStaggered() && !this.isBoxSitting() && !this.isBreakingBlocks()) {
            RushState rush = this.getRushState();
            if (rush.verticalTravel() && rush.move().equals(this.getCurrentMove())
                    && this.getCreatureMoves().currentMoveMatches(this.getCurrentMove(), ChargeupPhase.RELEASING)) {
                targetBodyPitch = rush.travelPitch();
            }
            else if (this.isSprinting()) {
                if (this.riderCanControl() && this.getControllingPassenger() instanceof EntityPlayer rider) {
                    if (this.isFlying() && !this.isInSwimmableBlock()) {
                        targetBodyPitch = Math.clamp(rider.rotationPitch, -45f, 45f);
                    }
                    else targetBodyPitch = rider.rotationPitch;
                }
                else {
                    targetBodyPitch = (float) Math.toDegrees(Math.atan2(-this.motionY, Math.hypot(this.motionX, this.motionZ)));
                    if (this.isFlying() && !this.isInSwimmableBlock()) {
                        targetBodyPitch = Math.clamp(targetBodyPitch, -45f, 45f);
                    }
                }
            }
        }
        this.previousAquaticBodyPitch = this.aquaticBodyPitch;
        if (this.isFlying() && this.getCometPose() != Pose.NORMAL && this.hasProperty(RiftCometDiveHelper.PITCH)
                && this.getProperty(RiftCometDiveHelper.PITCH).getValue() instanceof Integer cometPitch) {
            this.aquaticBodyPitch = cometPitch;
        }
        else {
            // Drop the completed revolution before blending back to ordinary flight.
            this.previousAquaticBodyPitch = MathHelper.wrapDegrees(this.previousAquaticBodyPitch);
            this.aquaticBodyPitch = (float) MathUtil.slopeResult(
                    0.35D, true, 0D, 1D, this.previousAquaticBodyPitch, targetBodyPitch
            );
            if (Math.abs(this.aquaticBodyPitch - targetBodyPitch) < 0.01f) this.aquaticBodyPitch = targetBodyPitch;
        }
    }

    @Override
    public boolean processInteract(EntityPlayer player, @NotNull EnumHand hand) {
        if (this.isTemporaryAlly() || this.getEntityData().getBoolean(OtherEntityProperties.HYPNOTIZED_SUMMON)) return true;

        CreatureDomesticationBuilder domestication = this.getPhaseConfiguration().getDomestication();
        ItemStack heldItem = player.getHeldItem(hand);

        //tamed only effects
        if (this.isTamed()) {
            if (this.isOwner(player)) {
                if (this.isBreedingItem(heldItem) && !this.isInLove()
                        && this.getGrowingAge() == 0 && !this.isBoxSitting() && !this.isBeingRidden()
                        && this.getHealth() >= this.getMaxHealth()) {
                    if (this.world.isRemote) return true;
                    if (!RiftBreeding.hasRoom(player)) {
                        player.sendStatusMessage(new TextComponentTranslation("breeding.full"), false);
                        return true;
                    }
                    this.consumeItemFromStack(player, heldItem);
                    this.setInLove(player);
                    return true;
                }
                if (heldItem.isEmpty() && !this.world.isRemote) {
                    if (this.getPregnancyTicks() > 0) RiftCreatureGuiFactory.INSTANCE.open(player, this);
                    //mount a saddled creature
                    else if (this.getDeploymentType() != RiftCreatureEnums.CreatureDeployment.BASE
                            && this.canBeRidden() && this.isSaddled() && !player.isSneaking() && !this.getIsSleeping()
                    ) {
                        player.startRiding(this);
                    }
                    //switch between creature base behavior when in base
                    else if (this.getDeploymentType() == RiftCreatureEnums.CreatureDeployment.BASE && !player.isSneaking()) {
                        RiftCreatureEnums.BaseDeploymentBehavior current = this.getBaseDeploymentBehavior();
                        int nextEnum;
                        if (current.ordinal() + 1 < RiftCreatureEnums.BaseDeploymentBehavior.values().length) {
                            nextEnum = current.ordinal() + 1;
                        }
                        else nextEnum = 0;

                        RiftCreatureEnums.BaseDeploymentBehavior next = RiftCreatureEnums.BaseDeploymentBehavior.values()[nextEnum];
                        this.setBaseDeploymentBehavior(next);

                        //send message
                        player.sendStatusMessage(
                                new TextComponentTranslation(
                                        "party.warning.base_creature_behavior", this.getName(), next.getTranslatedName()
                                ),
                                false
                        );
                    }
                    //open creature ui
                    else RiftCreatureGuiFactory.INSTANCE.open(player, this);
                }
                //feed tamed creatures for healing and stamina
                else if (!heldItem.isEmpty()) {
                    RiftCreatureFood creatureFood = this.getCreatureFood(heldItem);
                    if (creatureFood != null) {
                        boolean restoresHealth = creatureFood.percentHealed != null && creatureFood.percentHealed > 0f
                                && this.getHealth() < this.getMaxHealth();
                        boolean restoresStamina = creatureFood.percentReenergized != null && creatureFood.percentReenergized > 0f
                                && this.getStamina() < this.getMaxStamina();
                        if (restoresHealth || restoresStamina) {
                            if (this.world.isRemote) return true;

                            this.consumeItemFromStack(player, heldItem);
                            if (restoresHealth) this.heal(this.getMaxHealth() * creatureFood.percentHealed);
                            if (restoresStamina) {
                                this.setStamina(this.getStamina() + this.getMaxStamina() * creatureFood.percentReenergized);
                            }
                            this.playSound(SoundEvents.ENTITY_GENERIC_EAT, this.getSoundVolume(), this.getSoundPitch());
                        }
                    }
                }
                return true;
            }
            else return false;
        }
        //stuff for wild creatures
        else if (domestication != null) {
            //creative meal automatically tames creature
            if (heldItem.getItem() == RiftItems.CREATIVE_MEAL) {
                this.consumeItemFromStack(player, heldItem);
                this.playSound(SoundEvents.ENTITY_GENERIC_EAT, this.getSoundVolume(), this.getSoundPitch());
                this.tameCreature(player);
                return true;
            }
            //normal feed taming
            else if (!heldItem.isEmpty()) {
                RiftCreatureFood creatureFood = this.getCreatureFood(heldItem);

                boolean hasTamingEffectiveness;
                if (creatureFood == null) hasTamingEffectiveness = false;
                else hasTamingEffectiveness = creatureFood.tameEffectiveness != null && creatureFood.tameEffectiveness.length >= 2;

                //feed creature taming food to eventually tame it
                if (hasTamingEffectiveness && (domestication.getTamingMethod() == RiftCreatureEnums.TamingMethod.FEED
                        || (domestication.getTamingMethod() == RiftCreatureEnums.TamingMethod.TRANQ_THEN_FEED
                        && this.getIsSleeping() && (this.world.isRemote || this.sleepCause == RiftCreatureEnums.SleepCause.TRANQ_BOMB)))
                ) {
                    if (this.world.isRemote) return true;

                    float effectiveness = this.rand.nextFloat(creatureFood.tameEffectiveness[0], creatureFood.tameEffectiveness[1]);
                    effectiveness *= this.getTamingEffectivenessForLevel();

                    float updatedProgress = Math.clamp(this.getTamingProgress() + effectiveness, 0f, 1f);
                    boolean completesTaming = updatedProgress >= 1f;
                    if (!completesTaming || !ForgeEventFactory.onAnimalTame(this, player)) {
                        this.consumeItemFromStack(player, heldItem);
                        this.playSound(SoundEvents.ENTITY_GENERIC_EAT, this.getSoundVolume(), this.getSoundPitch());

                        if (completesTaming) this.tameCreature(player);
                        else this.setTamingProgress(updatedProgress);
                    }
                    return true;
                }
                //to prevent idiots from attempting to feed anything then complaining,
                //give them a warning them tell them the right way to tame the creature
                else if (creatureFood != null && domestication.getTamingMethod() == RiftCreatureEnums.TamingMethod.TRANQ_THEN_FEED
                        && !(this.getIsSleeping() && this.sleepCause == RiftCreatureEnums.SleepCause.TRANQ_BOMB) && !this.world.isRemote
                ) {
                    player.sendStatusMessage(new TextComponentTranslation("reminder.incorrect_taming_method"), false);
                    return false;
                }
                else return false;
            }
            else return false;
        }
        else return super.processInteract(player, hand);
    }

    /**
     * Used to check if a given BlockPos is within the bounds of an AnimatedBoundingBox
     * */
    public boolean posWithinBoundingBox(@NotNull Vec3d posVec, @NotNull String boundingBoxName) {
        AxisAlignedBB aabb = this.animData.getWorldSpaceAABB(boundingBoxName);
        if (aabb == null) return false;
        return aabb.grow(1e-5D).contains(posVec);
    }

    @Override
    public boolean aabbIntersectsBoundingBox(@NotNull AxisAlignedBB otherAABB, @NotNull String boundingBoxName) {
        AxisAlignedBB aabb = this.animData.getWorldSpaceAABB(boundingBoxName);
        if (aabb == null) return false;
        return otherAABB.intersects(aabb);
    }

    @Override
    public boolean aabbIntersectsBoundingBoxTag(@NotNull AxisAlignedBB otherAABB, @NotNull String tagName) {
        List<AnimatedBoundingBox> boundingBoxesInTag = this.animData.getAnimatedBoundingBoxesByTag().get(tagName);
        if (boundingBoxesInTag == null) return false;
        for (AnimatedBoundingBox animatedBoundingBox : boundingBoxesInTag) {
            AxisAlignedBB aabb = this.animData.getWorldSpaceAABB(animatedBoundingBox.getName());
            if (aabb != null && otherAABB.intersects(aabb)) return true;
        }
        return false;
    }

    //---misc ICreature implementations from the api starts here---
    @Override
    @NotNull
    public RiftCreatureConfig getCreatureConfig() {
        return IRiftCreature.super.getCreatureConfig();
    }

    @Override
    public boolean isOnGround() {
        // Vehicle movement packets can leave vanilla onGround stale.
        Material below = this.world.getBlockState(this.getPosition().down()).getMaterial();
        return below != Material.AIR && below != Material.WATER;
    }

    @Override
    public int getTicksExisted() {
        return this.ticksExisted;
    }

    @Override
    public boolean hasStraightWalkingPathTo(@NotNull EntityLivingBase target) {
        return this.getCreaturePathNavigate().hasStraightWalkingPathTo(target);
    }

    @Override
    public double horizontalDistanceFromEntity(@NotNull Entity entity) {
        double dx = Math.pow(this.posX - entity.posX, 2);
        double dz = Math.pow(this.posZ - entity.posZ, 2);
        return this.width / 2D + Math.sqrt(dx + dz);
    }

    @Override
    public double verticalDistanceFromEntity(@NotNull Entity entity, boolean useCenter) {
        if (useCenter) {
            double thisMidY = this.posY + this.height / 2D;
            double entityMidY = entity.posY + entity.height / 2D;
            return this.height / 2D + Math.abs(thisMidY - entityMidY);
        }
        else return Math.abs(this.posY - entity.posY);
    }
    //---misc ICreature implementations from the api ends here---

    //this gets the scale of the model of the entity
    public float scale() {
        return MathUtil.slopeResult(
                this.getAgeInTicks(), true,
                0, this.getAdultAgeTicks(),
                this.getPhaseConfiguration().getScaleRangeForAge()[0], this.getPhaseConfiguration().getScaleRangeForAge()[1]
        );
    }

    /**
     * Blocks friendly damage and applies the attack element against each distinct creature element.
     * */
    @Override
    public boolean attackEntityFrom(DamageSource source, float amount) {
        if (source != null && (this.isRelatedToEntity(source.getTrueSource()) || this.isRelatedToEntity(source.getImmediateSource()))) {
            return false;
        }

        if (source != null && source != RiftDamage.RIFT_RECOIL && !(source instanceof RiftDamage.CometDamageSource)) {
            Element attackElement;
            if (source instanceof RiftDamage.RiftElementDamageSource elementalSource) attackElement = elementalSource.element;
            else if (source.isFireDamage()) attackElement = Element.FIRE;
            else if (source == DamageSource.LIGHTNING_BOLT) attackElement = Element.ELECTRIC;
            else if (source.getTrueSource() != null || source.getImmediateSource() != null) attackElement = Element.NEUTRAL;
            else {
                if (!this.world.isRemote) this.recentlyHitTimer = 200;
                return super.attackEntityFrom(source, amount);
            }

            double multiplier = Arrays.stream(this.getPhaseConfiguration().getElement()).distinct()
                    .mapToDouble(element -> element.damageMultiplierFromAttackElement(attackElement))
                    .reduce(1D, (combined, effectiveness) -> combined * effectiveness);
            if (multiplier == 0D) return false;
            amount *= (float) multiplier;
        }

        if (!this.world.isRemote) this.recentlyHitTimer = 200;
        boolean attacked = super.attackEntityFrom(source, amount);
        if (attacked && !this.world.isRemote && source != null && source != RiftDamage.RIFT_RECOIL
                && (source.getTrueSource() != null || source.getImmediateSource() != null)
                && this.isNocturnalSleepPosition(this.getPosition())
        ) {
            this.nocturnalWakeTicks = 200;
            if (this.sleepCause == RiftCreatureEnums.SleepCause.NOCTURNALISM) {
                this.sleepCause = null;
                this.setIsSleeping(false);
            }
        }
        return attacked;
    }

    @Override
    public void onDeath(DamageSource cause) {
        // End the pregnancy before the creature box or party saves the death snapshot.
        if (!this.world.isRemote && this.getPregnancyTicks() > 0) this.setPregnancyTicks(0);
        if (!this.world.isRemote && cause.getTrueSource() instanceof EntityPlayer player) {
            PlayerJournalProperties journal = PlayerJournalProperties.get(player);
            if (journal != null) journal.discover(this.getCreatureName(), true);
        }
        if (!this.world.isRemote && this.isBurrowing()) {
            Vec3d origin = this.burrowHelper.getOrigin();
            if (origin != null && this.world.getCollisionBoxes(this, this.getEntityBoundingBox()
                    .offset(origin.x - this.posX, origin.y - this.posY, origin.z - this.posZ)).isEmpty()) {
                this.setPositionAndUpdate(origin.x, origin.y, origin.z);
                this.burrowHelper.cancel();
                this.burrowHelper.tick();
            }
        }
        if (!this.world.isRemote && this.getDeploymentType() == RiftCreatureEnums.CreatureDeployment.BASE && this.creatureBoxHome != null) {
            this.setDeploymentType(RiftCreatureEnums.CreatureDeployment.BASE_INACTIVE);
            if (this.world.getTileEntity(this.creatureBoxHome) instanceof CreatureBoxTileEntity tile) {
                tile.updateCreature(this);
            }
        }
        if (!this.world.isRemote && this.getDeploymentType() == RiftCreatureEnums.CreatureDeployment.PARTY) {
            this.setDeploymentType(RiftCreatureEnums.CreatureDeployment.PARTY_INACTIVE);
            if (this.getOwner() instanceof EntityPlayer player) {
                PlayerPartyProperties playerParty = PlayerPartyProperties.get(player);
                if (playerParty != null) playerParty.updatePartyMember(this);
            }
        }
        super.onDeath(cause);
    }

    /**
     * the vanilla attack entity method. is now used for damage calculations
     * use this when attacking an entity
     * */
    @Override
    public boolean attackEntityAsMob(Entity entityIn) {
        if (this.isBaby()) return false;
        Entity hitEntity = entityIn instanceof MultiPartEntityPart hitboxPart ? (Entity) hitboxPart.parent : entityIn;

        //protection
        if (this.isRelatedToEntity(entityIn)) return false;

        //get move used
        CreatureMoveBuilder creatureMoveBuilder = this.getCreatureMoves().getMoveBuilderCurrentMove();
        if (creatureMoveBuilder == null) return false;

        //get damagesource and modify based on some stuff, like element
        Element element;
        if (creatureMoveBuilder.getElementProvider() != null) {
            element = creatureMoveBuilder.getElementProvider().apply(this);
        }
        else element = creatureMoveBuilder.getElement();
        DamageSource damageSource = RiftDamage.getElementDamageSource("mob", this, this, element, creatureMoveBuilder.getMakesContact());

        //apply damage
        double damage = CreatureMoveHelper.calculateDamage(this, entityIn);
        boolean flag = entityIn.attackEntityFrom(damageSource, (float) damage);

        //contact effects apply to the parent entity; damage still uses the struck hitbox
        if (creatureMoveBuilder.getMakesContact()) {
            this.getCreatureMoves().currentMoveHitTarget = true;
            if (creatureMoveBuilder.getOnTargetHitEffect() != null) creatureMoveBuilder.getOnTargetHitEffect().accept(this, hitEntity, damage);

            if (creatureMoveBuilder.getMoveChargeupBuilder() != null && creatureMoveBuilder.getMoveChargeupBuilder().getOnHitEntityDuringRelease() != null) {
                creatureMoveBuilder.getMoveChargeupBuilder().getOnHitEntityDuringRelease().accept(this, this.getCreatureMoves().getCurrentMoveChargeUpTicks(), hitEntity);
            }
        }

        if (flag) this.applyRecoilDamage(damage);

        //other stuff
        Entity attackTarget = this.getAttackTarget();
        if (attackTarget != null && hitEntity == attackTarget) this.attackTargetHitCount++;
        this.setLastAttackedEntity(entityIn);
        return flag;
    }

    @Override
    public void setRecoilDamage(@Nullable Function<Double, Double> recoilDamage) {
        this.recoilDamage = recoilDamage;
    }

    /**
     * Applies elementless recoil once per move use, shared by entity and block impacts.
     */
    public void applyRecoilDamage(double damage) {
        if (this.world.isRemote || this.recoilDamage == null) return;
        long moveUseId = this.getCreatureMoves().getCurrentMoveUseId();
        if (this.lastRecoilMoveUseId == moveUseId) return;

        this.lastRecoilMoveUseId = moveUseId;
        double recoil = this.recoilDamage.apply(damage);
        if (recoil > 0D) this.attackEntityFrom(RiftDamage.RIFT_RECOIL, (float) recoil);
    }

    @Override
    public void knockbackEntity(@NotNull Entity entity, double horizontalStrength, double verticalStrength) {
        if (this.world.isRemote) return;

        Entity victim = entity instanceof MultiPartEntityPart part ? (Entity) part.parent : entity;
        double radians = Math.toRadians(this.rotationYaw);
        victim.addVelocity(-Math.sin(radians) * horizontalStrength, verticalStrength, Math.cos(radians) * horizontalStrength);
        victim.velocityChanged = true;
    }

    //this method is to be used when attacking from sprinting. sprinting is considered
    //a physical move that makes contact
    public void attackEntityFromSprint(Entity entityIn) {
        this.attackEntityFromMovement(entityIn, this.getPhaseConfiguration().getSprint().getSprintBasePower());
    }

    //this method is to be used when a leap attack makes contact with its target
    public void attackEntityFromLeap(Entity entityIn) {
        this.attackEntityFromMovement(entityIn, this.getPhaseConfiguration().getLeapBasePower());
    }

    //this method is to be used by a configured fall impact
    public void attackEntityFromFallImpact(Entity entityIn, double landingYDelta) {
        double basePower = 10D * Math.max(0D, landingYDelta);
        this.attackEntityFromMovement(entityIn, basePower);
    }

    private void attackEntityFromMovement(Entity entityIn, double basePower) {
        if (this.isBaby() || entityIn == null) return;
        double attackStat = this.getEntityAttribute(SharedMonsterAttributes.ATTACK_DAMAGE).getAttributeValue();
        double movementDamage = attackStat * basePower * 0.005D;

        entityIn.attackEntityFrom(DamageSource.causeMobDamage(this), (float) movementDamage);
        this.setLastAttackedEntity(entityIn);
    }

    /**
     * this is for testing if another entity is related to this creature
     * such as if its tamed to its owner or if it is a herdmate or teammate
     * */
    @Override
    public boolean isRelatedToEntity(@Nullable Entity entity) {
        if (entity instanceof MultiPartEntityPart hitboxPart) {
            Entity hitboxParent = (Entity) hitboxPart.parent;
            return this.isRelatedToEntity(hitboxParent);
        }
        else if (entity != null && this.isOnSameTeam(entity)) {
            return true;
        }
        else if (entity instanceof RiftCreature otherCreature && this.isHerdmate(otherCreature)) {
            return true;
        }
        else if (entity instanceof EntityTameable entityTameable) {
            return entityTameable.isTamed() && this.isTamed() && this.getOwnerId() != null
                    && this.getOwnerId().equals(entityTameable.getOwnerId());
        }
        else if (entity instanceof EntityPlayer entityPlayer) {
            return this.isTamed() && entityPlayer.getUniqueID().equals(this.getOwnerId());
        }
        return false;
    }

    @Override
    public boolean shouldAttackEntity(EntityLivingBase target, EntityLivingBase owner) {
        return target != null && !this.isRelatedToEntity(target) && !this.isEntityOnPlatform(target);
    }

    /** Ridden commands use the same attack record as assisting tames, even before a move hits. */
    @Nullable
    public EntityLivingBase getHypnosisTarget(@NotNull EntityLiving mob) {
        if (!this.isEntityAlive()) return null;
        Entity controller = this.getControllingPassenger();
        EntityLivingBase target;
        if (controller != null) {
            if (this.getLastAttackedEntityTime() == this.lastAttackTimeBeforeRide) return null;
            target = this.getLastAttackedEntity();
        }
        else target = this.getAttackTarget();

        if (target instanceof EntityPlayer player && player.getRidingEntity() instanceof RiftCreature mount) target = mount;
        if (target == null || target == this || target == mob || target.world != this.world || !target.isEntityAlive()) return null;
        if (controller instanceof EntityPlayer rider && (target == rider || !this.shouldAttackEntity(target, rider))) return null;
        return target;
    }

    public boolean shouldFleeFrom(@Nullable EntityLivingBase entity) {
        if (entity == null || entity == this || this.isTamed() || this.isInvader()) return false;
        if (this.creatureType.getFleePredicate() != null && this.creatureType.getFleePredicate().test(this, entity)) return true;

        RiftCreatureConfig config = this.getCreatureConfig();
        if (config.fleeWhitelist == null || config.fleeWhitelist.isEmpty()) return false;
        if (RiftUtil.entityMatchesTargetList(entity, config.fleeBlacklist)) return false;
        return RiftUtil.entityMatchesTargetList(entity, config.fleeWhitelist);
    }

    @Override
    public void setAttackTarget(@Nullable EntityLivingBase target) {
        if (this.isInvader() && target != null && !target.getUniqueID().equals(this.invasionTarget)) return;
        if (target != null && (this.isBaby() || this.getIsSleeping() || this.isBeingRidden() || this.shouldFleeFrom(target) || this.isEntityOnPlatform(target))) return;
        boolean targetChanged = target != this.getAttackTarget();
        if (targetChanged) this.unableToPathToTarget = false;
        super.setAttackTarget(target);
        if (targetChanged && this.herdHelper != null && this.herdHelper.getLeader() == this) {
            this.herdHelper.updateLeaderTarget(this, target);
        }
    }

    @Override
    public int getMaxFallHeight() {
        return this.getPhaseConfiguration().getMaxFallHeight();
    }

    @Override
    public void fall(float distance, float damageMultiplier) {
        if (this.getPhaseConfiguration().getFallSlowly() || this.getNavigationBuilder().getCanFly()) return;
        float adjustedDistance = distance - this.getMaxFallHeight() + 3f;
        super.fall(adjustedDistance, damageMultiplier);
    }

    @Override
    protected void updateFallState(double y, boolean onGroundIn, @NotNull IBlockState state, @NotNull BlockPos pos) {
        if (this.isFlying() || this.getNavigationBuilder().getCanFly()) {
            this.fallDistance = 0f;
            return;
        }
        super.updateFallState(y, onGroundIn, state, pos);
    }

    @Override
    @NotNull
    protected ResourceLocation getLootTable() {
        return new ResourceLocation(RiftInitialize.MODID, "entities/" + this.creatureType.getName());
    }

    @Override
    public String getName() {
        return this.getName(true);
    }

    public String getName(boolean showLevel) {
        String toReturn = this.hasCustomName() ? this.getCustomNameTag() : this.creatureType.getLocalizedName();
        if (showLevel) toReturn = toReturn + " (" + this.getLevelOrGrowth(false) + ")";
        return toReturn;
    }

    @Override
    public boolean getAlwaysRenderNameTag() {
        return this.hasCustomName(); //teehee
    }

    public boolean hasElement(@NotNull Element element) {
        Element[] creatureElements = this.getPhaseConfiguration().getElement();
        if (creatureElements[0] == element) return true;
        else if (creatureElements.length > 1 && creatureElements[1] == element) return true;
        else return false;
    }

    @Nullable
    private RiftCreatureFood getCreatureFood(@NotNull ItemStack itemStack) {
        RiftCreatureConfig creatureConfig = this.getCreatureConfig();
        RiftListsConfig listsConfig = ServerProxy.jsonConfigParser.getListsConfig();

        //---check blacklists first---
        //reorganize first to have items first, anything w colons is presumed to be an item
        List<String> blacklist = new ArrayList<>(creatureConfig.foodItemBlacklist);
        blacklist.sort(Comparator.comparing(s -> !s.contains(":")));

        //now check
        for (String blacklistEntry : blacklist) {
            //w colon, presumed to be item entry
            if (blacklistEntry.contains(":")) {
                if (RiftUtil.itemStackMatchesString(itemStack, blacklistEntry)) return null;
            }
            //no colon, presumed to be list
            else {
                List<RiftCreatureFood> innerBlacklist = listsConfig.foodGroups.get(blacklistEntry);
                if (innerBlacklist == null) continue;

                if (innerBlacklist.stream().anyMatch(creatureFood -> RiftUtil.itemStackMatchesString(itemStack, creatureFood.itemId))) {
                    return null;
                }
            }
        }

        //---check whitelists---
        //reorganize first to have individual RiftCreatureFood entries first
        List<Object> whitelist = new ArrayList<>(creatureConfig.foodItemWhitelist);
        whitelist.sort(Comparator.comparing(object -> !(object instanceof RiftCreatureFood)));

        //now check
        for (Object object : whitelist) {
            //check creature food
            if (object instanceof RiftCreatureFood creatureFood) {
                if (RiftUtil.itemStackMatchesString(itemStack, creatureFood.itemId)) return creatureFood;
            }
            //check in list
            else if (object instanceof String string) {
                List<RiftCreatureFood> innerWhitelist = listsConfig.foodGroups.get(string);
                if (innerWhitelist == null) continue;

                Optional<RiftCreatureFood> match = innerWhitelist.stream()
                        .filter(creatureFood -> RiftUtil.itemStackMatchesString(itemStack, creatureFood.itemId))
                        .findFirst();
                if (match.isPresent()) return match.get();
            }
        }

        //---e---
        return null;
    }

    private boolean canBreedAtBox() {
        return this.isTamed() && this.creatureType.getBreeding() != null && !this.isBaby() && this.getPregnancyTicks() == 0
                && this.getDeploymentType() == RiftCreatureEnums.CreatureDeployment.BASE
                && (this.world.isRemote || this.creatureBoxHome != null);
    }

    @Override
    public boolean isBreedingItem(@NotNull ItemStack stack) {
        if (stack.isEmpty() || !this.canBreedAtBox()) return false;
        if (stack.getItem() == RiftItems.CREATIVE_MEAL) return true;
        List<String> foods = this.getCreatureConfig().breedingFoods;
        if (foods == null) return false;
        for (String food : foods) {
            if (food == null) continue;
            try {
                if (RiftUtil.itemStackMatchesString(stack, food)) return true;
            }
            catch (NumberFormatException ignored) {
                // A malformed metadata suffix must not prevent use of the remaining food entries.
            }
        }
        return false;
    }

    @Override
    public boolean canMateWith(@NotNull EntityAnimal other) {
        return other instanceof RiftCreature mate && mate != this && mate.creatureType == this.creatureType
                && this.canBreedAtBox() && mate.canBreedAtBox() && this.isEntityAlive() && mate.isEntityAlive()
                && this.isInLove() && mate.isInLove()
                && !this.isBoxSitting() && !mate.isBoxSitting() && !this.isBeingRidden() && !mate.isBeingRidden();
    }

    @Override
    public int getPregnancyTicks() {
        return this.dataManager.get(PREGNANCY_TICKS);
    }

    public void setPregnancyTicks(int ticks) {
        if ((this.getPregnancyTicks() > 0) != (ticks > 0)) this.setSitting(ticks > 0);
        this.dataManager.set(PREGNANCY_TICKS, ticks);
    }

    @Override
    public void onRemovedFromWorld() {
        if (!this.world.isRemote && !this.isDead && this.getDeploymentType() == RiftCreatureEnums.CreatureDeployment.PARTY
                && this.getOwner() instanceof EntityPlayer owner
        ) {
            PlayerPartyProperties party = PlayerPartyProperties.get(owner);
            if (party != null) party.updatePartyMember(this);
        }
        this.leaveHerd();
        super.onRemovedFromWorld();
    }

    /**
     * push other entities
     * */
    @Override
    public void collideWithEntity(Entity entityIn) {
        if (!this.isLargerThanEntity(entityIn)) {
            super.collideWithEntity(entityIn);
            return;
        }

        //special cases where given entity cannot be pushed back
        if (entityIn instanceof IProjectile || entityIn instanceof EntityFireball || entityIn.equals(this)
                || this.isRidingSameEntity(entityIn) || entityIn.noClip || (this.getCreatureMoveHelper().isLeaping() && entityIn.onGround)
        ) {
            return;
        }

        double dispX = entityIn.posX - this.posX;
        double dispZ = entityIn.posZ - this.posZ;
        double maxDisp = MathHelper.absMax(dispX, dispZ);

        maxDisp = MathHelper.sqrt(Math.max(maxDisp, 0.01D));
        dispX /= maxDisp;
        dispZ /= maxDisp;
        double d3 = Math.min(1D / maxDisp, 1D);

        dispX *= d3;
        dispZ *= d3;
        dispX *= 0.05f;
        dispZ *= 0.05f;
        dispX *= 1f - this.entityCollisionReduction;
        dispZ *= 1f - this.entityCollisionReduction;
        dispX = MathHelper.clamp(dispX, -0.05D, 0.05D);
        dispZ = MathHelper.clamp(dispZ, -0.05D, 0.05D);

        entityIn.addVelocity(dispX, 0D, dispZ);

        //mark dirty to force push on players
        if (entityIn instanceof EntityPlayer) entityIn.velocityChanged = true;
    }

    @SuppressWarnings("BooleanMethodIsAlwaysInverted")
    private boolean isLargerThanEntity(@Nullable Entity entity) {
        if (entity == null) return false;
        float thisVolume = this.width * this.width * this.height;
        float entityVolume = entity.width * entity.width * entity.height;
        return thisVolume >= entityVolume;
    }

    //-----sound management-----
    @Override
    @Nullable
    protected SoundEvent getAmbientSound() {
        if (this.getIsSleeping() || this.cometDiveHelper.isActive()) return null;
        return RiftSounds.getCreatureSound(this.creatureType.getName(), "idle");
    }

    @Override
    @Nullable
    protected SoundEvent getHurtSound(DamageSource damageSource) {
        return RiftSounds.getCreatureSound(this.creatureType.getName(), "hurt");
    }

    @Override
    @Nullable
    protected SoundEvent getDeathSound() {
        return RiftSounds.getCreatureSound(this.creatureType.getName(), "death");
    }

    @Override
    public float getSoundVolume() {
        return MathUtil.slopeResult(
                this.getAgeInTicks(), true,
                0, this.getAdultAgeTicks(),
                0.5f, 2f
        );
    }

    @Override
    public float getSoundPitch() {
        float maturity = MathUtil.slopeResult(
                this.getAgeInTicks(), true,
                0, this.getAdultAgeTicks(),
                0f, 1f
        );
        return 1.25f - maturity * 0.25f + (this.rand.nextFloat() - this.rand.nextFloat()) * 0.05f;
    }

    //-----temporary allies-----
    @Override
    public boolean isTemporaryAlly() {
        return this.dataManager.get(TEMPORARY_ALLY);
    }

    @Override
    public void setTemporaryAllyLifetime(int ticks) {
        this.dataManager.set(TEMPORARY_ALLY, ticks > 0);
        this.temporaryAllyExpiration = this.world.getTotalWorldTime() + Math.max(0, ticks);
        if (ticks > 0) {
            this.leaveHerd();
            this.herdHelper = null;
        }
    }

    //-----herding management-----
    @Override
    public boolean canDoHerding() {
        return !this.isTamed() && !this.isInvader() && this.getPhaseConfiguration().isHerder() && this.getPhaseConfiguration().getMaxHerdSize() >= 2
                && !this.getEntityData().getBoolean(OtherEntityProperties.HYPNOTIZED_SUMMON);
    }

    @Override
    public void mergeHerdWith(@NotNull ICreature other) {
        if (this.herdHelper != null && other instanceof RiftCreature creature && creature.herdHelper != null) {
            this.herdHelper.mergeWith(creature.herdHelper);
        }
    }

    @Override
    public boolean isInHerd() {
        return this.herdHelper != null && this.herdHelper.getSize() > 1;
    }

    @SuppressWarnings("BooleanMethodIsAlwaysInverted")
    public boolean isHerdLeader() {
        return this.herdHelper != null && this.herdHelper.getLeader() == this;
    }

    /**
     * solitary creatures retain normal behavior until they form a herd.
     */
    public boolean canLeadHerdBehavior() {
        return this.herdHelper == null || this.herdHelper.getLeader() == this;
    }

    @Nullable
    public RiftCreature getHerdLeader() {
        return this.herdHelper == null ? null : this.herdHelper.getLeader();
    }

    public boolean isHerdmate(@Nullable RiftCreature otherCreature) {
        if (otherCreature == null || otherCreature == this || this.herdHelper == null) {
            return false;
        }
        return this.herdHelper.contains(otherCreature);
    }

    public void leaveHerd() {
        if (this.herdHelper != null) this.herdHelper.removeMember(this);
    }

    @Nullable
    public RiftCreatureHerdHelper getHerd() {
        return this.herdHelper;
    }

    //-----properties management-----
    @Override
    @NotNull
    @SuppressWarnings("unchecked")
    public <I extends AbstractPropertyValue<?>> I getProperty(@NotNull String key) {
        if (!this.propertyValueMap.containsKey(key)) {
            throw new UnsupportedOperationException("Key " + key + " does not exist in property map for " + this.creatureType.getName() + "!");
        }
        return (I) this.propertyValueMap.get(key);
    }

    @Override
    public boolean hasProperty(@NotNull String key) {
        return this.propertyValueMap.containsKey(key);
    }

    @Override
    public <I> void setProperty(@NotNull String key, I value) {
        this.setProperty(key, value, false);
    }

    @Override
    @SuppressWarnings("unchecked")
    public <I> void setProperty(@NotNull String key, I value, boolean syncToClient) {
        //if no property exists, time to create it
        AbstractPropertyValue<I> propertyValue = (AbstractPropertyValue<I>) this.propertyValueMap.computeIfAbsent(key, _ -> {
            if (value.getClass() == Integer.class) return new IntegerPropertyValue(key, (int) value);
            else if (value.getClass() == Double.class) return new DoublePropertyValue(key, (double) value);
            else if (value.getClass() == Boolean.class) return new BooleanPropertyValue(key, (boolean) value);
            else throw new UnsupportedOperationException("Only int, double, and boolean are accepted for property values!");
        });

        if (propertyValue.getHeldClass() != value.getClass()) {
            throw new UnsupportedOperationException("Key " + key + " does not represent given value " + value + "!");
        }
        propertyValue.setValue(value);
        if (syncToClient && !this.world.isRemote) {
            NBTTagCompound properties = this.dataManager.get(PROPERTIES).copy();
            propertyValue.writeToNBT(properties);
            this.dataManager.set(PROPERTIES, properties);
        }
    }

    @Override
    public void createSwirler(@NotNull RiftSwirlerBuilder builder, @Nullable Vec3d targetPosition) {
        if (this.world.isRemote) return;
        CreatureMoveBuilder move = this.getCreatureMoves().getMoveBuilderCurrentMove();
        if (move == null) return;

        if (builder.getSpawnAtTarget()) {
            if (targetPosition == null) return;
            for (int index = 0; index < builder.getCount(); index++) {
                this.world.spawnEntity(new RiftSwirler(this, builder, move, targetPosition, Vec3d.ZERO));
            }
            return;
        }

        Vec3d origin = this.getPositionVector();
        if (builder.getSpeed() <= 1E-8D) {
            for (int index = 0; index < builder.getCount(); index++) {
                this.world.spawnEntity(new RiftSwirler(this, builder, move, origin, Vec3d.ZERO));
            }
            return;
        }
        double yaw = Math.toRadians(this.rotationYaw);
        Vec3d direction = new Vec3d(-Math.sin(yaw), 0D, Math.cos(yaw));
        EntityLivingBase target = this.getAttackTarget();
        if (this.getControllingPassenger() == null && target != null && target.isEntityAlive()) {
            Vec3d offset = target.getPositionVector().subtract(origin);
            if (offset.x * offset.x + offset.z * offset.z > 1E-8D) {
                direction = new Vec3d(offset.x, 0D, offset.z).normalize();
            }
        }

        AxisAlignedBB creatorBounds = this.getEntityBoundingBox();
        if (this.hasCollisionHitboxes()) creatorBounds = creatorBounds.union(this.getCombatBounds());
        double forwardClearance = creatorBounds.getCenter().subtract(origin).dotProduct(direction)
                + (creatorBounds.maxX - creatorBounds.minX) * 0.5D * Math.abs(direction.x)
                + (creatorBounds.maxZ - creatorBounds.minZ) * 0.5D * Math.abs(direction.z)
                + builder.getRadius() * (Math.abs(direction.x) + Math.abs(direction.z)) + 1.5D;
        origin = origin.add(direction.scale(forwardClearance));
        Vec3d sideways = new Vec3d(direction.z, 0D, -direction.x);
        for (int index = 0; index < builder.getCount(); index++) {
            double offset = (index * 2D - builder.getCount() + 1D) * (builder.getRadius() + 0.25D);
            this.world.spawnEntity(new RiftSwirler(this, builder, move, origin.add(sideways.scale(offset)), direction));
        }
    }

    //-----projectile management-----
    @Override
    public void launchProjectile(@NotNull ProjectileBuilder projectileBuilder, float velocity, float inaccuracy, float pitchOffset, float yawOffset) {
        CreatureMoveBuilder moveBuilder = this.getCreatureMoves().getUsableMoveBuilder(this.getCurrentMove());
        if (moveBuilder == null) return;

        RiftProjectile projectile = new RiftProjectile(this, projectileBuilder, moveBuilder);
        Vec3d shootVector;
        Vec3d aimPosition = this.getRiddenAimPosition();
        if (aimPosition != null && moveBuilder.getRiddenAimingType() == RiddenAimingType.RANGED) {
            shootVector = ProjectileAimUtil.getLaunchVelocity(projectile.getPositionVector(), aimPosition, velocity, projectileBuilder.getStraightFlight());
        }
        else {
            shootVector = new Vec3d(this.getLookVec().x, 0D, this.getLookVec().z).scale(16D);
        }

        shootVector = ProjectileAimUtil.applyOffsets(shootVector, pitchOffset, yawOffset);
        projectile.shoot(shootVector.x, shootVector.y, shootVector.z, velocity, inaccuracy);
        this.world.spawnEntity(projectile);
    }

    @Override
    public void launchProjectile(@NotNull ProjectileBuilder projectileBuilder, @NotNull EntityLivingBase target, float velocity, float inaccuracy, float pitchOffset, float yawOffset) {
        CreatureMoveBuilder moveBuilder = this.getCreatureMoves().getUsableMoveBuilder(this.getCurrentMove());
        if (moveBuilder == null) return;

        RiftProjectile projectile = new RiftProjectile(this, projectileBuilder, moveBuilder);
        Vec3d shootVector = ProjectileAimUtil.applyOffsets(
                ProjectileAimUtil.getLaunchVelocity(projectile.getPositionVector(), target.getEntityBoundingBox().getCenter(),
                        velocity, projectileBuilder.getStraightFlight()),
                pitchOffset, yawOffset);
        projectile.shoot(shootVector.x, shootVector.y, shootVector.z, velocity, inaccuracy);
        this.world.spawnEntity(projectile);
    }

    //-----remembered player target management-----
    public void rememberPlayerTarget(@NotNull EntityPlayer player) {
        if (player.world.isRemote || this.rememberedPlayerTargetUUIDs.contains(player.getUniqueID())) return;
        this.rememberedPlayerTargetUUIDs.add(player.getUniqueID());
    }

    @NotNull
    public List<UUID> getRememberedPlayerTargetUUIDs() {
        return List.copyOf(this.rememberedPlayerTargetUUIDs);
    }

    public boolean isRememberedPlayerTarget(@NotNull EntityPlayer player) {
        return this.rememberedPlayerTargetUUIDs.contains(player.getUniqueID());
    }

    //-----sprint management-----
    @Override
    public int getSprintCooldown() {
        return this.dataManager.get(SPRINT_COOLDOWN);
    }

    @Override
    public void setSprintCooldown(int value) {
        this.dataManager.set(SPRINT_COOLDOWN, Math.max(0, value));
    }

    @Override
    public boolean canSprintToAttack() {
        return this.sprintHelper.canSprint();
    }

    @NotNull
    public RiftCreatureSprintHelper getSprintHelper() {
        return this.sprintHelper;
    }

    @NotNull
    public RiftCreatureChargeHelper getChargeHelper() {
        return this.chargeHelper;
    }

    @Override
    public void prepareRush(double speedMultiplier, int maximumTicks) {
        this.prepareRush(speedMultiplier, maximumTicks, true);
    }

    @Override
    public void prepareRush(double speedMultiplier, int maximumTicks, boolean includeKnockback) {
        this.prepareRush(speedMultiplier, maximumTicks, includeKnockback, null);
    }

    @Override
    public void prepareRush(double speedMultiplier, int maximumTicks, boolean includeKnockback, @Nullable Consumer<ICreature> impactEffect) {
        this.prepareRush(speedMultiplier, maximumTicks, includeKnockback, true, impactEffect);
    }

    @Override
    public void prepareRush(double speedMultiplier, int maximumTicks, boolean includeKnockback, boolean stopOnImpact, @Nullable Consumer<ICreature> impactEffect) {
        this.prepareRush(speedMultiplier, maximumTicks, includeKnockback, stopOnImpact, false, impactEffect);
    }

    @Override
    public void prepareRush(double speedMultiplier, int maximumTicks, boolean includeKnockback, boolean stopOnImpact,
                            boolean straightAndLevelFlight, @Nullable Consumer<ICreature> impactEffect) {
        if (this.world.isRemote || this.getCurrentMove().isEmpty() || this.isMoveUseBlocked()) return;
        if (speedMultiplier <= 0D || maximumTicks <= 0) return;
        float heading = this.getAnimationData().getModelYaw();
        float travelYaw;
        float travelPitch = 0f;
        CreatureMoveBuilder move = this.getCreatureMoves().getMoveBuilderCurrentMove();
        float[] pitchBounds = this.getRiddenAimPitchBounds(this.getCurrentMove());
        boolean verticalTravel = move != null && move.getRiddenAimingType() == RiddenAimingType.CHARGE
                && (pitchBounds[0] != 0f || pitchBounds[1] != 0f);
        if (straightAndLevelFlight && this.isFlying()) {
            travelYaw = heading;
            verticalTravel = false;
            this.motionY = 0D;
        }
        else if (this.getControllingPassenger() instanceof EntityPlayer rider) {
            Vec3d aimPosition = this.getRiddenAimPosition();
            if (aimPosition != null) heading = rider.rotationYaw;
            travelYaw = heading;
            if (move != null && move.getRiddenAimingType() == RiddenAimingType.CHARGE && aimPosition != null) {
                Vec3d direction = aimPosition.subtract(this.getPositionVector().add(0D, 0.1D, 0D));
                if (direction.x * direction.x + direction.z * direction.z > 1E-12D) {
                    travelYaw = (float) Math.toDegrees(Math.atan2(-direction.x, direction.z));
                }
                if (verticalTravel && direction.lengthSquared() > 1E-12D) {
                    travelPitch = Math.clamp((float) Math.toDegrees(Math.atan2(-direction.y,
                            Math.hypot(direction.x, direction.z))), pitchBounds[0], pitchBounds[1]);
                }
            }
            else if (verticalTravel) travelPitch = Math.clamp(rider.rotationPitch, pitchBounds[0], pitchBounds[1]);
        }
        else {
            EntityLivingBase target = this.getAttackTarget();
            if (target != null && target.isEntityAlive()) {
                heading = (float) Math.toDegrees(Math.atan2(this.posX - target.posX, target.posZ - this.posZ));
                if (verticalTravel) {
                    travelPitch = Math.clamp((float) Math.toDegrees(Math.atan2(
                            this.posY + this.height * 0.5D - target.posY - target.height * 0.5D,
                            Math.hypot(target.posX - this.posX, target.posZ - this.posZ))), pitchBounds[0], pitchBounds[1]);
                }
            }
            travelYaw = heading;
        }
        this.rotationYaw = this.prevRotationYaw = heading;
        this.renderYawOffset = this.prevRenderYawOffset = heading;
        this.rotationYawHead = this.prevRotationYawHead = heading;
        this.rushImpactEffect = impactEffect;
        this.setRushState(new RushState(this.getCurrentMove(), speedMultiplier, maximumTicks, heading, travelYaw,
                travelPitch, verticalTravel, includeKnockback, stopOnImpact));
    }

    @Nullable
    public Consumer<ICreature> getRushImpactEffect() {
        return this.rushImpactEffect;
    }

    @Override
    public void finishMoveUse() {
        if (!this.world.isRemote) this.getCreatureMoves().finishCurrentMoveUse(this);
    }

    @NotNull
    public RushState getRushState() {
        return this.dataManager.get(RUSH_STATE);
    }

    public void setRushState(@NotNull RushState state) {
        this.dataManager.set(RUSH_STATE, state);
    }

    //-----leap management-----
    @Override
    public int getLeapCooldown() {
        return this.dataManager.get(LEAP_COOLDOWN);
    }

    @Override
    public void setLeapCooldown(int value) {
        this.dataManager.set(LEAP_COOLDOWN, Math.max(0, value));
    }

    @Override
    public boolean canLeapToAttack() {
        return this.getLeapCooldown() == 0;
    }

    public void removeLeapToAttackCooldown() {
        this.setLeapCooldown(0);
    }

    public void resetLeapToAttackCooldown() {
        this.setLeapCooldown(this.getPhaseConfiguration().getLeapCooldown());
    }

    //-----frustration management-----
    public boolean atFrustrationThreshold() {
        return this.frustration >= 100;
    }

    public boolean atPathingFrustrationInterval(int pathingTicks) {
        return pathingTicks >= 80;
    }

    public void resetFrustration() {
        this.frustration = 0;
    }

    public void addFrustration(int frustrationToAdd) {
        this.frustration = Math.min(100, this.frustration + frustrationToAdd);
    }

    public int getAttackTargetHitCount() {
        return this.attackTargetHitCount;
    }

    //-----tiredness management-----
    public void addTiredness(int value) {
        if (this.world.isRemote || value <= 0) return; //server only
        if (this.getHealth() > this.getMaxHealth() * 0.15f) return; //must be at 15% of max health or less to be tired
        this.tiredness = Math.max(0, this.tiredness + value);
    }

    //-----sleep management-----
    @Override
    public boolean getIsSleeping() {
        return this.dataManager.get(SLEEPING);
    }

    public void setIsSleeping(boolean value) {
        boolean enteringSleep = value && !this.getIsSleeping();
        this.dataManager.set(SLEEPING, value);
        if (!enteringSleep || this.world.isRemote) return;

        if (this.isEnteringPhase()) this.setProperty(PHASE_ENTRY, false, true);
        if (this.isFlying()) this.setFlying(false);
        this.getNavigator().clearPath();
        this.getCreatureMoveHelper().stopMovement();
        this.setCurrentMove("");
        this.setUseBlockBreak(false);
        this.sprintHelper.endSprint();
        this.setAttackTarget(null);
        this.pendingStaminaDrain = 0f;
        this.staminaDrainTicks = 0;
    }

    @Override
    protected boolean isMovementBlocked() {
        return this.getPhaseConfiguration().getPreventMovement() || this.getIsSleeping()
                || this.isStaggered() || RiftStunnedEffect.blocksActions(this) || super.isMovementBlocked();
    }

    public boolean isEnteringPhase() {
        return this.hasProperty(PHASE_ENTRY) && Boolean.TRUE.equals(this.getProperty(PHASE_ENTRY).getValue());
    }

    public boolean isMoveUseBlocked() {
        if (this.cometDiveHelper.isActive() || this.isBaby() || this.isEnteringPhase() || this.getPregnancyTicks() > 0) return true;
        OtherEntityProperties properties = OtherEntityProperties.get(this);
        return RiftStunnedEffect.blocksActions(this) || properties != null && properties.isSnowed();
    }

    @NotNull
    public RiftCreatureBurrowHelper getBurrowHelper() {
        return this.burrowHelper;
    }

    public void setBurrowing(boolean value) {
        this.dataManager.set(BURROWING, value);
    }

    @Override
    public boolean isBurrowing() {
        return this.dataManager.get(BURROWING);
    }

    @Override
    public boolean canBurrowToAttack(@NotNull EntityLivingBase target) {
        return !this.world.isRemote && this.getNavigationBuilder().getCanBurrow()
                && !this.isBurrowing() && !this.isBeingRidden() && !this.isLeaping() && !this.isSprinting()
                && this.onGround && target.onGround && !this.bodyTouchingLiquid() && !target.isInWater()
                && !this.getIsSleeping() && !this.isStaggered() && !this.isMoveUseBlocked() && !this.isAIDisabled()
                && this.getCurrentMove().isEmpty() && this.getStamina() > 0f && this.burrowHelper.getCooldown() == 0
                && target.world == this.world && target.isEntityAlive() && !this.isRelatedToEntity(target)
                && !this.isBreakingBlocks() && this.burrowHelper.findPath(target) != null;
    }

    @Override
    public boolean isEntityInsideOpaqueBlock() {
        return !this.isBurrowing() && super.isEntityInsideOpaqueBlock();
    }

    /**
     * Ends move effects without interrupting ordinary movement.
     * */
    public void interruptMoveUse() {
        if (!this.world.isRemote) {
            CreatureMoveStorage moves = this.getCreatureMoves();
            if (!this.getCurrentMove().isEmpty()) {
                moves.finishCurrentMoveUse(this);
                CreatureMoveBuilder move = moves.getMoveBuilderCurrentMove();
                if (move != null && !moves.hasCurrentMoveEndEffectFired()) {
                    moves.markCurrentMoveEndEffectFired();
                    if (move.getOnMoveEndEffect() != null) move.getOnMoveEndEffect().accept(this);
                }
                moves.resetCurrentMove(this);
            }
            this.setRushState(RushState.EMPTY);
            this.setUseBlockBreak(false);
        }
        this.stopRiddenAim();
    }

    public boolean isInvader() {
        return this.invasionExpiresAt > 0L && !this.isTamed();
    }

    @Override
    public void setTamed(boolean tamed) {
        super.setTamed(tamed);
        if (!tamed || this.invasionExpiresAt == 0L) return;

        this.invasionExpiresAt = 0L;
        this.invasionTarget = null;
        this.getEntityData().removeTag(RiftAvoidStinkBomb.INVASION_FLEE_AT);
        this.getEntityData().removeTag(RiftAvoidStinkBomb.INVASION_ORIGIN);
        OtherEntityProperties properties = OtherEntityProperties.get(this);
        if (properties != null) properties.setStinkBombed(false);
        this.interruptMoveUse();
        this.sprintHelper.endSprint(false);
        this.getNavigator().clearPath();
        this.setAttackTarget(null);
        this.setRevengeTarget(null);
        this.pendingStaminaDrain = 0f;
        this.staminaDrainTicks = 0;
        if (this.getLevel() > RiftGeneralConfig.creatures.maxLevel) {
            this.setLevel(RiftGeneralConfig.creatures.maxLevel);
            this.applyCreatureStats();
        }
    }

    //-----taming management-----
    public void tameCreature(@NotNull EntityPlayer player) {
        if (this.world.isRemote) return;

        this.setTamingProgress(0f);
        this.setTamedBy(player);
        PlayerJournalProperties journal = PlayerJournalProperties.get(player);
        if (journal != null) journal.discover(this.getCreatureName(), true);
        this.setAcquisitionInfo(new CreatureAcquisitionInfo(
                CreatureAcquisitionInfo.AcquisitionMethod.TAMED_FROM_WILD,
                System.currentTimeMillis() / 1000L
        ));
        this.setTameTargeting(RiftCreatureEnums.TameTargeting.ASSIST);
        this.setAttackTarget(null);
        this.setRevengeTarget(null);
        this.rememberedPlayerTargetUUIDs.clear();
        this.leaveHerd();
        this.herdHelper = null;
        this.tiredness = 0;
        this.enablePersistence();
        this.world.setEntityState(this, (byte) 7);
        this.setHealth(this.getMaxHealth());
        player.sendStatusMessage(new TextComponentTranslation("reminder.taming_finished", this.getDisplayName()), false);

        PlayerPartyProperties playerParty = PlayerPartyProperties.get(player);
        if (playerParty != null && !playerParty.addPartyMember(this)) {
            if (PlayerCreatureBoxProperties.addTamedCreature(player, this)) {
                player.sendStatusMessage(new TextComponentTranslation("gui.prift.box.tamed_to_box"), false);
            }
            else {
                player.sendStatusMessage(new TextComponentTranslation("gui.prift.box.all_full"), false);
            }
        }
    }

    public float getTamingProgress() {
        return this.dataManager.get(TAMING_PROGRESS);
    }

    public void setTamingProgress(float value) {
        this.dataManager.set(TAMING_PROGRESS, Math.clamp(value, 0f, 1f));
    }

    //exponentially reduce taming effectiveness from food
    //and tiredness from tranq bombs based on level and
    //individual taming factor
    public float getTamingEffectivenessForLevel() {
        float effectivenessForLevel = Math.max(0.25f, 1f / (1f + Math.max(0, this.getLevel() - 1) * 0.1f));
        if (this.getCreatureConfig().tameFactor != null) effectivenessForLevel *= this.getCreatureConfig().tameFactor;
        return effectivenessForLevel;
    }

    @Override
    @NotNull
    public RiftCreatureEnums.TameTargeting getTameTargeting() {
        if (this.isBaby()) return RiftCreatureEnums.TameTargeting.PASSIVE;
        return RiftCreatureEnums.TameTargeting.values()[this.dataManager.get(TAME_TARGETING)];
    }

    @Override
    public void setTameTargeting(@NotNull RiftCreatureEnums.TameTargeting value) {
        if (this.isBaby()) value = RiftCreatureEnums.TameTargeting.PASSIVE;
        if (this.getTameTargeting() != value) this.setAttackTarget(null);
        this.dataManager.set(TAME_TARGETING, (byte) value.ordinal());
    }

    public boolean getEatFromInventory() {
        return this.dataManager.get(EAT_FROM_INVENTORY);
    }

    public void setEatFromInventory(boolean value) {
        this.dataManager.set(EAT_FROM_INVENTORY, value);
    }

    @Override
    public boolean getRideOnSummon() {
        return this.dataManager.get(RIDE_ON_SUMMON);
    }

    @Override
    public void setRideOnSummon(boolean value) {
        this.dataManager.set(RIDE_ON_SUMMON, value);
    }

    //-----creature phase management-----
    @Override
    @NotNull
    public String getPhase() {
        return this.getCreatureMoves().getCreaturePhase();
    }

    @Override
    @NotNull
    public String getCurrentMovePhase() {
        return this.getCreatureMoves().getCurrentMovePhase();
    }

    @Override
    @NotNull
    public AbstractCreatureBuilder<?> getPhaseConfiguration() {
        return IRiftCreature.super.getPhaseConfiguration();
    }

    @Override
    public void setPhase(@NotNull String value) {
        CreatureMoveStorage moves = this.getCreatureMoves();
        moves.setCreatureUser(this.creatureType);
        AbstractCreatureBuilder<?> destination = moves.getMoveConfiguration(value);
        if (destination == null) throw new IllegalArgumentException("Unknown creature phase: " + value);
        if (value.equals(this.getPhase())) return;
        boolean playEntry = !this.getIsSleeping() && destination.getPhaseEntryAnimation() != null;
        if (playEntry && !this.world.isRemote && !this.getCurrentMove().isEmpty()) this.interruptMoveUse();
        this.setBreakingBlocks(false);
        moves.setCreaturePhase(value);
        this.applyCreatureTypeSettings();
        if (!this.world.isRemote) {
            float health = this.getHealth();
            float stamina = this.getStamina();
            CreatureStatsStorage stats = this.getCreatureStats();
            stats.parseStats(this.getPhaseConfiguration().getStats());
            stats.applyStatsToCreature(this);
            this.setHealth(Math.min(health, this.getMaxHealth()));
            this.setStamina(Math.min(stamina, this.getMaxStamina()));
            this.setCreatureStats(stats);
            if (playEntry || this.isEnteringPhase()) this.setProperty(PHASE_ENTRY, playEntry, true);
            this.phaseAiUpdatePending = true;
        }
    }

    @Override
    public void notifyDataManagerChange(@NotNull DataParameter<?> key) {
        super.notifyDataManagerChange(key);
        if (this.world != null && this.world.isRemote) {
            if (AGE_TICKS.equals(key)) this.ageInTicks = this.dataManager.get(AGE_TICKS);
            // Full metadata and active moves may arrive in either order, including on first tracking.
            if (CREATURE_MOVES.equals(key) || ACTIVE_MOVE.equals(key)) {
                this.getCreatureMoves().setActiveMove(this.dataManager.get(ACTIVE_MOVE));
            }
        }
        if (AGE_TICKS.equals(key) && this.creatureGear != null && this.creatureGear.getSlots() == 0 && !this.isBaby()) {
            this.creatureGear.setSize(this.getGearSlotCount());
        }
        if (PROPERTIES.equals(key) && this.world.isRemote) {
            NBTTagCompound properties = this.dataManager.get(PROPERTIES);
            for (String propertyKey : properties.getKeySet()) {
                switch (properties.getTagId(propertyKey)) {
                    case 1 -> this.setProperty(propertyKey, properties.getBoolean(propertyKey));
                    case 3 -> this.setProperty(propertyKey, properties.getInteger(propertyKey));
                    case 6 -> this.setProperty(propertyKey, properties.getDouble(propertyKey));
                }
            }
        }
        if (CREATURE_MOVES.equals(key) && !this.getPhase().equals(this.appliedPhase)) {
            this.applyCreatureTypeSettings();
            if (!this.world.isRemote) this.phaseAiUpdatePending = true;
        }
        if (FLYING.equals(key)) {
            boolean flying = this.isFlying();
            this.setNoGravity(flying);
            this.fallDistance = 0f;
            if (flying && this.onGround) {
                this.takeoffLiftTicks = 4;
                this.motionY = Math.max(this.motionY, 0.28D);
                this.onGround = false;
            }
            else if (!flying) {
                this.takeoffLiftTicks = 0;
            }
        }
    }

    //-----block break management-----
    @Override
    public boolean getUseBlockBreak() {
        return this.dataManager.get(USE_BLOCK_BREAK);
    }

    public void setUseBlockBreak(boolean value) {
        this.dataManager.set(USE_BLOCK_BREAK, value);

        if (!value) this.setBreakingBlocks(false);
    }

    /**
     * check block-breaking rules against this creature's configured tool levels.
     */
    public boolean canBreakBlock(@NotNull BlockPos blockPos) {
        IBlockState blockState = this.world.getBlockState(blockPos);
        Block block = blockState.getBlock();
        if (!block.canEntityDestroy(blockState, this.world, blockPos, this)) return false;

        //negative harvest level assumes anything can break it
        //so make sure that it got low hardness when breakin
        float hardness = blockState.getBlockHardness(this.world, blockPos);
        if (hardness < 0f) return false;
        int harvestLevel = block.getHarvestLevel(blockState);
        if (harvestLevel < 0 && hardness >= 0f && hardness <= 1f) return true;

        //search in block break level map
        Map<String, Integer> blockBreakLevels = this.getPhaseConfiguration().getBlockBreakLevelMap();
        if (blockBreakLevels == null) return false;

        for (Map.Entry<String, Integer> blockBreakEntry : blockBreakLevels.entrySet()) {
            //fences r strange
            boolean woodenFenceCheck = hardness >= 0f && blockBreakEntry.getKey().equals("axe")
                    && blockState.getMaterial() == Material.WOOD && blockState.getBlock() instanceof BlockFence;
            if ((block.isToolEffective(blockBreakEntry.getKey(), blockState) || woodenFenceCheck)
                    && blockBreakEntry.getValue() >= Math.max(0, harvestLevel)
            ) {
                return true;
            }
        }
        return false;
    }

    @NotNull
    public List<String> getBlockBreakAnimations() {
        AbstractCreatureBuilder<?> configuration = this.creatureType;
        if (!this.getPhase().isEmpty()) configuration = this.creatureType.getPhaseBuilderMaps().get(this.getPhase());
        return configuration == null ? List.of() : configuration.getBlockBreakAnimations();
    }

    public boolean isBreakingBlocks() {
        return this.dataManager.get(BREAKING_BLOCKS);
    }

    public void setBreakingBlocks(boolean value) {
        if (value == this.isBreakingBlocks()) return;
        this.dataManager.set(BREAKING_BLOCKS, value);
        if (this.world.isRemote) return;

        this.activeBlockBreakPlan.clear();
        if (value) {
            this.animData.setVariable("head_attack_pitch", CreatureLookHelper.HEAD_PITCH_MAX);
            this.animData.setVariable("head_attack_yaw", 0D);
            this.animData.setVariable("head_attack_swing", 1D);
            this.animData.setVariable("head_attack_upward", 0D);
            List<String> animations = this.getBlockBreakAnimations();
            this.animData.setVariable("chosenBlockBreak", animations.size() > 1 ? this.rand.nextInt(animations.size()) : 0);
            this.blockBreakApplied = false;
            if (!this.isBeingRidden()) {
                this.activeBlockBreakPlan.putAll(this.getCreaturePathNavigate().copyPlannedBlockBreaks());
            }
            this.sprintHelper.endSprint();
            this.getNavigator().clearPath();
            this.getCreatureMoveHelper().stopMovement();
        }
    }

    @NotNull
    private Set<BlockPos> getBreakableBlocksInFront() {
        Set<BlockPos> blocks = new HashSet<>();
        List<AnimatedBoundingBox> frontZones = this.getAnimationData().getAnimatedBoundingBoxesByTag().get("frontZone");
        if (frontZones == null) return blocks;

        for (AnimatedBoundingBox frontZone : frontZones) {
            AxisAlignedBB frontBounds = this.getAnimationData().getWorldSpaceAABB(frontZone.getName());
            if (frontBounds == null) continue;

            CreatureBlockQuery query = new CreatureBlockQuery(this, frontBounds.grow(0D, 2D, 0D));
            for (CreatureBlockQuery.Contact contact : query.collisions(frontBounds, true, null, true)) {
                BlockPos immutablePos = contact.position();
                if (!this.isBeingRidden()) {
                    BlockBreakPlanEntry planEntry = this.getBlockBreakPlan(immutablePos);
                    if (planEntry == null || this.getCreaturePathNavigate().isStandardJumpable(planEntry, contact.bounds(), query)) continue;
                }
                if (!this.getCreaturePathNavigate().isBlockBreakTemporarilyDenied(immutablePos)
                        && this.canBreakBlock(immutablePos)) {
                    blocks.add(immutablePos);
                }
            }
        }
        return blocks;
    }

    @Nullable
    private BlockBreakPlanEntry getBlockBreakPlan(@NotNull BlockPos blockPos) {
        return !this.activeBlockBreakPlan.isEmpty() ? this.activeBlockBreakPlan.get(blockPos) : this.getCreaturePathNavigate().getPlannedBlockBreak(blockPos);
    }

    public boolean hasBreakableBlocksInFront() {
        return !this.getBreakableBlocksInFront().isEmpty();
    }

    /**
     * Clears blocks in the animated front zones while respecting the planned route.
     */
    public void breakBlocksInFrontInPathing() {
        if (this.world.isRemote) return;

        CreatureNavigationBuilder navigation = this.getNavigationBuilder();
        if (this.bodyTouchingLiquid() && !navigation.getCanSwim() || !ForgeEventFactory.getMobGriefingEvent(this.world, this)) {
            return;
        }

        Set<BlockPos> breakableBlocks = this.getBreakableBlocksInFront();
        if (breakableBlocks.isEmpty()) return;

        for (BlockPos blockPos : breakableBlocks) {
            IBlockState blockState = this.world.getBlockState(blockPos);

            //hmmm
            if (this.getCreaturePathNavigate().isBlockBreakTemporarilyDenied(blockPos) || !this.canBreakBlock(blockPos)) continue;

            //event block lol
            if (!ForgeEventFactory.onEntityDestroyBlock(this, blockPos, blockState)) {
                this.getCreaturePathNavigate().markBlockBreakDenied(blockPos);
                continue;
            }

            CreatureBlockQuery.destroyBlock(this.world, blockPos, blockState);
        }
        this.getCreaturePathNavigate().invalidateBlockBreakPathCache();
    }

    //-----move use management-----
    @Override
    @NotNull
    public String getCurrentMove() {
        return this.getCreatureMoves().getCurrentMove();
    }

    public void setCurrentMove(@NotNull String name) {
        if ((this.isLeaping() || this.isBurrowing() || this.isMoveUseBlocked() || this.isBreakingBlocks()) && !name.isEmpty()) return;
        CreatureMoveStorage creatureMoveStorage = this.getCreatureMoves();
        if (!this.world.isRemote && !name.isEmpty()) {
            CreatureMoveBuilder moveBuilder = creatureMoveStorage.getUsableMoveBuilder(name);
            if (moveBuilder == null || !moveBuilder.getCanUse().apply(this)) return;
        }
        creatureMoveStorage.setCurrentMove(name);
        if (!this.world.isRemote) {
            this.setRecoilDamage(null);
            this.rushImpactEffect = null;
            // Choose before move-begin effects capture aim; playback uses this same synced variant.
            if (!name.isEmpty()) {
                List<String> animations = CreatureMoveUtil.getAnimationNames(this, this.getCurrentMovePhase(), name, null);
                int index = animations.size() > 1 ? this.rand.nextInt(animations.size()) : 0;
                this.animData.setVariable("chosenMove", index);
            }
        }
    }

    public void useMoveFromRider(@NotNull EntityPlayer rider, int moveIndex) {
        if (this.world.isRemote || this.getControllingPassenger() != rider || !this.canReceiveRiderCommands()
                || this.isLeaping() || this.isMoveUseBlocked()
        ) {
            return;
        }

        CreatureMoveStorage moveStorage = this.getCreatureMoves();
        List<ImmutablePair<String, CreatureMoveBuilder>> moves = moveStorage.getUsableMoves();
        if (moveIndex < 0 || moveIndex >= moves.size() || !moveStorage.getCurrentMove().isEmpty()) return;

        ImmutablePair<String, CreatureMoveBuilder> selectedMove = moves.get(moveIndex);
        String moveName = selectedMove.getKey();
        CreatureMoveBuilder moveBuilder = selectedMove.getValue();

        if (moveStorage.moveCurrentCooldown(moveName) > 0) return;

        if (!moveBuilder.getCanUse().apply(this)) {
            String unusableMessage = moveBuilder.getUnusableMessage();
            if (unusableMessage != null) rider.sendStatusMessage(new TextComponentString(unusableMessage), false);
            return;
        }

        boolean aimingMove = this.isRiddenAiming() && moveName.equals(this.riddenAimingMoveName);
        float attackYaw = this.getAnimationData().getModelYaw();
        if (aimingMove || !this.getCreatureLookHelper().isMeleeMove(moveBuilder)) attackYaw = rider.rotationYaw;
        this.rotationYaw = attackYaw;
        this.prevRotationYaw = attackYaw;
        this.renderYawOffset = attackYaw;
        this.prevRenderYawOffset = attackYaw;
        this.rotationYawHead = attackYaw;
        this.prevRotationYawHead = attackYaw;
        this.riddenAreaHitEntities.clear();
        this.riddenAreaAttackActive = false;
        if (aimingMove && moveBuilder.getRiddenCrosshairType() == RiddenCrosshairType.WIDE) {
            this.riddenMeleeAimReach = this.calculateRiddenMeleeAimReach(moveIndex);
            this.riddenAreaAttackActive = this.riddenMeleeAimReach > 0D;
        }
        else if (!aimingMove) {
            this.riddenAimingMoveName = "";
            this.riddenAimArea = null;
            this.riddenMeleeAimReach = 0D;
        }

        super.setAttackTarget(null);
        this.sprintHelper.endSprint();
        this.setCurrentMove(moveName);
        if (!moveStorage.getCurrentMove().equals(moveName) || !this.useStamina(moveBuilder.getStaminaCost())) {
            this.riddenAreaAttackActive = false;
            this.setCurrentMove("");
            super.setAttackTarget(null);
            return;
        }
        //An accepted attack command lets assisting creatures react before the move hits.
        if (aimingMove && this.riddenAimTarget != null) {
            Entity aimedEntity = this.riddenAimTarget.getEntity(this.world);
            if (aimedEntity instanceof MultiPartEntityPart part) aimedEntity = (Entity) part.parent;
            if (aimedEntity instanceof EntityLivingBase && !this.isRelatedToEntity(aimedEntity)) {
                this.setLastAttackedEntity(aimedEntity);
            }
        }
        CreatureMoveChargeupBuilder chargeupBuilder = moveBuilder.getMoveChargeupBuilder();
        if (chargeupBuilder != null && chargeupBuilder.getChargeType() == ChargeType.CHARGE_UP_WHILE_USE) {
            moveStorage.finishCurrentMoveChargeupPhase(this, ChargeupPhase.PREWINDUP);
        }
        if (moveBuilder.getOnMoveBeginEffect() != null) moveBuilder.getOnMoveBeginEffect().accept(this, null);
    }

    public void releaseMoveFromRider(@NotNull EntityPlayer rider) {
        if (this.world.isRemote || this.getControllingPassenger() != rider) return;
        this.getCreatureMoves().requestCurrentMoveRelease();
    }

    //-----ridden aiming management-----
    /**
     * Clamp input as well as interpolation history so excess mouse movement cannot accumulate.
     * */
    public void clampRiddenAimPitch(@NotNull EntityPlayer rider, @Nullable String moveName) {
        float[] bounds = this.getRiddenAimPitchBounds(moveName);
        rider.rotationPitch = Math.clamp(rider.rotationPitch, bounds[0], bounds[1]);
        rider.prevRotationPitch = Math.clamp(rider.prevRotationPitch, bounds[0], bounds[1]);
    }

    public float @NotNull [] getRiddenAimPitchBounds(@Nullable String moveName) {
        return this.getCreatureLookHelper().getRiddenAimPitchBounds(moveName);
    }

    @Override
    @Nullable
    public Vec3d getRiddenAimPosition() {
        if (this.riddenAimTarget != null && this.isRiddenAiming() &&
                (this.getCurrentMove().isEmpty() || this.getCurrentMove().equals(this.riddenAimingMoveName))
        ) {
            return this.riddenAimTarget.position();
        }
        return null;
    }

    /**
     * Select move targets before applying damage. Shared by ridden strike effects and
     * RiftLibrary offense hitboxes so both paths enforce the same aim and hit tracking.
     * */
    @Override
    public boolean attackEntityWithMove(@NotNull Entity entityIn) {
        if (this.isBaby() || this.isRelatedToEntity(entityIn)) return false;

        CreatureMoveBuilder creatureMoveBuilder = this.getCreatureMoves().getMoveBuilderCurrentMove();
        if (creatureMoveBuilder == null) return false;

        Entity hitEntity = entityIn instanceof MultiPartEntityPart hitboxPart ? (Entity) hitboxPart.parent : entityIn;
        Vec3d aimedPoint = null;
        if (this.getControllingPassenger() instanceof EntityPlayer
                && this.riddenAimArea != null && this.riddenAreaAttackActive
                && this.getCurrentMove().equals(this.riddenAimingMoveName)
        ) {
            if (hitEntity.getLowestRidingEntity() == this.getLowestRidingEntity()) return false;
            if (this.riddenAreaHitEntities.contains(hitEntity.getEntityId())) return false;
            Vec3d hitPosition = this.riddenAimArea.getHitPosition(HitboxBounds.of(entityIn));
            Vec3d eyes = this.getPositionEyes(1f);
            if (hitPosition == null || hitPosition.squareDistanceTo(eyes) > this.riddenMeleeAimReach * this.riddenMeleeAimReach) return false;
            for (Vec3d origin : List.of(eyes, this.riddenAimArea.origin())) {
                RayTraceResult wall = RiddenAimTrace.trace(this, origin, hitPosition);
                if (wall != null && origin.squareDistanceTo(wall.hitVec) + 1E-6D < origin.squareDistanceTo(hitPosition)) return false;
            }
            this.riddenAreaHitEntities.add(hitEntity.getEntityId());
            aimedPoint = hitPosition;
        }
        else if (this.isRiddenAiming()
                && creatureMoveBuilder.getRiddenAimingType() == RiddenAimingType.TARGETED_MELEE
                && this.getCurrentMove().equals(this.riddenAimingMoveName)
        ) {
            if (this.riddenAimTarget == null) return false;
            Entity aimedEntity = this.riddenAimTarget.getEntity(this.world);
            if (aimedEntity == null || hitEntity != aimedEntity || !this.riddenAreaHitEntities.add(hitEntity.getEntityId())) return false;
            aimedPoint = this.riddenAimTarget.position();
        }

        if (aimedPoint != null && !HitboxTicker.STRUCK_PART.isBound() && HitboxBounds.of(entityIn) instanceof HitboxBounds bounds) {
            for (RiftLibCollisionHitbox<?> part : bounds.parts()) {
                if (part.isDisabled() || !part.shape().contains(aimedPoint, entityIn.getCollisionBorderSize())) continue;
                return ScopedValue.where(HitboxTicker.STRUCK_PART, part).call(() -> this.attackEntityAsMob(entityIn));
            }
        }
        return this.attackEntityAsMob(entityIn);
    }

    @Override
    @Nullable
    public RayTraceResult getCrosshairTargets() {
        Vec3d aim = this.getRiddenAimPosition();
        if (aim == null || this.riddenAimTarget == null) return null;
        Entity target = this.riddenAimTarget.getEntity(this.world);
        if (target instanceof MultiPartEntityPart part) target = (Entity) part.parent;
        if (target != null) return new RayTraceResult(target, aim);
        if (this.riddenAimTarget.blockPosition() != null) {
            return new RayTraceResult(aim, this.riddenAimTarget.blockFace(), this.riddenAimTarget.blockPosition());
        }
        return new RayTraceResult(RayTraceResult.Type.MISS, aim, null, null);
    }

    public boolean isTargetedMeleeRiddenMove(int moveIndex) {
        List<ImmutablePair<String, CreatureMoveBuilder>> moves = this.getCreatureMoves().getUsableMoves();
        return moveIndex >= 0 && moveIndex < moves.size()
                && moves.get(moveIndex).getValue().getRiddenAimingType() == RiddenAimingType.TARGETED_MELEE;
    }

    public double calculateRiddenMeleeAimReach(int moveIndex) {
        List<ImmutablePair<String, CreatureMoveBuilder>> moves = this.getCreatureMoves().getUsableMoves();
        if (moveIndex < 0 || moveIndex >= moves.size()) return 0D;
        AbstractCreatureBuilder<?> configuration = this.creatureType;
        if (!this.getPhase().isEmpty()) configuration = this.creatureType.getPhaseBuilderMaps().get(this.getPhase());
        if (configuration == null) return 0D;
        MoveDefinition definition = configuration.getMoveDefinitions().get(moves.get(moveIndex).getKey());
        if (definition == null) return 0D;

        if (definition.moveBuilder().getRiddenHorizontalRange() > 0D) {
            return Math.hypot(definition.moveBuilder().getRiddenHorizontalRange() + this.width * 0.5D, this.height + 1D);
        }

        //for attacks with anim detection
        Vec3d origin = new Vec3d(0D, this.getEyeHeight(), 0D);
        double reach = 0D;
        for (MoveRuleBuilder rule : definition.rules()) {
            for (DetectionRule detection : rule.getDetectionRules()) {
                if (!(detection instanceof AnimatedHitboxDetectionRule animated)) continue;
                AnimatedHitboxDetectionRule.AttackPreview preview = animated.createPreview(this, null);
                if (preview == null) continue;
                for (AxisAlignedBB bounds : preview.bounds(Vec3d.ZERO, 0f)) {
                    double x = Math.max(Math.abs(bounds.minX - origin.x), Math.abs(bounds.maxX - origin.x));
                    double y = Math.max(Math.abs(bounds.minY - origin.y), Math.abs(bounds.maxY - origin.y));
                    double z = Math.max(Math.abs(bounds.minZ - origin.z), Math.abs(bounds.maxZ - origin.z));
                    reach = Math.max(reach, Math.sqrt(x * x + y * y + z * z));
                }
            }
        }
        if (reach > 0D) return reach;

        //moves without animated detection retain their declared front-zone reach
        List<AnimatedBoundingBox> frontHitZones = this.animData.getAnimatedBoundingBoxesByTag().get("frontZone");
        if (frontHitZones == null) return 0D;
        origin = this.getPositionEyes(1f);
        for (AnimatedBoundingBox hitbox : frontHitZones) {
            AxisAlignedBB bounds = this.animData.getWorldSpaceAABB(hitbox.getName());
            if (bounds != null) reach = Math.max(reach, origin.distanceTo(bounds.getCenter()) + bounds.getAverageEdgeLength() * 0.5D);
        }
        return reach;
    }

    public boolean isRiddenAimLocked() {
        CreatureMoveBuilder move = this.getCreatureMoves().getMoveBuilderCurrentMove();
        CreatureMoveChargeupBuilder charge = move == null ? null : move.getMoveChargeupBuilder();
        return move != null
                && (move.getUseLookBasedFacing() || charge != null && charge.getCanRotateWhileCharging())
                && !this.canRotateWhileCharging() && (charge == null || !charge.getCanLookWhileUsing());
    }

    /**
     * Validates and applies server aim.
     * */
    public void setRiddenAimFromRider(
            @NotNull EntityPlayer rider, int moveIndex, boolean targetlessRanged,
            @NotNull RiddenAimTarget aimTarget, @Nullable RiddenAimArea aimArea
    ) {
        if (this.world.isRemote || this.getControllingPassenger() != rider
                || RiftStunnedEffect.blocksActions(this) || RiftStunnedEffect.blocksActions(rider)) return;

        boolean areaAttackActive = this.riddenAreaAttackActive && !this.riddenAimingMoveName.isEmpty()
                && this.getCurrentMove().equals(this.riddenAimingMoveName);
        this.riddenAreaAttackActive = areaAttackActive;
        List<ImmutablePair<String, CreatureMoveBuilder>> moves = this.getCreatureMoves().getUsableMoves();
        if (moveIndex < 0 || moveIndex >= moves.size()) return;
        ImmutablePair<String, CreatureMoveBuilder> selectedMove = moves.get(moveIndex);
        RiddenAimingType aimingType = selectedMove.getValue().getRiddenAimingType();
        if (aimingType == null) return;

        //keep the executing attack associated with its aim until it finishes.
        if (areaAttackActive && !selectedMove.getKey().equals(this.riddenAimingMoveName)) return;

        //capture melee reach when aiming starts or changes moves, retain it during an attack
        if (!areaAttackActive && (!this.isRiddenAiming() || !selectedMove.getKey().equals(this.riddenAimingMoveName))) {
            this.riddenMeleeAimReach = aimingType == RiddenAimingType.TARGETED_MELEE ? this.calculateRiddenMeleeAimReach(moveIndex) : 0D;
        }

        //remove target components unsupported by the aiming type and limit the endpoint distance
        Vec3d riderEyes = rider.getPositionEyes(1f);
        if (targetlessRanged && aimingType != RiddenAimingType.RANGED && aimingType != RiddenAimingType.CHARGE) return;
        if (targetlessRanged) {
            aimTarget = new RiddenAimTarget(-1, aimTarget.position(), null, null);
        }
        else if (aimingType != RiddenAimingType.TARGETED_MELEE) {
            aimTarget = new RiddenAimTarget(aimTarget.entityId(), aimTarget.position(), null, null);
        }
        if (aimTarget.position().squareDistanceTo(riderEyes) > 6400D) return;

        //validate the wide crosshair's origin, direction, proportions, and alignment with the endpoint
        if (aimArea != null) {
            if (selectedMove.getValue().getRiddenCrosshairType() != RiddenCrosshairType.WIDE
                    || aimArea.origin().squareDistanceTo(this.getPositionEyes(1f)) > 256D
                    || aimArea.forward().lengthSquared() <= 0.99D || aimArea.forward().lengthSquared() >= 1.01D
                    || aimArea.horizontalSlope() <= 0D || aimArea.horizontalSlope() > 1D
                    || aimArea.verticalSlope() <= 0D || aimArea.verticalSlope() > 1D
                    || Math.abs(aimArea.horizontalSlope() / aimArea.verticalSlope()
                    - RiddenAimArea.HORIZONTAL_SCREEN_RADIUS / RiddenAimArea.VERTICAL_SCREEN_RADIUS) >= 1E-6D
                    || aimArea.forward().dotProduct(aimTarget.position().subtract(aimArea.origin()).normalize()) <= 0.98D
            ) {
                return;
            }
        }
        //a locked pose retains its captured target, while an executing area's selection follows the camera
        if (this.isRiddenAimLocked()) {
            if (aimArea != null && areaAttackActive) this.riddenAimArea = aimArea;
            return;
        }

        //Charge aim retains the camera endpoint; movement collisions stop the rush.
        //Clip other targeted aim to intervening blocks.
        Vec3d creatureAimOrigin = this.getPositionEyes(1f);
        if (selectedMove.getValue().getRiddenAimLocator() != null) {
            Vec3d source = this.getCreatureLookHelper().getSourceLocatorPosition(selectedMove.getValue().getRiddenAimLocator(), 1f);
            if (source != null) creatureAimOrigin = source;
        }
        RayTraceResult creatureBlockHit = null;
        if (!targetlessRanged && aimingType != RiddenAimingType.CHARGE) {
            creatureBlockHit = RiddenAimTrace.trace(this, creatureAimOrigin, aimTarget.position());
        }
        if (creatureBlockHit != null
                && creatureAimOrigin.squareDistanceTo(creatureBlockHit.hitVec) + 1E-6D < creatureAimOrigin.squareDistanceTo(aimTarget.position())
        ) {
            if (aimingType == RiddenAimingType.TARGETED_MELEE) {
                aimTarget = new RiddenAimTarget(-1, creatureBlockHit.hitVec, creatureBlockHit.getBlockPos(), creatureBlockHit.sideHit);
            }
            else {
                aimTarget = new RiddenAimTarget(-1, creatureBlockHit.hitVec, null, null);
            }
        }

        //enforce melee reach, reject invalid entity targets, and give valid entities priority over blocks
        Entity aimedEntity = aimTarget.getEntity(this.world);
        double reachWithNetworkTolerance = this.riddenMeleeAimReach + 0.25D;
        boolean meleeAimOutOfRange = aimingType == RiddenAimingType.TARGETED_MELEE
                && aimTarget.position().squareDistanceTo(creatureAimOrigin) > reachWithNetworkTolerance * reachWithNetworkTolerance;
        if (meleeAimOutOfRange) {
            aimTarget = new RiddenAimTarget(-1, aimTarget.position(), null, null);
        }
        else if (aimedEntity == null || aimedEntity == this || aimedEntity == rider || aimedEntity.getDistanceSq(this) > 6400D) {
            aimTarget = new RiddenAimTarget(-1, aimTarget.position(), aimTarget.blockPosition(), aimTarget.blockFace());
        }
        else {
            aimTarget = new RiddenAimTarget(aimTarget.entityId(), aimTarget.position(), null, null);
        }

        //keep a block face only when its block is in range and contains the aim endpoint
        if (aimTarget.blockPosition() == null) {
            aimTarget = new RiddenAimTarget(aimTarget.entityId(), aimTarget.position(), null, null);
        }
        else {
            IBlockState targetBlockState = this.world.getBlockState(aimTarget.blockPosition());
            AxisAlignedBB targetBlockBounds = targetBlockState.getCollisionBoundingBox(this.world, aimTarget.blockPosition());
            boolean targetBlockOutOfRange = aimTarget.blockPosition().distanceSq(riderEyes.x, riderEyes.y, riderEyes.z) > 6400D;
            boolean aimMissesTargetBlock = targetBlockBounds == null
                    || !targetBlockBounds.offset(aimTarget.blockPosition()).grow(0.01D).contains(aimTarget.position());
            if (targetBlockOutOfRange || aimMissesTargetBlock) {
                aimTarget = new RiddenAimTarget(aimTarget.entityId(), aimTarget.position(), null, null);
            }
        }

        //apply the validated aim
        this.riddenAimingMoveName = selectedMove.getKey();
        this.riddenAimTarget = aimTarget;
        this.riddenAimArea = aimArea;
        this.setRiddenAimActive(true);
    }

    /**
     * Applies local aim immediately.
     * */
    public void setRiddenAimingFromClient(@NotNull RiddenAimTarget aimTarget, int moveIndex, boolean leapAim) {
        if (!this.world.isRemote || this.isRiddenAimLocked()) return;
        //leaping
        if (leapAim) {
            if (!(this.getControllingPassenger() instanceof EntityPlayer rider) || !this.getCreatureMoveHelper().getLeapHelper().canChargeRiddenLeap(rider)) return;
            this.riddenAimTarget = aimTarget;
            this.riddenAimingMoveName = "";
            this.setRiddenAimActive(true);
        }
        //using a move
        else {
            List<ImmutablePair<String, CreatureMoveBuilder>> moves = this.getCreatureMoves().getUsableMoves();
            if (moveIndex < 0 || moveIndex >= moves.size()) return;
            this.riddenAimTarget = aimTarget;
            this.riddenAimingMoveName = moves.get(moveIndex).getKey();
            this.setRiddenAimActive(true);
        }
    }

    /**
     * Ends aiming logic, works on both sides
     * */
    public void stopRiddenAim() {
        this.setRiddenAimActive(false);
        this.riddenAimTarget = null;
        boolean matchingMove = !this.riddenAimingMoveName.isEmpty() && this.getCurrentMove().equals(this.riddenAimingMoveName);
        this.riddenAreaAttackActive = this.riddenAreaAttackActive && matchingMove;
        //Keep an executing area's selection and reach when its rider releases aim.
        //The client retains the move name until its matching animation finishes.
        if (!matchingMove || !this.world.isRemote && !this.riddenAreaAttackActive) {
            this.riddenAimingMoveName = "";
            this.riddenAimArea = null;
            this.riddenMeleeAimReach = 0D;
        }
    }

    public boolean isRiddenAiming() {
        return this.dataManager.get(RIDDEN_AIMING);
    }

    private void setRiddenAimActive(boolean active) {
        this.dataManager.set(RIDDEN_AIMING, active);
    }

    public int getRiddenSwimDirection() {
        return this.dataManager.get(RIDDEN_SWIM_DIRECTION);
    }

    public void setRiddenSwimDirection(int direction) {
        this.dataManager.set(RIDDEN_SWIM_DIRECTION, Math.clamp(direction, -1, 1));
    }

    //-----stamina use management-----
    //getting stamina cost excempts special modifiers: only base stamina stat matters
    private float getStaminaCost(float nominalMaximumFraction) {
        if (nominalMaximumFraction <= 0f) return 0f;
        return nominalMaximumFraction * 100f;
    }

    public boolean useStamina(float nominalMaximumFraction) {
        if (nominalMaximumFraction < 0f) return false;
        if (this.isInvader()) return true;
        float staminaCost = this.getStaminaCost(nominalMaximumFraction);
        if (staminaCost <= 0f) return true;
        if (this.isStaggered() || this.getStamina() <= 0f) return false;

        this.setStamina(this.getStamina() - staminaCost);
        this.setStaminaRegenDelay(STAMINA_REGEN_DELAY_TICKS);
        return true;
    }

    public boolean isStaggered() {
        return this.dataManager.get(STAGGERED);
    }

    //-----navigation management-----
    @NotNull
    public CreatureNavigationBuilder getNavigationBuilder() {
        return this.getPhaseConfiguration().getNavigation();
    }

    public boolean isInSwimmableBlock() {
        return this.isSwimmableBlockAt(this.posY + this.height * 0.5D);
    }

    private boolean isSwimmableBlockAt(double y) {
        CreatureNavigationBuilder navigation = this.getNavigationBuilder();
        return navigation.getCanSwim() && RiftUtil.blockMatchesWhitelist(
                this.world.getBlockState(new BlockPos(this.posX, y, this.posZ)), navigation.getSwimmingBlockWhitelist()
        );
    }

    public boolean isFlopping() {
        CreatureNavigationBuilder navigation = this.getNavigationBuilder();
        return navigation.getCanSwim() && !navigation.getCanWalk() && !navigation.getCanFly() && (navigation.getCanFlopAround() || this.getPhaseConfiguration().getFlopOnLand()) && !this.isInSwimmableBlock();
    }

    @Override
    public boolean isFlying() {
        return this.dataManager.get(FLYING);
    }

    public void setFlying(boolean value) {
        boolean shouldFly = value && this.getNavigationBuilder().getCanFly();
        boolean wasFlying = this.isFlying();
        this.dataManager.set(FLYING, shouldFly);
        this.setNoGravity(shouldFly);
        this.fallDistance = 0f;
        this.aiLandingRequested = false;
        this.aiLandingAttemptTicks = 0;
        if (shouldFly != wasFlying) {
            this.getNavigator().clearPath();
            if (shouldFly) {
                this.deckRestOrigin = null;
                this.aiAirborneTicksRemaining = this.rand.nextInt(1200, 2401);
                if (this.onGround) {
                    this.takeoffLiftTicks = 4;
                    this.motionY = Math.max(this.motionY, 0.28D);
                    this.onGround = false;
                }
            }
            else {
                this.takeoffLiftTicks = 0;
                this.aiGroundRestTicks = this.rand.nextInt(60, 161);
            }
        }
    }

    public boolean isAiLandingRequested() {
        return this.aiLandingRequested;
    }

    @NotNull
    public RiftCreaturePathNavigate getCreaturePathNavigate() {
        return (RiftCreaturePathNavigate) this.navigator;
    }

    @NotNull
    public RiftCreatureMoveHelperBase getCreatureMoveHelper() {
        return (RiftCreatureMoveHelperBase) this.moveHelper;
    }

    //just indicate that it is indeed leaping, meant to sync w client of course
    public void setLeaping(boolean value) {
        this.dataManager.set(LEAPING, value);
    }

    //client friendly query for leaping
    public boolean isLeaping() {
        return this.world.isRemote ? this.dataManager.get(LEAPING) : this.getCreatureMoveHelper().isLeaping();
    }

    public boolean isUnableToPathToTarget() {
        return this.unableToPathToTarget;
    }

    public void setUnableToPathToTarget(boolean unableToPathToTarget) {
        this.unableToPathToTarget = unableToPathToTarget;
    }

    @Nullable
    public BlockPos findNearestLandBlock(double detectRange, boolean onlyInFront) {
        double bodyYPos;
        if (this instanceof RiftCreatureHitboxed hitboxedCreature && hitboxedCreature.getMultiHitboxList().hasCollisionHitboxByName("body")) {
            bodyYPos = hitboxedCreature.getMultiHitboxList().getCollisionHitboxByName("body").getEntityBoundingBox().minY;
        }
        else bodyYPos = this.posY;

        int horizontalDetectBound = (int) Math.ceil(detectRange / 2D);
        int minimumY = MathHelper.floor(bodyYPos) - 1;
        int maximumY = MathHelper.floor(bodyYPos) + 1;
        if (this.isInSwimmableBlock() || this.world.containsAnyLiquid(this.getEntityBoundingBox())) {
            // A swimmer's feet can remain below the bank while its body reaches the surface.
            maximumY = MathHelper.ceil(this.getEntityBoundingBox().maxY) + 1;
        }
        BlockPos closest = null;
        double closestDistanceSq = Double.MAX_VALUE;
        BlockPos.MutableBlockPos posToTest = new BlockPos.MutableBlockPos();
        for (int x = -horizontalDetectBound; x <= horizontalDetectBound; x++) {
            for (int y = minimumY; y <= maximumY; y++) {
                for (int z = -horizontalDetectBound; z <= horizontalDetectBound; z++) {
                    posToTest.setPos(this.posX + x, y, this.posZ + z);
                    if (this.world.getBlockState(posToTest).getMaterial() != Material.AIR
                            || !this.world.getBlockState(posToTest.down()).getMaterial().isSolid()) {
                        continue;
                    }

                    double landingX = posToTest.getX() + 0.5D;
                    double landingZ = posToTest.getZ() + 0.5D;
                    if (onlyInFront) {
                        double displacementX = landingX - this.posX;
                        double displacementZ = landingZ - this.posZ;
                        double forwardX = Math.sin(-Math.toRadians(this.rotationYaw));
                        double forwardZ = Math.cos(Math.toRadians(this.rotationYaw));
                        if (displacementX * forwardX + displacementZ * forwardZ <= 0D) continue;
                    }

                    double distanceSq = this.getDistanceSq(landingX, posToTest.getY(), landingZ);
                    if (distanceSq >= closestDistanceSq) continue;

                    AxisAlignedBB shoreBounds = this.getEntityBoundingBox().offset(
                            landingX - this.posX,
                            posToTest.getY() - this.getEntityBoundingBox().minY,
                            landingZ - this.posZ
                    );
                    if (this.world.collidesWithAnyBlock(shoreBounds)) continue;

                    closest = posToTest.toImmutable();
                    closestDistanceSq = distanceSq;
                }
            }
        }
        return closest;
    }

    public boolean tryMoveOntoShore(@NotNull BlockPos shorePos) {
        double landingX = shorePos.getX() + 0.5D;
        double landingZ = shorePos.getZ() + 0.5D;
        double shoreReach = (this.width + 1D) * 0.5D + 1E-4D;
        if (Math.abs(landingX - this.posX) > shoreReach || Math.abs(landingZ - this.posZ) > shoreReach) return false;
        if (this.world.getBlockState(shorePos).getMaterial() != Material.AIR
                || !this.world.getBlockState(shorePos.down()).getMaterial().isSolid()) return false;

        AxisAlignedBB landingBounds = this.getEntityBoundingBox().offset(
                landingX - this.posX,
                shorePos.getY() - this.getEntityBoundingBox().minY,
                landingZ - this.posZ
        );
        if (this.world.collidesWithAnyBlock(landingBounds)) return false;

        this.setPosition(landingX, shorePos.getY(), landingZ);
        return true;
    }

    public boolean canRotateWhileCharging() {
        CreatureMoveStorage moves = this.getCreatureMoves();
        CreatureMoveBuilder move = moves.getMoveBuilderCurrentMove();
        CreatureMoveChargeupBuilder charge = move == null ? null : move.getMoveChargeupBuilder();
        return charge != null && charge.getCanRotateWhileCharging()
                && (moves.currentMoveMatches(this.getCurrentMove(), ChargeupPhase.PREWINDUP)
                || moves.currentMoveMatches(this.getCurrentMove(), ChargeupPhase.WINDUP));
    }

    public boolean isMovementLocked() {
        if (this.isEnteringPhase()) return true;
        if (this.getPhaseConfiguration().getPreventMovement()
                && !(this.getRushState().move().equals(this.getCurrentMove())
                && this.getCreatureMoves().currentMoveMatches(this.getCurrentMove(), ChargeupPhase.RELEASING))) return true;
        CreatureMoveBuilder move = this.getCreatureMoves().getMoveBuilderCurrentMove();
        return !this.isMoveUseBlocked() && move != null && move.getPreventMovement();
    }

    @Override
    public void move(MoverType type, double x, double y, double z) {
        if (this.isBurrowing()) return;
        if (this.isBoxSitting() || this.isBreakingBlocks()) {
            x = 0D;
            z = 0D;
            this.motionX = 0D;
            this.motionZ = 0D;
        }
        if (this.isMovementLocked()) {
            this.stopLockedMovement();
            return;
        }
        float previousStepHeight = this.stepHeight;
        if (type == MoverType.SELF && (x != 0D || z != 0D) && this.isInWater() && !this.noClip
                && this.getNavigationBuilder().getCanWalk() && this.getCurrentMove().isEmpty() && !this.isLeaping()
                && (y >= 0D || !this.isInSwimmableBlock())
        ) {
            BlockPos.MutableBlockPos water = new BlockPos.MutableBlockPos();
            for (int level = MathHelper.floor(this.posY + this.height * 0.5D); level >= MathHelper.floor(this.posY); level--) {
                water.setPos(this.posX, level, this.posZ);
                if (this.world.getBlockState(water).getMaterial() != Material.WATER) continue;
                double rise = level + 1D - this.posY;
                if (this.world.getBlockState(water.up()).getMaterial() == Material.AIR) rise += previousStepHeight;
                this.stepHeight = Math.max(previousStepHeight, Math.nextUp((float) rise));
                this.onGround = true;
                break;
            }
        }
        super.move(type, x, y, z);
        this.stepHeight = previousStepHeight;
        this.enforceCreatureBoxRange();
    }

    @Override
    public boolean isOnLadder() {
        return (this.moveHelper instanceof RiftCreatureMoveHelperBase helper && helper.getClimbHelper().isClimbing()) || super.isOnLadder();
    }

    @Override
    public void travel(float strafe, float vertical, float forward) {
        if (this.cometDiveHelper.isActive() || this.isBurrowing()) {
            this.motionX = 0D;
            this.motionY = 0D;
            this.motionZ = 0D;
            this.fallDistance = 0f;
            return;
        }
        this.getCreatureMoveHelper().getClimbHelper().updateClimbing(0f, 0f);
        if (this.isBoxSitting() || this.isBreakingBlocks()) {
            this.getNavigator().clearPath();
            this.getCreatureMoveHelper().stopMovement();
            this.motionX = 0D;
            this.motionZ = 0D;
            if (this.isInSwimmableBlock() || this.isFlying()) {
                this.motionY = 0D;
                return;
            }
            super.travel(0f, 0f, 0f);
            return;
        }
        if (this.isMovementLocked()) {
            this.getNavigator().clearPath();
            this.getCreatureMoveHelper().stopMovement();
            this.stopLockedMovement();
            return;
        }
        boolean riddenMoveActive = this.isBeingRidden() && !this.getCurrentMove().isEmpty();
        if (this.chargeHelper.updateCharge(RiftCreatureChargeHelper.UpdatePhase.TRAVEL)) {
            if (this.isInSwimmableBlock() || this.isFlying()) {
                if (!this.getRushState().verticalTravel()) this.motionY = 0D;
                this.move(MoverType.SELF, this.motionX, this.motionY, this.motionZ);
                return;
            }
            float previousStepHeight = this.stepHeight;
            if (!this.getRushState().stopOnImpact()) this.stepHeight = 1f;
            super.travel(0f, 0f, 0f);
            this.stepHeight = previousStepHeight;
            return;
        }

        //make sure staggering and ridden moves cannot retain walking input
        if (this.isStaggered() || RiftStunnedEffect.blocksActions(this) || riddenMoveActive) {
            strafe = 0;
            forward = 0;
            vertical = 0;
            this.setAIMoveSpeed(0f);
            this.setMoveForward(0f);
            this.moveVertical = 0f;
            this.setMoveStrafing(0f);
        }

        boolean useStandardTravel = true;
        this.sprintHelper.updateSprint(RiftCreatureSprintHelper.UpdatePhase.TRAVEL);

        //move when riding and saddled
        if (this.isBeingRidden() && this.riderCanControl() && this.getControllingPassenger() instanceof EntityPlayer playerController) {
            strafe = playerController.moveStrafing * 0.5f;
            forward = playerController.moveForward;
            //slow down when going backwards
            if (forward < 0) forward *= 0.5f;
            this.stepHeight = 1f;
            this.jumpMovementFactor = this.getAIMoveSpeed() * 0.1f;
            float moveSpeed = (float) Math.max(0, this.getEntityAttribute(SharedMonsterAttributes.MOVEMENT_SPEED).getAttributeValue());
            if (this.isSprinting()) moveSpeed *= 1.75f;
            this.setAIMoveSpeed(moveSpeed);

        }
        else if (!this.isBeingRidden()) {
            this.stepHeight = this.isPlatformEquipped() ? 1f : 0.5f;
            this.jumpMovementFactor = 0.02f;
        }

        if (this.getCreatureMoveHelper().getLeapHelper().updateLeap(RiftCreatureLeapHelper.UpdatePhase.TRAVEL)) {
            useStandardTravel = false;
        }

        boolean riddenGroundMovement = this.isBeingRidden() && this.riderCanControl() && (forward != 0f || strafe != 0f);
        if (useStandardTravel) {
            CreatureNavigationBuilder navigation = this.getNavigationBuilder();
            // The animated body can clear the water before the feet can reach the bank.
            if (navigation.getCanWalk() && riddenGroundMovement && forward > 0f
                    && (this.bodyTouchingLiquid() || this.world.containsAnyLiquid(this.getEntityBoundingBox()))) {
                BlockPos shorePos = this.findNearestLandBlock(this.width * 2D, true);
                if (shorePos != null) this.tryMoveOntoShore(shorePos);
            }
            if (this.isInSwimmableBlock()) {
                if (!this.isServerWorld() && !this.canPassengerSteer()) return;
                if (this.isBeingRidden() && this.riderCanControl() && this.getControllingPassenger() instanceof EntityPlayer rider) {
                    vertical = this.getRiddenSwimDirection();
                    if (this.isSprinting()) {
                        double pitch = Math.toRadians(rider.rotationPitch);
                        vertical -= (float) (Math.sin(pitch) * forward);
                        forward *= (float) Math.cos(pitch);
                    }
                }
                if (this.getAIMoveSpeed() <= 0f || strafe == 0f && forward == 0f) {
                    this.motionX = 0D;
                    this.motionZ = 0D;
                }
                if (this.getAIMoveSpeed() <= 0f || vertical == 0f) this.motionY = 0D;
                this.moveRelative(strafe, vertical, forward, this.getAIMoveSpeed() * 0.1f);
                // Keep the midpoint submerged so the rider can descend immediately at the surface.
                if (this.motionY > 0D) {
                    double midpoint = this.posY + this.height * 0.5D;
                    double surface = Math.floor(midpoint) + 1D;
                    if (midpoint + this.motionY >= surface && !this.isSwimmableBlockAt(surface)) {
                        this.motionY = Math.max(0D, surface - midpoint - 1E-4D);
                    }
                }
                this.move(MoverType.SELF, this.motionX, this.motionY, this.motionZ);
                //no jumping upon breaching
                if (this.motionY > 0D && !this.isInSwimmableBlock()) this.motionY = 0D;
                this.motionX *= 0.9D;
                this.motionY *= 0.9D;
                this.motionZ *= 0.9D;
                return;
            }
            if (this.isFlying()) {
                if (!this.isServerWorld() && !this.canPassengerSteer()) return;
                if (this.isBeingRidden() && this.riderCanControl() && this.getControllingPassenger() instanceof EntityPlayer rider) {
                    vertical = this.getRiddenSwimDirection();
                    if (this.isSprinting()) {
                        double pitch = Math.toRadians(Math.clamp(rider.rotationPitch, -45f, 45f));
                        vertical -= (float) (Math.sin(pitch) * forward);
                        forward *= (float) Math.cos(pitch);
                    }
                }
                if (this.getAIMoveSpeed() <= 0f || strafe == 0f && forward == 0f) {
                    this.motionX = 0D;
                    this.motionZ = 0D;
                }
                if ((this.getAIMoveSpeed() <= 0f || vertical == 0f) && this.takeoffLiftTicks <= 0) {
                    this.motionY = 0D;
                }
                float groundFriction = 0.91f * 0.6f;
                float moveFriction = this.getAIMoveSpeed() * (0.16277136f / (groundFriction * groundFriction * groundFriction));
                this.moveRelative(strafe, vertical, forward, moveFriction);
                this.move(MoverType.SELF, this.motionX, this.motionY, this.motionZ);
                if (!this.world.isRemote && this.isBeingRidden() && this.takeoffLiftTicks <= 0
                        && this.getRiddenSwimDirection() < 0 && this.onGround) {
                    this.setFlying(false);
                }
                this.motionX *= groundFriction;
                this.motionY *= groundFriction;
                this.motionZ *= groundFriction;
                return;
            }
            if (!navigation.getCanWalk() && !navigation.getCanFly()) {
                strafe = 0f;
                forward = 0f;
                vertical = 0f;
            }
            // A swimmer entering from above must be able to sink until its midpoint reaches the water.
            if (this.bodyTouchingLiquid() && !this.isSwimmableBlockAt(this.posY)) {
                this.motionY = Math.min(this.motionY + 0.1D, 0.1D);
            }

            this.getCreatureMoveHelper().getClimbHelper().updateClimbing(strafe, forward);

            super.travel(strafe, vertical, forward);
        }
    }

    public boolean riderCanControl() {
        return this.canReceiveRiderCommands() && !this.getPhaseConfiguration().getPreventMovement();
    }

    private void stopLockedMovement() {
        this.motionX = 0D;
        this.motionY = 0D;
        this.motionZ = 0D;
        AxisAlignedBB bounds = this.getEntityBoundingBox();
        AxisAlignedBB probe = new AxisAlignedBB(
                bounds.minX + 1E-5D, bounds.minY - 0.001D, bounds.minZ + 1E-5D,
                bounds.maxX - 1E-5D, bounds.minY + 1E-5D, bounds.maxZ - 1E-5D
        );
        this.onGround = this.world.getCollisionBoxes(this, probe).stream()
                .anyMatch(collision -> collision.maxY <= bounds.minY + 1E-5D && collision.intersects(probe));
        this.collidedHorizontally = false;
        this.collidedVertically = this.onGround;
        this.collided = this.onGround;
    }

    /**
     * Stationary phases still accept move commands, including moves that leave that phase.
     * */
    public boolean canReceiveRiderCommands() {
        return this.getControllingPassenger() != null && this.isSaddled() && !this.getIsSleeping() && !this.isStaggered()
                && !RiftStunnedEffect.blocksActions(this)
                && !(this.getControllingPassenger() instanceof EntityLivingBase rider && RiftStunnedEffect.blocksActions(rider))
                && !this.isBreakingBlocks() && this.getCreatureMoves().getCurrentMove().isEmpty();
    }

    @Nullable
    public BlockPos getCreatureBoxHome() {
        return this.creatureBoxHome;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public boolean isGlowing() {
        return super.isGlowing() || this.world.isRemote && CreatureBoxRangeRenderer.isHighlighted(this);
    }

    public void setCreatureBoxHome(@Nullable BlockPos position) {
        this.creatureBoxHome = position == null ? null : position.toImmutable();
        this.creatureBoxRange = null;
        this.deckRestOrigin = null;
        this.nextDeckSearchTick = 0L;
    }

    @Nullable
    public CreatureBoxRange getDeploymentRange() {
        if (this.getDeploymentType() != RiftCreatureEnums.CreatureDeployment.BASE || this.creatureBoxHome == null) return null;
        // Path searches check many nodes in the same tick. Reacquire moving ships after unload/reload.
        if (this.creatureBoxRange == null
                || this.creatureBoxRange.ship() != null && this.creatureBoxRangeTick != this.world.getTotalWorldTime()) {
            this.creatureBoxRange = CreatureBoxRange.at(this.world, this.creatureBoxHome);
            this.creatureBoxRangeTick = this.world.getTotalWorldTime();
        }
        return this.creatureBoxRange;
    }

    public boolean isWithinDeploymentRange(double x, double y, double z) {
        CreatureBoxRange range = this.getDeploymentRange();
        if (range == null) return true;
        double radius = this.width * 0.5D;
        AxisAlignedBB body = new AxisAlignedBB(x - radius, y, z - radius, x + radius, y + this.height, z + radius);
        return range.contains(range.toLocal(body));
    }

    public void enforceCreatureBoxRange() {
        if (this.world.isRemote || this.creatureBoxHome == null) return;
        CreatureBoxRange range = this.getDeploymentRange();
        if (range == null) return;
        if (this.isBeingRidden()) this.removePassengers();
        if (this.isWithinDeploymentRange(this.posX, this.posY, this.posZ)) return;
        this.getNavigator().clearPath();
        this.getCreatureMoveHelper().stopMovement();
        this.motionX = 0D;
        this.motionY = 0D;
        this.motionZ = 0D;
        this.fallDistance = 0f;
        if (range.ship() != null && this.world.getTotalWorldTime() < this.nextDeckSearchTick) return;
        Vec3d destination = null;
        boolean swimming = false;
        boolean flying = false;
        if (range.ship() != null && this.getNavigationBuilder().getCanSwim()) {
            destination = range.findWorldPosition(this, this.creatureBoxHome, Material.WATER, false);
            swimming = destination != null;
        }
        if (destination == null && (range.ship() == null || this.getNavigationBuilder().getCanWalk())) {
            destination = CreatureBoxTileEntity.findStandingPosition(this, range, this.creatureBoxHome);
        }
        if (destination == null && range.ship() != null && this.getNavigationBuilder().getCanFly()) {
            destination = range.findWorldPosition(this, this.creatureBoxHome, Material.AIR, false);
            flying = destination != null;
        }
        if (destination == null) {
            // A clamped point in a flying base's range can be in midair.
            if (range.ship() != null) {
                this.nextDeckSearchTick = this.world.getTotalWorldTime() + 20L;
                return;
            }
            AxisAlignedBB bounds = range.bounds();
            double radius = this.width * 0.5D + 0.01D;
            destination = new Vec3d(Math.clamp(this.posX, bounds.minX + radius, bounds.maxX - radius),
                    Math.clamp(this.posY, Math.max(0D, bounds.minY), Math.min(256D, bounds.maxY) - this.height),
                    Math.clamp(this.posZ, bounds.minZ + radius, bounds.maxZ - radius));
        }
        this.setPositionAndUpdate(destination.x, destination.y, destination.z);
        if (range.ship() != null) {
            // Ground contact clears Valkyrium's residual carrier velocity only on a deck landing.
            this.onGround = !swimming && !flying;
            if (this.isFlying() != flying) {
                this.setFlying(flying);
                if (this.onGround) this.deckRestOrigin = range.toWorld(new Vec3d(this.creatureBoxHome));
            }
            this.velocityChanged = true;
            this.prevPosX = this.lastTickPosX = destination.x;
            this.prevPosY = this.lastTickPosY = destination.y;
            this.prevPosZ = this.lastTickPosZ = destination.z;
        }
    }

    //nonhitboxed creatures use their main body
    public boolean bodyTouchingLiquid() {
        return this.isInWater() || this.isInLava();
    }

    //-----nocturnalism management-----
    public boolean isNocturnalDaytime() {
        return this.dataManager.get(NOCTURNAL_DAYTIME);
    }

    public boolean isNocturnalSleepPosition(@NotNull BlockPos position) {
        return this.getPhaseConfiguration().getIsNocturnal() && this.world.isDaytime()
                && position.getY() >= this.world.getSeaLevel() && this.world.canSeeSky(position);
    }

    private void setNocturnalDaytime(boolean value) {
        this.dataManager.set(NOCTURNAL_DAYTIME, value);
    }

    @Override
    @NotNull
    public String getCreatureName() {
        return this.creatureType.getName();
    }

    @Override
    @Nullable
    public AbstractCreatureBuilder<?> getPhaseConfiguration(@NotNull String phase) {
        if (phase.isEmpty()) return this.creatureType;
        return this.creatureType.getPhaseBuilderMaps().get(phase);
    }

    //-----IRiftCreature boilerplate stuff-----
    @Override
    @NotNull
    public RiftCreatureBuilder getCreatureType() {
        return this.creatureType;
    }

    @Override
    public void playSound(@Nullable SoundEvent sound, @NotNull SoundCategory category, float volume, float pitch) {
        Vec3d position = this.getPositionVector();
        this.getEntityWorld().playSound(null, position.x, position.y, position.z, sound, category, volume, pitch);
    }

    @Override
    public boolean hasCollisionHitboxes() {
        return false;
    }

    @Override
    public double[] getSize() {
        return new double[]{this.width, this.height};
    }

    @Override
    public boolean hasAttackGeometry(@NotNull AttackGeometry geometry) {
        return switch (geometry) {
            case HitboxTagAttackGeometry hitboxes -> !this.animData.getAnimatedBoundingBoxesByTag()
                    .getOrDefault(hitboxes.hitboxTag(), List.of()).isEmpty();
            case LocatorAttackGeometry locators -> !locators.locators().isEmpty()
                    && locators.locators().stream().allMatch(name -> this.animData.getAnimatedLocator(name) != null);
            default -> false;
        };
    }

    @Override
    public int getCurrentMoveAnimationIndex() {
        return (int) this.animData.getVariable("chosenMove");
    }

    @Override
    public boolean isInAnyEntityLineOfSight() {
        Vec3d eyes = this.getPositionEyes(1f);
        return this.world.loadedEntityList.stream().anyMatch(entity -> {
            //block this entity itself
            if (entity == this) return false;

            //living entities only
            if (!(entity instanceof EntityLivingBase observer)) return false;

            //alive entities only
            if (!observer.isEntityAlive()) return false;

            //related entities do not count as observers
            if (this.isRelatedToEntity(observer)) return false;

            if (this.isRidingSameEntity(observer) || observer instanceof EntityPlayer player && player.isSpectator()) return false;

            Vec3d direction = eyes.subtract(observer.getPositionEyes(1f));
            return observer.getLookVec().dotProduct(direction) > 0D && observer.canEntityBeSeen(this);
        });
    }

    @NotNull
    @Override
    public AxisAlignedBB getAreaAroundCreature(double radius) {
        return new AxisAlignedBB(
                this.posX - (radius + this.width / 2D),
                this.posY,
                this.posZ - (radius + this.width / 2D),
                this.posX + (radius + this.width / 2D),
                this.posY + (radius * 2) + this.height,
                this.posZ + (radius + this.width / 2D)
        );
    }

    @NotNull
    @Override
    public List<ICreature> getCreaturesInAABB(@NotNull AxisAlignedBB aabb, Predicate<ICreature> creaturePredicate) {
        List<RiftCreature> toReturn = this.world.getEntitiesWithinAABB(RiftCreature.class, aabb, creaturePredicate::test);
        return toReturn.stream().map(creature -> (ICreature) creature).toList();
    }

    @Override
    public void createOffenseHitboxesByTag(@NotNull String tagName, int lifetime) {
        this.createOffenseHitboxesByTag(tagName, lifetime, null);
    }

    @Override
    public void createOffenseHitboxesByTag(@NotNull String tagName, int lifetime, @Nullable Consumer<Entity> entityHitEffect) {
        this.offenseHitboxes.createOffenseHitboxesByTag(tagName, lifetime, entityHitEffect);
    }

    @Override
    @NotNull
    public OffenseHitboxList<RiftCreature> getOffenseHitboxes() {
        return this.offenseHitboxes;
    }

    @Override
    public void attackEntityWithHitbox(@NotNull Entity target) {
        this.attackEntityWithMove(target);
    }

    @Override
    public int getLevel() {
        return this.dataManager.get(LEVEL);
    }

    @Override
    public void setLevel(int value) {
        int limit = RiftGeneralConfig.creatures.maxLevel;
        if (this.isInvader()) limit = Math.clamp((long) limit + RiftInvasion.LEVEL_BONUS, 1, Integer.MAX_VALUE);
        this.dataManager.set(LEVEL, this.isBaby() ? 1 : Math.clamp(value, 1, limit));
    }

    @Override
    public void applyCreatureStats() {
        this.getCreatureStats().applyStatsToCreature(this);
    }

    @Override
    public int getXP() {
        return this.dataManager.get(XP);
    }

    @Override
    public void setXP(int value) {
        this.dataManager.set(XP, this.isBaby() || this.getLevel() >= RiftGeneralConfig.creatures.maxLevel ? 0 : Math.clamp(value, 0, this.getMaxXP()));
    }

    public void addXP(int value) {
        if (this.world.isRemote || !this.isTamed() || this.isBaby() || value <= 0 || this.getLevel() >= RiftGeneralConfig.creatures.maxLevel) return;

        //add xp and see if it results in levelup
        long accumulatedXP = (long) this.getXP() + value;
        boolean leveledUp = false;
        EntityLivingBase owner = this.getOwner();
        while (this.getLevel() < RiftGeneralConfig.creatures.maxLevel && accumulatedXP >= this.getMaxXP()) {
            accumulatedXP -= this.getMaxXP();
            this.setLevel(this.getLevel() + 1);
            leveledUp = true;
            if (owner instanceof EntityPlayer player) {
                player.sendStatusMessage(new TextComponentTranslation("reminder.level_up", this.getDisplayName(), this.getLevel()), false);
            }
        }
        this.setXP((int) accumulatedXP);

        //update stats, scale old health and stamina to new, and update party after levelup
        if (leveledUp) {
            float healthFraction = this.getHealth() / this.getMaxHealth();
            float staminaFraction = this.getStamina() / this.getMaxStamina();
            this.applyCreatureStats();
            this.setHealth(this.getMaxHealth() * healthFraction);
            this.setStamina(this.getMaxStamina() * staminaFraction);

            if (owner instanceof EntityPlayer player) {
                PlayerPartyProperties playerParty = PlayerPartyProperties.get(player);
                if (playerParty != null) playerParty.updatePartyMember(this);
            }
        }
    }

    @Override
    public int getExperiencePoints(EntityPlayer player) {
        double averageStats = this.getPhaseConfiguration().getStats().values().stream().mapToDouble(value -> value).average().orElse(0D);
        return Math.max(1, (int) Math.round(averageStats * Math.max(1, this.getLevel())));
    }

    @Override
    public RiftCreatureEnums.Nature getNature() {
        byte natureOrdinal = this.dataManager.get(NATURE);
        if (natureOrdinal < 0 || natureOrdinal >= RiftCreatureEnums.Nature.values().length) return null;
        return RiftCreatureEnums.Nature.values()[natureOrdinal];
    }

    @Override
    public void setNature(RiftCreatureEnums.Nature value) {
        byte byteToSet = value != null ? (byte) value.ordinal() : (byte) -1;
        this.dataManager.set(NATURE, byteToSet);
    }

    @Override
    public int getAgeInTicks() {
        return this.ageInTicks;
    }

    @Override
    public boolean isBaby() {
        return IRiftCreature.super.isBaby();
    }

    public int getAgeInDays() {
        return this.getAgeInTicks() / 20;
    }

    @Override
    public void setAgeInTicks(int value) {
        this.ageInTicks = value;
        this.dataManager.set(AGE_TICKS, value);
    }

    @Override
    public float getStamina() {
        return this.dataManager.get(STAMINA_CURRENT);
    }

    @Override
    public void setStamina(float value) {
        this.dataManager.set(STAMINA_CURRENT, Math.clamp(value, 0f, this.getMaxStamina()));
    }

    @Override
    public float getMaxStamina() {
        return (float) this.getEntityAttribute(STAMINA_ATTRIBUTE).getAttributeValue();
    }

    @Override
    @NotNull
    public RiftLibInventoryHandler getCreatureInventory() {
        return this.creatureInventory;
    }

    @Override
    public void setCreatureInventory(RiftLibInventoryHandler value) {
        if (value != null) this.creatureInventory.deserializeNBT(value.serializeNBT());
    }

    @Override
    @NotNull
    public RiftLibInventoryHandler getCreatureGear() {
        return this.creatureGear;
    }

    @Override
    public void setCreatureGear(RiftLibInventoryHandler value) {
        if (value != null) this.creatureGear.deserializeNBT(value.serializeNBT());
        this.setSaddled(this.canBeRidden() && this.creatureGear.getStackInSlot(0).getItem() == Items.SADDLE);
    }

    public boolean isSaddled() {
        return this.dataManager.get(CreatureGearInventoryHandler.SADDLED);
    }

    public void setSaddled(boolean value) {
        this.dataManager.set(CreatureGearInventoryHandler.SADDLED, value);
    }

    public boolean isPlatformEquipped() {
        return this.dataManager.get(CreatureGearInventoryHandler.PLATFORM_EQUIPPED);
    }

    public void setPlatformEquipped(boolean value) {
        this.dataManager.set(CreatureGearInventoryHandler.PLATFORM_EQUIPPED, value);
    }

    @Nullable
    public UUID getPlatformShipId() {
        return this.dataManager.get(PLATFORM_SHIP_ID).orNull();
    }

    public void setPlatformShipId(@Nullable UUID shipId) {
        this.dataManager.set(PLATFORM_SHIP_ID, com.google.common.base.Optional.fromNullable(shipId));
    }

    public boolean isEntityOnPlatform(@Nullable Entity entity) {
        if (entity == null || entity.world != this.world || !this.supportsPlatformSaddle() || !this.isPlatformEquipped() || !Loader.isModLoaded("valkyrienskies")) {
            return false;
        }

        UUID shipId = this.getPlatformShipId();
        return shipId != null && RiftedValkyriumAPI.getActiveShipOfEntity(entity)
                .filter(ship -> shipId.equals(ship.getUuid())).isPresent();
    }

    @Override
    public CreatureStatsStorage getCreatureStats() {
        return this.dataManager.get(CREATURE_STATS);
    }

    @Override
    public void setCreatureStats(CreatureStatsStorage value) {
        this.dataManager.set(CREATURE_STATS, value);
    }

    @Override
    public CreatureMoveStorage getCreatureMoves() {
        return this.dataManager.get(CREATURE_MOVES);
    }

    @Override
    public void affectEntitiesWithinBounds(double size, @NotNull Consumer<EntityLivingBase> effect) {
        AxisAlignedBB axisAlignedBB = new AxisAlignedBB(
                this.posX - (size + this.width / 2D),
                this.posY,
                this.posZ - (size + this.width / 2D),
                this.posX + (size + this.width / 2D),
                this.posY + (size * 2) + this.height,
                this.posZ + (size + this.width / 2D)
        );
        List<EntityLivingBase> hitEntities = this.world.getEntitiesWithinAABB(EntityLivingBase.class, axisAlignedBB);
        for (EntityLivingBase entity : hitEntities) {
            if (!this.isRelatedToEntity(entity)) effect.accept(entity);
        }
    }

    @Override
    public void createRay(@NotNull RiftLibRayBuilder rayBuilder, @NotNull String locatorName) {
        RiftLibRayHelper.createRay(rayBuilder, locatorName, this);
    }

    @Override
    public void createMoveGraphic(@NotNull CreatureMoveGraphic graphic, @Nullable EntityLivingBase target) {
        if (this.world.isRemote) return;

        Vec3d origin = new Vec3d(this.posX, this.getEntityBoundingBox().maxY, this.posZ);
        Vec3d destination;
        if (graphic.placement() == CreatureMoveGraphic.Placement.TARGET_GROUND && target != null && target.isEntityAlive()) {
            destination = new Vec3d(target.posX, target.getEntityBoundingBox().minY, target.posZ);
        }
        else if (this.getControllingPassenger() instanceof EntityLivingBase rider) {
            destination = this.getRiddenAimPosition();
            if (destination == null) {
                CreatureMoveBuilder move = this.getCreatureMoves().getMoveBuilderCurrentMove();
                if (graphic.placement() == CreatureMoveGraphic.Placement.TARGET_GROUND
                        && move != null && move.getRiddenHorizontalRange() > 0D) {
                    double yaw = Math.toRadians(this.animData.getModelYaw());
                    double front = this.width * 0.5D + 1D;
                    destination = this.getPositionVector().add(-Math.sin(yaw) * front, 1D, Math.cos(yaw) * front);
                }
                else if (this.getCreatureLookHelper().isMeleeMove(move)) {
                    destination = this.getCreatureLookHelper().getRiddenAttackPosition();
                }
                else destination = rider.getPositionEyes(1f).add(rider.getLookVec().scale(2D));
            }
        }
        else if (target != null && target.isEntityAlive()) {
            destination = target.getEntityBoundingBox().getCenter();
        }
        else destination = this.getPositionEyes(1f).add(this.getLookVec().scale(2D));
        if (destination == null) return;

        if (graphic.placement() == CreatureMoveGraphic.Placement.TARGET_GROUND) {
            if (target == null && this.getRiddenAimPosition() != null) {
                RayTraceResult hit = this.getCrosshairTargets();
                if (hit != null && hit.typeOfHit == RayTraceResult.Type.BLOCK) {
                    BlockPos block = hit.getBlockPos();
                    List<AxisAlignedBB> surfaces = new ArrayList<>();
                    this.world.getBlockState(block).addCollisionBoxToList(
                            this.world, block, new AxisAlignedBB(block).grow(1D), surfaces, null, false
                    );
                    Vec3d floor = null;
                    for (AxisAlignedBB surface : surfaces) {
                        if (hit.hitVec.x < surface.minX || hit.hitVec.x > surface.maxX
                                || hit.hitVec.z < surface.minZ || hit.hitVec.z > surface.maxZ) continue;
                        if (floor == null || surface.maxY > floor.y) floor = new Vec3d(hit.hitVec.x, surface.maxY, hit.hitVec.z);
                    }
                    if (floor != null) destination = floor;
                }
            }
            if (this.riddenAreaAttackActive && this.riddenMeleeAimReach > 0D) {
                Vec3d eyes = this.getPositionEyes(1f);
                Vec3d offset = destination.subtract(eyes);
                if (offset.lengthSquared() > this.riddenMeleeAimReach * this.riddenMeleeAimReach) {
                    destination = eyes.add(offset.normalize().scale(this.riddenMeleeAimReach));
                }
            }
            RayTraceResult ground = this.world.rayTraceBlocks(
                    destination.add(0D, 0.01D, 0D), new Vec3d(destination.x, 0D, destination.z),
                    false, true, false
            );
            if (ground == null || ground.typeOfHit != RayTraceResult.Type.BLOCK) return;
            origin = ground.hitVec.add(0D, 0.01D, 0D);
            Vec3d facing = new Vec3d(destination.x - this.posX, 0D, destination.z - this.posZ).normalize();
            if (facing.lengthSquared() <= 1E-8D) {
                double yaw = Math.toRadians(this.rotationYaw);
                facing = new Vec3d(-Math.sin(yaw), 0D, Math.cos(yaw));
            }
            destination = origin.add(facing);
        }

        RiftMessages.WRAPPER.sendToAllAround(
                new RiftCreateMoveGraphicMessage(this.dimension, new CreatureMoveGraphic.Playback(
                        graphic, origin, destination, this.world.getTotalWorldTime(), this.getEntityId(), this.getCreatureMoves().getCurrentMoveUseId()
                )),
                new NetworkRegistry.TargetPoint(this.dimension, this.posX, this.posY, this.posZ, 64D)
        );
    }

    @Override
    @NotNull
    public List<String> getMoves() {
        return this.getCreatureMoves().getUsableMoves().stream().map(ImmutablePair::getKey).toList();
    }

    @Override
    public void setMoves(@NotNull List<String> moves) {
        this.getCreatureMoves().setMoves(moves);
    }

    @Override
    public int getMaximumMoveSlots() {
        return this.getCreatureMoves().getMaximumMoveSlots();
    }

    @Override
    public void setCreatureMoves(@NotNull CreatureMoveStorage value) {
        CreatureMoveStorage previous = this.getCreatureMoves();
        if (value == previous) return;
        previous.setSyncListeners(() -> {}, move -> {});
        this.dataManager.set(CREATURE_MOVES, value);
        if (this.world != null && !this.world.isRemote) this.bindMoveSync(value);
    }

    private void bindMoveSync(@NotNull CreatureMoveStorage moves) {
        moves.setSyncListeners(
                () -> this.dataManager.setDirty(CREATURE_MOVES),
                move -> this.dataManager.set(ACTIVE_MOVE, move)
        );
        this.dataManager.set(ACTIVE_MOVE, moves.getActiveMove());
    }

    @Override
    @NonNull
    public CreatureAcquisitionInfo getAcquisitionInfo() {
        return this.acquisitionInfo;
    }

    @Override
    public void setAcquisitionInfo(@NotNull CreatureAcquisitionInfo value) {
        this.acquisitionInfo = value;
    }

    @Override
    public RiftCreatureEnums.CreatureDeployment getDeploymentType() {
        byte deploymentTypeOrdinal = this.dataManager.get(DEPLOYMENT_TYPE);
        if (deploymentTypeOrdinal < 0 || deploymentTypeOrdinal >= RiftCreatureEnums.CreatureDeployment.values().length) return null;
        return RiftCreatureEnums.CreatureDeployment.values()[deploymentTypeOrdinal];
    }

    @Override
    public void setDeploymentType(RiftCreatureEnums.CreatureDeployment value) {
        RiftCreatureEnums.CreatureDeployment previous = this.getDeploymentType();
        this.dataManager.set(DEPLOYMENT_TYPE, value != null ? (byte) value.ordinal() : (byte) -1);
        if (value != RiftCreatureEnums.CreatureDeployment.BASE || previous != RiftCreatureEnums.CreatureDeployment.BASE) {
            this.setBaseDeploymentBehavior(RiftCreatureEnums.BaseDeploymentBehavior.WANDER);
        }
    }

    @Override
    @NotNull
    public RiftCreatureEnums.BaseDeploymentBehavior getBaseDeploymentBehavior() {
        if (this.getDeploymentType() != RiftCreatureEnums.CreatureDeployment.BASE) return RiftCreatureEnums.BaseDeploymentBehavior.WANDER;
        byte ordinal = this.dataManager.get(BASE_DEPLOYMENT_BEHAVIOR);
        RiftCreatureEnums.BaseDeploymentBehavior[] behaviors = RiftCreatureEnums.BaseDeploymentBehavior.values();
        if (ordinal < 0 || ordinal >= behaviors.length) return RiftCreatureEnums.BaseDeploymentBehavior.WANDER;
        return behaviors[ordinal];
    }

    @Override
    public void setBaseDeploymentBehavior(RiftCreatureEnums.@Nullable BaseDeploymentBehavior value) {
        if (value == null || this.getDeploymentType() != RiftCreatureEnums.CreatureDeployment.BASE) {
            value = RiftCreatureEnums.BaseDeploymentBehavior.WANDER;
        }
        byte previous = this.dataManager.get(BASE_DEPLOYMENT_BEHAVIOR);
        this.dataManager.set(BASE_DEPLOYMENT_BEHAVIOR, (byte) value.ordinal());
        if (previous != value.ordinal()) {
            this.baseFollowOutOfRangeTicks = 0;
            if (!this.world.isRemote) {
                this.getNavigator().clearPath();
                if (this.moveHelper instanceof RiftCreatureMoveHelperBase helper) helper.stopMovement();
                this.motionX = 0D;
                this.motionZ = 0D;
            }
        }
    }

    public boolean isBoxSitting() {
        if (this.getPregnancyTicks() > 0) return true;
        return this.getDeploymentType() == RiftCreatureEnums.CreatureDeployment.BASE
                && this.getBaseDeploymentBehavior() == RiftCreatureEnums.BaseDeploymentBehavior.SIT;
    }

    @Override
    public int getStaminaRegenDelay() {
        return this.staminaRegenDelay;
    }

    @Override
    public void setStaminaRegenDelay(int value) {
        this.staminaRegenDelay = Math.max(0, value);
    }

    @Override
    public int getStaggerTicksRemaining() {
        return this.staggerTicksRemaining;
    }

    @Override
    public void setStaggerTicksRemaining(int value) {
        this.staggerTicksRemaining = Math.max(0, value);
        boolean staggered = this.staggerTicksRemaining > 0;
        if (this.isStaggered() == staggered) return;
        this.dataManager.set(STAGGERED, staggered);
        if (staggered) {
            this.setBreakingBlocks(false);
            if (this.isFlying()) this.setFlying(false);
        }
    }

    @Override
    public boolean getWasRecentlyHit() {
        return this.recentlyHitTimer > 0;
    }

    @Override
    public boolean isCloaked() {
        return this.dataManager.get(CLOAKED);
    }

    @Override
    public void setCloaked(boolean value) {
        this.dataManager.set(CLOAKED, value);
    }

    //-----nbt parsing related stuff-----
    @Override
    public void writeEntityToNBT(NBTTagCompound compound) {
        super.writeEntityToNBT(compound);
        compound.setInteger("PregnancyTime", this.getPregnancyTicks());
        // Interrupted saves resume safely at the entrance rather than inside terrain.
        Vec3d burrowOrigin = this.burrowHelper.getOrigin();
        if (burrowOrigin != null) compound.setTag("Pos", this.newDoubleNBTList(burrowOrigin.x, burrowOrigin.y, burrowOrigin.z));
        compound.setBoolean("TemporaryAlly", this.isTemporaryAlly());
        compound.setLong("TemporaryAllyExpiration", this.temporaryAllyExpiration);
        this.cometDiveHelper.writeToNBT(this, compound);
        if (this.isInvader()) {
            compound.setLong("InvasionExpiresAt", this.invasionExpiresAt);
            if (this.invasionTarget != null) compound.setUniqueId("InvasionTarget", this.invasionTarget);
        }
        if (this.creatureBoxHome != null) compound.setLong(CreatureBoxTileEntity.HOME_TAG, this.creatureBoxHome.toLong());

        //remembered player targets
        NBTTagList rememberedPlayerTargetsNBT = new NBTTagList();
        for (UUID rememberedUUID : this.rememberedPlayerTargetUUIDs) {
            NBTTagCompound nbtToAdd = new NBTTagCompound();
            nbtToAdd.setUniqueId("UUID", rememberedUUID);
            rememberedPlayerTargetsNBT.appendTag(nbtToAdd);
        }
        compound.setTag("RememberedPlayerTargets", rememberedPlayerTargetsNBT);

        //sleep state
        compound.setInteger("Tiredness", this.tiredness);
        compound.setInteger("NocturnalWakeTicks", this.nocturnalWakeTicks);
        compound.setBoolean("Sleeping", this.getIsSleeping());
        compound.setByte("SleepCause", this.sleepCause == null ? (byte) -1 : (byte) this.sleepCause.ordinal());
        compound.setBoolean("Flying", this.isFlying() && this.getCometPose() != Pose.LANDING);

        //domestication state
        compound.setFloat("TamingProgress", this.getTamingProgress());

        //other nbt tags
        this.writeCreatureNBT(compound);
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound compound) {
        super.readEntityFromNBT(compound);
        this.setPregnancyTicks(compound.getInteger("PregnancyTime"));
        if (this.world != null) this.dimension = this.world.provider.getDimension();
        this.dataManager.set(TEMPORARY_ALLY, compound.getBoolean("TemporaryAlly"));
        this.temporaryAllyExpiration = compound.getLong("TemporaryAllyExpiration");
        this.invasionExpiresAt = this.isTamed() ? 0L : compound.getLong("InvasionExpiresAt");
        if (this.isInvader() && compound.hasUniqueId("InvasionTarget")) this.invasionTarget = compound.getUniqueId("InvasionTarget");
        else this.invasionTarget = null;
        this.setCreatureBoxHome(compound.hasKey(CreatureBoxTileEntity.HOME_TAG)
                ? BlockPos.fromLong(compound.getLong(CreatureBoxTileEntity.HOME_TAG)) : null);

        //remembered player targets
        NBTTagList rememberedPlayerTargetsNBT = compound.getTagList("RememberedPlayerTargets", 10);
        for (int i = 0; i < rememberedPlayerTargetsNBT.tagCount(); i++) {
            NBTTagCompound nbtFromList = rememberedPlayerTargetsNBT.getCompoundTagAt(i);
            UUID playerUUID = nbtFromList.getUniqueId("UUID");
            if (!this.rememberedPlayerTargetUUIDs.contains(playerUUID)) this.rememberedPlayerTargetUUIDs.add(playerUUID);
        }

        //creature types
        if (compound.hasKey("CreatureType")) {
            RiftCreatureBuilder builder = resolveCreatureBuilder(compound.getString("CreatureType"));
            this.changeCreatureType(builder);
        }

        //other nbt tags
        this.readCreatureNBT(compound);

        //sleep state is restored last so entering sleep can cancel a saved move
        this.tiredness = Math.max(0, compound.getInteger("Tiredness"));
        this.nocturnalWakeTicks = Math.clamp(compound.getInteger("NocturnalWakeTicks"), 0, 200);
        int savedSleepCauseOrdinal = compound.hasKey("SleepCause", 1) ? compound.getByte("SleepCause") : -1;
        this.sleepCause = savedSleepCauseOrdinal >= 0 ? RiftCreatureEnums.SleepCause.values()[savedSleepCauseOrdinal] : null;

        boolean sleeping = compound.getBoolean("Sleeping") && this.sleepCause != null;
        if (!sleeping) this.sleepCause = null;
        this.setIsSleeping(sleeping);
        this.setFlying(!sleeping && !this.isStaggered() && compound.getBoolean("Flying"));
        this.cometDiveHelper.readFromNBT(this, compound);

        //domestication state
        this.setTamingProgress(compound.getFloat("TamingProgress"));
        int tameTargetingOrdinal = compound.hasKey("TameTargeting") ? compound.getByte("TameTargeting") : 0;
        this.setTameTargeting(RiftCreatureEnums.TameTargeting.values()[tameTargetingOrdinal]);
        if (this.isTamed()) {
            this.leaveHerd();
            this.herdHelper = null;
        }
    }

    @Override
    public void writeSpawnData(ByteBuf buffer) {
        ByteBufUtils.writeUTF8String(buffer, this.creatureType.getName());
        buffer.writeInt(this.ageInTicks);
    }

    @Override
    public void readSpawnData(ByteBuf additionalData) {
        this.changeCreatureType(resolveCreatureBuilder(ByteBufUtils.readUTF8String(additionalData)));
        this.ageInTicks = additionalData.readInt();
    }

    //-----dynamic ride pos related methods-----
    @NotNull
    public RiftCreature getDynamicRideUser() {
        return this;
    }

    @Override
    @NotNull
    public DynamicRidePosList ridePosList() {
        return this.dynamicRidePosList;
    }

    @Override
    @NotNull
    public List<String> locatorRidePositions() {
        return List.of();
    }

    @Override
    @Nullable
    public String locatorControllerPosition() {
        if (this.getPhaseConfiguration().getDomestication() == null) return null;
        return this.getPhaseConfiguration().getDomestication().getControllerRideLocator();
    }

    @Override
    @Nullable
    public Entity getControllingPassenger() {
        for (Entity passenger : this.getPassengers()) {
            if (passenger instanceof EntityPlayer player && this.isTamed() && this.isOwner(player)) return passenger;
        }
        return null;
    }

    @Override
    public boolean canBeSteered() {
        return this.isSaddled() && this.getControllingPassenger() != null;
    }

    @Override
    public boolean canRotateMounted() {
        if (this.getPhaseConfiguration().getPreventMovement() && !this.isRiddenAiming()) return false;
        CreatureMoveBuilder move = this.getCreatureMoves().getMoveBuilderCurrentMove();
        CreatureMoveChargeupBuilder charge = move == null ? null : move.getMoveChargeupBuilder();
        if (this.getCreatureLookHelper().isMeleeMove(move) && this.getRiddenAimPosition() == null) return false;
        if (move != null && move.getUseLookBasedFacing() && !this.canRotateWhileCharging()) return false;
        if (charge != null && charge.getCanRotateWhileCharging() && !this.canRotateWhileCharging()) return false;
        return !this.getCreatureMoveHelper().getLeapHelper().isRiddenLeap()
                && (!this.isSprinting() || this.sprintHelper.canTurnWhileSprinting())
                && !this.isStaggered() && !this.isBreakingBlocks();
    }

    @Override
    public float getRenderPitch(float partialTicks) {
        // A tilted swimming body carries the head without adding a second neck bend.
        if (this.getAquaticBodyPitch(partialTicks) != null) return 0f;
        CreatureMoveBuilder move = this.getCreatureLookHelper().getRiddenAimMove(this.getCurrentMove());
        CreatureMoveChargeupBuilder charge = move == null ? null : move.getMoveChargeupBuilder();
        Entity rider = this.getControllingPassenger();
        if (rider != null && this.canRotateMounted()) {
            float pitch = (float) MathUtil.slopeResult(
                    partialTicks, true, 0D, 1D, rider.prevRotationPitch, rider.rotationPitch);
            if (charge != null && charge.getCanLookWhileUsing()) return pitch;
            // Match RiftLibrary's mounted pitch before the first passenger update after a steering lock.
            if (this.getCurrentMove().isEmpty() && !this.isRiddenAiming()) return pitch * 0.5f;
        }
        return IDynamicRideUser.super.getRenderPitch(partialTicks);
    }

    @Nullable
    public Float getAquaticBodyPitch(float partialTicks) {
        if (this.previousAquaticBodyPitch == 0f && this.aquaticBodyPitch == 0f) return null;
        return (float) MathUtil.slopeResult(partialTicks, true, 0D, 1D, this.previousAquaticBodyPitch, this.aquaticBodyPitch);
    }

    @Override
    public float getRenderYaw(float partialTicks) {
        CreatureMoveBuilder move = this.getCreatureLookHelper().getRiddenAimMove(this.getCurrentMove());
        CreatureMoveChargeupBuilder charge = move == null ? null : move.getMoveChargeupBuilder();
        if (charge != null && charge.getCanLookWhileUsing() && this.canRotateMounted()
                && this.getControllingPassenger() instanceof EntityPlayer rider
        ) {
            float turn = MathHelper.wrapDegrees(rider.rotationYaw - rider.prevRotationYaw);
            return (float) MathUtil.slopeResult(
                    partialTicks, true, 0D, 1D,
                    rider.prevRotationYaw, rider.prevRotationYaw + turn
            );
        }
        return IDynamicRideUser.super.getRenderYaw(partialTicks);
    }

    @Override
    public void updatePassenger(@NotNull Entity passenger) {
        IDynamicRideUser.super.updateDynamicPassenger(passenger);
        if (passenger == this.getControllingPassenger() && this.canRotateMounted() && this.isRiddenAiming()) {
            float[] bounds = this.getRiddenAimPitchBounds(this.riddenAimingMoveName);
            this.rotationPitch = Math.clamp(passenger.rotationPitch, bounds[0], bounds[1]);
        }
    }

    @Override
    public void applyRidePosition(@NotNull Entity passenger, @NotNull Vec3d ridePos) {
        // Keep the same seat when a climb or dive passes through level travel.
        if (passenger == this.getControllingPassenger() && !this.isFlying() && !this.isInSwimmableBlock()
                && this.getAquaticBodyPitch(1f) == null) {
            super.updatePassenger(passenger);
        }
        else IDynamicRideUser.super.applyRidePosition(passenger, ridePos);
    }

    @Override
    public boolean shouldDismountInWater(Entity rider) {
        return rider != this.getControllingPassenger() && super.shouldDismountInWater(rider);
    }

    @Override
    protected boolean canFitPassenger(Entity passenger) {
        if (this.getPregnancyTicks() > 0) return false;
        return this.getDeploymentType() != RiftCreatureEnums.CreatureDeployment.BASE
                && this.canBeRidden() && this.isSaddled() && passenger instanceof EntityPlayer player
                && this.isTamed() && this.isOwner(player) && super.canFitPassenger(passenger);
    }

    @Override
    protected void addPassenger(Entity passenger) {
        super.addPassenger(passenger);
        if (!this.world.isRemote) this.getCreatureMoves().resetAiMoveRepeats();
        if (!this.world.isRemote && passenger == this.getControllingPassenger()) {
            this.lastAttackTimeBeforeRide = this.getLastAttackedEntity() == null ? -1 : this.getLastAttackedEntityTime();
            this.setAttackTarget(null);
            this.getNavigator().clearPath();
            this.getCreatureMoveHelper().stopMovement();
            this.setUseBlockBreak(false);
            this.getCreatureMoves().resetCurrentMove(this);
            this.setRiddenAimActive(false);
            this.riddenAimingMoveName = "";
            this.riddenAimTarget = null;
            this.riddenMeleeAimReach = 0D;
            this.riddenAreaAttackActive = false;
            this.riddenAimArea = null;
            this.riddenAreaHitEntities.clear();
        }
    }

    @Override
    protected void removePassenger(Entity passenger) {
        boolean removedController = passenger == this.getControllingPassenger();
        super.removePassenger(passenger);
        if (removedController) {
            this.getCreatureMoveHelper().stopMovement();
            this.setRiddenSwimDirection(0);
            this.motionX = 0D;
            this.motionZ = 0D;
            if (this.isInSwimmableBlock() || this.isFlying()) this.motionY = 0D;
            this.velocityChanged = true;
            this.setRiddenAimActive(false);
            this.riddenAimingMoveName = "";
            this.riddenAimTarget = null;
            this.riddenMeleeAimReach = 0D;
            this.riddenAreaAttackActive = false;
            this.riddenAimArea = null;
            this.riddenAreaHitEntities.clear();
        }
        if (!this.world.isRemote && removedController) {
            this.getCreatureMoves().resetCurrentMove(this);
            this.setAttackTarget(null);
            this.setUseBlockBreak(false);
            this.sprintHelper.endSprint();
        }
    }

    @Override
    @NotNull
    public CreatureLookHelper getCreatureLookHelper() {
        return this.creatureLookHelper;
    }

    @Override
    public float getLookBasedAttackYaw(@NotNull EntityLivingBase target) {
        return this.creatureLookHelper.getLookBasedAttackYaw(target);
    }

    //-----animation related methods-----
    @Override
    @NotNull
    public EntityLivingBase asEntityLivingBase() {
        return this.animData.getHolder();
    }

    @Override
    @NotNull
    public IAnimatable<?> getAnimationAnimatable() {
        return this.animData.getAnimatable();
    }

    @Override
    public float getAnimationScale() {
        return this.animData.getScale();
    }

    @Override
    public float getModelYaw() {
        return this.animData.getModelYaw();
    }

    public float getModelYaw(float partialTicks) {
        return this.animData.getModelYaw(partialTicks);
    }

    @Override
    public float getAnimationHeadPitch(float partialTicks) {
        return this.animData.getHeadPitch(partialTicks);
    }

    @Override
    public float getAnimationHeadYaw(float partialTicks) {
        return this.animData.getHeadYaw(partialTicks);
    }

    @Override
    public double getAnimationVariable(@NotNull String name) {
        return this.animData.getVariable(name);
    }

    @Override
    @Nullable
    public AnimatedLocator getAnimatedLocator(@NotNull String name) {
        return this.animData.getAnimatedLocator(name);
    }

    @Override
    @NotNull
    public Map<String, List<AnimatedLocator>> getAnimatedLocatorsByTag() {
        return this.animData.getAnimatedLocatorsByTag();
    }

    @Override
    @NotNull
    public Map<String, AnimatedBoundingBox> getAnimatedBoundingBoxes() {
        return this.animData.getAnimatedBoundingBoxes();
    }

    @Override
    @NotNull
    public Map<String, List<AnimatedBoundingBox>> getAnimatedBoundingBoxesByTag() {
        return this.animData.getAnimatedBoundingBoxesByTag();
    }

    @Override
    @Nullable
    public AxisAlignedBB getAnimatedWorldSpaceAABB(@NotNull String name) {
        return this.animData.getWorldSpaceAABB(name);
    }

    @Override
    @NotNull
    public Map<String, Pair<IBone, BoneSnapshot>> getBoneSnapshotCollection() {
        return this.animData.getBoneSnapshotCollection();
    }

    @Override
    @NotNull
    public Map<String, BoneSnapshot> sampleAnimationPose(@NotNull Animation animation, double tick) {
        return AnimationPoseSampler.sample(animation, this.animData, tick);
    }

    @Override
    public void setAnimationVariable(@NotNull String name, double value) {
        this.animData.setVariable(name, value);
    }

    @Override
    @NotNull
    public AnimationDataEntityLiving getAnimationData() {
        return this.animData;
    }

    @Override
    public void initializeAnimationData(@NotNull AnimationDataEntityLiving animationData) {
        this.lastStartedMoveUseId = -1L;

        //-----set scale and update anim variables-----
        animationData.setScale(holder -> this.scale());
        animationData.addOnUpdateAnimationValue("is_flying", () -> this.isFlying() ? 1D : 0D);

        //-----create animation controllers-----
        for (String phase : Stream.concat(Stream.of(""), this.creatureType.getPhaseBuilderMaps().keySet().stream()).toList()) {
            AbstractCreatureBuilder<?> configuration = phase.isEmpty() ? this.creatureType : this.creatureType.getPhaseBuilderMaps().get(phase);
            Map<String, Object> particles = configuration.getParticles();
            if (particles != null && !particles.isEmpty()) {
                particles.forEach((locator, particle) -> {
                    Function<ICreature, Boolean> condition = configuration.getParticleCondition(locator);
                    AnimationControllerState<AnimationDataEntityLiving> activeParticles = new AnimationControllerState<AnimationDataEntityLiving>("active")
                            .addStateTransition("inactive", animData -> !this.getPhase().equals(phase)
                                    || this.getCometPose().hidesParticles()
                                    || !Boolean.TRUE.equals(condition.apply(this)));
                    switch (particle) {
                        case String identifier -> activeParticles.addParticleEffect(identifier, locator);
                        case ParticleBuilder builder -> activeParticles.addParticleEffect(builder, locator);
                        default -> throw new IllegalArgumentException("Unsupported creature particle: " + particle);
                    }
                    animationData.addAnimationController(new AnimationController<RiftCreature, AnimationDataEntityLiving>(
                            this, "particles" + phase + "_" + locator, "inactive",
                            new AnimationControllerState<AnimationDataEntityLiving>("inactive")
                                    .addStateTransition("active", animData -> this.getPhase().equals(phase)
                                            && !this.getCometPose().hidesParticles()
                                            && Boolean.TRUE.equals(condition.apply(this))),
                            activeParticles
                    ));
                });
            }
            String animationSpecies = this.creatureType.getName();
            if (configuration instanceof CreaturePhaseBuilder phaseBuilder && phaseBuilder.getHasDifferentAnimations()) {
                animationSpecies += "_" + phase;
            }
            String animationPrefix = "animation." + animationSpecies + ".";
            if (!configuration.getSetupAnimations().isEmpty()) {
                AnimationControllerState<AnimationDataEntityLiving> setup = new AnimationControllerState<>("default");
                configuration.getSetupAnimations().forEach((animation, condition) ->
                        setup.addAnimation(animationPrefix + animation, data -> this.getPhase().equals(phase) && !this.isEnteringPhase()
                                && Boolean.TRUE.equals(condition.apply(this))));
                animationData.addAnimationController(new AnimationController<RiftCreature, AnimationDataEntityLiving>(
                        this, "setup" + phase, "default", setup
                ));
            }
            //---for normal stuff---
            animationData.addAnimationController(new AnimationController<RiftCreature, AnimationDataEntityLiving>(this, "movement" + phase, "default",
                    new AnimationControllerState<AnimationDataEntityLiving>("default")
                            .addStateTransition("swimming", animData -> !this.getIsSleeping() && !this.isStaggered() && this.isInSwimmableBlock())
                            .addStateTransition("flying", animData -> !this.getIsSleeping() && !this.isStaggered()
                                    && this.getCurrentMove().isEmpty() && !this.isBreakingBlocks()
                                    && !this.isInSwimmableBlock() && this.isFlying())
                            .addStateTransition("flopping", animData -> !this.getIsSleeping() && !this.isStaggered()
                                    && this.getCurrentMove().isEmpty() && !this.isBreakingBlocks() && this.isFlopping())
                            .addStateTransition("moving", animData -> {
                                return !this.getIsSleeping() && this.getCurrentMove().isEmpty() && !this.isBreakingBlocks()
                                        && !this.isLeaping() && !this.isBurrowing() && !this.isInSwimmableBlock()
                                        && !this.isFlying() && !this.isFlopping() && animData.isMoving();
                            })
                            .addStateTransition("falling", data -> {
                                return !this.getIsSleeping() && this.getPhaseConfiguration().getFallSlowly() && !this.isFlying() && !this.onGround;
                            }),
                    new AnimationControllerState<AnimationDataEntityLiving>("moving", 0.1)
                            .addAnimation(animationPrefix + "walk", animData -> this.getPhase().equals(phase) && !this.isEnteringPhase())
                            .addStateTransition("flying", animData -> !this.getIsSleeping() && !this.isStaggered()
                                    && this.getCurrentMove().isEmpty() && !this.isBreakingBlocks()
                                    && !this.isInSwimmableBlock() && this.isFlying())
                            .addStateTransition("default", animData -> {
                                return this.getIsSleeping() || !this.getCurrentMove().isEmpty() || this.isBreakingBlocks()
                                        || this.isLeaping() || this.isBurrowing() || this.isInSwimmableBlock()
                                        || this.isFlying() || this.isFlopping() || !animData.isMoving();
                            })
                            .addStateTransition("falling", data -> {
                                return !this.getIsSleeping() && this.getPhaseConfiguration().getFallSlowly() && !this.isFlying() && !this.onGround;
                            }),
                    new AnimationControllerState<AnimationDataEntityLiving>("swimming", 0.1)
                            .addAnimation(animationPrefix + "swim", animData -> this.getPhase().equals(phase) && !this.isEnteringPhase())
                            .addStateTransition("default", animData -> !this.isInSwimmableBlock() || this.getIsSleeping() || this.isStaggered()),
                    new AnimationControllerState<AnimationDataEntityLiving>("flying", 0.1)
                            .addAnimation(animationPrefix + "fly", animData -> this.getPhase().equals(phase) && !this.isEnteringPhase()
                                    && this.getCometPose() == Pose.NORMAL)
                            .addStateTransition("default", animData -> !this.isFlying() || this.isInSwimmableBlock()
                                    || this.getIsSleeping() || this.isStaggered()
                                    || !this.getCurrentMove().isEmpty() || this.isBreakingBlocks()),
                    new AnimationControllerState<AnimationDataEntityLiving>("flopping", 0.1)
                            .addAnimation(animationPrefix + "flop", animData -> this.getPhase().equals(phase) && !this.isEnteringPhase())
                            .addStateTransition("default", animData -> !this.isFlopping() || this.getIsSleeping()
                                    || this.isStaggered() || !this.getCurrentMove().isEmpty() || this.isBreakingBlocks()),
                    new AnimationControllerState<AnimationDataEntityLiving>("falling")
                            .addAnimation(animationPrefix + "fall", animData -> this.getPhase().equals(phase) && !this.isEnteringPhase())
                            .addStateTransition("default", data -> this.onGround || this.isFlying())
            ));
            animationData.addAnimationController(new AnimationController<RiftCreature, AnimationDataEntityLiving>(this, "sprintPosing" + phase, "default",
                    new AnimationControllerState<AnimationDataEntityLiving>("default", 0.2)
                            .addStateTransition("sprint", animData -> !this.getIsSleeping() && this.getCurrentMove().isEmpty()
                                    && !this.isBreakingBlocks() && !this.isLeaping() && this.isSprinting() && this.getCometPose() == Pose.NORMAL),
                    new AnimationControllerState<AnimationDataEntityLiving>("sprint", 0.2)
                            .addAnimation(animationPrefix + "sprint_pose", animData -> this.getPhase().equals(phase) && !this.isEnteringPhase())
                            .addStateTransition("default", animData -> this.getIsSleeping() || !this.getCurrentMove().isEmpty()
                                    || this.isBreakingBlocks() || this.isLeaping() || !this.isSprinting() || this.getCometPose() != Pose.NORMAL)
            ));
            if (this.creatureType.getCometDive() != null) {
                // A dive lasts only a few ticks. Skip the ordinary sprint fade and keep the pose ready during the wink.
                animationData.addAnimationController(new AnimationController<RiftCreature, AnimationDataEntityLiving>(
                        this, "cometPosing" + phase, "default",
                        new AnimationControllerState<AnimationDataEntityLiving>("default")
                                .addAnimation(animationPrefix + "comet_windup", data -> this.getPhase().equals(phase)
                                        && this.getCometPose() == Pose.WINDUP)
                                .addAnimation(animationPrefix + "sprint_pose", data -> this.getPhase().equals(phase)
                                        && this.getCometPose().usesSprintPose())
                ));
            }
            if (configuration.getNavigation().getCanBurrow()) {
                animationData.addAnimationController(new AnimationController<RiftCreature, AnimationDataEntityLiving>(this, "burrowPosing" + phase, "default",
                        new AnimationControllerState<AnimationDataEntityLiving>("default", 0.1)
                                .addStateTransition("burrowing", data -> this.isBurrowing()),
                        new AnimationControllerState<AnimationDataEntityLiving>("burrowing", 0.1)
                                .addAnimation(animationPrefix + "burrow_pose", data -> this.getPhase().equals(phase))
                                .addStateTransition("default", data -> !this.isBurrowing())
                ));
            }
            if (configuration.getIsNocturnal()) {
                animationData.addAnimationController(new AnimationController<RiftCreature, AnimationDataEntityLiving>(this, "tiredPosing" + phase, "default",
                        new AnimationControllerState<AnimationDataEntityLiving>("default", 0.2)
                                .addStateTransition("tired", animData -> !this.getIsSleeping() && this.isNocturnalDaytime()),
                        new AnimationControllerState<AnimationDataEntityLiving>("tired", 0.2)
                                .addAnimation(animationPrefix + "tired_pose", animData -> this.getPhase().equals(phase))
                                .addStateTransition("default", animData -> this.getIsSleeping() || !this.isNocturnalDaytime())
                ));
            }
            animationData.addAnimationController(new AnimationController<RiftCreature, AnimationDataEntityLiving>(this, "sleeping" + phase, "default",
                    new AnimationControllerState<AnimationDataEntityLiving>("default", 0.2)
                            .addStateTransition("sleeping", animData -> this.getIsSleeping()),
                    new AnimationControllerState<AnimationDataEntityLiving>("sleeping", 0.2)
                            .addAnimation(animationPrefix + "sleep", animData -> this.getPhase().equals(phase))
                            .addStateTransition("default", animData -> !this.getIsSleeping())
            ));
            animationData.addAnimationController(new AnimationController<RiftCreature, AnimationDataEntityLiving>(this, "staggered" + phase, "default",
                    new AnimationControllerState<AnimationDataEntityLiving>("default", 0.2)
                            .addStateTransition("staggered", animData -> this.isStaggered()),
                    new AnimationControllerState<AnimationDataEntityLiving>("staggered", 0.2)
                            .addAnimation(animationPrefix + "staggered", animData -> this.getPhase().equals(phase))
                            .addStateTransition("default", animData -> !this.isStaggered())
            ));
            if (configuration.getNavigation().getCanLeap()) {
                animationData.addAnimationController(new AnimationController<RiftCreature, AnimationDataEntityLiving>(this, "leaping" + phase, "default",
                        new AnimationControllerState<AnimationDataEntityLiving>("default", 0.1)
                                .addStateTransition("leaping", animData -> !this.getIsSleeping() && this.isLeaping()),
                        new AnimationControllerState<AnimationDataEntityLiving>("leaping", 0.1)
                                .addAnimation(animationPrefix + "leap", animData -> this.getPhase().equals(phase))
                                .addStateTransition("default", animData -> this.getIsSleeping() || !this.isLeaping())
                ));
            }
        }
        //---for moves---
        //start with default
        this.initAnimControllerForPhase(animationData, "");
        //now to the other phases
        for (Map.Entry<String, CreaturePhaseBuilder> phase : this.creatureType.getPhaseBuilderMaps().entrySet()) {
            this.initAnimControllerForPhase(animationData, phase.getKey());
        }

        //-----create animation message effects-----
        animationData.addAnimationMessageEffect("moveHitEffect", new AnimatableRunValue(() -> {
            CreatureMoveStorage creatureMoveStorage = this.getCreatureMoves();
            if (creatureMoveStorage.canRunCurrentMoveHitEffect()) creatureMoveStorage.runCurrentMoveHitEffect(this);
        }, Side.SERVER));
        animationData.addAnimationMessageEffect("riddenTargetedMeleeHitEffect", new AnimatableRunValue(() -> {
            if (this.riddenAimArea != null && this.riddenAreaAttackActive
                    && this.getCurrentMove().equals(this.riddenAimingMoveName)) {
                AxisAlignedBB areaBounds = new AxisAlignedBB(this.getPositionEyes(1f), this.getPositionEyes(1f))
                        .grow(this.riddenMeleeAimReach);
                for (Entity entity : HitboxBounds.candidates(this.world, this, areaBounds,
                        entity -> entity != null && entity.isEntityAlive() && entity.canBeCollidedWith())) {
                    this.attackEntityWithMove(entity);
                }
                return;
            }
            CreatureMoveBuilder creatureMoveBuilder = this.getCreatureMoves().getMoveBuilderCurrentMove();
            if (!this.isRiddenAiming() || this.riddenAimTarget == null || creatureMoveBuilder == null
                    || creatureMoveBuilder.getUseLookBasedFacing()
                    || creatureMoveBuilder.getRiddenAimingType() != RiddenAimingType.TARGETED_MELEE
                    || !this.getCurrentMove().equals(this.riddenAimingMoveName)
            ) {
                return;
            }

            //for attacking entity
            Entity aimedEntity = this.riddenAimTarget.getEntity(this.world);
            if (aimedEntity != null) this.attackEntityWithMove(aimedEntity);
        }, Side.SERVER));
        animationData.addAnimationMessageEffect("blockBreakEffect", new AnimatableRunValue(() -> {
            if (this.isBreakingBlocks() && !this.blockBreakApplied) {
                this.breakBlocksInFrontInPathing();
                this.blockBreakApplied = true;
            }
        }, Side.SERVER));
        animationData.addAnimationMessageEffect("moveChargeupPrewindupFinished", new AnimatableRunValue(() -> {
            CreatureMoveStorage creatureMoveStorage = this.getCreatureMoves();
            creatureMoveStorage.finishCurrentMoveChargeupPhase(this, ChargeupPhase.PREWINDUP);
        }, Side.SERVER));
        animationData.addAnimationMessageEffect("moveChargeupWindupFinished", new AnimatableRunValue(() -> {
            CreatureMoveStorage creatureMoveStorage = this.getCreatureMoves();
            CreatureMoveBuilder creatureMoveBuilder = creatureMoveStorage.getMoveBuilderCurrentMove();
            CreatureMoveChargeupBuilder chargeupBuilder = creatureMoveBuilder == null ? null : creatureMoveBuilder.getMoveChargeupBuilder();
            if (chargeupBuilder != null && chargeupBuilder.getChargeType() == ChargeType.CHARGE_UP_WHILE_USE) {
                creatureMoveStorage.finishCurrentMoveChargeupPhase(this, ChargeupPhase.WINDUP);
            }
        }, Side.SERVER));
        animationData.addAnimationMessageEffect("moveChargeupPrereleasingFinished", new AnimatableRunValue(() -> {
            CreatureMoveStorage creatureMoveStorage = this.getCreatureMoves();
            creatureMoveStorage.finishCurrentMoveChargeupPhase(this, ChargeupPhase.PRERELEASING);
        }, Side.SERVER));
        animationData.addAnimationMessageEffect("moveChargeupReleasingFinished", new AnimatableRunValue(() -> {
            CreatureMoveStorage creatureMoveStorage = this.getCreatureMoves();
            CreatureMoveBuilder creatureMoveBuilder = creatureMoveStorage.getMoveBuilderCurrentMove();
            CreatureMoveChargeupBuilder chargeupBuilder = creatureMoveBuilder == null ? null : creatureMoveBuilder.getMoveChargeupBuilder();
            if (chargeupBuilder != null && chargeupBuilder.getChargeType() == ChargeType.CHARGE_UP_THEN_RELEASE) {
                creatureMoveStorage.finishCurrentMoveChargeupPhase(this, ChargeupPhase.RELEASING);
            }
        }, Side.SERVER));
    }

    @SuppressWarnings("unchecked")
    private void initAnimControllerForPhase(AnimationDataEntityLiving animationData, @NotNull String phase) {
        List<AnimationControllerState<AnimationDataEntityLiving>> creatureMovesStates = new ArrayList<>();
        List<ImmutablePair<String, CreatureMoveBuilder>> moveBuilderMap;
        AbstractCreatureBuilder<?> configuration = this.creatureType;
        if (!phase.isEmpty()) configuration = this.creatureType.getPhaseBuilderMaps().get(phase);
        if (configuration == null) return;
        String animationSpecies = this.creatureType.getName();
        if (configuration instanceof CreaturePhaseBuilder phaseBuilder && phaseBuilder.getHasDifferentAnimations()) {
            animationSpecies += "_" + phase;
        }
        String animationPrefix = "animation." + animationSpecies + ".";
        moveBuilderMap = configuration.getMoveDefinitions().values().stream()
                .map(move -> new ImmutablePair<>(move.name(), move.moveBuilder())).toList();

        List<String> blockBreakAnimations = configuration.getBlockBreakAnimations();
        if (!blockBreakAnimations.isEmpty()) {
            String blockBreakController = "blockBreak" + phase;
            AnimationControllerState<AnimationDataEntityLiving> blockBreakState = new AnimationControllerState<AnimationDataEntityLiving>("breaking", 0.15D)
                    .addStateTransition("default", animData -> !this.isBreakingBlocks() || !this.getPhase().equals(phase)
                            || animData.allAnimationsFinished(blockBreakController))
                    .addExitEffect(animData -> {
                        if (this.world.isRemote || !this.isBreakingBlocks() || !this.getPhase().equals(phase)) return;
                        if (!this.blockBreakApplied && animData.allAnimationsFinished(blockBreakController)) {
                            this.breakBlocksInFrontInPathing();
                        }
                        this.setBreakingBlocks(false);
                    });
            for (int index = 0; index < blockBreakAnimations.size(); index++) {
                int animationIndex = index;
                blockBreakState.addAnimation(animationPrefix + blockBreakAnimations.get(index),
                        animData -> blockBreakAnimations.size() == 1 || animData.getVariable("chosenBlockBreak") == animationIndex);
            }
            animationData.addAnimationController(new AnimationController<RiftCreature, AnimationDataEntityLiving>(this, blockBreakController, "default",
                    new AnimationControllerState<AnimationDataEntityLiving>("default")
                            .addStateTransition("breaking", animData -> this.isBreakingBlocks() && this.getPhase().equals(phase)),
                    blockBreakState
            ));
        }

        //add the initial state
        AnimationControllerState<AnimationDataEntityLiving> initialState = new AnimationControllerState<>("default");
        if (!configuration.getPreventLookingAround()) {
            // Blend into look as soon as this controller finishes, even before the server clears the move.
            initialState.addAnimation(animationPrefix + "look", animData -> this.getPhase().equals(phase)
                    && this.getCometPose() == Pose.NORMAL && !this.getIsSleeping() && !this.isBreakingBlocks()
                    && (this.getCurrentMove().isEmpty() || this.getCurrentMovePhase().equals(phase)
                            && this.getCreatureMoves().getCurrentMoveUseId() == this.lastStartedMoveUseId));
        }
        creatureMovesStates.add(initialState);

        //define anim controller name
        String controllerName = "moveUse" + phase;

        String entryAnimation = configuration.getPhaseEntryAnimation();
        if (entryAnimation != null) {
            initialState.addStateTransition("phaseEntry", data -> this.getPhase().equals(phase) && this.isEnteringPhase());
            creatureMovesStates.add(new AnimationControllerState<AnimationDataEntityLiving>("phaseEntry")
                    .addAnimation(animationPrefix + entryAnimation)
                    .addStateTransition("default", data -> !this.getPhase().equals(phase) || !this.isEnteringPhase()
                            || !this.world.isRemote && data.allAnimationsFinished(controllerName))
                    .addExitEffect(data -> {
                        if (!this.world.isRemote && this.getPhase().equals(phase)) this.setProperty(PHASE_ENTRY, false, true);
                    }));
        }

        //iterate over each move
        for (ImmutablePair<String, CreatureMoveBuilder> moveEntry : moveBuilderMap) {
            String moveName = moveEntry.getKey();
            CreatureMoveBuilder moveBuilder = moveEntry.getValue();
            CreatureMoveChargeupBuilder chargeupBuilder = moveBuilder.getMoveChargeupBuilder();
            double fadeOutSeconds = moveBuilder.getPhaseTransition() ? 0D : configuration.getMoveFadeOutSeconds(moveName);
            Function<AnimationDataEntityLiving, Boolean> returnToDefault = animData -> {
                if (this.getIsSleeping() || this.isMoveUseBlocked() || this.getCurrentMove().isEmpty()) return true;
                // With no fade, keep the final pose until the server clears or replaces this move.
                if (fadeOutSeconds == 0D && this.world.isRemote) {
                    return this.getCreatureMoves().getCurrentMoveUseId() != this.lastStartedMoveUseId
                            || !this.getCurrentMove().equals(moveName) || !this.getCurrentMovePhase().equals(phase);
                }
                return animData.allAnimationsFinished(controllerName);
            };

            //for chargeup moves, create states for each phase
            if (chargeupBuilder != null) {
                for (ChargeupPhase currentChargeupPhase : ChargeupPhase.values()) {
                    String chargeupPhaseName = currentChargeupPhase.name().toLowerCase();
                    String controllerStateName = moveName + "_" + chargeupPhaseName;

                    //---add transition in initial state---
                    initialState.addStateTransition(controllerStateName, animData -> !this.getIsSleeping() && !this.isMoveUseBlocked()
                            && this.getCurrentMovePhase().equals(phase)
                            && this.getCreatureMoves().getCurrentMoveUseId() != this.lastStartedMoveUseId
                            && this.getCreatureMoves().currentMoveMatches(moveName, currentChargeupPhase));

                    //---define corresponding state---
                    double transitionLength = currentChargeupPhase == ChargeupPhase.FINISHING ? fadeOutSeconds : 0D;
                    AnimationControllerState<AnimationDataEntityLiving> stateToAdd = new AnimationControllerState<AnimationDataEntityLiving>(controllerStateName, transitionLength, EasingType.EaseInOutSine)
                            .addEntryEffect(animData -> this.lastStartedMoveUseId = this.getCreatureMoves().getCurrentMoveUseId());
                    List<String> phaseAnimations = CreatureMoveUtil.getAnimationNames(this, phase, moveName, currentChargeupPhase);
                    if (phaseAnimations.size() > 1) {
                        stateToAdd.addEntryEffect(animData -> animData.setVariable("chosenMovePhase", this.rand.nextInt(phaseAnimations.size())));
                    }
                    for (int index = 0; index < phaseAnimations.size(); index++) {
                        int animationIndex = index;
                        stateToAdd.addAnimation(phaseAnimations.get(index), animData -> phaseAnimations.size() == 1
                                || animData.getVariable("chosenMovePhase") == animationIndex);
                    }

                    //and loop again xd
                    for (ChargeupPhase otherChargeupPhase : ChargeupPhase.values()) {
                        if (otherChargeupPhase == currentChargeupPhase) continue;

                        String otherChargeupPhaseName = otherChargeupPhase.name().toLowerCase();
                        String otherControllerStateName = moveName + "_" + otherChargeupPhaseName;

                        stateToAdd.addStateTransition(
                                otherControllerStateName, animData -> !this.getIsSleeping() && !this.isMoveUseBlocked()
                                        && this.getCreatureMoves().currentMoveMatches(moveName, otherChargeupPhase)
                        );
                    }

                    //exclusive for finish, to transition back to default
                    if (currentChargeupPhase == ChargeupPhase.FINISHING) {
                        stateToAdd.addStateTransition("default", returnToDefault)
                                .addExitEffect(animData -> this.onMoveFinish(moveName));
                    }
                    //emergency exit condition for other phases, mostly for client
                    else stateToAdd.addStateTransition("default", animData -> this.getIsSleeping() || this.isMoveUseBlocked()
                            || this.getCreatureMoves().getCurrentMove().isEmpty());

                    //add the state
                    creatureMovesStates.add(stateToAdd);
                }
            }
            //for non chargeup moves, add other anim states for each move to a single anim controller
            else {
                //transition from initial state to a state associated with the move
                initialState.addStateTransition(moveName, animData -> !this.getIsSleeping() && !this.isMoveUseBlocked()
                        && this.getCurrentMovePhase().equals(phase)
                        && this.getCreatureMoves().getCurrentMoveUseId() != this.lastStartedMoveUseId
                        && this.getCurrentMove().equals(moveName));

                AnimationControllerState<AnimationDataEntityLiving> moveState = new AnimationControllerState<AnimationDataEntityLiving>(moveName, fadeOutSeconds, EasingType.EaseInOutSine)
                        .addEntryEffect(animData -> this.lastStartedMoveUseId = this.getCreatureMoves().getCurrentMoveUseId())
                        .addStateTransition("default", returnToDefault)
                        .addExitEffect(animData -> this.onMoveFinish(moveName));

                // The variant was chosen at move start, before its aim was captured.
                String[] moveAnimNames = CreatureMoveUtil.getAnimationNames(this, phase, moveName, null).toArray(String[]::new);

                //iterate over each of the anim names and put them in the state for the move
                for (int index = 0; index < moveAnimNames.length; index++) {
                    String moveAnimName = moveAnimNames[index];

                    //only 1 move, just add the move anim name
                    if (moveAnimNames.length == 1) moveState.addAnimation(moveAnimName);
                    //multiple moves, add the move anim name and a predicate that uses the chosenMove molang variable above
                    else {
                        int finalIndex = index;
                        moveState.addAnimation(moveAnimName, animData -> {
                            return animData.getVariable("chosenMove") == finalIndex;
                        });
                    }
                }

                //now add the final state
                creatureMovesStates.add(moveState);
            }
        }

        //now create animation controller for phase
        animationData.addAnimationController(new AnimationController<RiftCreature, AnimationDataEntityLiving>(this, controllerName, "default",
                creatureMovesStates.toArray(new AnimationControllerState[0])
        ));
    }

    //small helper method for defining what happens when a move finishes
    private void onMoveFinish(@NotNull String moveName) {
        //client animation completion must not erase a newer server move snapshot
        if (this.world.isRemote || !moveName.equals(this.getCurrentMove())) return;

        CreatureMoveStorage creatureMoveStorage = this.getCreatureMoves();
        if (!creatureMoveStorage.hasCurrentMoveEndEffectFired()) {
            CreatureMoveBuilder creatureMoveBuilder = creatureMoveStorage.getUsableMoveBuilder(moveName);
            if (creatureMoveBuilder != null && creatureMoveBuilder.getOnMoveEndEffect() != null) {
                creatureMoveBuilder.getOnMoveEndEffect().accept(this);
            }
            creatureMoveStorage.markCurrentMoveEndEffectFired();
        }
        creatureMoveStorage.resetCurrentMove(this);
        if (moveName.equals(this.riddenAimingMoveName)) {
            if (!this.isRiddenAiming()) {
                this.riddenAimingMoveName = "";
                this.riddenAimArea = null;
                this.riddenMeleeAimReach = 0D;
            }
            this.riddenAreaAttackActive = false;
            this.riddenAreaHitEntities.clear();
        }
    }

    @NotNull
    public Vec3d getLocatorWorldPos(@NotNull String name) {
        AnimatedLocator animatedLocator = this.animData.getAnimatedLocator(name);
        if (animatedLocator == null) return this.getPositionVector();

        Vec3d modelSpacePos = animatedLocator.getModelSpacePosition();
        float parentScale = this.scale();
        float locatorX = -(float) (modelSpacePos.x / 16f);
        float locatorY = (float) (modelSpacePos.y / 16f);
        float locatorZ = -(float) (modelSpacePos.z / 16f);
        Vec3d locatorPos = new Vec3d(locatorX * parentScale, locatorY * parentScale, locatorZ * parentScale);

        double yawHead = -Math.toRadians(this.rotationYawHead);
        double yawBody = -Math.toRadians(this.rotationYaw);
        double yaw = this.isBeingRidden() ? yawBody : yawHead;
        Quaternionf quaternion = QuaternionUtils.createXYZQuaternion(0f, yaw, 0f);
        locatorPos = VectorUtils.rotateVectorWithQuaternion(locatorPos, quaternion);

        return new Vec3d(
                this.posX + locatorPos.x,
                this.posY + locatorPos.y,
                this.posZ + locatorPos.z
        );
    }

    //-----ui stuff-----
    @Override
    public ModularPanel buildUI(RiftCreatureGuiData data, PanelSyncManager syncManager, UISettings settings) {
        return RiftCreatureUI.show(data, syncManager, settings);
    }

    @Override
    @Nullable
    public EntityAgeable createChild(@NotNull EntityAgeable ageable) {
        Breeding breeding = this.creatureType.getBreeding();
        if (breeding == null || breeding.method() == Breeding.Method.PREGNANCY
                || !(ageable instanceof RiftCreature mate) || !this.canMateWith(mate)) return null;
        EntityPlayer player = this.getLoveCause();
        if (player == null) player = mate.getLoveCause();
        UUID owner = player == null ? this.getOwnerId() : player.getUniqueID();
        return new RiftIncubation(this.world, this.creatureType, owner);
    }

    @NotNull
    public RiftCometDiveHelper getCometDiveHelper() {
        return this.cometDiveHelper;
    }

    @NotNull
    public Pose getCometPose() {
        if (!this.hasProperty(RiftCometDiveHelper.POSE)) return Pose.NORMAL;
        return Pose.values()[(int) this.getProperty(RiftCometDiveHelper.POSE).getValue()];
    }

    @NotNull
    public IdleAiRate getIdleAiRate() {
        if (!RiftGeneralConfig.creatures.distanceBasedAI || this.world.isRemote || this.isTamed() || this.isInvader()) {
            return IdleAiRate.FULL;
        }

        // Cache only distance. A hit, move or landing request takes effect immediately.
        long now = this.world.getTotalWorldTime();
        if (now >= this.nextPlayerDistanceCheck) {
            this.nearbyPlayerRate = IdleAiRate.forPlayers(this, this.world.playerEntities);
            this.nextPlayerDistanceCheck = now + 5 - Math.floorMod(now + this.getEntityId(), 5);
        }
        if (this.nearbyPlayerRate == IdleAiRate.FULL || this.isBeingRidden() || this.isRiding() || this.getLeashed()
                || this.isTemporaryAlly() || this.getTamingProgress() > 0f || this.isInLove()
                || this.getAttackTarget() != null || this.getRevengeTarget() != null
                || this.getWasRecentlyHit() || this.hurtTime > 0 || !this.getCurrentMove().isEmpty()
                || this.isLeaping() || this.isBurrowing() || this.fallDistance > 0f || this.isAiLandingRequested()) {
            return IdleAiRate.FULL;
        }
        return this.nearbyPlayerRate;
    }

    public boolean canStartIdleTask() {
        return this.getIdleAiRate().allowsTask(this.world.getTotalWorldTime(), this.getEntityId(), 3);
    }

    // RiftLibrary applies yaw before caching the seat for both the camera and the passenger renderer.
    private class CreatureRidePosList extends DynamicRidePosList {
        private CreatureRidePosList() {
            super(RiftCreature.this, RiftCreature.this.animData);
        }

        @Override
        @Nullable
        public Vec3d getControllerWorldPos() {
            Vec3d seat = super.getControllerWorldPos();
            if (seat == null) return null;

            RiftCreature creature = RiftCreature.this;
            float partialTicks = creature.world.isRemote ? Minecraft.getMinecraft().getRenderPartialTicks() : 1f;
            Float pitch = creature.getAquaticBodyPitch(partialTicks);
            if (pitch == null) return seat;

            Vec3d origin = creature.getPositionVector();
            Quaternionf tilt = CreatureAnimationData.bodyTilt(creature.animData.getModelYaw(), pitch);
            return origin.add(VectorUtils.rotateVectorWithQuaternion(seat.subtract(origin), tilt));
        }
    }
}
