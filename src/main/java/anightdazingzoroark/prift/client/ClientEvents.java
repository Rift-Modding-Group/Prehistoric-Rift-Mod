package anightdazingzoroark.prift.client;

import anightdazingzoroark.prift.server.effect.RiftStunnedEffect;
import anightdazingzoroark.prift.server.properties.OtherEntityProperties;
import anightdazingzoroark.prift.api.util.MathUtil;
import anightdazingzoroark.prift.server.entity.ai.pathfinding.RiddenLeapRequest;
import anightdazingzoroark.prift.client.hud.PlayerPartyHUD;
import anightdazingzoroark.prift.client.hud.RidingCreatureHUD;
import anightdazingzoroark.prift.client.hud.TameProgressHUD;
import anightdazingzoroark.prift.client.rendering.entity.RiftCreatureRenderer;
import anightdazingzoroark.prift.client.ui.RiftPartyScreen;
import anightdazingzoroark.prift.api.creature.builder.CreatureMoveBuilder;
import anightdazingzoroark.prift.api.creature.builder.CreatureMoveBuilder.RiddenAimingType;
import anightdazingzoroark.prift.api.creature.builder.CreatureMoveChargeupBuilder;
import anightdazingzoroark.prift.api.creature.builder.CreatureMoveChargeupBuilder.ChargeType;
import anightdazingzoroark.prift.api.creature.builder.CreatureMoveChargeupBuilder.ChargeupPhase;
import anightdazingzoroark.prift.server.entity.ai.pathfinding.RiftCreatureLeapHelper;
import anightdazingzoroark.prift.server.entity.creatureMoves.aiming.RiddenAimTarget;
import anightdazingzoroark.prift.server.entity.creature.RiftCreature;
import anightdazingzoroark.prift.server.entity.creature.builders.CryodrakonBuilder;
import anightdazingzoroark.prift.server.sound.RiftSounds;
import anightdazingzoroark.prift.server.entity.creature.RiftCreatureGuiData;
import anightdazingzoroark.prift.server.entity.creature.RiftCreatureGuiFactory;
import anightdazingzoroark.prift.server.entity.largeWeapon.RiftLargeWeapon;
import anightdazingzoroark.prift.server.message.*;
import com.cleanroommc.client.input.mouse.MouseTurnEvent;
import com.cleanroommc.modularui.factory.GuiManager;
import com.cleanroommc.modularui.factory.ClientGUI;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.audio.PositionedSoundRecord;
import net.minecraft.client.gui.inventory.GuiInventory;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.Entity;
import net.minecraft.init.SoundEvents;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.SoundEvent;
import net.minecraftforge.event.entity.EntityJoinWorldEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.client.GuiIngameForge;
import net.minecraftforge.client.event.EntityViewRenderEvent;
import net.minecraftforge.client.event.GuiOpenEvent;
import net.minecraftforge.client.event.InputUpdateEvent;
import net.minecraftforge.client.event.MouseEvent;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.client.event.RenderLivingEvent;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.InputEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.apache.commons.lang3.tuple.ImmutablePair;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.input.Keyboard;

import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

