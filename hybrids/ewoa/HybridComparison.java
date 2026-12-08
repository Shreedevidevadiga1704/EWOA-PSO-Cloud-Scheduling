package ewoa;

import java.io.BufferedReader;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.PrintWriter;
import java.util.*;

/**
 * Phase 2 analysis: compares every EWOA hybrid
 *   (a) with EWOA alone, and
 *   (b) with its own parent algorithm (EWOA-GA vs GA, EWOA-PSO vs PSO, ...).
 *
 * It reads experiment_results_individual.csv written by Experiment.java.
 * "Fitness" is the same 0.25-weighted objective the algorithms minimise
 * (Common.fitness): makespan, cost, energy and (1 - RU), normalised.
 *
 * For each pair it reports the mean % improvement (positive = hybrid better),
 * the number of scenarios won (out of 15), and a Wilcoxon signed-rank test on
 * the 150 paired runs (same scenario + same seed), Holm-corrected.
 *
 * Output: console + hybrid_comparison_summary.csv
 * Run Experiment.java first (it must include EWOA, the 7 standalone
 * algorithms and the 7 hybrids).
 */
public class HybridComparison {

    static final String FILE = "experiment_results_individual.csv";
    static final String OUT = "hybrid_comparison_summary.csv";
    static final String BASE = "EWOA";

    static final String[] HYBRIDS = {
        "EWOAGA", "EWOAACO", "EWOAPSO", "EWOADE", "EWOASA", "EWOAHHO", "EWOAABC"
    };
    static final String[] PARENTS = {
        "GA", "ACO", "PSO", "DE", "SA", "HHO", "ABC"
    };

    // runs: "vms_tasks|algorithm|seed" -> {ru, energy, cost, makespan, fitness}
    static Map<String, double[]> runs = new HashMap<String, double[]>();
    static List<String> scenarios = new ArrayList<String>();
    static Set<String> algs = new HashSet<String>();

    public static void main(String[] args) throws Exception {
        load();

        if (!algs.contains(BASE)) {
            throw new Exception("No EWOA rows in " + FILE + ". Run Experiment.java first.");
        }

        List<Integer> present = new ArrayList<Integer>();
        for (int h = 0; h < HYBRIDS.length; h++) {
            if (algs.contains(HYBRIDS[h])) present.add(h);
        }
        int H = present.size();
        if (H == 0) throw new Exception("No hybrid rows found. Add the hybrids to Experiment.java.");

        // ---- comparisons ----
        double[][] vsEwoa = new double[H][];     // {fit%, ms%, cost%, energy%, ru%, scenarioWins, p}
        double[][] vsParent = new double[H][];
        double[] pE = new double[H], pP = new double[H];

        for (int k = 0; k < H; k++) {
            int h = present.get(k);
            vsEwoa[k] = compare(HYBRIDS[h], BASE);
            pE[k] = vsEwoa[k][6];
            if (algs.contains(PARENTS[h])) {
                vsParent[k] = compare(HYBRIDS[h], PARENTS[h]);
                pP[k] = vsParent[k][6];
            } else {
                pP[k] = 1.0;
            }
        }
        double[] holmE = StatisticalAnalysis.holm(pE);
        double[] holmP = StatisticalAnalysis.holm(pP);

        // rank by fitness improvement over EWOA
        Integer[] order = new Integer[H];
        for (int i = 0; i < H; i++) order[i] = i;
        final double[][] vE = vsEwoa;
        Arrays.sort(order, new Comparator<Integer>() {
            public int compare(Integer a, Integer b) {
                return Double.compare(vE[b][0], vE[a][0]);
            }
        });

        System.out.println("PHASE 2: each hybrid vs EWOA and vs its parent ("
            + scenarios.size() + " scenarios, positive % = hybrid is better)");
        System.out.println();
        System.out.println("Rank | Hybrid   | vs EWOA: Fitness% Makespan% Cost% Energy% RU%  Wins  Holm-p  | vs parent: Fitness%  Wins  Holm-p");

        try (PrintWriter out = new PrintWriter(new FileWriter(OUT))) {
            out.println("Rank,Hybrid,Parent,"
                + "vsEWOA_Fitness_pct,vsEWOA_Makespan_pct,vsEWOA_Cost_pct,vsEWOA_Energy_pct,vsEWOA_RU_pct,"
                + "vsEWOA_ScenarioWins,vsEWOA_HolmP,vsEWOA_Verdict,"
                + "vsParent_Fitness_pct,vsParent_ScenarioWins,vsParent_HolmP,vsParent_Verdict");

            int rank = 1;
            for (int k : order) {
                int h = present.get(k);
                double[] e = vsEwoa[k];
                double[] p = vsParent[k];
                String verdictE = verdict(e[0], holmE[k]);
                String verdictP = (p == null) ? "parent not run" : verdict(p[0], holmP[k]);

                System.out.printf("%2d   | %-8s | %+7.2f %+8.2f %+6.2f %+7.2f %+6.2f  %2d/%d  %.1e | ",
                    rank, HYBRIDS[h], e[0], e[1], e[2], e[3], e[4],
                    (int) e[5], scenarios.size(), holmE[k]);
                if (p == null) {
                    System.out.println(PARENTS[h] + " not in results");
                } else {
                    System.out.printf("%-4s %+7.2f  %2d/%d  %.1e%n",
                        PARENTS[h], p[0], (int) p[5], scenarios.size(), holmP[k]);
                }

                out.printf("%d,%s,%s,%.4f,%.4f,%.4f,%.4f,%.4f,%d,%.6e,%s,%s,%s,%s,%s%n",
                    rank, HYBRIDS[h], PARENTS[h],
                    e[0], e[1], e[2], e[3], e[4], (int) e[5], holmE[k], verdictE,
                    p == null ? "" : String.format("%.4f", p[0]),
                    p == null ? "" : String.valueOf((int) p[5]),
                    p == null ? "" : String.format("%.6e", holmP[k]),
                    verdictP);
                rank++;
            }
        }

        System.out.println();
        System.out.println("Verdicts (Holm-corrected Wilcoxon, alpha = 0.05):");
        for (int k : order) {
            int h = present.get(k);
            String line = HYBRIDS[h] + ": vs EWOA -> " + verdict(vsEwoa[k][0], holmE[k]);
            if (vsParent[k] != null) {
                line += " | vs " + PARENTS[h] + " -> " + verdict(vsParent[k][0], holmP[k]);
            }
            System.out.println(line);
        }
        System.out.println("\nSaved: " + OUT);
    }

