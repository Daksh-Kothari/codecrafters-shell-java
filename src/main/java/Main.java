import java.io.BufferedReader;
import java.io.File;
import java.io.InputStreamReader;
import java.util.Arrays;
import java.util.HashSet;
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

    public static void main(String[] args) {
        Scanner scanner = new Scanner(System.in);

        File currentDirectory;
        try {
            currentDirectory = new File(System.getProperty("user.dir")).getCanonicalFile();
        } catch (Exception e) {
            currentDirectory = new File(System.getProperty("user.dir"));
        }

        Set<String> builtins = new HashSet<>(
                Arrays.asList("echo", "exit", "type", "pwd", "cd")
        );

        while (true) {
            System.out.print("$ ");
            String input = scanner.nextLine();

            String[] parts = input.split(" ", 2);
            String command = parts[0];

            // exit builtin
            if (command.equals("exit")) {
                break;
            }

            // echo builtin
            if (command.equals("echo")) {
                System.out.println(parts.length > 1 ? parts[1] : "");
                continue;
            }

            // pwd builtin
            if (command.equals("pwd")) {
                System.out.println(currentDirectory.getAbsolutePath());
                continue;
            }

            // cd builtin
            if (command.equals("cd")) {
                String target = parts.length > 1 ? parts[1] : "";

                try {
                    File newDirectory;

                    if (target.equals("~")) {
                        newDirectory = new File(System.getenv("HOME"));
                    } else if (target.startsWith("/")) {
                        // Absolute path
                        newDirectory = new File(target);
                    } else {
                        // Relative path
                        newDirectory = new File(currentDirectory, target);
                    }

                    newDirectory = newDirectory.getCanonicalFile();

                    if (newDirectory.exists() && newDirectory.isDirectory()) {
                        currentDirectory = newDirectory;
                    } else {
                        System.out.println("cd: " + target + ": No such file or directory");
                    }
                } catch (Exception e) {
                    System.out.println("cd: " + target + ": No such file or directory");
                }

                continue;
            }

            // type builtin
            if (command.equals("type")) {
                String arg = parts.length > 1 ? parts[1] : "";

                if (builtins.contains(arg)) {
                    System.out.println(arg + " is a shell builtin");
                    continue;
                }

                File executable = findExecutable(arg);

                if (executable != null) {
                    System.out.println(arg + " is " + executable.getAbsolutePath());
                } else {
                    System.out.println(arg + ": not found");
                }

                continue;
            }

            // external program
            File executable = findExecutable(command);

            if (executable != null) {
                try {
                    String[] commandArgs = input.split(" ");

                    ProcessBuilder processBuilder = new ProcessBuilder(commandArgs);
                    processBuilder.directory(currentDirectory);
                    processBuilder.redirectErrorStream(true);

                    Process process = processBuilder.start();

                    BufferedReader reader = new BufferedReader(
                            new InputStreamReader(process.getInputStream())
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