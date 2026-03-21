import java.util.*;
import java.util.stream.Collectors;

public class MapReduceEngine {

    public List<Map<String, Integer>> mapTF(List<List<String>> chunks){
        List<Map<String, Integer>> result = new ArrayList<Map<String, Integer>>();
        for (List<String> chunk : chunks) {
            Map<String, Integer> map = new HashMap<String, Integer>();
            for (String word : chunk) {
                map.put(word, map.getOrDefault(word, 0) + 1);
            }
            result.add(map);
        }
        return result;
    }

    public Map<String, Integer> reduce(List<Map<String, Integer>> maps){
        Map<String, Integer> finalMap = new HashMap<>();
        for (Map<String, Integer> map : maps) {
           for (String word : map.keySet()) {
               Integer count = map.get(word);
               finalMap.put(word, finalMap.getOrDefault(word, 0) + count);
           }
        }
        return finalMap;
    }

    public Map<String, Double> reduceIDF(List<Map<String, Integer>> maps,int N){
        Map<String, Integer> df = new HashMap<>();
        for (Map<String, Integer> map : maps) {
            for (String word : map.keySet()) {
                df.put(word,df.getOrDefault(word, 0) + 1);
            }
        }

        Map<String, Double> idf = new HashMap<>();
        for(String word : df.keySet()){
            int dfCount = df.get(word);
            idf.put(word, Math.log(N/(double) dfCount));
        }
       return idf;
    }

    public Map<String,Double> mapTFIDF(List<Map<String, Integer>> maps, Map<String, Double> idf){
        Map<String, Double> tfIdf  = new HashMap<>();
        for (Map<String, Integer> map : maps) {
            int totalwords = map.values().stream().mapToInt(Integer::intValue).sum();
            for (String word : map.keySet()) {
                double tf = map.get(word)/(double) totalwords;
                tfIdf.put(word,tfIdf.getOrDefault(word, 0.0)+(tf*idf.get(word)));
            }
        }
        return tfIdf;
    }

    public List<Map.Entry<String, Double>>  topN(Map<String, Double> tfIdf, int N){
        return tfIdf.entrySet()
                .stream()
                .sorted(Comparator.comparingDouble(Map.Entry<String, Double>::getValue).reversed())
                .limit(N)
                .collect(Collectors.toList());
    }

}
