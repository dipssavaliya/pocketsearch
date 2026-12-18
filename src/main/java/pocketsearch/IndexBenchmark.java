package pocketsearch;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Measures how indexing time scales with the number of threads. For each thread count it runs
 * 3 untimed warm-up builds, then reports the median of 5 timed builds. Every index is checked
 * against the single-threaded one.
 *
 * <p>Usage: {@code IndexBenchmark [datasetFolder]}
 */
public class IndexBenchmark {

  private static final int WARMUP_RUNS = 3;
  private static final int TIMED_RUNS = 5;

  private static final String[] CHECK_QUERIES = {
      "vitamin d deficiency during pregnancy",
      "exercise training improves blood vessel relaxation",
      "birth weight and breast cancer risk"
  };

  public static void main(String[] args) throws Exception {
    Path folder = Path.of(args.length > 0 ? args[0] : "data/scifact");

    List<String> texts = new ArrayList<>();
    for (Document doc : BeirDataset.readCorpus(folder)) {
      texts.add(doc.searchableText());
    }
    int cpuThreads = Runtime.getRuntime().availableProcessors();

    System.out.println("Documents:    " + texts.size());
    System.out.println("CPU threads:  " + cpuThreads);
    System.out.println();
    System.out.println("Threads  Median ms  Speedup  Same results");

    InvertedIndex reference = ParallelIndexer.build(texts, 1);
    double singleThreadMs = 0;
    for (int threads : threadCounts(cpuThreads)) {
      for (int i = 0; i < WARMUP_RUNS; i++) {
        ParallelIndexer.build(texts, threads);
      }

      List<Double> times = new ArrayList<>();
      InvertedIndex index = null;
      for (int i = 0; i < TIMED_RUNS; i++) {
        long start = System.nanoTime();
        index = ParallelIndexer.build(texts, threads);
        times.add((System.nanoTime() - start) / 1e6);
      }
      Collections.sort(times);
      double medianMs = times.get(TIMED_RUNS / 2);
      if (threads == 1) {
        singleThreadMs = medianMs;
      }

      String same = sameResults(reference, index) ? "yes" : "NO";
      System.out.printf("%-8d %-10.1f %-8s %s%n",
          threads, medianMs, String.format("%.2fx", singleThreadMs / medianMs), same);
    }
  }

  // 1, 2, 4 and 8 threads, plus the machine's own count when it has more than 8.
  private static List<Integer> threadCounts(int cpuThreads) {
    List<Integer> counts = new ArrayList<>(List.of(1, 2, 4, 8));
    if (cpuThreads > 8) {
      counts.add(cpuThreads);
    }
    return counts;
  }

  private static boolean sameResults(InvertedIndex a, InvertedIndex b) {
    if (a.docCount() != b.docCount() || a.averageDocLength() != b.averageDocLength()) {
      return false;
    }
    Bm25Searcher searcherA = new Bm25Searcher(a);
    Bm25Searcher searcherB = new Bm25Searcher(b);
    for (String query : CHECK_QUERIES) {
      if (!searcherA.search(query, 10).equals(searcherB.search(query, 10))) {
        return false;
      }
    }
    return true;
  }
}
