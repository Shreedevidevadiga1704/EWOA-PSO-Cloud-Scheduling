package ewoa;

import java.util.Random;

public class WOA {
    static final double B = 1.0; // Logarithmic spiral shape constant

    final Model model;
    final Common common;
    final int n, m;

    public WOA(Model model) {
        this.model = model;
        this.common = new Common(model); // Use shared normalized fitness evaluator
        this.n = model.taskLength.length;
        this.m = model.vmMips.length;
    }

    // Convert continuous position vector to discrete VM indices
    int[] decode(double[] pos) {
        int[] a = new int[n];
        for (int i = 0; i < n; i++) {
            a[i] = Math.max(0, Math.min(m - 1, (int) Math.floor(pos[i])));
        }
        return a;
    }

    public int[] run(int whales, int maxIter, long seed) {
        Random rnd = new Random(seed);
        double hi = m - 1e-9;
        
        // Population position vectors
        double[][] X = new double[whales][n];
        double[] best = null;
        double bestFit = Double.MAX_VALUE;

        // Initialize population randomly within [0, m)
        for (int i = 0; i < whales; i++) {
            for (int d = 0; d < n; d++) {
                X[i][d] = rnd.nextDouble() * m;
            }
            double f = common.fitness(decode(X[i]));
            if (f < bestFit) {
                bestFit = f;
                best = X[i].clone();
            }
        }

        // Main Iteration Loop
        for (int t = 0; t < maxIter; t++) {
            // Parameter 'a' linearly decreases from 2 to 0: Eq. 8
            double a_param = 2.0 - 2.0 * t / maxIter;

            for (int i = 0; i < whales; i++) {
                double r1 = rnd.nextDouble();
                double r2 = rnd.nextDouble();

                double A = 2.0 * a_param * r1 - a_param; // Eq. 8
                double C = 2.0 * r2;                     // Eq. 9

                double p = rnd.nextDouble(); // Random switch probability
                double[] xn = new double[n];

                if (p < 0.5) {
                    if (Math.abs(A) < 1) {
                        // Eq. 7: Encircling prey (Exploitation)
                        for (int d = 0; d < n; d++) {
                            double D = Math.abs(C * best[d] - X[i][d]);
                            xn[d] = best[d] - A * D;
                        }
                    } else {
                        // Eq. 11: Random search for prey (Exploration)
                        double[] xr = X[rnd.nextInt(whales)];
                        for (int d = 0; d < n; d++) {
                            double D = Math.abs(C * xr[d] - X[i][d]);
                            xn[d] = xr[d] - A * D;
                        }
                    }
                } else {
                    // Eq. 10: Spiral bubble-net attack
                    // l is a random number in [-1, 1]
                	double l = rnd.nextDouble();
                    for (int d = 0; d < n; d++) {
                        double distanceToBest = Math.abs(best[d] - X[i][d]);
                        xn[d] = distanceToBest * Math.exp(B * l) * Math.cos(2.0 * Math.PI * l) + best[d];
                    }
                }

                // Bound checking and update position
                for (int d = 0; d < n; d++) {
                    xn[d] = Math.max(0, Math.min(hi, xn[d]));
                }
                X[i] = xn;
            }

            // Evaluate population fitness
            for (int i = 0; i < whales; i++) {
                double f = common.fitness(decode(X[i]));
                if (f < bestFit) {
                    bestFit = f;
                    best = X[i].clone();
                }
            }
        }

        return decode(best);
    }
}