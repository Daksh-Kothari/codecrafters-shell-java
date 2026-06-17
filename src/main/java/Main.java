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

            RedirCommand parsed = parseRedirection(line);
            List<String> tokens = parsed.args;

            if (tokens.isEmpty()) continue;

            String command = tokens.get(0);

            // ---------------- EXIT ----------------
            if ("exit".equals(command)) {
                System.exit(0);
            }

            // ---------------- PWD ----------------
            if ("pwd".equals(command)) {
                writeOut(currentDirectory.getAbsolutePath(),
                        parsed.stdoutFile);
                continue;
            }

            // ---------------- CD ----------------
            if ("cd".equals(command)) {
                String target = (tokens.size() < 2 || "~".equals(tokens.get(1)))
                        ? System.getenv("HOME")
                        : tokens.get(1);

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
                if (tokens.size() < 2) continue;

                String target = tokens.get(1);

                if (isBuiltin(target)) {
                    writeOut(target + " is a shell builtin",
                            parsed.stdoutFile);
                } else {
                    String path = findExecutable(target);

                    if (path != null) {
                        writeOut(target + " is " + path,
                                parsed.stdoutFile);
                    } else {
                        writeOut(target + ": not found",
                                parsed.stdoutFile);
                    }
                }

                continue;
            }

            // ---------------- ECHO ----------------
            if ("echo".equals(command)) {

                StringBuilder sb = new StringBuilder();

                for (int i = 1; i < tokens.size(); i++) {
                    if (i > 1) sb.append(" ");
                    sb.append(tokens.get(i));
                }

                writeOut(sb.toString(),
                        parsed.stdoutFile);

                continue;
            }

            // ---------------- EXTERNAL ----------------
            runExternal(tokens,
                    parsed.stdoutFile,
                    parsed.stderrFile);
        }
    }

    // =====================================================
    // REDIRECTION
    // =====================================================

    static class RedirCommand {
        List<String> args;
        String stdoutFile;
        String stderrFile;

        RedirCommand(List<String> args,
                     String stdoutFile,
                     String stderrFile) {
            this.args = args;
            this.stdoutFile = stdoutFile;
            this.stderrFile = stderrFile;
        }
    }

    private static RedirCommand parseRedirection(String input) {

        List<String> tokens = tokenize(input);

        List<String> args = new ArrayList<>();
        String stdoutFile = null;
        String stderrFile = null;

        for (int i = 0; i < tokens.size(); i++) {

            String t = tokens.get(i);

            if ((t.equals(">") || t.equals("1>")) && i + 1 < tokens.size()) {
                stdoutFile = tokens.get(i + 1);
                i++;
            }

            else if (t.equals("2>") && i + 1 < tokens.size()) {
                stderrFile = tokens.get(i + 1);
                i++;
            }

            else {
                args.add(t);
            }
        }

        return new RedirCommand(args, stdoutFile, stderrFile);
    }

    // =====================================================
    // OUTPUT
    // =====================================================

    private static void writeOut(String text, String file) {

        if (file != null) {
            try (FileWriter fw = new FileWriter(file, false)) {
                fw.write(text);
            } catch (IOException ignored) {}
        } else {
            System.out.print(text);

            if (!text.endsWith("\n")) {
                System.out.print("\n");
            }
        }
    }

    // =====================================================
    // EXTERNAL COMMAND EXECUTION (FINAL FIXED)
    // =====================================================

    private static void runExternal(List<String> tokens,
                                   String stdoutFile,
                                   String stderrFile) {

        try {
            String cmd = tokens.get(0);
            String exec = findExecutable(cmd);

            if (exec == null) {
                String msg = cmd + ": command not found";

                if (stderrFile != null) {
                    writeFile(stderrFile, msg + "\n");
                } else {
                    System.out.println(msg);
                }
                return;
            }

            List<String> command = new ArrayList<>();
            command.add(cmd);

            for (int i = 1; i < tokens.size(); i++) {
                command.add(tokens.get(i));
            }

            ProcessBuilder pb = new ProcessBuilder(command);
            pb.directory(currentDirectory);

            Process process = pb.start();

            ByteArrayOutputStream stdout = new ByteArrayOutputStream();
            ByteArrayOutputStream stderr = new ByteArrayOutputStream();

            InputStream in = process.getInputStream();
            InputStream err = process.getErrorStream();

            byte[] buf = new byte[8192];
            int n;

            // collect stdout
            while ((n = in.read(buf)) != -1) {
                stdout.write(buf, 0, n);
            }

            // collect stderr
            while ((n = err.read(buf)) != -1) {
                stderr.write(buf, 0, n);
            }

            process.waitFor();

            String out = stdout.toString();
            String errOut = stderr.toString();

            // stdout handling
            if (stdoutFile != null) {
                writeFile(stdoutFile, out);
            } else {
                System.out.print(out);
            }

            // stderr handling
            if (stderrFile != null) {
                writeFile(stderrFile, errOut);
            } else {
                System.out.print(errOut);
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

        for (String p : pathEnv.split(File.pathSeparator)) {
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

                if (c == '\'') {
                    i++;
                    while (i < input.length()
                            && input.charAt(i) != '\'') {
                        cur.append(input.charAt(i++));
                    }
                    if (i < input.length()) i++;
                }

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