    static String verdict(double pct, double holmP) {
        if (holmP < 0.05) return pct > 0 ? "significantly better" : "significantly worse";
        return "no significant difference";
    }

    /**
     * Compares algorithm a with algorithm b over all scenarios and seeds.
     * Returns {fitness%, makespan%, cost%, energy%, RU%, scenarioWins, rawWilcoxonP}.
     * Positive % means a is better than b.
     */
    static double[] compare(String a, String b) {
        boolean[] lowerBetter = {false, true, true, true, true}; // ru, energy, cost, makespan, fitness
        double[] pctSum = new double[5];
        int scenarioWins = 0;
        List<Double> fa = new ArrayList<Double>(), fb = new ArrayList<Double>();

        for (String sc : scenarios) {
            double[] ma = new double[5], mb = new double[5];
            int cnt = 0;
            for (Map.Entry<String, double[]> e : runs.entrySet()) {
                String[] key = e.getKey().split("\\|");
                if (!key[0].equals(sc) || !key[1].equals(a)) continue;
                double[] y = runs.get(sc + "|" + b + "|" + key[2]);
                if (y == null) continue;
                double[] x = e.getValue();
                for (int q = 0; q < 5; q++) { ma[q] += x[q]; mb[q] += y[q]; }
                fa.add(x[4]);
                fb.add(y[4]);
                cnt++;
            }
            if (cnt == 0) continue;
            for (int q = 0; q < 5; q++) {
                ma[q] /= cnt;
                mb[q] /= cnt;
                double change = (mb[q] - ma[q]) / mb[q] * 100.0;
                pctSum[q] += lowerBetter[q] ? change : -change;
            }
            if (ma[4] < mb[4]) scenarioWins++;
        }

        int s = scenarios.size();
        double[] x = new double[fa.size()], y = new double[fb.size()];
        for (int i = 0; i < x.length; i++) { x[i] = fa.get(i); y[i] = fb.get(i); }
        double p = StatisticalAnalysis.wilcoxon(x, y);

        // order returned: fitness, makespan, cost, energy, ru
        return new double[] {
            pctSum[4] / s, pctSum[3] / s, pctSum[2] / s, pctSum[1] / s, pctSum[0] / s,
            scenarioWins, p
        };
    }

    static void load() throws Exception {
        List<DatasetLoader.JobRecord> jobs = DatasetLoader.loadDataset("dataset/hpc2n.swf");
        Map<String, Common> commons = new HashMap<String, Common>();

        try (BufferedReader br = new BufferedReader(new FileReader(FILE))) {
            String line = br.readLine(); // VMs,Tasks,Algorithm,Run,Seed,RU,Energy_kJ,Cost_USD,Makespan_sec
            while ((line = br.readLine()) != null) {
                if (line.trim().isEmpty()) continue;
                String[] c = line.split(",");
                int vms = Integer.parseInt(c[0].trim());
                int tasks = Integer.parseInt(c[1].trim());
                String alg = c[2].trim();
                String seed = c[4].trim();
                double ru = Double.parseDouble(c[5]);
                double en = Double.parseDouble(c[6]);
                double co = Double.parseDouble(c[7]);
                double ms = Double.parseDouble(c[8]);

                String sc = vms + "_" + tasks;
                if (!commons.containsKey(sc)) {
                    double[] len = DatasetLoader.toTaskLengths(jobs.subList(0, tasks), 1000.0);
                    commons.put(sc, new Common(new Model(len, vms, 1L)));
                    scenarios.add(sc);
                }
                Common cm = commons.get(sc);
                double fitness = 0.25 * ms / cm.refMakespan + 0.25 * co / cm.refCost
                               + 0.25 * en / cm.refEnergy + 0.25 * (1.0 - ru);

                runs.put(sc + "|" + alg + "|" + seed, new double[] {ru, en, co, ms, fitness});
                algs.add(alg);
            }
        }
    }
}