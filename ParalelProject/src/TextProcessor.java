import java.io.*;
import java.nio.charset.StandardCharsets;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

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
        List<String> aux = new ArrayList<>();
        for (String line : lines) {
            // Normalizeaza Unicode: descompune literele cu diacritice (é → e + ́)
            line = Normalizer.normalize(line, Normalizer.Form.NFD);
            // Sterge combining characters (accentele/diacriticele separate)
            line = line.replaceAll("\\p{M}", "");
            line = line.toLowerCase(Locale.ROOT);
            // Pastreaza litere latine, chirilice si spatii
            line = line.replaceAll("[^\\p{L}\\s]", "");

            for (String word : line.split("\\s+")) {
                if (!word.isEmpty()) {
                    aux.add(word);
                }
            }
        }
        return aux;
    }
}