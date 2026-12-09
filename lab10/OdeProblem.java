package lab10;

public class OdeProblem {
    public static final double INTERVAL_START = 0.0;
    public static final double INTERVAL_END = 3.0;
    public static final double INITIAL_Y = 2.0;

    @FunctionalInterface
    public interface RightHandSide {
        double evaluate(double x, double y);
    }

    public static double evaluateRightHandSide(double x, double y) {
        return -2.0 * x * y + 2.0 * x;
    }

    public static double evaluateExactSolution(double x) {
        return 1.0 + Math.exp(-x * x);
    }
}
