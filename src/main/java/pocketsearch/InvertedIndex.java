package pocketsearch;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * In-memory inverted index: for every word, the documents that contain it and how often.
 * It also keeps each document's length, which BM25 uses for length normalization.
 *
 * <p>Not thread-safe. {@link ParallelIndexer} builds one index per thread and merges them.
 */
public class InvertedIndex {

  private final Tokenizer tokenizer = new Tokenizer();

  // word -> postings, in the order the documents were added
  private final Map<String, List<Posting>> index = new HashMap<>();

  // docId -> number of tokens in the document
  private final Map<Integer, Integer> docLengths = new HashMap<>();

  private long totalLength = 0;

  public void addDocument(int docId, String text) {
    if (docLengths.containsKey(docId)) {
      throw new IllegalArgumentException("Duplicate docId: " + docId);
    }
    List<String> tokens = tokenizer.tokenize(text);
    docLengths.put(docId, tokens.size());
    totalLength += tokens.size();

    // term frequencies within this document
    Map<String, Integer> counts = new HashMap<>();
    for (String word : tokens) {
      if (counts.containsKey(word)) {
        counts.put(word, counts.get(word) + 1);
      } else {
        counts.put(word, 1);
      }
    }

    for (String word : counts.keySet()) {
      if (!index.containsKey(word)) {
        index.put(word, new ArrayList<Posting>());
      }
      index.get(word).add(new Posting(docId, counts.get(word)));
    }
  }

  /** Postings for a word, or an empty list if the word was never indexed. */
  public List<Posting> getPostings(String word) {
    if (index.containsKey(word)) {
      return index.get(word);
    }
    return new ArrayList<Posting>();
  }

  public int docLength(int docId) {
    if (docLengths.containsKey(docId)) {
      return docLengths.get(docId);
    }
    return 0;
  }

  public int docCount() {
    return docLengths.size();
  }

  public double averageDocLength() {
    if (docLengths.isEmpty()) {
      return 0;
    }
    return (double) totalLength / docLengths.size();
  }

  /**
   * Appends another index to this one. Merging segments in docId order keeps every
   * posting list sorted by docId, so the result matches a single-threaded build.
   */
  public void merge(InvertedIndex other) {
    for (int docId : other.docLengths.keySet()) {
      if (docLengths.containsKey(docId)) {
        throw new IllegalArgumentException("Duplicate docId: " + docId);
      }
    }
    docLengths.putAll(other.docLengths);
    totalLength += other.totalLength;

    for (String word : other.index.keySet()) {
      if (!index.containsKey(word)) {
        index.put(word, new ArrayList<Posting>());
      }
      index.get(word).addAll(other.index.get(word));
    }
  }
}
