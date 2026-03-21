import java.io.*;
import java.util.HashMap;
import java.util.Map;

public class Checkpoint {

    public static void saveMapInt(Map<String, Integer> map, String filename) {
        try (BufferedWriter bw = new BufferedWriter(new FileWriter(filename))) {
            for (Map.Entry<String, Integer> entry : map.entrySet()) {
                bw.write(entry.getKey() + ":" + entry.getValue());
                bw.newLine();
            }
        } catch (IOException e) {
            System.err.println("Error saving checkpoint: " + e.getMessage());
        }
    }

    public static void saveMapDouble(Map<String, Double> map, String filename) {
        try (BufferedWriter bw = new BufferedWriter(new FileWriter(filename))) {
            for (Map.Entry<String, Double> entry : map.entrySet()) {
                bw.write(entry.getKey() + ":" + entry.getValue());
                bw.newLine();
            }
        } catch (IOException e) {
            System.err.println("Error saving checkpoint: " + e.getMessage());
        }
    }

    public static Map<String, Integer> loadMapInt(String filename) {
        Map<String, Integer> map = new HashMap<>();
        try (BufferedReader br = new BufferedReader(new FileReader(filename))) {
            String line;
            while ((line = br.readLine()) != null) {
                String[] parts = line.split(":");
                map.put(parts[0], Integer.parseInt(parts[1]));
            }
        } catch (IOException e) {
            System.err.println("Error loading checkpoint: " + e.getMessage());
        }
        return map;
    }

    public static Map<String, Double> loadMapDouble(String filename) {
        Map<String, Double> map = new HashMap<>();
        try (BufferedReader br = new BufferedReader(new FileReader(filename))) {
            String line;
            while ((line = br.readLine()) != null) {
                String[] parts = line.split(":");
                map.put(parts[0], Double.parseDouble(parts[1]));
            }
        } catch (IOException e) {
            System.err.println("Error loading checkpoint: " + e.getMessage());
        }
        return map;
    }

    public static boolean exists(String filename) {
        return new File(filename).exists();
    }
}