package pocketsearch;
import java.util.*;
public class Tokenizer {
  public static void main(String[] args)
  {

  }
  private static final Set<String> STOPWORDS=Set.of("a", "an", "and", "are", "as", "at", "be", "by", "for", "from", "in", "is",
    "it", "of", "on", "or", "that", "the", "this", "to", "was", "were", "with");
    
  public List<String> tokenize(String text){
    List<String> tokens = new ArrayList<>();

    String lowercase = text.toLowerCase(Locale.ROOT);
    String[] parts = lowercase.split("[^a-z0-9]+");
    for(String part:parts)
    {
      if(part.isEmpty())
      {
        continue;
      }
      if(STOPWORDS.contains(part))
      {
        continue;
      }
      tokens.add(part);
    }
    return tokens;

  }
}