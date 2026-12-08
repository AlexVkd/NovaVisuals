package me.novavisuals;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;

/** Коды: >= 0 клавиатура, <= -100 кнопки мыши (-100 - номер), -1 не назначено. */
public final class Keys {
    public static final int NONE = -1;

    public static int mouse(int button) {
        return -100 - button;
    }

    public static boolean isDown(MinecraftClient mc, int code) {
        if (code == NONE) return false;
        if (code <= -100) return GLFW.glfwGetMouseButton(mc.getWindow().getHandle(), -100 - code) == GLFW.GLFW_PRESS;
        return InputUtil.isKeyPressed(mc.getWindow(), code);
    }

    public static String name(int code) {
        if (code == NONE) return "";
        if (code <= -100) return "MOUSE" + (-100 - code + 1);
        if (code >= 'A' && code <= 'Z' || code >= '0' && code <= '9') return String.valueOf((char) code);
        if (code >= GLFW.GLFW_KEY_F1 && code <= GLFW.GLFW_KEY_F25) return "F" + (code - GLFW.GLFW_KEY_F1 + 1);
        return switch (code) {
            case GLFW.GLFW_KEY_RIGHT_SHIFT -> "RSHIFT";
            case GLFW.GLFW_KEY_LEFT_SHIFT -> "LSHIFT";
            case GLFW.GLFW_KEY_RIGHT_CONTROL -> "RCTRL";
            case GLFW.GLFW_KEY_LEFT_CONTROL -> "LCTRL";
            case GLFW.GLFW_KEY_LEFT_ALT -> "LALT";
            case GLFW.GLFW_KEY_RIGHT_ALT -> "RALT";
            case GLFW.GLFW_KEY_SPACE -> "SPACE";
            case GLFW.GLFW_KEY_TAB -> "TAB";
            default -> "KEY" + code;
        };
    }
}
