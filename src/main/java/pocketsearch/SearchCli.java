package pocketsearch;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Interactive search over a BEIR corpus. Type a query to see the top 10 titles; an empty line
 * exits.
 *
 * <p>Usage: {@code SearchCli [datasetFolder]}
 */
public class SearchCli {

  private static final int TITLE_WIDTH = 90;

  public static void main(String[] args) throws Exception {
    Path folder = Path.of(args.length > 0 ? args[0] : "data/scifact");
    List<Document> corpus = BeirDataset.readCorpus(folder);

    List<String> texts = new ArrayList<>();
    for (Document doc : corpus) {
      texts.add(doc.searchableText());
    }
    long start = System.nanoTime();
    InvertedIndex index = ParallelIndexer.build(texts, Runtime.getRuntime().availableProcessors());
    System.out.printf("Indexed %d documents in %.0f ms.%n",
        index.docCount(), (System.nanoTime() - start) / 1e6);

    Bm25Searcher searcher = new Bm25Searcher(index);
    BufferedReader in = new BufferedReader(new InputStreamReader(System.in, StandardCharsets.UTF_8));
    while (true) {
      System.out.print("\nquery> ");
      String query = in.readLine();
      if (query == null || query.isBlank()) {
        break;
      }

      long t0 = System.nanoTime();
      List<SearchResult> results = searcher.search(query, 10);
      double ms = (System.nanoTime() - t0) / 1e6;

      if (results.isEmpty()) {
        System.out.println("No matches.");
      }
      for (int i = 0; i < results.size(); i++) {
        SearchResult r = results.get(i);
        Document doc = corpus.get(r.docId());
        System.out.printf("%2d. %6.2f  %-9s %s%n", i + 1, r.score(), doc.id(), shorten(doc.title()));
      }
      System.out.printf("(%.2f ms)%n", ms);
    }
  }

  private static String shorten(String title) {
    if (title.length() <= TITLE_WIDTH) {
      return title;
    }
    return title.substring(0, TITLE_WIDTH - 3) + "...";
  }
}
