package me.novavisuals;

import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import org.joml.Matrix3x2fStack;

/** Закруглённые прямоугольники, свечение, линии — поверх обычного DrawContext. */
public final class Draw {
    public static int argb(float alpha, int rgb) {
        return (Math.round(Anim.clamp(alpha) * 255) << 24) | (rgb & 0xFFFFFF);
    }

    public static int mix(int a, int b, float t) {
        t = Anim.clamp(t);
        int r = Math.round((a >> 16 & 255) + ((b >> 16 & 255) - (a >> 16 & 255)) * t);
        int g = Math.round((a >> 8 & 255) + ((b >> 8 & 255) - (a >> 8 & 255)) * t);
        int bl = Math.round((a & 255) + ((b & 255) - (a & 255)) * t);
        return r << 16 | g << 8 | bl;
    }

    public static int hsv(float h, float s, float v) {
        float x = (h - (float) Math.floor(h)) * 6;
        int i = (int) x;
        float f = x - i, p = v * (1 - s), q = v * (1 - s * f), t = v * (1 - s * (1 - f));
        float r, g, b;
        switch (i) {
            case 0 -> { r = v; g = t; b = p; }
            case 1 -> { r = q; g = v; b = p; }
            case 2 -> { r = p; g = v; b = t; }
            case 3 -> { r = p; g = q; b = v; }
            case 4 -> { r = t; g = p; b = v; }
            default -> { r = v; g = p; b = q; }
        }
        return Math.round(r * 255) << 16 | Math.round(g * 255) << 8 | Math.round(b * 255);
    }

    private static void span(DrawContext ctx, int x1, int y1, int x2, int y2, int color) {
        if (x2 > x1 && y2 > y1 && (color >>> 24) > 3) ctx.fill(x1, y1, x2, y2, color);
    }

    /** Прямоугольник со сглаженными углами. */
    public static void round(DrawContext ctx, int x, int y, int w, int h, int radius, int color) {
        if (w <= 0 || h <= 0) return;
        int r = Math.max(0, Math.min(radius, Math.min(w, h) / 2));
        span(ctx, x, y + r, x + w, y + h - r, color);
        int alpha = color >>> 24;
        for (int i = 0; i < r; i++) {
            double dy = r - i - 0.5;
            double inset = r - Math.sqrt(r * r - dy * dy);
            int whole = (int) Math.ceil(inset);
            int edge = argb((float) (alpha / 255.0 * (whole - inset)), color);
            for (int row : new int[]{y + i, y + h - 1 - i}) {
                span(ctx, x + whole, row, x + w - whole, row + 1, color);
                if (whole > 0) {
                    span(ctx, x + whole - 1, row, x + whole, row + 1, edge);
                    span(ctx, x + w - whole, row, x + w - whole + 1, row + 1, edge);
                }
            }
        }
    }

    /** Мягкое свечение вокруг прямоугольника. */
    public static void glow(DrawContext ctx, int x, int y, int w, int h, int radius, int rgb, float strength) {
        for (int i = 6; i >= 1; i--) {
            round(ctx, x - i, y - i, w + i * 2, h + i * 2, radius + i, argb(strength * 0.045f * (7 - i) / 3f, rgb));
        }
    }

    /** Горизонтальный градиент. */
    public static void gradient(DrawContext ctx, int x, int y, int w, int h, int left, int right, float alpha) {
        for (int i = 0; i < w; i += 2) {
            span(ctx, x + i, y, x + Math.min(w, i + 2), y + h, argb(alpha, mix(left, right, i / (float) w)));
        }
    }

    public static void line(DrawContext ctx, float x1, float y1, float x2, float y2, float width, int color) {
        float dx = x2 - x1, dy = y2 - y1;
        float length = (float) Math.sqrt(dx * dx + dy * dy);
        if (length < 0.05f || length > 4000 || (color >>> 24) <= 3) return;
        Matrix3x2fStack m = ctx.getMatrices();
        m.pushMatrix();
        m.translate(x1, y1);
        m.rotate((float) Math.atan2(dy, dx));
        // рисуем в 4 раза крупнее и уменьшаем, чтобы линия была тоньше пикселя интерфейса
        m.scale(0.25f, 0.25f);
        int half = Math.max(1, Math.round(width * 2));
        ctx.fill(0, -half, Math.round(length * 4) + 1, half, color);
        m.popMatrix();
    }

    public static void text(DrawContext ctx, TextRenderer font, String s, int x, int y, int rgb, float alpha) {
        // игра считает почти нулевую прозрачность непрозрачной, поэтому такой текст не рисуем
        if (alpha > 0.03f) ctx.drawTextWithShadow(font, s, x, y, argb(alpha, rgb));
    }

    public static void textRight(DrawContext ctx, TextRenderer font, String s, int right, int y, int rgb, float alpha) {
        text(ctx, font, s, right - font.getWidth(s), y, rgb, alpha);
    }

    public static void textCentered(DrawContext ctx, TextRenderer font, String s, int cx, int y, int rgb, float alpha) {
        text(ctx, font, s, cx - font.getWidth(s) / 2, y, rgb, alpha);
    }

    public static String fit(TextRenderer font, String s, int width) {
        if (font.getWidth(s) <= width) return s;
        while (s.length() > 1 && font.getWidth(s + "...") > width) s = s.substring(0, s.length() - 1);
        return s + "...";
    }
}
