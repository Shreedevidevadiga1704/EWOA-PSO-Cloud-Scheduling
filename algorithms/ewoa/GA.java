package ewoa;

import java.util.Random;

public class GA extends Common {
    static final double PC = 0.8;  // Crossover probability
    static final double PM = 0.01; // Mutation probability

    public GA(Model model) {
        super(model);
    }

    public int[] run(int pop, int maxIter, long seed) {
        Random rnd = new Random(seed);
        int[][] P = new int[pop][n];
        double[] fit = new double[pop];

        int[] globalBest = null;
        double globalBestFit = Double.MAX_VALUE;

        // Initialize population randomly
        for (int i = 0; i < pop; i++) {
            for (int d = 0; d < n; d++) {
                P[i][d] = rnd.nextInt(m);
            }
            fit[i] = fitness(P[i]);
            if (fit[i] < globalBestFit) {
                globalBestFit = fit[i];
                globalBest = P[i].clone();
            }
        }

        // Evolutionary Loop
        for (int t = 0; t < maxIter; t++) {
            // Find current generation best for elitism
            int bi = 0;
            for (int i = 1; i < pop; i++) {
                if (fit[i] < fit[bi]) bi = i;
            }

            int[][] Q = new int[pop][n];
            Q[0] = P[bi].clone(); // Elitism: keep best chromosome

            // Generate offspring
            for (int k = 1; k < pop; k++) {
                int[] p1 = P[tournament(fit, rnd)];
                int[] p2 = P[tournament(fit, rnd)];
                int[] c = p1.clone();

                // Uniform Crossover
                if (rnd.nextDouble() < PC) {
                    for (int d = 0; d < n; d++) {
                        if (rnd.nextBoolean()) {
                            c[d] = p2[d];
                        }
                    }
                }

                // Uniform Mutation
                for (int d = 0; d < n; d++) {
                    if (rnd.nextDouble() < PM) {
                        c[d] = rnd.nextInt(m);
                    }
                }

                Q[k] = c;
            }

            P = Q;

            // Evaluate new generation & update global best
            for (int i = 0; i < pop; i++) {
                fit[i] = fitness(P[i]);
                if (fit[i] < globalBestFit) {
                    globalBestFit = fit[i];
                    globalBest = P[i].clone();
                }
            }
        }

        return globalBest;
    }

    // Binary Tournament Selection
    int tournament(double[] fit, Random rnd) {
        int a = rnd.nextInt(fit.length);
        int b = rnd.nextInt(fit.length);
        return fit[a] < fit[b] ? a : b;
    }
}