package pocketsearch;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

/** Splits text into lowercase alphanumeric tokens and drops common English stopwords. */
public class Tokenizer {

  // Compiled once. String.split(regex) would compile the pattern again on every call.
  private static final Pattern NON_ALPHANUMERIC = Pattern.compile("[^a-z0-9]+");

  private static final Set<String> STOPWORDS = Set.of(
      "a", "an", "and", "are", "as", "at", "be", "by", "for", "from", "in", "is",
      "it", "of", "on", "or", "that", "the", "this", "to", "was", "were", "with");

  public List<String> tokenize(String text) {
    List<String> tokens = new ArrayList<>();
    for (String part : NON_ALPHANUMERIC.split(text.toLowerCase(Locale.ROOT))) {
      if (part.isEmpty() || STOPWORDS.contains(part)) {
        continue;
      }
      tokens.add(part);
    }
    return tokens;
  }
}
