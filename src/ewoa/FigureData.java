package ewoa;

import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;

public class FigureData {
    static final int RUNS = 3; // Increase to 10-30 for final paper figure generation

    public static void main(String[] args) throws Exception {
        String[] names = {"ACO", "HHO", "GA", "WOA", "EWOA"};
        String[] title = {"Resource utilization", "Energy (kJ)", "Execution cost ($)"};
        int[] tasks = Experiment.TASKS;
        int[] vmsList = Experiment.VMS;

        try (PrintWriter pw = new PrintWriter(new FileWriter("results.csv"))) {
            // Write CSV Header
            pw.println("VMs,Tasks,Algorithm,RU,Energy_kJ,Cost_USD");

            for (int vms : vmsList) {
                // v[task_index][algo_index][metric_index]
                // metric_index: 0 -> RU, 1 -> Energy (kJ), 2 -> Cost ($)
                double[][][] v = new double[tasks.length][names.length][3];

                for (int t = 0; t < tasks.length; t++) {
                    Model model = new Model(tasks[t], vms, 1L);

                    for (int k = 0; k < names.length; k++) {
                        for (int s = 1; s <= RUNS; s++) {
                            int[] a = Experiment.run(names[k], model, 3000L + s);
                            double[] x = model.evaluate(a);

                            // Accumulate exact metrics (Model already outputs Energy in kJ and Cost in $)
                            v[t][k][0] += x[2] / RUNS; // Resource Utilization
                            v[t][k][1] += x[3] / RUNS; // Energy in KJ
                            v[t][k][2] += x[1] / RUNS; // Cost in USD
                        }

                        // Write averaged result for current VM/Task/Algo to CSV
                        pw.printf("%d,%d,%s,%.4f,%.3f,%.3f\n",
                                vms, tasks[t], names[k], v[t][k][0], v[t][k][1], v[t][k][2]);
                    }
                }
                pw.flush();

                // Print formatted tables to console for each metric (Figures 2 through 9 in paper)
                for (int m = 0; m < 3; m++) {
                    System.out.println("\n=== " + title[m] + " (" + vms + " VMs) ===");
                    System.out.printf("%-8s", "Tasks");
                    for (String n : names) {
                        System.out.printf("%12s", n);
                    }
                    System.out.println();

                    for (int t = 0; t < tasks.length; t++) {
                        System.out.printf("%-8d", tasks[t]);
                        for (int k = 0; k < names.length; k++) {
                            if (m == 0) {
                                // Resource Utilization formatting
                                System.out.printf("%12.4f", v[t][k][m]);
                            } else {
                                // Energy and Cost formatting
                                System.out.printf("%12.2f", v[t][k][m]);
                            }
                        }
                        System.out.println();
                    }
                }
            }

            System.out.println("\nSaved all figure data to results.csv successfully!");

        } catch (IOException e) {
            System.err.println("Error writing figure data: " + e.getMessage());
        }
    }
}