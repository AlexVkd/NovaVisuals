package me.novavisuals;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.Camera;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/** Эффекты «в мире»: точки переводятся в координаты экрана и соединяются линиями. */
public final class WorldFx {
    private record Ring(Vec3d pos, long start, float radius, float seconds, int rgb) {}
    private record Point(Vec3d pos, long time) {}

    private static final List<Ring> rings = new ArrayList<>();
    private static final ArrayDeque<Point> trail = new ArrayDeque<>();
    private static float targetShow;
    private static LivingEntity shownTarget;

    public static void clear() {
        rings.clear();
        trail.clear();
        shownTarget = null;
        targetShow = 0;
    }

    public static void ring(Vec3d pos, float radius, float seconds, int rgb) {
        rings.add(new Ring(pos, System.currentTimeMillis(), radius, seconds, rgb));
        if (rings.size() > 24) rings.remove(0);
    }

    /** вызывается каждый тик */
    static void tick(MinecraftClient mc) {
        long now = System.currentTimeMillis();
        if (Modules.TRAILS.enabled) {
            Vec3d p = mc.player.getEntityPos();
            Point last = trail.peekLast();
            if (last == null || last.pos().squaredDistanceTo(p) > 0.004) {
                if (last != null && last.pos().squaredDistanceTo(p) > 64) trail.clear();
                trail.add(new Point(p, now));
            }
        } else {
            trail.clear();
        }
        long keep = (long) (Modules.TRAILS.num("length") * 1000);
        while (!trail.isEmpty() && now - trail.peekFirst().time() > keep) trail.removeFirst();
    }

    private static double[] screen(Camera cam, Vec3d p, int w, int h) {
        Vec3d eye = cam.getCameraPos();
        return Projection.project(p.x - eye.x, p.y - eye.y, p.z - eye.z, cam.getYaw(), cam.getPitch(),
                NovaClient.lastFov, w, h);
    }

    private static void segment(DrawContext ctx, Camera cam, Vec3d a, Vec3d b, int w, int h,
                                float width, int rgb, float alpha) {
        double[] p = screen(cam, a, w, h), q = screen(cam, b, w, h);
        if (p[2] == 0 || q[2] == 0) return;
        if (Math.max(p[0], q[0]) < 0 || Math.min(p[0], q[0]) > w || Math.max(p[1], q[1]) < 0 || Math.min(p[1], q[1]) > h) return;
        // широкая прозрачная линия под тонкой даёт свечение
        Draw.line(ctx, (float) p[0], (float) p[1], (float) q[0], (float) q[1], width * 3, Draw.argb(alpha * 0.18f, rgb));
        Draw.line(ctx, (float) p[0], (float) p[1], (float) q[0], (float) q[1], width, Draw.argb(alpha, rgb));
    }

    private static void circle(DrawContext ctx, Camera cam, Vec3d c, double radius, int w, int h,
                               float width, int rgb, float alpha) {
        int n = 36;
        Vec3d prev = c.add(radius, 0, 0);
        for (int i = 1; i <= n; i++) {
            double a = Math.PI * 2 * i / n;
            Vec3d next = c.add(Math.cos(a) * radius, 0, Math.sin(a) * radius);
            segment(ctx, cam, prev, next, w, h, width, rgb, alpha);
            prev = next;
        }
    }

