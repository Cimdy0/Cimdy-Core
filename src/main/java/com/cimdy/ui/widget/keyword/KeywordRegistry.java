package com.cimdy.ui.widget.keyword;

import com.cimdy.ui.widget.render.Draw;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.*;

/**
 * 关键字注册表：数据驱动的「翻译键 / 文本 ↔ 关键字条目」索引。
 *
 * <p>匹配源有两种（对齐用户需求「按 tooltip 文字或某个与关键字匹配的翻译键」）：
 * <ul>
 *   <li><b>纯文本</b>：对 tooltip 每一行的展示字符串做大小写不敏感 + 词边界的子串匹配；
 *       这是覆盖「物品栏 / 任意未知 tooltip」的主力路径，无需业务方任何配合。</li>
 *   <li><b>翻译键（精确匹配）</b>：若某 tooltip 行本身是一个 {@link TranslatableContents}，
 *       取其翻译键在 {@link #byKey} 中做<b>精确</b>查找（大小写不敏感）。这覆盖了「行文本与
 *       关键字标题不同、但翻译键能唯一确定语义」的情形，是比模糊子串更稳的维度。
 *       数据文件里一个条目可声明 {@code key} / {@code keys} 字段（以 {@code @} 开头即视为翻译键）。</li>
 * </ul>
 *
 * <p>数据来源：{@link #loadDefault} 经客户端 {@link ResourceManager} 枚举 {@code assets/<ns>/keywords/*.json}
 * （每个关键字一个文件，按 id 组织；文件由 {@code KeywordProvider} 生成到
 * {@code src/generated/resources/data/<ns>/keywords/<id>.json}），因此新增/修正机制知识只需改
 * {@code KeywordSource} 并重跑 datagen、不动运行时代码。运行时装载路径与 datagen 写出路径一致。
 */
public class KeywordRegistry {

    private static final Logger LOGGER = LoggerFactory.getLogger(KeywordRegistry.class);
    private static String namespace = "ui";
    /** 消费端注入资源命名空间（Hideout 用 hideout，CoE 用 coe）。 */
    public static void namespace(String ns) { namespace = ns == null ? "ui" : ns; }
    public static String namespace() { return namespace; }

    private static KeywordRegistry INSTANCE;

    private final Map<String, KeywordEntry> byId = new LinkedHashMap<>();
    private final Map<String, KeywordEntry> byKey = new HashMap<>();
    private final List<KeywordEntry> all = new ArrayList<>();

    /** 懒加载单例：首次访问即枚举客户端资源包 {@code assets/<ns>/keywords/*.json} 装载。 */
    public static KeywordRegistry instance() {
        if (INSTANCE == null) {
            INSTANCE = new KeywordRegistry();
            INSTANCE.loadDefault();
        }
        return INSTANCE;
    }

    public void register(KeywordEntry e) {
        if (e == null || byId.containsKey(e.id)) return;
        byId.put(e.id, e);
        all.add(e);
        // 统一 Locale.ROOT：tr_TR 下无 Locale 的 "I"→"ı" 会让大小写折叠结果与写入侧不一致而漏匹配
        for (String k : e.keyStrings()) byKey.putIfAbsent(k.toLowerCase(Locale.ROOT), e);
    }

    public KeywordEntry get(String id) { return byId.get(id); }

    public List<KeywordEntry> all() { return all; }

    /** 翻译键精确查找：命中返回条目，未命中返回 null（大小写不敏感）。 */
    public KeywordEntry findByKey(String key) {
        if (key == null) return null;
        return byKey.get(key.toLowerCase(Locale.ROOT));
    }

    /** 懒加载单例的默认装载入口：枚举客户端资源包 {@code assets/<ns>/keywords/*.json}（按 id 分文件）。 */
    public void loadDefault() {
        ResourceManager rm;
        try {
            rm = Minecraft.getInstance().getResourceManager();
        } catch (Exception e) {
            LOGGER.warn("[coe-keyword] 客户端资源管理器暂不可用，关键字注册表为空", e);
            return;
        }
        if (rm == null) {
            LOGGER.warn("[coe-keyword] 客户端资源管理器为空，关键字注册表为空"
                    + "（请先运行 datagen 生成 assets/<ns>/keywords/*.json）");
            return;
        }
        loadFromResourceManager(rm);
    }

