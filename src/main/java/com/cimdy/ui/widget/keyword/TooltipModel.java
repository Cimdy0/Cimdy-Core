package com.cimdy.ui.widget.keyword;

import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * 关键字 tooltip 的渲染期数据模型（包内共享，非 public 以减少文件数）。
 *
 * <ul>
 *   <li>{@link ParsedLine} —— 一行 tooltip：原文 + 解析出的关键字跨度。</li>
 *   <li>{@link KeywordSpan} —— 一个关键字的字符区间，布局后填入绝对坐标供命中测试。</li>
 *   <li>{@link BoxLayout} —— 一个 tooltip 盒子的几何信息（绝对坐标 + 全部关键字跨度）。</li>
 * </ul>
 */
class ParsedLine {
    /**
     * 绘制用组件：<b>必须与 {@link #text} 一致</b>。无 {@code $[id]} 占位符时就是原组件（保住行内配色），
     * 否则是解析后的字面量文本 —— 若画未解析原文而按 {@code text} 算 span 坐标，会露出裸的 {@code $[id]}
     * 且高亮下划线错位。
     */
    final Component display;
    final String text;
    final List<KeywordSpan> spans;
    final int lineWidth;

    ParsedLine(Component display, String text, List<KeywordSpan> spans, int lineWidth) {
        this.display = display;
        this.text = text;
        this.spans = spans;
        this.lineWidth = lineWidth;
    }
}

class KeywordSpan {
    final KeywordEntry entry;
    final int charStart, charEnd;
    /** 布局后填充的绝对坐标（命中测试用）。 */
    int absX, absY, w, h;

    KeywordSpan(KeywordEntry entry, int charStart, int charEnd) {
        this.entry = entry;
        this.charStart = charStart;
        this.charEnd = charEnd;
    }
}

class BoxLayout {
    int absX, absY, width, height;
    final List<ParsedLine> lines;
    final List<KeywordSpan> spans = new ArrayList<>();

    BoxLayout(List<ParsedLine> lines) { this.lines = lines; }
}

