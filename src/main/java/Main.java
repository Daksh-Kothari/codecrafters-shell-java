import java.io.*;
import java.util.*;

public class PipelineRunner {

    public static void runPipeline(List<List<String>> commands)
            throws IOException, InterruptedException {

        List<Process> processes = new ArrayList<>();

        Process previousProcess = null;

        for (int i = 0; i < commands.size(); i++) {

            ProcessBuilder pb = new ProcessBuilder(commands.get(i));

            // Last command should print to terminal
            if (i == commands.size() - 1) {
                pb.redirectOutput(ProcessBuilder.Redirect.INHERIT);
            }

            // First command should read from terminal
            if (i == 0) {
                pb.redirectInput(ProcessBuilder.Redirect.INHERIT);
            }

            Process currentProcess = pb.start();

            // Connect previous process output to current process input
            if (previousProcess != null) {
                Process prev = previousProcess;
                Process curr = currentProcess;

                Thread pipeThread = new Thread(() -> {
                    try (
                        InputStream in = prev.getInputStream();
                        OutputStream out = curr.getOutputStream()
                    ) {
                        in.transferTo(out);
                    } catch (IOException ignored) {
                    }
                });

                pipeThread.start();
            }

            processes.add(currentProcess);
            previousProcess = currentProcess;
        }

        for (Process process : processes) {
            process.waitFor();
        }
    }

    public static void main(String[] args)
            throws IOException, InterruptedException {

        List<List<String>> commands = List.of(
                List.of("cat", "/tmp/foo/file"),
                List.of("head", "-n", "3"),
                List.of("wc")
        );

        runPipeline(commands);
    }
}
