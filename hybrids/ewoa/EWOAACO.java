package ewoa;

/**
 * EWOA-ACO: after each EWOA move, some tasks re-choose their VM like an ant,
 * using a pheromone matrix learned from the best schedules.
 */
public class EWOAACO extends HybridBase {

    static final double ALPHA = 1.0;
    static final double BETA = 1.0;
    static final double RHO = 0.1;
    static final double TAU_MIN = 0.1;
    static final double TAU_MAX = 10.0;
    static final double P_ANT_MIN = 0.02;
    static final double P_ANT_MAX = 0.20;

    public EWOAACO(Model model) {
        super(model);
    }

    @Override
    public int[] run(int whales, int maxIter, long seed) {
        initPopulation(whales, maxIter, seed);

        double[][] tau = new double[n][m];
        double[] etaPow = new double[m];
        for (int i = 0; i < n; i++) {
            for (int j = 0; j < m; j++) tau[i][j] = 1.0;
        }
        for (int j = 0; j < m; j++) {
            etaPow[j] = Math.pow(model.vmMips[j], BETA);
        }
        depositPheromone(tau, best, bestFit);

        double[] w = new double[m];

        for (int t = 0; t < maxIter; t++) {
            double a = controlA(t);
            double[] mm = minMaxFitness();
            double[][] newX = new double[whales][];

            for (int i = 0; i < whales; i++) {
                double[] xn = ewoaMove(i, a, mm[0], mm[1], randomWhale());

                double rel = (mm[1] - mm[0] > 1e-12) ? (fit[i] - mm[0]) / (mm[1] - mm[0]) : 0.0;
                double pAnt = P_ANT_MIN + (P_ANT_MAX - P_ANT_MIN) * rel;

                for (int d = 0; d < n; d++) {
                    if (rnd.nextDouble() >= pAnt) continue;
                    double sum = 0.0;
                    for (int j = 0; j < m; j++) {
                        w[j] = Math.pow(tau[d][j], ALPHA) * etaPow[j];
                        sum += w[j];
                    }
                    double r = rnd.nextDouble() * sum, acc = 0.0;
                    int pick = m - 1;
                    for (int j = 0; j < m; j++) {
                        acc += w[j];
                        if (r <= acc) { pick = j; break; }
                    }
                    xn[d] = pick + rnd.nextDouble() * 0.999;
                }
                clip(xn);
                newX[i] = xn;
            }

            int iterBest = 0;
            for (int i = 0; i < whales; i++) {
                X[i] = newX[i];
                fit[i] = evaluate(X[i]);
                if (fit[i] < fit[iterBest]) iterBest = i;
            }

            for (int d = 0; d < n; d++) {
                for (int j = 0; j < m; j++) {
                    tau[d][j] = Math.max(TAU_MIN, tau[d][j] * (1.0 - RHO));
                }
            }
            depositPheromone(tau, X[iterBest], fit[iterBest]);
            depositPheromone(tau, best, bestFit);
        }
        return decode(best);
    }

    private void depositPheromone(double[][] tau, double[] pos, double f) {
        int[] a = decode(pos);
        double amount = 1.0 / (f + 1e-12);
        for (int d = 0; d < n; d++) {
            int j = a[d];
            tau[d][j] = Math.min(TAU_MAX, tau[d][j] + amount);
        }
    }
}