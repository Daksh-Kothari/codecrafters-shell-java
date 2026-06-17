import java.io.BufferedReader;
import java.io.File;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Scanner;
import java.util.Set;

public class Main {

    private static File findExecutable(String command) {
        String pathEnv = System.getenv("PATH");
        String[] directories = pathEnv.split(File.pathSeparator);

        for (String dir : directories) {
            File file = new File(dir, command);

            if (file.exists() && file.canExecute()) {
                return file;
            }
        }

        return null;
    }

    private static List<String> parseCommand(String input) {
        List<String> args = new ArrayList<>();
        StringBuilder current = new StringBuilder();

        boolean inSingleQuotes = false;
        boolean inDoubleQuotes = false;

        for (int i = 0; i < input.length(); i++) {
            char c = input.charAt(i);

            // Backslash escaping outside quotes
            if (c == '\\' && !inSingleQuotes && !inDoubleQuotes) {
                if (i + 1 < input.length()) {
                    current.append(input.charAt(i + 1));
                    i++;
                }
                continue;
            }

            // Single quotes
            if (c == '\'' && !inDoubleQuotes) {
                inSingleQuotes = !inSingleQuotes;
                continue;
            }

            // Double quotes
            if (c == '"' && !inSingleQuotes) {
                inDoubleQuotes = !inDoubleQuotes;
                continue;
            }

            // Argument separator
            if (Character.isWhitespace(c)
                    && !inSingleQuotes
                    && !inDoubleQuotes) {

                if (current.length() > 0) {
                    args.add(current.toString());
                    current.setLength(0);
                }
            } else {
                current.append(c);
            }
        }

        if (current.length() > 0) {
            args.add(current.toString());
        }

        return args;
    }

    public static void main(String[] args) {
        Scanner scanner = new Scanner(System.in);

        File currentDirectory;
        try {
            currentDirectory =
                    new File(System.getProperty("user.dir"))
                            .getCanonicalFile();
        } catch (Exception e) {
            currentDirectory = new File(System.getProperty("user.dir"));
        }

        Set<String> builtins = new HashSet<>(
                Arrays.asList("echo", "exit", "type", "pwd", "cd")
        );

        while (true) {
            System.out.print("$ ");

            String input = scanner.nextLine();

            List<String> parsed = parseCommand(input);

            if (parsed.isEmpty()) {
                continue;
            }

            String command = parsed.get(0);

            // exit
            if (command.equals("exit")) {
                break;
            }

            // echo
            if (command.equals("echo")) {
                if (parsed.size() > 1) {
                    System.out.println(
                            String.join(" ", parsed.subList(1, parsed.size()))
                    );
                } else {
                    System.out.println();
                }
                continue;
            }

            // pwd
            if (command.equals("pwd")) {
                System.out.println(currentDirectory.getAbsolutePath());
                continue;
            }

            // cd
            if (command.equals("cd")) {
                String target = parsed.size() > 1 ? parsed.get(1) : "";

                try {
                    File newDirectory;

                    if (target.equals("~")) {
                        newDirectory = new File(System.getenv("HOME"));
                    } else if (target.startsWith("/")) {
                        newDirectory = new File(target);
                    } else {
                        newDirectory = new File(currentDirectory, target);
                    }

                    newDirectory = newDirectory.getCanonicalFile();

                    if (newDirectory.exists() && newDirectory.isDirectory()) {
                        currentDirectory = newDirectory;
                    } else {
                        System.out.println(
                                "cd: " + target + ": No such file or directory"
                        );
                    }
                } catch (Exception e) {
                    System.out.println(
                            "cd: " + target + ": No such file or directory"
                    );
                }

                continue;
            }

            // type
            if (command.equals("type")) {
                String arg = parsed.size() > 1 ? parsed.get(1) : "";

                if (builtins.contains(arg)) {
                    System.out.println(arg + " is a shell builtin");
                } else {
                    File executable = findExecutable(arg);

                    if (executable != null) {
                        System.out.println(
                                arg + " is " + executable.getAbsolutePath()
                        );
                    } else {
                        System.out.println(arg + ": not found");
                    }
                }

                continue;
            }

            // external commands
            File executable = findExecutable(command);

            if (executable != null) {
                try {
                    ProcessBuilder processBuilder =
                            new ProcessBuilder(parsed);

                    processBuilder.directory(currentDirectory);
                    processBuilder.redirectErrorStream(true);

                    Process process = processBuilder.start();

                    BufferedReader reader =
                            new BufferedReader(
                                    new InputStreamReader(
                                            process.getInputStream()
                                    )
                            );

                    String line;
                    while ((line = reader.readLine()) != null) {
                        System.out.println(line);
                    }

                    process.waitFor();

                } catch (Exception e) {
                    e.printStackTrace();
                }
            } else {
                System.out.println(input + ": command not found");
            }
        }

        scanner.close();
    }
}