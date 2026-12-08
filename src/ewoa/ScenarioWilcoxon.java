package ewoa;

public class ScenarioWilcoxon {
    static final int RUNS = 3; // Set to 10-30 for final paper verification

    public static void main(String[] args) {
        String[] names = {"EWOA", "WOA", "GA", "ACO", "HHO"};
        int S = Experiment.TASKS.length * Experiment.VMS.length; // 5 * 3 = 15 scenarios

        // v[algo][metric][scenario]
        // metric: 0 = Energy (kJ), 1 = Cost ($), 2 = Resource Utilization (RU)
        double[][][] v = new double[names.length][3][S];

        int sc = 0;
        for (int vms : Experiment.VMS) {
            for (int tasks : Experiment.TASKS) {
                Model model = new Model(tasks, vms, 1L);

                for (int k = 0; k < names.length; k++) {
                    for (int s = 1; s <= RUNS; s++) {
                        int[] assignment = Experiment.run(names[k], model, 4000L + s);
                        double[] x = model.evaluate(assignment);

                        v[k][0][sc] += x[3] / RUNS; // Energy (kJ)
                        v[k][1][sc] += x[1] / RUNS; // Cost ($)
                        v[k][2][sc] += x[2] / RUNS; // Resource Utilization (RU)
                    }
                }
                
                sc++; // Correctly increment scenario index AFTER all algorithms are processed
                System.out.println("Scenario " + sc + "/" + S + " evaluated successfully.");
            }
        }

        String[] mn = {"Energy", "Cost", "RU"};
        System.out.println("\n===========================================================");
        System.out.println("   EWOA vs Benchmark Algorithms Across " + S + " Scenarios   ");
        System.out.println("===========================================================");

        for (int m = 0; m < 3; m++) {
            boolean higherBetter = (m == 2); // RU is higher-is-better; Energy & Cost are lower-is-better
            System.out.println("\n--- Metric: " + mn[m] + " ---");

            for (int k = 1; k < names.length; k++) {
                double p = Wilcoxon.wilcoxonP(v[0][m], v[k][m]);

                int wins = 0;
                for (int i = 0; i < S; i++) {
                    if (higherBetter) {
                        if (v[0][m][i] > v[k][m][i]) wins++;
                    } else {
                        if (v[0][m][i] < v[k][m][i]) wins++;
                    }
                }

                String verdict;
                if (p < 0.05) {
                    verdict = (wins > S / 2) ? "EWOA Significantly BETTER (p < 0.05)" : "EWOA Significantly WORSE";
                } else {
                    verdict = "No Statistically Significant Difference (p >= 0.05)";
                }

                System.out.printf("EWOA vs %-5s | Wins: %2d/%2d scenarios | p-value: %6.4f | %s\n",
                        names[k], wins, S, p, verdict);
            }
        }
    }
}