package com.cimdy.ui.widget.render;

import java.nio.file.Path;

/** 配置目录端口：由消费端提供 config/ 基目录；默认取当前工作目录下的 config。 */
public final class ConfigDirProvider {
    @FunctionalInterface
    public interface Delegate {
        Path configDir();
    }

    private static Delegate delegate = () -> Path.of("config");

    private ConfigDirProvider() {}

    /** 消费端注入自己的 config 目录（例如 FMLPaths.CONFIGDIR.get()）。 */
    public static void setDelegate(Delegate d) { delegate = d != null ? d : () -> Path.of("config"); }

    public static Path configDir() { return delegate.configDir(); }
}
