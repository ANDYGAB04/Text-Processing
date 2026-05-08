import java.util.*;
import java.util.concurrent.*;
import java.util.stream.Collectors;

public class MapReduce {

    private final int numThreads;

    public MapReduce() {
        this.numThreads = Runtime.getRuntime().availableProcessors();
    }

    public MapReduce(int numThreads) {
        this.numThreads = numThreads;
    }

    // Calculeaza TF pentru fiecare chunk in paralel
    public List<Map<String, Integer>> mapTFParallel(List<List<String>> chunks) throws InterruptedException, ExecutionException {
        ExecutorService executor = Executors.newFixedThreadPool(numThreads);
        List<Future<Map<String, Integer>>> futures = new ArrayList<>();

        for (List<String> chunk : chunks) {
            futures.add(executor.submit(() -> mapTFSingle(chunk)));
        }

        List<Map<String, Integer>> results = new ArrayList<>();
        for (Future<Map<String, Integer>> f : futures) {
            results.add(f.get());
        }

        executor.shutdown();
        return results;
    }

    // Calculeaza TF-IDF pentru fiecare chunk in paralel
    public Map<String, Double> mapTFIDFParallel(List<Map<String, Integer>> tfMaps, Map<String, Double> idf)
            throws InterruptedException, ExecutionException {
        ExecutorService executor = Executors.newFixedThreadPool(numThreads);
        List<Future<Map<String, Double>>> futures = new ArrayList<>();

        for (Map<String, Integer> tf : tfMaps) {
            futures.add(executor.submit(() -> mapTFIDFSingle(tf, idf)));
        }

        // Merge toate rezultatele partiale
        Map<String, Double> tfidf = new ConcurrentHashMap<>();
        for (Future<Map<String, Double>> f : futures) {
            f.get().forEach((k, v) -> tfidf.merge(k, v, Double::sum));
        }

        executor.shutdown();
        return tfidf;
    }

    public Map<String, Double> reduceIDF(List<Map<String, Integer>> maps, int N) {
        Map<String, Integer> df = new HashMap<>();
        for (Map<String, Integer> map : maps) {
            for (String word : map.keySet()) {
                df.put(word, df.getOrDefault(word, 0) + 1);
            }
        }
        Map<String, Double> idf = new HashMap<>();
        for (String word : df.keySet()) {
            idf.put(word, Math.log(N / (double) df.get(word)));
        }
        return idf;
    }

    public Map<String, Integer> mapTFSingle(List<String> chunk) {
        Map<String, Integer> map = new HashMap<>();
        for (String word : chunk) {
            map.put(word, map.getOrDefault(word, 0) + 1);
        }
        return map;
    }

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

    public List<Map.Entry<String, Double>> topN(Map<String, Double> tfIdf, int N) {
        return tfIdf.entrySet()
                .stream()
                .sorted(Comparator.comparingDouble(Map.Entry<String, Double>::getValue).reversed())
                .limit(N)
                .collect(Collectors.toList());
    }
}