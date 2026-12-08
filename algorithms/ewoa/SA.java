package ewoa;

import java.util.Random;

/**
 * Standalone Simulated Annealing (Kirkpatrick et al., 1983)
 * for task-to-VM scheduling.
 *
 * SA works on ONE schedule (an int array: VM index per task).
 * To be fair with the population algorithms it gets the same number of
 * fitness evaluations: pop * (maxIter + 1)  (= 3,030 for 30 x 100).
 *
 *   neighbour : move a few random tasks to random VMs
 *               (MOVES_MAX tasks at the start, falling to 1 at the end)
 *   acceptance: always if better, else with probability exp(-delta / T)
 *   cooling   : geometric, from T0 to T_END
 */
public class SA extends Common {

    static final double T0_RATIO = 0.05;     // T0 = 5% of the initial fitness
    static final double T_END_RATIO = 1e-4;  // final temperature
    static final int MOVES_MAX = 5;          // tasks moved per neighbour at the start

    public SA(Model model) {
        super(model);
    }

    /** pop and maxIter only set the evaluation budget, so all algorithms are called the same way. */
    public int[] run(int pop, int maxIter, long seed) {
        Random rnd = new Random(seed);
        int budget = pop * (maxIter + 1);

        int[] current = new int[n];
        for (int i = 0; i < n; i++) {
            current[i] = rnd.nextInt(m);
        }
        double currentFit = fitness(current);
        int[] best = current.clone();
        double bestFit = currentFit;

        double t0 = T0_RATIO * currentFit;
        double tEnd = T_END_RATIO * currentFit;
        double cooling = Math.pow(tEnd / t0, 1.0 / Math.max(1, budget - 2));
        double temp = t0;

        for (int e = 1; e < budget; e++) {
            double progress = (double) e / budget;
            int moves = Math.max(1, (int) Math.round(MOVES_MAX * (1.0 - progress)));

            int[] neighbour = current.clone();
            for (int k = 0; k < moves; k++) {
                neighbour[rnd.nextInt(n)] = rnd.nextInt(m);
            }

            double f = fitness(neighbour);
            double delta = f - currentFit;
            if (delta <= 0 || rnd.nextDouble() < Math.exp(-delta / temp)) {
                current = neighbour;
                currentFit = f;
                if (f < bestFit) {
                    bestFit = f;
                    best = neighbour.clone();
                }
            }
            temp *= cooling;
        }

        return best;
    }
}