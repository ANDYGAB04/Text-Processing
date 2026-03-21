import java.util.List;
import java.util.Map;

public class Main {
    public static void main(String[] args)   {
        if (args.length == 0) {
            System.err.println("Usage: java Main <filename>");
            System.exit(1);
        }

        String filename = args[0];

        TextProcessor tp = new TextProcessor();
        List<String> words = tp.process(filename);

        ChunkSplitter splitter = new ChunkSplitter();
        List<List<String>> chunks = splitter.split(words, 10000);

        MapReduceEngine engine = new MapReduceEngine();
        List<Map<String, Integer>> maps = engine.mapTF(chunks);
        Map<String, Double> idf = engine.reduceIDF(maps,chunks.size());
        Map<String,Double>  tfidf = engine.mapTFIDF(maps,idf);
        List<Map.Entry<String, Double>> topN = engine.topN(tfidf,10);

        for (Map.Entry<String, Double> entry : topN) {
            System.out.println(entry.getKey() + " → " + entry.getValue());
        }

    }
}