    static void render(DrawContext ctx, MinecraftClient mc, int w, int h, float tickDelta, float dt) {
        Camera cam = mc.gameRenderer.getCamera();
        long now = System.currentTimeMillis();

        Iterator<Ring> it = rings.iterator();
        while (it.hasNext()) {
            Ring r = it.next();
            float t = (now - r.start()) / (r.seconds() * 1000);
            if (t >= 1) {
                it.remove();
                continue;
            }
            float grow = Anim.easeOut(t);
            circle(ctx, cam, r.pos(), r.radius() * grow, w, h, 1.4f, r.rgb(), 1 - t);
            circle(ctx, cam, r.pos(), r.radius() * grow * 0.65, w, h, 0.7f, r.rgb(), (1 - t) * 0.6f);
        }

        if (Modules.TRAILS.enabled && !trail.isEmpty() && !mc.options.getPerspective().isFirstPerson()) {
            drawTrail(ctx, cam, w, h, now);
        } else if (Modules.TRAILS.enabled && trail.size() > 4) {
            // от первого лица ближний кусок следа мешает обзору, поэтому начинаем чуть дальше
            drawTrail(ctx, cam, w, h, now - 150);
        }

        if (Modules.CHINA_HAT.enabled && !mc.options.getPerspective().isFirstPerson()) {
            Vec3d base = mc.player.getLerpedPos(tickDelta).add(0, mc.player.getHeight() + 0.02, 0);
            double radius = Modules.CHINA_HAT.num("size");
            Vec3d top = base.add(0, radius * 0.55, 0);
            int rgb = Modules.CHINA_HAT.rgb();
            circle(ctx, cam, base, radius, w, h, 1.2f, rgb, 0.95f);
            for (int i = 0; i < 24; i++) {
                double a = Math.PI * 2 * i / 24 + now / 1500.0;
                segment(ctx, cam, top, base.add(Math.cos(a) * radius, 0, Math.sin(a) * radius), w, h, 0.5f, rgb, 0.55f);
            }
        }

        LivingEntity target = Effects.target;
        // только пока цель видно: маркер не должен светиться сквозь стены
        boolean show = Modules.TARGET_MARK.enabled && target != null && mc.player.canSee(target);
        if (show) shownTarget = target;
        targetShow = Anim.approach(targetShow, show ? 1 : 0, dt, 10);
        if (target != null && !mc.player.canSee(target)) targetShow = 0;
        if (shownTarget == null || targetShow <= 0.01f || shownTarget.getEntityWorld() != mc.world
                || !mc.player.canSee(shownTarget)) return;

        Module m = Modules.TARGET_MARK;
        int rgb = m.rgb();
        double speed = m.num("speed"), size = m.num("size");
        double time = now / 1000.0 * speed;
        Vec3d pos = shownTarget.getLerpedPos(tickDelta);
        double height = shownTarget.getHeight();
        double radius = shownTarget.getWidth() * size * (1.0 + (1 - targetShow) * 0.8);

        switch (m.pick("style")) {
            case 1 -> {
                double[] c = screen(cam, pos.add(0, height / 2, 0), w, h);
                double[] t = screen(cam, pos.add(0, height / 2 + 0.5, 0), w, h);
                if (c[2] == 0) return;
                float r = (float) Math.max(8, Math.min(80, Math.abs(c[1] - t[1]) * size * (1.4 - 0.4 * targetShow)));
                double spin = time * 1.5;
                for (int i = 0; i < 4; i++) {
                    double a = spin + Math.PI / 2 * i;
                    float cx = (float) (c[0] + Math.cos(a) * r), cy = (float) (c[1] + Math.sin(a) * r);
                    for (double side : new double[]{2.4, -2.4}) {
                        Draw.line(ctx, cx, cy, (float) (cx + Math.cos(a + side) * r * 0.45),
                                (float) (cy + Math.sin(a + side) * r * 0.45), 1.5f, Draw.argb(targetShow, rgb));
                    }
                }
            }
            case 2 -> {
                for (int s = 0; s < 3; s++) {
                    Vec3d prev = null;
                    for (int i = 0; i <= 14; i++) {
                        double a = time * 4 + s * Math.PI * 2 / 3 - i * 0.17;
                        double y = height * (0.5 + 0.45 * Math.sin(time * 2 + s * 2.1 - i * 0.07));
                        Vec3d next = pos.add(Math.cos(a) * radius, y, Math.sin(a) * radius);
                        if (prev != null) {
                            float fade = 1 - i / 15f;
                            segment(ctx, cam, prev, next, w, h, 2.0f * fade, rgb, targetShow * fade);
                        }
                        prev = next;
                    }
                }
            }
            default -> {
                double phase = Math.sin(time * 2.5);
                double y = height * (0.5 + 0.5 * phase);
                circle(ctx, cam, pos.add(0, y, 0), radius, w, h, 1.5f, rgb, targetShow);
                // шлейф кольца
                for (int i = 1; i <= 5; i++) {
                    double lag = height * (0.5 + 0.5 * Math.sin(time * 2.5 - i * 0.09));
                    circle(ctx, cam, pos.add(0, lag, 0), radius, w, h, 0.6f, rgb, targetShow * (0.4f - i * 0.065f));
                }
            }
        }
    }

    private static void drawTrail(DrawContext ctx, Camera cam, int w, int h, long newest) {
        long keep = (long) (Modules.TRAILS.num("length") * 1000);
        long now = System.currentTimeMillis();
        int rgb = Modules.TRAILS.rgb();
        float width = Modules.TRAILS.num("width");
        Point prev = null;
        for (Point p : trail) {
            if (p.time() > newest) break;
            if (prev != null) {
                float fade = 1 - Anim.clamp((now - p.time()) / (float) keep);
                segment(ctx, cam, prev.pos().add(0, 0.15, 0), p.pos().add(0, 0.15, 0), w, h, width * fade, rgb, fade);
            }
            prev = p;
        }
    }
}
