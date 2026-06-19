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

    private static int lastJobId = -1;
    private static int prevJobId = -1;

    private static Set<String> builtins = Set.of(
            "exit", "echo", "type", "pwd", "cd", "jobs"
    );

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
    // JOBS (REAP + PRINT)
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

        for (JobInfo job : done) {
            out.printf("[%d]%c  Done                    %s%n",
                    job.jobNumber,
                    getMarker(job.jobNumber),
                    stripAmp(job.command));
        }

        for (JobInfo job : running) {
            out.printf("[%d]%c  Running                 %s%n",
                    job.jobNumber,
                    getMarker(job.jobNumber),
                    job.command);
        }

        backgroundJobs.removeAll(done);
    }

    // =========================
    // TYPE BUILTIN (FIXED AF3)
    // =========================
    private static void handleType(List<String> parts) {
        if (parts.size() < 2) {
            System.out.println("type: not found");
            return;
        }

        String arg = parts.get(1);

        if (builtins.contains(arg)) {
            System.out.println(arg + " is a shell builtin");
        } else {
            File executable = findExecutable(arg);
            if (executable != null) {
                System.out.println(arg + " is " + executable.getAbsolutePath());
            } else {
                System.out.println(arg + ": not found");
            }
        }
    }

    private static File findExecutable(String command) {
        String path = System.getenv("PATH");
        if (path == null) return null;

        for (String dir : path.split(File.pathSeparator)) {
            File file = new File(dir, command);
            if (file.exists() && file.canExecute()) return file;
        }
        return null;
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
            // BUILTIN ROUTER (FIXED)
            // =========================
            if (builtins.contains(command)) {

                if (command.equals("jobs")) {
                    handleJobs(System.out);
                } else if (command.equals("type")) {
                    handleType(parts);
                } else if (command.equals("echo")) {
                    System.out.println(String.join(" ", parts.subList(1, parts.size())));
                } else if (command.equals("pwd")) {
                    System.out.println(currentDir.getAbsolutePath());
                } else if (command.equals("cd")) {
                    String arg = parts.size() > 1 ? parts.get(1) : "";
                    File target = new File(arg);

                    if (!target.isAbsolute()) {
                        target = new File(currentDir, arg);
                    }

                    target = target.toPath().normalize().toAbsolutePath().toFile();

                    if (target.exists() && target.isDirectory()) {
                        currentDir = target;
                    } else {
                        System.out.println("cd: " + arg + ": No such file or directory");
                    }
                }

                continue;
            }

            // =========================
            // EXTERNAL COMMAND
            // =========================
            File executable = findExecutable(command);

            if (executable == null) {
                System.out.println(command + ": command not found");
                continue;
            }

            ProcessBuilder pb = new ProcessBuilder(parts);
            pb.directory(currentDir);
            pb.inheritIO();

            Process process = pb.start();

            if (background) {

                int jobNo = getNextJobNumber();
                String cmdStr = String.join(" ", parts) + " &";

                backgroundJobs.add(new JobInfo(jobNo, process, cmdStr));

                prevJobId = lastJobId;
                lastJobId = jobNo;

                System.out.println("[" + jobNo + "] " + process.pid());

            } else {
                process.waitFor();
            }
        }

        sc.close();
    }
}