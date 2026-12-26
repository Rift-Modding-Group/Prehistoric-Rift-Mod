package anightdazingzoroark.prift.client.ui.widgets;

import anightdazingzoroark.prift.api.creature.ICreature;
import anightdazingzoroark.prift.api.creature.CreatureMoveRegistry;
import anightdazingzoroark.prift.api.creature.builder.CreatureMoveBuilder;
import anightdazingzoroark.prift.api.creature.builder.AbstractCreatureBuilder;
import anightdazingzoroark.prift.api.creature.builder.CreatureMoveChargeupBuilder;
import anightdazingzoroark.prift.client.ClientEnums;
import anightdazingzoroark.prift.client.ui.syncValues.CreatureMovesSyncHandler;
import anightdazingzoroark.prift.server.entity.creature.IRiftCreature;
import anightdazingzoroark.prift.server.entity.creatureMoves.CreatureMoveHelper;
import com.cleanroommc.modularui.api.GuiAxis;
import com.cleanroommc.modularui.api.ITheme;
import com.cleanroommc.modularui.api.drawable.IKey;
import com.cleanroommc.modularui.api.layout.IViewport;
import com.cleanroommc.modularui.drawable.Rectangle;
import com.cleanroommc.modularui.screen.viewport.ModularGuiContext;
import com.cleanroommc.modularui.theme.WidgetTheme;
import com.cleanroommc.modularui.theme.WidgetThemeEntry;
import com.cleanroommc.modularui.utils.Alignment;
import com.cleanroommc.modularui.widgets.ButtonWidget;
import net.minecraft.client.resources.I18n;
import net.minecraft.util.text.TextFormatting;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.math.BigDecimal;

/**
 * A move card whose icon tooltips take precedence over the move description.
 */
public class CreatureMoveButton extends ButtonWidget<CreatureMoveButton> implements IViewport {
    public static final int ROW_HEIGHT = 30;
    private final CreatureMovesSyncHandler moves;
    @NotNull
    private final IRiftCreature creature;
    private final boolean bank;
    private final int index;
    private String displayedMove = "";
    private boolean displayedLocked;

    public CreatureMoveButton(@NotNull CreatureMovesSyncHandler moves, @NotNull IRiftCreature creature, boolean bank, int index) {
        this.moves = moves;
        this.creature = creature;
        this.bank = bank;
        this.index = index;
        this.widthRel(1f).height(ROW_HEIGHT - 2).marginBottom(2)
                .disableThemeBackground(true).disableHoverBackground()
                .onMousePressed(button -> {
                    if (button != 0) return false;
                    CreatureMovesSyncHandler.selectSlot(this.moves, this.bank, this.index);
                    return true;
                })
                .tooltipDynamic(tooltip -> {
                    if (!this.displayedMove.isEmpty()) {
                        if (this.moves.isLocked(this.bank, this.index)) {
                            tooltip.addLine(IKey.lang("gui.prift.creature_moves.locked").color(0xFFFFD54F).asTextIcon());
                        }
                        tooltip.addLine(IKey.lang("move.creature." + this.displayedMove + ".description"));
                    }
                });
        this.refreshContents();
    }

    @Override
    @NotNull
    public Result onMousePressed(int mouseButton) {
        if (!this.moves.isSwapping() || !this.moves.canSwap() || this.moves.isLocked(this.bank, this.index)) return Result.STOP;
        return super.onMousePressed(mouseButton);
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        List<String> names = this.bank ? this.moves.getSnapshot().bank() : this.moves.getSnapshot().equipped();
        String name = this.index < names.size() ? names.get(this.index) : "";
        this.setEnabled(!name.isEmpty());
        if (!this.displayedMove.equals(name) || this.displayedLocked != this.moves.isLocked(this.bank, this.index)) {
            this.refreshContents();
        }
    }

