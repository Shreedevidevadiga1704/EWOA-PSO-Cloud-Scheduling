package ewoa;

import java.util.Random;

/**
 * Shared base class for every EWOA hybrid.
 * Holds the whale population and ONE copy of the EWOA position update
 * (Eq. 7 encircling, Eq. 13 Levy exploration, Eq. 10 spiral, adaptive crossover),
 * written exactly as in EWOA.java. Each hybrid only adds the part from the
 * second algorithm.
 *
 * Fair comparison: same population, same iterations, and the same number of
 * fitness evaluations as EWOA (whales at start + whales per iteration).
 */
public abstract class HybridBase extends EWOA {

    protected Random rnd;
    protected double hi;
    protected int whales;
    protected int maxIter;

    protected double[][] X;
    protected double[] fit;
    protected double[] best;
    protected double bestFit = Double.MAX_VALUE;
    protected long evaluations = 0;

    public HybridBase(Model model) {
        super(model);
    }

    protected void initPopulation(int whales, int maxIter, long seed) {
        if (whales < 3 || maxIter <= 0 || n <= 0 || m <= 0) {
            throw new IllegalArgumentException(
                "Need at least 3 whales and positive iterations, tasks and VMs.");
        }
        this.whales = whales;
        this.maxIter = maxIter;
        this.rnd = new Random(seed);
        this.hi = m - 1e-9;
        this.X = new double[whales][n];
        this.fit = new double[whales];
        this.best = null;
        this.bestFit = Double.MAX_VALUE;
        this.evaluations = 0;

        for (int i = 0; i < whales; i++) {
            for (int d = 0; d < n; d++) {
                X[i][d] = rnd.nextDouble() * m;
            }
            fit[i] = evaluate(X[i]);
        }
    }

    protected double evaluate(double[] pos) {
        evaluations++;
        double f = common.fitness(decode(pos));
        if (f < bestFit) {
            bestFit = f;
            best = pos.clone();
        }
        return f;
    }

    protected double controlA(int t) {
        return 2.0 - 2.0 * t / maxIter;
    }

    protected double[] minMaxFitness() {
        double fMin = Double.MAX_VALUE, fMax = -Double.MAX_VALUE;
        for (double f : fit) {
            fMin = Math.min(fMin, f);
            fMax = Math.max(fMax, f);
        }
        return new double[] {fMin, fMax};
    }

    protected int randomWhale() {
        return rnd.nextInt(whales);
    }

    /** One EWOA move for whale i. partner = whale used in the Levy step. */
    protected double[] ewoaMove(int i, double a, double fMin, double fMax, int partner) {
        double A = 2.0 * a * rnd.nextDouble() - a;
        double C = 2.0 * rnd.nextDouble();
        double p = rnd.nextDouble();
        double[] xn = new double[n];

        if (p < 0.5) {
            if (Math.abs(A) < 1) {
                for (int d = 0; d < n; d++) {
                    double D = Math.abs(C * best[d] - X[i][d]);
                    xn[d] = best[d] - A * D;
                }
            } else {
                double[] xr = X[partner];
                for (int d = 0; d < n; d++) {
                    double sgn = (rnd.nextDouble() < 0.5) ? -1.0 : 1.0;
                    double step = levy(rnd);
                    double distance = Math.abs(xr[d] - X[i][d]);
                    xn[d] = xr[d] + A0 * distance * sgn * step;
                }
            }
        } else {
            double l = rnd.nextDouble();
            for (int d = 0; d < n; d++) {
                double distanceToBest = Math.abs(best[d] - X[i][d]);
                xn[d] = distanceToBest * Math.exp(B * l)
                        * Math.cos(2.0 * Math.PI * l) + best[d];
            }
        }

        adaptiveCrossover(xn, fit[i], fMin, fMax);
        clip(xn);
        return xn;
    }

    protected void adaptiveCrossover(double[] xn, double f, double fMin, double fMax) {
        double rel = (fMax - fMin > 1e-12) ? (f - fMin) / (fMax - fMin) : 0.0;
        double pc = PC_MIN + (PC_MAX - PC_MIN) * rel;
        for (int d = 0; d < n; d++) {
            if (rnd.nextDouble() < pc) {
                xn[d] = best[d];
            }
        }
    }

    protected void clip(double[] x) {
        for (int d = 0; d < n; d++) {
            x[d] = Math.max(0, Math.min(hi, x[d]));
        }
    }

    protected Integer[] rankOrder() {
        Integer[] idx = new Integer[whales];
        for (int i = 0; i < whales; i++) idx[i] = i;
        java.util.Arrays.sort(idx, (p, q) -> Double.compare(fit[p], fit[q]));
        return idx;
    }

    public long getEvaluations() {
        return evaluations;
    }

    @Override
    public abstract int[] run(int whales, int maxIter, long seed);
}