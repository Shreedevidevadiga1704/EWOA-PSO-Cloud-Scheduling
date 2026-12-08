package ewoa;

import java.util.Random;

public class EWOA {
    static final double B = 1.0;
    static final double A0 = 0.05;         // paper: a0 = 0.05
    static final double BETA = 1.5;        // paper: beta = 1.5
    static final double PC_MIN = 0.1;
    static final double PC_MAX = 0.5;

    final Model model;
    final Common common;
    final int n, m;

    // Precomputed Sigma_u constant: Eq. 16
    static final double SIGMA_U = Math.pow(
        (gamma(1.0 + BETA) * Math.sin(Math.PI * BETA / 2.0)) /
        (BETA * gamma((1.0 + BETA) / 2.0) * Math.pow(2.0, (BETA - 1.0) / 2.0)),
        1.0 / BETA
    );

    public EWOA(Model model) {
        this.model = model;
        this.common = new Common(model); // Shared normalized evaluator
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

    // Lanczos approximation for Gamma function
    static double gamma(double x) {
        if (x < 0.5) return Math.PI / (Math.sin(Math.PI * x) * gamma(1.0 - x));
        x -= 1.0;
        double[] g = {
            0.99999999999980993, 676.5203681218851, -1259.1392167224028,
            771.32342877765313, -176.61502916214059, 12.507343278686905,
            -0.13857109526572012, 9.9843695780195716e-6, 1.5056327351493116e-7
        };
        double s = g[0];
        for (int i = 1; i < 9; i++) s += g[i] / (x + i);
        double t = x + 7.5;
        return Math.sqrt(2.0 * Math.PI) * Math.pow(t, x + 0.5) * Math.exp(-t) * s;
    }

    // Mantegna's algorithm for Levy flight step: Eq. 15
    static double levy(Random rnd) {
        double u = rnd.nextGaussian() * SIGMA_U;
        double v = rnd.nextGaussian(); // sigma_v = 1
        return u / Math.pow(Math.abs(v), 1.0 / BETA);
    }

    public int[] run(int whales, int maxIter, long seed) {
        Random rnd = new Random(seed);
        double hi = m - 1e-9;

        double[][] X = new double[whales][n];
        double[] fit = new double[whales];
        double[] best = null;
        double bestFit = Double.MAX_VALUE;

        // Population initialization
        for (int i = 0; i < whales; i++) {
            for (int d = 0; d < n; d++) {
                X[i][d] = rnd.nextDouble() * m;
            }
            fit[i] = common.fitness(decode(X[i]));
            if (fit[i] < bestFit) {
                bestFit = fit[i];
                best = X[i].clone();
            }
        }

        // Optimization Loop
        for (int t = 0; t < maxIter; t++) {
            double a = 2.0 - 2.0 * t / maxIter;

            double fMin = Double.MAX_VALUE, fMax = -Double.MAX_VALUE;
            for (double f : fit) {
                fMin = Math.min(fMin, f);
                fMax = Math.max(fMax, f);
            }

            for (int i = 0; i < whales; i++) {
                double A = 2.0 * a * rnd.nextDouble() - a;  // Eq. 8
                double C = 2.0 * rnd.nextDouble();          // Eq. 9
                double p = rnd.nextDouble();
                double[] xn = new double[n];

                if (p < 0.5) {
                    if (Math.abs(A) < 1) {
                        // Eq. 7: Encircling prey
                        for (int d = 0; d < n; d++) {
                            double D = Math.abs(C * best[d] - X[i][d]);
                            xn[d] = best[d] - A * D;
                        }
                    } else {
                        // Eq. 13: Levy flight enhanced exploration
                        double[] xr = X[rnd.nextInt(whales)];
                        for (int d = 0; d < n; d++) {
                            double sgn = (rnd.nextDouble() < 0.5) ? -1.0 : 1.0;
                            double step = levy(rnd);
                            double distance = Math.abs(xr[d] - X[i][d]);
                            xn[d] = xr[d] + A0 * distance * sgn * step;
                        }
                    }
                } else {
                    // Eq. 10: Spiral bubble-net attacking
                	double l = rnd.nextDouble(); // l in [-1, 1]
                    for (int d = 0; d < n; d++) {
                        double distanceToBest = Math.abs(best[d] - X[i][d]);
                        xn[d] = distanceToBest * Math.exp(B * l) * Math.cos(2.0 * Math.PI * l) + best[d];
                    }
                }

                // Adaptive Crossover with Best Whale
                double rel = (fMax - fMin > 1e-12) ? (fit[i] - fMin) / (fMax - fMin) : 0.0;
                double pc = PC_MIN + (PC_MAX - PC_MIN) * rel;
                for (int d = 0; d < n; d++) {
                    if (rnd.nextDouble() < pc) {
                        xn[d] = best[d];
                    }
                }

                // Boundary clipping
                for (int d = 0; d < n; d++) {
                    xn[d] = Math.max(0, Math.min(hi, xn[d]));
                }
                X[i] = xn;
            }

            // Update Fitness Values & Best Whale
            for (int i = 0; i < whales; i++) {
                fit[i] = common.fitness(decode(X[i]));
                if (fit[i] < bestFit) {
                    bestFit = fit[i];
                    best = X[i].clone();
                }
            }
        }

        return decode(best);
    }
}