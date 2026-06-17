import java.io.BufferedReader;
import java.io.File;
import java.io.InputStreamReader;
import java.util.Arrays;
import java.util.List;

public class Main {
    public static void main(String[] args) throws Exception {
        BufferedReader reader = new BufferedReader(new InputStreamReader(System.in));

        while (true) {
            // IMPORTANT: prompt must appear
            System.out.print("$ ");
            System.out.flush();

            String line = reader.readLine();
            if (line == null) break;

            line = line.trim();
            if (line.isEmpty()) continue;

            if (line.contains("2>")) {
                String[] parts = line.split("2>", 2);

                String cmd = parts[0].trim();
                String file = parts[1].trim();

                execute(cmd, file);
            } else {
                execute(line, null);
            }
        }
    }

    private static void execute(String commandLine, String errFile) throws Exception {
        List<String> tokens = Arrays.asList(commandLine.split(" "));

        ProcessBuilder pb = new ProcessBuilder(tokens);
        pb.inheritIO(); // stdout + stdin behavior

        if (errFile != null) {
            File f = new File(errFile);
            if (f.getParentFile() != null) {
                f.getParentFile().mkdirs();
            }
            pb.redirectError(f);
        }

        Process p = pb.start();
        p.waitFor();
    }
}