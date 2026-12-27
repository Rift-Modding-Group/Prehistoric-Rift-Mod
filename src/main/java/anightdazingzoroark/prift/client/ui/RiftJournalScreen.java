package anightdazingzoroark.prift.client.ui;

import anightdazingzoroark.prift.RiftInitialize;
import anightdazingzoroark.prift.client.ui.widgets.JournalCreatureTabs;
import anightdazingzoroark.prift.api.creature.RiftCreatureEnums.CreatureCategory;
import anightdazingzoroark.prift.api.creature.builder.RiftCreatureBuilder;
import anightdazingzoroark.prift.server.entity.creature.RiftCreatureRegistry;
import anightdazingzoroark.prift.server.properties.PlayerJournalProperties;
import com.cleanroommc.modularui.api.ITheme;
import com.cleanroommc.modularui.api.drawable.IKey;
import com.cleanroommc.modularui.drawable.GuiTextures;
import com.cleanroommc.modularui.drawable.Rectangle;
import com.cleanroommc.modularui.drawable.UITexture;
import com.cleanroommc.modularui.factory.ClientGUI;
import com.cleanroommc.modularui.screen.CustomModularScreen;
import com.cleanroommc.modularui.screen.ModularPanel;
import com.cleanroommc.modularui.screen.viewport.ModularGuiContext;
import com.cleanroommc.modularui.theme.WidgetTheme;
import com.cleanroommc.modularui.theme.WidgetThemeEntry;
import com.cleanroommc.modularui.value.StringValue;
import com.cleanroommc.modularui.widget.ParentWidget;
import com.cleanroommc.modularui.widgets.ButtonWidget;
import com.cleanroommc.modularui.widgets.ListWidget;
import com.cleanroommc.modularui.widgets.layout.Flow;
import com.cleanroommc.modularui.widgets.layout.Grid;
import com.cleanroommc.modularui.widgets.textfield.TextFieldWidget;
import net.minecraft.client.Minecraft;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.jetbrains.annotations.NotNull;
import org.lwjgl.input.Keyboard;

import java.util.Arrays;
import java.util.List;

@SideOnly(Side.CLIENT)
public class RiftJournalScreen extends CustomModularScreen {
    private String selectedCreature = "";
    private CreatureCategory category;
    private boolean viewingAll;
    private boolean searching;
    private int creatureSelectionVersion;
    private final StringValue search = new StringValue("");

    public RiftJournalScreen() {
        super(RiftInitialize.MODID);
    }

    @Override
    @NotNull
    public ModularPanel buildUI(ModularGuiContext context) {
        return new ModularPanel("rift_journal") {
            @Override
            public boolean onKeyPressed(char typedChar, int keyCode) {
                if (keyCode == Keyboard.KEY_ESCAPE) {
                    if (RiftJournalScreen.this.searching) {
                        RiftJournalScreen.this.searching = false;
                        RiftJournalScreen.this.search.setStringValue("");
                        RiftJournalScreen.this.selectedCreature = "";
                    }
                    else if (RiftJournalScreen.this.category != null || RiftJournalScreen.this.viewingAll) {
                        RiftJournalScreen.this.category = null;
                        RiftJournalScreen.this.viewingAll = false;
                        RiftJournalScreen.this.selectedCreature = "";
                    }
                    else ClientGUI.open(new RiftPartyScreen());
                    return true;
                }
                return super.onKeyPressed(typedChar, keyCode);
            }
        }.size(400, 240).background((drawContext, x, y, width, height, theme) -> {
            new Rectangle().color(0xFF000000).cornerRadius(5).draw(drawContext, x, y, width, height, theme);
            new Rectangle().color(0xFF492B16).cornerRadius(5).draw(drawContext, x + 1, y + 1, width - 2, height - 2, theme);
            new Rectangle().color(0xFF603A22).cornerRadius(5).draw(drawContext, x + 4, y + 4, width - 8, height - 8, theme);
            new Rectangle().color(0xFFCCB998).cornerRadius(5).draw(drawContext, x + 5, y + 5, width - 10, height - 10, theme);
            new Rectangle().color(0xFF6F462A).draw(drawContext, x + width / 2 - 1, y + 5, 2, height - 10, theme);
        }).disableHoverBackground()
                .child(new Index().size(189, 225).left(8).top(8))
                .child(new Entry().size(189, 225).right(8).top(8));
    }

