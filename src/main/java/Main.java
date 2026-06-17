import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.List;

public class Main {

    private static File currentDirectory =
            new File(System.getProperty("user.dir"));

    public static void main(String[] args) throws Exception {

        BufferedReader reader =
                new BufferedReader(new InputStreamReader(System.in));

        while (true) {

            System.out.print("$ ");
            System.out.flush();

            String line = reader.readLine();
            if (line == null) break;

            List<String> tokens = tokenize(line);
            if (tokens.isEmpty()) continue;

            Command parsed = parseRedirection(tokens);
            List<String> argsList = parsed.args;

            if (argsList.isEmpty()) continue;

            String command = argsList.get(0);

            // ---------------- EXIT ----------------
            if ("exit".equals(command)) {
                System.exit(0);
            }

            // ---------------- PWD ----------------
            if ("pwd".equals(command)) {
                writeOutput(currentDirectory.getAbsolutePath(), parsed.outputFile);
                continue;
            }

            // ---------------- CD ----------------
            if ("cd".equals(command)) {
                String target = (argsList.size() < 2 || "~".equals(argsList.get(1)))
                        ? System.getenv("HOME")
                        : argsList.get(1);

                try {
                    File dir = new File(target);

                    if (!dir.isAbsolute()) {
                        dir = new File(currentDirectory, target);
                    }

                    dir = dir.getCanonicalFile();

                    if (dir.exists() && dir.isDirectory()) {
                        currentDirectory = dir;
                    } else {
                        System.out.println(
                                "cd: " + target + ": No such file or directory");
                    }

                } catch (Exception e) {
                    System.out.println(
                            "cd: " + target + ": No such file or directory");
                }

                continue;
            }

            // ---------------- TYPE ----------------
            if ("type".equals(command)) {
                if (argsList.size() < 2) continue;

                String target = argsList.get(1);

                if (isBuiltin(target)) {
                    writeOutput(target + " is a shell builtin", parsed.outputFile);
                } else {
                    String path = findExecutable(target);
                    if (path != null) {
                        writeOutput(target + " is " + path, parsed.outputFile);
                    } else {
                        writeOutput(target + ": not found", parsed.outputFile);
                    }
                }

                continue;
            }

            // ---------------- ECHO ----------------
            if ("echo".equals(command)) {
                StringBuilder sb = new StringBuilder();

                for (int i = 1; i < argsList.size(); i++) {
                    if (i > 1) sb.append(" ");
                    sb.append(argsList.get(i));
                }

                writeOutput(sb.toString(), parsed.outputFile);
                continue;
            }

            // ---------------- EXTERNAL ----------------
            runExternal(argsList, parsed.outputFile);
        }
    }

    // =====================================================
    // REDIRECTION
    // =====================================================

    static class Command {
        List<String> args;
        String outputFile;

        Command(List<String> args, String outputFile) {
            this.args = args;
            this.outputFile = outputFile;
        }
    }

    private static Command parseRedirection(List<String> tokens) {
        List<String> cmd = new ArrayList<>();
        String outputFile = null;

        for (int i = 0; i < tokens.size(); i++) {
            String t = tokens.get(i);

            if ((t.equals(">") || t.equals("1>")) && i + 1 < tokens.size()) {
                outputFile = tokens.get(i + 1);
                i++;
            } else {
                cmd.add(t);
            }
        }

        return new Command(cmd, outputFile);
    }

    private static void writeOutput(String text, String file) {
        if (file != null) {
            try (FileWriter fw = new FileWriter(file, false)) {
                fw.write(text);
            } catch (IOException ignored) {}
        } else {
            System.out.print(text);

            // ✅ CRITICAL FIX: ensure clean separation from prompt
            if (!text.endsWith("\n")) {
                System.out.print("\n");
            }
        }
    }

    // =====================================================
    // EXTERNAL COMMAND EXECUTION
    // =====================================================

