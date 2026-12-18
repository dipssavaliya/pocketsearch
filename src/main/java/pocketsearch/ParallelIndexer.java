package pocketsearch;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

/**
 * Builds an {@link InvertedIndex} on several threads.
 *
 * <p>The documents are split into contiguous ranges, one per thread. Each thread indexes its
 * range into its own segment, so nothing is shared and no locks are needed while indexing.
 * The segments are then merged in range order, which gives exactly the same index as adding
 * the documents one at a time.
 */
public final class ParallelIndexer {

  private ParallelIndexer() {
  }

  /** Indexes {@code texts} with {@code numThreads} threads. Document ids are list positions. */
  public static InvertedIndex build(final List<String> texts, int numThreads)
      throws InterruptedException, ExecutionException {
    if (numThreads < 1) {
      throw new IllegalArgumentException("numThreads must be at least 1");
    }
    if (texts.isEmpty()) {
      return new InvertedIndex();
    }

    int rangeSize = (texts.size() + numThreads - 1) / numThreads;
    ExecutorService pool = Executors.newFixedThreadPool(numThreads);
    try {
      List<Future<InvertedIndex>> segments = new ArrayList<>();
      for (int t = 0; t < numThreads; t++) {
        final int start = t * rangeSize;
        final int end = Math.min(start + rangeSize, texts.size());
        if (start >= end) {
          break;
        }
        segments.add(pool.submit(new Callable<InvertedIndex>() {
          @Override
          public InvertedIndex call() {
            InvertedIndex segment = new InvertedIndex();
            for (int docId = start; docId < end; docId++) {
              segment.addDocument(docId, texts.get(docId));
            }
            return segment;
          }
        }));
      }

      // Future.get() waits for the segment and makes its contents visible to this thread.
      InvertedIndex result = segments.get(0).get();
      for (int i = 1; i < segments.size(); i++) {
        result.merge(segments.get(i).get());
      }
      return result;
    } finally {
      pool.shutdown();
    }
  }
}
