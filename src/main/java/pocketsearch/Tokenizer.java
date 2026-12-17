package pocketsearch;

import java.util.*;

public class Tokenizer {
  /*
   * 1. take text
   * 2. Convert to lowercase letters
   * 3. create array of that string using rajax that can avoid a-z and 0-9
   * 4. loop in the array to avoid space,stopwrods list and add others n list of
   * string
   */
  private static final Set<String> STOPWORDS = Set.of("a", "an", "and", "are", "as", "at", "be", "by", "for", "from",
      "in", "is",
      "it", "of", "on", "or", "that", "the", "this", "to", "was", "were", "with");

  public List<String> tokenize(String text) {
    List<String> tokens = new ArrayList<>();

    String lowercase = text.toLowerCase(Locale.ROOT);
    String[] parts = lowercase.split("[^a-z0-9]+");
    for (String part : parts) {
      if (part.isEmpty()) {
        continue;
      }
      if (STOPWORDS.contains(part)) {
        continue;
      }
      tokens.add(part);
    }
    return tokens;

  }
}