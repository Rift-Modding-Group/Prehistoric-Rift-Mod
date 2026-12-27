package anightdazingzoroark.prift.client.ui.widgets;

import anightdazingzoroark.prift.RiftInitialize;
import anightdazingzoroark.prift.api.creature.RiftCreatureEnums.Stats;
import anightdazingzoroark.prift.api.creature.builder.AbstractCreatureBuilder;
import anightdazingzoroark.prift.api.creature.builder.CreaturePhaseBuilder;
import anightdazingzoroark.prift.api.creature.builder.RiftCreatureBuilder;
import anightdazingzoroark.prift.api.creature.config.RiftCreatureConfig;
import anightdazingzoroark.prift.api.creature.config.RiftCreatureFood;
import anightdazingzoroark.prift.server.ServerProxy;
import anightdazingzoroark.prift.util.RiftUtil;
import com.cleanroommc.modularui.api.GuiAxis;
import com.cleanroommc.modularui.api.ITheme;
import com.cleanroommc.modularui.api.drawable.IKey;
import com.cleanroommc.modularui.api.widget.IWidget;
import com.cleanroommc.modularui.api.widget.Interactable;
import com.cleanroommc.modularui.drawable.Circle;
import com.cleanroommc.modularui.drawable.GuiDraw;
import com.cleanroommc.modularui.drawable.GuiTextures;
import com.cleanroommc.modularui.drawable.Rectangle;
import com.cleanroommc.modularui.drawable.UITexture;
import com.cleanroommc.modularui.integration.jei.ModularUIJeiPlugin;
import com.cleanroommc.modularui.screen.viewport.ModularGuiContext;
import com.cleanroommc.modularui.theme.WidgetThemeEntry;
import com.cleanroommc.modularui.utils.Alignment;
import com.cleanroommc.modularui.widget.ParentWidget;
import com.cleanroommc.modularui.widgets.ButtonWidget;
import com.cleanroommc.modularui.widgets.ItemDisplayWidget;
import com.cleanroommc.modularui.widgets.ListWidget;
import com.cleanroommc.modularui.widgets.PageButton;
import com.cleanroommc.modularui.widgets.PagedWidget;
import com.cleanroommc.modularui.widgets.layout.Flow;
import com.cleanroommc.modularui.widgets.layout.Grid;
import mezz.jei.api.IJeiRuntime;
import mezz.jei.api.recipe.IFocus;
import net.minecraft.client.resources.I18n;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.common.Loader;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Stream;

public class JournalCreatureTabs extends ParentWidget<JournalCreatureTabs> {
    private static final UITexture STAT_STAR = UITexture.builder()
            .location("minecraft", "font/unicode_page_26").imageSize(256, 256)
            .subAreaXYWH(82, 4, 8, 8).build();

