package ewoa;

import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;

public class Compare {

    public static void main(String[] args) {
        int[] vmCounts = {40, 80, 120};
        int[] taskCounts = {250, 500, 1000, 1500, 2000};

        String csvFileName = "results.csv";

        try (PrintWriter writer = new PrintWriter(new FileWriter(csvFileName))) {
            // CSV Header
            writer.println("VMs,Tasks,Algorithm,RU,Energy_kJ,Cost_USD,ScheduleLength");

            System.out.println("Starting Benchmark Simulations...");

            for (int vms : vmCounts) {
                for (int tasks : taskCounts) {
                    System.out.println("\n==============================================");
                    System.out.printf("Running Experiment: VMs=%d | Tasks=%d\n", vms, tasks);
                    System.out.println("==============================================");

                    // Create model for current scenario
                    Model model = new Model(tasks, vms, 1L);

                    // 1. ACO
                    ACO aco = new ACO(model);
                    int[] bestACO = aco.run(30, 100, 42L);
                    double[] resACO = model.evaluate(bestACO);
                    printAndWrite("ACO", vms, tasks, resACO, writer);

                    // 2. HHO
                    HHO hho = new HHO(model);
                    int[] bestHHO = hho.run(30, 100, 42L);
                    double[] resHHO = model.evaluate(bestHHO);
                    printAndWrite("HHO", vms, tasks, resHHO, writer);

                    // 3. GA
                    GA ga = new GA(model);
                    int[] bestGA = ga.run(30, 100, 42L);
                    double[] resGA = model.evaluate(bestGA);
                    printAndWrite("GA", vms, tasks, resGA, writer);

                    // 4. WOA
                    WOA woa = new WOA(model);
                    int[] bestWOA = woa.run(30, 100, 42L);
                    double[] resWOA = model.evaluate(bestWOA);
                    printAndWrite("WOA", vms, tasks, resWOA, writer);

                    // 5. EWOA (Proposed)
                    EWOA ewoa = new EWOA(model);
                    int[] bestEWOA = ewoa.run(30, 100, 42L);
                    double[] resEWOA = model.evaluate(bestEWOA);
                    printAndWrite("EWOA", vms, tasks, resEWOA, writer);
                }
            }

            System.out.println("\nSimulation complete! All results saved to " + csvFileName);

        } catch (IOException e) {
            System.err.println("Error writing to CSV file: " + e.getMessage());
        }
    }

    private static void printAndWrite(String name, int vms, int tasks, double[] x, PrintWriter writer) {
        // x[0] = Makespan, x[1] = Cost ($), x[2] = RU, x[3] = Energy (KJ)
        double makespan = x[0];
        double cost = x[1];
        double ru = x[2];
        double energy = x[3];

        // Console Output
        System.out.printf("%-6s | Length=%8.2f | Cost=$%6.2f | RU=%6.4f | Energy=%7.2f KJ\n",
                name, makespan, cost, ru, energy);

        // CSV File Output: VMs,Tasks,Algorithm,RU,Energy_kJ,Cost_USD,ScheduleLength
        writer.printf("%d,%d,%s,%.4f,%.3f,%.3f,%.2f\n",
                vms, tasks, name, ru, energy, cost, makespan);
        writer.flush();
    }
}