package pocketsearch;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.BufferedReader;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Reads a dataset in the BEIR layout.
 *
 * <pre>
 * corpus.jsonl         one document per line: {"_id": ..., "title": ..., "text": ...}
 * queries.jsonl        one query per line:    {"_id": ..., "text": ...}
 * qrels/{split}.tsv    query-id, corpus-id, score, after a header line
 * </pre>
 */
public final class BeirDataset {

  private BeirDataset() {
  }

  /** Documents in file order. Their position in the list is used as the internal docId. */
  public static List<Document> readCorpus(Path folder) throws IOException {
    List<Document> docs = new ArrayList<>();
    try (BufferedReader reader = open(folder.resolve("corpus.jsonl"))) {
      String line;
      while ((line = reader.readLine()) != null) {
        if (line.isBlank()) {
          continue;
        }
        JsonObject json = JsonParser.parseString(line).getAsJsonObject();
        docs.add(new Document(field(json, "_id"), field(json, "title"), field(json, "text")));
      }
    }
    return docs;
  }

  /** Query id -> query text. */
  public static Map<String, String> readQueries(Path folder) throws IOException {
    Map<String, String> queries = new HashMap<>();
    try (BufferedReader reader = open(folder.resolve("queries.jsonl"))) {
      String line;
      while ((line = reader.readLine()) != null) {
        if (line.isBlank()) {
          continue;
        }
        JsonObject json = JsonParser.parseString(line).getAsJsonObject();
        queries.put(field(json, "_id"), field(json, "text"));
      }
    }
    return queries;
  }

  /** Query id -> ids of the relevant documents. Rows with a score of 0 are skipped. */
  public static Map<String, Set<String>> readQrels(Path folder, String split) throws IOException {
    Map<String, Set<String>> qrels = new LinkedHashMap<>();
    try (BufferedReader reader = open(folder.resolve("qrels").resolve(split + ".tsv"))) {
      reader.readLine(); // header
      String line;
      while ((line = reader.readLine()) != null) {
        if (line.isBlank()) {
          continue;
        }
        String[] parts = line.split("\t");
        if (Double.parseDouble(parts[2]) <= 0) {
          continue;
        }
        if (!qrels.containsKey(parts[0])) {
          qrels.put(parts[0], new HashSet<String>());
        }
        qrels.get(parts[0]).add(parts[1]);
      }
    }
    return qrels;
  }

  private static BufferedReader open(Path file) throws IOException {
    return Files.newBufferedReader(file, StandardCharsets.UTF_8);
  }

  // Missing or null fields (some corpora have documents without a title) read as "".
  private static String field(JsonObject json, String name) {
    if (!json.has(name) || json.get(name).isJsonNull()) {
      return "";
    }
    return json.get(name).getAsString();
  }
}
