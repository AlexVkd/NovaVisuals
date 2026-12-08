package me.novavisuals;

/** Перевод точки мира в координаты экрана. Не зависит от Minecraft. */
public final class Projection {
    /** @return {x, y, 1 если точка перед камерой, иначе 0} */
    public static double[] project(double dx, double dy, double dz, float yawDeg, float pitchDeg,
                                   double fovDeg, int width, int height) {
        double yaw = Math.toRadians(yawDeg), pitch = Math.toRadians(pitchDeg);
        double fx = -Math.sin(yaw) * Math.cos(pitch), fy = -Math.sin(pitch), fz = Math.cos(yaw) * Math.cos(pitch);
        double rx = -Math.cos(yaw), rz = -Math.sin(yaw);
        double ux = -rz * fy, uy = rz * fx - rx * fz, uz = rx * fy;

        double forward = dx * fx + dy * fy + dz * fz;
        double right = dx * rx + dz * rz;
        double up = dx * ux + dy * uy + dz * uz;

        double scale = (height / 2.0) / Math.tan(Math.toRadians(fovDeg) / 2);
        double depth = Math.max(Math.abs(forward), 0.05);
        return new double[]{width / 2.0 + right / depth * scale, height / 2.0 - up / depth * scale,
                forward > 0.05 ? 1 : 0};
    }
}