    /**
     * 从客户端 {@link ResourceManager} 枚举 {@code assets/<ns>/keywords/*.json} 并逐个解码（按 id 分文件）。
     *
     * <p>单文件 JSON 形状（与 {@code KeywordProvider} 写出一致）：
     * <pre>{@code
     * { "id":"ailment", "title":"@<ns>:keyword.ailment",
     *   "aliases":["Ailment","Ailments"],
     *   "keys":["<ns>:keyword.ailment"],
     *   "description":"@<ns>:keyword.ailment.desc" }
     * }</pre>
     * {@code description} = 单个翻译键（以 {@code @} 前缀声明）；运行时
     * {@code compileDescription} 取该键的<b>本地化散文</b>，逐行跑 {@link #find} 自动匹配，使散文里出现的
     * 其它关键字名被自动递归渲染。{@code title} 同样以 {@code @} 前缀声明为翻译键。
     * 加载失败（目录缺失/损坏）不致命、注册表保持为空不影响其它 tooltip，但<b>不再静默</b>：
     * 缺文件与解析异常都会打 WARN。
     */
    public void loadFromResourceManager(ResourceManager manager) {
        Map<ResourceLocation, Resource> resources;
        try {
            resources = manager.listResources("keywords", p -> p.getPath().endsWith(".json"));
        } catch (Exception e) {
            LOGGER.warn("[coe-keyword] 枚举 data/<ns>/keywords 失败，注册表为空", e);
            return;
        }
        if (resources.isEmpty()) {
            LOGGER.warn("[coe-keyword] 未找到关键字数据 assets/<ns>/keywords/*.json：注册表为空，"
                    + "悬停 / ALT / 左键 pin / Ctrl 窗口均无效果（请先运行 datagen 生成 keywords/*.json）");
            return;
        }
        for (Map.Entry<ResourceLocation, Resource> en : resources.entrySet()) {
            // 只吃本命名空间，避免别的 mod 同名目录污染
            if (!namespace().equals(en.getKey().getNamespace())) continue;
            try (InputStream in = en.getValue().open()) {
                JsonElement root = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8));
                if (!root.isJsonObject()) continue;
                parseEntry(root.getAsJsonObject());
            } catch (Exception e) {
                // 数据驱动容错：坏数据不致命，但必须留痕，否则注册表空表无从排查
                LOGGER.warn("[coe-keyword] 解析关键字数据 " + en.getKey() + " 失败，跳过该条", e);
            }
        }
    }

    /** 解码单条关键字 JSON 对象并注册。 */
    private void parseEntry(JsonObject o) {
        if (!o.has("id") || !o.has("title")) return;
        String id = o.get("id").getAsString();
        Component title = readComponent(o.get("title"));
        KeywordEntry.Builder b = KeywordEntry.builder(id, title);
        if (o.has("key")) b.key(stripKey(o.get("key")));
        if (o.has("keys") && o.get("keys").isJsonArray()) {
            for (JsonElement k : o.getAsJsonArray("keys")) b.key(stripKey(k));
        }
        if (o.has("aliases") && o.get("aliases").isJsonArray()) {
            for (JsonElement a : o.getAsJsonArray("aliases")) b.alias(readComponent(a));
        }
        if (o.has("description")) {
            // description = 单个翻译键（如 "@<ns>:keyword.ailment.desc"）；运行时取本地化散文后逐行自动递归匹配
            JsonElement d = o.get("description");
            if (d.isJsonPrimitive()) {
                String s = d.getAsString();
                if (s.startsWith("@")) s = s.substring(1);
                b.description(s);
            }
        }
        register(b.build());
    }

    private static String stripKey(JsonElement e) {
        String s = e.getAsString();
        return s.startsWith("@") ? s.substring(1) : s;
    }

    private static Component readComponent(JsonElement e) {
        if (e == null) return Component.empty();
        String s = e.getAsString();
        if (s.startsWith("@")) return Component.translatable(s.substring(1));
        return Component.literal(s);
    }

    // ============================ 匹配 ============================

    /** 一处命中：行内 [start,end) 字符区间 + 命中的关键字条目。 */
    public static class Match {
        public final int start, end;
        public final KeywordEntry entry;
        Match(int s, int e, KeywordEntry en) { start = s; end = e; entry = en; }
    }

    /**
     * 在一行文本里找出全部非重叠的命中，最长优先、同长按出现序。
     * 返回的区间是<b>字符</b>区间（小写化不改变长度，故与原文坐标一致）。
     */
    public List<Match> find(String line) {
        if (line == null || line.isEmpty()) return Collections.emptyList();
        String low = line.toLowerCase(Locale.ROOT);
        List<Cand> cands = new ArrayList<>();
        for (KeywordEntry e : all) {
            for (String alias : e.aliasStrings()) {
                String a = alias.toLowerCase(Locale.ROOT);
                if (a.isEmpty()) continue;
                int idx = 0;
                while ((idx = low.indexOf(a, idx)) >= 0) {
                    int end = idx + a.length();
                    if (isBoundary(low, idx, end)) cands.add(new Cand(idx, end, a.length(), e));
                    idx = end;
                }
            }
        }
        cands.sort((x, y) -> y.len != x.len ? y.len - x.len : x.start - y.start);
        List<Match> out = new ArrayList<>();
        // 若用单调 lastEnd
        // （例："Ignite deals fire damage." 会吞掉 ignite；"冰冻是一种元素异常…" 会吞掉 冰冻）。
        // 占用表保留「最长优先」语义：长候选先占位，与之重叠的短候选落选，不重叠的照常收录。
        boolean[] occupied = new boolean[low.length()];
        for (Cand c : cands) {
            boolean clash = false;
            for (int i = c.start; i < c.end; i++) {
                if (occupied[i]) { clash = true; break; }
            }
            if (clash) continue;
            for (int i = c.start; i < c.end; i++) occupied[i] = true;
            out.add(new Match(c.start, c.end, c.entry));
        }
        out.sort(Comparator.comparingInt(m -> m.start));
        return out;
    }

    /**
     * 词边界：命中串前后不能是「词内字符」，避免把 {@code ail} 命中 {@code frail}。
     *
     * <p>CJK 表意文字虽被 {@link Character#isLetterOrDigit} 判为字母，但中文里<b>每个字独立成词</b>、
     * 词间无空格，若沿用 ASCII 的词边界规则，「造成点燃伤害」中的「点燃」两侧都是汉字 → 永远判不到边界 →
     * 中文 tooltip 几乎命中不到关键字。故 CJK 字符一律视为合法边界；其余字符保持原规则。
     */
    private static boolean isBoundary(String s, int start, int end) {
        boolean beforeOk = start == 0 || !isWordChar(s.charAt(start - 1));
        boolean afterOk  = end >= s.length() || !isWordChar(s.charAt(end));
        return beforeOk && afterOk;
    }

    /** 词内字符（其相邻会破坏词边界）：字母/数字算词内；CJK 表意文字独立成词，不算词内。 */
    private static boolean isWordChar(char c) {
        if (isCjkIdeograph(c)) return false;
        return Character.isLetterOrDigit(c);
    }

    /** CJK 表意文字（基本区 + 扩展 A + 兼容区 + 部首补充）。 */
    private static boolean isCjkIdeograph(char c) {
        return (c >= 0x4E00 && c <= 0x9FFF)     // CJK 统一表意文字
            || (c >= 0x3400 && c <= 0x4DBF)     // 扩展 A
            || (c >= 0xF900 && c <= 0xFAFF)     // 兼容表意文字
            || (c >= 0x2E80 && c <= 0x2EFF);    // CJK 部首补充
    }

    private static class Cand {
        final int start, end, len;
        final KeywordEntry entry;
        Cand(int s, int e, int l, KeywordEntry en) { start = s; end = e; len = l; entry = en; }
    }

    /**
     * 把一行 tooltip 解析成带关键字跨度的结构，供渲染层使用。
     * 直接对展示文本跑 {@link #find}（大小写不敏感 + 词边界 + CJK 感知）即可，
     * 描述不再内嵌 {@code $[id]}，故无需占位符展开步骤。
     */
    public ParsedLine parse(Component line) {
        String text = line.getString();
        List<Match> matches = find(text);
        List<KeywordSpan> spans = new ArrayList<>();
        for (Match m : matches) spans.add(new KeywordSpan(m.entry, m.start, m.end));
        // 翻译键精确匹配维度：整行若是某个翻译键，则整行作为该关键字的命中
        // 注意：TranslatableContents 实现的是 ComponentContents 而非 Component，必须经 getContents() 取
        // 直接对 Component 做 instanceof 恒为 false。
        // 去重：仅当 find() 未为该 entry 生成子串 span 时才补整行 span，避免同一关键字自重叠。
        // 若解析文本本身已含该关键字 token（关键字标题行最常见，如 Component.translatable("<ns>:keyword.ignite")
        // 的解析文本里就含 find() 能匹配的词），find() 的子串 span 已覆盖命中区，整行 span 会与之完全重叠
        // → 渲染层对同区域双重高亮、且点击/悬停区被错误扩到整行；此时跳过。
        // 若翻译键行文本里嵌的是「另一个」关键字 token，find() 命中的是别的 entry，整行 span 仍保留
        // （同一条 tooltip 行同时是匹配的翻译键 + 内含另一关键字，双关键字场景）。
        if (line.getContents() instanceof TranslatableContents tc) {
            KeywordEntry e = findByKey(tc.getKey());
            if (e != null && matches.stream().noneMatch(m -> m.entry == e)) spans.add(new KeywordSpan(e, 0, text.length()));
        }
        // 绘制组件：沿用原组件（保留行内配色）
        Component display = line;
        return new ParsedLine(display, text, spans, Draw.width(text));
    }

    /**
     * 把一个关键字的<b>描述翻译键</b>编译成渲染用 {@link ParsedLine} 列表。
     *
     * <p>取该键的<b>本地化散文</b>（{@code Component.translatable(descKey).getString()}，
     * 随游戏语言切换；散文内可含 {@code \n} 多行），按行拆分后逐行跑 {@link #find} 自动匹配。
     * 散文里出现的其它关键字标题/别名会被<b>自动递归渲染</b>为可点关键字，无需任何人工 {@code $[id]} 占位符。
     * 为避免自递归高亮，命中若是条目自身（自身标题/别名）则跳过。
     */
    public List<ParsedLine> compileDescription(KeywordEntry e) {
        List<ParsedLine> out = new ArrayList<>();
        if (e.descKey == null || e.descKey.isEmpty()) return out;
        String raw = Component.translatable(e.descKey).getString();
        for (String line : raw.split("\n", -1)) {
            List<KeywordSpan> spans = new ArrayList<>();
            for (Match m : find(line)) {
                if (m.entry == e) continue; // 跳过自身标题/别名，避免自递归高亮
                spans.add(new KeywordSpan(m.entry, m.start, m.end));
            }
            spans.sort(Comparator.comparingInt(s -> s.charStart));
            out.add(new ParsedLine(Component.literal(line), line, spans, Draw.width(line)));
        }
        return out;
    }

    /** 整组行里是否存在任意关键字（决定走自定义渲染还是回退原生 tooltip）。 */
    public boolean hasAnyKeyword(List<Component> lines) {
        if (lines == null) return false;
        for (Component c : lines) {
            if (c == null) continue;
            String text = c.getString();
            if (!find(text).isEmpty()) return true;
            if (c.getContents() instanceof TranslatableContents tc && findByKey(tc.getKey()) != null) return true;
        }
        return false;
    }
}
