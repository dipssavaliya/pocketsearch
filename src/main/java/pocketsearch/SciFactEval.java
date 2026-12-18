package pocketsearch;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Evaluates BM25 on the test split of a BEIR dataset (SciFact by default): nDCG@10 over all
 * test queries, plus the p50 and p95 query latency.
 *
 * <p>Usage: {@code SciFactEval [datasetFolder] [threads]}
 */
public class SciFactEval {

  public static void main(String[] args) throws Exception {
    Path folder = Path.of(args.length > 0 ? args[0] : "data/scifact");
    int threads = args.length > 1
        ? Integer.parseInt(args[1])
        : Runtime.getRuntime().availableProcessors();

    List<Document> corpus = BeirDataset.readCorpus(folder);
    Map<String, String> queries = BeirDataset.readQueries(folder);
    Map<String, Set<String>> qrels = BeirDataset.readQrels(folder, "test");

    List<String> texts = new ArrayList<>();
    for (Document doc : corpus) {
      texts.add(doc.searchableText());
    }
    long start = System.nanoTime();
    InvertedIndex index = ParallelIndexer.build(texts, threads);
    double indexSeconds = (System.nanoTime() - start) / 1e9;

    Bm25Searcher searcher = new Bm25Searcher(index);

    // One untimed pass first, so the search path is JIT-compiled before we measure it.
    for (String qid : qrels.keySet()) {
      searcher.search(queries.get(qid), 10);
    }

    List<Double> latenciesMs = new ArrayList<>();
    double ndcgSum = 0;
    for (String qid : qrels.keySet()) {
      long t0 = System.nanoTime();
      List<SearchResult> results = searcher.search(queries.get(qid), 10);
      latenciesMs.add((System.nanoTime() - t0) / 1e6);

      List<String> ranked = new ArrayList<>();
      for (SearchResult r : results) {
        ranked.add(corpus.get(r.docId()).id());
      }
      ndcgSum += Metrics.ndcgAt10(ranked, qrels.get(qid));
    }
    Collections.sort(latenciesMs);

    System.out.println("Documents:     " + index.docCount());
    System.out.printf("Index time:    %.2f s (%d threads, first build)%n", indexSeconds, threads);
    System.out.println("Test queries:  " + qrels.size());
    System.out.printf("nDCG@10:       %.3f%n", ndcgSum / qrels.size());
    System.out.printf("Latency p50:   %.3f ms%n", Metrics.percentile(latenciesMs, 0.50));
    System.out.printf("Latency p95:   %.3f ms%n", Metrics.percentile(latenciesMs, 0.95));
  }
}
