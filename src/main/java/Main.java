import java.io.File;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Scanner;
import java.util.Set;
public class Main {
    public static void main(String[] args) {
        Scanner scanner = new Scanner(System.in);

        Set<String> builtins = new HashSet<>(
                Arrays.asList("echo", "exit", "type")
        );

        while (true) {
            System.out.print("$ ");
            String input = scanner.nextLine();

            String[] parts = input.split(" ", 2);
            String command = parts[0];

            if (command.equals("exit")) {
                break;
            }

            if (command.equals("echo")) {
                System.out.println(parts.length > 1 ? parts[1] : "");
                continue;
            }

            if (command.equals("type")) {
                String arg = parts.length > 1 ? parts[1] : "";

                if (builtins.contains(arg)) {
                    System.out.println(arg + " is a shell builtin");
                    continue;
                }

                String pathEnv = System.getenv("PATH");
                String[] directories = pathEnv.split(File.pathSeparator);

                boolean found = false;

                for (String dir : directories) {
                    File file = new File(dir, arg);

                    if (file.exists() && file.canExecute()) {
                        System.out.println(arg + " is " + file.getAbsolutePath());
                        found = true;
                        break;
                    }
                }

                if (!found) {
                    System.out.println(arg + ": not found");
                }

                continue;
            }

            System.out.println(input + ": command not found");
        }

        scanner.close();
    }
}