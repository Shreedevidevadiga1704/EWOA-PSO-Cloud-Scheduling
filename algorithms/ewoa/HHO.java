package ewoa;

import java.util.Random;

public class HHO extends Common {
    static final double BETA = 1.5;

    public HHO(Model model) {
        super(model);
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

    static double clamp(double v, double hi) {
        return Math.max(0, Math.min(hi, v));
    }

    // Mantegna's Levy distribution step generator
    static double levy(Random rnd) {
        double u = rnd.nextGaussian() * EWOA.SIGMA_U;
        double v = rnd.nextGaussian();
        return 0.01 * u / Math.pow(Math.abs(v) + 1e-12, 1.0 / BETA);
    }

    public int[] run(int hawks, int maxIter, long seed) {
        Random rnd = new Random(seed);
        double hi = m - 1e-9;

        double[][] X = new double[hawks][n];
        double[] f = new double[hawks];
        double[] rabbit = null;
        double rabbitFit = Double.MAX_VALUE;

        // Initialize population randomly
        for (int i = 0; i < hawks; i++) {
            for (int d = 0; d < n; d++) {
                X[i][d] = rnd.nextDouble() * m;
            }
            f[i] = fit(X[i]);
            if (f[i] < rabbitFit) {
                rabbitFit = f[i];
                rabbit = X[i].clone();
            }
        }

        // Main Iteration Loop
        for (int t = 0; t < maxIter; t++) {
            // Compute mean location of hawks
            double[] mean = new double[n];
            for (int d = 0; d < n; d++) {
                double sum = 0.0;
                for (int i = 0; i < hawks; i++) {
                    sum += X[i][d];
                }
                mean[d] = sum / hawks;
            }

            for (int i = 0; i < hawks; i++) {
                double E0 = 2.0 * rnd.nextDouble() - 1.0; // [-1, 1]
                double E = 2.0 * E0 * (1.0 - (double) t / maxIter); // Escaping energy
                double[] xn = new double[n];

                // Phase 1: Exploration (|E| >= 1)
                if (Math.abs(E) >= 1.0) {
                    double q = rnd.nextDouble();
                    if (q >= 0.5) {
                        double[] xr = X[rnd.nextInt(hawks)];
                        for (int d = 0; d < n; d++) {
                            xn[d] = xr[d] - rnd.nextDouble() * Math.abs(xr[d] - 2.0 * rnd.nextDouble() * X[i][d]);
                        }
                    } else {
                        for (int d = 0; d < n; d++) {
                            xn[d] = (rabbit[d] - mean[d]) - rnd.nextDouble() * ((hi - 0) * rnd.nextDouble() + 0);
                        }
                    }
                } 
                // Phase 2: Exploitation (|E| < 1)
                else {
                    double r = rnd.nextDouble();
                    double J = 2.0 * (1.0 - rnd.nextDouble()); // Random jump strength

                    // Soft Besiege (r >= 0.5, |E| >= 0.5)
                    if (r >= 0.5 && Math.abs(E) >= 0.5) {
                        for (int d = 0; d < n; d++) {
                            double deltaX = rabbit[d] - X[i][d];
                            xn[d] = deltaX - E * Math.abs(J * rabbit[d] - X[i][d]);
                        }
                    } 
                    // Hard Besiege (r >= 0.5, |E| < 0.5)
                    else if (r >= 0.5 && Math.abs(E) < 0.5) {
                        for (int d = 0; d < n; d++) {
                            double deltaX = rabbit[d] - X[i][d];
                            xn[d] = rabbit[d] - E * Math.abs(deltaX);
                        }
                    } 
                    // Rapid Dives / Soft/Hard Besiege with Levy flight (r < 0.5)
                    else {
                        double[] y = new double[n];
                        double[] z = new double[n];

                        for (int d = 0; d < n; d++) {
                            y[d] = clamp(rabbit[d] - E * Math.abs(J * rabbit[d] - X[i][d]), hi);
                            z[d] = clamp(y[d] + rnd.nextDouble() * levy(rnd), hi);
                        }

                        if (fit(y) < f[i]) {
                            xn = y;
                        } else if (fit(z) < f[i]) {
                            xn = z;
                        } else {
                            xn = X[i].clone();
                        }
                    }
                }

                // Boundary clipping
                for (int d = 0; d < n; d++) {
                    xn[d] = clamp(xn[d], hi);
                }
                X[i] = xn;
            }

            // Update fitness and rabbit best
            for (int i = 0; i < hawks; i++) {
                f[i] = fit(X[i]);
                if (f[i] < rabbitFit) {
                    rabbitFit = f[i];
                    rabbit = X[i].clone();
                }
            }
        }

        return decode(rabbit);
    }
}