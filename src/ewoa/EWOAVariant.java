package ewoa;

import java.util.Random;

public class EWOAVariant extends Common {
    final boolean useLevy;
    final boolean useCross;
    static final double B = 1.0;

    public EWOAVariant(Model model, boolean useLevy, boolean useCross) {
        super(model);
        this.useLevy = useLevy;
        this.useCross = useCross;
    }

    int[] decode(double[] pos) {
        int[] a = new int[n];
        for (int i = 0; i < n; i++) {
            a[i] = Math.max(0, Math.min(m - 1, (int) Math.floor(pos[i])));
        }
        return a;
    }

    double fit(double[] pos) {
        return fitness(decode(pos));
    }

    public int[] run(int whales, int maxIter, long seed) {
        Random rnd = new Random(seed);
        double hi = m - 1e-9;

        double[][] X = new double[whales][n];
        double[] fit = new double[whales];
        double[] best = null;
        double bestFit = Double.MAX_VALUE;

        // Initialize population
        for (int i = 0; i < whales; i++) {
            for (int d = 0; d < n; d++) {
                X[i][d] = rnd.nextDouble() * m;
            }
            fit[i] = fit(X[i]);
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
                double A = 2.0 * a * rnd.nextDouble() - a;
                double C = 2.0 * rnd.nextDouble();
                double p = rnd.nextDouble();
                double[] xn = new double[n];

                if (p < 0.5) {
                    if (Math.abs(A) < 1) {
                        // Encircling prey: Eq. 7
                        for (int d = 0; d < n; d++) {
                            double D = Math.abs(C * best[d] - X[i][d]);
                            xn[d] = best[d] - A * D;
                        }
                    } else if (useLevy) {
                        // Eq. 13: Levy Flight Enhanced Exploration
                        double[] xr = X[rnd.nextInt(whales)];
                        for (int d = 0; d < n; d++) {
                            double sgn = (rnd.nextDouble() < 0.5) ? -1.0 : 1.0;
                            double step = EWOA.levy(rnd);
                            double distance = Math.abs(xr[d] - X[i][d]);
                            xn[d] = xr[d] + EWOA.A0 * distance * sgn * step;
                        }
                    } else {
                        // Standard WOA Exploration: Eq. 11
                        double[] xr = X[rnd.nextInt(whales)];
                        for (int d = 0; d < n; d++) {
                            double D = Math.abs(C * xr[d] - X[i][d]);
                            xn[d] = xr[d] - A * D;
                        }
                    }
                } else {
                    // Spiral position update: Eq. 10 with random l in [-1, 1]
                	double l = rnd.nextDouble();
                    for (int d = 0; d < n; d++) {
                        double distanceToBest = Math.abs(best[d] - X[i][d]);
                        xn[d] = distanceToBest * Math.exp(B * l) * Math.cos(2.0 * Math.PI * l) + best[d];
                    }
                }

                // Adaptive Crossover Feature (Optional via ablation toggle)
                if (useCross) {
                    double rel = (fMax - fMin > 1e-12) ? (fit[i] - fMin) / (fMax - fMin) : 0.0;
                    double pc = EWOA.PC_MIN + (EWOA.PC_MAX - EWOA.PC_MIN) * rel;
                    for (int d = 0; d < n; d++) {
                        if (rnd.nextDouble() < pc) {
                            xn[d] = best[d];
                        }
                    }
                }

                // Boundary checking
                for (int d = 0; d < n; d++) {
                    xn[d] = Math.max(0, Math.min(hi, xn[d]));
                }
                X[i] = xn;
            }

            // Update fitness values & global best
            for (int i = 0; i < whales; i++) {
                fit[i] = fit(X[i]);
                if (fit[i] < bestFit) {
                    bestFit = fit[i];
                    best = X[i].clone();
                }
            }
        }

        return decode(best);
    }
}