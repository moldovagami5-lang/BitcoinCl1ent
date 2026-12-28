package com.example.spcheat;

import org.lwjgl.glfw.GLFW;

public enum Module {
    FLY("Fly", GLFW.GLFW_KEY_G),
    SPEED("Speed", GLFW.GLFW_KEY_V),
    NOFALL("NoFall", GLFW.GLFW_KEY_N),
    FULLBRIGHT("Fullbright", GLFW.GLFW_KEY_B),
    MOB_ESP("Mob ESP", GLFW.GLFW_KEY_J),
    AUTO_TOOL("AutoTool", GLFW.GLFW_KEY_K);

    public final String label;
    public int key;
    public volatile boolean enabled; // read by the integrated server thread
    boolean wasDown;

    Module(String label, int key) {
        this.label = label;
        this.key = key;
    }

    public String text() {
        return label + ": " + (enabled ? "ON" : "OFF");
    }
}
