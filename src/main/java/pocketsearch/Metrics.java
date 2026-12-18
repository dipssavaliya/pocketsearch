package pocketsearch;

import java.util.List;
import java.util.Set;

/** Ranking quality and latency metrics used by the evaluation. */
public final class Metrics {

  private Metrics() {
  }

  /**
   * nDCG@10 with binary relevance. A relevant hit at rank r (1-based) adds 1 / log2(r + 1),
   * and the sum is divided by the best score possible for this query.
   */
  public static double ndcgAt10(List<String> rankedIds, Set<String> relevant) {
    double dcg = 0;
    for (int i = 0; i < rankedIds.size() && i < 10; i++) {
      if (relevant.contains(rankedIds.get(i))) {
        dcg += 1.0 / log2(i + 2);
      }
    }
    double idcg = 0;
    int ideal = Math.min(relevant.size(), 10);
    for (int i = 0; i < ideal; i++) {
      idcg += 1.0 / log2(i + 2);
    }
    if (idcg == 0) {
      return 0;
    }
    return dcg / idcg;
  }

  /** Nearest-rank percentile of an ascending list, for example p = 0.95 for p95. */
  public static double percentile(List<Double> sortedValues, double p) {
    int idx = (int) Math.ceil(p * sortedValues.size()) - 1;
    if (idx < 0) {
      idx = 0;
    }
    return sortedValues.get(idx);
  }

  private static double log2(double x) {
    return Math.log(x) / Math.log(2);
  }
}
