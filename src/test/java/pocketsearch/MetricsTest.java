package pocketsearch;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

public class MetricsTest {

  @Test
  void rightAnswerFirstIsPerfect() {
    assertEquals(1.0, Metrics.ndcgAt10(List.of("a", "b"), Set.of("a")), 0.0001);
  }

  @Test
  void rightAnswerSecondCountsLess() {
    assertEquals(0.6309, Metrics.ndcgAt10(List.of("x", "a"), Set.of("a")), 0.0001);
  }

  @Test
  void noRightAnswerIsZero() {
    assertEquals(0.0, Metrics.ndcgAt10(List.of("x", "y"), Set.of("a")), 0.0001);
  }

  @Test
  void percentilePicksTheRightValue() {
    List<Double> values = new ArrayList<Double>();
    for (int i = 1; i <= 100; i++) {
      values.add((double) i);
    }
    assertEquals(95.0, Metrics.percentile(values, 0.95), 0.0001);
  }
}