package ewoa;

/**
 * EWOA-PSO: each whale has a velocity and a personal best.
 * v = w*v + c1*r1*(pbest - x) + c2*r2*(xEWOA - x);  x = x + v
 */
public class EWOAPSO extends HybridBase {

    static final double W_MAX = 0.9;
    static final double W_MIN = 0.4;
    static final double C1 = 1.5;
    static final double C2 = 1.5;
    static final double V_MAX_RATIO = 0.2;

    public EWOAPSO(Model model) {
        super(model);
    }

    @Override
    public int[] run(int whales, int maxIter, long seed) {
        initPopulation(whales, maxIter, seed);

        double vMax = V_MAX_RATIO * m;
        double[][] V = new double[whales][n];
        double[][] pBest = new double[whales][];
        double[] pBestFit = new double[whales];
        for (int i = 0; i < whales; i++) {
            pBest[i] = X[i].clone();
            pBestFit[i] = fit[i];
        }

        for (int t = 0; t < maxIter; t++) {
            double a = controlA(t);
            double w = W_MAX - (W_MAX - W_MIN) * t / maxIter;
            double[] mm = minMaxFitness();
            double[][] newX = new double[whales][];

            for (int i = 0; i < whales; i++) {
                double[] target = ewoaMove(i, a, mm[0], mm[1], randomWhale());
                double[] xn = new double[n];
                for (int d = 0; d < n; d++) {
                    double r1 = rnd.nextDouble(), r2 = rnd.nextDouble();
                    double v = w * V[i][d]
                             + C1 * r1 * (pBest[i][d] - X[i][d])
                             + C2 * r2 * (target[d] - X[i][d]);
                    v = Math.max(-vMax, Math.min(vMax, v));
                    V[i][d] = v;
                    xn[d] = X[i][d] + v;
                }
                clip(xn);
                newX[i] = xn;
            }

            for (int i = 0; i < whales; i++) {
                X[i] = newX[i];
                fit[i] = evaluate(X[i]);
                if (fit[i] < pBestFit[i]) {
                    pBestFit[i] = fit[i];
                    pBest[i] = X[i].clone();
                }
            }
        }
        return decode(best);
    }
}