package com.cimdy.ui.widget.keyword;

import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * 一个「关键字」的数据模型：在任意 tooltip 文本里被命中后，弹出它的描述窗口。
 *
 * <p>字段说明：
 * <ul>
 *   <li>{@link #id} —— 唯一标识，同时自动充当翻译键（{@code <ns>:keyword.<id>}）。</li>
 *   <li>{@link #title} —— 展示用标题（如 {@code Ailment}）。</li>
 *   <li>{@link #aliases} —— 触发匹配的别名集合（默认包含 title）。匹配时大小写不敏感、
 *       且要求词边界，避免把 {@code ail} 误命中 {@code frail}。</li>
 *   <li>{@link #keys} —— 翻译键集合（如 {@code <ns>:keyword.ailment}）。运行时若某 tooltip 行
 *       本身就是一个 {@code TranslatableComponent} 且其翻译键精确命中，则整行作为该关键字的命中，
 *       这是与「文本子串模糊匹配」并列的<b>精确匹配维度</b>。</li>
 *   <li>{@link #descKey} —— 描述翻译键（如 {@code <ns>:keyword.ailment.desc}）。运行时
 *       {@link KeywordRegistry#compileDescription} 取该键的<b>本地化散文</b>并按行自动递归匹配关键字，
 *       无需内嵌 {@code $[id]} 占位符。</li>
 * </ul>
 *
 * <p>整个系统面向数据驱动：本类只是纯数据，真正的「抓取/维护机制知识」交给
 * {@code data/<ns>/keywords/<id>.json}（按 id 分文件，见 {@link KeywordRegistry#loadFromResourceManager}）。
 */
public class KeywordEntry {

    public final String id;
    public final Component title;
    public final List<Component> aliases;
    /** 描述翻译键（如 {@code <ns>:keyword.ailment.desc}），运行时取本地化散文后逐行自动递归匹配关键字。 */
    public final String descKey;
    /** 小写化后的别名，仅供匹配使用。 */
    final List<String> aliasLower;
    /** 翻译键集合（如 {@code <ns>:keyword.ailment}），供运行时精确匹配；自动含 {@code <ns>:keyword.<id>}。 */
    public final List<String> keys;

    private KeywordEntry(Builder b) {
        this.id = b.id;
        this.title = b.title;
        this.aliases = List.copyOf(b.aliases);
        this.descKey = b.descKey;

        List<String> al = new ArrayList<>();
        // Locale.ROOT 必须与 KeywordRegistry#find 的折叠方式一致（tr_TR 下 "I"→"ı" 会漏匹配）
        for (Component c : this.aliases) al.add(c.getString().toLowerCase(Locale.ROOT));
        String t = this.title.getString().toLowerCase(Locale.ROOT);
        if (!al.contains(t)) al.add(0, t);
        this.aliasLower = List.copyOf(al);

        List<String> ks = new ArrayList<>(b.keys);
        ks.add(KeywordRegistry.namespace() + ":keyword." + this.id); // 自动以 id 充当翻译键，数据可省略 key
        this.keys = List.copyOf(ks);
    }

    /** 小写别名集合，供匹配。 */
    public List<String> aliasStrings() { return aliasLower; }

    /** 翻译键集合（已含自动注入的 {@code <ns>:keyword.<id>}），供精确匹配。 */
    public List<String> keyStrings() { return keys; }

    /** 描述翻译键；渲染端经 {@link KeywordRegistry#compileDescription} 取本地化散文并逐行自动递归匹配关键字。 */
    public String descKey() { return descKey; }

    public static Builder builder(String id, Component title) {
        return new Builder(id, title);
    }

    public static class Builder {
        final String id;
        final Component title;
        final List<Component> aliases = new ArrayList<>();
        String descKey;
        final List<String> keys = new ArrayList<>();

        Builder(String id, Component title) {
            this.id = id;
            this.title = title;
        }

        public Builder alias(Component c) { aliases.add(c); return this; }
        public Builder alias(String s)   { aliases.add(Component.literal(s)); return this; }
        /** 声明描述翻译键（如 {@code <ns>:keyword.ailment.desc}），运行时取本地化散文后逐行自动递归匹配关键字。 */
        public Builder description(String key) { this.descKey = key; return this; }
        /** 声明一个翻译键（如 {@code <ns>:keyword.ailment}），运行时按此键精确匹配 tooltip 的翻译键。 */
        public Builder key(String k)      { keys.add(k); return this; }

        public KeywordEntry build() { return new KeywordEntry(this); }
    }
}
