import mpi.*;
import java.util.*;

public class Main {
    public static void main(String[] args) throws Exception {
        // Save BEFORE MPI.Init modifies the array
        String filename = null;
        int topN = 10;
        for (int i = 0; i < args.length; i++) {
            if (args[i].endsWith(".txt")) {
                filename = args[i];
            } else {
                try { topN = Integer.parseInt(args[i]); } catch (NumberFormatException ignored) {}
            }
        }

        MPI.Init(args);
        int rank = MPI.COMM_WORLD.Rank();
        int size = MPI.COMM_WORLD.Size();

        if (rank == 0) {
            if (filename == null) {
                System.err.println("Usage: pass a .txt file as argument");
                MPI.Finalize();
                return;
            }

            int numWorkers = size - 1;

            long start = System.currentTimeMillis();

            // 1. Read and preprocess all words
            TextProcessor tp = new TextProcessor();
            List<String> words = tp.process(filename);

            // 2. Split into chunks (one per worker)
            ChunkSplitter splitter = new ChunkSplitter();
            List<List<String>> chunks = splitter.split(words, (int) Math.ceil((double) words.size() / numWorkers));

            // 3. Send each chunk to a worker
            for (int w = 1; w <= numWorkers; w++) {
                List<String> chunk = w <= chunks.size() ? chunks.get(w - 1) : new ArrayList<>();
                String payload = String.join("\n", chunk);
                byte[] bytes = payload.getBytes("UTF-8");
                int[] len = {bytes.length};
                MPI.COMM_WORLD.Send(len, 0, 1, MPI.INT, w, 0);
                MPI.COMM_WORLD.Send(bytes, 0, bytes.length, MPI.BYTE, w, 0);
            }

            // 4. Collect TF maps from workers
            List<Map<String, Integer>> maps = new ArrayList<>();
            for (int w = 1; w <= numWorkers; w++) {
                int[] len = new int[1];
                MPI.COMM_WORLD.Recv(len, 0, 1, MPI.INT, w, 1);
                byte[] bytes = new byte[len[0]];
                MPI.COMM_WORLD.Recv(bytes, 0, len[0], MPI.BYTE, w, 1);
                maps.add(deserializeMap(new String(bytes, "UTF-8")));
            }

            // 5. Reduce IDF on master
            MapReduce engine = new MapReduce();
            Map<String, Double> idf = engine.reduceIDF(maps, chunks.size());

            // 6. Send IDF + TF map slice to each worker for TF-IDF
            String idfSerialized = serializeDoubleMap(idf);
            for (int w = 1; w <= numWorkers; w++) {
                // Send IDF
                byte[] idfBytes = idfSerialized.getBytes("UTF-8");
                int[] idfLen = {idfBytes.length};
                MPI.COMM_WORLD.Send(idfLen, 0, 1, MPI.INT, w, 2);
                MPI.COMM_WORLD.Send(idfBytes, 0, idfBytes.length, MPI.BYTE, w, 2);
            }

            // 7. Collect partial TF-IDF from workers and merge
            Map<String, Double> tfidf = new HashMap<>();
            for (int w = 1; w <= numWorkers; w++) {
                int[] len = new int[1];
                MPI.COMM_WORLD.Recv(len, 0, 1, MPI.INT, w, 3);
                byte[] bytes = new byte[len[0]];
                MPI.COMM_WORLD.Recv(bytes, 0, len[0], MPI.BYTE, w, 3);
                Map<String, Double> partial = deserializeDoubleMap(new String(bytes, "UTF-8"));
                for (Map.Entry<String, Double> e : partial.entrySet()) {
                    tfidf.merge(e.getKey(), e.getValue(), Double::sum);
                }
            }

            // 8. Top N
            List<Map.Entry<String, Double>> top = engine.topN(tfidf, topN);
            long end = System.currentTimeMillis();

            for (Map.Entry<String, Double> entry : top) {
                System.out.println(entry.getKey() + " = " + entry.getValue());
            }
            System.out.println("Time: " + (end - start) + " ms");

        } else {
            // ---- WORKER ----
            // Receive chunk
            int[] len = new int[1];
            MPI.COMM_WORLD.Recv(len, 0, 1, MPI.INT, 0, 0);
            byte[] bytes = new byte[len[0]];
            MPI.COMM_WORLD.Recv(bytes, 0, len[0], MPI.BYTE, 0, 0);

            List<String> chunk = new ArrayList<>(Arrays.asList(new String(bytes, "UTF-8").split("\n")));
            chunk.removeIf(String::isEmpty);

            // Compute TF
            MapReduce engine = new MapReduce();
            Map<String, Integer> tf = engine.mapTFSingle(chunk);

            // Send TF back
            byte[] tfBytes = serializeIntMap(tf).getBytes("UTF-8");
            int[] tfLen = {tfBytes.length};
            MPI.COMM_WORLD.Send(tfLen, 0, 1, MPI.INT, 0, 1);
            MPI.COMM_WORLD.Send(tfBytes, 0, tfBytes.length, MPI.BYTE, 0, 1);

            // Receive IDF
            int[] idfLen = new int[1];
            MPI.COMM_WORLD.Recv(idfLen, 0, 1, MPI.INT, 0, 2);
            byte[] idfBytes = new byte[idfLen[0]];
            MPI.COMM_WORLD.Recv(idfBytes, 0, idfLen[0], MPI.BYTE, 0, 2);
            Map<String, Double> idf = deserializeDoubleMap(new String(idfBytes, "UTF-8"));

            // Compute TF-IDF for this chunk
            Map<String, Double> tfidf = engine.mapTFIDFSingle(tf, idf);

            // Send TF-IDF back
            byte[] tfidfBytes = serializeDoubleMap(tfidf).getBytes("UTF-8");
            int[] tfidfLen = {tfidfBytes.length};
            MPI.COMM_WORLD.Send(tfidfLen, 0, 1, MPI.INT, 0, 3);
            MPI.COMM_WORLD.Send(tfidfBytes, 0, tfidfBytes.length, MPI.BYTE, 0, 3);
        }

        MPI.Finalize();
    }

    // ---- Serialization ----
    static String serializeIntMap(Map<String, Integer> map) {
        StringBuilder sb = new StringBuilder();
        for (Map.Entry<String, Integer> e : map.entrySet())
            sb.append(e.getKey()).append(":").append(e.getValue()).append("\n");
        return sb.toString();
    }

    static Map<String, Integer> deserializeMap(String s) {
        Map<String, Integer> map = new HashMap<>();
        for (String line : s.split("\n")) {
            if (line.isEmpty()) continue;
            int idx = line.lastIndexOf(":");
            map.put(line.substring(0, idx), Integer.parseInt(line.substring(idx + 1)));
        }
        return map;
    }

    static String serializeDoubleMap(Map<String, Double> map) {
        StringBuilder sb = new StringBuilder();
        for (Map.Entry<String, Double> e : map.entrySet())
            sb.append(e.getKey()).append(":").append(e.getValue()).append("\n");
        return sb.toString();
    }

    static Map<String, Double> deserializeDoubleMap(String s) {
        Map<String, Double> map = new HashMap<>();
        for (String line : s.split("\n")) {
            if (line.isEmpty()) continue;
            int idx = line.lastIndexOf(":");
            map.put(line.substring(0, idx), Double.parseDouble(line.substring(idx + 1)));
        }
        return map;
    }
}