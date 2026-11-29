package dev.paul.simpleradiorepeaters.radio;

/** Receiver-only audio shaping; none of these functions gate RF discovery. */
public final class ScannerMath {
    private ScannerMath() {}
    public static double gain(double degrees) {
        if (!Double.isFinite(degrees)) return 0;
        if (degrees <= 15) return 1;
        if (degrees >= 165) return .0001;
        double t = (degrees - 15) / 150;
        // A quiet rear response lets a weak forward transmitter beat a nearby relay.
        return .0001 + .9999 * Math.pow(1 - t, 3);
    }
    public static double staticAmount(double distance, double range) {
        if (!Double.isFinite(distance) || !Double.isFinite(range) || range <= 0) return 1;
        if (distance <= 200) return 0;
        return Math.max(0, Math.min(1, (distance - 200) / Math.max(.001, range - 200)));
    }
    public static double score(double angle, double severity) {
        return gain(angle) * Math.max(.001, 1 - severity / 100);
    }
    public static boolean retain(double incumbent, double challenger) {
        return incumbent > 0 && challenger <= incumbent * 1.12;
    }
}
