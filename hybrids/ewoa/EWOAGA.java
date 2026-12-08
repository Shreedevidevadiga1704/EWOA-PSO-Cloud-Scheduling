package ewoa;

/**
 * EWOA-GA: the better half of the whales uses the EWOA update,
 * the worse half is replaced by GA children (tournament, uniform
 * crossover, uniform mutation).
 */
public class EWOAGA extends HybridBase {

    static final double PC = 0.8;
    static final double PM = 0.01;
    static final double ELITE_RATIO = 0.5;

    public EWOAGA(Model model) {
        super(model);
    }

    @Override
    public int[] run(int whales, int maxIter, long seed) {
        initPopulation(whales, maxIter, seed);
        int eliteCount = Math.max(1, (int) Math.round(whales * ELITE_RATIO));

        for (int t = 0; t < maxIter; t++) {
            double a = controlA(t);
            double[] mm = minMaxFitness();
            Integer[] order = rankOrder();
            double[][] newX = new double[whales][];

            for (int r = 0; r < eliteCount; r++) {
                int i = order[r];
                newX[i] = ewoaMove(i, a, mm[0], mm[1], randomWhale());
            }

            for (int r = eliteCount; r < whales; r++) {
                int i = order[r];
                double[] p1 = X[tournament()];
                double[] p2 = X[tournament()];
                double[] child = p1.clone();
                if (rnd.nextDouble() < PC) {
                    for (int d = 0; d < n; d++) {
                        if (rnd.nextBoolean()) child[d] = p2[d];
                    }
                }
                for (int d = 0; d < n; d++) {
                    if (rnd.nextDouble() < PM) child[d] = rnd.nextDouble() * m;
                }
                clip(child);
                newX[i] = child;
            }

            for (int i = 0; i < whales; i++) {
                X[i] = newX[i];
                fit[i] = evaluate(X[i]);
            }
        }
        return decode(best);
    }

    private int tournament() {
        int p = rnd.nextInt(whales);
        int q = rnd.nextInt(whales);
        return fit[p] < fit[q] ? p : q;
    }
}