package net.donila.friend.face;

public final class Aim {
    private Aim() {
    }

    public static float[] pupil(double headX, double headY, double headZ, double atX, double atY, double atZ, float headYaw, float headPitch, float sweep) {
        return pupil(headX, headY, headZ, atX, atY, atZ, headYaw, headPitch, 0.0, 0.0, sweep);
    }

    public static float[] pupil(
        double headX, double headY, double headZ, double atX, double atY, double atZ, float headYaw, float headPitch, double sideX, double sideY, float sweep
    ) {
        double dx = atX - headX;
        double dy = atY - headY;
        double dz = atZ - headZ;
        double along = Math.sqrt(dx * dx + dz * dz);
        double away = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (away < 1.0E-6) {
            return new float[]{0.0F, 0.0F};
        }

        float yaw = (float)Math.toDegrees(Math.atan2(dz, dx)) - 90.0F;
        float pitch = (float)(-Math.toDegrees(Math.atan2(dy, along)));
        double a = Math.toRadians(-wrap(yaw - headYaw));
        double b = Math.toRadians(-wrap(pitch - headPitch));
        double tx = away * Math.sin(a) * Math.cos(b);
        double ty = away * Math.sin(b);
        double tz = away * Math.cos(a) * Math.cos(b);
        double ex = tx - sideX;
        double ey = ty - sideY;
        float вбок = (float)Math.toDegrees(Math.atan2(ex, tz));
        float ввысь = (float)Math.toDegrees(Math.atan2(ey, Math.sqrt(ex * ex + tz * tz)));
        return new float[]{вбок * sweep, ввысь * sweep};
    }

    public static float ниже(double даль, double подъём) {
        return даль <= Math.abs(подъём) ? 0.0F : (float)Math.toDegrees(Math.asin(подъём / даль));
    }

    public static float between(double ax, double ay, double az, double bx, double by, double bz) {
        double длинаA = Math.sqrt(ax * ax + ay * ay + az * az);
        double длинаB = Math.sqrt(bx * bx + by * by + bz * bz);
        if (!(длинаA < 1.0E-9) && !(длинаB < 1.0E-9)) {
            double косинус = (ax * bx + ay * by + az * bz) / (длинаA * длинаB);
            косинус = Math.max(-1.0, Math.min(1.0, косинус));
            return (float)Math.toDegrees(Math.acos(косинус));
        } else {
            return 0.0F;
        }
    }

    static float wrap(float degrees) {
        float turned = degrees % 360.0F;
        if (turned >= 180.0F) {
            turned -= 360.0F;
        }

        if (turned < -180.0F) {
            turned += 360.0F;
        }

        return turned;
    }
}
