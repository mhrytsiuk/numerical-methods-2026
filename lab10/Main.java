package lab10;

import java.awt.Color;
import java.io.File;
import java.util.Locale;
import util.Chart;

public class Main {
    public static void main(String[] args) throws Exception {
        Locale.setDefault(Locale.US);
        String outputDir = "lab10/output";
        new File(outputDir).mkdirs();

        double a = OdeProblem.INTERVAL_START;
        double b = OdeProblem.INTERVAL_END;
        double y0 = OdeProblem.INITIAL_Y;
        double exactAtEnd = OdeProblem.evaluateExactSolution(b);

        System.out.println("Лабораторна робота №10 (Методи Рунге-Кутта та Адамса для ЗДР 1-го порядку)");
        System.out.printf(Locale.US, "Задача Коші: y' = -2*x*y + 2*x, y(0) = 2, x in [%.1f; %.1f]%n", a, b);
        System.out.printf(Locale.US, "Точний розв'язок: y(x) = 1 + exp(-x^2), y(3.0) = %.12f%n", exactAtEnd);

        double adamsStep = 0.05;
        AdamsSolver.FixedStepResult adamsFixed = AdamsSolver.solveFixed(
                OdeProblem::evaluateRightHandSide, a, b, y0, adamsStep, 1e-12
        );
        MathUtils.saveSolutionTable(
                outputDir + "/adams_fixed.txt",
                adamsFixed.xValues,
                adamsFixed.yValues,
                adamsFixed.exactErrors,
                adamsFixed.correctorEstimates,
                "R2_kor"
        );

        double adamsEps = 1e-5;
        AdamsSolver.AdaptiveResult adamsAdaptive = AdamsSolver.solveAdaptive(
                OdeProblem::evaluateRightHandSide, a, b, y0, adamsStep, adamsEps, 1e-5, 0.25
        );
        MathUtils.saveAdaptiveTable(
                outputDir + "/adams_adaptive.txt",
                adamsAdaptive.xValues,
                adamsAdaptive.yValues,
                adamsAdaptive.stepValues
        );
        printAdamsSummary(adamsStep, adamsEps, adamsFixed, adamsAdaptive, outputDir);

        double rk4Step = 0.01;
        RungeKuttaSolver.FixedStepResult rk4Fixed = RungeKuttaSolver.solveFixedWithRunge(
                OdeProblem::evaluateRightHandSide, a, b, y0, rk4Step
        );
        MathUtils.saveSolutionTable(
                outputDir + "/rk4_fixed.txt",
                rk4Fixed.xValues,
                rk4Fixed.yValues,
                rk4Fixed.exactErrors,
                rk4Fixed.rungeErrors,
                "phi_runge"
        );

        double[] studySteps = {0.20, 0.10, 0.05, 0.02, 0.01};
        double[] studyExactErrors = new double[studySteps.length];
        double[] studyRungeErrors = new double[studySteps.length];
        for (int i = 0; i < studySteps.length; i++) {
            RungeKuttaSolver.FixedStepResult studyResult = RungeKuttaSolver.solveFixedWithRunge(
                    OdeProblem::evaluateRightHandSide, a, b, y0, studySteps[i]
            );
            studyExactErrors[i] = MathUtils.maxAbs(studyResult.exactErrors);
            studyRungeErrors[i] = MathUtils.maxAbs(studyResult.rungeErrors);
        }

        double rk4Eps = 1e-7;
        RungeKuttaSolver.AdaptiveResult rk4Adaptive = RungeKuttaSolver.solveAdaptive(
                OdeProblem::evaluateRightHandSide, a, b, y0, 0.1, rk4Eps, 1e-5, 0.5
        );
        MathUtils.saveAdaptiveTable(
                outputDir + "/rk4_adaptive.txt",
                rk4Adaptive.xValues,
                rk4Adaptive.yValues,
                rk4Adaptive.stepValues
        );
        printRungeKuttaSummary(rk4Step, rk4Eps, rk4Fixed, studySteps, studyExactErrors, studyRungeErrors, rk4Adaptive, outputDir);

        plotAdamsErrors(adamsFixed, outputDir);
        plotAdamsAdaptiveStep(adamsAdaptive, outputDir);
        plotRk4Errors(rk4Fixed, outputDir);
        plotRk4StepDependence(studySteps, studyExactErrors, studyRungeErrors, outputDir);
        plotRk4AdaptiveStep(rk4Adaptive, outputDir);
        plotSolutionsComparison(adamsFixed, rk4Fixed, outputDir);
    }

