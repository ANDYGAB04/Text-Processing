import java.util.List;
import java.util.Map;

public class Main {
    public static void main(String[] args) {
        if (args.length == 0) {
            System.err.println("Usage: java Main <filename>");
            System.exit(1);
        }

        String filename = args[0];

        long start = System.currentTimeMillis();
        TextProcessor tp = new TextProcessor();
        List<String> words = tp.process(filename);

        ChunkSplitter splitter = new ChunkSplitter();
        List<List<String>> chunks = splitter.split(words, 10000);

        MapReduceEngine engine = new MapReduceEngine();
        List<Map<String, Integer>> maps = engine.mapTF(chunks);

        List<Map.Entry<String, Double>> topN = null;

        if (Checkpoint.exists("SequentialProject/CheckPointRound/checkpoint_round2.txt")) {
            System.out.println("Resuming from checkpoint round 2...");
            Map<String, Double> idf = Checkpoint.loadMapDouble("SequentialProject/CheckPointRound/checkpoint_round2.txt");
            Map<String, Double> tfidf = engine.mapTFIDF(maps, idf);
            Checkpoint.saveMapDouble(tfidf, "SequentialProject/CheckPointRound/checkpoint_round3.txt");
            topN = engine.topN(tfidf, 10);
        } else {
            Map<String, Double> idf = engine.reduceIDF(maps, chunks.size());
            Checkpoint.saveMapDouble(idf, "SequentialProject/CheckPointRound/checkpoint_round2.txt");
            Map<String, Double> tfidf = engine.mapTFIDF(maps, idf);
            Checkpoint.saveMapDouble(tfidf, "SequentialProject/CheckPointRound/checkpoint_round3.txt");
            topN = engine.topN(tfidf, 10);
        }
        long end = System.currentTimeMillis();
        for (Map.Entry<String, Double> entry : topN) {
            System.out.println(entry.getKey() + " → " + entry.getValue());
        }
        System.out.println("Time: " + (end - start) + " ms");
    }
}