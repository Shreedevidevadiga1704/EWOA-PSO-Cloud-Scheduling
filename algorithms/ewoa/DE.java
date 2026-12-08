package ewoa;

import java.util.Random;

/**
 * Standalone Differential Evolution (Storn & Price, 1997), DE/rand/1/bin,
 * for task-to-VM scheduling.
 *
 * Encoding: same as EWOA (floor(x[d]) = VM of task d).
 *   mutation : donor = X_r1 + F * (X_r2 - X_r3)
 *   crossover: binomial, rate CR, one task always taken from the donor
 *   selection: greedy, the trial replaces the parent only if it is not worse
 * Fitness evaluations: population at start + population per iteration (same as EWOA).
 */
public class DE extends Common {

    static final double F = 0.5;   // differential weight
    static final double CR = 0.9;  // crossover rate

    public DE(Model model) {
        super(model);
    }

    int[] decode(double[] pos) {
        int[] a = new int[n];
        for (int i = 0; i < n; i++) {
            a[i] = Math.max(0, Math.min(m - 1, (int) Math.floor(pos[i])));
        }
        return a;
    }

    public int[] run(int pop, int maxIter, long seed) {
        if (pop < 4) throw new IllegalArgumentException("DE needs at least 4 individuals.");

        Random rnd = new Random(seed);
        double hi = m - 1e-9;

        double[][] X = new double[pop][n];
        double[] fit = new double[pop];
        double[] best = null;
        double bestFit = Double.MAX_VALUE;

        for (int i = 0; i < pop; i++) {
            for (int d = 0; d < n; d++) {
                X[i][d] = rnd.nextDouble() * m;
            }
            fit[i] = fitness(decode(X[i]));
            if (fit[i] < bestFit) {
                bestFit = fit[i];
                best = X[i].clone();
            }
        }

        for (int t = 0; t < maxIter; t++) {
            for (int i = 0; i < pop; i++) {
                // three different individuals, all different from i
                int r1, r2, r3;
                do { r1 = rnd.nextInt(pop); } while (r1 == i);
                do { r2 = rnd.nextInt(pop); } while (r2 == i || r2 == r1);
                do { r3 = rnd.nextInt(pop); } while (r3 == i || r3 == r1 || r3 == r2);

                double[] trial = X[i].clone();
                int jRand = rnd.nextInt(n);
                for (int d = 0; d < n; d++) {
                    if (d == jRand || rnd.nextDouble() < CR) {
                    	double v = X[i][d] + F * (best[d] - X[i][d]) + F * (X[r1][d] - X[r2][d]);
                        trial[d] = Math.max(0, Math.min(hi, v));
                    }
                }

                double f = fitness(decode(trial));
                if (f <= fit[i]) {          // greedy selection
                    X[i] = trial;
                    fit[i] = f;
                    if (f < bestFit) {
                        bestFit = f;
                        best = trial.clone();
                    }
                }
            }
        }

        return decode(best);
    }
}