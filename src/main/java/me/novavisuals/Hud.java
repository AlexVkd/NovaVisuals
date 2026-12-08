package me.novavisuals;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.client.render.Camera;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix3x2fStack;

import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class Hud {
    private static final int PANEL = 0x14121C;
    private static final Map<Module, Float> listAnim = new HashMap<>();
    private static float targetAnim, healthAnim = 1, lagAnim = 1, comboPop, crosshairSpread;
    private static LivingEntity lastTarget;
    private static int lastCombo;
    private static long lastFrame = System.nanoTime();

    public static void render(DrawContext ctx, float tickDelta) {
        long now = System.nanoTime();
        float dt = Math.min(0.05f, (now - lastFrame) / 1_000_000_000f);
        lastFrame = now;
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || mc.world == null || mc.options.hudHidden) return;
        Effects.trackClicks(mc.options.attackKey.isPressed(), mc.options.useKey.isPressed());
        TextRenderer font = mc.textRenderer;
        int w = ctx.getScaledWindowWidth(), h = ctx.getScaledWindowHeight();

        WorldFx.render(ctx, mc, w, h, tickDelta, dt);
        if (Modules.MARKERS.enabled) markers(ctx, mc, w, h);
        // под меню остальной HUD не нужен
        if (mc.currentScreen instanceof ClickGui) return;

        int leftY = 5;
        if (Modules.WATERMARK.enabled) {
            String text = "Nova Visuals";
            if (Modules.WATERMARK.flag("time")) {
                LocalTime t = LocalTime.now();
                text += String.format("  %02d:%02d", t.getHour(), t.getMinute());
            }
            pill(ctx, 5, leftY, font.getWidth(text) + 14, 17, Modules.WATERMARK.rgb());
            Draw.text(ctx, font, text, 13, leftY + 5, 0xFFFFFF, 1);
            leftY += 22;
        }
        if (Modules.INFO.enabled) {
            Module m = Modules.INFO;
            List<String> parts = new ArrayList<>();
            parts.add("XYZ " + (int) Math.floor(mc.player.getX()) + " " + (int) Math.floor(mc.player.getY())
                    + " " + (int) Math.floor(mc.player.getZ()));
            if (m.flag("fps")) parts.add(mc.getCurrentFps() + " FPS");
            if (m.flag("ping")) {
                PlayerListEntry me = mc.getNetworkHandler() == null ? null
                        : mc.getNetworkHandler().getPlayerListEntry(mc.player.getUuid());
                parts.add((me == null ? 0 : me.getLatency()) + " ms");
            }
            if (m.flag("speed")) {
                double vx = mc.player.getVelocity().x, vz = mc.player.getVelocity().z;
                parts.add(String.format("%.1f %s", Math.sqrt(vx * vx + vz * vz) * 20, Lang.t("б/с", "b/s")));
            }
            if (m.flag("facing")) {
                String[] ru = {"Юг", "Запад", "Север", "Восток"}, en = {"South", "West", "North", "East"};
                int dir = Math.floorMod(Math.round(mc.player.getYaw() / 90f), 4);
                parts.add(Lang.t(ru[dir], en[dir]));
            }
            String text = String.join("  |  ", parts);
            pill(ctx, 5, leftY, font.getWidth(text) + 14, 17, Config.rgb());
            Draw.text(ctx, font, text, 13, leftY + 5, 0xDDDAE8, 1);
            leftY += 22;
        }
        if (Modules.KEYSTROKES.enabled) {
            int rgb = Modules.KEYSTROKES.rgb();
            key(ctx, font, "W", 29, leftY, 22, mc.options.forwardKey.isPressed(), rgb, "w", dt);
            key(ctx, font, "A", 5, leftY + 24, 22, mc.options.leftKey.isPressed(), rgb, "a", dt);
            key(ctx, font, "S", 29, leftY + 24, 22, mc.options.backKey.isPressed(), rgb, "s", dt);
            key(ctx, font, "D", 53, leftY + 24, 22, mc.options.rightKey.isPressed(), rgb, "d", dt);
            boolean cps = Modules.KEYSTROKES.flag("cps");
            key(ctx, font, cps ? "L " + Effects.cps(true) : "LMB", 5, leftY + 48, 34,
                    mc.options.attackKey.isPressed(), rgb, "l", dt);
            key(ctx, font, cps ? "R " + Effects.cps(false) : "RMB", 41, leftY + 48, 34,
                    mc.options.useKey.isPressed(), rgb, "r", dt);
            leftY += 74;
        }
        if (Modules.POTIONS.enabled) potions(ctx, mc, font, leftY);
        moduleList(ctx, font, w, dt);
        if (Modules.ARMOR.enabled) armor(ctx, mc, font, w, h);
        targetHud(ctx, font, w, h, dt);
        crosshair(ctx, mc, w / 2, h / 2, dt);
        hitmarker(ctx, w / 2, h / 2);
        combo(ctx, font, w, h, dt);
        Notify.render(ctx, font, w, h, dt);
    }

    private static void pill(DrawContext ctx, int x, int y, int width, int height, int rgb) {
        Draw.glow(ctx, x, y, width, height, 6, rgb, 0.55f);
        Draw.round(ctx, x, y, width, height, 6, Draw.argb(0.82f, PANEL));
        Draw.round(ctx, x + 3, y + 4, 2, height - 8, 1, Draw.argb(1, rgb));
    }

    private static final Map<String, Float> keyAnim = new HashMap<>();

    private static void key(DrawContext ctx, TextRenderer font, String label, int x, int y, int width,
                            boolean down, int rgb, String id, float dt) {
        float t = Anim.approach(keyAnim.getOrDefault(id, 0f), down ? 1 : 0, dt, 22);
        keyAnim.put(id, t);
        if (t > 0.05f) Draw.glow(ctx, x, y, width, 22, 5, rgb, t);
        Draw.round(ctx, x, y, width, 22, 5, Draw.argb(0.78f + 0.15f * t, Draw.mix(PANEL, rgb, t * 0.85f)));
        Draw.textCentered(ctx, font, label, x + width / 2, y + 7, 0xFFFFFF, 1);
    }

    private static void potions(DrawContext ctx, MinecraftClient mc, TextRenderer font, int y) {
        for (StatusEffectInstance effect : mc.player.getStatusEffects()) {
            String name = effect.getEffectType().value().getName().getString();
            if (effect.getAmplifier() > 0) name += " " + (effect.getAmplifier() + 1);
            int seconds = effect.getDuration() / 20;
            String time = effect.isInfinite() ? "∞" : String.format("%d:%02d", seconds / 60, seconds % 60);
            int width = font.getWidth(name) + font.getWidth(time) + 24;
            pill(ctx, 5, y, width, 15, Modules.POTIONS.rgb());
            Draw.text(ctx, font, name, 13, y + 4, 0xFFFFFF, 1);
            Draw.textRight(ctx, font, time, width, y + 4, 0xAAA6BC, 1);
            y += 18;
        }
    }

    private static void moduleList(DrawContext ctx, TextRenderer font, int w, float dt) {
        List<Module> shown = new ArrayList<>();
        for (Module m : Modules.ALL) {
            if (m.type != Module.Type.TOGGLE || m.category == Modules.HUD) continue;
            boolean on = m.enabled && Modules.MODULE_LIST.enabled;
            float t = Anim.approach(listAnim.getOrDefault(m, 0f), on ? 1 : 0, dt, 12);
            listAnim.put(m, t);
            if (t > 0.01f) shown.add(m);
        }
        shown.sort(Comparator.comparingInt((Module m) -> font.getWidth(m.name())).reversed());
        float y = 5;
        int i = 0;
        for (Module m : shown) {
            float t = listAnim.get(m);
            int tw = font.getWidth(m.name());
            int x = w - Math.round((tw + 14) * Anim.easeOut(t));
            int base = Modules.MODULE_LIST.rgb();
            float wave = 0.5f + 0.5f * (float) Math.sin(System.currentTimeMillis() / 350.0 - i * 0.55);
            int rgb = Draw.mix(base, 0xFFFFFF, wave * 0.55f);
            int iy = Math.round(y);
            Draw.round(ctx, x, iy, tw + 10, 12, 3, Draw.argb(0.8f * t, PANEL));
            Draw.round(ctx, x + tw + 11, iy, 2, 12, 1, Draw.argb(t, rgb));
            Draw.text(ctx, font, m.name(), x + 5, iy + 2, rgb, t);
            y += 13 * t;
            i++;
        }
    }

    private static void armor(DrawContext ctx, MinecraftClient mc, TextRenderer font, int w, int h) {
        int x = w / 2 + 96;
        for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST,
                EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            ItemStack stack = mc.player.getEquippedStack(slot);
            if (stack.isEmpty()) continue;
            Draw.round(ctx, x - 1, h - 21, 18, 18, 4, Draw.argb(0.7f, PANEL));
            ctx.drawItem(stack, x, h - 20);
            ctx.drawStackOverlay(font, stack, x, h - 20);
            x += 20;
        }
    }

    private static void targetHud(DrawContext ctx, TextRenderer font, int w, int h, float dt) {
        Module m = Modules.TARGET_HUD;
        LivingEntity target = Effects.target;
        if (target != null && target != lastTarget) {
            lastTarget = target;
            healthAnim = lagAnim = Anim.clamp(target.getHealth() / target.getMaxHealth());
        }
        targetAnim = Anim.approach(targetAnim, m.enabled && target != null ? 1 : 0, dt, 11);
        if (targetAnim <= 0.02f || lastTarget == null) return;

        float health = Anim.clamp(lastTarget.getHealth() / lastTarget.getMaxHealth());
        healthAnim = Anim.approach(healthAnim, health, dt, 14);
        // «призрачная» полоска догоняет медленнее и показывает нанесённый урон
        lagAnim = Math.max(healthAnim, Anim.approach(lagAnim, health, dt, 3));

        int x = w / 2 + Math.round(m.num("x")), y = h / 2 + Math.round(m.num("y"));
        int rgb = m.rgb();
        float a = targetAnim;
        Matrix3x2fStack matrices = ctx.getMatrices();
        matrices.pushMatrix();
        float scale = 0.7f + 0.3f * Anim.easeOutBack(targetAnim);
        matrices.translate(x + 65, y + 21);
        matrices.scale(scale, scale);
        matrices.translate(-x - 65, -y - 21);
        Draw.glow(ctx, x, y, 130, 42, 8, rgb, a * 0.8f);
        Draw.round(ctx, x, y, 130, 42, 8, Draw.argb(0.88f * a, PANEL));
        Draw.text(ctx, font, Draw.fit(font, lastTarget.getName().getString(), 114), x + 8, y + 7, 0xFFFFFF, a);
        Draw.text(ctx, font, String.format("%.1f HP", lastTarget.getHealth()), x + 8, y + 19, 0xB5B1C6, a);
        Draw.round(ctx, x + 8, y + 31, 114, 5, 2, Draw.argb(a, 0x2E2A3D));
        Draw.round(ctx, x + 8, y + 31, Math.round(114 * lagAnim), 5, 2, Draw.argb(a * 0.6f, 0xFFFFFF));
        Draw.round(ctx, x + 8, y + 31, Math.round(114 * healthAnim), 5, 2, Draw.argb(a, rgb));
        matrices.popMatrix();
    }

    private static void crosshair(DrawContext ctx, MinecraftClient mc, int cx, int cy, float dt) {
        Module m = Modules.CROSSHAIR;
        if (!m.enabled || !mc.options.getPerspective().isFirstPerson() || mc.currentScreen != null) return;
        int color = Draw.argb(1, m.rgb());
        int size = Math.round(m.num("size"));
        double moving = Math.abs(mc.player.getVelocity().x) + Math.abs(mc.player.getVelocity().z);
        crosshairSpread = Anim.approach(crosshairSpread, moving > 0.05 ? 3 : 0, dt, 10);
        float gap = m.num("gap") + crosshairSpread;
        double spin = m.flag("spin") ? System.currentTimeMillis() / 600.0 : 0;
        switch (m.pick("style")) {
            case 1 -> Draw.round(ctx, cx - size / 2, cy - size / 2, Math.max(2, size), Math.max(2, size), size / 2, color);
            case 2 -> {
                for (int i = 0; i < 24; i++) {
                    if (m.flag("spin") && i % 6 == 0) continue;
                    double a = spin + Math.PI * 2 * i / 24, b = spin + Math.PI * 2 * (i + 1) / 24;
                    float r = size + gap / 2;
                    Draw.line(ctx, (float) (cx + Math.cos(a) * r), (float) (cy + Math.sin(a) * r),
                            (float) (cx + Math.cos(b) * r), (float) (cy + Math.sin(b) * r), 1, color);
                }
            }
            default -> {
                for (int i = 0; i < 4; i++) {
                    double a = spin + Math.PI / 2 * i;
                    float dx = (float) Math.cos(a), dy = (float) Math.sin(a);
                    Draw.line(ctx, cx + dx * gap, cy + dy * gap, cx + dx * (gap + size), cy + dy * (gap + size), 1, color);
                }
            }
        }
    }

    private static void hitmarker(DrawContext ctx, int cx, int cy) {
        Module m = Modules.HITMARKER;
        float t = (System.currentTimeMillis() - Effects.hitTime) / 300f;
        if (!m.enabled || t >= 1) return;
        float inner = 4 + 5 * Anim.easeOut(t), outer = inner + m.num("size") * (Effects.hitCrit ? 1.5f : 1);
        int color = Draw.argb(1 - t, m.rgb());
        for (int i = 0; i < 4; i++) {
            double a = Math.PI / 4 + Math.PI / 2 * i;
            Draw.line(ctx, (float) (cx + Math.cos(a) * inner), (float) (cy + Math.sin(a) * inner),
                    (float) (cx + Math.cos(a) * outer), (float) (cy + Math.sin(a) * outer), 1.2f, color);
        }
    }

    private static void combo(DrawContext ctx, TextRenderer font, int w, int h, float dt) {
        if (Effects.combo > lastCombo) comboPop = 1;
        lastCombo = Effects.combo;
        comboPop = Anim.approach(comboPop, 0, dt, 8);
        if (!Modules.COMBO.enabled || Effects.combo < 2) return;
        Matrix3x2fStack matrices = ctx.getMatrices();
        matrices.pushMatrix();
        matrices.translate(w / 2f, h / 2f - 34);
        float scale = 1.2f + 0.6f * comboPop;
        matrices.scale(scale, scale);
        Draw.textCentered(ctx, font, "x" + Effects.combo, 0, -4, Modules.COMBO.rgb(), 1);
        matrices.popMatrix();
    }

    private static void markers(DrawContext ctx, MinecraftClient mc, int w, int h) {
        Camera camera = mc.gameRenderer.getCamera();
        Vec3d eye = camera.getCameraPos();
        String dim = mc.world.getRegistryKey().getValue().toString();
        long now = System.currentTimeMillis();
        float size = Modules.MARKERS.num("scale");
        for (Team.Marker m : Team.markers.values()) {
            if (!m.dim().equals(dim)) continue;
            double dx = m.x() + 0.5 - eye.x, dy = m.y() + 0.5 - eye.y, dz = m.z() + 0.5 - eye.z;
            double[] s = Projection.project(dx, dy, dz, camera.getYaw(), camera.getPitch(), NovaClient.lastFov, w, h);
            int x = (int) Math.max(30, Math.min(w - 30, s[0]));
            int y = (int) Math.max(24, Math.min(h - 45, s[1]));
            // точка за спиной: прижимаем к боковому краю
            if (s[2] == 0) x = s[0] >= w / 2.0 ? w - 30 : 30;
            int rgb = m.danger() ? 0xFF4040 : Modules.MARKERS.rgb();
            float pop = Anim.easeOutBack((now - m.created()) / 400f);
            float pulse = (now % 1200) / 1200f;

            Matrix3x2fStack matrices = ctx.getMatrices();
            matrices.pushMatrix();
            matrices.translate(x, y);
            matrices.scale(size * pop, size * pop);
            // расходящийся импульс
            float r = 5 + 9 * pulse;
            for (int i = 0; i < 20; i++) {
                double a = Math.PI * 2 * i / 20, b = Math.PI * 2 * (i + 1) / 20;
                Draw.line(ctx, (float) Math.cos(a) * r, (float) Math.sin(a) * r, (float) Math.cos(b) * r,
                        (float) Math.sin(b) * r, 0.8f, Draw.argb(1 - pulse, rgb));
            }
            Draw.glow(ctx, -3, -3, 6, 6, 3, rgb, 2);
            Draw.round(ctx, -4, -4, 8, 8, 4, Draw.argb(1, rgb));
            Draw.round(ctx, -2, -2, 4, 4, 2, Draw.argb(1, 0xFFFFFF));
            String label = (m.danger() ? "! " : "") + m.owner() + "  "
                    + (int) Math.sqrt(dx * dx + dy * dy + dz * dz) + Lang.t("м", "m");
            int tw = mc.textRenderer.getWidth(label);
            Draw.round(ctx, -tw / 2 - 4, 10, tw + 8, 13, 4, Draw.argb(0.8f, PANEL));
            Draw.textCentered(ctx, mc.textRenderer, label, 0, 13, rgb, 1);
            matrices.popMatrix();
        }
    }
}