    private static void printAdamsSummary(
            double step,
            double eps,
            AdamsSolver.FixedStepResult fixedResult,
            AdamsSolver.AdaptiveResult adaptiveResult,
            String outputDir
    ) {
        System.out.println("\nЧ.1. Метод прогнозу і корекції Адамса 2-го порядку");
        System.out.printf(Locale.US, "Фіксований крок h = %.2f (N = %d): y(3.0) = %.8f%n",
                step, fixedResult.xValues.length - 1, fixedResult.yValues[fixedResult.yValues.length - 1]);
        System.out.printf(Locale.US, "max|phi_exact| = %s, max|R2_kor| = %s%n",
                MathUtils.formatScientific(MathUtils.maxAbs(fixedResult.exactErrors)),
                MathUtils.formatScientific(MathUtils.maxAbs(fixedResult.correctorEstimates)));
        System.out.printf(Locale.US, "Автоматичний вибір кроку (eps = %s, h0 = %.2f):%n",
                MathUtils.formatScientific(eps), step);
        System.out.printf(Locale.US, "Кроків = %d, h_min = %.5f, h_max = %.5f, max|err| = %s%n",
                adaptiveResult.xValues.length - 1,
                MathUtils.minValue(adaptiveResult.stepValues),
                MathUtils.maxValue(adaptiveResult.stepValues),
                MathUtils.formatScientific(adaptiveResult.maxExactError));
        System.out.println("Таблиці збережено у " + outputDir + "/adams_fixed.txt та adams_adaptive.txt");
    }

    private static void printRungeKuttaSummary(
            double step,
            double eps,
            RungeKuttaSolver.FixedStepResult fixedResult,
            double[] studySteps,
            double[] studyExactErrors,
            double[] studyRungeErrors,
            RungeKuttaSolver.AdaptiveResult adaptiveResult,
            String outputDir
    ) {
        System.out.println("\nЧ.2. Метод Рунге-Кутта 4-го порядку");
        System.out.printf(Locale.US, "Фіксований крок h = %.2f (N = %d): y(3.0) = %.12f%n",
                step, fixedResult.xValues.length - 1, fixedResult.yValues[fixedResult.yValues.length - 1]);
        System.out.printf(Locale.US, "max|phi_exact| = %s, max|phi_runge| = %s%n",
                MathUtils.formatScientific(MathUtils.maxAbs(fixedResult.exactErrors)),
                MathUtils.formatScientific(MathUtils.maxAbs(fixedResult.rungeErrors)));
        System.out.println("Дослідження залежності похибки від кроку h:");
        for (int i = 0; i < studySteps.length; i++) {
            System.out.printf(Locale.US, "  h = %.2f -> max|phi_exact| = %s, max|phi_runge| = %s%n",
                    studySteps[i],
                    MathUtils.formatScientific(studyExactErrors[i]),
                    MathUtils.formatScientific(studyRungeErrors[i]));
        }
        System.out.printf(Locale.US, "Автоматичний вибір кроку (eps = %s, h0 = 0.10, k = 32):%n",
                MathUtils.formatScientific(eps));
        System.out.printf(Locale.US, "Кроків = %d, h_min = %.5f, h_max = %.5f, max|err| = %s%n",
                adaptiveResult.xValues.length - 1,
                MathUtils.minValue(adaptiveResult.stepValues),
                MathUtils.maxValue(adaptiveResult.stepValues),
                MathUtils.formatScientific(adaptiveResult.maxExactError));
        System.out.println("Таблиці збережено у " + outputDir + "/rk4_fixed.txt та rk4_adaptive.txt");
    }

