package ewoa;

public class Wilcoxon {
    static final int SEEDS = 20;
    static final String[] NAMES = {"EWOA", "WOA", "GA", "ACO", "HHO"};
    
    // Index in Model.evaluate(): 0 = schedule length, 1 = cost, 2 = RU, 3 = energy
    static final int[] METRIC = {3, 1, 2, 0};
    static final String[] METRIC_NAME = {"Energy", "Cost", "RU", "Schedule length"};

    public static void main(String[] args) {
        Model model = new Model(500, 40, 1L);
        double[][][] res = new double[NAMES.length][SEEDS][4];

        for (int k = 0; k < NAMES.length; k++) {
            for (int s = 0; s < SEEDS; s++) {
                int[] a = Experiment.run(NAMES[k], model, 2001L + s);
                res[k][s] = model.evaluate(a);
            }
            System.out.println("Finished evaluations for: " + NAMES[k]);
        }

        System.out.println("\nEWOA vs Benchmark Algorithms (500 tasks, 40 VMs, " + SEEDS + " seeds):");

        for (int mi = 0; mi < METRIC.length; mi++) {
            int idx = METRIC[mi];
            boolean higherBetter = (idx == 2); // Only Resource Utilization (RU) is higher-is-better
            System.out.println("\n--- " + METRIC_NAME[mi] + " ---");

            double[] e = column(res[0], idx); // EWOA results

            for (int k = 1; k < NAMES.length; k++) {
                double[] o = column(res[k], idx); // Baseline algorithm results
                double p = wilcoxonP(e, o);
                double me = mean(e);
                double mo = mean(o);

                String verdict;
                if (p >= 0.05) {
                    verdict = "no significant difference";
                } else {
                    boolean ewoaIsBetter = higherBetter ? (me > mo) : (me < mo);
                    verdict = ewoaIsBetter ? "EWOA significantly BETTER" : "EWOA significantly WORSE";
                }

                System.out.printf("EWOA vs %-5s | mean EWOA=%-8.2f | mean %-5s=%-8.2f | p=%-6.4f | %s\n",
                        NAMES[k], me, NAMES[k], mo, p, verdict);
            }
        }
    }

    static double[] column(double[][] r, int idx) {
        double[] c = new double[r.length];
        for (int i = 0; i < r.length; i++) {
            c[i] = r[i][idx];
        }
        return c;
    }

    static double mean(double[] x) {
        double s = 0;
        for (double v : x) {
            s += v;
        }
        return s / x.length;
    }

    // Two-sided Wilcoxon signed-rank test, normal approximation (returns p-value)
    public static double wilcoxonP(double[] x, double[] y) {
        int cnt = 0;
        double[] d = new double[x.length];

        for (int i = 0; i < x.length; i++) {
            double diff = x[i] - y[i];
            if (diff != 0) {
                d[cnt++] = diff; // Drop zero differences
            }
        }

        int n = cnt;
        if (n < 1) return 1.0;

        double[] abs = new double[n];
        for (int i = 0; i < n; i++) {
            abs[i] = Math.abs(d[i]);
        }

        // Compute average ranks for tied values
        double[] rank = new double[n];
        for (int i = 0; i < n; i++) {
            int less = 0, equal = 0;
            for (int j = 0; j < n; j++) {
                if (abs[j] < abs[i]) less++;
                else if (abs[j] == abs[i]) equal++;
            }
            rank[i] = less + (equal + 1) / 2.0;
        }

        double wPlus = 0, wMinus = 0;
        for (int i = 0; i < n; i++) {
            if (d[i] > 0) wPlus += rank[i];
            else wMinus += rank[i];
        }

        double w = Math.min(wPlus, wMinus);
        double mu = n * (n + 1.0) / 4.0;
        double sd = Math.sqrt(n * (n + 1.0) * (2.0 * n + 1.0) / 24.0);

        if (sd == 0) return 1.0;

        // Continuity correction towards mean
        double z = Math.abs(w - mu) - 0.5;
        if (z < 0) z = 0;
        z = z / sd;

        double p = 2.0 * (1.0 - normalCdf(z));
        return Math.min(1.0, Math.max(0.0, p));
    }

    // Standard normal CDF (Abramowitz & Stegun error function approximation)
    static double normalCdf(double z) {
        z = Math.abs(z);
        double t = 1.0 / (1.0 + 0.2316419 * z);
        double poly = t * (0.319381530 + t * (-0.356563782 + t * (1.781477937 + t * (-1.821255978 + t * 1.330274429))));
        double phi = (1.0 / Math.sqrt(2.0 * Math.PI)) * Math.exp(-0.5 * z * z);
        return 1.0 - phi * poly;
    }
}