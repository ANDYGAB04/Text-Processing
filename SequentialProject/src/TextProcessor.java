import java.io.BufferedReader;
import java.io.FileReader;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

public class TextProcessor {

    public List<String> process(String filename) {
        List<String> rawLines = readFile(filename);
        return preprocess(rawLines);
    }

    private List<String> readFile(String filename) {
        List<String> rawLines = new ArrayList<>();
        try (BufferedReader br = new BufferedReader(new FileReader(filename))) {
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
               line = line.toLowerCase();
               line =line.replaceAll("[^a-zA-ZÀ-ž\\s]", "");
               for (String word : line.split("\\s+"))
               {
                   if (!word.isEmpty()) {
                       aux.add(word);
                   }
               }
           }
           return aux;
       }

}
