package pocketsearch;

/** A ranked hit: internal document id and its BM25 score. */
public record SearchResult(int docId, double score) {
}
