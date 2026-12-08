package ewoa;

import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.util.List;

public class Experiment {

    static final int[] TASKS = {250, 500, 1000, 1500, 2000};
    static final int[] VMS = {40, 80, 120};
    static final int RUNS = 10;
    static final int POP = 30, ITER = 100;

    public static void main(String[] args) {

        // Phase 1: EWOA against the standalone algorithms
        String[] names = {
                "EWOA", "WOA", "GA", "ACO", "PSO", "DE", "SA", "HHO", "ABC", "GWO",
                "EWOAGA", "EWOAACO", "EWOAPSO", "EWOADE", "EWOASA", "EWOAHHO", "EWOAABC"
            };

        String individualFile = "experiment_results_individual.csv";
        String averageFile = "experiment_results_averages.csv";

        try (
            PrintWriter individualWriter =
                new PrintWriter(new FileWriter(individualFile));

            PrintWriter averageWriter =
                new PrintWriter(new FileWriter(averageFile))
        ) {

            individualWriter.println(
                "VMs,Tasks,Algorithm,Run,Seed,RU,Energy_kJ,Cost_USD,Makespan_sec"
            );

            averageWriter.println(
                "VMs,Tasks,Algorithm,RU_mean,RU_SD," +
                "Energy_mean,Energy_SD,Cost_mean,Cost_SD," +
                "Makespan_mean,Makespan_SD"
            );

            List<DatasetLoader.JobRecord> hpc2nJobs =
                DatasetLoader.loadDataset("dataset/hpc2n.swf");

            System.out.println("HPC2N jobs loaded: " + hpc2nJobs.size());

            for (int vms : VMS) {

                System.out.println("\n===== VMs = " + vms + " =====");

                for (int tasks : TASKS) {

                    if (hpc2nJobs.size() < tasks) {
                        throw new IOException(
                            "Not enough HPC2N jobs for this experiment."
                        );
                    }

                    List<DatasetLoader.JobRecord> selectedJobs =
                        hpc2nJobs.subList(0, tasks);

                    double[] taskLengths =
                        DatasetLoader.toTaskLengths(selectedJobs, 1000.0);

                    Model model = new Model(taskLengths, vms, 1L);

                    for (String name : names) {

                        double[] ruValues = new double[RUNS];
                        double[] enValues = new double[RUNS];
                        double[] coValues = new double[RUNS];
                        double[] msValues = new double[RUNS];

                        double ruSum = 0;
                        double enSum = 0;
                        double coSum = 0;
                        double msSum = 0;

                        for (int s = 1; s <= RUNS; s++) {

                            long seed = 1000L + s;

                            int[] assignment =
                                run(name, model, seed);

                            double[] result =
                                model.evaluate(assignment);

                            double ms = result[0];
                            double co = result[1];
                            double ru = result[2];
                            double en = result[3];

                            ruValues[s - 1] = ru;
                            enValues[s - 1] = en;
                            coValues[s - 1] = co;
                            msValues[s - 1] = ms;

                            ruSum += ru;
                            enSum += en;
                            coSum += co;
                            msSum += ms;

                            // Save every individual run.
                            individualWriter.printf(
                                "%d,%d,%s,%d,%d,%.8f,%.8f,%.8f,%.8f%n",
                                vms, tasks, name, s, seed,
                                ru, en, co, ms
                            );
                        }

                        double avgRu = ruSum / RUNS;
                        double avgEn = enSum / RUNS;
                        double avgCo = coSum / RUNS;
                        double avgMs = msSum / RUNS;

                        double sdRu = sampleSD(ruValues, avgRu);
                        double sdEn = sampleSD(enValues, avgEn);
                        double sdCo = sampleSD(coValues, avgCo);
                        double sdMs = sampleSD(msValues, avgMs);

                        // Save mean and sample standard deviation.
                        averageWriter.printf(
                            "%d,%d,%s,%.8f,%.8f,%.8f,%.8f," +
                            "%.8f,%.8f,%.8f,%.8f%n",
                            vms, tasks, name,
                            avgRu, sdRu,
                            avgEn, sdEn,
                            avgCo, sdCo,
                            avgMs, sdMs
                        );

                        System.out.printf(
                            "Tasks=%d | %s | Makespan=%.2f | " +
                            "Energy=%.2f | Cost=%.2f | RU=%.4f%n",
                            tasks, name, avgMs, avgEn, avgCo, avgRu
                        );

                        individualWriter.flush();
                        averageWriter.flush();
                    }
                }
            }

            System.out.println("\nExperiment completed.");
            System.out.println("Individual results: " + individualFile);
            System.out.println("Average results: " + averageFile);

        } catch (IOException e) {
            System.err.println(
                "Experiment file error: " + e.getMessage()
            );
        }
    }

    // Sample standard deviation (n - 1 denominator).
    static double sampleSD(double[] values, double mean) {

        if (values.length < 2) return 0.0;

        double sumSquares = 0.0;

        for (double value : values) {
            double difference = value - mean;
            sumSquares += difference * difference;
        }

        return Math.sqrt(sumSquares / (values.length - 1));
    }

    public static int[] run(String name, Model m, long seed) {

        switch (name) {
            case "WOA":
                return new WOA(m).run(POP, ITER, seed);

            case "EWOA":
                return new EWOA(m).run(POP, ITER, seed);

            case "GA":
                return new GA(m).run(POP, ITER, seed);

            case "ACO":
                return new ACO(m).run(POP, ITER, seed);

            case "GWO":
                return new GWO(m).run(POP, ITER, seed);

            case "HHO":
                return new HHO(m).run(POP, ITER, seed);

            case "PSO":
                return new PSO(m).run(POP, ITER, seed);

            case "DE":
                return new DE(m).run(POP, ITER, seed);

            case "SA":
                return new SA(m).run(POP, ITER, seed);

            case "ABC":
                return new ABC(m).run(POP, ITER, seed);
                
            case "EWOAGA":
                return new EWOAGA(m).run(POP, ITER, seed);

            case "EWOAACO":
                return new EWOAACO(m).run(POP, ITER, seed);

            case "EWOAPSO":
                return new EWOAPSO(m).run(POP, ITER, seed);

            case "EWOADE":
                return new EWOADE(m).run(POP, ITER, seed);

            case "EWOASA":
                return new EWOASA(m).run(POP, ITER, seed);

            case "EWOAHHO":
                return new EWOAHHO(m).run(POP, ITER, seed);

            case "EWOAABC":
                return new EWOAABC(m).run(POP, ITER, seed);

            default:
                throw new IllegalArgumentException(
                    "Unknown algorithm: " + name
                );
        }
    }
}