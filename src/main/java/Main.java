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

    private static class RedirectInfo {
        List<String> args;
        String stdoutFile;
        boolean stdoutAppend;
        String stderrFile;
        boolean stderrAppend;

        RedirectInfo(List<String> args,
                     String stdoutFile, boolean stdoutAppend,
                     String stderrFile, boolean stderrAppend) {
            this.args = args;
            this.stdoutFile = stdoutFile;
            this.stdoutAppend = stdoutAppend;
            this.stderrFile = stderrFile;
            this.stderrAppend = stderrAppend;
        }
    }

    private static List<JobInfo> backgroundJobs = new ArrayList<>();
    private static int lastJobId = -1;
    private static int prevJobId = -1;

    private static final Set<String> builtins = Set.of(
            "exit", "echo", "type", "pwd", "cd", "jobs"
    );

    // =========================
    // JOB NUMBERING
    // =========================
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
    // FIXED REDIRECTION PARSER
    // =========================
    private static RedirectInfo extractRedirections(List<String> parts) {

        List<String> cmd = new ArrayList<>();

        String stdoutFile = null;
        boolean stdoutAppend = false;

        String stderrFile = null;
        boolean stderrAppend = false;

        for (int i = 0; i < parts.size(); i++) {

            String token = parts.get(i);

            switch (token) {

                case ">":
                case "1>":
                    stdoutAppend = false;
                    stdoutFile = parts.get(++i);
                    break;

                case ">>":
                case "1>>":
                    stdoutAppend = true;
                    stdoutFile = parts.get(++i);
                    break;

                case "2>":
                    stderrAppend = false;
                    stderrFile = parts.get(++i);
                    break;

                case "2>>":
                    stderrAppend = true;
                    stderrFile = parts.get(++i);
                    break;

                default:
                    cmd.add(token);
            }
        }

        return new RedirectInfo(cmd, stdoutFile, stdoutAppend, stderrFile, stderrAppend);
    }

    // =========================
    // TYPE BUILTIN
    // =========================
    private static void handleType(List<String> parts) {

        if (parts.size() < 2) {
            System.out.println("type: not found");
            return;
        }

        String arg = parts.get(1);

        if (builtins.contains(arg)) {
            System.out.println(arg + " is a shell builtin");
            return;
        }

        String path = System.getenv("PATH");
        if (path != null) {
            for (String dir : path.split(File.pathSeparator)) {
                File f = new File(dir, arg);
                if (f.exists() && f.canExecute()) {
                    System.out.println(arg + " is " + f.getAbsolutePath());
                    return;
                }
            }
        }

        System.out.println(arg + ": not found");
    }

    // =========================
    // JOBS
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
    // MAIN
    // =========================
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
            // BUILTINS
            // =========================
            if (builtins.contains(command)) {

                if (command.equals("jobs")) {
                    handleJobs(System.out);
                    continue;
                }

                if (command.equals("type")) {
                    handleType(parts);
                    continue;
                }

                if (command.equals("echo")) {
                    System.out.println(String.join(" ", parts.subList(1, parts.size())));
                    continue;
                }

                if (command.equals("pwd")) {
                    System.out.println(currentDir.getAbsolutePath());
                    continue;
                }

                if (command.equals("cd")) {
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
                    continue;
                }
            }

            // =========================
            // REDIRECTION FIX APPLIED HERE
            // =========================
            RedirectInfo ri = extractRedirections(parts);
            parts = ri.args;

            if (parts.isEmpty()) continue;

            // =========================
            // EXTERNAL COMMAND
            // =========================
            File exec = new File(parts.get(0));
            String path = System.getenv("PATH");

            if (path != null) {
                boolean found = false;
                for (String dir : path.split(File.pathSeparator)) {
                    File f = new File(dir, parts.get(0));
                    if (f.exists() && f.canExecute()) {
                        exec = f;
                        found = true;
                        break;
                    }
                }
                if (!found && !exec.exists()) {
                    System.out.println(command + ": command not found");
                    continue;
                }
            }

            ProcessBuilder pb = new ProcessBuilder(parts);
            pb.directory(currentDir);

            // stdout
            if (ri.stdoutFile != null) {
                pb.redirectOutput(ri.stdoutAppend
                        ? ProcessBuilder.Redirect.appendTo(new File(ri.stdoutFile))
                        : ProcessBuilder.Redirect.to(new File(ri.stdoutFile)));
            } else {
                pb.redirectOutput(ProcessBuilder.Redirect.INHERIT);
            }

            // stderr
            if (ri.stderrFile != null) {
                pb.redirectError(ri.stderrAppend
                        ? ProcessBuilder.Redirect.appendTo(new File(ri.stderrFile))
                        : ProcessBuilder.Redirect.to(new File(ri.stderrFile)));
            } else {
                pb.redirectError(ProcessBuilder.Redirect.INHERIT);
            }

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