    public JournalCreatureTabs(@NotNull RiftCreatureBuilder creature, boolean unlocked) {
        String tamingMethod;
        if (creature.getDomestication() == null) {
            tamingMethod = I18n.format("journal.taming_method.none");
        }
        else {
            tamingMethod = creature.getDomestication().getTamingMethod().getTranslatedName();
        }
        RiftCreatureConfig config = ServerProxy.jsonConfigParser.getCreatureConfig(creature.getName());
        List<RiftCreatureFood> foods = config == null ? List.of() : config.foodItemWhitelist.stream()
                .flatMap(value -> {
                    if (value instanceof RiftCreatureFood food) return Stream.of(food);
                    if (value instanceof String group) return ServerProxy.jsonConfigParser.getListsConfig().foodGroups
                            .getOrDefault(group, List.of()).stream();
                    return Stream.empty();
                }).filter(food -> food.itemId != null && !foodStack(food).isEmpty())
                .filter(food -> config.foodItemBlacklist.stream().noneMatch(excluded -> {
                    if (excluded.contains(":")) return RiftUtil.itemStackMatchesString(foodStack(food), excluded);
                    return ServerProxy.jsonConfigParser.getListsConfig().foodGroups.getOrDefault(excluded, List.of()).stream()
                            .anyMatch(excludedFood -> RiftUtil.itemStackMatchesString(foodStack(food), excludedFood.itemId));
                })).toList();
        List<Map.Entry<String, Integer>> mining = creature.getBlockBreakLevelMap() == null ? List.of()
                : creature.getBlockBreakLevelMap().entrySet().stream().toList();
        boolean hasInfo = !foods.isEmpty() || !mining.isEmpty();
        PagedWidget.Controller controller = new PagedWidget.Controller();
        PagedWidget.Controller drawings = new PagedWidget.Controller();
        PagedWidget.Controller elements = new PagedWidget.Controller();
        PagedWidget.Controller stats = new PagedWidget.Controller();
        List<AbstractCreatureBuilder<?>> phases = new ArrayList<>();
        phases.add(creature);
        if (unlocked) phases.addAll(creature.getPhaseBuilderMaps().values());

        this.widthRel(1f).height(205)
                .child(Flow.column().sizeRel(1f).childPadding(5)
                        .child(new ParentWidget<>().widthRel(1f).height(90)
                                .child(new PhasePages(phases, phase -> {
                                    String name = creature.getName();
                                    if (phase instanceof CreaturePhaseBuilder variant) name += "_" + variant.getPhaseName();
                                    return UITexture.builder().location(RiftInitialize.MODID, "journal/" + name + "_journal")
                                            .imageSize(240, 180).iconColorType().name(name + "_journal").build().asWidget().sizeRel(1f);
                                }).size(120, 90).horizontalCenter().controller(drawings).onPageChange(index -> {
                                    if (elements.isInitialised()) elements.setPage(index);
                                    if (stats.isInitialised()) stats.setPage(index);
                                }))
                                .childIf(phases.size() > 1, () -> Flow.column().coverChildren().left(9).verticalCenter().childPadding(2)
                                        .child(new ButtonWidget<>().size(16, 12)
                                                .overlay(GuiTextures.MOVE_UP.asIcon().size(16, 8))
                                                .onMousePressed(button -> {
                                                    drawings.previousPage();
                                                    return true;
                                                }))
                                        .children(phases.size(), index -> {
                                            String key = "gui.prift.creature_moves.default_phase";
                                            if (phases.get(index) instanceof CreaturePhaseBuilder variant) {
                                                key = "entity." + creature.getName() + ".phase." + variant.getPhaseName();
                                            }
                                            return new PageButton(index, drawings).size(16, 12)
                                                    .background(false, new Circle().color(0xFF6F462A).asIcon().size(6))
                                                    .background(true, new Circle().color(0xFF492B16).asIcon().size(10),
                                                            new Circle().color(0xFFFFFFFF).asIcon().size(6))
                                                    .addTooltipLine(IKey.lang(key));
                                        })
                                        .child(new ButtonWidget<>().size(16, 12)
                                                .overlay(GuiTextures.MOVE_DOWN.asIcon().size(16, 8))
                                                .onMousePressed(button -> {
                                                    drawings.nextPage();
                                                    return true;
                                                }))))
                        .child(Flow.row().coverChildren().childPadding(3)
                                .child(new PageButton(0, controller).size(58, 12)
                                        .background(false, new Rectangle().hollow().color(0xFF000000))
                                        .background(true, new Rectangle().hollow().color(0xFFFFFFFF))
                                        .overlay(IKey.lang("journal.tab.description").scale(0.75f)))
                                .child(new PageButton(1, controller).size(58, 12)
                                        .background(false, new Rectangle().hollow().color(0xFF000000))
                                        .background(true, new Rectangle().hollow().color(0xFFFFFFFF))
                                        .overlay(IKey.lang("journal.tab.stats").scale(0.75f)))
                                .childIf(hasInfo, () -> new PageButton(2, controller).size(58, 12)
                                        .background(false, new Rectangle().hollow().color(0xFF000000))
                                        .background(true, new Rectangle().hollow().color(0xFFFFFFFF))
                                        .overlay(IKey.lang("journal.tab.info").scale(0.75f))))
                        .child(new PagedWidget<>().controller(controller).widthRel(1f).height(93)
                                .background(new Rectangle().hollow().color(0xFF000000))
                                .addPage(new ListWidget<>().widthRelOffset(1f, -4).heightRelOffset(1f, -4).left(2).top(2)
                                        .child(Flow.column().widthRel(1f).coverChildrenHeight().padding(4).childPadding(3)
                                                .child(Flow.row().widthRel(1f).height(12).childPadding(4)
                                                        .child(IKey.lang("gui.prift.creature_summary.elements").scale(0.75f).asWidget().width(52).height(12))
                                                        .child(new PhasePages(phases, phase -> MoveIconTextures.getCreatureElementWidget(phase.getElement()))
                                                                .controller(elements).size(26, 12)))
                                                .child(Flow.row().widthRel(1f).height(12).childPadding(4)
                                                        .child(IKey.lang("journal.description.diet").scale(0.75f).asWidget().width(52).height(12))
                                                        .child(IKey.lang(creature.getCreatureDiet().getTranslatedName()).scale(0.75f).asWidget()))
                                                .child(IKey.lang("journal.description.taming_method", tamingMethod).scale(0.75f).alignment(Alignment.CenterLeft).asWidget().widthRel(1f))
                                                .child(new Rectangle().color(0xFF555555).asWidget().widthRel(1f).height(1))
                                                .child(IKey.lang("entity."+creature.getName()+".spawn_description").scale(0.75f).alignment(Alignment.CenterLeft).asWidget().widthRel(1f))
                                                .childIf(unlocked, () -> IKey.lang("journal.entry." + creature.getName()).scale(0.75f).alignment(Alignment.CenterLeft).asWidget().widthRel(1f))
                                        )
                                )
                                .addPage(new ListWidget<>().widthRelOffset(1f, -4).heightRelOffset(1f, -4).left(2).top(2)
                                        .child(Flow.column().widthRel(1f).coverChildrenHeight().padding(4).childPadding(3)
                                                .childIf(!unlocked, () -> IKey.lang("journal.entry.locked").scale(0.75f).asWidget().widthRel(1f))
                                                .childIf(unlocked, () -> new PhasePages(phases, phase ->
                                                        Flow.column().widthRel(1f).coverChildrenHeight().childPadding(3)
                                                                .children(List.of(Stats.values()), stat -> new StatRow(stat, phase.getStats().get(stat))))
                                                        .controller(stats).widthRel(1f).coverChildrenHeight())))
                                .addPage(new ListWidget<>().widthRelOffset(1f, -4).heightRelOffset(1f, -4).left(2).top(2)
                                        .child(Flow.column().widthRel(1f).coverChildrenHeight().padding(4).childPadding(3)
                                                .childIf(!mining.isEmpty(), () -> IKey.lang("journal.mining_levels").scale(0.75f).asWidget().anchorLeft(0f))
                                                .childIf(!mining.isEmpty(), () -> new Grid().coverChildren().mapTo(8, mining.size(), index ->
                                                        index < mining.size() ? new MiningDisplay(mining.get(index)) : null).anchorLeft(0f))
                                                .childIf(!foods.isEmpty(), () -> IKey.lang("journal.favorite_foods").scale(0.75f).asWidget().anchorLeft(0f))
                                                .childIf(!foods.isEmpty(), () -> new Grid().coverChildren().mapTo(8, foods.size(), index ->
                                                        index < foods.size() ? new FoodDisplay(foodStack(foods.get(index))) : null).anchorLeft(0f))
                                        ))));
    }

