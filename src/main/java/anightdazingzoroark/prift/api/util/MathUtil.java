package anightdazingzoroark.prift.api.util;

public class MathUtil {
    public static double slopeResult(int x, boolean clamped, double xMin, double xMax, double yMin, double yMax) {
        return slopeResult((double) x, clamped, xMin, xMax, yMin, yMax);
    }

    public static double slopeResult(double x, boolean clamped, double xMin, double xMax, double yMin, double yMax) {
        double slope = (yMax - yMin) / (xMax - xMin);
        double result = slope * (x - xMin) + yMin;
        if (!clamped) return result;
        // Math.clamp orders -0.0 before +0.0, as do Math.min and Math.max.
        return Math.clamp(result, Math.min(yMin, yMax), Math.max(yMin, yMax));
    }

    public static float slopeResult(int x, boolean clamped, float xMin, float xMax, float yMin, float yMax) {
        float slope = (yMax - yMin) / (xMax - xMin);
        float result = slope * (x - xMin) + yMin;
        if (!clamped) return result;
        return Math.clamp(result, Math.min(yMin, yMax), Math.max(yMin, yMax));
    }
}
