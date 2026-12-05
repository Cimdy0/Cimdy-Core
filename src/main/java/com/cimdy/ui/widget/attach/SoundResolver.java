package com.cimdy.ui.widget.attach;

import net.minecraft.core.Holder;
import net.minecraft.sounds.SoundEvent;

/** 音效解析端口：消费端把 sounds.json 键映射到自己的 SoundEvent；默认回退原版声。 */
public final class SoundResolver {
    @FunctionalInterface
    public interface Delegate {
        Holder<SoundEvent> resolve(String id, Holder<SoundEvent> fallback);
    }

    private static Delegate delegate = (id, fallback) -> fallback;

    public static void setDelegate(Delegate d) { delegate = d != null ? d : (id, fallback) -> fallback; }

    public static Holder<SoundEvent> resolve(String id, Holder<SoundEvent> fallback) {
        return delegate.resolve(id, fallback);
    }
}
