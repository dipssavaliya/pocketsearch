package pocketsearch;

/** One entry of a posting list: a document and how many times the word occurs in it. */
public record Posting(int docId, int count) {
}
