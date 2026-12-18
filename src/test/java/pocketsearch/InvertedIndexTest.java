package pocketsearch;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

public class InvertedIndexTest {

  private InvertedIndex index;

  @BeforeEach
  void setUp() {
    index = new InvertedIndex();
    index.addDocument(1, "Vitamin D helps bone health.");
    index.addDocument(2, "Bone loss is common. Vitamin D and calcium help.");
    index.addDocument(3, "Exercise improves heart health.");
  }

  @Test
  void wordInTwoDocuments() {
    assertEquals(List.of(new Posting(1, 1), new Posting(2, 1)),
        index.getPostings("vitamin"));
  }

  @Test
  void wordInOneDocument() {
    assertEquals(List.of(new Posting(3, 1)), index.getPostings("heart"));
  }

  @Test
  void unknownWordGivesEmptyList() {
    assertEquals(List.of(), index.getPostings("pizza"));
  }

  @Test
  void stopwordsAreNotIndexed() {
    assertEquals(List.of(), index.getPostings("and"));
  }

  @Test
  void countsRepeatedWords() {
    index.addDocument(4, "Vitamin C, vitamin E and more vitamin.");
    assertEquals(new Posting(4, 3), index.getPostings("vitamin").get(2));
  }

  @Test
  void storesDocumentLengthsAndCount() {
    assertEquals(5, index.docLength(1));
    assertEquals(7, index.docLength(2));
    assertEquals(4, index.docLength(3));
    assertEquals(3, index.docCount());
  }

  @Test
  void duplicateDocIdThrows() {
    assertThrows(IllegalArgumentException.class,
        () -> index.addDocument(1, "Some new text"));
  }
}