package com.cimdy.ui.widget.compose.semantic;

import com.cimdy.ui.widget.render.UiStyles;
import com.cimdy.ui.widget.anim.AnimRegistry;
import com.cimdy.ui.widget.anim.AnimatedNode;
import com.cimdy.ui.widget.core.Node;
import com.cimdy.ui.widget.flex.enums.AlignItems;
import com.cimdy.ui.widget.render.*;
import net.minecraft.network.chat.Component;

/**
 * 带标题的主题卡片容器（语义部件）。
 *
 * <p>把「标题栏 + 隔线 + 主体」这一套被各 Screen 反复手搓的排版收成一个部件：
 * 整个卡片底来自 {@link Theme#current()#panel()}，标题文字与隔线也全部走调色板
 * 屏幕里从此只写 {@code new Section().title(...).body().add(...)}。
 *
 * <p>典型用法：
 * <pre>{@code
 * Section s = new Section().title(Component.literal("属性"));
 * s.body().add(new KeyValue().label(Component.literal("等级")).value(Component.literal("12")));
 * s.body().add(buttonBar);
 * }</pre>
 *
 * <p>可用 {@link #collapsible()} 让标题栏可点击折叠 / 展开主体（常用于「高级设置」类分组）。
 */
public class Section extends Node {

    private final Node header;
    private final TextRendererI titleText;
    private final Node divider;
    /** 主体用 AnimatedNode：折叠 / 展开时内容做 fade（纯视觉 alpha，不补间高度）。 */
    private final AnimatedNode body;
    private boolean collapsible = false;
    /** 逻辑展开态（折叠淡出期间 body.visible 仍为 true，故不能直接读 visible 判定）。 */
    private boolean expanded = true;
    private Component titleC = Component.empty();

    public Section() {
        this.id = "section";
        column();
        // 整张卡片底：面板色 + 圆角边框，全部来自 Theme，零内联 ARGB
        with(Theme.current().panel());

        header = new Node().row();
        header.id = "section-header";
        header.flex.height = UiStyles.UI_TITLE_H;
        header.flex.alignItems = AlignItems.CENTER;
        header.padding(0, UiStyles.UI_PAD);
        titleText = Renderers.text(Component.empty())
                .align(Align.LEFT)
                .vAlign(VAlign.MIDDLE)
                .color(Theme.current().text());
        Node titleNode = new Node().with(titleText);
        titleNode.flex.grow = 1;
        header.add(titleNode);

        divider = new Node();
        divider.id = "section-divider";
        divider.flex.height = 1;
        divider.with(Renderers.color(Theme.current().borderDisabled()));

        body = new AnimatedNode();
        body.column();
        body.id = "section-body";
        body.flex.grow = 1;
        body.padding(UiStyles.UI_PAD);

        add(header);
        add(divider);
        add(body);
    }

    /** 设标题；传 null / 空隐藏整个标题栏（只剩主体）。 */
    public Section title(Component c) {
        this.titleC = (c == null) ? Component.empty() : c;
        boolean has = !titleC.getString().isEmpty();
        titleText.setLine(0, titleC);
        header.visible = has;
        divider.visible = has;
        return this;
    }

    /** 返回主体节点，往里 {@code add} 内容即可。内容随卡片整体换肤。 */
    public Node body() { return body; }

    /** 让标题栏可点击折叠 / 展开主体（默认关闭）。 */
    public Section collapsible() { this.collapsible = true; return this; }

    /** 当前主体是否展开。 */
    public boolean isExpanded() { return expanded; }

    /** 折叠 / 展开切换。 */
    public void toggle() { if (expanded) collapse(); else expand(); }

    /** 展开：高度瞬时打开（布局变化），内容 fade-in（纯视觉，MOUNT 令牌时长）。 */
    public void expand() {
        expanded = true;
        body.visible = true;
        if (AnimRegistry.animationsActive()) {
            body.anim().alpha = 0F;
            body.fadeIn(AnimRegistry.ms(AnimRegistry.Trigger.MOUNT));
        }
    }

    /**
     * 折叠：内容先 fade-out（UNMOUNT 令牌时长），到点再由 onFadeComplete 把 body.visible 置 false
     * （高度瞬时收起 = 布局变化，<b>不补间高度</b>）。动画关闭 / reduced-motion 时瞬时收起。
     */
    public void collapse() {
        expanded = false;
        if (AnimRegistry.animationsActive()) {
            body.fadeOut(AnimRegistry.ms(AnimRegistry.Trigger.UNMOUNT));
            body.onFadeComplete(() -> { if (!expanded) body.visible = false; });
        } else {
            body.visible = false;
        }
    }

    @Override
    protected boolean onMouseClicked(double lx, double ly, int button) {
        // 标题栏命中区：从卡片顶部到隔线为止；仅折叠模式消费这次点击
        if (collapsible && ly >= 0 && ly <= header.height + 1) {
            toggle();
            return true;
        }
        return false;
    }

    @Override
    public Section copy() {
        Section s = new Section();
        s.flex.copyFrom(flex);
        s.id = id;
        s.visible = visible;
        s.state = state;
        s.collapsible = collapsible;
        s.title(titleC);
        if (!expanded) { s.expanded = false; s.body.visible = false; }
        for (Node c : body.children) s.body.add(c.copy());
        return s;
    }
}
