package ewoa;

import java.io.BufferedReader;
import java.io.FileReader;
import java.util.*;

public class StatisticalAnalysis {

    static final String FILE = "experiment_results_individual.csv";

    // All algorithms included in the Friedman test
    static final String[] ALGORITHMS = {
            "EWOA", "WOA", "GA", "ACO", "PSO", "DE", "SA", "HHO", "ABC", "GWO"
        };

    // Proposed method, compared pairwise against every other algorithm
    static final String PROPOSED = "EWOA";

    static final String[] METRICS = {
        "Makespan_sec", "Cost_USD", "Energy_kJ", "RU"
    };

    static final String[] METRIC_NAMES = {
        "Makespan", "Cost", "Energy", "Resource Utilization"
    };

    // true = lower is better, false = higher is better
    static final boolean[] LOWER_IS_BETTER = {true, true, true, false};

    public static void main(String[] args) {

        try {
            // key = config|algorithm|metric -> list of run values
            Map<String, List<Double>> data = new HashMap<String, List<Double>>();

            BufferedReader br = new BufferedReader(new FileReader(FILE));
            String headerLine = br.readLine();
            if (headerLine == null) {
                br.close();
                throw new Exception("CSV file is empty.");
            }

            List<String> header = new ArrayList<String>();
            for (String h : headerLine.split(",")) header.add(h.trim());

            int[] col = new int[METRICS.length];
            for (int m = 0; m < METRICS.length; m++) {
                col[m] = header.indexOf(METRICS[m]);
                if (col[m] < 0) {
                    br.close();
                    throw new Exception("Missing CSV column: " + METRICS[m]);
                }
            }

            List<String> algList = Arrays.asList(ALGORITHMS);
            String line;

            while ((line = br.readLine()) != null) {
                if (line.trim().isEmpty()) continue;
                String[] c = line.split(",");

                int vms = Integer.parseInt(c[0].trim());
                int tasks = Integer.parseInt(c[1].trim());
                String algorithm = c[2].trim();

                if (!algList.contains(algorithm)) continue;

                String config = vms + "_" + tasks;

                for (int m = 0; m < METRICS.length; m++) {
                    String key = config + "|" + algorithm + "|" + METRICS[m];
                    if (!data.containsKey(key)) {
                        data.put(key, new ArrayList<Double>());
                    }
                    data.get(key).add(Double.parseDouble(c[col[m]].trim()));
                }
            }
            br.close();

            // Collect configurations
            List<String> configs = new ArrayList<String>();
            for (String key : data.keySet()) {
                String config = key.split("\\|")[0];
                if (!configs.contains(config)) configs.add(config);
            }
            Collections.sort(configs);

            int k = ALGORITHMS.length;

            System.out.println("Configurations found: " + configs.size());
            System.out.println("Algorithms: " + Arrays.toString(ALGORITHMS));
            System.out.println("Proposed method: " + PROPOSED);
            System.out.println("Note: tests use configuration-level means "
                + "(" + configs.size() + " blocks), not individual runs.");

            int proposedIdx = algList.indexOf(PROPOSED);

            for (int m = 0; m < METRICS.length; m++) {

                String metric = METRICS[m];

                // values[a][i] = mean over runs of algorithm a in config i
                double[][] values = new double[k][configs.size()];

                for (int a = 0; a < k; a++) {
                    for (int i = 0; i < configs.size(); i++) {
                        String key = configs.get(i) + "|" + ALGORITHMS[a]
                            + "|" + metric;
                        List<Double> runs = data.get(key);
                        if (runs == null || runs.isEmpty()) {
                            throw new Exception("No data for " + key
                                + ". Run Experiment.java first.");
                        }
                        double sum = 0;
                        for (double v : runs) sum += v;
                        values[a][i] = sum / runs.size();
                    }
                }

                System.out.println("\n================================");
                System.out.println(METRIC_NAMES[m]
                    + (LOWER_IS_BETTER[m] ? "  (lower is better)"
                                          : "  (higher is better)"));
                System.out.println("================================");

                // Friedman test across all k algorithms
                double friedmanP = friedman(values);
                System.out.printf("Friedman p-value (k=%d, df=%d): %.6f%n",
                    k, k - 1, friedmanP);

                // Mean ranks (rank 1 = best)
                double[] meanRank = meanRanks(values, LOWER_IS_BETTER[m]);
                System.out.print("Mean ranks (1 = best): ");
                for (int a = 0; a < k; a++) {
                    System.out.printf("%s=%.2f  ", ALGORITHMS[a], meanRank[a]);
                }
                System.out.println();

                // Pairwise: proposed vs every other algorithm
                int pairs = k - 1;
                String[] others = new String[pairs];
                double[] rawP = new double[pairs];
                double[] meanDiffPct = new double[pairs];

                int p = 0;
                for (int a = 0; a < k; a++) {
                    if (a == proposedIdx) continue;
                    others[p] = ALGORITHMS[a];
                    rawP[p] = wilcoxon(values[proposedIdx], values[a]);

                    double mp = mean(values[proposedIdx]);
                    double mo = mean(values[a]);
                    meanDiffPct[p] = (mo != 0) ? (mp - mo) / mo * 100.0 : 0.0;
                    p++;
                }

                double[] adjusted = holm(rawP);

                for (p = 0; p < pairs; p++) {
                    boolean better = LOWER_IS_BETTER[m]
                        ? meanDiffPct[p] < 0 : meanDiffPct[p] > 0;
                    String sig = adjusted[p] < 0.05
                        ? "Significant" : "Not significant";

                    System.out.printf(
                        "%s vs %s | Raw p = %.6f | Holm p = %.6f | %s | "
                        + "mean diff = %+.2f%% (%s)%n",
                        PROPOSED, others[p], rawP[p], adjusted[p], sig,
                        meanDiffPct[p],
                        better ? PROPOSED + " better" : PROPOSED + " worse");
                }
            }

        } catch (Exception e) {
            System.out.println("Error: " + e.getMessage());
            e.printStackTrace();
        }
    }

