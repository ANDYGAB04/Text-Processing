import java.util.*;
import java.util.stream.Collectors;

public class MapReduce {

    // Used by master to compute IDF from all collected TF maps
    public Map<String, Double> reduceIDF(List<Map<String, Integer>> maps, int N) {
        Map<String, Integer> df = new HashMap<>();
        for (Map<String, Integer> map : maps) {
            for (String word : map.keySet()) {
                df.put(word, df.getOrDefault(word, 0) + 1);
            }
        }
        Map<String, Double> idf = new HashMap<>();
        for (String word : df.keySet()) {
            int dfCount = df.get(word);
            idf.put(word, Math.log(N / (double) dfCount));
        }
        return idf;
    }

    // Used by each worker: compute TF for its own chunk
    public Map<String, Integer> mapTFSingle(List<String> chunk) {
        Map<String, Integer> map = new HashMap<>();
        for (String word : chunk) {
            map.put(word, map.getOrDefault(word, 0) + 1);
        }
        return map;
    }

    // Used by each worker: compute TF-IDF for its own chunk
    public Map<String, Double> mapTFIDFSingle(Map<String, Integer> tf, Map<String, Double> idf) {
        Map<String, Double> tfidf = new HashMap<>();
        int totalWords = tf.values().stream().mapToInt(Integer::intValue).sum();
        for (String word : tf.keySet()) {
            if (!idf.containsKey(word)) continue;
            double tfScore = tf.get(word) / (double) totalWords;
            tfidf.put(word, tfScore * idf.get(word));
        }
        return tfidf;
    }

    // Top N — same as sequential
    public List<Map.Entry<String, Double>> topN(Map<String, Double> tfIdf, int N) {
        return tfIdf.entrySet()
                .stream()
                .sorted(Comparator.comparingDouble(Map.Entry<String, Double>::getValue).reversed())
                .limit(N)
                .collect(Collectors.toList());
    }
}