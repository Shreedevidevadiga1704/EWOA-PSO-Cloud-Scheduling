package ewoa;

import java.util.Random;

/**
 * Standalone Artificial Bee Colony (Karaboga, 2005) for task-to-VM scheduling.
 *
 * Encoding: same as EWOA (floor(x[d]) = VM of task d).
 * Food sources = pop / 2. One cycle has three phases:
 *   employed bees : each source makes a neighbour and keeps it if not worse
 *   onlooker bees : sources are picked by fitness (roulette) and improved the same way
 *   scout bee     : a source not improved for LIMIT trials is replaced by a random one
 *
 * Neighbour: v_d = x_d + phi * (x_d - x_k,d), phi in [-1, 1], applied to each task
 * with modification rate MR (the "modified ABC" of Akay & Karaboga, 2012), because
 * changing only one of thousands of tasks per step is far too slow for this problem.
 *
 * Fitness evaluations are capped at pop * (maxIter + 1), the same budget as EWOA.
 */
public class ABC extends Common {

    static final int LIMIT = 20;     // abandonment limit
    static final double MR = 0.1;    // modification rate (share of tasks changed)

    private Random rnd;
    private double hi;
    private long evals, budget;
    private double[] best;
    private double bestFit;

    public ABC(Model model) {
        super(model);
    }

    int[] decode(double[] pos) {
        int[] a = new int[n];
        for (int i = 0; i < n; i++) {
            a[i] = Math.max(0, Math.min(m - 1, (int) Math.floor(pos[i])));
        }
        return a;
    }

    private double eval(double[] pos) {
        evals++;
        double f = fitness(decode(pos));
        if (f < bestFit) {
            bestFit = f;
            best = pos.clone();
        }
        return f;
    }

    public int[] run(int pop, int maxIter, long seed) {
        rnd = new Random(seed);
        hi = m - 1e-9;
        budget = (long) pop * (maxIter + 1);
        evals = 0;
        best = null;
        bestFit = Double.MAX_VALUE;

        int sn = Math.max(2, pop / 2);
        double[][] food = new double[sn][n];
        double[] fit = new double[sn];
        int[] trials = new int[sn];

        for (int i = 0; i < sn; i++) {
            for (int d = 0; d < n; d++) food[i][d] = rnd.nextDouble() * m;
            fit[i] = eval(food[i]);
        }

        while (evals < budget) {
            // Employed bee phase
            for (int i = 0; i < sn && evals < budget; i++) {
                tryNeighbour(food, fit, trials, i);
            }

            // Onlooker bee phase
            double sum = 0;
            double[] prob = new double[sn];
            for (int i = 0; i < sn; i++) {
                prob[i] = 1.0 / (1.0 + fit[i]);
                sum += prob[i];
            }
            for (int k = 0; k < sn && evals < budget; k++) {
                double r = rnd.nextDouble() * sum, acc = 0;
                int i = sn - 1;
                for (int j = 0; j < sn; j++) {
                    acc += prob[j];
                    if (r <= acc) { i = j; break; }
                }
                tryNeighbour(food, fit, trials, i);
            }

            // Scout bee phase (at most one per cycle)
            int worst = 0;
            for (int i = 1; i < sn; i++) if (trials[i] > trials[worst]) worst = i;
            if (trials[worst] >= LIMIT && evals < budget) {
                for (int d = 0; d < n; d++) food[worst][d] = rnd.nextDouble() * m;
                fit[worst] = eval(food[worst]);
                trials[worst] = 0;
            }
        }

        return decode(best);
    }

    private void tryNeighbour(double[][] food, double[] fit, int[] trials, int i) {
        int sn = food.length;
        int k;
        do { k = rnd.nextInt(sn); } while (k == i);

        double[] v = food[i].clone();
        int jRand = rnd.nextInt(n);
        for (int d = 0; d < n; d++) {
            if (d == jRand || rnd.nextDouble() < MR) {
                double phi = 2.0 * rnd.nextDouble() - 1.0;
                v[d] = Math.max(0, Math.min(hi, food[i][d] + phi * (food[i][d] - food[k][d])));
            }
        }

        double f = eval(v);
        if (f <= fit[i]) {
            if (f < fit[i]) trials[i] = 0; else trials[i]++;
            food[i] = v;
            fit[i] = f;
        } else {
            trials[i]++;
        }
    }
}