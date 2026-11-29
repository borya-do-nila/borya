package net.donila.friend.face;

public final class Blink {
    private Blink() {
    }

    public static int gap(double ровное, float среднее, int пол) {
        if (среднее <= 0.0F) {
            return пол;
        }

        double доля = -Math.log(1.0 - ровное);
        double потолок = среднее * 20.0 * 5.0;
        long тиков = Math.round(Math.min(доля * среднее * 20.0, потолок));
        return (int)Math.max(пол, Math.min(2147483647L, тиков));
    }
}
