import java.util.Scanner;

public class Main {
    public static void main(String[] args) {
        Scanner scanner = new Scanner(System.in);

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

                if (arg.equals("echo") || arg.equals("exit") || arg.equals("type")) {
                    System.out.println(arg + " is a shell builtin");
                } else {
                    System.out.println(arg + ": not found");
                }
                continue;
            }

            System.out.println(input + ": command not found");
        }

        scanner.close();
    }
}