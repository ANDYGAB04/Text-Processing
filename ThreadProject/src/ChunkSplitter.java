import java.util.ArrayList;
import java.util.List;

public class ChunkSplitter {
    public List<List<String>> split(List<String> words,int chunkSize) {
        List<List<String>> result = new ArrayList<List<String>>();
        int i = 0;
        while (i < words.size()) {
            int from = i;
            int to = Math.min(i+chunkSize,words.size());
            result.add(new ArrayList<>(words.subList(from, to)));
            i+=chunkSize;
        }
        return result;
    }
}
