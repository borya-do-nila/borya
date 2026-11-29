package net.donila.friend.face;

import java.util.ArrayList;
import java.util.List;

public final class Clip {
    public static final double CANVAS_W = 900.0;
    public static final double CANVAS_H = 420.0;

    private Clip() {
    }

    public static Clip.Rect eye(boolean left, double eyeW, double eyeH, double gap) {
        double x = left ? 450.0 - gap / 2.0 - eyeW : 450.0 + gap / 2.0;
        return new Clip.Rect(x, 210.0 - eyeH / 2.0, eyeW, eyeH);
    }

    public static List<Clip.Point> window(Clip.Rect eye, double upShare, double upTilt, double downShare, double downTilt) {
        return window(eye, eye, upShare, upTilt, downShare, downTilt);
    }

    public static List<Clip.Point> window(Clip.Rect shape, Clip.Rect lidsFrom, double upShare, double upTilt, double downShare, double downTilt) {
        List<Clip.Point> poly = new ArrayList<>(6);
        poly.add(new Clip.Point(shape.x(), shape.y()));
        poly.add(new Clip.Point(shape.right(), shape.y()));
        poly.add(new Clip.Point(shape.right(), shape.bottom()));
        poly.add(new Clip.Point(shape.x(), shape.bottom()));
        poly = cut(poly, lid(lidsFrom, upShare, upTilt, true));
        if (poly.size() < 3) {
            return List.of();
        }

        poly = cut(poly, lid(lidsFrom, 100.0 - downShare, downTilt, false));
        return poly.size() < 3 ? List.of() : poly;
    }

    public static List<Clip.Point> inside(List<Clip.Point> window, Clip.Rect pupil) {
        if (window.size() < 3) {
            return List.of();
        }

        List<Clip.Point> poly = window;
        poly = cut(poly, new double[]{1.0, 0.0, -pupil.x()});
        poly = cut(poly, new double[]{-1.0, 0.0, pupil.right()});
        poly = cut(poly, new double[]{0.0, 1.0, -pupil.y()});
        poly = cut(poly, new double[]{0.0, -1.0, pupil.bottom()});
        return poly.size() < 3 ? List.of() : poly;
    }

    public static List<Clip.Point> above(List<Clip.Point> poly, double y) {
        if (poly.size() < 3) {
            return List.of();
        }

        List<Clip.Point> out = cut(poly, new double[]{0.0, -1.0, y});
        return out.size() < 3 ? List.of() : out;
    }

    public static List<Clip.Point> below(List<Clip.Point> poly, double y) {
        if (poly.size() < 3) {
            return List.of();
        }

        List<Clip.Point> out = cut(poly, new double[]{0.0, 1.0, -y});
        return out.size() < 3 ? List.of() : out;
    }

    public static List<Clip.Point> strip(List<Clip.Point> poly, double top, double bottom) {
        return above(below(poly, top), bottom);
    }

    public static Clip.Rect pupil(Clip.Rect eye, double px, double py, double pw, double ph) {
        return pupil(eye, px, py, pw, ph, 0.0, true);
    }

    public static Clip.Rect pupil(Clip.Rect eye, double px, double py, double pw, double ph, double outward, boolean left) {
        double limit = (eye.w() - pw) / 2.0;
        double влево = left ? limit + Math.max(0.0, outward) : limit;
        double вправо = left ? limit : limit + Math.max(0.0, outward);
        double sx = Math.max(-влево, Math.min(вправо, px));
        double sy = Math.max(-eye.h(), Math.min(eye.h(), -py));
        return new Clip.Rect(eye.midX() + sx - pw / 2.0, eye.midY() + sy - ph / 2.0, pw, ph);
    }

    public static double[] onSegment(Clip.Point a, Clip.Point b, Clip.Rect r) {
        double dx = b.x() - a.x();
        double dy = b.y() - a.y();
        double[] п = new double[]{-dx, dx, -dy, dy};
        double[] к = new double[]{a.x() - r.x(), r.right() - a.x(), a.y() - r.y(), r.bottom() - a.y()};
        double от = 0.0;
        double до = 1.0;

        for (int i = 0; i < 4; i++) {
            if (Math.abs(п[i]) < 1.0E-9) {
                if (к[i] < 0.0) {
                    return null;
                }
            } else {
                double t = к[i] / п[i];
                if (п[i] < 0.0) {
                    if (t > до) {
                        return null;
                    }

                    if (t > от) {
                        от = t;
                    }
                } else {
                    if (t < от) {
                        return null;
                    }

                    if (t < до) {
                        до = t;
                    }
                }
            }
        }

        return до - от > 1.0E-6 ? new double[]{от, до} : null;
    }

    public static double[] band(Clip.Point a, Clip.Point b, double верх, double низ) {
        double dy = b.y() - a.y();
        if (!(Math.abs(dy) < 1.0E-6)) {
            double д1 = (верх - a.y()) / dy;
            double д2 = (низ - a.y()) / dy;
            return new double[]{Math.max(0.0, Math.min(д1, д2)), Math.min(1.0, Math.max(д1, д2))};
        } else {
            return a.y() > верх && a.y() < низ ? new double[]{0.0, 1.0} : new double[]{0.0, 0.0};
        }
    }

    public static boolean wholeOn(Clip.Point a, Clip.Point b, Clip.Rect r) {
        double[] к = onSegment(a, b, r);
        return к != null && к[0] <= 1.0E-6 && к[1] >= 0.999999;
    }

    public static Clip.Point along(Clip.Point a, Clip.Point b, double доля) {
        return new Clip.Point(a.x() + (b.x() - a.x()) * доля, a.y() + (b.y() - a.y()) * доля);
    }

    private static double[] lid(Clip.Rect eye, double share, double tiltDeg, boolean keepBelow) {
        double mid = eye.y() + eye.h() * share / 100.0;
        double skew = Math.tan(Math.toRadians(tiltDeg)) * eye.w() / 2.0;
        double left = mid - skew;
        double right = mid + skew;
        double slope = (right - left) / eye.w();
        double[] plane = new double[]{-slope, 1.0, slope * eye.x() - left};
        if (!keepBelow) {
            plane[0] = -plane[0];
            plane[1] = -plane[1];
            plane[2] = -plane[2];
        }

        return plane;
    }

    private static List<Clip.Point> cut(List<Clip.Point> poly, double[] plane) {
        List<Clip.Point> out = new ArrayList<>(poly.size() + 2);

        for (int i = 0; i < poly.size(); i++) {
            Clip.Point a = poly.get(i);
            Clip.Point b = poly.get((i + 1) % poly.size());
            double da = plane[0] * a.x() + plane[1] * a.y() + plane[2];
            double db = plane[0] * b.x() + plane[1] * b.y() + plane[2];
            if (da >= 0.0) {
                out.add(a);
            }

            if (da >= 0.0 != db >= 0.0) {
                double t = da / (da - db);
                out.add(new Clip.Point(a.x() + (b.x() - a.x()) * t, a.y() + (b.y() - a.y()) * t));
            }
        }

        return out;
    }

    public record Point(double x, double y) {
    }

    public record Rect(double x, double y, double w, double h) {
        public double right() {
            return this.x + this.w;
        }

        public double bottom() {
            return this.y + this.h;
        }

        public double midX() {
            return this.x + this.w / 2.0;
        }

        public double midY() {
            return this.y + this.h / 2.0;
        }
    }
}
