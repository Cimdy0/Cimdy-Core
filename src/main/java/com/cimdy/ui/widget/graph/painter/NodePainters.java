package com.cimdy.ui.widget.graph.painter;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** 图画笔门面：lib 只提供无业务假设的 point/line 画笔，业务画笔由消费端注册。 */
public final class NodePainters {

    private static final Map<String, NodePainter<?>> CUSTOM = new ConcurrentHashMap<>();

    private NodePainters() {}

    public static <T> NodePainter<T> dot() { return new DotNodePainter<>(); }

    public static <T> EdgePainterI<T> line() { return new LineEdgePainter<>(); }

    /** 消费端按 id 注册业务画笔，lib 不认识任何业务载荷类型。 */
    public static <T> void register(String id, NodePainter<T> painter) {
        if (id != null && painter != null) CUSTOM.put(id, painter);
    }

    /** 取回消费端注册的业务画笔；未注册返回 null。 */
    @SuppressWarnings("unchecked")
    public static <T> NodePainter<T> custom(String id) { return (NodePainter<T>) CUSTOM.get(id); }
}
