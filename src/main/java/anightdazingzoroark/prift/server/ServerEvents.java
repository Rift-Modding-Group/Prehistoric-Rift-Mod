package anightdazingzoroark.prift.server;

import anightdazingzoroark.prift.api.PrehistoricRiftAPI;
import anightdazingzoroark.prift.api.creature.Element;
import anightdazingzoroark.prift.api.creature.ICreature;
import anightdazingzoroark.prift.api.util.QuadConsumer;
import anightdazingzoroark.prift.server.entity.RiftDamage;
import anightdazingzoroark.prift.server.block.RiftBlocks;
import anightdazingzoroark.prift.server.config.RiftGeneralConfig;
import anightdazingzoroark.prift.server.effect.RiftEffects;
import anightdazingzoroark.prift.server.effect.RiftParalysisEffect;
import anightdazingzoroark.prift.server.effect.RiftStunnedEffect;
import anightdazingzoroark.prift.server.entity.ai.RiftAvoidStinkBomb;
import anightdazingzoroark.prift.server.entity.RiftVineCage;
import anightdazingzoroark.prift.server.entity.creature.RiftCreature;
import anightdazingzoroark.prift.server.item.RiftItems;
import anightdazingzoroark.prift.server.properties.OtherEntityProperties;
import anightdazingzoroark.prift.util.RiftUtil;
import net.minecraft.block.Block;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.EnumCreatureAttribute;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.passive.EntityTameable;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.MobEffects;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EnumHand;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.util.text.event.ClickEvent;
import net.minecraftforge.event.entity.EntityJoinWorldEvent;
import net.minecraftforge.event.entity.EntityTravelToDimensionEvent;
import net.minecraftforge.event.entity.living.*;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.world.BlockEvent;
import net.minecraftforge.event.world.GetCollisionBoxesEvent;
import anightdazingzoroark.prift.server.block.CreatureBoxBlock;
import anightdazingzoroark.prift.api.creature.RiftCreatureEnums.CreatureDeployment;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.common.eventhandler.Event;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.PlayerEvent;
import net.minecraftforge.fml.common.registry.ForgeRegistries;
import org.jetbrains.annotations.NotNull;
import valkyrienwarfare.api.IPhysicsEntity;
import valkyrienwarfare.api.IShipData;
import valkyrienwarfare.api.RiftedValkyriumAPI;

public class ServerEvents {
    @SubscribeEvent
    public void onLivingUpdate(@NotNull LivingEvent.LivingUpdateEvent event) {
        if (RiftStunnedEffect.blocksActions(event.getEntityLiving())) RiftStunnedEffect.stopActions(event.getEntityLiving());
        if (event.getEntityLiving().world.isRemote) return;

        //cloaking clears targets
        if (event.getEntityLiving() instanceof RiftCreature invader && invader.isInvader()) return;
        if (event.getEntityLiving() instanceof EntityLiving entityLiving) {
            for (Entity target = entityLiving.getAttackTarget(); target != null; target = target.getRidingEntity()) {
                if (target instanceof RiftCreature creature && creature.isCloaked()) {
                    entityLiving.setAttackTarget(null);
                    break;
                }
            }
        }
    }

    @SubscribeEvent
    public void onGetCollisionBoxes(@NotNull GetCollisionBoxesEvent event) {
        for (RiftVineCage cage : event.getWorld().getEntitiesWithinAABB(RiftVineCage.class, event.getAabb(), RiftVineCage::isActive)) {
            for (AxisAlignedBB wall : RiftVineCage.getWallBounds(cage.getEntityBoundingBox())) {
                if (wall.intersects(event.getAabb())) event.getCollisionBoxesList().add(wall);
            }
        }
    }

    @SubscribeEvent
    public void onBreakSpeed(@NotNull net.minecraftforge.event.entity.player.PlayerEvent.BreakSpeed event) {
        //make paralysis slow down breaking
        event.setNewSpeed(event.getNewSpeed() * (float) RiftParalysisEffect.getSpeedMultiplier(event.getEntityPlayer()));

        //make snowed prevent breaking
        OtherEntityProperties otherEntityProperties = OtherEntityProperties.get(event.getEntityPlayer());
        if (RiftStunnedEffect.blocksActions(event.getEntityPlayer())
                || otherEntityProperties != null && otherEntityProperties.isSnowed()) event.setNewSpeed(0f);
    }

    @SubscribeEvent
    public void onLivingAttack(@NotNull LivingAttackEvent event) {
        // Fire shatters the shield even when hurt resistance prevents health damage.
        if (!event.getEntityLiving().world.isRemote && event.getSource().isFireDamage()) {
            OtherEntityProperties shieldProperties = OtherEntityProperties.get(event.getEntityLiving());
            if (shieldProperties != null && shieldProperties.hasGlacialShield()) shieldProperties.setGlacialShield(0);
        }
        if (!(event.getSource().getTrueSource() instanceof EntityLivingBase attacker)) return;
        OtherEntityProperties properties = OtherEntityProperties.get(attacker);
        if (RiftStunnedEffect.blocksActions(attacker) || properties != null && properties.isSnowed()) event.setCanceled(true);
    }

