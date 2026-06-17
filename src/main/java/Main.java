import java.io.BufferedReader;
import java.io.File;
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

            if (line == null) {
                break;
            }

            List<String> tokens = tokenize(line);

            if (tokens.isEmpty()) {
                continue;
            }

            String command = tokens.get(0);

            // exit
            if ("exit".equals(command)) {
                if (tokens.size() > 1 && "0".equals(tokens.get(1))) {
                    break;
                }
                continue;
            }

            // pwd
            if ("pwd".equals(command)) {
                System.out.println(currentDirectory.getAbsolutePath());
                continue;
            }

            // cd
            if ("cd".equals(command)) {
                String target;

                if (tokens.size() < 2 || "~".equals(tokens.get(1))) {
                    target = System.getenv("HOME");
                } else {
                    target = tokens.get(1);
                }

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
                } catch (IOException e) {
                    System.out.println(
                            "cd: " + target + ": No such file or directory");
                }

                continue;
            }

            // type
            if ("type".equals(command)) {
                if (tokens.size() < 2) {
                    continue;
                }

                String target = tokens.get(1);

                if (target.equals("echo")
                        || target.equals("exit")
                        || target.equals("type")
                        || target.equals("pwd")
                        || target.equals("cd")) {

                    System.out.println(target + " is a shell builtin");
                } else {
                    String executable = findExecutable(target);

                    if (executable != null) {
                        System.out.println(target + " is " + executable);
                    } else {
                        System.out.println(target + ": not found");
                    }
                }

                continue;
            }

            // echo
            if ("echo".equals(command)) {
                for (int i = 1; i < tokens.size(); i++) {
                    if (i > 1) {
                        System.out.print(" ");
                    }
                    System.out.print(tokens.get(i));
                }

                System.out.println();
                continue;
            }

            runExternal(tokens);
        }
    }

    private static String findExecutable(String command) {
        String pathEnv = System.getenv("PATH");

        if (pathEnv == null) {
            return null;
        }

        String[] paths = pathEnv.split(File.pathSeparator);

        for (String path : paths) {
            File file = new File(path, command);

            if (file.exists() && file.canExecute()) {
                return file.getAbsolutePath();
            }
        }

        return null;
    }

    private static void runExternal(List<String> tokens) {
        try {
            String executable = findExecutable(tokens.get(0));

            if (executable == null) {
                System.out.println(tokens.get(0) + ": command not found");
                return;
            }

            List<String> command = new ArrayList<>();
            command.add(executable);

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

    private static List<String> tokenize(String input) {
        List<String> result = new ArrayList<>();
        StringBuilder current = new StringBuilder();

        int i = 0;

        while (i < input.length()) {

            while (i < input.length()
                    && Character.isWhitespace(input.charAt(i))) {

                if (current.length() > 0) {
                    result.add(current.toString());
                    current.setLength(0);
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
                        current.append(input.charAt(i));
                        i++;
                    }

                    if (i < input.length()) {
                        i++;
                    }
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
                                current.append(next);
                                i += 2;
                                continue;
                            }
                        }

                        current.append(ch);
                        i++;
                    }

                    if (i < input.length()) {
                        i++;
                    }
                }

                // unquoted text
                else {
                    if (c == '\\' && i + 1 < input.length()) {
                        current.append(input.charAt(i + 1));
                        i += 2;
                    } else {
                        current.append(c);
                        i++;
                    }
                }
            }

            if (current.length() > 0) {
                result.add(current.toString());
                current.setLength(0);
            }
        }

        return result;
    }
}