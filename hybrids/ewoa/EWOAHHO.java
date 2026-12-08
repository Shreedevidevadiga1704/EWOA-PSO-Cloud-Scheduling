package ewoa;

/**
 * EWOA-HHO: the HHO escape energy E decides the move.
 * |E| >= 1 -> EWOA Levy exploration; otherwise EWOA spiral,
 * HHO soft besiege (|E| >= 0.5) or HHO hard besiege (|E| < 0.5).
 */
public class EWOAHHO extends HybridBase {

    public EWOAHHO(Model model) {
        super(model);
    }

    @Override
    public int[] run(int whales, int maxIter, long seed) {
        initPopulation(whales, maxIter, seed);

        for (int t = 0; t < maxIter; t++) {
            double[] mm = minMaxFitness();
            double[][] cand = new double[whales][];

            for (int i = 0; i < whales; i++) {
                double e0 = 2.0 * rnd.nextDouble() - 1.0;
                double E = 2.0 * e0 * (1.0 - (double) t / maxIter);
                double[] xn = new double[n];

                if (Math.abs(E) >= 1.0) {
                    double[] xr = X[randomWhale()];
                    for (int d = 0; d < n; d++) {
                        double sgn = (rnd.nextDouble() < 0.5) ? -1.0 : 1.0;
                        double distance = Math.abs(xr[d] - X[i][d]);
                        xn[d] = xr[d] + A0 * distance * sgn * levy(rnd);
                    }
                } else if (rnd.nextDouble() < 0.5) {
                    double l = rnd.nextDouble();
                    for (int d = 0; d < n; d++) {
                        double db = Math.abs(best[d] - X[i][d]);
                        xn[d] = db * Math.exp(B * l) * Math.cos(2.0 * Math.PI * l) + best[d];
                    }
                } else if (Math.abs(E) >= 0.5) {
                    double J = 2.0 * (1.0 - rnd.nextDouble());
                    for (int d = 0; d < n; d++) {
                        xn[d] = (best[d] - X[i][d]) - E * Math.abs(J * best[d] - X[i][d]);
                    }
                } else {
                    for (int d = 0; d < n; d++) {
                        xn[d] = best[d] - E * Math.abs(best[d] - X[i][d]);
                    }
                }

                adaptiveCrossover(xn, fit[i], mm[0], mm[1]);
                clip(xn);
                cand[i] = xn;
            }

            for (int i = 0; i < whales; i++) {
                X[i] = cand[i];
                fit[i] = evaluate(cand[i]);
            }
        }
        return decode(best);
    }
}