    @SubscribeEvent
    public void onHitEntity(@NotNull LivingHurtEvent event) {
        if (event.getEntityLiving() == null || event.getSource() instanceof RiftDamage.CometDamageSource) return;

        //grant player immunity to entity attacks when riding
        if (event.getEntityLiving() instanceof EntityPlayer && event.getEntityLiving().getRidingEntity() instanceof RiftCreature
                && !(event.getSource().getTrueSource() instanceof EntityPlayer)
        ) {
            event.setCanceled(true);
        }

        //make defense down increase damage taken
        if (event.getEntityLiving().isPotionActive(RiftEffects.DEFENSE_DOWN)) {
            PotionEffect defenseDown = event.getEntityLiving().getActivePotionEffect(RiftEffects.DEFENSE_DOWN);
            if (defenseDown == null) return;
            float damageMultiplier = (defenseDown.getAmplifier() + 1f) / 10f + 1f;
            event.setAmount(event.getAmount() * damageMultiplier);
        }

        event.setAmount(event.getAmount() * OtherEntityProperties.getAquaRingDamageMultiplier(event.getEntityLiving(), event.getSource()));
        event.setAmount(event.getAmount() * OtherEntityProperties.getGlacialShieldDamageMultiplier(event.getEntityLiving(), event.getSource()));

        //for increasing bide damage
        if (event.getEntityLiving() instanceof RiftCreature creature && creature.getCurrentMove().equals("bide")
                && creature.getCreatureMoves().isWindingUp()
        ) {
            double newDamage = (double) creature.getProperty("BideReceivedDamage").getValue() + Math.max(event.getAmount(), 0);
            creature.setProperty("BideReceivedDamage", newDamage);
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onCreatureDamageDealt(@NotNull LivingDamageEvent event) {
        EntityLivingBase target = event.getEntityLiving();
        DamageSource source = event.getSource();
        if (target.world.isRemote || event.getAmount() <= 0f
                || !(source.getTrueSource() instanceof RiftCreature attacker) || attacker == target) return;

        QuadConsumer<ICreature, EntityLivingBase, Float, Boolean> effect = attacker.getPhaseConfiguration().getOnDamageDealt();
        if (effect == null) return;

        // Projectiles and lingering effects can land after the attacker has changed moves.
        boolean madeContact;
        if (source instanceof RiftDamage.RiftElementDamageSource elemental) madeContact = elemental.makesContact;
        else madeContact = source.getImmediateSource() == attacker && source.getDamageType().equals("mob");
        effect.accept(attacker, target, event.getAmount(), madeContact);
    }

    @SubscribeEvent
    public void blockBreakEvent(@NotNull BlockEvent.BreakEvent event) {
        OtherEntityProperties properties = OtherEntityProperties.get(event.getPlayer());
        if (RiftStunnedEffect.blocksActions(event.getPlayer()) || properties != null && properties.isSnowed()) {
            event.setCanceled(true);
            return;
        }

        //make sure that a creature box cannot be broken
        //no matter what when it has creatures inside
        if (event.getState().getBlock() instanceof CreatureBoxBlock && CreatureBoxBlock.isOccupied(event.getWorld(), event.getPos())) {
            event.setCanceled(true);
        }
    }

    //make sure creatures cannot enter portals when
    //deployed from a creature box
    @SubscribeEvent
    public void restrictDeployedCreatureTravel(EntityTravelToDimensionEvent event) {
        if (event.getEntity() instanceof RiftCreature creature && creature.getDeploymentType() == CreatureDeployment.BASE) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public void addStinkBombGoal(EntityJoinWorldEvent event) {
        if (event.getWorld().isRemote || !(event.getEntity() instanceof EntityLiving entityLiving)) return;

        OtherEntityProperties otherEntityProperties = OtherEntityProperties.get(entityLiving);
        if (otherEntityProperties == null || otherEntityProperties.hasStinkBombGoal()) return;
        if (entityLiving instanceof RiftCreature creature && creature.isInvader()
                && creature.getEntityData().hasKey(RiftAvoidStinkBomb.INVASION_ORIGIN)) {
            otherEntityProperties.setStinkBombed(true);
        }
        entityLiving.tasks.addTask(-1, new RiftAvoidStinkBomb(entityLiving));
        otherEntityProperties.setHasStinkBombGoal(true);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void setAttackTargeting(LivingSetAttackTargetEvent event) {
        if (!(event.getEntityLiving() instanceof EntityLiving entityLiving) || event.getTarget() == null) return;
        if (RiftStunnedEffect.blocksActions(entityLiving)) {
            event.setNewTarget(null);
            return;
        }
        if (entityLiving instanceof RiftCreature invader && invader.isInvader()) {
            OtherEntityProperties properties = OtherEntityProperties.get(invader);
            if (properties != null && properties.isStinkBombed()) event.setNewTarget(null);
            return;
        }

        //make sure that when a player is riding, entities that would attack it will
        //be redirected to the creature it is riding on
        if (event.getTarget() instanceof EntityPlayer player && player.getRidingEntity() instanceof RiftCreature riddenCreature) {
            event.setNewTarget(riddenCreature);
        }

        for (Entity target = event.getTarget(); target != null; target = target.getRidingEntity()) {
            if (target instanceof RiftCreature creature && creature.isCloaked()) {
                event.setNewTarget(null);
                return;
            }
        }

        OtherEntityProperties properties = OtherEntityProperties.get(entityLiving);
        if (properties == null) return;
        if (properties.isStinkBombed()) event.setNewTarget(null);
        else if (properties.isHypnotized()) {
            RiftCreature hypnotizer = properties.getHypnotizer();
            if (hypnotizer == null || event.getTarget() != hypnotizer.getHypnosisTarget(entityLiving)) {
                event.setNewTarget(null);
            }
        }
    }

    @SubscribeEvent
    public void onPlayerJoin(PlayerEvent.PlayerLoggedInEvent event) {
        //make people join le discord
        if (!RiftGeneralConfig.other.showJoinDiscordMessage) return;
        TextComponentString message = new TextComponentString("Click here to join the Discord server for this mod to hang out and receive updates! We beg you!");
        message.getStyle().setClickEvent(new ClickEvent(ClickEvent.Action.OPEN_URL, "https://discord.gg/JnjQtkVt8R"));
        message.getStyle().setUnderlined(true);
        event.player.sendMessage(message);
    }

    @SubscribeEvent
    public void livingDropsEvent(@NotNull LivingDropsEvent event) {
        EntityLivingBase victim = event.getEntityLiving();

        //prevent loot exploits by making hypnotized mobs not drop anything
        if (PrehistoricRiftAPI.isHypnotized(victim)) {
            event.setCanceled(true);
            return;
        }

        //to reduce potential lag, mobs killed by wild creatures will not drop items
        if (event.getSource().getTrueSource() instanceof RiftCreature creature
                && !creature.isTamed() && RiftGeneralConfig.creatures.creatureKillNoLoot
                && !(victim instanceof EntityPlayer)
                && !(victim instanceof EntityTameable tameable && tameable.isTamed())
        ) {
            event.setCanceled(true);
            return;
        }

        //manage hemolymph and chitin drops
        if (RiftGeneralConfig.other.dropHemolymph && !(victim instanceof RiftCreature)
                && victim.getCreatureAttribute() == EnumCreatureAttribute.ARTHROPOD
                && victim.world.getGameRules().getBoolean("doMobLoot")
        ) {
            Item hemolymph = victim.isBurning() ? RiftItems.COOKED_HEMOLYMPH : RiftItems.RAW_HEMOLYMPH;
            for (Item item : new Item[]{RiftItems.CHITIN, hemolymph}) {
                ItemStack stack = new ItemStack(item, victim.getRNG().nextInt(1, 4));
                EntityItem drop = new EntityItem(victim.world, victim.posX, victim.posY, victim.posZ, stack);
                drop.setDefaultPickupDelay();
                event.getDrops().add(drop);
            }
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void livingDeathEvent(LivingDeathEvent event) {
        if (event.getEntityLiving().world.isRemote) return;
        OtherEntityProperties properties = OtherEntityProperties.get(event.getEntityLiving());
        if (properties != null && (int) properties.get("FreezeDuration") > 0) properties.setFreeze(0);
        if (event.getSource().getTrueSource() instanceof RiftCreature creature && creature.isTamed()) {
            EntityLivingBase defeatedEntity = event.getEntityLiving();
            EntityPlayer owner = creature.getOwner() instanceof EntityPlayer player ? player : null;

            //alert owner about killing
            //vanilla death message in place of this
            if (owner != null && (!(defeatedEntity instanceof EntityTameable tameable) || !tameable.isTamed())) {
                owner.sendStatusMessage(
                        new TextComponentTranslation("party.warning.killed_mob", creature.getName(), defeatedEntity.getName()),
                        false
                );
            }

            //give xp from dead entity to creature
            creature.addXP(defeatedEntity.getExperiencePoints(owner));
        }
    }

    @SubscribeEvent
    public void redirectCreatureKillXP(LivingExperienceDropEvent event) {
        if (event.getEntityLiving().getLastDamageSource() != null
                && event.getEntityLiving().getLastDamageSource().getTrueSource() instanceof RiftCreature creature
                && creature.isTamed()
        ) {
            event.setDroppedExperience(0);
        }
    }

    @SubscribeEvent
    public void onAddPotion(PotionEvent.PotionApplicableEvent event) {
        //poison and steel creatures immune to poison effect
        if (event.getPotionEffect().getPotion() == MobEffects.POISON && event.getEntityLiving() instanceof RiftCreature creature
                && (creature.hasElement(Element.POISON) || creature.hasElement(Element.STEEL))
        ) {
            event.setResult(Event.Result.DENY);
        }
        //coelophysis natural poison immunity
        if (event.getPotionEffect().getPotion() == MobEffects.POISON && event.getEntityLiving() instanceof RiftCreature creature
                && creature.getCreatureType().getName().equals("coelophysis")
        ) {
            event.setResult(Event.Result.DENY);
        }
    }

    //block certain blocks from being placable on platform entities
    @SubscribeEvent
    public void onPlaceBlock(BlockEvent.EntityPlaceEvent event) {
        if (event.getEntity() instanceof EntityLivingBase living && RiftStunnedEffect.blocksActions(living)) {
            event.setCanceled(true);
            return;
        }
        if (!Loader.isModLoaded("valkyrienskies")) return;

        IShipData shipData = RiftedValkyriumAPI.getShipManagingBlock(event.getWorld(), event.getPos()).orElse(null);
        if (shipData == null) return;

        Entity entity = RiftUtil.getEntityWithUUID(event.getWorld(), shipData.getEntityPeggedToUUID());
        if (!(entity instanceof RiftCreature creature) || !creature.isPlatformEquipped()) return;

        Block blockToPlace = event.getPlacedBlock().getBlock();
        if (blockToPlace == RiftBlocks.CREATURE_BOX) event.setCanceled(true);
    }

    //block linker from being usable on platform entities
    @SubscribeEvent
    public void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        if (RiftStunnedEffect.blocksActions(event.getEntityPlayer())) {
            event.setCanceled(true);
            return;
        }
        if (!Loader.isModLoaded("valkyrienskies")) return;

        IShipData shipData = RiftedValkyriumAPI.getShipManagingBlock(event.getWorld(), event.getPos()).orElse(null);
        if (shipData == null) return;

        Entity entity = RiftUtil.getEntityWithUUID(event.getWorld(), shipData.getEntityPeggedToUUID());
        if (!(entity instanceof RiftCreature creature) || !creature.isPlatformEquipped()) return;

        Item linkerStickItem = ForgeRegistries.ITEMS.getValue(new ResourceLocation("valkyrienskies", "entity_ship_linker_stick"));
        if (event.getEntityPlayer().getHeldItem(EnumHand.MAIN_HAND).getItem() != linkerStickItem) return;

        event.setCanceled(true);
    }

    @SubscribeEvent
    public void onPlayerAttack(@NotNull AttackEntityEvent event) {
        if (RiftStunnedEffect.blocksActions(event.getEntityPlayer())) event.setCanceled(true);
    }

    @SubscribeEvent
    public void onLeftClickBlock(@NotNull PlayerInteractEvent.LeftClickBlock event) {
        if (RiftStunnedEffect.blocksActions(event.getEntityPlayer())) event.setCanceled(true);
    }

    @SubscribeEvent
    public void onRightClickItem(@NotNull PlayerInteractEvent.RightClickItem event) {
        if (RiftStunnedEffect.blocksActions(event.getEntityPlayer())) event.setCanceled(true);
    }

    @SubscribeEvent
    public void onEntityInteract(@NotNull PlayerInteractEvent.EntityInteract event) {
        if (RiftStunnedEffect.blocksActions(event.getEntityPlayer())) event.setCanceled(true);
    }

    @SubscribeEvent
    public void onEntityInteractSpecific(@NotNull PlayerInteractEvent.EntityInteractSpecific event) {
        if (RiftStunnedEffect.blocksActions(event.getEntityPlayer())) event.setCanceled(true);
    }

    @SubscribeEvent
    public void onStartUsingItem(@NotNull LivingEntityUseItemEvent.Start event) {
        if (RiftStunnedEffect.blocksActions(event.getEntityLiving())) event.setCanceled(true);
    }

    @SubscribeEvent
    public void onLivingJump(@NotNull LivingEvent.LivingJumpEvent event) {
        EntityLivingBase entity = event.getEntityLiving();
        if (RiftStunnedEffect.blocksActions(entity) && !(entity instanceof RiftCreature creature && creature.isLeaping())) {
            entity.motionY = Math.min(entity.motionY, 0D);
            entity.setJumping(false);
        }
    }
}
