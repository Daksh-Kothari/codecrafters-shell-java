import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.List;

public class Main {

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

            if ("exit".equals(command)) {
                if (tokens.size() > 1 && "0".equals(tokens.get(1))) {
                    break;
                }
                continue;
            }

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

    private static void runExternal(List<String> tokens) {
        try {
            ProcessBuilder pb = new ProcessBuilder(tokens);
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
        } catch (Exception ignored) {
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

                // Single quoted string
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

                // Double quoted string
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

                // Unquoted text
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