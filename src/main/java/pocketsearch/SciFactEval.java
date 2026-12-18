package pocketsearch;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.BufferedReader;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class SciFactEval {

  public static void main(String[] args) throws IOException {
    String folder = "D:/datasets/scifact";
    if (args.length > 0) {
      folder = args[0];
    }

    // 1. Read the PDFs and build the index (timed)
    InvertedIndex index = new InvertedIndex();
    List<String> sciFactIds = new ArrayList<String>(); // our id (0, 1, 2...) -> SciFact id
    long start = System.nanoTime();
    BufferedReader corpus = Files.newBufferedReader(Paths.get(folder, "corpus.jsonl"), StandardCharsets.UTF_8);
    String line;
    while ((line = corpus.readLine()) != null) {
      JsonObject doc = JsonParser.parseString(line).getAsJsonObject();
      String text = doc.get("title").getAsString() + " " + doc.get("text").getAsString();
      index.addDocument(sciFactIds.size(), text); // our id = position in the list
      sciFactIds.add(doc.get("_id").getAsString());
    }
    corpus.close();
    double indexSeconds = (System.nanoTime() - start) / 1e9;

    // 2. Read the questions: question id -> text
    Map<String, String> queries = new HashMap<String, String>();
    BufferedReader q = Files.newBufferedReader(Paths.get(folder, "queries.jsonl"), StandardCharsets.UTF_8);
    while ((line = q.readLine()) != null) {
      JsonObject query = JsonParser.parseString(line).getAsJsonObject();
      queries.put(query.get("_id").getAsString(), query.get("text").getAsString());
    }
    q.close();

    // 3. Read the answer key: question id -> right SciFact ids
    Map<String, Set<String>> answers = new HashMap<String, Set<String>>();
    BufferedReader qrels = Files.newBufferedReader(Paths.get(folder, "qrels", "test.tsv"), StandardCharsets.UTF_8);
    qrels.readLine(); // skip the header line
    while ((line = qrels.readLine()) != null) {
      String[] parts = line.split("\t");
      if (Double.parseDouble(parts[2]) > 0) {
        if (!answers.containsKey(parts[0])) {
          answers.put(parts[0], new HashSet<String>());
        }
        answers.get(parts[0]).add(parts[1]);
      }
    }
    qrels.close();

    // 4. Search every test question: quality (nDCG@10) and speed
    Bm25Searcher searcher = new Bm25Searcher(index);
    for (String qid : answers.keySet()) { // warm-up run, not measured
      searcher.search(queries.get(qid), 10);
    }
    List<Double> latenciesMs = new ArrayList<Double>();
    double ndcgSum = 0;
    for (String qid : answers.keySet()) {
      long t0 = System.nanoTime();
      List<SearchResult> results = searcher.search(queries.get(qid), 10);
      latenciesMs.add((System.nanoTime() - t0) / 1e6);

      List<String> ranked = new ArrayList<String>();
      for (SearchResult r : results) {
        ranked.add(sciFactIds.get(r.docId())); // our id -> SciFact id
      }
      ndcgSum += Metrics.ndcgAt10(ranked, answers.get(qid));
    }
    Collections.sort(latenciesMs);

    // 5. Print the numbers for the resume
    System.out.println("PDFs indexed:    " + index.docCount());
    System.out.printf("Index time:      %.2f s%n", indexSeconds);
    System.out.println("Test questions:  " + answers.size());
    System.out.printf("nDCG@10:         %.3f%n", ndcgSum / answers.size());
    System.out.printf("Latency p50:     %.3f ms%n", Metrics.percentile(latenciesMs, 0.50));
    System.out.printf("Latency p95:     %.3f ms%n", Metrics.percentile(latenciesMs, 0.95));
  }
}