@SideOnly(Side.CLIENT)
public class ClientEvents {
    @NotNull
    private final RidingCreatureHUD ridingCreatureHUD = new RidingCreatureHUD();
    @NotNull
    private final CameraHandler cameraHandler = new CameraHandler();
    private int riddenCreatureId = -1;
    private boolean moveHotbarActive;
    private boolean usingRidingMove;
    private boolean ridingAimActive;
    private int ridingAimMove = -1;
    @NotNull
    private String releasedRidingAimMove = "";
    private int selectedRidingMove;
    private int riddenLeapChargeStartTick = -1;
    private boolean riddenLeapFullyCharged;
    private boolean ridingLeapAimActive;
    private int riddenLeapCooldownDisplayChargeTicks;
    private int riddenSprintStartTick = -1;
    private int riddenSprintCooldownDisplayTicks;
    @Nullable
    private RiftCreatureRenderer.RiderPass riderAimPass;
    @NotNull
    private RiftCreatureRenderer.FadeState riderAimVisibility = new RiftCreatureRenderer.FadeState(false, 1f);
    private int translucentRiderId = -1;
    @NotNull
    private final Map<RiftCreature, CryodrakonFlightSound> flightSounds = new IdentityHashMap<>();

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void onRidingMouseTurn(@NotNull MouseTurnEvent event) {
        if (RiftStunnedEffect.blocksActions(event.getPlayer())) {
            event.setCanceled(true);
            return;
        }
        if (!(event.getPlayer().getRidingEntity() instanceof RiftCreature creature)
                || creature.getControllingPassenger() != event.getPlayer()) return;

        // Lock both mouse axes during release when the move only permits aiming while charging.
        CreatureMoveBuilder move = creature.getCreatureMoves().getMoveBuilderCurrentMove();
        if (move != null
                && creature.getCreatureMoves().currentMoveMatches(creature.getCurrentMove(), ChargeupPhase.RELEASING)
                && (creature.isRiddenAimLocked()
                || move.getRiddenAimingType() == RiddenAimingType.CHARGE
                && creature.getRushState().move().equals(creature.getCurrentMove()))
        ) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onRiderRenderPre(@NotNull RenderLivingEvent.Pre<?> event) {
        if (event.getEntity() instanceof RiftCreature) return;
        this.translucentRiderId = -1;
        this.riderAimVisibility = new RiftCreatureRenderer.FadeState(false, 1f);
        if (event.getEntity() instanceof EntityPlayer player) {
            this.riderAimVisibility = RiftCreatureRenderer.getRiderAimVisibility(player);
        }
        for (Entity mount = event.getEntity().getRidingEntity(); mount != null; mount = mount.getRidingEntity()) {
            if (mount instanceof RiftCreature creature && creature.isCloaked()) {
                this.riderAimVisibility = new RiftCreatureRenderer.FadeState(true, RiftCreatureRenderer.CLOAKED_OPACITY);
                break;
            }
        }
        if (this.riderAimVisibility.opacity() >= 1f) return;
        this.riderAimPass = RiftCreatureRenderer.RiderPass.capture(this.riderAimPass);
        if (this.riderAimPass != null) this.translucentRiderId = event.getEntity().getEntityId();
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onRiderRenderPost(@NotNull RenderLivingEvent.Post<?> event) {
        if (event.getEntity().getEntityId() != this.translucentRiderId || this.riderAimPass == null) return;
        this.riderAimPass.composite(this.riderAimVisibility.opacity(), this.riderAimVisibility.fading());
        this.translucentRiderId = -1;
    }

    /**
     * block default inventory opening when riding on a creature
     * and open creature inventory instead
     * */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void onRiddenCreatureInventoryOpen(GuiOpenEvent event) {
        Minecraft minecraft = Minecraft.getMinecraft();
        if (!(event.getGui() instanceof GuiInventory) || minecraft.player == null) return;
        if (!(minecraft.player.getRidingEntity() instanceof RiftCreature creature) || creature.getControllingPassenger() != minecraft.player) return;

        if (this.usingRidingMove) this.releaseSelectedRidingMove();
        this.stopRidingAim();
        this.riddenLeapChargeStartTick = -1;
        this.riddenLeapFullyCharged = false;
        event.setCanceled(true);
        GuiManager.openFromClient(RiftCreatureGuiFactory.INSTANCE, new RiftCreatureGuiData(minecraft.player, creature));
    }

    /**
     * keybinds are dealt with here
     * */
    @SubscribeEvent(priority = EventPriority.NORMAL, receiveCanceled = true)
    public void onKeyInput(InputEvent.KeyInputEvent event) {
        Minecraft minecraft = Minecraft.getMinecraft();
        if (minecraft.player == null || RiftStunnedEffect.blocksActions(minecraft.player)) return;

        if (minecraft.currentScreen == null && minecraft.player.getRidingEntity() instanceof RiftLargeWeapon
                && Keyboard.getEventKeyState() && Keyboard.getEventKey() == minecraft.gameSettings.keyBindAttack.getKeyCode()) {
            RiftMessages.WRAPPER.sendToServer(new RiftRidingActionMessage(
                    RiftRidingActionMessage.Action.FIRE_LARGE_WEAPON, 0, true));
            return;
        }

        //---for party HUD---
        if (RiftControls.SWITCH_PARTY_MEMBER_UP.isPressed()) {
            RiftMessages.WRAPPER.sendToServer(new RiftPartyActionMessage(RiftPartyActionMessage.Action.SELECT_PREVIOUS));
            minecraft.getSoundHandler().playSound(PositionedSoundRecord.getMasterRecord(SoundEvents.UI_BUTTON_CLICK, 1f));
        }
        if (RiftControls.SWITCH_PARTY_MEMBER_DOWN.isPressed()) {
            RiftMessages.WRAPPER.sendToServer(new RiftPartyActionMessage(RiftPartyActionMessage.Action.SELECT_NEXT));
            minecraft.getSoundHandler().playSound(PositionedSoundRecord.getMasterRecord(SoundEvents.UI_BUTTON_CLICK, 1f));
        }
        if (RiftControls.DEPLOY_PARTY_MEMBER.isPressed()) {
            RiftMessages.WRAPPER.sendToServer(new RiftPartyActionMessage(RiftPartyActionMessage.Action.DEPLOY_OR_DISMISS));
            minecraft.getSoundHandler().playSound(PositionedSoundRecord.getMasterRecord(SoundEvents.UI_BUTTON_CLICK, 1f));
        }
        if (RiftControls.TELEPORT_PARTY_MEMBER.isPressed() && minecraft.currentScreen == null) {
            RiftMessages.WRAPPER.sendToServer(new RiftPartyActionMessage(RiftPartyActionMessage.Action.TELEPORT_SELECTED));
            minecraft.getSoundHandler().playSound(PositionedSoundRecord.getMasterRecord(SoundEvents.UI_BUTTON_CLICK, 1f));
        }
        if (RiftControls.OPEN_PARTY_MENU.isPressed() && minecraft.currentScreen == null) {
            ClientGUI.open(new RiftPartyScreen());
        }

        //---for riding controls---
        RiftCreature riddenCreature = this.updateRidingState(minecraft);
        if (riddenCreature == null) return;

        //for changing between item hotbar and move hotbar
        if (RiftControls.TOGGLE_RIDING_MOVE_HOTBAR.isPressed()) {
            if (this.moveHotbarActive && this.usingRidingMove) this.releaseSelectedRidingMove();
            if (this.moveHotbarActive) this.stopRidingAim();
            this.riddenLeapChargeStartTick = -1;
            this.riddenLeapFullyCharged = false;

            this.moveHotbarActive = !this.moveHotbarActive;
            //block default mouse actions
            if (this.moveHotbarActive) {
                RiftMessages.WRAPPER.sendToServer(new RiftRidingActionMessage(
                        RiftRidingActionMessage.Action.SET_BLOCK_BREAK, 0, false
                ));
                KeyBinding.setKeyBindState(minecraft.gameSettings.keyBindAttack.getKeyCode(), false);
                KeyBinding.setKeyBindState(minecraft.gameSettings.keyBindUseItem.getKeyCode(), false);
                KeyBinding.setKeyBindState(minecraft.gameSettings.keyBindPickBlock.getKeyCode(), false);
            }
            minecraft.getSoundHandler().playSound(PositionedSoundRecord.getMasterRecord(SoundEvents.UI_BUTTON_CLICK, 1f));
        }

        //toggle independent block breaking outside move selection
        boolean toggleBlockBreakPressed = RiftControls.TOGGLE_RIDING_BLOCK_BREAK.isPressed();
        if (!this.moveHotbarActive && minecraft.currentScreen == null && toggleBlockBreakPressed) {
            RiftMessages.WRAPPER.sendToServer(new RiftRidingActionMessage(
                    RiftRidingActionMessage.Action.SET_BLOCK_BREAK,
                    0,
                    !riddenCreature.getUseBlockBreak()
            ));
            minecraft.getSoundHandler().playSound(PositionedSoundRecord.getMasterRecord(SoundEvents.UI_BUTTON_CLICK, 1f));
        }

        int eventKey = Keyboard.getEventKey();
        boolean keyPressed = Keyboard.getEventKeyState();

        //use keybinds for hotbar for manual move selection
        if (this.moveHotbarActive && minecraft.currentScreen == null && keyPressed && !this.riddenLeapFullyCharged
                && this.releasedRidingAimMove.isEmpty()) {
            int moveCount = riddenCreature.getCreatureMoves().getUsableMoves().size();
            for (int hotbarSlot = 0; hotbarSlot < minecraft.gameSettings.keyBindsHotbar.length; hotbarSlot++) {
                KeyBinding hotbarBinding = minecraft.gameSettings.keyBindsHotbar[hotbarSlot];
                if (!hotbarBinding.isActiveAndMatches(eventKey)) continue;

                hotbarBinding.isPressed();
                if (hotbarSlot < moveCount && hotbarSlot != this.selectedRidingMove) {
                    this.stopRidingAim();
                    this.selectedRidingMove = hotbarSlot;
                }
                break;
            }
        }

        //make ridden creature jump
        if (eventKey == minecraft.gameSettings.keyBindJump.getKeyCode()) {
            if (keyPressed) {
                if (minecraft.currentScreen == null && !riddenCreature.isFlying() && !riddenCreature.isInSwimmableBlock()
                        && riddenCreature.getNavigationBuilder().getCanFly()
                        && riddenCreature.riderCanControl() && !riddenCreature.isBoxSitting()
                        && !riddenCreature.bodyTouchingLiquid()
                ) {
                    riddenCreature.setRiddenSwimDirection(1);
                    RiftMessages.WRAPPER.sendToServer(new RiftRidingActionMessage(
                            RiftRidingActionMessage.Action.SET_SWIM_DIRECTION, 1, false
                    ));
                }
                else if (this.riddenLeapChargeStartTick < 0 && riddenCreature.getCreatureMoveHelper().getLeapHelper().canChargeRiddenLeap(minecraft.player)) {
                    this.riddenLeapChargeStartTick = minecraft.player.ticksExisted;
                    this.riddenLeapFullyCharged = false;
                }
            }
            else if (this.riddenLeapChargeStartTick >= 0) {
                int chargeTicks = Math.clamp(
                        minecraft.player.ticksExisted - this.riddenLeapChargeStartTick + 1,
                        1, RiftCreatureLeapHelper.MAXIMUM_RIDDEN_LEAP_CHARGE_TICKS
                );
                boolean movingForward = minecraft.gameSettings.keyBindForward.isKeyDown() || minecraft.player.movementInput.moveForward > 0f;
                if (!riddenCreature.getCreatureMoveHelper().getLeapHelper().isRiddenLeapPendingOrActive()) {
                    if (this.ridingLeapAimActive) this.stopRidingAim();
                    this.riddenLeapCooldownDisplayChargeTicks = chargeTicks;
                    riddenCreature.getCreatureMoveHelper().getLeapHelper().jumpFromRider(minecraft.player, new RiddenLeapRequest.Charged(chargeTicks, movingForward));
                    RiftMessages.WRAPPER.sendToServer(new RiftRidingActionMessage(RiftRidingActionMessage.Action.JUMP, chargeTicks, movingForward));
                }
                this.riddenLeapChargeStartTick = -1;
                this.riddenLeapFullyCharged = false;
            }
        }

        //make ridden creature sprint
        if (eventKey == minecraft.gameSettings.keyBindSprint.getKeyCode()) {
            RiftMessages.WRAPPER.sendToServer(new RiftRidingActionMessage(
                    RiftRidingActionMessage.Action.SET_SPRINTING, this.selectedRidingMove, keyPressed
            ));
        }
    }

    /**
     * operations that require constant updates happen here
     * */
    @SubscribeEvent
    public void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;

        Minecraft minecraft = Minecraft.getMinecraft();
        this.flightSounds.entrySet().removeIf(entry -> {
            RiftCreature creature = entry.getKey();
            CryodrakonFlightSound sound = entry.getValue();
            if (sound.isDonePlaying()) return true;
            if (minecraft.world == creature.world && minecraft.world.getEntityByID(creature.getEntityId()) == creature
                    && creature.isEntityAlive() && !creature.isSilent()) return false;
            sound.stop();
            return true;
        });
        RiftCreature riddenCreature = this.updateRidingState(minecraft);

        if (riddenCreature != null) {
            int swimDirection = 0;
            if (minecraft.currentScreen == null && minecraft.inGameHasFocus
                    && riddenCreature.riderCanControl() && !riddenCreature.isBoxSitting()
                    && (riddenCreature.isInSwimmableBlock() || riddenCreature.isFlying()
                    || riddenCreature.getNavigationBuilder().getCanFly() && !riddenCreature.bodyTouchingLiquid())) {
                if (minecraft.gameSettings.keyBindJump.isKeyDown()) swimDirection++;
                if (RiftControls.RIDDEN_DESCEND.isKeyDown()) swimDirection--;
            }
            if (riddenCreature.getRiddenSwimDirection() != swimDirection) {
                riddenCreature.setRiddenSwimDirection(swimDirection);
                RiftMessages.WRAPPER.sendToServer(new RiftRidingActionMessage(
                        RiftRidingActionMessage.Action.SET_SWIM_DIRECTION, swimDirection, false
                ));
            }
        }

        if (riddenCreature != null && this.riddenLeapChargeStartTick >= 0
                && riddenCreature.getCreatureMoveHelper().getLeapHelper().isRiddenLeap()) {
            this.riddenLeapChargeStartTick = -1;
            this.riddenLeapFullyCharged = false;
        }
        if (this.riddenLeapChargeStartTick >= 0) {
            if (riddenCreature == null || minecraft.currentScreen != null
                    || !minecraft.gameSettings.keyBindJump.isKeyDown()
                    || !riddenCreature.getCreatureMoveHelper().getLeapHelper().canChargeRiddenLeap(minecraft.player) && !riddenCreature.getCreatureMoveHelper().getLeapHelper().isRiddenLeapPendingOrActive()) {
                this.riddenLeapChargeStartTick = -1;
                this.riddenLeapFullyCharged = false;
                if (this.ridingLeapAimActive && (riddenCreature == null || !riddenCreature.getCreatureMoveHelper().getLeapHelper().isRiddenLeapPendingOrActive())) {
                    this.stopRidingAim();
                }
            }
            else {
                this.riddenLeapFullyCharged = minecraft.player.ticksExisted - this.riddenLeapChargeStartTick + 1
                        >= RiftCreatureLeapHelper.MAXIMUM_RIDDEN_LEAP_CHARGE_TICKS;
            }
        }

        //---tick custom camera stuff---
        if (this.ridingAimActive && riddenCreature == null) {
            this.stopRidingAim();
        }
        else if (this.ridingAimActive) {
            List<ImmutablePair<String, CreatureMoveBuilder>> moves = riddenCreature.getCreatureMoves().getUsableMoves();
            if (!this.moveHotbarActive || minecraft.currentScreen != null
                    || !this.releasedRidingAimMove.isEmpty() && !this.releasedRidingAimMove.equals(riddenCreature.getCurrentMove())
                    || !this.ridingLeapAimActive && (this.ridingAimMove < 0 || this.ridingAimMove >= moves.size()
                    || moves.get(this.ridingAimMove).getValue().getRiddenAimingType() == null)
            ) {
                this.stopRidingAim();
            }
        }
        this.cameraHandler.update(minecraft, riddenCreature, this.moveHotbarActive, this.ridingAimActive);
        if (riddenCreature != null && this.ridingAimActive
                && (!this.ridingLeapAimActive || this.riddenLeapFullyCharged && !riddenCreature.getCreatureMoveHelper().getLeapHelper().isRiddenLeapPendingOrActive())) {
            this.cameraHandler.sendRidingAimUpdate(minecraft, riddenCreature, this.ridingAimMove);
        }

        //---disable sprint key when on sprint cooldown---
        if (riddenCreature != null && !riddenCreature.isSprinting()) minecraft.player.setSprinting(false);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onRidingCameraSetup(EntityViewRenderEvent.CameraSetup event) {
        Minecraft minecraft = Minecraft.getMinecraft();
        RiftCreature riddenCreature = this.updateRidingState(minecraft);
        CameraHandler.RidingCameraAngles cameraAngles = this.cameraHandler.setupRidingCamera(
                minecraft, riddenCreature, event.getEntity(), event.getRenderPartialTicks()
        );
        if (cameraAngles == null) return;
        event.setYaw(cameraAngles.yaw() + 180f);
        event.setPitch(cameraAngles.pitch());
    }

    /**
     * handle fov change when aiming
     * */
    @SubscribeEvent
    public void onRidingCameraFov(EntityViewRenderEvent.FOVModifier event) {
        Minecraft minecraft = Minecraft.getMinecraft();
        RiftCreature riddenCreature = this.updateRidingState(minecraft);
        event.setFOV(this.cameraHandler.modifyRidingCameraFov(
                minecraft, riddenCreature, event.getEntity(),
                event.getRenderPartialTicks(), event.getFOV()
        ));
    }

    /**
     * all mousebound controls happen here
     * */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void onRidingMouseInput(MouseEvent event) {
        Minecraft minecraft = Minecraft.getMinecraft();
        if (minecraft.player == null || minecraft.currentScreen != null) return;
        if (RiftStunnedEffect.blocksActions(minecraft.player)) {
            event.setCanceled(true);
            return;
        }
        if (minecraft.player.getRidingEntity() instanceof RiftLargeWeapon) {
            if (event.getButton() >= 0 && event.getButton() == minecraft.gameSettings.keyBindAttack.getKeyCode() + 100) {
                if (event.isButtonstate()) {
                    RiftMessages.WRAPPER.sendToServer(new RiftRidingActionMessage(
                            RiftRidingActionMessage.Action.FIRE_LARGE_WEAPON, 0, true
                    ));
                }
                event.setCanceled(true);
            }
            return;
        }
        RiftCreature riddenCreature = this.updateRidingState(minecraft);
        if (riddenCreature == null) return;

        if (!this.moveHotbarActive) {
            if (riddenCreature.getUseBlockBreak() && event.getButton() == 0) {
                if (event.isButtonstate()) {
                    RiftMessages.WRAPPER.sendToServer(new RiftRidingActionMessage(
                            RiftRidingActionMessage.Action.START_BLOCK_BREAK, 0, true
                    ));
                }
                event.setCanceled(true);
            }
            return;
        }

        // A released ranged charge keeps its camera and selected move until recovery finishes.
        if (!this.releasedRidingAimMove.isEmpty()) {
            if (event.getButton() >= 0 || event.getDwheel() != 0) event.setCanceled(true);
            return;
        }

        // Releasing aim always leaves the camera, including after the jump charge has been consumed.
        if (this.ridingLeapAimActive && event.getButton() == 1 && !event.isButtonstate()) {
            this.stopRidingAim();
            event.setCanceled(true);
            return;
        }
        boolean leapFullyCharged = this.riddenLeapChargeStartTick >= 0
                && minecraft.player.ticksExisted - this.riddenLeapChargeStartTick + 1
                >= RiftCreatureLeapHelper.MAXIMUM_RIDDEN_LEAP_CHARGE_TICKS;
        // Holding aim keeps the view through landing, without starting a move or retargeting the leap.
        if (this.ridingLeapAimActive && (!leapFullyCharged || riddenCreature.getCreatureMoveHelper().getLeapHelper().isRiddenLeapPendingOrActive())) {
            if (event.getButton() >= 0 || event.getDwheel() != 0) event.setCanceled(true);
            return;
        }
        // A full jump charge owns mouse input until released, independently of the selected move.
        if (leapFullyCharged) {
            this.riddenLeapFullyCharged = true;
            if (event.getButton() == 1) {
                if (event.isButtonstate()) {
                    if (this.usingRidingMove) this.releaseSelectedRidingMove();
                    this.stopRidingAim();
                    this.ridingAimActive = true;
                    this.ridingLeapAimActive = true;
                    this.ridingAimMove = -1;
                    this.cameraHandler.beginRidingAim(riddenCreature, this.ridingAimMove, true);
                    this.cameraHandler.sendRidingAimUpdate(minecraft, riddenCreature, this.ridingAimMove);
                }
                else this.stopRidingAim();
            }
            else if (event.getButton() == 0 && event.isButtonstate() && this.ridingLeapAimActive
                    && !riddenCreature.getCreatureMoveHelper().getLeapHelper().isRiddenLeapPendingOrActive()
            ) {
                RiddenAimTarget target = this.cameraHandler.sendRidingAimUpdate(minecraft, riddenCreature, this.ridingAimMove);
                if (riddenCreature.getCreatureMoveHelper().getLeapHelper().jumpFromRider(minecraft.player, new RiddenLeapRequest.Aimed(target)) != null) {
                    this.riddenLeapCooldownDisplayChargeTicks = RiftCreatureLeapHelper.MAXIMUM_RIDDEN_LEAP_CHARGE_TICKS;
                    RiftMessages.WRAPPER.sendToServer(new RiftRidingLeapMessage(riddenCreature.getEntityId(), target));
                }
            }
            if (event.getButton() >= 0 || event.getDwheel() != 0) event.setCanceled(true);
            return;
        }
        int moveCount = riddenCreature.getCreatureMoves().getUsableMoves().size();
        if (moveCount == 0) return;

        //make scroll switch between moves
        if (event.getDwheel() != 0) {
            int nextMove = Math.floorMod(this.selectedRidingMove + (event.getDwheel() > 0 ? -1 : 1), moveCount);
            if (nextMove != this.selectedRidingMove) this.stopRidingAim();
            this.selectedRidingMove = nextMove;
            event.setCanceled(true);
        }

        //make left click use selected move
        if (event.getButton() == 0) {
            if (event.isButtonstate()) {
                CreatureMoveBuilder selectedMove = riddenCreature.getCreatureMoves().getUsableMoves().get(this.selectedRidingMove).getValue();
                if ((selectedMove.getRiddenAimingType() == RiddenAimingType.RANGED
                        || selectedMove.getRiddenAimingType() == RiddenAimingType.CHARGE)
                        && (!this.ridingAimActive || this.ridingLeapAimActive || this.ridingAimMove != this.selectedRidingMove)
                ) {
                    event.setCanceled(true);
                }
                else {
                    this.usingRidingMove = true;
                    if (this.ridingAimActive) {
                        this.cameraHandler.sendRidingAimUpdate(minecraft, riddenCreature, this.ridingAimMove);
                    }
                    RiftMessages.WRAPPER.sendToServer(new RiftRidingActionMessage(
                            RiftRidingActionMessage.Action.START_MOVE, this.selectedRidingMove, false
                    ));
                }
            }
            else if (this.usingRidingMove) this.releaseSelectedRidingMove();
            event.setCanceled(true);
        }
        //hold right click to aim moves that opt into ridden aiming
        else if (event.getButton() == 1 && !riddenCreature.isLeaping()) {
            CreatureMoveBuilder selectedMove = riddenCreature.getCreatureMoves().getUsableMoves().get(this.selectedRidingMove).getValue();
            if (selectedMove.getRiddenAimingType() != null) {
                //set aim
                if (event.isButtonstate()) {
                    this.ridingAimActive = true;
                    this.ridingAimMove = this.selectedRidingMove;
                    this.riddenLeapChargeStartTick = -1;
                    this.cameraHandler.beginRidingAim(riddenCreature, this.ridingAimMove, false);
                    this.cameraHandler.sendRidingAimUpdate(minecraft, riddenCreature, this.ridingAimMove);
                }
                else {
                    CreatureMoveChargeupBuilder chargeupBuilder = selectedMove.getMoveChargeupBuilder();
                    String moveName = riddenCreature.getCreatureMoves().getUsableMoves().get(this.selectedRidingMove).getKey();
                    boolean retainChargedAim = this.ridingAimActive && this.ridingAimMove == this.selectedRidingMove
                            && (selectedMove.getRiddenAimingType() == RiddenAimingType.RANGED
                            || selectedMove.getRiddenAimingType() == RiddenAimingType.CHARGE)
                            && chargeupBuilder != null && chargeupBuilder.getChargeType() == ChargeType.CHARGE_UP_THEN_RELEASE
                            && moveName.equals(riddenCreature.getCurrentMove());
                    //make sure that releasing aim button while charging means instant release
                    if (retainChargedAim) {
                        this.cameraHandler.sendRidingAimUpdate(minecraft, riddenCreature, this.ridingAimMove);
                        this.releasedRidingAimMove = moveName;
                        this.releaseSelectedRidingMove();
                    }
                    else {
                        if (this.usingRidingMove && chargeupBuilder != null && chargeupBuilder.getChargeType() == ChargeType.CHARGE_UP_WHILE_USE) {
                            this.releaseSelectedRidingMove();
                        }
                        this.stopRidingAim();
                    }
                }
            }
            event.setCanceled(true);
        }
        //clicking middle mouse doesn't do anything beyond move selection via scrolling
        else if (event.getButton() == 2) {
            event.setCanceled(true);
        }
    }

    /**
     * show player party and ridden creature huds
     * */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void onTextOverlayRender(RenderGameOverlayEvent.Text event) {
        Minecraft minecraft = Minecraft.getMinecraft();
        if (minecraft.player == null || minecraft.gameSettings.hideGUI) return;

        int width = event.getResolution().getScaledWidth();
        int height = event.getResolution().getScaledHeight();
        PlayerPartyHUD.renderPlayerParty(minecraft, width, height);

        RiftCreature riddenCreature = this.updateRidingState(minecraft);
        if (riddenCreature != null) {
            //exclusively for creatures that jump
            if (riddenCreature.getNavigationBuilder().getCanLeap()) {
                int chargeTicks = this.riddenLeapChargeStartTick < 0 ? 0 : Math.clamp(
                        minecraft.player.ticksExisted - this.riddenLeapChargeStartTick + 1,
                        0, RiftCreatureLeapHelper.MAXIMUM_RIDDEN_LEAP_CHARGE_TICKS
                );
                boolean riddenLeapPendingOrActive = riddenCreature.getCreatureMoveHelper().getLeapHelper().isRiddenLeapPendingOrActive();
                int leapCooldownTicks = riddenCreature.getLeapCooldown();
                if (chargeTicks == 0 && !riddenLeapPendingOrActive && leapCooldownTicks == 0) {
                    this.riddenLeapCooldownDisplayChargeTicks = 0;
                }
                int displayedChargeTicks = chargeTicks;
                if (displayedChargeTicks == 0 && riddenLeapPendingOrActive) {
                    displayedChargeTicks = this.riddenLeapCooldownDisplayChargeTicks;
                }

                this.ridingCreatureHUD.setJumpState(
                        displayedChargeTicks, leapCooldownTicks, this.riddenLeapCooldownDisplayChargeTicks
                );
            }

            int maxSprintTicks = riddenCreature.getPhaseConfiguration().getSprint().getMaxSprintTicks();
            int currentTick = minecraft.player.ticksExisted;
            if (riddenCreature.isSprinting()) {
                if (this.riddenSprintStartTick < 0) this.riddenSprintStartTick = currentTick;
            }
            else if (this.riddenSprintStartTick >= 0) {
                this.riddenSprintCooldownDisplayTicks = Math.clamp(
                        currentTick - this.riddenSprintStartTick + 1,
                        1, maxSprintTicks
                );
                this.riddenSprintStartTick = -1;
            }

            int sprintTicks = this.riddenSprintStartTick < 0 ? 0 : Math.clamp(
                    currentTick - this.riddenSprintStartTick + 1,
                    0, maxSprintTicks
            );
            int sprintCooldownTicks = riddenCreature.getSprintCooldown();
            if (sprintTicks == 0 && sprintCooldownTicks == 0) this.riddenSprintCooldownDisplayTicks = 0;
            this.ridingCreatureHUD.setSprintState(
                    sprintTicks, sprintCooldownTicks, this.riddenSprintCooldownDisplayTicks
            );

            this.ridingCreatureHUD.renderControls(
                    minecraft, riddenCreature, this.moveHotbarActive, this.ridingAimActive,
                    this.ridingLeapAimActive, this.riddenLeapFullyCharged, this.selectedRidingMove, width, height
            );
        }
    }

    /**
     * for completely custom hud stuff above hotbar
     * */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void onRidingOverlayRender(RenderGameOverlayEvent.Pre event) {
        RenderGameOverlayEvent.ElementType elementType = event.getType();
        if (elementType != RenderGameOverlayEvent.ElementType.HEALTH
                && elementType != RenderGameOverlayEvent.ElementType.FOOD
                && elementType != RenderGameOverlayEvent.ElementType.HEALTHMOUNT
                && elementType != RenderGameOverlayEvent.ElementType.HOTBAR
                && elementType != RenderGameOverlayEvent.ElementType.EXPERIENCE
        ) return;

        //get player and settings
        Minecraft minecraft = Minecraft.getMinecraft();
        if (minecraft.player == null || minecraft.gameSettings.hideGUI) return;

        RiftCreature riddenCreature = this.updateRidingState(minecraft);

        //hide vanilla mount health and replace it with creature stamina or player hunger
        if (elementType == RenderGameOverlayEvent.ElementType.HEALTHMOUNT) {
            if ((riddenCreature == null || !this.moveHotbarActive) && minecraft.ingameGUI instanceof GuiIngameForge guiIngameForge) {
                guiIngameForge.renderFood(event.getResolution().getScaledWidth(), event.getResolution().getScaledHeight());
            }
            event.setCanceled(true);
            return;
        }

        if (riddenCreature == null) return;

        //hide player health and replace it with mounted creature health when in view moves view
        if (elementType == RenderGameOverlayEvent.ElementType.HEALTH && this.moveHotbarActive) {
            event.setCanceled(true);
            return;
        }

        //hide player hunger and experience when in view moves view
        if ((elementType == RenderGameOverlayEvent.ElementType.FOOD || elementType == RenderGameOverlayEvent.ElementType.EXPERIENCE)
                && this.moveHotbarActive
        ) {
            event.setCanceled(true);
            return;
        }

        //show move hotbar when riding a creature and when it is set to be shown
        if (elementType == RenderGameOverlayEvent.ElementType.HOTBAR && this.moveHotbarActive) {
            int width = event.getResolution().getScaledWidth();
            int height = event.getResolution().getScaledHeight();
            this.ridingCreatureHUD.renderCreatureHealth(minecraft, riddenCreature, width, height);
            this.ridingCreatureHUD.renderStamina(minecraft, riddenCreature, width, height);
            this.ridingCreatureHUD.renderMoveHotbar(
                    minecraft, riddenCreature, this.selectedRidingMove,
                    width, height
            );
            event.setCanceled(true);
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onOverlayPostRender(RenderGameOverlayEvent.Post event) {
        if (event.getType() != RenderGameOverlayEvent.ElementType.ALL) return;

        Minecraft minecraft = Minecraft.getMinecraft();
        RiftCreature riddenCreature = this.updateRidingState(minecraft);
        int screenWidth = event.getResolution().getScaledWidth();
        int screenHeight = event.getResolution().getScaledHeight();

        OtherEntityProperties properties = OtherEntityProperties.get(minecraft.player);
        if (minecraft.player != null && minecraft.player.isEntityAlive() && properties != null) {
            int flashDuration = properties.get("FlashDuration");
            if (flashDuration > 0) {
                int alpha = (int) MathUtil.slopeResult(flashDuration - event.getPartialTicks(), true, 0D, 80D, 0D, 255D);
                GlStateManager.disableDepth();
                GlStateManager.depthMask(false);
                Gui.drawRect(0, 0, screenWidth, screenHeight, alpha << 24 | 0xFFFFFF);
                GlStateManager.depthMask(true);
                GlStateManager.enableDepth();
                GlStateManager.color(1f, 1f, 1f, 1f);
                return;
            }
        }

        //renderWideCrosshair aim crosshair
        this.cameraHandler.renderRidingAimCrosshair(minecraft, riddenCreature, this.riddenLeapFullyCharged, screenWidth, screenHeight);
        if (minecraft.player == null || minecraft.gameSettings.hideGUI || minecraft.objectMouseOver == null) return;

        //renderWideCrosshair tame progress hud
        TameProgressHUD.renderTamingProgress(minecraft, screenWidth, screenHeight);
    }

    //-----helpers-----
    @SubscribeEvent
    public void onMovementInput(@NotNull InputUpdateEvent event) {
        if (!RiftStunnedEffect.blocksActions(event.getEntityPlayer())) return;
        event.getMovementInput().moveForward = 0f;
        event.getMovementInput().moveStrafe = 0f;
        event.getMovementInput().jump = false;
        event.getMovementInput().sneak = false;
        event.getMovementInput().forwardKeyDown = false;
        event.getMovementInput().backKeyDown = false;
        event.getMovementInput().leftKeyDown = false;
        event.getMovementInput().rightKeyDown = false;
        Minecraft minecraft = Minecraft.getMinecraft();
        KeyBinding.setKeyBindState(minecraft.gameSettings.keyBindAttack.getKeyCode(), false);
        KeyBinding.setKeyBindState(minecraft.gameSettings.keyBindUseItem.getKeyCode(), false);
        KeyBinding.setKeyBindState(minecraft.gameSettings.keyBindPickBlock.getKeyCode(), false);
    }

    private void releaseSelectedRidingMove() {
        RiftMessages.WRAPPER.sendToServer(new RiftRidingActionMessage(
                RiftRidingActionMessage.Action.RELEASE_MOVE, this.selectedRidingMove, false
        ));
        this.usingRidingMove = false;
    }

    private void stopRidingAim() {
        this.releasedRidingAimMove = "";
        if (!this.ridingAimActive) return;

        Minecraft minecraft = Minecraft.getMinecraft();
        if (minecraft.player != null && minecraft.player.getRidingEntity() instanceof RiftCreature creature) {
            creature.stopRiddenAim();
        }
        if (minecraft.getConnection() != null) {
            RiftMessages.WRAPPER.sendToServer(new RiftRidingEndAimMessage());
        }
        this.cameraHandler.endRidingAim();
        this.ridingAimActive = false;
        this.ridingLeapAimActive = false;
        this.ridingAimMove = -1;
    }

    @Nullable
    private RiftCreature updateRidingState(Minecraft minecraft) {
        RiftCreature riddenCreature = minecraft.player != null
                && minecraft.player.getRidingEntity() instanceof RiftCreature creature
                && !RiftStunnedEffect.blocksActions(minecraft.player) && !RiftStunnedEffect.blocksActions(creature)
                && creature.getControllingPassenger() == minecraft.player ? creature : null;
        int currentRiddenCreatureId = riddenCreature == null ? -1 : riddenCreature.getEntityId();

        if (currentRiddenCreatureId != this.riddenCreatureId) {
            this.stopRidingAim();
            this.riddenCreatureId = currentRiddenCreatureId;
            this.moveHotbarActive = false;
            this.usingRidingMove = false;
            this.selectedRidingMove = 0;
            this.riddenLeapChargeStartTick = -1;
            this.riddenLeapFullyCharged = false;
            this.ridingLeapAimActive = false;
            this.riddenLeapCooldownDisplayChargeTicks = 0;
            this.riddenSprintStartTick = -1;
            this.riddenSprintCooldownDisplayTicks = 0;
            if (riddenCreature != null && riddenCreature.getSprintCooldown() > 0) {
                this.riddenSprintCooldownDisplayTicks = riddenCreature.getPhaseConfiguration().getSprint().getMaxSprintTicks();
            }
        }

        if (riddenCreature != null) {
            int moveCount = riddenCreature.getCreatureMoves().getUsableMoves().size();
            this.selectedRidingMove = moveCount == 0 ? 0 : Math.clamp(this.selectedRidingMove, 0, moveCount - 1);
        }
        return riddenCreature;
    }

    @SubscribeEvent
    public void onEntityJoinWorld(@NotNull EntityJoinWorldEvent event) {
        // A short invasion dive can already be under way when the spawn packet arrives.
        this.updateFlightSound(event.getEntity());
    }

    @SubscribeEvent
    public void onLivingUpdate(@NotNull LivingEvent.LivingUpdateEvent event) {
        this.updateFlightSound(event.getEntityLiving());
    }

    private void updateFlightSound(@NotNull Entity entity) {
        if (!(entity instanceof RiftCreature creature) || !creature.world.isRemote || !creature.getCreatureType().getName().equals("cryodrakon")) return;
        Minecraft minecraft = Minecraft.getMinecraft();
        CryodrakonFlightSound.Mode mode = CryodrakonFlightSound.mode(creature.getCometPose(), creature.isSprinting());
        CryodrakonFlightSound current = this.flightSounds.get(creature);
        if (current != null) {
            // Let the audio engine start its source, then recover if a reload dropped the loop.
            if (current.mode == mode && !current.isDonePlaying() && (creature.ticksExisted - current.startTick < 5
                    || minecraft.getSoundHandler().isSoundPlaying(current))) return;
            current.stop();
            this.flightSounds.remove(creature);
        }
        if (mode == CryodrakonFlightSound.Mode.SILENT || !creature.isEntityAlive() || creature.isSilent()) return;
        if (minecraft.gameSettings.getSoundLevel(SoundCategory.MASTER) <= 0f
                || minecraft.gameSettings.getSoundLevel(creature.getSoundCategory()) <= 0f) return;
        Entity listener = minecraft.getRenderViewEntity();
        if (listener == null || mode.volumeAt(listener.getDistance(creature)) <= 0f) return;
        SoundEvent sound = RiftSounds.getCreatureSound(creature.getCreatureType().getName(), "sprint_loop");
        if (sound == null) return;
        CryodrakonFlightSound loop = new CryodrakonFlightSound(creature, sound, mode);
        this.flightSounds.put(creature, loop);
        minecraft.getSoundHandler().playSound(loop);
    }
}
