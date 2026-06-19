import java.io.File;
import java.io.PrintStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Scanner;
import java.util.Set;

public class Main {

    private static class JobInfo {
        int jobNumber;
        Process process;
        String command;

        JobInfo(int jobNumber, Process process, String command) {
            this.jobNumber = jobNumber;
            this.process = process;
            this.command = command;
        }
    }

    private static List<JobInfo> backgroundJobs = new ArrayList<>();

    // job marker tracking
    private static int lastJobId = -1;
    private static int prevJobId = -1;

    private static boolean isBuiltin(String cmd) {
        return Set.of("exit", "echo", "type", "pwd", "cd", "jobs").contains(cmd);
    }

    private static int getNextJobNumber() {
        int n = 1;
        while (true) {
            boolean found = false;
            for (JobInfo j : backgroundJobs) {
                if (j.jobNumber == n) {
                    found = true;
                    break;
                }
            }
            if (!found) return n;
            n++;
        }
    }

    private static String stripAmp(String cmd) {
        return cmd.endsWith(" &") ? cmd.substring(0, cmd.length() - 2) : cmd;
    }

    private static char getMarker(int jobId) {
        if (jobId == lastJobId) return '+';
        if (jobId == prevJobId) return '-';
        return ' ';
    }

    // =========================
    // JOBS IMPLEMENTATION
    // =========================
    private static void handleJobs(PrintStream out) {

        List<JobInfo> done = new ArrayList<>();
        List<JobInfo> running = new ArrayList<>();

        for (JobInfo job : backgroundJobs) {
            if (job.process.isAlive()) {
                running.add(job);
            } else {
                done.add(job);
            }
        }

        // DONE FIRST (required by test)
        for (JobInfo job : done) {
            out.printf("[%d]%c  Done                    %s%n",
                    job.jobNumber,
                    getMarker(job.jobNumber),
                    stripAmp(job.command));
        }

        // RUNNING
        for (JobInfo job : running) {
            out.printf("[%d]%c  Running                 %s%n",
                    job.jobNumber,
                    getMarker(job.jobNumber),
                    job.command);
        }

        // remove finished jobs
        backgroundJobs.removeAll(done);
    }

    public static void main(String[] args) throws Exception {

        Scanner sc = new Scanner(System.in);

        File currentDir = new File(System.getProperty("user.dir")).getAbsoluteFile();

        while (true) {

            System.out.print("$ ");
            System.out.flush();

            String line = sc.nextLine();
            if (line == null || line.isEmpty()) continue;

            List<String> parts = Arrays.asList(line.split(" "));

            boolean background = false;

            if (parts.get(parts.size() - 1).equals("&")) {
                background = true;
                parts = parts.subList(0, parts.size() - 1);
            }

            String command = parts.get(0);

            if (command.equals("exit")) break;

            // =========================
            // JOBS
            // =========================
            if (command.equals("jobs")) {
                handleJobs(System.out);
                continue;
            }

            // =========================
            // EXECUTION
            // =========================
            ProcessBuilder pb = new ProcessBuilder(parts);
            pb.directory(currentDir);
            pb.inheritIO();

            try {
                Process process = pb.start();

                if (background) {

                    int jobNo = getNextJobNumber();
                    String cmdStr = String.join(" ", parts) + " &";

                    backgroundJobs.add(new JobInfo(jobNo, process, cmdStr));

                    // update job history pointers
                    prevJobId = lastJobId;
                    lastJobId = jobNo;

                    System.out.println("[" + jobNo + "] " + process.pid());

                } else {
                    process.waitFor();
                }

            } catch (Exception e) {
                System.out.println(command + ": command not found");
            }
        }

        sc.close();
    }
}