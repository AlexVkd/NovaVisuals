package me.novavisuals;

public final class Lang {
    /** 0 — русский, 1 — английский */
    public static int current = 0;

    public static String t(String ru, String en) {
        return current == 0 ? ru : en;
    }
}
