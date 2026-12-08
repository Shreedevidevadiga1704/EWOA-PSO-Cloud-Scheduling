package ewoa;

import java.util.Arrays;
import java.util.Random;

public class Model {
    static final double[] PRICE_TABLE = {0.08, 0.16, 0.33, 0.49, 0.66, 0.83}; // Table 3

    public final double[] taskLength;  // l_i in MI (Table 4: 10,000-80,000)
    public final double[] vmMips;      // MIPS (Table 2: 500-1500)
    public final double[] vmPrice;     // $/hour (Table 3)
    public final int[] vmCores;
    public Model(int nTasks, int nVms, long seed) {
        Random r = new Random(seed);
        taskLength = new double[nTasks];
        for (int i = 0; i < nTasks; i++)
            taskLength[i] = 10000 + r.nextDouble() * 70000;

        vmMips = new double[nVms];
        for (int j = 0; j < nVms; j++)
            vmMips[j] = 500 + r.nextDouble() * 1000;
        Arrays.sort(vmMips);

        // ASSUMPTION: paper gives no mapping; faster VM -> pricier tier
        vmPrice = new double[nVms];
        vmCores = new int[nVms];

        int[] coreTable = {2, 4, 8, 12, 16, 20};

        for (int j = 0; j < nVms; j++) {
            int tier = Math.min(5, j * 6 / nVms);
            vmPrice[j] = PRICE_TABLE[tier];
            vmCores[j] = coreTable[tier];
        }
    }
    public Model(double[] realTaskLengths, int nVms, long seed) {
        Random r = new Random(seed);

        // Use task lengths converted from the HPC2N dataset
        taskLength = Arrays.copyOf(realTaskLengths, realTaskLengths.length);

        // Keep the VM configuration from the existing model
        vmMips = new double[nVms];

        for (int j = 0; j < nVms; j++) {
            vmMips[j] = 500 + r.nextDouble() * 1000;
        }

        Arrays.sort(vmMips);

        // Same assumed VM price mapping as the existing model
        vmPrice = new double[nVms];
        vmCores = new int[nVms];

        int[] coreTable = {2, 4, 8, 12, 16, 20};

        for (int j = 0; j < nVms; j++) {
            int tier = Math.min(5, j * 6 / nVms);
            vmPrice[j] = PRICE_TABLE[tier];
            vmCores[j] = coreTable[tier];
        }
    }
 // assign[i] = VM index that runs task i

public double[] evaluate(int[] assign) {
    int m = vmMips.length;

    double[] busy = new double[m];
    double[][] coreAvailable = new double[m][];

    for (int j = 0; j < m; j++) {
        coreAvailable[j] = new double[vmCores[j]];
    }

    // Schedule each task on the earliest available core of its assigned VM
    for (int i = 0; i < assign.length; i++) {
        int j = assign[i];

        int earliestCore = 0;

        for (int c = 1; c < vmCores[j]; c++) {
            if (coreAvailable[j][c] <
                    coreAvailable[j][earliestCore]) {
                earliestCore = c;
            }
        }

        double executionTime = taskLength[i] / vmMips[j];

        coreAvailable[j][earliestCore] += executionTime;
        busy[j] += executionTime;
    }

    // Calculate makespan
    double makespan = 0.0;
    double sumBusy = 0.0;

    for (int j = 0; j < m; j++) {
        sumBusy += busy[j];

        for (int c = 0; c < vmCores[j]; c++) {
            makespan = Math.max(makespan, coreAvailable[j][c]);
        }
    }

    // Execution cost
    double cost = 0.0;

    for (int j = 0; j < m; j++) {
        cost += (busy[j] / 3600.0) * vmPrice[j];
    }


    // Average resource utilization across all VM cores
    double totalCores = 0.0;

    for (int j = 0; j < m; j++) {
        totalCores += vmCores[j];
    }

    double ru = (makespan > 0 && totalCores > 0)
            ? sumBusy / (totalCores * makespan) : 0.0;

    // Energy consumption across individual VM cores
    double totalEnergyJoules = 0.0;

    for (int j = 0; j < m; j++) {
        double activeRate = 1e-8 * Math.pow(vmMips[j], 2);
        double idleRate = 0.6 * activeRate;

        for (int c = 0; c < vmCores[j]; c++) {
            double activeTime = coreAvailable[j][c];
            double idleTime = Math.max(0.0, makespan - activeTime);

            totalEnergyJoules +=
                    (activeRate * activeTime) +
                    (idleRate * idleTime);
        }
    }

    double totalEnergyKJ = totalEnergyJoules / 1000.0;


    return new double[] {
        makespan, cost, ru, totalEnergyKJ
    };
}


    public static void main(String[] args) {
        Model model = new Model(500, 40, 1L);
        Random r = new Random(7);
        int[] assign = new int[500];
        for (int i = 0; i < 500; i++) assign[i] = r.nextInt(40);
        double[] x = model.evaluate(assign);
        System.out.printf("Schedule length=%.2f  Cost=%.2f  RU=%.4f  Energy=%.2f%n",
                x[0], x[1], x[2], x[3]);
    }
}