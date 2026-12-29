package anightdazingzoroark.prift.client.ui;

import anightdazingzoroark.prift.RiftInitialize;
import anightdazingzoroark.prift.api.creature.RiftCreatureEnums;
import anightdazingzoroark.prift.client.ui.widgets.*;
import anightdazingzoroark.prift.server.item.RiftItems;
import anightdazingzoroark.prift.api.creature.CreatureMoveResult;
import anightdazingzoroark.prift.api.creature.builder.CreatureMoveSelectorBuilder.MoveRule;
import anightdazingzoroark.prift.server.entity.creature.info.CreatureMoveStorage;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.fml.common.Loader;
import anightdazingzoroark.prift.client.ui.syncValues.CreatureMovesSyncHandler;
import com.cleanroommc.modularui.value.BoolValue;
import com.cleanroommc.modularui.widgets.ToggleButton;
import com.cleanroommc.modularui.widget.sizer.Unit;
import anightdazingzoroark.prift.server.dataSerializers.RiftDataSerializers;
import anightdazingzoroark.prift.server.entity.creature.IRiftCreature;
import anightdazingzoroark.prift.server.entity.creature.RiftCreature;
import anightdazingzoroark.prift.server.entity.creature.RiftCreatureGuiData;
import anightdazingzoroark.prift.server.entity.creature.RiftCreatureGuiFactory;
import anightdazingzoroark.prift.server.creatureBox.CreatureBoxGuiFactory;
import anightdazingzoroark.prift.server.properties.PlayerCreatureBoxProperties;
import anightdazingzoroark.prift.server.entity.creature.info.CreatureAcquisitionInfo;
import anightdazingzoroark.riftlib.inventory.RiftLibInventoryHandler;
import com.cleanroommc.modularui.api.GuiAxis;
import com.cleanroommc.modularui.widget.ParentWidget;
import com.cleanroommc.modularui.api.drawable.IKey;
import com.cleanroommc.modularui.api.drawable.IDrawable;
import com.cleanroommc.modularui.api.IPanelHandler;
import com.cleanroommc.modularui.drawable.GuiDraw;
import com.cleanroommc.modularui.drawable.GuiTextures;
import com.cleanroommc.modularui.drawable.ItemDrawable;
import com.cleanroommc.modularui.drawable.UITexture;
import anightdazingzoroark.prift.client.ui.widgets.IncubationPreview;
import anightdazingzoroark.prift.server.entity.RiftIncubation;
import com.cleanroommc.modularui.drawable.Rectangle;
import com.cleanroommc.modularui.screen.ModularPanel;
import com.cleanroommc.modularui.screen.UISettings;
import com.cleanroommc.modularui.screen.viewport.ModularGuiContext;
import com.cleanroommc.modularui.theme.WidgetThemeEntry;
import com.cleanroommc.modularui.utils.Alignment;
import com.cleanroommc.modularui.value.sync.*;
import com.cleanroommc.modularui.widgets.CycleButtonWidget;
import com.cleanroommc.modularui.widgets.ButtonWidget;
import com.cleanroommc.modularui.widgets.ListWidget;
import com.cleanroommc.modularui.widgets.SlotGroupWidget;
import com.cleanroommc.modularui.widgets.TextWidget;
import com.cleanroommc.modularui.widgets.layout.Flow;
import com.cleanroommc.modularui.widgets.layout.Grid;
import com.cleanroommc.modularui.widgets.slot.ItemSlot;
import com.cleanroommc.modularui.widgets.slot.ModularSlot;
import com.cleanroommc.modularui.widgets.textfield.TextFieldWidget;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.resources.I18n;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.util.text.TextComponentTranslation;
import org.jetbrains.annotations.NotNull;

import java.util.stream.IntStream;
import java.util.List;
import java.util.stream.Stream;

