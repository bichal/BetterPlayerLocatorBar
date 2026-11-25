package net.bichal.bplb.util;

public class DistanceUtils {
    /**
     * Straight-line distance. Three multiplications and a square root cost less than any cache could
     * (a boxed key, a map lookup and a clock read), so there is none.
     */
    public static double calculateDistance(double x1, double y1, double z1, double x2, double y2, double z2) {
        double dx = x1 - x2;
        double dy = y1 - y2;
        double dz = z1 - z2;
        return Math.sqrt(dx * dx + dy * dy + dz * dz);
    }
}
