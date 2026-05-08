import java.util.*;

public class Main {
    public static void main(String[] args) throws Exception {
        String filename = null;
        int topN = 10;
        int numThreads = Runtime.getRuntime().availableProcessors();

        for (int i = 0; i < args.length; i++) {
            if (args[i].endsWith(".txt")) {
                filename = args[i];
            } else {
                try {
                    int val = Integer.parseInt(args[i]);
                    if (i == 1) topN = val;
                    else if (i == 2) numThreads = val;
                } catch (NumberFormatException ignored) {}
            }
        }

        if (filename == null) {
            System.err.println("Usage: java Main <file.txt> [topN] [numThreads]");
            return;
        }

        long start = System.currentTimeMillis();

        // 1. Citire + preprocess paralel
        TextProcessor tp = new TextProcessor();
        List<String> words = tp.process(filename);

        // 2. Split in chunks (cate unul per thread)
        ChunkSplitter splitter = new ChunkSplitter();
        int chunkSize = (int) Math.ceil((double) words.size() / numThreads);
        List<List<String>> chunks = splitter.split(words, chunkSize);

        MapReduce engine = new MapReduce(numThreads);

        // 3. TF paralel
        List<Map<String, Integer>> tfMaps = engine.mapTFParallel(chunks);

        // 4. IDF pe toate chunk-urile
        Map<String, Double> idf = engine.reduceIDF(tfMaps, chunks.size());

        // 5. TF-IDF paralel + merge
        Map<String, Double> tfidf = engine.mapTFIDFParallel(tfMaps, idf);

        // 6. Top N
        List<Map.Entry<String, Double>> top = engine.topN(tfidf, topN);

        long end = System.currentTimeMillis();

        for (Map.Entry<String, Double> entry : top) {
            System.out.println(entry.getKey() + " = " + entry.getValue());
        }
        System.out.println("Threads: " + numThreads);
        System.out.println("Time: " + (end - start) + " ms");
    }
}