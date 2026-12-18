package pocketsearch;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

public class Bm25SearcherTest {

  private InvertedIndex index;
  private Bm25Searcher searcher;

  @BeforeEach
  void setUp() {
    index = new InvertedIndex();
    index.addDocument(1, "Vitamin D helps bone health.");
    index.addDocument(2, "Bone loss is common. Vitamin D and calcium help.");
    index.addDocument(3, "Exercise improves heart health.");
    searcher = new Bm25Searcher(index);
  }

  // doc ids in result order
  private List<Integer> ids(List<SearchResult> results) {
    List<Integer> ids = new ArrayList<Integer>();
    for (SearchResult r : results) {
      ids.add(r.docId());
    }
    return ids;
  }

  @Test
  void averageLengthIsCorrect() {
    assertEquals(16.0 / 3, index.averageDocLength(), 0.0001);
  }

  @Test
  void shorterDocumentRanksFirst() {
    assertEquals(List.of(1, 2), ids(searcher.search("vitamin bone", 10)));
  }

  @Test
  void scoreMatchesHandCalculation() {
    double score = searcher.search("vitamin bone", 10).get(0).score();
    assertEquals(0.9647, score, 0.001);
  }

  @Test
  void onlyDocumentsWithTheWordAreReturned() {
    assertEquals(List.of(3), ids(searcher.search("heart", 10)));
  }

  @Test
  void returnsAtMostK() {
    assertEquals(List.of(3), ids(searcher.search("health", 1)));
  }

  @Test
  void unknownWordGivesNoResults() {
    assertEquals(List.of(), ids(searcher.search("pizza", 10)));
  }

  @Test
  void equalScoresAreOrderedByDocId() {
    InvertedIndex same = new InvertedIndex();
    same.addDocument(9, "heart health");
    same.addDocument(4, "heart health");
    same.addDocument(6, "heart health");
    assertEquals(List.of(4, 6), ids(new Bm25Searcher(same).search("heart", 2)));
  }
}