    private class Index extends ParentWidget<Index> {
        private CreatureCategory previousCategory;
        private boolean previousSearching;
        private boolean previousViewingAll;
        private boolean initialized;
        private int previousCount = -1;

        @Override
        public void onUpdate() {
            super.onUpdate();
            PlayerJournalProperties journal = PlayerJournalProperties.get(Minecraft.getMinecraft().player);
            if (journal == null) return;
            List<String> discovered = RiftCreatureRegistry.getCreatureNames().stream().filter(journal::hasDiscovered).toList();
            if (this.initialized && this.previousCategory == RiftJournalScreen.this.category
                    && this.previousSearching == RiftJournalScreen.this.searching
                    && this.previousViewingAll == RiftJournalScreen.this.viewingAll
                    && this.previousCount == discovered.size()
            ) {
                return;
            }
            this.initialized = true;
            this.previousCategory = category;
            this.previousSearching = searching;
            this.previousViewingAll = viewingAll;
            this.previousCount = discovered.size();
            List<CreatureCategory> categories = Arrays.stream(CreatureCategory.values())
                    .filter(value -> discovered.stream()
                            .anyMatch(name -> RiftCreatureRegistry.getCreatureBuilder(name).getCreatureCategory() == value)).toList();
            this.removeAll();
            this.child(Flow.column().sizeRel(1f).childPadding(5)
                    .child(new ParentWidget<>().widthRel(1f).height(12)
                            .child(IKey.dynamic(() -> {
                                if (viewingAll) return IKey.lang("journal.all").get();
                                return category == null ? IKey.lang("journal.index").get() : category.getTranslatedName(true);
                            })
                                    .asWidget().left(0))
                            .child(Flow.row().coverChildren().childPadding(2).right(0)
                                    .childIf(category != null || viewingAll || searching, () -> new ButtonWidget<>().size(12)
                                            .overlay(UITexture.builder().location(RiftInitialize.MODID, "ui/ui_icons")
                                                    .imageSize(48, 32).subAreaXYWH(0, 0, 16, 16).iconColorType().name("journal_back").build())
                                            .addTooltipLine(IKey.lang(searching ? "journal.exit_search_tooltip" : "journal.back_to_index_tooltip"))
                                            .onMousePressed(button -> {
                                                if (searching) {
                                                    searching = false;
                                                    search.setStringValue("");
                                                }
                                                else {
                                                    category = null;
                                                    viewingAll = false;
                                                }
                                                selectedCreature = "";
                                                return true;
                                            }))
                                    .childIf(!searching, () -> new ButtonWidget<>().size(12).overlay(GuiTextures.SEARCH)
                                            .addTooltipLine(IKey.lang("journal.search_tooltip"))
                                            .onMousePressed(button -> {
                                                searching = true;
                                                return true;
                                            }))))
                    .childIf(searching, () -> new TextFieldWidget().widthRel(0.8f).height(18)
                            .hintText(IKey.lang("journal.search_hint").get()).value(search))
                    .childIf(!searching && category == null && !viewingAll, () -> Flow.column().widthRel(1f).coverChildrenHeight().childPadding(5)
                            .childIf(!discovered.isEmpty(), () -> new ButtonWidget<>().height(20).widthRel(0.75f)
                                    .overlay(IKey.lang("journal.all"))
                                    .onMousePressed(button -> {
                                        viewingAll = true;
                                        return true;
                                    }))
                            .children(categories.size(), index -> new ButtonWidget<>().height(20).widthRel(0.75f)
                                    .overlay(IKey.str(categories.get(index).getTranslatedName(true)))
                                    .onMousePressed(button -> {
                                        category = categories.get(index);
                                        return true;
                                    })))
                    .childIf(searching || category != null || viewingAll, () -> new CreatureGrid().widthRel(1f).height(180)));
        }
    }

    private class CreatureGrid extends ParentWidget<CreatureGrid> {
        private String previousSearch;
        private List<String> previousCreatures = List.of();
        private boolean initialized;

