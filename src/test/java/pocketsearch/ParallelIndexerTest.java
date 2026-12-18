package pocketsearch;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;
import org.junit.jupiter.api.Test;

public class ParallelIndexerTest {

  private static final List<String> TEXTS = List.of(
      "Vitamin D helps bone health.",
      "Bone loss is common. Vitamin D and calcium help.",
      "Exercise improves heart health.",
      "Vitamin C, vitamin E and more vitamin.",
      "Heart disease and bone disease are common.",
      "Calcium is good for bones and teeth.",
      "Daily exercise helps the heart.");

  // Reference: documents added one at a time, docId = position in the list
  private InvertedIndex buildSequentially(List<String> texts) {
    InvertedIndex index = new InvertedIndex();
    for (int docId = 0; docId < texts.size(); docId++) {
      index.addDocument(docId, texts.get(docId));
    }
    return index;
  }

  @Test
  void sameIndexAsSequentialBuild() throws Exception {
    InvertedIndex expected = buildSequentially(TEXTS);
    InvertedIndex actual = ParallelIndexer.build(TEXTS, 3);

    assertEquals(expected.docCount(), actual.docCount());
    assertEquals(expected.averageDocLength(), actual.averageDocLength(), 0.0001);
    for (int docId = 0; docId < TEXTS.size(); docId++) {
      assertEquals(expected.docLength(docId), actual.docLength(docId));
    }
    for (String word : List.of("vitamin", "bone", "heart", "calcium", "exercise")) {
      assertEquals(expected.getPostings(word), actual.getPostings(word));
    }
  }

  @Test
  void sameSearchResults() throws Exception {
    Bm25Searcher sequential = new Bm25Searcher(buildSequentially(TEXTS));
    Bm25Searcher parallel = new Bm25Searcher(ParallelIndexer.build(TEXTS, 4));
    assertEquals(sequential.search("vitamin bone health", 10),
        parallel.search("vitamin bone health", 10));
  }

  @Test
  void moreThreadsThanDocuments() throws Exception {
    InvertedIndex index = ParallelIndexer.build(List.of("cat", "dog"), 8);
    assertEquals(2, index.docCount());
  }

  @Test
  void mergeRejectsDuplicateIds() {
    InvertedIndex a = new InvertedIndex();
    a.addDocument(1, "vitamin d");
    InvertedIndex b = new InvertedIndex();
    b.addDocument(1, "bone health");
    assertThrows(IllegalArgumentException.class, () -> a.merge(b));
  }
}
