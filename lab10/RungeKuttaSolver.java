package lab10;

import java.util.ArrayList;
import java.util.List;

public class RungeKuttaSolver {
    public static class FixedStepResult {
        public final double[] xValues;
        public final double[] yValues;
        public final double[] exactErrors;
        public final double[] rungeErrors;

        public FixedStepResult(double[] xValues, double[] yValues, double[] exactErrors, double[] rungeErrors) {
            this.xValues = xValues;
            this.yValues = yValues;
            this.exactErrors = exactErrors;
            this.rungeErrors = rungeErrors;
        }
    }

    public static class AdaptiveResult {
        public final double[] xValues;
        public final double[] yValues;
        public final double[] stepValues;
        public final double maxExactError;

        public AdaptiveResult(double[] xValues, double[] yValues, double[] stepValues, double maxExactError) {
            this.xValues = xValues;
            this.yValues = yValues;
            this.stepValues = stepValues;
            this.maxExactError = maxExactError;
        }
    }

    public static double step(OdeProblem.RightHandSide rhs, double x, double y, double h) {
        double k1 = rhs.evaluate(x, y);
        double k2 = rhs.evaluate(x + 0.5 * h, y + 0.5 * h * k1);
        double k3 = rhs.evaluate(x + 0.5 * h, y + 0.5 * h * k2);
        double k4 = rhs.evaluate(x + h, y + h * k3);
        return y + (h / 6.0) * (k1 + 2.0 * k2 + 2.0 * k3 + k4);
    }

    public static FixedStepResult solveFixedWithRunge(
            OdeProblem.RightHandSide rhs,
            double a,
            double b,
            double y0,
            double h
    ) {
        int stepsCount = (int) Math.round((b - a) / h);
        double[] xValues = new double[stepsCount + 1];
        double[] yValues = new double[stepsCount + 1];
        double[] exactErrors = new double[stepsCount + 1];
        double[] rungeErrors = new double[stepsCount + 1];

        for (int i = 0; i <= stepsCount; i++) {
            xValues[i] = a + i * h;
        }

        yValues[0] = y0;
        for (int i = 0; i < stepsCount; i++) {
            double yFull = step(rhs, xValues[i], yValues[i], h);
            double yHalfFirst = step(rhs, xValues[i], yValues[i], 0.5 * h);
            double yHalfSecond = step(rhs, xValues[i] + 0.5 * h, yHalfFirst, 0.5 * h);
            yValues[i + 1] = yFull;
            exactErrors[i + 1] = yValues[i + 1] - OdeProblem.evaluateExactSolution(xValues[i + 1]);
            rungeErrors[i + 1] = (16.0 / 15.0) * (yHalfSecond - yFull);
        }

        return new FixedStepResult(xValues, yValues, exactErrors, rungeErrors);
    }

    public static AdaptiveResult solveAdaptive(
            OdeProblem.RightHandSide rhs,
            double a,
            double b,
            double y0,
            double initialStep,
            double epsilon,
            double minStep,
            double maxStep
    ) {
        List<Double> xList = new ArrayList<>();
        List<Double> yList = new ArrayList<>();
        List<Double> hList = new ArrayList<>();

        double x = a;
        double y = y0;
        double h = initialStep;

        xList.add(x);
        yList.add(y);
        hList.add(h);

        while (x < b - 1e-12) {
            if (x + h > b) {
                h = b - x;
            }
            double yFull = step(rhs, x, y, h);
            double yHalfFirst = step(rhs, x, y, 0.5 * h);
            double yHalfSecond = step(rhs, x + 0.5 * h, yHalfFirst, 0.5 * h);
            double errorEstimate = (16.0 / 15.0) * Math.abs(yHalfSecond - yFull);

            if (errorEstimate > epsilon && h > minStep) {
                h = Math.max(0.5 * h, minStep);
                continue;
            }

            x = x + h;
            y = yHalfSecond;
            xList.add(x);
            yList.add(y);
            hList.add(h);

            if (errorEstimate < epsilon / 32.0 && h < maxStep) {
                h = Math.min(2.0 * h, maxStep);
            }
        }

        return buildAdaptiveResult(xList, yList, hList);
    }

    private static AdaptiveResult buildAdaptiveResult(
            List<Double> xList,
            List<Double> yList,
            List<Double> hList
    ) {
        int size = xList.size();
        double[] xValues = new double[size];
        double[] yValues = new double[size];
        double[] stepValues = new double[size];
        double maxExactError = 0.0;

        for (int i = 0; i < size; i++) {
            xValues[i] = xList.get(i);
            yValues[i] = yList.get(i);
            stepValues[i] = hList.get(i);
            double error = Math.abs(yValues[i] - OdeProblem.evaluateExactSolution(xValues[i]));
            if (error > maxExactError) {
                maxExactError = error;
            }
        }

        return new AdaptiveResult(xValues, yValues, stepValues, maxExactError);
    }
}
