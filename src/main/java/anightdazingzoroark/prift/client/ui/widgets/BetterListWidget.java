package anightdazingzoroark.prift.client.ui.widgets;

import com.cleanroommc.modularui.api.GuiAxis;
import com.cleanroommc.modularui.api.widget.IWidget;
import com.cleanroommc.modularui.screen.viewport.ModularGuiContext;
import com.cleanroommc.modularui.theme.WidgetThemeEntry;
import com.cleanroommc.modularui.widgets.ListWidget;
import it.unimi.dsi.fastutil.ints.IntList;

import java.lang.reflect.Field;
import java.util.List;

/**
 * uses reflection until i figure out how to get riftui working on my laptop
 * its to deal with how separators also apply after the final widget, which should not happen
 * todo: remove after putting this fix directly inside riftui
 * */
public class BetterListWidget<I extends IWidget, W extends ListWidget<I, W>> extends ListWidget<I, W> {
    //-----temp reflection starts here-----
    private static final Field SEPARATOR_POSITIONS;

    static {
        try {
            SEPARATOR_POSITIONS = ListWidget.class.getDeclaredField("separatorPositions");
            SEPARATOR_POSITIONS.setAccessible(true);
        }
        catch (ReflectiveOperationException e) {
            throw new ExceptionInInitializerError(e);
        }
    }

    private IntList getSeparatorPositions() {
        try {
            return (IntList) SEPARATOR_POSITIONS.get(this);
        }
        catch (IllegalAccessException e) {
            throw new IllegalStateException(e);
        }
    }
    //-----temp reflection ends here-----

    @Override
    public void draw(ModularGuiContext context, WidgetThemeEntry<?> widgetTheme) {
        if (this.getChildSeparator() == null || this.getSeparatorPositions().isEmpty()) return;

        GuiAxis axis = this.getScrollData().getAxis();
        int x = getArea().getPadding().getLeft(), y = getArea().getPadding().getTop(), w, h;
        if (axis.isHorizontal()) {
            w = this.getChildSeparator().getWidth();
            h = getArea().h() - getArea().getPadding().vertical();
        }
        else {
            w = getArea().w() - getArea().getPadding().horizontal();
            h = this.getChildSeparator().getHeight();
        }

        for (int index = 0; index < this.getSeparatorPositions().size() - 1; index++) {
            int p = this.getSeparatorPositions().getInt(index);

            if (axis.isHorizontal()) {
                x = p;
            }
            else {
                y = p;
            }
            this.getChildSeparator().draw(context, x, y, w, h, getActiveWidgetTheme(widgetTheme, isHovering()));
        }
    }

    @Override
    public boolean layoutWidgets() {
        if (!hasChildren()) return true;
        if (this.isWrapTight() && !resizer().isSizeCalculated(getAxis())) {
            return false;
        }
        this.getSeparatorPositions().clear();
        GuiAxis axis = getAxis();
        int separatorSize = getSeparatorSize();
        int p = getArea().getPadding().getStart(axis);

        List<IWidget> orderedChildren = this.getOrderedChildren();
        for (int index = 0; index < orderedChildren.size(); index++) {
            IWidget widget = orderedChildren.get(index);

            if (shouldIgnoreChildSize(widget)) {
                widget.resizer().updateResized();
                continue;
            }
            if (widget.resizer().hasPos(axis)) {
                widget.resizer().updateResized();
                continue;
            }
            if (!widget.resizer().isSizeCalculated(axis)) return false;

            p += widget.getArea().getMargin().getStart(axis);
            widget.getArea().setRelativePoint(axis, p);
            p += widget.getArea().getSize(axis) + widget.getArea().getMargin().getEnd(axis);
            widget.resizer().setPosResized(axis, true);
            widget.resizer().setMarginPaddingApplied(true);
            this.getSeparatorPositions().add(p);
            if (index + 1 < orderedChildren.size()) p += separatorSize;
        }
        int size = p + getArea().getPadding().getEnd(axis);
        getScrollData().setScrollSize(size);
        int widgetSize = getArea().getSize(axis);
        if (this.isWrapTight() && size < widgetSize) {
            getArea().setSize(getAxis(), size);
            resizer().setSizeResized(axis, true);
            if (resizer().isPosCalculated(axis)) {
                resizer().setPosResized(axis, false);
            }
        }
        return true;
    }
}
