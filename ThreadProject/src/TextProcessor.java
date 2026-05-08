import java.io.*;
import java.nio.charset.StandardCharsets;
import java.text.Normalizer;
import java.util.*;
import java.util.concurrent.*;
import java.util.stream.Collectors;

public class TextProcessor {

    public List<String> process(String filename) {
        List<String> rawLines = readFile(filename);
        return preprocess(rawLines);
    }

    private List<String> readFile(String filename) {
        List<String> rawLines = new ArrayList<>();
        try (BufferedReader br = new BufferedReader(
                new InputStreamReader(new FileInputStream(filename), StandardCharsets.UTF_8))) {
            String line;
            while ((line = br.readLine()) != null) {
                rawLines.add(line);
            }
        } catch (IOException e) {
            System.err.println(e.getMessage());
        }
        return rawLines;
    }

    private List<String> preprocess(List<String> lines) {
        // Proceseaza liniile in paralel cu parallel stream
        return lines.parallelStream()
                .flatMap(line -> {
                    line = Normalizer.normalize(line, Normalizer.Form.NFD);
                    line = line.replaceAll("\\p{M}", "");
                    line = line.toLowerCase(Locale.ROOT);
                    line = line.replaceAll("[^\\p{L}\\s]", "");
                    return Arrays.stream(line.split("\\s+"))
                            .filter(w -> !w.isEmpty());
                })
                .collect(Collectors.toList());
    }
}