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

    private static boolean isBuiltin(String command) {
        return Set.of("exit", "echo", "type", "pwd", "cd", "jobs").contains(command);
    }

    private static String stripAmp(String cmd) {
        return cmd.endsWith(" &") ? cmd.substring(0, cmd.length() - 2) : cmd;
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

    // ✅ FIXED JOBS IMPLEMENTATION
    private static void handleJobs(PrintStream out) {

        List<JobInfo> done = new ArrayList<>();
        List<JobInfo> running = new ArrayList<>();

        // 1. SNAPSHOT CLASSIFICATION
        for (JobInfo job : backgroundJobs) {
            if (job.process.isAlive()) {
                running.add(job);
            } else {
                done.add(job);
            }
        }

        // 2. PRINT DONE FIRST (deterministic output)
        for (JobInfo job : done) {
            out.printf("[%d]+  Done                    %s%n",
                    job.jobNumber,
                    stripAmp(job.command));
        }

        // 3. PRINT RUNNING
        for (JobInfo job : running) {
            out.printf("[%d]+  Running                 %s%n",
                    job.jobNumber,
                    job.command);
        }

        // 4. REMOVE DONE JOBS AFTER SNAPSHOT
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
            // JOBS COMMAND (FIXED)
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