public class RiftCreatureUI {
    @NotNull
    public static ModularPanel show(RiftCreatureGuiData data, PanelSyncManager syncManager, UISettings settings) {
        if (data.isBoxed()) settings.getRecipeViewerSettings().disable();
        IRiftCreature creature = data.getCreature();
        boolean baby = creature.isBaby();
        IPanelHandler releaseWarning = RiftConfirmationUI.register(
                syncManager, "gui.prift.box.release_warning",
                () -> {
                    if (!data.isBoxed() || !RiftCreatureGuiFactory.INSTANCE.canInteractWith(data.getPlayer(), data)) return;
                    if (PlayerCreatureBoxProperties.releaseCreature(data.getPlayer(), data.getBoxIndex(), data.getBoxSlot(), creature.getUniqueID())) {
                        data.getPlayer().sendStatusMessage(new TextComponentTranslation("gui.prift.box.released"), false);
                        CreatureBoxGuiFactory.INSTANCE.open(data.getPlayer(), data.getBoxPosition(), data.getBoxIndex());
                    }
                },
                () -> {}
        );

        //inventory
        RiftLibInventoryHandler creatureInventory = creature.getCreatureInventory();
        RiftLibInventoryHandler creatureGear = creature.getCreatureGear();
        int inventorySize = creatureInventory.getSlots();
        int inventoryColumns = Math.min(9, inventorySize);
        int inventoryRows = (inventorySize + inventoryColumns - 1) / inventoryColumns;
        boolean canBeRidden = creature.canBeRidden();
        boolean supportsPlatform = creature.supportsPlatformSaddle() && Loader.isModLoaded("valkyrienskies");
        if (supportsPlatform && creatureGear.getSlots() < 2) {
            NBTTagCompound gear = creatureGear.serializeNBT();
            gear.setInteger("Size", 2);
            creatureGear.deserializeNBT(gear);
        }
        syncManager.registerSlotGroup("creature_inventory", inventoryColumns);
        IntStream.range(0, inventorySize).forEach(index ->
                syncManager.itemSlot(
                        "creature_inventory", index,
                        new ModularSlot(creatureInventory, index).slotGroup("creature_inventory")
                                .accessibility(!data.isBoxed(), !data.isBoxed()).canDragInto(!data.isBoxed())
                                .changeListener((stack, onlyAmountChanged, client, init) -> {
                                    if (!client && !init) data.saveInventory(creatureInventory);
                                })
                )
        );
        if (canBeRidden) {
            syncManager.registerSlotGroup("creature_gear", 1);
            syncManager.itemSlot(
                    "creature_gear", 0,
                    new ModularSlot(creatureGear, 0)
                            .accessibility(!data.isBoxed(), !data.isBoxed()).canDragInto(!data.isBoxed())
                            .filter(stack -> stack.getItem() == Items.SADDLE)
                            .changeListener((stack, onlyAmountChanged, client, init) -> {
                                if (!client && creature instanceof RiftCreature deployedCreature) {
                                    deployedCreature.setSaddled(deployedCreature.canBeRidden() && stack.getItem() == Items.SADDLE);
                                }
                                if (!client && !init) data.saveGear(creatureGear);
                            })
                            .slotGroup("creature_gear")
            );
        }
        if (supportsPlatform) {
            syncManager.registerSlotGroup("creature_platform", 1);
            syncManager.itemSlot("creature_platform", 0,
                    new ModularSlot(creatureGear, 1)
                            .accessibility(!data.isBoxed(), !data.isBoxed()).canDragInto(!data.isBoxed())
                            .filter(stack -> stack.getItem() == RiftItems.CREATURE_PLATFORM)
                            .changeListener((stack, onlyAmountChanged, client, init) -> {
                                if (!client && !init) data.saveGear(creatureGear);
                            })
                            .slotGroup("creature_platform"));
        }
        syncManager.bindPlayerInventory(data.getPlayer());

        //settings options
        boolean boxDeployed = creature.getDeploymentType() == RiftCreatureEnums.CreatureDeployment.BASE;
        if (boxDeployed) {
            syncManager.syncValue("base_deployment_behavior", new EnumSyncValue<>(
                    RiftCreatureEnums.BaseDeploymentBehavior.class,
                    creature::getBaseDeploymentBehavior,
                    value -> {
                        if (creature.getDeploymentType() != RiftCreatureEnums.CreatureDeployment.BASE) return;
                        if (!data.isClient() && !RiftCreatureGuiFactory.INSTANCE.canInteractWith(data.getPlayer(), data)) return;
                        creature.setBaseDeploymentBehavior(value);
                        data.saveChanges();
                    }
            ));
        }
        if (!baby) {
            syncManager.syncValue("tame_targeting", new EnumSyncValue<>(
                    RiftCreatureEnums.TameTargeting.class,
                    creature::getTameTargeting,
                    value -> {
                        creature.setTameTargeting(value);
                        data.saveChanges();
                    }
            ));
        }
        syncManager.syncValue("custom_name", new StringSyncValue(
                creature::getCustomNameTag,
                value -> {
                    creature.setCustomNameTag(value);
                    data.saveChanges();
                }
        ));
        syncManager.syncValue("eat_from_inventory", new BooleanSyncValue(
                creature::getEatFromInventory,
                value -> {
                    creature.setEatFromInventory(value);
                    data.saveChanges();
                }
        ));

        if (canBeRidden) {
            syncManager.syncValue("ride_on_summon", new BooleanSyncValue(
                    creature::getRideOnSummon,
                    value -> {
                        creature.setRideOnSummon(value);
                        data.saveChanges();
                    }
            ));
        }

        //acquisition info
        GenericSyncValue<CreatureAcquisitionInfo> acquisitionInfoValue = GenericSyncValue.builder(CreatureAcquisitionInfo.class)
                .getter(creature::getAcquisitionInfo)
                .serializer(RiftDataSerializers.ACQUISITION_INFO::write)
                .deserializer(RiftDataSerializers.ACQUISITION_INFO::read)
                .equals((first, second) -> {
                    return first.acquisitionMethod() == second.acquisitionMethod() && first.acquisitionTime() == second.acquisitionTime();
                })
                .copyImmutable().build();
        syncManager.syncValue("acquisition_info", acquisitionInfoValue);

        CreatureMovesSyncHandler moveLists = new CreatureMovesSyncHandler(data);
        syncManager.syncValue("move_lists", moveLists);
        List<String> movePhases = Stream.concat(Stream.of(""), creature.getCreatureType().getPhaseBuilderMaps().keySet().stream()).toList();
        CreatureMoveStorage moves = creature.getCreatureMoves();
        int maximumMoveSlots = movePhases.stream().mapToInt(moves::getMaximumMoveSlots).max().orElse(0);
        int maximumBankSize = movePhases.stream().map(moves::getMoveConfiguration)
                .mapToInt(configuration -> configuration.getMoveDefinitions().size()).max().orElse(0);
        int moveListHeight = Math.max(maximumMoveSlots * CreatureMoveButton.ROW_HEIGHT, movePhases.size() > 1 ? 126 : 150);
        List<AttackOption> attackOptions = movePhases.stream().flatMap(phase -> moves.getMoveConfiguration(phase)
                .getMoveRules().stream().map(MoveRule::moveResult).distinct()
                .filter(action -> action != CreatureMoveResult.USE_MOVE)
                .map(action -> new AttackOption(phase, action))).toList();
        int movesWidth = 320;
        int attackPanelWidth = 80;
        int overlap = 10;
        int combinedWidth = movesWidth + attackPanelWidth - overlap;
        boolean compactMoves = !attackOptions.isEmpty() && data.isClient()
                && new ScaledResolution(Minecraft.getMinecraft()).getScaledWidth() < combinedWidth;
        int compactHeaderHeight = 20 + 3 + (movePhases.size() > 1 ? 23 : 0);
        int attackPanelTop = compactMoves ? 16 + compactHeaderHeight + moveListHeight - overlap : 8;
        int pageWidth = compactMoves || attackOptions.isEmpty() ? movesWidth : combinedWidth;
        attackOptions.forEach(option -> syncManager.syncValue(option.syncKey(), new BooleanSyncValue(
                () -> creature.getCreatureMoves().isAttackActionEnabled(option.phase(), option.action()),
                enabled -> {
                    if (data.isClient() || !RiftCreatureGuiFactory.INSTANCE.canInteractWith(data.getPlayer(), data)
                            || !creature.isOwner(data.getPlayer()) || !moveLists.getSnapshot().phase().equals(option.phase())) return;
                    CreatureMoveStorage storage = creature.getCreatureMoves();
                    storage.setAttackActionEnabled(option.phase(), option.action(), enabled);
                    creature.setCreatureMoves(storage);
                    data.saveChanges();
                }
        )));

        //for stat table
        int statsNameColumnWidth = 72;
        int statsValueColumnWidth = 63;
        int statsIvColumnWidth = 27;

        //final return value
        RiftCreature parent = creature instanceof RiftCreature live && live.getPregnancyTicks() > 0 ? live : null;
        int initialPage = data.getInitialPage();
        if (parent != null && (data.getPlayer().isSneaking() || parent.isSaddled())) initialPage = 4;
        DynamicPagedWidget.Controller tabController = new DynamicPagedWidget.Controller(initialPage);
        return new ModularPanel("rift_creature") {
            @Override
            public void drawBackground(@NotNull ModularGuiContext context, @NotNull WidgetThemeEntry<?> widgetTheme) {
                if (tabController.getActivePageIndex() != 3) super.drawBackground(context, widgetTheme);
            }
        }.width(() -> tabController.getActivePageIndex() == 3 ? pageWidth : 176, Unit.Measure.PIXEL).coverChildrenHeight()
                .child(new DynamicPagedWidget<>()
                        .widthRel(1f)
                        .coverChildrenHeight()
                        .controller(tabController)
                        //page 1: inventory
                        .addPage(Flow.column()
                                .widthRel(1f)
                                .coverChildrenHeight()
                                .padding(7, 8)
                                .crossAxisAlignment(Alignment.CrossAxis.START)
                                .childPadding(2)
                                .childIf(canBeRidden || supportsPlatform, () -> Flow.column()
                                        .widthRel(1f)
                                        .coverChildrenHeight()
                                        .crossAxisAlignment(Alignment.CrossAxis.START)
                                        .child(IKey.lang("gui.prift.creature_gear").asWidget())
                                        .child(Flow.row().coverChildren()
                                                .childIf(canBeRidden, () -> gearSlot("creature_gear", UITexture.builder()
                                                        .location("gui/container/horse")
                                                        .imageSize(256, 256)
                                                        .subAreaXYWH(19, 221, 16, 16)
                                                        .build()))
                                                .childIf(supportsPlatform, () -> gearSlot("creature_platform",
                                                        UITexture.fullImage(RiftInitialize.MODID, "ui/empty_platform_slot")))
                                        )
                                )
                                .child(IKey.lang("gui.prift.creature_inventory").asWidget())
                                .child(SlotGroupWidget.builder()
                                        .matrix(IntStream.range(0, inventoryRows)
                                                .mapToObj(row -> "I".repeat(Math.min(inventoryColumns, inventorySize - row * inventoryColumns)))
                                                .toArray(String[]::new))
                                        .key('I', index -> new ItemSlot().syncHandler("creature_inventory", index))
                                        .build()
                                )
                                .child(IKey.lang("gui.prift.player_inventory").asWidget().marginTop(4))
                                .child(SlotGroupWidget.playerInventory(false))
                        )
                        //page 2: settings
                        .addPage(Flow.column()
                                .widthRel(1f)
                                .coverChildrenHeight()
                                .padding(7, 8)
                                .crossAxisAlignment(Alignment.CrossAxis.START)
                                .childPadding(2)
                                .child(IKey.lang("gui.prift.creature_settings").asWidget())
                                .child(new Grid()
                                        .coverChildren()
                                        .minRowHeight(20)
                                        .alignment(Alignment.CenterLeft)
                                        .row(
                                                IKey.lang("gui.prift.tame_targeting").asWidget()
                                                        .size(82, 20)
                                                        .padding(1),
                                                Flow.row().size(80, 20)
                                                        .childIf(baby, () -> IKey.str(RiftCreatureEnums.TameTargeting.PASSIVE.getTranslatedName())
                                                                .asWidget().size(80, 20).textAlign(Alignment.CENTER))
                                                        .childIf(!baby, () -> new CycleButtonWidget().syncHandler("tame_targeting").size(80, 20)
                                                                .stateOverlay(
                                                                        RiftCreatureEnums.TameTargeting.ASSIST,
                                                                        IKey.str(RiftCreatureEnums.TameTargeting.ASSIST.getTranslatedName())
                                                                )
                                                                .stateOverlay(
                                                                        RiftCreatureEnums.TameTargeting.DEFENSIVE,
                                                                        IKey.str(RiftCreatureEnums.TameTargeting.DEFENSIVE.getTranslatedName())
                                                                )
                                                                .stateOverlay(
                                                                        RiftCreatureEnums.TameTargeting.AGGRESSIVE,
                                                                        IKey.str(RiftCreatureEnums.TameTargeting.AGGRESSIVE.getTranslatedName())
                                                                )
                                                                .stateOverlay(
                                                                        RiftCreatureEnums.TameTargeting.PASSIVE,
                                                                        IKey.str(RiftCreatureEnums.TameTargeting.PASSIVE.getTranslatedName())
                                                                )
                                                                .addTooltip(
                                                                        RiftCreatureEnums.TameTargeting.ASSIST.ordinal(),
                                                                        IKey.str(RiftCreatureEnums.TameTargeting.ASSIST.getDescription())
                                                                )
                                                                .addTooltip(
                                                                        RiftCreatureEnums.TameTargeting.DEFENSIVE.ordinal(),
                                                                        IKey.str(RiftCreatureEnums.TameTargeting.DEFENSIVE.getDescription())
                                                                )
                                                                .addTooltip(
                                                                        RiftCreatureEnums.TameTargeting.AGGRESSIVE.ordinal(),
                                                                        IKey.str(RiftCreatureEnums.TameTargeting.AGGRESSIVE.getDescription())
                                                                )
                                                                .addTooltip(
                                                                        RiftCreatureEnums.TameTargeting.PASSIVE.ordinal(),
                                                                        IKey.str(RiftCreatureEnums.TameTargeting.PASSIVE.getDescription())
                                                                )
                                                        )
                                        )
                                        .row(
                                                IKey.lang("gui.prift.nickname").asWidget()
                                                        .size(82, 20)
                                                        .padding(1),
                                                new TextFieldWidget()
                                                        .syncHandler("custom_name")
                                                        .setMaxLength(20)
                                                        .hintText(creature.getCreatureType().getLocalizedName())
                                                        .size(80, 20)
                                        )
                                        .row(
                                                IKey.lang("gui.prift.eat_from_inventory").asWidget()
                                                        .size(82, 20)
                                                        .padding(1),
                                                new CycleButtonWidget().syncHandler("eat_from_inventory").size(80, 20)
                                                        .stateOverlay(false, IKey.lang("gui.prift.no"))
                                                        .stateOverlay(true, IKey.lang("gui.prift.yes"))
                                                        .addTooltip(0, IKey.lang("gui.prift.eat_from_inventory_false"))
                                                        .addTooltip(1, IKey.lang("gui.prift.eat_from_inventory_true"))
                                        )
                                )
                                .childIf(canBeRidden, () -> Flow.row().widthRel(1f).height(20)
                                        .crossAxisAlignment(Alignment.CrossAxis.CENTER)
                                        .child(IKey.lang("gui.prift.ride_on_summon").asWidget().size(82, 20).padding(1))
                                        .child(new ToggleButton().syncHandler("ride_on_summon").size(14)
                                                .background(false, GuiTextures.CHECK_BOX_EMPTY)
                                                .background(true, GuiTextures.CHECK_BOX_FULL)))
                                .childIf(boxDeployed, () -> Flow.row().widthRel(1f).height(20)
                                        .child(IKey.lang("gui.prift.base_deployment_behavior").asWidget().size(82, 20).padding(1))
                                        .child(new CycleButtonWidget().syncHandler("base_deployment_behavior").size(80, 20)
                                                .stateOverlay(RiftCreatureEnums.BaseDeploymentBehavior.WANDER, IKey.lang("info.base_deployment_behavior.wander"))
                                                .stateOverlay(RiftCreatureEnums.BaseDeploymentBehavior.FOLLOW, IKey.lang("info.base_deployment_behavior.follow"))
                                                .stateOverlay(RiftCreatureEnums.BaseDeploymentBehavior.SIT, IKey.lang("info.base_deployment_behavior.sit"))
                                                .addTooltip(RiftCreatureEnums.BaseDeploymentBehavior.WANDER.ordinal(), IKey.lang("info.base_deployment_behavior.wander.description"))
                                                .addTooltip(RiftCreatureEnums.BaseDeploymentBehavior.FOLLOW.ordinal(), IKey.lang("info.base_deployment_behavior.follow.description"))
                                                .addTooltip(RiftCreatureEnums.BaseDeploymentBehavior.SIT.ordinal(), IKey.lang("info.base_deployment_behavior.sit.description"))))
                                .childIf(data.isBoxed(), () -> new ButtonWidget<>().widthRel(1f).height(20)
                                        .overlay(IKey.lang("gui.prift.box.release"))
                                        .syncHandler(new InteractionSyncHandler().setOnMousePressed(mouse -> {
                                            if (!mouse.isClient() && RiftCreatureGuiFactory.INSTANCE.canInteractWith(data.getPlayer(), data)) {
                                                RiftConfirmationUI.open(releaseWarning);
                                            }
                                        })))
                        )
                        //page 3: summary
                        .addPage(Flow.column()
                                .widthRel(1f)
                                .coverChildrenHeight()
                                .padding(7, 8)
                                .crossAxisAlignment(Alignment.CrossAxis.START)
                                .childPadding(1)
                                .child(IKey.lang("gui.prift.creature_summary").asWidget())
                                .child(new Grid().coverChildren().minRowHeight(12).alignment(Alignment.CenterLeft)
                                        .background((context, x, y, width, height, widgetTheme) -> {
                                            GuiDraw.drawRect(x, y, width, 1, 0xFF555555);
                                            IntStream.rangeClosed(1, RiftCreatureEnums.Stats.values().length).forEach(row ->
                                                    GuiDraw.drawRect(x, y + row * 12, width, 1, 0xFF555555)
                                            );
                                            GuiDraw.drawRect(x, y + height - 1, width, 1, 0xFF555555);
                                            GuiDraw.drawRect(x, y, 1, height, 0xFF555555);
                                            GuiDraw.drawRect(x + statsNameColumnWidth, y, 1, height, 0xFF555555);
                                            GuiDraw.drawRect(x + statsNameColumnWidth + statsValueColumnWidth, y, 1, height, 0xFF555555);
                                            GuiDraw.drawRect(x + width - 1, y, 1, height, 0xFF555555);
                                        })
                                        .mapTo(3, (RiftCreatureEnums.Stats.values().length + 1) * 3, index -> {
                                            int row = index / 3;
                                            int column = index % 3;
                                            int columnWidth = switch (column) {
                                                case 0 -> statsNameColumnWidth;
                                                case 1 -> statsValueColumnWidth;
                                                default -> statsIvColumnWidth;
                                            };

                                            TextWidget<?> cell;
                                            //header
                                            if (row == 0) {
                                                cell = switch (column) {
                                                    case 0 -> IKey.lang("gui.prift.creature_summary.stats").asWidget();
                                                    case 1 -> IKey.lang("gui.prift.creature_summary.value").asWidget();
                                                    default -> IKey.lang("gui.prift.creature_summary.iv").asWidget();
                                                };

                                                //explain what IVs are
                                                if (column == 2) cell.addTooltipLine(IKey.lang("gui.prift.creature_summary.iv.description"));
                                            }
                                            //stats
                                            else {
                                                RiftCreatureEnums.Stats stat = RiftCreatureEnums.Stats.values()[row - 1];
                                                cell = switch (column) {
                                                    //stat name
                                                    case 0 -> IKey.lang(stat.getTranslatedName()).asWidget();
                                                    //stat value
                                                    case 1 -> IKey.dynamic(() -> creature.getDisplayString(stat)).asWidget();
                                                    //ivs
                                                    default -> IKey.str(Long.toString(Math.round(creature.getCreatureStats().getIndividualValueForStat(stat)))).asWidget();
                                                };
                                                RiftCreatureEnums.Nature nature = creature.getNature();
                                                if (column == 1 && nature != null && !nature.isNeutral()) {
                                                    if (stat == nature.getStatToBoost()) cell.style(IKey.BLUE);
                                                    else if (stat == nature.getStatToWeaken()) cell.style(IKey.RED);
                                                }

                                                //stat description when hovering over stat row
                                                if (column == 0) cell.addTooltipLine(stat.getDescription());

                                                cell.scale(0.75f);
                                            }

                                            cell.size(columnWidth, 12).padding(3);
                                            if (column > 0) cell.textAlign(Alignment.CenterRight);
                                            return cell;
                                        })
                                )
                                .child(new Rectangle().color(0xFF555555).asWidget()
                                        .width(statsNameColumnWidth + statsValueColumnWidth + statsIvColumnWidth)
                                        .height(1).marginTop(3).marginBottom(4)
                                )
                                .child(IKey.lang("gui.prift.creature_summary.species", creature.getCreatureType().getLocalizedName()).scale(0.8f)
                                        .asWidget().textAlign(Alignment.CenterLeft).widthRel(1f)
                                )
                                .child(Flow.row().coverChildren().childPadding(2)
                                        .crossAxisAlignment(Alignment.CrossAxis.CENTER)
                                        .child(IKey.lang("gui.prift.creature_summary.elements").scale(0.8f).asWidget())
                                        .child(MoveIconTextures.getCreatureElementWidget(creature.getPhaseConfiguration().getElement()))
                                )
                                .child(IKey.dynamic(() -> creature.getLevelOrGrowth(true)).scale(0.8f).asWidget().textAlign(Alignment.CenterLeft).widthRel(1f))
                                .childIf(!baby, () -> IKey.lang("gui.prift.creature_summary.xp", creature.getXP(), creature.getMaxXP()).scale(0.8f)
                                        .asWidget().textAlign(Alignment.CenterLeft).widthRel(1f))
                                .child(IKey.lang("gui.prift.creature_summary.nature",
                                                creature.getNature() == null ? I18n.format("gui.prift.unknown") : creature.getNature().getTranslatedName()
                                        )
                                        .scale(0.8f).asWidget().textAlign(Alignment.CenterLeft)
                                        .tooltipDynamic(tooltip -> {
                                            tooltip.addLine(IKey.lang("gui.prift.creature_summary.nature.tooltip"));

                                            RiftCreatureEnums.Nature nature = creature.getNature();
                                            if (nature != null && !nature.isNeutral()) {
                                                tooltip.addLine(IKey.str("+ "+nature.getStatToBoost().getTranslatedName()).style(IKey.BLUE));
                                                tooltip.addLine(IKey.str("- "+nature.getStatToWeaken().getTranslatedName()).style(IKey.RED));
                                            }
                                        })
                                )
                                .child(IKey.lang("gui.prift.creature_summary.uuid", creature.getUniqueID()).scale(0.8f).asWidget()
                                        .textAlign(Alignment.CenterLeft).widthRel(1f)
                                )
                                .child(IKey.dynamic(() -> acquisitionInfoValue.getValue().acquisitionInfoString())
                                        .scale(0.8f).asWidget().textAlign(Alignment.CenterLeft).widthRel(1f)
                                )
                        )
                        //page 4: equipped moves and the move bank
                        .addPage(new ParentWidget<>().widthRel(1f).coverChildrenHeight()
                                .childIf(!attackOptions.isEmpty(), () -> new Flow(compactMoves ? GuiAxis.X : GuiAxis.Y)
                                        .width(compactMoves ? movesWidth - 16 : attackPanelWidth).coverChildrenHeight()
                                        .left(compactMoves ? 8 : movesWidth - overlap).top(attackPanelTop)
                                        .padding(compactMoves ? 6 : 16, 6, compactMoves ? 14 : 6, 6)
                                        .background(GuiTextures.MC_BACKGROUND).collapseDisabledChild().childPadding(compactMoves ? 12 : 3)
                                        .mainAxisAlignment(compactMoves ? Alignment.MainAxis.CENTER : Alignment.MainAxis.START)
                                        .crossAxisAlignment(compactMoves ? Alignment.CrossAxis.CENTER : Alignment.CrossAxis.START)
                                        .setEnabledIf(panel -> attackOptions.stream().anyMatch(option -> option.phase().equals(moveLists.getSnapshot().phase())))
                                        .child(IKey.lang("gui.prift.attack_ai").scale(0.8f).asWidget().height(16))
                                        .children(attackOptions, option -> Flow.row().coverChildrenWidth().height(16).childPadding(2)
                                                .setEnabledIf(row -> option.phase().equals(moveLists.getSnapshot().phase()))
                                                .child(new ToggleButton().size(13).syncHandler(option.syncKey())
                                                        .background(false, GuiTextures.CHECK_BOX_EMPTY)
                                                        .background(true, GuiTextures.CHECK_BOX_FULL))
                                                .child(IKey.lang("gui.prift.attack_ai." + option.action().name().toLowerCase())
                                                        .scale(0.75f).asWidget().height(16))))
                                .child(Flow.column().width(movesWidth).coverChildrenHeight().left(0).top(0).padding(7, 8).childPadding(3)
                                        .background(GuiTextures.MC_BACKGROUND)
                                        .child(Flow.row().widthRel(1f).height(20)
                                                .childIf(!compactMoves, () -> IKey.lang("gui.prift.creature_moves")
                                                        .scale(0.85f).asWidget().expanded().height(20))
                                                .childIf(compactMoves, () -> IKey.lang("gui.prift.creature_moves.current")
                                                        .scale(0.8f).asWidget().width(147).height(20).textAlign(Alignment.CENTER))
                                                .childIf(compactMoves, () -> IKey.lang("gui.prift.creature_moves.bank")
                                                        .scale(0.8f).asWidget().expanded().height(20).textAlign(Alignment.CENTER))
                                                .child(
                                                        new ToggleButton() {
                                                                @Override
                                                                @NotNull
                                                                public Result onMousePressed(int mouseButton) {
                                                                    if (!moveLists.canSwap()) return Result.STOP;
                                                                    return super.onMousePressed(mouseButton);
                                                                }

                                                                @Override
                                                                public IDrawable getCurrentBackground(@NotNull WidgetThemeEntry<?> widgetTheme) {
                                                                    if (moveLists.getSnapshot().busy()) return GuiTextures.MC_BUTTON_DISABLED;
                                                                    return super.getCurrentBackground(widgetTheme);
                                                                }

                                                                @Override
                                                                public void drawOverlay(@NotNull ModularGuiContext context, @NotNull WidgetThemeEntry<?> widgetTheme) {
                                                                    super.drawOverlay(context, widgetTheme);
                                                                    if (moveLists.getSnapshot().busy()) {
                                                                        new Rectangle().color(0x80888888).draw(
                                                                                context, 0, 0, this.getArea().width, this.getArea().height,
                                                                                this.getActiveWidgetTheme(widgetTheme, false)
                                                                        );
                                                                    }
                                                                }
                                                        }.size(20)
                                                                .value(new BoolValue.Dynamic(moveLists::isSwapping, moveLists::setSwapping))
                                                                .background(false, GuiTextures.MC_BUTTON)
                                                                .background(true, GuiTextures.MC_BUTTON_PRESSED)
                                                                .hoverBackground(false, GuiTextures.MC_BUTTON_HOVERED)
                                                                .hoverBackground(true, GuiTextures.MC_BUTTON_HOVERED_PRESSED)
                                                                .overlay(GuiTextures.REFRESH.asIcon().size(12))
                                                                .addTooltipLine(IKey.lang("gui.prift.creature_moves.swap"))
                                                )
                                        )
                                        .childIf(movePhases.size() > 1, () -> Flow.row().widthRel(1f).height(20).childPadding(4)
                                                .mainAxisAlignment(Alignment.MainAxis.CENTER)
                                                .children(movePhases, phase -> new ToggleButton().expanded().height(20)
                                                        .value(new BoolValue.Dynamic(
                                                                () -> moveLists.getSnapshot().phase().equals(phase),
                                                                selected -> {
                                                                    if (selected) moveLists.setSelectedPhase(phase);
                                                                }
                                                        ))
                                                        .background(false, GuiTextures.MC_BUTTON)
                                                        .background(true, GuiTextures.MC_BUTTON_PRESSED)
                                                        .overlay(IKey.lang(phase.isEmpty() ? "gui.prift.creature_moves.default_phase"
                                                                : "entity." + creature.getCreatureType().getName() + ".phase." + phase).scale(0.7f)))
                                        )
                                        .childIf(!compactMoves, () -> Flow.row().widthRel(1f).height(12).childPadding(11)
                                                .child(IKey.lang("gui.prift.creature_moves.current")
                                                        .scale(0.8f).asWidget().expanded().height(12).textAlign(Alignment.CENTER))
                                                .child(IKey.lang("gui.prift.creature_moves.bank")
                                                        .scale(0.8f).asWidget().expanded().height(12).textAlign(Alignment.CENTER)))
                                        .child(Flow.row().widthRel(1f).height(moveListHeight).childPadding(5)
                                                .child(Flow.column().expanded().heightRel(1f).collapseDisabledChild()
                                                        .children(maximumMoveSlots, index -> new CreatureMoveButton(moveLists, creature, false, index)))
                                                .child(new Rectangle().color(0xFF555555).asWidget().width(1).heightRel(1f))
                                                .child(new ListWidget<>().expanded().heightRel(1f)
                                                        .child(IKey.lang("gui.prift.creature_moves.empty_bank").scale(0.7f).asWidget()
                                                                .widthRel(1f).height(CreatureMoveButton.ROW_HEIGHT).textAlign(Alignment.CENTER)
                                                                .setEnabledIf(label -> moveLists.getSnapshot().bank().isEmpty()))
                                                        .children(maximumBankSize, index -> new CreatureMoveButton(moveLists, creature, true, index)))
                                        )
                                )
                        )
                        .addPage(Flow.column().widthRel(1f).height(152).childPadding(12).padding(8)
                                .childIf(parent != null, () -> IKey.dynamic(() -> I18n.format("breeding.embryo", creature.getName(false))).asWidget())
                                .childIf(parent != null, () -> new IncubationPreview(new RiftIncubation(data.getWorld(), creature.getCreatureType(), null)))
                                .childIf(parent != null, () -> IKey.dynamic(() -> {
                                    int ticks = parent.getPregnancyTicks();
                                    if (ticks == 1) return I18n.format("breeding.waiting");
                                    int seconds = (ticks + 19) / 20;
                                    return I18n.format("breeding.birth_time", "%d:%02d".formatted(seconds / 60, seconds % 60));
                                }).asWidget())
                        )
                )
                .child(Flow.row().coverChildrenHeight().topRel(0f, 4, 1f).widthRel(1f)
                        .childIf(!data.isBoxed(), () -> new DynamicPageButton(0, tabController)
                                .tab(GuiTextures.TAB_TOP, -1)
                                .overlay(new ItemDrawable(Blocks.CHEST).asIcon())
                                .addTooltipLine(IKey.lang("gui.prift.creature_inventory")))
                        .child(new DynamicPageButton(1, tabController)
                                .tab(GuiTextures.TAB_TOP, data.isBoxed() ? -1 : 0)
                                .overlay(GuiTextures.GEAR.asIcon())
                                .addTooltipLine(IKey.lang("gui.prift.creature_settings")))
                        .child(new DynamicPageButton(2, tabController)
                                .tab(GuiTextures.TAB_TOP, 0)
                                .overlay(GuiTextures.GRAPH.asIcon())
                                .addTooltipLine(IKey.lang("gui.prift.creature_summary")))
                        .child(new DynamicPageButton(3, tabController)
                                .tab(GuiTextures.TAB_TOP, 0)
                                .overlay(new ItemDrawable(Items.IRON_SWORD).asIcon())
                                .addTooltipLine(IKey.lang("gui.prift.creature_moves")))
                        .childIf(parent != null, () -> new DynamicPageButton(4, tabController)
                                .tab(GuiTextures.TAB_TOP, 0)
                                .overlay(new ItemDrawable(Items.EGG).asIcon())
                                .addTooltipLine(IKey.lang("breeding.pregnancy")))
                );
    }

    @NotNull
    private static ItemSlot gearSlot(@NotNull String syncKey, @NotNull UITexture outline) {
        return new ItemSlot() {
            @Override
            public void drawBackground(@NotNull ModularGuiContext context, @NotNull WidgetThemeEntry<?> widgetTheme) {
                super.drawBackground(context, widgetTheme);
                if (this.getSlot().getStack().isEmpty()) {
                    outline.draw(context, 1, 1, 16, 16, this.getActiveWidgetTheme(widgetTheme, this.isHovering()));
                }
            }
        }.syncHandler(syncKey, 0);
    }

    private record AttackOption(@NotNull String phase, @NotNull CreatureMoveResult action) {
        @NotNull
        private String syncKey() {
            return "attack_ai_" + this.action + "_" + this.phase;
        }
    }
}
