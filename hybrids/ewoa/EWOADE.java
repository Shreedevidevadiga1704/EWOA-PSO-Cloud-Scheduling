package ewoa;

/**
 * EWOA-DE: EWOA move + DE difference mutation + binomial crossover
 * + greedy selection (a whale never gets worse).
 */
public class EWOADE extends HybridBase {

    static final double F = 0.5;
    static final double CR = 0.9;

    public EWOADE(Model model) {
        super(model);
    }

    @Override
    public int[] run(int whales, int maxIter, long seed) {
        initPopulation(whales, maxIter, seed);

        for (int t = 0; t < maxIter; t++) {
            double a = controlA(t);
            double[] mm = minMaxFitness();

            for (int i = 0; i < whales; i++) {
                double[] base = ewoaMove(i, a, mm[0], mm[1], randomWhale());

                int r1, r2;
                do { r1 = randomWhale(); } while (r1 == i);
                do { r2 = randomWhale(); } while (r2 == i || r2 == r1);

                double[] trial = X[i].clone();
                int jRand = rnd.nextInt(n);
                for (int d = 0; d < n; d++) {
                    if (d == jRand || rnd.nextDouble() < CR) {
                        trial[d] = base[d] + F * (X[r1][d] - X[r2][d]);
                    }
                }
                clip(trial);

                double f = evaluate(trial);
                if (f <= fit[i]) {
                    X[i] = trial;
                    fit[i] = f;
                }
            }
        }
        return decode(best);
    }
}