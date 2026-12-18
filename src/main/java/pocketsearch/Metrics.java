package pocketsearch;

import java.util.List;
import java.util.Set;

public class Metrics {

  // How good is the top 10? 1.0 = right PDFs at the very top, 0 = none found
  public static double ndcgAt10(List<String> rankedIds, Set<String> relevant) {
    double dcg = 0;
    for (int i = 0; i < rankedIds.size() && i < 10; i++) {
      if (relevant.contains(rankedIds.get(i))) {
        dcg += 1.0 / log2(i + 2); // rank 1 counts 1.0, rank 2 counts 0.63, ...
      }
    }
    double idcg = 0; // best possible score for this question
    int ideal = Math.min(relevant.size(), 10);
    for (int i = 0; i < ideal; i++) {
      idcg += 1.0 / log2(i + 2);
    }
    if (idcg == 0) {
      return 0;
    }
    return dcg / idcg;
  }

  // p = 0.95 gives the time that 95% of searches are faster than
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