import java.io.BufferedReader;
import java.io.File;
import java.io.InputStreamReader;
import java.util.Arrays;
import java.util.List;

public class Main {
    public static void main(String[] args) throws Exception {
        BufferedReader reader = new BufferedReader(new InputStreamReader(System.in));

        String line;
        while ((line = reader.readLine()) != null) {
            line = line.trim();
            if (line.isEmpty()) continue;

            if (line.contains("2>")) {
                // Split command and error file
                String[] parts = line.split("2>", 2);

                String commandPart = parts[0].trim();
                String errorFile = parts[1].trim();

                execute(commandPart, errorFile);
            } else {
                execute(line, null);
            }
        }
    }

    private static void execute(String commandLine, String errorFile) throws Exception {
        List<String> tokens = Arrays.asList(commandLine.split(" "));

        ProcessBuilder pb = new ProcessBuilder(tokens);

        // stdout always goes to terminal (default)
        pb.inheritIO();

        // redirect stderr if needed
        if (errorFile != null && !errorFile.isEmpty()) {
            File f = new File(errorFile);
            f.getParentFile().mkdirs(); // ensure directory exists
            pb.redirectError(f);
        } else {
            pb.redirectError(ProcessBuilder.Redirect.INHERIT);
        }

        Process p = pb.start();
        p.waitFor();
    }
}