        @Override
        public void onUpdate() {
            super.onUpdate();
            PlayerJournalProperties journal = PlayerJournalProperties.get(Minecraft.getMinecraft().player);
            if (journal == null) return;
            List<String> creatures = RiftCreatureRegistry.getCreatureNames().stream().filter(journal::hasDiscovered)
                    .filter(name -> RiftJournalScreen.this.category == null
                            || RiftCreatureRegistry.getCreatureBuilder(name).getCreatureCategory() == category)
                    .filter(name -> !searching || RiftCreatureRegistry.getCreatureBuilder(name).getLocalizedName().toLowerCase()
                            .contains(search.getStringValue().toLowerCase())).sorted().toList();
            if (this.initialized && search.getStringValue().equals(this.previousSearch) && creatures.equals(this.previousCreatures)) return;
            this.initialized = true;
            this.previousSearch = search.getStringValue();
            this.previousCreatures = creatures;
            this.removeAll();
            if (creatures.isEmpty()) return;
            this.child(new ListWidget<>().sizeRel(1f).child(new Grid().coverChildren().mapTo(5, creatures.size(), index ->
                    index < creatures.size() ? new CreatureButton(creatures.get(index)).margin(2) : null)));
        }
    }

    private class CreatureButton extends ButtonWidget<CreatureButton> {
        private final String creature;

        public CreatureButton(String creature) {
            this.creature = creature;
            this.size(32);
            PlayerJournalProperties journal = PlayerJournalProperties.get(Minecraft.getMinecraft().player);
            String name = RiftCreatureRegistry.getCreatureBuilder(creature).getLocalizedName();
            this.addTooltipLine(IKey.str(journal != null && journal.hasUnlocked(creature) ? name : "(" + name + ")"));
        }

        @Override
        public void draw(ModularGuiContext context, WidgetThemeEntry<?> widgetTheme) {
            WidgetTheme theme = this.getActiveWidgetTheme(widgetTheme, this.isHovering());
            int color = this.isHovering() ? 0xFFFFFFFF : selectedCreature.equals(this.creature) ? 0xFFFFFF00 : 0xFF000000;
            new Rectangle().color(color).cornerRadius(5).drawAtZero(context, this.getArea(), theme);
            new Rectangle().color(0xFF484848).cornerRadius(5).draw(context, 1, 1, 30, 30, theme);
            new Rectangle().color(0xFF212121).cornerRadius(5).draw(context, 2, 2, 28, 28, theme);
            UITexture.builder().location(RiftInitialize.MODID, "icons/" + this.creature + "_icon")
                    .imageSize(24, 24).iconColorType().name(this.creature + "_icon").build().draw(context, 4, 4, 24, 24, theme);
            PlayerJournalProperties journal = PlayerJournalProperties.get(Minecraft.getMinecraft().player);
            if (journal != null && !journal.hasUnlocked(this.creature)) GuiTextures.LOCKED.draw(context, 8, 8, 16, 16, theme);
        }

        @Override
        @NotNull
        public Result onMousePressed(int mouseButton) {
            selectedCreature = this.creature;
            creatureSelectionVersion++;
            this.playClickSound();
            return Result.SUCCESS;
        }

        @Override
        public WidgetThemeEntry<?> getWidgetThemeInternal(ITheme theme) {
            return theme.getFallback();
        }
    }

    private class Entry extends ParentWidget<Entry> {
        private String previousCreature;
        private boolean previousUnlocked;
        private int previousSelectionVersion = -1;

        @Override
        public void onUpdate() {
            super.onUpdate();
            PlayerJournalProperties journal = PlayerJournalProperties.get(Minecraft.getMinecraft().player);
            if (journal == null) return;
            boolean unlocked = journal.hasUnlocked(selectedCreature);
            if (selectedCreature.equals(this.previousCreature) && unlocked == this.previousUnlocked && creatureSelectionVersion == this.previousSelectionVersion) return;
            this.previousCreature = selectedCreature;
            this.previousUnlocked = unlocked;
            this.previousSelectionVersion = creatureSelectionVersion;
            this.removeAll();
            RiftCreatureBuilder creature = RiftCreatureRegistry.getCreatureBuilder(selectedCreature);
            if (creature == null) {
                this.child(IKey.lang("journal.introduction").scale(0.75f).asWidget().widthRel(1f));
                return;
            }
            this.child(Flow.column().sizeRel(1f).childPadding(5)
                    .child(IKey.str(creature.getLocalizedName()).asWidget().height(12))
                    .child(new JournalCreatureTabs(creature, unlocked)));
        }
    }
}
