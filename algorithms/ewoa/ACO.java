package ewoa;

import java.util.Random;

public class ACO extends Common {
    static final double ALPHA = 1.0;  // Pheromone importance
    static final double BETA = 2.0;   // Heuristic importance
    static final double RHO = 0.1;    // Evaporation rate
    static final double TAU_MIN = 0.01;
    static final double TAU_MAX = 10.0;

    public ACO(Model model) {
        super(model);
    }

    public int[] run(int ants, int maxIter, long seed) {
        Random rnd = new Random(seed);
        
        double[][] tau = new double[n][m];
        double[][] eta = new double[n][m];

        // 1. Initialize pheromones (tau) and heuristic information (eta)
        for (int i = 0; i < n; i++) {
            for (int j = 0; j < m; j++) {
                tau[i][j] = 1.0;
                // Heuristic info = 1 / ET = VM_MIPS / Task_MI: Eq. 1
                eta[i][j] = model.vmMips[j] / model.taskLength[i];
            }
        }

        int[] globalBest = null;
        double globalBestFit = Double.MAX_VALUE;

        // 2. Main ACO Loop
        for (int t = 0; t < maxIter; t++) {
            int[] iterBest = null;
            double iterBestFit = Double.MAX_VALUE;

            // Construct ant solutions
            for (int k = 0; k < ants; k++) {
                int[] s = new int[n];
                
                for (int i = 0; i < n; i++) {
                    double[] w = new double[m];
                    double sum = 0.0;

                    for (int j = 0; j < m; j++) {
                        w[j] = Math.pow(tau[i][j], ALPHA) * Math.pow(eta[i][j], BETA);
                        sum += w[j];
                    }

                    // Roulette wheel selection
                    double r = rnd.nextDouble() * sum;
                    double acc = 0.0;
                    int pick = m - 1; // Default fallback to last VM

                    for (int j = 0; j < m; j++) {
                        acc += w[j];
                        if (r <= acc) {
                            pick = j;
                            break;
                        }
                    }
                    s[i] = pick;
                }

                double f = fitness(s);
                if (f < iterBestFit) {
                    iterBestFit = f;
                    iterBest = s;
                }
            }

            // Update global best
            if (iterBestFit < globalBestFit) {
                globalBestFit = iterBestFit;
                globalBest = iterBest.clone();
            }

            // 3. Pheromone Evaporation
            for (int i = 0; i < n; i++) {
                for (int j = 0; j < m; j++) {
                    tau[i][j] *= (1.0 - RHO);
                    if (tau[i][j] < TAU_MIN) tau[i][j] = TAU_MIN;
                }
            }

            // 4. Pheromone Deposit (using iteration best ant)
            double deposit = 1.0 / (iterBestFit + 1e-12);
            for (int i = 0; i < n; i++) {
                int assignedVm = iterBest[i];
                tau[i][assignedVm] += RHO * deposit;
                if (tau[i][assignedVm] > TAU_MAX) {
                    tau[i][assignedVm] = TAU_MAX;
                }
            }
        }

        return globalBest;
    }
}