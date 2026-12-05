package com.cimdy.ui.widget.core;

import net.minecraft.client.Minecraft;
import org.lwjgl.glfw.GLFW;

/** 1.21.1 modifier-key queries (GLFW based). */
public final class Modifiers {
    private Modifiers() {}

    public static boolean shift() { return isDown(GLFW.GLFW_KEY_LEFT_SHIFT) || isDown(GLFW.GLFW_KEY_RIGHT_SHIFT); }
    public static boolean control() { return isDown(GLFW.GLFW_KEY_LEFT_CONTROL) || isDown(GLFW.GLFW_KEY_RIGHT_CONTROL); }
    public static boolean alt() { return isDown(GLFW.GLFW_KEY_LEFT_ALT) || isDown(GLFW.GLFW_KEY_RIGHT_ALT); }
    public static boolean superKey() { return isDown(GLFW.GLFW_KEY_LEFT_SUPER) || isDown(GLFW.GLFW_KEY_RIGHT_SUPER); }
    public static boolean editShortcut() { return control(); }
    public static boolean shift(int mods) { return (mods & GLFW.GLFW_MOD_SHIFT) != 0; }
    public static boolean control(int mods) { return (mods & GLFW.GLFW_MOD_CONTROL) != 0; }
    public static boolean alt(int mods) { return (mods & GLFW.GLFW_MOD_ALT) != 0; }
    public static boolean superKey(int mods) { return (mods & GLFW.GLFW_MOD_SUPER) != 0; }
    public static boolean editShortcut(int mods) { return control(mods); }
    public static boolean isSelectAll(int k, int m) { return shortcut(k, m, GLFW.GLFW_KEY_A); }
    public static boolean isCopy(int k, int m) { return shortcut(k, m, GLFW.GLFW_KEY_C); }
    public static boolean isPaste(int k, int m) { return shortcut(k, m, GLFW.GLFW_KEY_V); }
    public static boolean isCut(int k, int m) { return shortcut(k, m, GLFW.GLFW_KEY_X); }
    private static boolean shortcut(int k, int m, int t) { return k == t && editShortcut(m) && !shift(m) && !alt(m); }
    private static boolean isDown(int key) {
        Minecraft mc = Minecraft.getInstance();
        return mc != null && mc.getWindow() != null && org.lwjgl.glfw.GLFW.glfwGetKey(mc.getWindow().getWindow(), key) == GLFW.GLFW_PRESS;
    }
}