    static double mean(double[] x) {
        double s = 0;
        for (double v : x) s += v;
        return s / x.length;
    }

    // Mean rank per algorithm across blocks (rank 1 = best)
    static double[] meanRanks(double[][] x, boolean lowerIsBetter) {
        int k = x.length;
        int n = x[0].length;
        double[] sums = new double[k];

        for (int j = 0; j < n; j++) {
            double[] column = new double[k];
            for (int i = 0; i < k; i++) {
                column[i] = lowerIsBetter ? x[i][j] : -x[i][j];
            }
            double[] r = ranks(column);
            for (int i = 0; i < k; i++) sums[i] += r[i];
        }
        for (int i = 0; i < k; i++) sums[i] /= n;
        return sums;
    }

    // Friedman test with tie correction, general k (df = k - 1)
    static double friedman(double[][] x) {

        int k = x.length;
        int n = x[0].length;

        double[] rankSums = new double[k];
        double tieTotal = 0;

        for (int j = 0; j < n; j++) {

            double[] column = new double[k];
            for (int i = 0; i < k; i++) column[i] = x[i][j];

            double[] r = ranks(column);
            for (int i = 0; i < k; i++) rankSums[i] += r[i];

            Map<Double, Integer> counts = new HashMap<Double, Integer>();
            for (double v : column) {
                counts.put(v, counts.containsKey(v) ? counts.get(v) + 1 : 1);
            }
            for (int count : counts.values()) {
                tieTotal += (double) count * count * count - count;
            }
        }

        double sum = 0;
        for (double r : rankSums) sum += r * r;

        double statistic =
            (12.0 / ((double) n * k * (k + 1.0))) * sum
            - 3.0 * n * (k + 1.0);

        double correction =
            1.0 - tieTotal / ((double) n * ((double) k * k * k - k));

        if (correction <= 0) return 1.0;
        statistic /= correction;

        return chiSquareSurvival(statistic, k - 1);
    }

    // P(X > x) for chi-square with df degrees of freedom
    static double chiSquareSurvival(double x, int df) {
        if (x <= 0) return 1.0;
        return upperIncompleteGammaQ(df / 2.0, x / 2.0);
    }

    // Regularized upper incomplete gamma Q(a, x)
    static double upperIncompleteGammaQ(double a, double x) {
        if (x < a + 1.0) {
            return 1.0 - lowerGammaSeries(a, x);
        }
        return upperGammaContinuedFraction(a, x);
    }

    static double lowerGammaSeries(double a, double x) {
        double sum = 1.0 / a;
        double term = sum;
        for (int n = 1; n < 500; n++) {
            term *= x / (a + n);
            sum += term;
            if (Math.abs(term) < Math.abs(sum) * 1e-14) break;
        }
        return sum * Math.exp(-x + a * Math.log(x) - logGamma(a));
    }