    private static void plotAdamsErrors(AdamsSolver.FixedStepResult result, String outputDir) throws Exception {
        new Chart("Похибки методу Адамса 2-го порядку (h = 0.05)", "x", "Похибка")
                .line("Точна похибка phi_n", result.xValues, result.exactErrors, new Color(0x1f77b4), false)
                .line("Оцінка R2_kor", result.xValues, result.correctorEstimates, new Color(0xd62728), true)
                .save(outputDir + "/01_adams_errors.png");
    }

    private static void plotAdamsAdaptiveStep(AdamsSolver.AdaptiveResult result, String outputDir) throws Exception {
        new Chart("Автоматичний вибір кроку h(x) (Адамс, eps = 1e-5)", "x", "Крок h(x)")
                .line("Крок h(x)", result.xValues, result.stepValues, new Color(0x2ca02c), false)
                .save(outputDir + "/02_adams_adaptive_step.png");
    }

    private static void plotRk4Errors(RungeKuttaSolver.FixedStepResult result, String outputDir) throws Exception {
        new Chart("Похибки методу Рунге-Кутта 4-го порядку (h = 0.01)", "x", "Похибка")
                .line("Точна похибка phi_n", result.xValues, result.exactErrors, new Color(0x1f77b4), false)
                .line("Оцінка Рунге", result.xValues, result.rungeErrors, new Color(0xd62728), true)
                .save(outputDir + "/03_rk4_errors.png");
    }

    private static void plotRk4StepDependence(
            double[] steps,
            double[] exactErrors,
            double[] rungeErrors,
            String outputDir
    ) throws Exception {
        double[] logSteps = new double[steps.length];
        double[] logExact = new double[steps.length];
        double[] logRunge = new double[steps.length];

        for (int i = 0; i < steps.length; i++) {
            logSteps[i] = Math.log10(steps[i]);
            logExact[i] = Math.log10(exactErrors[i]);
            logRunge[i] = Math.log10(rungeErrors[i]);
        }

        new Chart("Залежність похибки методу РК-4 від кроку h", "log10(h)", "log10(max|phi|)")
                .line("Точна похибка", logSteps, logExact, new Color(0x1f77b4), false)
                .line("Оцінка Рунге", logSteps, logRunge, new Color(0xff7f0e), true)
                .save(outputDir + "/04_rk4_step_dependence.png");
    }

    private static void plotRk4AdaptiveStep(RungeKuttaSolver.AdaptiveResult result, String outputDir) throws Exception {
        new Chart("Автоматичний вибір кроку h(x) (РК-4, eps = 1e-7)", "x", "Крок h(x)")
                .line("Крок h(x)", result.xValues, result.stepValues, new Color(0x9467bd), false)
                .save(outputDir + "/05_rk4_adaptive_step.png");
    }

    private static void plotSolutionsComparison(
            AdamsSolver.FixedStepResult adamsResult,
            RungeKuttaSolver.FixedStepResult rk4Result,
            String outputDir
    ) throws Exception {
        double[] exactValues = new double[rk4Result.xValues.length];
        for (int i = 0; i < rk4Result.xValues.length; i++) {
            exactValues[i] = OdeProblem.evaluateExactSolution(rk4Result.xValues[i]);
        }

        new Chart("Порівняння розв'язків задачі Коші y' = -2xy + 2x", "x", "y(x)")
                .line("Точний розв'язок", rk4Result.xValues, exactValues, new Color(0x1f77b4), false)
                .line("Адамс (h = 0.05)", adamsResult.xValues, adamsResult.yValues, new Color(0xd62728), true)
                .line("РК-4 (h = 0.01)", rk4Result.xValues, rk4Result.yValues, new Color(0x2ca02c), true)
                .save(outputDir + "/06_solutions_comparison.png");
    }
}