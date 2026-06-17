import java.io.BufferedReader;
import java.io.File;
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

            String command = tokens.get(0);

            
            if ("exit".equals(command)) {
                System.exit(0);
            }

            // pwd
            if ("pwd".equals(command)) {
                System.out.println(currentDirectory.getAbsolutePath());
                continue;
            }

            // cd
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

            // type
            if ("type".equals(command)) {
                if (tokens.size() < 2) continue;

                String target = tokens.get(1);

                if (isBuiltin(target)) {
                    System.out.println(target + " is a shell builtin");
                } else {
                    String path = findExecutable(target);
                    if (path != null) {
                        System.out.println(target + " is " + path);
                    } else {
                        System.out.println(target + ": not found");
                    }
                }

                continue;
            }

            // echo
            if ("echo".equals(command)) {
                for (int i = 1; i < tokens.size(); i++) {
                    if (i > 1) System.out.print(" ");
                    System.out.print(tokens.get(i));
                }
                System.out.println();
                continue;
            }

            runExternal(tokens);
        }
    }

    // ---------------- EXECUTION ----------------

    private static void runExternal(List<String> tokens) {
        try {
            String cmd = tokens.get(0);
            String exec = findExecutable(cmd);

            if (exec == null) {
                System.out.println(cmd + ": command not found");
                return;
            }

            List<String> command = new ArrayList<>();

            // IMPORTANT: argv[0] must be original name
            command.add(cmd);

            for (int i = 1; i < tokens.size(); i++) {
                command.add(tokens.get(i));
            }

            ProcessBuilder pb = new ProcessBuilder(command);
            pb.directory(currentDirectory);
            pb.redirectErrorStream(true);

            Process process = pb.start();

            try (InputStream is = process.getInputStream()) {
                byte[] buffer = new byte[8192];
                int n;

                while ((n = is.read(buffer)) != -1) {
                    System.out.write(buffer, 0, n);
                }
                System.out.flush();
            }

            process.waitFor();

        } catch (Exception e) {
            System.out.println(tokens.get(0) + ": command not found");
        }
    }

    // ---------------- PATH ----------------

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

    // ---------------- TOKENIZER ----------------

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