    static double upperGammaContinuedFraction(double a, double x) {
        double tiny = 1e-300;
        double b = x + 1.0 - a;
        double c = 1.0 / tiny;
        double d = 1.0 / b;
        double h = d;
        for (int i = 1; i < 500; i++) {
            double an = -i * (i - a);
            b += 2.0;
            d = an * d + b;
            if (Math.abs(d) < tiny) d = tiny;
            c = b + an / c;
            if (Math.abs(c) < tiny) c = tiny;
            d = 1.0 / d;
            double delta = d * c;
            h *= delta;
            if (Math.abs(delta - 1.0) < 1e-14) break;
        }
        return Math.exp(-x + a * Math.log(x) - logGamma(a)) * h;
    }

    // Lanczos approximation of ln(Gamma(x))
    static double logGamma(double x) {
        double[] g = {
            676.5203681218851, -1259.1392167224028, 771.32342877765313,
            -176.61502916214059, 12.507343278686905,
            -0.13857109526572012, 9.9843695780195716e-6,
            1.5056327351493116e-7
        };
        if (x < 0.5) {
            return Math.log(Math.PI / Math.abs(Math.sin(Math.PI * x)))
                - logGamma(1.0 - x);
        }
        x -= 1.0;
        double s = 0.99999999999980993;
        for (int i = 0; i < 8; i++) s += g[i] / (x + i + 1.0);
        double t = x + 7.5;
        return 0.5 * Math.log(2.0 * Math.PI) + (x + 0.5) * Math.log(t)
            - t + Math.log(s);
    }

    // Wilcoxon signed-rank test, normal approximation
    static double wilcoxon(double[] x, double[] y) {

        List<Double> differences = new ArrayList<Double>();

        for (int i = 0; i < x.length; i++) {
            double d = x[i] - y[i];
            if (Math.abs(d) > 1e-12) differences.add(d);
        }

        int n = differences.size();
        if (n == 0) return 1.0;

        double[] abs = new double[n];
        for (int i = 0; i < n; i++) abs[i] = Math.abs(differences.get(i));

        double[] r = ranks(abs);

        double wPlus = 0;
        double tieTotal = 0;

        for (int i = 0; i < n; i++) {
            if (differences.get(i) > 0) wPlus += r[i];
        }

        Map<Double, Integer> counts = new HashMap<Double, Integer>();
        for (double v : abs) {
            counts.put(v, counts.containsKey(v) ? counts.get(v) + 1 : 1);
        }
        for (int count : counts.values()) {
            tieTotal += (double) count * count * count - count;
        }

        double mean = n * (n + 1.0) / 4.0;
        double variance =
            n * (n + 1.0) * (2.0 * n + 1.0) / 24.0 - tieTotal / 48.0;

        if (variance <= 0) return 1.0;

        double z = (Math.abs(wPlus - mean) - 0.5) / Math.sqrt(variance);
        if (z < 0) z = 0;

        return Math.min(1.0, 2.0 * (1.0 - normalCdf(z)));
    }

    // Average ranks for tied values
    static double[] ranks(double[] values) {

        int n = values.length;
        double[] result = new double[n];

        Integer[] order = new Integer[n];
        for (int i = 0; i < n; i++) order[i] = i;

        Arrays.sort(order, (a, b) -> Double.compare(values[a], values[b]));

        int i = 0;
        while (i < n) {
            int j = i + 1;
            while (j < n && Double.compare(
                    values[order[i]], values[order[j]]) == 0) {
                j++;
            }
            double rank = ((i + 1) + j) / 2.0;
            for (int q = i; q < j; q++) result[order[q]] = rank;
            i = j;
        }
        return result;
    }

    // Holm multiple-comparison correction
    static double[] holm(double[] p) {

        int n = p.length;

        Integer[] order = new Integer[n];
        for (int i = 0; i < n; i++) order[i] = i;

        Arrays.sort(order, (a, b) -> Double.compare(p[a], p[b]));

        double[] adjusted = new double[n];
        double previous = 0;

        for (int i = 0; i < n; i++) {
            double value = (n - i) * p[order[i]];
            value = Math.max(previous, value);
            value = Math.min(1.0, value);
            adjusted[order[i]] = value;
            previous = value;
        }
        return adjusted;
    }

    // Standard normal cumulative distribution approximation
    static double normalCdf(double z) {

        double t = 1.0 / (1.0 + 0.2316419 * Math.abs(z));

        double poly = t * (
            0.319381530 + t * (
            -0.356563782 + t * (
            1.781477937 + t * (
            -1.821255978 + t * 1.330274429))));

        double phi = Math.exp(-z * z / 2.0) / Math.sqrt(2.0 * Math.PI);

        double cdf = 1.0 - phi * poly;

        return z >= 0 ? cdf : 1.0 - cdf;
    }
}