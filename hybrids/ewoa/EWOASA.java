package ewoa;

/**
 * EWOA-SA: EWOA moves accepted by the Metropolis rule (worse moves allowed
 * with probability exp(-delta/T)), and the worst whale is replaced each
 * iteration by an SA neighbour of the best schedule.
 */
public class EWOASA extends HybridBase {

    static final double T0_RATIO = 0.05;
    static final double T_END_RATIO = 1e-4;
    static final int MOVES_MAX = 5;

    public EWOASA(Model model) {
        super(model);
    }

    @Override
    public int[] run(int whales, int maxIter, long seed) {
        initPopulation(whales, maxIter, seed);

        double meanFit = 0;
        for (double f : fit) meanFit += f;
        meanFit /= whales;
        double t0 = T0_RATIO * meanFit;
        double tEnd = T_END_RATIO * meanFit;
        double cooling = Math.pow(tEnd / t0, 1.0 / Math.max(1, maxIter - 1));
        double temp = t0;

        for (int t = 0; t < maxIter; t++) {
            double a = controlA(t);
            double[] mm = minMaxFitness();
            Integer[] order = rankOrder();
            int worst = order[whales - 1];

            int moves = Math.max(1, (int) Math.round(MOVES_MAX * (1.0 - (double) t / maxIter)));
            double[] neighbour = best.clone();
            for (int k = 0; k < moves; k++) {
                int task = rnd.nextInt(n);
                neighbour[task] = rnd.nextDouble() * m;
            }
            clip(neighbour);

            for (int i = 0; i < whales; i++) {
                if (i == worst) {
                    X[i] = neighbour;
                    fit[i] = evaluate(neighbour);
                    continue;
                }
                double[] xn = ewoaMove(i, a, mm[0], mm[1], randomWhale());
                double f = evaluate(xn);
                double delta = f - fit[i];
                if (delta <= 0 || rnd.nextDouble() < Math.exp(-delta / temp)) {
                    X[i] = xn;
                    fit[i] = f;
                }
            }
            temp *= cooling;
        }
        return decode(best);
    }
}