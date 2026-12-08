package ewoa;

/**
 * EWOA-ABC: employed bees = EWOA move with greedy acceptance,
 * onlooker = partner chosen by fitness roulette,
 * scout = a whale stuck for LIMIT tries restarts near the best schedule.
 */
public class EWOAABC extends HybridBase {

    static final int LIMIT = 20;
    static final double SCOUT_KEEP = 0.9;

    public EWOAABC(Model model) {
        super(model);
    }

    @Override
    public int[] run(int whales, int maxIter, long seed) {
        initPopulation(whales, maxIter, seed);
        int[] trials = new int[whales];

        for (int t = 0; t < maxIter; t++) {
            double a = controlA(t);
            double[] mm = minMaxFitness();

            double[] prob = new double[whales];
            double sum = 0;
            for (int i = 0; i < whales; i++) {
                prob[i] = 1.0 / (1.0 + fit[i]);
                sum += prob[i];
            }

            for (int i = 0; i < whales; i++) {
                double[] xn;
                boolean scout = trials[i] >= LIMIT;

                if (scout) {
                    xn = new double[n];
                    for (int d = 0; d < n; d++) {
                        xn[d] = (rnd.nextDouble() < SCOUT_KEEP) ? best[d] : rnd.nextDouble() * m;
                    }
                    clip(xn);
                } else {
                    int partner = roulette(prob, sum);
                    xn = ewoaMove(i, a, mm[0], mm[1], partner);
                }

                double f = evaluate(xn);
                if (scout) {
                    X[i] = xn;
                    fit[i] = f;
                    trials[i] = 0;
                } else if (f <= fit[i]) {
                    if (f < fit[i]) trials[i] = 0; else trials[i]++;
                    X[i] = xn;
                    fit[i] = f;
                } else {
                    trials[i]++;
                }
            }
        }
        return decode(best);
    }

    private int roulette(double[] prob, double sum) {
        double r = rnd.nextDouble() * sum, acc = 0;
        for (int i = 0; i < prob.length; i++) {
            acc += prob[i];
            if (r <= acc) return i;
        }
        return prob.length - 1;
    }
}