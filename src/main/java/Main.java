import java.io.BufferedReader;
import java.io.File;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.List;

public class Main {

    public static void main(String[] args) throws Exception {
        BufferedReader reader = new BufferedReader(new InputStreamReader(System.in));

        while (true) {
            // Prompt
            System.out.print("$ ");
            System.out.flush();

            String line = reader.readLine();
            if (line == null) break;

            line = line.trim();
            if (line.isEmpty()) continue;

            String stdoutFile = null;
            String stderrFile = null;

            // ----------------------------
            // STDERR REDIRECTION (2>)
            // ----------------------------
            if (line.contains("2>")) {
                String[] parts = line.split("2>", 2);
                line = parts[0].trim();

                stderrFile = parts[1].trim().split("\\s+")[0];
            }

            // ----------------------------
            // STDOUT REDIRECTION (1> or >)
            // ----------------------------
            if (line.contains("1>")) {
                String[] parts = line.split("1>", 2);
                line = parts[0].trim();

                stdoutFile = parts[1].trim().split("\\s+")[0];
            } else if (line.contains(">")) {
                String[] parts = line.split(">", 2);
                line = parts[0].trim();

                stdoutFile = parts[1].trim().split("\\s+")[0];
            }

            // ----------------------------
            // TOKENIZE WITH QUOTES SUPPORT
            // ----------------------------
            List<String> tokens = tokenize(line);

            if (tokens.isEmpty()) continue;

            ProcessBuilder pb = new ProcessBuilder(tokens);

            pb.redirectInput(ProcessBuilder.Redirect.INHERIT);

            // ----------------------------
            // STDOUT
            // ----------------------------
            if (stdoutFile != null) {
                File f = new File(stdoutFile);
                if (f.getParentFile() != null) {
                    f.getParentFile().mkdirs();
                }
                pb.redirectOutput(f);
            } else {
                pb.redirectOutput(ProcessBuilder.Redirect.INHERIT);
            }

            // ----------------------------
            // STDERR
            // ----------------------------
            if (stderrFile != null) {
                File f = new File(stderrFile);
                if (f.getParentFile() != null) {
                    f.getParentFile().mkdirs();
                }
                pb.redirectError(f);
            } else {
                pb.redirectError(ProcessBuilder.Redirect.INHERIT);
            }

            try {
                Process p = pb.start();
                p.waitFor();
            } catch (Exception e) {
                System.out.println(e.getMessage());
            }
        }
    }

    // ----------------------------
    // SHELL-LIKE TOKENIZER
    // ----------------------------
    private static List<String> tokenize(String line) {
        List<String> tokens = new ArrayList<>();
        StringBuilder current = new StringBuilder();

        boolean inSingle = false;
        boolean inDouble = false;
        boolean escape = false;

        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);

            if (escape) {
                current.append(c);
                escape = false;
                continue;
            }

            // backslash escape only works in double quotes
            if (c == '\\' && inDouble) {
                escape = true;
                continue;
            }

            if (c == '\'' && !inDouble) {
                inSingle = !inSingle;
                continue;
            }

            if (c == '"' && !inSingle) {
                inDouble = !inDouble;
                continue;
            }

            if (!inSingle && !inDouble && Character.isWhitespace(c)) {
                if (current.length() > 0) {
                    tokens.add(current.toString());
                    current.setLength(0);
                }
                continue;
            }

            current.append(c);
        }

        if (current.length() > 0) {
            tokens.add(current.toString());
        }

        return tokens;
    }
}