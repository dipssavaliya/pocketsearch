package pocketsearch;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

public class BeirDatasetTest {

  @TempDir
  Path dir;

  @Test
  void readsCorpusInFileOrder() throws Exception {
    Files.writeString(dir.resolve("corpus.jsonl"),
        "{\"_id\": \"42\", \"title\": \"Bone health\", \"text\": \"Vitamin D helps.\"}\n"
            + "{\"_id\": \"7\", \"title\": null, \"text\": \"Exercise and the heart.\"}\n");

    List<Document> docs = BeirDataset.readCorpus(dir);

    assertEquals(2, docs.size());
    assertEquals("42", docs.get(0).id());
    assertEquals("Bone health Vitamin D helps.", docs.get(0).searchableText());
    assertEquals("7", docs.get(1).id());
    assertEquals("", docs.get(1).title());
  }

  @Test
  void readsQueries() throws Exception {
    Files.writeString(dir.resolve("queries.jsonl"),
        "{\"_id\": \"1\", \"text\": \"vitamin d and bones\", \"metadata\": {}}\n");

    assertEquals(Map.of("1", "vitamin d and bones"), BeirDataset.readQueries(dir));
  }

  @Test
  void readsQrelsAndSkipsZeroScores() throws Exception {
    Files.createDirectories(dir.resolve("qrels"));
    Files.writeString(dir.resolve("qrels").resolve("test.tsv"),
        "query-id\tcorpus-id\tscore\n1\t42\t1\n1\t7\t1\n2\t7\t0\n");

    Map<String, Set<String>> qrels = BeirDataset.readQrels(dir, "test");

    assertEquals(1, qrels.size());
    assertEquals(Set.of("42", "7"), qrels.get("1"));
  }
}
