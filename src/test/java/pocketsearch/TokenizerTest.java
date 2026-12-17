package pocketsearch;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;

public class TokenizerTest {

  private final Tokenizer tokenizer = new Tokenizer();

  @Test
  void lowercasesAndRemovesPunctuation() {
    assertEquals(List.of("vitamin", "d", "helps", "bone", "health"),
        tokenizer.tokenize("Vitamin D helps bone health."));
  }

  @Test
  void removesStopwords() {
    assertEquals(List.of("bone", "loss", "common", "vitamin", "d", "calcium", "help"),
        tokenizer.tokenize("Bone loss is common. Vitamin D and calcium help."));
  }

  @Test
  void splitsHyphensAndKeepsNumbers() {
    assertEquals(List.of("covid", "19", "5g"),
        tokenizer.tokenize("COVID-19 and 5G!"));
  }

  @Test
  void ignoresExtraSpaces() {
    assertEquals(List.of("hello", "world"),
        tokenizer.tokenize("  Hello, WORLD!  "));
  }

  @Test
  void onlyStopwordsGivesEmptyList() {
    assertEquals(List.of(), tokenizer.tokenize("The, is, AND"));
  }

  @Test
  void emptyTextGivesEmptyList() {
    assertEquals(List.of(), tokenizer.tokenize(""));
  }
}