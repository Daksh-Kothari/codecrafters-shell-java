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

            // ---------------- stderr redirection ----------------
            if (line.contains("2>")) {
                String[] parts = line.split("2>", 2);
                line = parts[0].trim();

                stderrFile = parts[1].trim().split("\\s+")[0];
            }

            // ---------------- stdout redirection ----------------
            if (line.contains("1>")) {
                String[] parts = line.split("1>", 2);
                line = parts[0].trim();

                stdoutFile = parts[1].trim().split("\\s+")[0];
            } else if (line.contains(">")) {
                String[] parts = line.split(">", 2);
                line = parts[0].trim();

                stdoutFile = parts[1].trim().split("\\s+")[0];
            }

            // ---------------- tokenize with quoting rules ----------------
            List<String> tokens = tokenize(line);

            if (tokens.isEmpty()) continue;

            ProcessBuilder pb = new ProcessBuilder(tokens);
            pb.redirectInput(ProcessBuilder.Redirect.INHERIT);

            // stdout
            if (stdoutFile != null) {
                File f = new File(stdoutFile);
                if (f.getParentFile() != null) f.getParentFile().mkdirs();
                pb.redirectOutput(f);
            } else {
                pb.redirectOutput(ProcessBuilder.Redirect.INHERIT);
            }

            // stderr
            if (stderrFile != null) {
                File f = new File(stderrFile);
                if (f.getParentFile() != null) f.getParentFile().mkdirs();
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

    // ------------------------------------------------------------
    // FINAL QUOTING-AWARE TOKENIZER (GU3 FIX INCLUDED)
    // ------------------------------------------------------------
    private static List<String> tokenize(String line) {
        List<String> tokens = new ArrayList<>();
        StringBuilder cur = new StringBuilder();

        boolean inSingle = false;
        boolean inDouble = false;

        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);

            // ---------------- single quotes ----------------
            if (c == '\'' && !inDouble) {
                inSingle = !inSingle;
                continue;
            }

            // ---------------- double quotes ----------------
            if (c == '"' && !inSingle) {
                inDouble = !inDouble;
                continue;
            }

            // ---------------- escape rules in double quotes ----------------
            if (inDouble && c == '\\') {
                if (i + 1 < line.length()) {
                    char next = line.charAt(i + 1);

                    // only these are escaped in double quotes
                    if (next == '"' || next == '\\' || next == '$' || next == '`') {
                        cur.append(next);
                        i++; // consume next char
                    } else {
                        // backslash is preserved literally
                        cur.append('\\');
                        cur.append(next);
                        i++;
                    }
                } else {
                    cur.append('\\');
                }
                continue;
            }

            // ---------------- split on whitespace ----------------
            if (!inSingle && !inDouble && Character.isWhitespace(c)) {
                if (cur.length() > 0) {
                    tokens.add(cur.toString());
                    cur.setLength(0);
                }
                continue;
            }

            cur.append(c);
        }

        if (cur.length() > 0) {
            tokens.add(cur.toString());
        }

        return tokens;
    }
}