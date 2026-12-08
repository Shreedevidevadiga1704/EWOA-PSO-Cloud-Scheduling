package ewoa;

import java.util.Random;

public class Common {
    final Model model;
    final int n, m;
    final double refMakespan, refCost, refEnergy;

    public Common(Model model) {
        this.model = model;
        this.n = model.taskLength.length;
        this.m = model.vmMips.length;

        // Same fixed seed reference schedule across algorithms
        Random r = new Random(12345);
        int[] a = new int[n];
        for (int i = 0; i < n; i++) {
            a[i] = r.nextInt(m);
        }

        double[] x = model.evaluate(a);
        this.refMakespan = (x[0] > 0) ? x[0] : 1.0;
        this.refCost     = (x[1] > 0) ? x[1] : 1.0;
        this.refEnergy   = (x[3] > 0) ? x[3] : 1.0;
    }

    // Normalized Multi-objective fitness function (Minimization)
    public double fitness(int[] a) {
        double[] x = model.evaluate(a);

        double normMakespan = x[0] / refMakespan;
        double normCost     = x[1] / refCost;
        double normEnergy   = x[3] / refEnergy;
        double normRU       = 1.0 - x[2]; // RU penalty: higher RU gives lower penalty

        // Equal 0.25 weight distribution across objectives
        return 0.25 * normMakespan + 0.25 * normCost + 0.25 * normEnergy + 0.25 * normRU;
    }
}