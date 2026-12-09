package lab10;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;

public class MathUtils {
    public static double maxAbs(double[] values) {
        double maximum = 0.0;
        for (double value : values) {
            double absValue = Math.abs(value);
            if (absValue > maximum) {
                maximum = absValue;
            }
        }
        return maximum;
    }

    public static double minValue(double[] values) {
        double minimum = Double.POSITIVE_INFINITY;
        for (double value : values) {
            if (value < minimum) {
                minimum = value;
            }
        }
        return minimum;
    }

    public static double maxValue(double[] values) {
        double maximum = Double.NEGATIVE_INFINITY;
        for (double value : values) {
            if (value > maximum) {
                maximum = value;
            }
        }
        return maximum;
    }

    public static String formatScientific(double value) {
        return String.format(Locale.US, "%.3e", value);
    }

    public static void saveSolutionTable(
            String filePath,
            double[] xValues,
            double[] yValues,
            double[] exactErrors,
            double[] estimatedErrors,
            String estimateHeader
    ) throws IOException {
        StringBuilder builder = new StringBuilder();
        builder.append(String.format(Locale.US, "%-10s %-16s %-16s %-14s %-14s%n",
                "x", "y_num", "y_exact", "phi_exact", estimateHeader));
        for (int i = 0; i < xValues.length; i++) {
            double exactValue = OdeProblem.evaluateExactSolution(xValues[i]);
            builder.append(String.format(Locale.US, "%-10.5f %-16.10f %-16.10f %-14.3e %-14.3e%n",
                    xValues[i], yValues[i], exactValue, exactErrors[i], estimatedErrors[i]));
        }
        Files.writeString(Path.of(filePath), builder.toString());
    }

    public static void saveAdaptiveTable(
            String filePath,
            double[] xValues,
            double[] yValues,
            double[] stepValues
    ) throws IOException {
        StringBuilder builder = new StringBuilder();
        builder.append(String.format(Locale.US, "%-10s %-16s %-16s %-12s %-14s%n",
                "x", "y_num", "y_exact", "h", "abs_err"));
        for (int i = 0; i < xValues.length; i++) {
            double exactValue = OdeProblem.evaluateExactSolution(xValues[i]);
            double error = Math.abs(yValues[i] - exactValue);
            builder.append(String.format(Locale.US, "%-10.5f %-16.10f %-16.10f %-12.6f %-14.3e%n",
                    xValues[i], yValues[i], exactValue, stepValues[i], error));
        }
        Files.writeString(Path.of(filePath), builder.toString());
    }
}
