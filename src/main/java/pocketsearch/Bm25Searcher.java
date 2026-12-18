package pocketsearch;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;

/**
 * Ranks documents with Okapi BM25 (k1 = 1.2, b = 0.75).
 *
 * <pre>
 * score(d, q) = sum over query words w of idf(w) * tf * (k1 + 1) / (tf + k1 * (1 - b + b * |d| / avgdl))
 * idf(w)      = ln(1 + (N - n + 0.5) / (n + 0.5))
 * </pre>
 *
 * where tf is the count of w in d, N the number of documents and n the documents containing w.
 */
public class Bm25Searcher {

  private static final double K1 = 1.2;
  private static final double B = 0.75;

  // Higher score first; equal scores are ordered by the smaller docId.
  private static final Comparator<SearchResult> BEST_FIRST = new Comparator<SearchResult>() {
    @Override
    public int compare(SearchResult a, SearchResult b) {
      if (a.score() != b.score()) {
        return Double.compare(b.score(), a.score());
      }
      return Integer.compare(a.docId(), b.docId());
    }
  };

  private static final Comparator<SearchResult> WORST_FIRST = Collections.reverseOrder(BEST_FIRST);

  private final InvertedIndex index;
  private final Tokenizer tokenizer = new Tokenizer();

  public Bm25Searcher(InvertedIndex index) {
    this.index = index;
  }

  /** Returns at most k results, best first. */
  public List<SearchResult> search(String query, int k) {
    if (k <= 0) {
      return new ArrayList<>();
    }

    Map<Integer, Double> scores = new HashMap<>();
    int totalDocs = index.docCount();
    double avgLength = index.averageDocLength();

    for (String word : tokenizer.tokenize(query)) {
      List<Posting> postings = index.getPostings(word);
      if (postings.isEmpty()) {
        continue;
      }
      int docsWithWord = postings.size();
      double idf = Math.log(1 + (totalDocs - docsWithWord + 0.5) / (docsWithWord + 0.5));

      for (Posting p : postings) {
        int count = p.count();
        int length = index.docLength(p.docId());
        double tfPart = count * (K1 + 1) / (count + K1 * (1 - B + B * length / avgLength));

        double old = 0;
        if (scores.containsKey(p.docId())) {
          old = scores.get(p.docId());
        }
        scores.put(p.docId(), old + idf * tfPart);
      }
    }

    // Top-k with a min-heap of size k: O(n log k) instead of sorting every candidate.
    // The root is the weakest result kept so far and is evicted when a better one arrives.
    PriorityQueue<SearchResult> heap = new PriorityQueue<>(k + 1, WORST_FIRST);
    for (Map.Entry<Integer, Double> entry : scores.entrySet()) {
      heap.add(new SearchResult(entry.getKey(), entry.getValue()));
      if (heap.size() > k) {
        heap.poll();
      }
    }

    List<SearchResult> results = new ArrayList<>(heap);
    Collections.sort(results, BEST_FIRST);
    return results;
  }
}
