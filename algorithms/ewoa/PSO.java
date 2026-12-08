package ewoa;

import java.util.Random;

/**
 * Standalone Particle Swarm Optimization (Kennedy & Eberhart, 1995)
 * for task-to-VM scheduling.
 *
 * Encoding: same as EWOA. A particle is a vector of n real numbers in [0, m);
 * floor(x[d]) is the VM that runs task d.
 *
 *   v = w*v + c1*r1*(pbest - x) + c2*r2*(gbest - x)
 *   x = x + v
 *
 * Inertia weight w falls linearly from W_MAX to W_MIN.
 * Fitness evaluations: particles at start + particles per iteration (same as EWOA).
 */
public class PSO extends Common {

    static final double W_MAX = 0.9;
    static final double W_MIN = 0.4;
    static final double C1 = 1.5;          // cognitive factor (own best)
    static final double C2 = 1.5;          // social factor (swarm best)
    static final double V_MAX_RATIO = 0.2; // max |velocity| as a share of the VM range

    public PSO(Model model) {
        super(model);
    }

    int[] decode(double[] pos) {
        int[] a = new int[n];
        for (int i = 0; i < n; i++) {
            a[i] = Math.max(0, Math.min(m - 1, (int) Math.floor(pos[i])));
        }
        return a;
    }

    public int[] run(int particles, int maxIter, long seed) {
        Random rnd = new Random(seed);
        double hi = m - 1e-9;
        double vMax = V_MAX_RATIO * m;

        double[][] X = new double[particles][n];
        double[][] V = new double[particles][n];
        double[][] pBest = new double[particles][];
        double[] pBestFit = new double[particles];
        double[] gBest = null;
        double gBestFit = Double.MAX_VALUE;

        // Random initial swarm, zero velocity
        for (int i = 0; i < particles; i++) {
            for (int d = 0; d < n; d++) {
                X[i][d] = rnd.nextDouble() * m;
            }
            pBest[i] = X[i].clone();
            pBestFit[i] = fitness(decode(X[i]));
            if (pBestFit[i] < gBestFit) {
                gBestFit = pBestFit[i];
                gBest = X[i].clone();
            }
        }

        for (int t = 0; t < maxIter; t++) {
            double w = W_MAX - (W_MAX - W_MIN) * t / maxIter;

            // Move every particle
            for (int i = 0; i < particles; i++) {
                for (int d = 0; d < n; d++) {
                    double r1 = rnd.nextDouble(), r2 = rnd.nextDouble();
                    double v = w * V[i][d]
                             + C1 * r1 * (pBest[i][d] - X[i][d])
                             + C2 * r2 * (gBest[d] - X[i][d]);
                    v = Math.max(-vMax, Math.min(vMax, v));
                    V[i][d] = v;
                    X[i][d] = Math.max(0, Math.min(hi, X[i][d] + v));
                }
            }

            // Evaluate and update personal / global best
            for (int i = 0; i < particles; i++) {
                double f = fitness(decode(X[i]));
                if (f < pBestFit[i]) {
                    pBestFit[i] = f;
                    pBest[i] = X[i].clone();
                }
                if (f < gBestFit) {
                    gBestFit = f;
                    gBest = X[i].clone();
                }
            }
        }

        return decode(gBest);
    }
}