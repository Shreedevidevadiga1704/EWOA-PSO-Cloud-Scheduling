package ewoa;

import java.util.*;

/**
 * Table IV: mean fitness rank of all algorithms over the 15 scenarios
 * (Friedman test). Uses the same fitness as HybridComparison:
 * 0.25 * (MS/MSref + C/Cref + E/Eref + (1 - RU)), lower is better.
 *
 * Reads experiment_results_individual.csv (run Experiment.java first).
 * Output: console + fitness_ranking.csv
 */
public class FitnessRanking {

    public static void main(String[] args) throws Exception {
        // reuse the loader of HybridComparison (same fitness, same scenarios)
        HybridComparison.load();

        List<String> algs = new ArrayList<String>(HybridComparison.algs);
        Collections.sort(algs);
        List<String> scenarios = HybridComparison.scenarios;
        int k = algs.size(), n = scenarios.size();

        // mean fitness of every algorithm in every scenario: x[algorithm][scenario]
        double[][] x = new double[k][n];
        for (int a = 0; a < k; a++) {
            for (int s = 0; s < n; s++) {
                double sum = 0;
                int cnt = 0;
                for (Map.Entry<String, double[]> e : HybridComparison.runs.entrySet()) {
                    String[] key = e.getKey().split("\\|");
                    if (key[0].equals(scenarios.get(s)) && key[1].equals(algs.get(a))) {
                        sum += e.getValue()[4];   // index 4 = fitness
                        cnt++;
                    }
                }
                x[a][s] = sum / cnt;
            }
        }

        // rank the algorithms in each scenario (1 = lowest fitness), then average
        double[] meanRank = new double[k];
        for (int s = 0; s < n; s++) {
            double[] col = new double[k];
            for (int a = 0; a < k; a++) col[a] = x[a][s];
            double[] r = rank(col);
            for (int a = 0; a < k; a++) meanRank[a] += r[a] / n;
        }

        double p = StatisticalAnalysis.friedman(x);

        Integer[] order = new Integer[k];
        for (int i = 0; i < k; i++) order[i] = i;
        final double[] mr = meanRank;
        Arrays.sort(order, new Comparator<Integer>() {
            public int compare(Integer a, Integer b) { return Double.compare(mr[a], mr[b]); }
        });

        System.out.println("TABLE IV: mean fitness rank over " + n + " scenarios (1 = best)");
        System.out.println("Pos | Algorithm  | Mean rank");
        try (java.io.PrintWriter out = new java.io.PrintWriter("fitness_ranking.csv")) {
            out.println("Position,Algorithm,MeanRank");
            int pos = 1;
            for (int a : order) {
                System.out.printf("%2d  | %-10s | %.2f%n", pos, algs.get(a), meanRank[a]);
                out.printf("%d,%s,%.2f%n", pos, algs.get(a), meanRank[a]);
                pos++;
            }
        }
        System.out.printf("%nFriedman test (k=%d, df=%d): p = %.3e%n", k, k - 1, p);
        System.out.println("Saved: fitness_ranking.csv");
    }

    // average ranks, ties share the mean rank
    static double[] rank(double[] v) {
        int m = v.length;
        Integer[] idx = new Integer[m];
        for (int i = 0; i < m; i++) idx[i] = i;
        final double[] vv = v;
        Arrays.sort(idx, new Comparator<Integer>() {
            public int compare(Integer a, Integer b) { return Double.compare(vv[a], vv[b]); }
        });
        double[] r = new double[m];
        int i = 0;
        while (i < m) {
            int j = i;
            while (j + 1 < m && v[idx[j + 1]] == v[idx[i]]) j++;
            double avg = (i + j) / 2.0 + 1;
            for (int t = i; t <= j; t++) r[idx[t]] = avg;
            i = j + 1;
        }
        return r;
    }
}