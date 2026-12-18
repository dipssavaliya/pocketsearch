package pocketsearch;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class InvertedIndex {
  private int totalLength = 0; // new field: sum of all PDF lengths

  private final Tokenizer tokenizer = new Tokenizer();

  // word -> list of (docId, count)--posting--docId,count
  private final Map<String, List<Posting>> index = new HashMap<>();

  // docId -> number of words in that document
  private final Map<Integer, Integer> docLengths = new HashMap<>();

  public void addDocument(int docId, String text) {
    // Step 1: tokenize the text
    List<String> tokens = tokenizer.tokenize(text);

    // Step 2: save the document length example: docid-1,total token:500
    if (docLengths.containsKey(docId)) {
      throw new IllegalArgumentException("Duplicate docId: " + docId);
    }
    docLengths.put(docId, tokens.size());
    totalLength = totalLength + tokens.size(); // ← moved here: inside the method

    // Step 3: count each word in this document example: hello:20
    Map<String, Integer> counts = new HashMap<>();
    for (String word : tokens) {
      if (counts.containsKey(word)) {
        counts.put(word, counts.get(word) + 1); // seen before: add 1
      } else {
        counts.put(word, 1); // first time: start at 1
      }
    }

    // Step 4: add one posting per word-- example: hello-dociD:1,count:20
    for (String word : counts.keySet()) {
      int count = counts.get(word);
      if (!index.containsKey(word)) {
        index.put(word, new ArrayList<Posting>()); // new word: make an empty list
      }
      index.get(word).add(new Posting(docId, count));
    }
  }

  // searching Hello--returns docId 1: count 20
  public List<Posting> getPostings(String word) {
    if (index.containsKey(word)) {
      return index.get(word);
    }
    return new ArrayList<Posting>(); // word not found: empty list
  }

  // return document length - takes docID-1, returns : 500
  public int docLength(int docId) {
    if (docLengths.containsKey(docId)) {
      return docLengths.get(docId);
    }
    return 0;
  }

  // return total documents
  public int docCount() {
    return docLengths.size();
  }

  // average PDF length (BM25 needs it)
  public double averageDocLength() {
    if (docLengths.isEmpty()) {
      return 0;
    }
    return (double) totalLength / docLengths.size();
  }
}