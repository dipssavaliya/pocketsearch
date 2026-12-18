package pocketsearch;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class Bm25Searcher {

    private static final double K1 = 1.2;
    private static final double B = 0.75;

    private InvertedIndex index;
    private Tokenizer tokenizer = new Tokenizer();

    public Bm25Searcher(InvertedIndex index) {
        this.index = index;
    }

    public List<SearchResult> search(String query, int k) {
        // Step 1: clean the query the same way as the PDFs
        List<String> queryWords = tokenizer.tokenize(query);

        // Step 2: points per PDF, starting empty
        Map<Integer, Double> scores = new HashMap<Integer, Double>();
        int totalDocs = index.docCount();
        double avgLength = index.averageDocLength();

        // Step 3: each query word gives points to the PDFs that contain it
        for (String word : queryWords) {
            List<Posting> postings = index.getPostings(word);
            if (postings.isEmpty()) {
                continue;                          // word is in no PDF
            }

            // Part 1: how rare is the word (same for every PDF)
            int docsWithWord = postings.size();
            double idf = Math.log(1 + (totalDocs - docsWithWord + 0.5) / (docsWithWord + 0.5));

            for (Posting p : postings) {
                // Part 2: how many times, adjusted for this PDF's length
                int count = p.count();
                int length = index.docLength(p.docId());
                double tfPart = count * (K1 + 1)
                        / (count + K1 * (1 - B + B * length / avgLength));

                // points = Part 1 x Part 2, added to this PDF's total
                double old = 0;
                if (scores.containsKey(p.docId())) {
                    old = scores.get(p.docId());
                }
                scores.put(p.docId(), old + idf * tfPart);
            }
        }

        // Step 4: map -> list, sorted by points (highest first)
        List<SearchResult> results = new ArrayList<SearchResult>();
        for (int docId : scores.keySet()) {
            results.add(new SearchResult(docId, scores.get(docId)));
        }
        Collections.sort(results, new Comparator<SearchResult>() {
            @Override
            public int compare(SearchResult a, SearchResult b) {
                if (a.score() != b.score()) {
                    return Double.compare(b.score(), a.score());   // higher score first
                }
                return Integer.compare(a.docId(), b.docId());       // tie: smaller ID first
            }
        });

        // Step 5: keep only the top k
        if (results.size() > k) {
            return new ArrayList<SearchResult>(results.subList(0, k));
        }
        return results;
    }
}