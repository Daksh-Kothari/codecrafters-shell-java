import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;

public class Main {

    public static void main(String[] args) throws Exception {
        Scanner scanner = new Scanner(System.in);

        String currentDirectory = System.getProperty("user.dir");
        int jobCounter = 1;

        while (true) {

            String stdoutFile = null;
            String stderrFile = null;
            boolean appendStderr = false;
            boolean appendStdout = false;

            System.out.print("$ ");
            System.out.flush();

            if (!scanner.hasNextLine()) {
                break;
            }

            String input = scanner.nextLine().trim();

            if (input.isEmpty()) {
                continue;
            }

            List<String> tokens = parseCommand(input);

            boolean background = false;

            if (!tokens.isEmpty() && "&".equals(tokens.get(tokens.size() - 1))) {
                background = true;
                tokens.remove(tokens.size() - 1);
            }

            List<String> command = new ArrayList<>();

            for (int i = 0; i < tokens.size(); i++) {
                String token = tokens.get(i);

                if (">".equals(token) || "1>".equals(token)) {
                    if (i + 1 < tokens.size()) {
                        stdoutFile = tokens.get(i + 1);
                        appendStdout = false;
                    }
                    break;
                }

                if (">>".equals(token) || "1>>".equals(token)) {
                    if (i + 1 < tokens.size()) {
                        stdoutFile = tokens.get(i + 1);
                        appendStdout = true;
                    }
                    break;
                }

                if ("2>".equals(token)) {
                    if (i + 1 < tokens.size()) {
                        stderrFile = tokens.get(i + 1);
                        appendStderr = false;
                    }
                    break;
                }

                if ("2>>".equals(token)) {
                    if (i + 1 < tokens.size()) {
                        stderrFile = tokens.get(i + 1);
                        appendStderr = true;
                    }
                    break;
                }

                command.add(token);
            }

            if (command.isEmpty()) {
                continue;
            }

            if ("exit".equals(command.get(0))) {
                break;
            }

            if ("pwd".equals(command.get(0))) {
                System.out.println(currentDirectory);
                continue;
            }

            if ("jobs".equals(command.get(0))) {
                continue;
            }

            if ("type".equals(command.get(0))) {

                if (command.size() < 2) continue;

                String target = command.get(1);

                if ("echo".equals(target)
                        || "exit".equals(target)
                        || "type".equals(target)
                        || "pwd".equals(target)
                        || "cd".equals(target)
                        || "jobs".equals(target)) {

                    System.out.println(target + " is a shell builtin");
                    continue;
                }

                String pathEnv = System.getenv("PATH");

                if (pathEnv != null) {
                    String[] paths = pathEnv.split(File.pathSeparator);

                    for (String path : paths) {
                        File file = new File(path, target);

                        if (file.exists() && file.canExecute()) {
                            System.out.println(target + " is " + file.getAbsolutePath());
                            target = null;
                            break;
                        }
                    }
                }

                if (target != null) {
                    System.out.println(target + ": not found");
                }

                continue;
            }

            if ("cd".equals(command.get(0))) {

                String target;

                if (command.size() < 2 || "~".equals(command.get(1))) {
                    target = System.getenv("HOME");
                } else {
                    target = command.get(1);
                }

                File dir;

                if (new File(target).isAbsolute()) {
                    dir = new File(target);
                } else {
                    dir = new File(currentDirectory, target);
                }

                if (!dir.exists() || !dir.isDirectory()) {
                    System.out.println("cd: " + target + ": No such file or directory");
                } else {
                    currentDirectory = dir.getCanonicalPath();
                }

                continue;
            }

            try {
                ProcessBuilder pb = new ProcessBuilder(command);
                pb.directory(new File(currentDirectory));

                // ✅ IMPORTANT FIX FOR BACKGROUND + FIFO OUTPUT
                pb.inheritIO();

                // stdout redirection (if requested)
                if (stdoutFile != null) {
                    File outFile = new File(stdoutFile);
                    File parent = outFile.getParentFile();
                    if (parent != null) parent.mkdirs();

                    if (appendStdout) {
                        pb.redirectOutput(ProcessBuilder.Redirect.appendTo(outFile));
                    } else {
                        pb.redirectOutput(outFile);
                    }
                }

                // stderr redirection (if requested)
                if (stderrFile != null) {
                    File errFile = new File(stderrFile);
                    File parent = errFile.getParentFile();
                    if (parent != null) parent.mkdirs();

                    if (appendStderr) {
                        pb.redirectError(ProcessBuilder.Redirect.appendTo(errFile));
                    } else {
                        pb.redirectError(errFile);
                    }
                }

                Process process = pb.start();

                // background job
                if (background) {
                    System.out.println("[" + jobCounter + "] " + process.pid());
                    jobCounter++;
                    continue;
                }

                // foreground job
                process.waitFor();

            } catch (IOException e) {

                if (stderrFile != null) {
                    File errorFile = new File(stderrFile);
                    File parent = errorFile.getParentFile();
                    if (parent != null) parent.mkdirs();

                    try (java.io.PrintWriter writer =
                                 new java.io.PrintWriter(new java.io.FileWriter(errorFile, appendStderr))) {
                        writer.println(command.get(0) + ": command not found");
                    }
                } else {
                    System.out.println(command.get(0) + ": command not found");
                }
            }
        }
    }

    private static List<String> parseCommand(String input) {
        List<String> tokens = new ArrayList<>();
        StringBuilder current = new StringBuilder();

        boolean inSingleQuotes = false;
        boolean inDoubleQuotes = false;

        for (int i = 0; i < input.length(); i++) {
            char c = input.charAt(i);

            if (inSingleQuotes) {
                if (c == '\'') inSingleQuotes = false;
                else current.append(c);
                continue;
            }

            if (inDoubleQuotes) {
                if (c == '\\' && i + 1 < input.length()) {
                    char next = input.charAt(i + 1);
                    if (next == '"' || next == '\\' || next == '$') {
                        current.append(next);
                        i++;
                        continue;
                    }
                    current.append('\\');
                    continue;
                }

                if (c == '"') {
                    inDoubleQuotes = false;
                    continue;
                }

                current.append(c);
                continue;
            }

            if (c == '\'') {
                inSingleQuotes = true;
                continue;
            }

            if (c == '"') {
                inDoubleQuotes = true;
                continue;
            }

            if (c == '\\' && i + 1 < input.length()) {
                current.append(input.charAt(i + 1));
                i++;
                continue;
            }

            if (c == '>') {
                boolean append = (i + 1 < input.length() && input.charAt(i + 1) == '>');

                if (current.length() > 0) {
                    String prev = current.toString();

                    if ("1".equals(prev)) {
                        tokens.add(append ? "1>>" : "1>");
                    } else if ("2".equals(prev)) {
                        tokens.add(append ? "2>>" : "2>");
                    } else {
                        tokens.add(prev);
                        tokens.add(append ? ">>" : ">");
                    }

                    current.setLength(0);
                } else {
                    tokens.add(append ? ">>" : ">");
                }

                if (append) i++;
                continue;
            }

            if (Character.isWhitespace(c)) {
                if (current.length() > 0) {
                    tokens.add(current.toString());
                    current.setLength(0);
                }
                continue;
            }

            current.append(c);
        }

        if (current.length() > 0) {
            tokens.add(current.toString());
        }

        return tokens;
    }
}