package pocketsearch;

/** A corpus document. The searchable text is the title followed by the body. */
public record Document(String id, String title, String body) {

  public String searchableText() {
    return title + " " + body;
  }
}