    private static class PhasePages extends PagedWidget<PhasePages> {
        private PhasePages(@NotNull List<AbstractCreatureBuilder<?>> phases, @NotNull Function<AbstractCreatureBuilder<?>, IWidget> page) {
            phases.forEach(phase -> this.addPage(page.apply(phase)));
        }
    }

    private static class StatRow extends Flow {
        private StatRow(@NotNull Stats stat, double value) {
            super(GuiAxis.X);
            this.widthRel(1f).height(10).childPadding(2)
                    .child(IKey.str(stat.getTranslatedName()).scale(0.75f).asWidget().width(74).height(10))
                    .child(Flow.row().coverChildren().addTooltipLine(IKey.str(Double.toString(value)))
                            .children((int) Math.ceil(value), star -> {
                                boolean full = star + 1 <= value;
                                return (full ? STAT_STAR : STAT_STAR.getSubArea(0, 0, 0.5f, 1f))
                                        .withColorOverride(0xFF000000 | stat.getColor())
                                        .asWidget().size(full ? 8 : 4, 8);
                            }));
        }
    }

    @NotNull
    private static ItemStack foodStack(@NotNull RiftCreatureFood food) {
        String[] parts = food.itemId.split(":");
        if (parts.length < 2) return ItemStack.EMPTY;
        Item item = Item.REGISTRY.getObject(new ResourceLocation(parts[0], parts[1]));
        if (item == null) return ItemStack.EMPTY;
        int metadata = 0;
        if (parts.length > 2) {
            try {
                metadata = Math.max(0, Integer.parseInt(parts[2]));
            }
            catch (NumberFormatException ignored) {
                return ItemStack.EMPTY;
            }
        }
        return new ItemStack(item, 1, metadata);
    }