    private void refreshContents() {
        List<String> names = this.bank ? this.moves.getSnapshot().bank() : this.moves.getSnapshot().equipped();
        this.displayedMove = this.index < names.size() ? names.get(this.index) : "";
        this.displayedLocked = this.moves.isLocked(this.bank, this.index);
        this.markTooltipDirty();
        CreatureMoveRegistry.MoveDefinition definition = CreatureMoveRegistry.getMove(this.displayedMove);
        if (definition == null) {
            this.child(null);
            return;
        }
        CreatureMoveBuilder move = definition.moveBuilder();
        ICreature elementUser = this.creature instanceof ICreature entity ? entity : null;
        ClientEnums.StaminaUse staminaUse = ClientEnums.StaminaUse.getUse(Math.max(move.getStaminaCost(), move.getStaminaDrainPerSecond()));
        CreatureMoveChargeupBuilder charge = move.getMoveChargeupBuilder();
        this.child(new FlowUnhoverable(GuiAxis.Y).sizeRel(1f).padding(4, 2)
                .child(IKey.lang("move.creature." + this.displayedMove).scale(0.75f).asWidget()
                        .widthRel(1f).height(11).padding(this.displayedLocked ? 9 : 0, 0).textAlign(Alignment.CENTER))
                .child(new FlowUnhoverable(GuiAxis.X).widthRel(1f).height(13)
                        .mainAxisAlignment(Alignment.MainAxis.SPACE_BETWEEN)
                        .child(new FlowUnhoverable(GuiAxis.X).coverChildrenWidth().height(12).childPadding(1)
                                .child(MoveIconTextures.getTextureForMoveType(move.getMoveType()).size(11))
                                .child(MoveIconTextures.getTextureForElementType(elementUser, move).size(11))
                                .childIf(charge != null, () -> MoveIconTextures.getTextureForChargeupType(charge.getChargeType()).size(11)))
                        .child(IKey.dynamic(() -> {
                                    String power;
                                    if (move.getMoveType() == CreatureMoveBuilder.MoveType.STATUS || move.getBasePower() <= 0) {
                                        power = I18n.format("gui.prift.not_applicable");
                                    }
                                    else {
                                        AbstractCreatureBuilder<?> configuration = this.creature.getCreatureType();
                                        if (!this.moves.getSnapshot().phase().isEmpty()) {
                                            configuration = this.creature.getCreatureType().getPhaseBuilderMaps().get(this.moves.getSnapshot().phase());
                                        }
                                        double basePower = CreatureMoveHelper.getBasePowerWithElementBonus(move, configuration.getElement(), elementUser);
                                        power = BigDecimal.valueOf(basePower).stripTrailingZeros().toPlainString();
                                        if (CreatureMoveHelper.hasSameElementAttackBonus(move, configuration.getElement(), elementUser)) {
                                            power = TextFormatting.BLUE + power + TextFormatting.RESET;
                                        }
                                    }
                                    return I18n.format("gui.prift.creature_moves.base_power", power);
                                })
                                .scale(0.65f).asWidget().height(12))
                        .child(new FlowUnhoverable(GuiAxis.X).coverChildrenWidth().height(12)
                                .child(IKey.lang("gui.prift.creature_moves.stamina").scale(0.6f).asWidget().height(12).marginRight(2))
                                .childIf(staminaUse == ClientEnums.StaminaUse.NONE, () ->
                                        IKey.lang("gui.prift.not_applicable").scale(0.65f).asWidget().height(12))
                                .children(staminaUse.ordinal(), ignored -> MoveIconTextures.getStaminaIcon().size(8)
                                        .addTooltipLine(staminaUse.getTranslatedName())))
                ));
    }

    @Override
    public void postDraw(@NotNull ModularGuiContext context, boolean transformed) {
        if (transformed || !this.moves.getSnapshot().busy()) return;
        new Rectangle().color(0x80999999).cornerRadius(4)
                .draw(
                        context, 0, 0, this.getArea().width, this.getArea().height,
                        this.getActiveWidgetTheme(this.getWidgetTheme(this.getPanel().getTheme()), false)
                );
    }

    @Override
    public void draw(@NotNull ModularGuiContext context, @NotNull WidgetThemeEntry<?> widgetTheme) {
        WidgetTheme theme = this.getActiveWidgetTheme(widgetTheme, this.isHovering());
        int borderColor = 0xFF000000;
        if (this.moves.getSnapshot().busy()) borderColor = 0xFF555555;
        else if (this.moves.isSelected(this.bank, this.index)) borderColor = 0xFFFFD54F;
        else if (this.moves.isSwapping() && this.isHovering() && !this.moves.isLocked(this.bank, this.index)) borderColor = 0xFFFFFFFF;
        new Rectangle().color(borderColor).cornerRadius(4)
                .draw(context, 0, 0, this.getArea().width, this.getArea().height, theme);
        new Rectangle().color(this.moves.getSnapshot().busy() ? 0xFF999999 : 0xFFC6C6C6).cornerRadius(3)
                .draw(context, 1, 1, this.getArea().width - 2, this.getArea().height - 2, theme);
        if (this.moves.isLocked(this.bank, this.index)) {
            new Rectangle().color(0xFFFFD54F).draw(context, this.getArea().width - 12, 6, 7, 6, theme);
            new Rectangle().color(0xFFFFD54F).draw(context, this.getArea().width - 11, 3, 5, 4, theme);
            new Rectangle().color(0xFFC6C6C6).draw(context, this.getArea().width - 10, 4, 3, 2, theme);
        }
    }

    @Override
    @NotNull
    public WidgetThemeEntry<?> getWidgetThemeInternal(@NotNull ITheme theme) {
        return theme.getFallback();
    }
}
