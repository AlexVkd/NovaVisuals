package me.novavisuals;

/** Плавные переходы, не зависящие от FPS. */
public final class Anim {
    public static float approach(float current, float target, float dt, float speed) {
        float next = current + (target - current) * (1 - (float) Math.exp(-speed * dt));
        return Math.abs(target - next) < 0.001f ? target : next;
    }

    public static float easeOut(float t) {
        float u = 1 - clamp(t);
        return 1 - u * u * u;
    }

    public static float easeOutBack(float t) {
        float u = clamp(t) - 1;
        return 1 + 2.2f * u * u * u + 1.2f * u * u;
    }

    public static float clamp(float v) {
        return v < 0 ? 0 : v > 1 ? 1 : v;
    }
}
