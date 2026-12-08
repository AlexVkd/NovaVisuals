package me.novavisuals;

import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

public final class Notify {
    private static final class Note {
        final String text;
        final int rgb;
        final long start = System.currentTimeMillis();
        float y = -1;

        Note(String text, int rgb) {
            this.text = text;
            this.rgb = rgb;
        }
    }

    private static final List<Note> notes = new ArrayList<>();

    public static void push(String text, int rgb) {
        if (!Modules.NOTIFY.enabled) return;
        notes.add(new Note(text, rgb));
        if (notes.size() > 5) notes.remove(0);
    }

    public static void clear() {
        notes.clear();
    }

    static void render(DrawContext ctx, TextRenderer font, int w, int h, float dt) {
        float life = Modules.NOTIFY.num("time");
        Iterator<Note> it = notes.iterator();
        while (it.hasNext()) {
            if ((System.currentTimeMillis() - it.next().start) / 1000f > life + 0.3f) it.remove();
        }
        for (int i = 0; i < notes.size(); i++) {
            Note n = notes.get(notes.size() - 1 - i);
            float age = (System.currentTimeMillis() - n.start) / 1000f;
            float show = Anim.easeOut(age / 0.25f) * (1 - Anim.clamp((age - life) / 0.3f));
            float targetY = h - 50 - i * 24;
            n.y = n.y < 0 ? targetY : Anim.approach(n.y, targetY, dt, 14);
            int width = font.getWidth(n.text) + 18;
            int x = w - Math.round((width + 6) * show);
            int y = Math.round(n.y);
            Draw.glow(ctx, x, y, width, 19, 5, n.rgb, show * 0.7f);
            Draw.round(ctx, x, y, width, 19, 5, Draw.argb(0.85f * show, 0x14121C));
            Draw.round(ctx, x + 4, y + 4, 2, 11, 1, Draw.argb(show, n.rgb));
            Draw.text(ctx, font, n.text, x + 11, y + 6, 0xFFFFFF, show);
            int bar = Math.round((width - 12) * (1 - Anim.clamp(age / life)));
            if (bar > 0) ctx.fill(x + 6, y + 17, x + 6 + bar, y + 18, Draw.argb(show * 0.8f, n.rgb));
        }
    }
}
