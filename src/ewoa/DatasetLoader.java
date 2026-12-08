package ewoa;

import java.io.BufferedReader;
import java.io.FileReader;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

public class DatasetLoader {

    public static class JobRecord {

        private final long jobId;
        private final long submitTime;
        private final long waitTime;
        private final long runTime;
        private final int allocatedProcessors;
        private final int requestedProcessors;

        public JobRecord(long jobId, long submitTime,
                long waitTime, long runTime,
                int allocatedProcessors,
                int requestedProcessors) {

            this.jobId = jobId;
            this.submitTime = submitTime;
            this.waitTime = waitTime;
            this.runTime = runTime;
            this.allocatedProcessors = allocatedProcessors;
            this.requestedProcessors = requestedProcessors;
        }

        public long getJobId() {
            return jobId;
        }

        public long getSubmitTime() {
            return submitTime;
        }

        public long getWaitTime() {
            return waitTime;
        }

        public long getRunTime() {
            return runTime;
        }

        public int getAllocatedProcessors() {
            return allocatedProcessors;
        }

        public int getRequestedProcessors() {
            return requestedProcessors;
        }
    }

    public static List<JobRecord> loadDataset(String filePath)
            throws IOException {

        List<JobRecord> jobs = new ArrayList<JobRecord>();

        try (BufferedReader br =
                new BufferedReader(new FileReader(filePath))) {

            String line;
            int lineNumber = 0;

            while ((line = br.readLine()) != null) {

                lineNumber++;
                line = line.trim();

                // Skip empty lines and SWF comments
                if (line.isEmpty() || line.startsWith(";")) {
                    continue;
                }

                String[] fields = line.split("\\s+");

                if (fields.length < 18) {
                    throw new IOException(
                        "Invalid SWF record at line " + lineNumber);
                }

                try {
                    long jobId = Long.parseLong(fields[0]);
                    long submitTime = Long.parseLong(fields[1]);
                    long waitTime = Long.parseLong(fields[2]);
                    long runTime = Long.parseLong(fields[3]);

                    int allocatedProcessors =
                            Integer.parseInt(fields[4]);

                    int requestedProcessors =
                            Integer.parseInt(fields[7]);

                    JobRecord job = new JobRecord(
                            jobId,
                            submitTime,
                            waitTime,
                            runTime,
                            allocatedProcessors,
                            requestedProcessors);

                    jobs.add(job);

                } catch (NumberFormatException e) {
                    throw new IOException(
                        "Invalid numeric value at line " + lineNumber,
                        e);
                }
            }
        }

        return jobs;
    }
    
    public static double[] toTaskLengths(
            List<JobRecord> jobs, double referenceMips) {

        double[] lengths = new double[jobs.size()];

        for (int i = 0; i < jobs.size(); i++) {
            JobRecord job = jobs.get(i);

            // Convert runtime and allocated processors into total MI
            lengths[i] = job.getRunTime()
                    * job.getAllocatedProcessors()
                    * referenceMips;
        }

        return lengths;
    }
    public static void main(String[] args) throws Exception {

        String filePath = "dataset/hpc2n.swf";

        List<JobRecord> jobs = loadDataset(filePath);

        System.out.println("HPC2N DATASET LOADING TEST");
        System.out.println("--------------------------");
        System.out.println("Total valid jobs loaded: " + jobs.size());

        if (!jobs.isEmpty()) {
            JobRecord first = jobs.get(0);

            System.out.println("First job ID: " + first.getJobId());
            System.out.println("First job runtime: " + first.getRunTime());
            System.out.println("First job requested processors: "
                    + first.getRequestedProcessors());
            System.out.println("First job allocated processors: "
                    + first.getAllocatedProcessors());
        }
    }
}
