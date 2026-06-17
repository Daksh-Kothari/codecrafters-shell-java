import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.List;

public class Main {

    public static void main(String[] args) throws Exception {
        BufferedReader reader = new BufferedReader(
                new InputStreamReader(System.in));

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

            if (command.equals("exit")) {
                if (tokens.size() > 1 && tokens.get(1).equals("0")) {
                    break;
                }
            } else if (command.equals("echo")) {
                for (int i = 1; i < tokens.size(); i++) {
                    if (i > 1) {
                        System.out.print(" ");
                    }
                    System.out.print(tokens.get(i));
                }
                System.out.println();
            } else {
                runExternal(tokens);
            }
        }
    }

    private static void runExternal(List<String> tokens)
            throws IOException, InterruptedException {

        ProcessBuilder pb = new ProcessBuilder(tokens);
        pb.redirectErrorStream(true);

        Process process = pb.start();

        try (BufferedReader br = new BufferedReader(
                new InputStreamReader(process.getInputStream()))) {

            String line;
            boolean first = true;

            while ((line = br.readLine()) != null) {
                if (!first) {
                    System.out.println();
                }
                System.out.print(line);
                first = false;
            }
        }

        process.waitFor();
        System.out.println();
    }

    private static List<String> tokenize(String input) {
        List<String> result = new ArrayList<>();

        StringBuilder current = new StringBuilder();

        int i = 0;

        while (i < input.length()) {
            char c = input.charAt(i);

            if (Character.isWhitespace(c)) {
                if (current.length() > 0) {
                    result.add(current.toString());
                    current.setLength(0);
                }
                i++;
                continue;
            }

            while (i < input.length()
                    && !Character.isWhitespace(input.charAt(i))) {

                c = input.charAt(i);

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
                else if (c == '"') {
                    i++;

                    while (i < input.length()
                            && input.charAt(i) != '"') {

                        char ch = input.charAt(i);

                        if (ch == '\\'
                                && i + 1 < input.length()) {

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
                else {
                    current.append(c);
                    i++;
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