    private static void runExternal(List<String> tokens, String outputFile) {
        try {
            String cmd = tokens.get(0);
            String exec = findExecutable(cmd);

            if (exec == null) {
                if (outputFile == null) {
                    System.out.println(cmd + ": command not found");
                }
                return;
            }

            List<String> command = new ArrayList<>();
            command.add(cmd); // argv[0] must be original name

            for (int i = 1; i < tokens.size(); i++) {
                command.add(tokens.get(i));
            }

            ProcessBuilder pb = new ProcessBuilder(command);
            pb.directory(currentDirectory);

            Process process = pb.start();

            ByteArrayOutputStream out = new ByteArrayOutputStream();
            InputStream in = process.getInputStream();
            InputStream err = process.getErrorStream();

            byte[] buf = new byte[8192];
            int n;

            while ((n = in.read(buf)) != -1) {
                out.write(buf, 0, n);
            }

            while ((n = err.read(buf)) != -1) {
                System.out.write(buf, 0, n);
            }

            process.waitFor();

            String output = out.toString().trim(); // ✅ IMPORTANT FIX

            if (outputFile != null) {
                writeFile(outputFile, output);
            } else {
                System.out.print(output);

                // ✅ CRITICAL FIX: prevents "$" joining output
                if (!output.isEmpty() && !output.endsWith("\n")) {
                    System.out.print("\n");
                }
            }

        } catch (Exception e) {
            System.out.println(tokens.get(0) + ": command not found");
        }
    }

    private static void writeFile(String file, String content) {
        try (FileWriter fw = new FileWriter(file, false)) {
            fw.write(content);
        } catch (IOException ignored) {}
    }

    // =====================================================
    // PATH RESOLUTION
    // =====================================================

    private static String findExecutable(String command) {
        String pathEnv = System.getenv("PATH");
        if (pathEnv == null) return null;

        String[] paths = pathEnv.split(File.pathSeparator);

        for (String p : paths) {
            File f = new File(p, command);
            if (f.exists() && f.canExecute()) {
                return f.getAbsolutePath();
            }
        }
        return null;
    }

    private static boolean isBuiltin(String cmd) {
        return cmd.equals("echo")
                || cmd.equals("exit")
                || cmd.equals("pwd")
                || cmd.equals("cd")
                || cmd.equals("type");
    }

    // =====================================================
    // TOKENIZER
    // =====================================================

    private static List<String> tokenize(String input) {
        List<String> result = new ArrayList<>();
        StringBuilder cur = new StringBuilder();

        int i = 0;

        while (i < input.length()) {

            while (i < input.length()
                    && Character.isWhitespace(input.charAt(i))) {

                if (cur.length() > 0) {
                    result.add(cur.toString());
                    cur.setLength(0);
                }
                i++;
            }

            while (i < input.length()
                    && !Character.isWhitespace(input.charAt(i))) {

                char c = input.charAt(i);

                // single quotes
                if (c == '\'') {
                    i++;
                    while (i < input.length()
                            && input.charAt(i) != '\'') {
                        cur.append(input.charAt(i++));
                    }
                    if (i < input.length()) i++;
                }

                // double quotes
                else if (c == '"') {
                    i++;
                    while (i < input.length()
                            && input.charAt(i) != '"') {

                        char ch = input.charAt(i);

                        if (ch == '\\' && i + 1 < input.length()) {
                            char next = input.charAt(i + 1);
                            if (next == '"' || next == '\\') {
                                cur.append(next);
                                i += 2;
                                continue;
                            }
                        }

                        cur.append(ch);
                        i++;
                    }
                    if (i < input.length()) i++;
                }

                // unquoted
                else {
                    if (c == '\\' && i + 1 < input.length()) {
                        cur.append(input.charAt(i + 1));
                        i += 2;
                    } else {
                        cur.append(c);
                        i++;
                    }
                }
            }

            if (cur.length() > 0) {
                result.add(cur.toString());
                cur.setLength(0);
            }
        }

        return result;
    }
}