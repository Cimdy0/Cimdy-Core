package com.cimdy.ui.widget.render;

import com.cimdy.ui.screen.DialogScreen;
import com.cimdy.ui.widget.component.badge.Badge;
import com.cimdy.ui.widget.component.button.Button;
import com.cimdy.ui.widget.component.panel.SplitPane;
import com.cimdy.ui.widget.component.panel.Window;
import com.cimdy.ui.widget.core.Node;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

import java.util.List;

/** 样式/装配端口：框架共享的尺度真源与中性占位，业务视觉由消费端风格类覆盖。 */
public final class UiStyles {
    public static final int UI_PAD = 4;
    public static final int UI_ROW_H = 18;
    public static final int UI_LINE_H = 12;
    public static final int UI_TITLE_H = 12;
    public static final int UI_CONTROL_H = 14;
    public static final int PAD = UI_PAD;
    public static final int BAR_HEIGHT = UI_CONTROL_H;
    public static final float SCALE_BTN = 0.8F;
    public static final float SCALE_META = 0.7F;

    private UiStyles() {}

    public static Node emptyHint() {
        Node n = new Node().id("empty-hint");
        n.flex.height = UI_ROW_H;
        n.with(Renderers.text(Component.translatable("ui.lib.empty"))
                .color(Theme.current().placeholderText())
                .align(Align.CENTER)
                .vAlign(VAlign.MIDDLE));
        return n;
    }

    public static Button button(Component label) { return Button.of(label).styled(); }

    public static Button listRow() {
        Button row = button(Component.empty());
        row.flex.height = UI_ROW_H;
        row.padding(0, UI_PAD);
        return row;
    }

    public static Badge badge(Component text) { return Badge.of(text); }

    public static SplitPane splitHorizontal(Node a, Node b) { return SplitPane.horizontal(a, b); }

    public static Window panel(Component title, int width, int height) {
        Window w = Window.of(title).styled().closable(true).glow();
        w.flex.size(width, height);
        return w;
    }

    public static Window dialog(Component title, int width, int height) {
        Window w = Window.of(title).styled().closable(true);
        w.flex.size(width, height);
        return w;
    }

    public static void confirm(Component title, Component message, Runnable onConfirm) {
        confirm(title, List.of(message), onConfirm);
    }

    public static void confirm(Component title, List<Component> message, Runnable onConfirm) {
        Minecraft.getInstance().setScreenAndShow(new DialogScreen(title, message, new DialogScreen.Handler() {
            @Override public void onConfirm() { if (onConfirm != null) onConfirm.run(); }
            @Override public void onCancel() {}
        }, true));
    }
}