    private static class FoodDisplay extends ItemDisplayWidget implements Interactable {
        public FoodDisplay(@NotNull ItemStack stack) {
            this.item(stack);
            this.disableThemeBackground(true).disableHoverBackground()
                    .tooltipBuilder(tooltip -> {
                        tooltip.addLine(IKey.dynamic(stack::getDisplayName));
                        if (Loader.isModLoaded(RiftInitialize.JEI_MOD_ID)) {
                            tooltip.addLine(IKey.lang("journal.open_in_jei"));
                        }
                    });
        }

        @Override
        @NotNull
        public Result onMousePressed(int mouseButton) {
            if (mouseButton != 0 || !Loader.isModLoaded(RiftInitialize.JEI_MOD_ID)) return Result.IGNORE;
            if (!(this.getIngredient() instanceof ItemStack stack) || stack.isEmpty()) return Result.IGNORE;
            IJeiRuntime runtime = ModularUIJeiPlugin.getRuntime();
            if (runtime == null) return Result.IGNORE;
            runtime.getRecipesGui().show(runtime.getRecipeRegistry().createFocus(IFocus.Mode.OUTPUT, stack));
            Interactable.playButtonClickSound();
            return Result.SUCCESS;
        }
    }

    private static class MiningDisplay extends ItemDisplayWidget {
        private final int level;

        public MiningDisplay(@NotNull Map.Entry<String, Integer> mining) {
            this.level = mining.getValue();
            this.item(new ItemStack(switch (mining.getKey()) {
                case "pickaxe" -> Items.STONE_PICKAXE;
                case "axe" -> Items.STONE_AXE;
                case "shovel" -> Items.STONE_SHOVEL;
                default -> Items.AIR;
            }));
            this.size(18).addTooltipLine(IKey.lang("journal.mining_info", mining.getKey(), this.level));
        }

        @Override
        public void draw(ModularGuiContext context, WidgetThemeEntry<?> widgetTheme) {
            if (!(this.getIngredient() instanceof ItemStack stack) || stack.isEmpty()) return;
            GuiDraw.drawItem(stack, 1, 1, 16, 16, context.getCurrentDrawingZ());
            IKey.str(String.valueOf(this.level)).color(0xFFFFFFFF).drawAligned(context, 0, 0,
                    this.getArea().width, this.getArea().height, widgetTheme.getTheme(), Alignment.BottomRight);
        }

        @Override
        protected WidgetThemeEntry<?> getWidgetThemeInternal(ITheme theme) {
            return theme.getFallback();
        }
    }
}
