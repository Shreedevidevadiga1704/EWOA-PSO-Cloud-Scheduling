package ewoa;

import java.util.Random;

/** Standalone Grey Wolf Optimizer for task-to-VM scheduling. */
public class GWO {

    final Model model;
    final Common common;
    final int n, m;

    public GWO(Model model) {
        this.model = model;
        this.common = new Common(model);
        this.n = model.taskLength.length;
        this.m = model.vmMips.length;
    }

    int[] decode(double[] pos) {
        int[] a = new int[n];
        for (int i = 0; i < n; i++) {
            a[i] = Math.max(0, Math.min(m - 1, (int) Math.floor(pos[i])));
        }
        return a;
    }

    private static double leaderStep(double leader, double x, double a, Random rnd) {
        double A = 2.0 * a * rnd.nextDouble() - a;
        double C = 2.0 * rnd.nextDouble();
        double D = Math.abs(C * leader - x);
        return leader - A * D;
    }

    public int[] run(int wolves, int maxIter, long seed) {
        if (wolves < 3) throw new IllegalArgumentException("Need at least 3 wolves.");

        Random rnd = new Random(seed);
        double hi = m - 1e-9;

        double[][] X = new double[wolves][n];
        double[] fit = new double[wolves];
        double[] best = null;
        double bestFit = Double.MAX_VALUE;

        for (int i = 0; i < wolves; i++) {
            for (int d = 0; d < n; d++) X[i][d] = rnd.nextDouble() * m;
            fit[i] = common.fitness(decode(X[i]));
            if (fit[i] < bestFit) { bestFit = fit[i]; best = X[i].clone(); }
        }

        for (int t = 0; t < maxIter; t++) {
            double a = 2.0 - 2.0 * t / maxIter;

            int ia = -1, ib = -1, id = -1;
            for (int i = 0; i < wolves; i++) {
                if (ia < 0 || fit[i] < fit[ia]) { id = ib; ib = ia; ia = i; }
                else if (ib < 0 || fit[i] < fit[ib]) { id = ib; ib = i; }
                else if (id < 0 || fit[i] < fit[id]) { id = i; }
            }
            double[] alpha = X[ia].clone();
            double[] beta  = X[ib].clone();
            double[] delta = X[id].clone();

            for (int i = 0; i < wolves; i++) {
                double[] xn = new double[n];
                for (int d = 0; d < n; d++) {
                    double x1 = leaderStep(alpha[d], X[i][d], a, rnd);
                    double x2 = leaderStep(beta[d],  X[i][d], a, rnd);
                    double x3 = leaderStep(delta[d], X[i][d], a, rnd);
                    xn[d] = Math.max(0, Math.min(hi, (x1 + x2 + x3) / 3.0));
                }
                X[i] = xn;
            }

            for (int i = 0; i < wolves; i++) {
                fit[i] = common.fitness(decode(X[i]));
                if (fit[i] < bestFit) { bestFit = fit[i]; best = X[i].clone(); }
            }
        }
        return decode(best);
    }
}