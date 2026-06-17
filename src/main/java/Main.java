import java.io.BufferedReader;
import java.io.File;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.List;

public class Main {
    public static void main(String[] args) throws Exception {
        BufferedReader reader = new BufferedReader(new InputStreamReader(System.in));

        while (true) {
            // Prompt (required by tester)
            System.out.print("$ ");
            System.out.flush();

            String line = reader.readLine();
            if (line == null) break;

            line = line.trim();
            if (line.isEmpty()) continue;

            String stdoutFile = null;
            String stderrFile = null;

            // -----------------------
            // Handle stderr: 2>
            // -----------------------
            if (line.contains("2>")) {
                String[] parts = line.split("2>", 2);
                line = parts[0].trim();

                stderrFile = parts[1].trim().split("\\s+")[0];
            }

            // -----------------------
            // Handle stdout: 1> or >
            // IMPORTANT: check 1> first
            // -----------------------
            if (line.contains("1>")) {
                String[] parts = line.split("1>", 2);
                line = parts[0].trim();

                stdoutFile = parts[1].trim().split("\\s+")[0];
            } else if (line.contains(">")) {
                String[] parts = line.split(">", 2);
                line = parts[0].trim();

                stdoutFile = parts[1].trim().split("\\s+")[0];
            }

            // -----------------------
            // Tokenize command safely
            // -----------------------
            List<String> tokens = new ArrayList<>();
            for (String t : line.split("\\s+")) {
                if (!t.isEmpty()) tokens.add(t);
            }

            if (tokens.isEmpty()) continue;

            ProcessBuilder pb = new ProcessBuilder(tokens);

            // stdin from terminal
            pb.redirectInput(ProcessBuilder.Redirect.INHERIT);

            // -----------------------
            // stdout handling
            // -----------------------
            if (stdoutFile != null) {
                File f = new File(stdoutFile);
                if (f.getParentFile() != null) {
                    f.getParentFile().mkdirs();
                }
                pb.redirectOutput(f);
            } else {
                pb.redirectOutput(ProcessBuilder.Redirect.INHERIT);
            }

            // -----------------------
            // stderr handling
            // -----------------------
            if (stderrFile != null) {
                File f = new File(stderrFile);
                if (f.getParentFile() != null) {
                    f.getParentFile().mkdirs();
                }
                pb.redirectError(f);
            } else {
                pb.redirectError(ProcessBuilder.Redirect.INHERIT);
            }

            // Execute safely
            try {
                Process p = pb.start();
                p.waitFor();
            } catch (Exception e) {
                System.out.println(e.getMessage());
            }
        }
    }
}