package ewoa;

public class Ablation {
    static final int SEEDS = 20;

    public static void main(String[] args) {
        Model model = new Model(500, 40, 1L);
        Common ref = new Common(model);

        String[] names = {"WOA", "Levy only", "Crossover only", "EWOA (both)"};
        double[][] fit = new double[4][SEEDS];
        double[][] met = new double[4][4]; // mean length, cost, RU, energy

        for (int v = 0; v < 4; v++) {
            for (int s = 0; s < SEEDS; s++) {
                long seed = 5001L + s;
                int[] a;

                if (v == 0) {
                    a = new WOA(model).run(30, 100, seed);
                } else {
                    boolean useLevy = (v == 1 || v == 3);
                    boolean useCrossover = (v == 2 || v == 3);
                    a = new EWOAVariant(model, useLevy, useCrossover).run(30, 100, seed);
                }

                double[] x = model.evaluate(a);
                fit[v][s] = ref.fitness(a);

                // Accumulate mean values across 20 seeds
                for (int k = 0; k < 4; k++) {
                    met[v][k] += x[k] / SEEDS;
                }
            }
            System.out.println("Finished evaluation for: " + names[v]);
        }

        System.out.println("\nAblation Study Results (500 tasks, 40 VMs, " + SEEDS + " seeds; lower fitness = better):");
        System.out.printf("%-16s %-10s %-10s %-10s %-8s %-10s %-10s\n",
                "Variant", "Fitness", "Length", "Cost", "RU", "Energy", "p vs WOA");

        for (int v = 0; v < 4; v++) {
            double mf = 0;
            for (double f : fit[v]) {
                mf += f / SEEDS;
            }

            String p = (v == 0) ? "-" : String.format("%.4f", Wilcoxon.wilcoxonP(fit[v], fit[0]));

            System.out.printf("%-16s %-10.4f %-10.2f $%-9.2f %-8.4f %-10.2f %-10s\n",
                    names[v], mf, met[v][0], met[v][1], met[v][2], met[v][3], p);
        }
    }
}