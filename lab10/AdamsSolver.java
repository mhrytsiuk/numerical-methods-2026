package lab10;

import java.util.ArrayList;
import java.util.List;

public class AdamsSolver {
    public static class FixedStepResult {
        public final double[] xValues;
        public final double[] yValues;
        public final double[] exactErrors;
        public final double[] correctorEstimates;

        public FixedStepResult(
                double[] xValues,
                double[] yValues,
                double[] exactErrors,
                double[] correctorEstimates
        ) {
            this.xValues = xValues;
            this.yValues = yValues;
            this.exactErrors = exactErrors;
            this.correctorEstimates = correctorEstimates;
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

    public static FixedStepResult solveFixed(
            OdeProblem.RightHandSide rhs,
            double a,
            double b,
            double y0,
            double h,
            double correctorTolerance
    ) {
        int stepsCount = (int) Math.round((b - a) / h);
        double[] xValues = new double[stepsCount + 1];
        double[] yValues = new double[stepsCount + 1];
        double[] exactErrors = new double[stepsCount + 1];
        double[] correctorEstimates = new double[stepsCount + 1];

        for (int i = 0; i <= stepsCount; i++) {
            xValues[i] = a + i * h;
        }

        yValues[0] = y0;
        if (stepsCount >= 1) {
            yValues[1] = RungeKuttaSolver.step(rhs, xValues[0], yValues[0], h);
            exactErrors[1] = yValues[1] - OdeProblem.evaluateExactSolution(xValues[1]);
        }

        for (int i = 1; i < stepsCount; i++) {
            double fn = rhs.evaluate(xValues[i], yValues[i]);
            double fnPrev = rhs.evaluate(xValues[i - 1], yValues[i - 1]);
            double yPredicted = yValues[i] + 0.5 * h * (3.0 * fn - fnPrev);
            double yCorrected = refineCorrector(rhs, xValues[i + 1], yValues[i], fn, yPredicted, h, correctorTolerance);
            yValues[i + 1] = yCorrected;
            exactErrors[i + 1] = yValues[i + 1] - OdeProblem.evaluateExactSolution(xValues[i + 1]);
            correctorEstimates[i + 1] = -(1.0 / 6.0) * (yCorrected - yPredicted);
        }

        return new FixedStepResult(xValues, yValues, exactErrors, correctorEstimates);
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

        double fPrev = rhs.evaluate(x, y);
        y = RungeKuttaSolver.step(rhs, x, y, h);
        x = x + h;
        xList.add(x);
        yList.add(y);
        hList.add(h);

        while (x < b - 1e-12) {
            if (x + h > b) {
                h = b - x;
                y = RungeKuttaSolver.step(rhs, x, y, h);
                x = b;
                xList.add(x);
                yList.add(y);
                hList.add(h);
                break;
            }

            double fn = rhs.evaluate(x, y);
            double yPredicted = y + 0.5 * h * (3.0 * fn - fPrev);
            double yCorrected = refineCorrector(rhs, x + h, y, fn, yPredicted, h, 1e-13);
            double localError = Math.abs(yCorrected - yPredicted) / 6.0;

            if (localError > epsilon && h > minStep) {
                h = Math.max(0.5 * h, minStep);
                double yBootstrap = RungeKuttaSolver.step(rhs, x, y, h);
                fPrev = fn;
                x = x + h;
                y = yBootstrap;
                xList.add(x);
                yList.add(y);
                hList.add(h);
            } else {
                fPrev = fn;
                x = x + h;
                y = yCorrected;
                xList.add(x);
                yList.add(y);
                hList.add(h);

                if (localError < epsilon / 8.0 && h < maxStep) {
                    double increasedStep = Math.min(2.0 * h, maxStep);
                    if (x + increasedStep <= b) {
                        h = increasedStep;
                        fPrev = rhs.evaluate(x, y);
                        y = RungeKuttaSolver.step(rhs, x, y, h);
                        x = x + h;
                        xList.add(x);
                        yList.add(y);
                        hList.add(h);
                    }
                }
            }
        }

        return buildAdaptiveResult(xList, yList, hList);
    }

    private static double refineCorrector(
            OdeProblem.RightHandSide rhs,
            double xNext,
            double yCurrent,
            double fCurrent,
            double yPredicted,
            double h,
            double tolerance
    ) {
        double yCorrected = yPredicted;
        for (int iteration = 0; iteration < 10; iteration++) {
            double yNext = yCurrent + 0.5 * h * (rhs.evaluate(xNext, yCorrected) + fCurrent);
            if (Math.abs(yNext - yCorrected) <= tolerance) {
                return yNext;
            }
            yCorrected = yNext;
        }
        return yCorrected;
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
