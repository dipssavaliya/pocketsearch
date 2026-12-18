# PocketSearch

A small full-text search engine written from scratch in Java 21. It covers the core pieces of a search system: tokenization, an inverted index, BM25 ranking, multi-threaded indexing, and an evaluation harness that scores the results against a public benchmark. No search libraries are used. The only dependency is Gson, for reading JSON lines.

## Results

Evaluated on [SciFact](https://github.com/allenai/scifact) from the [BEIR benchmark](https://github.com/beir-cellar/beir): 5,183 scientific abstracts and 300 test queries with known relevant documents.

| Metric | Value |
|---|---|
| nDCG@10 | 0.665 |
| Query latency, p50 / p95 | 0.42 ms / 0.89 ms |
| Index build, 5,183 documents | 136 ms on 8 threads (2.81x faster than 1 thread) |

The nDCG@10 matches the BM25 baseline reported in the BEIR paper (0.665).

Index build time by thread count, as the median of 5 builds after 3 warm-up builds. Every multi-threaded index returned exactly the same search results as the single-threaded one.

| Threads | Median (ms) | Speedup |
|---:|---:|---:|
| 1 | 382.9 | 1.00x |
| 2 | 218.2 | 1.76x |
| 4 | 151.9 | 2.52x |
| 8 | 136.1 | 2.81x |

Measured on a Windows laptop with an Intel Core i5-10210U (4 cores, 8 threads) and Java 21. Timings will be different on other machines.

## How it works

**Tokenizer.** Lowercases the text, splits on anything that is not a letter or a digit, and drops 23 common English stopwords. There is no stemming, so "bone" and "bones" are different terms.

**Inverted index.** A map from each term to its postings, a list of `(docId, count)` pairs, plus the length of every document. Everything is kept in memory.

**Ranking.** Okapi BM25 with k1 = 1.2 and b = 0.75. It rewards rare terms, repeated terms (with diminishing returns) and shorter documents. The best k results are kept in a min-heap of size k, so a query costs O(n log k) for n matching documents instead of sorting all of them.

**Parallel indexing.** The corpus is split into contiguous ranges, one per thread. Each thread builds its own index segment, so nothing is shared and no locks are needed while indexing. The segments are then merged in range order. That keeps every posting list sorted by document id and gives exactly the same index as a single-threaded build. The speedup is capped by the merge, which runs on one thread, and by memory bandwidth.

**Evaluation.** nDCG@10 with binary relevance, averaged over the 300 test queries. Latency is measured per query with `System.nanoTime()` after one untimed pass, so JIT compilation is not counted.

## Running it

You need Java 21 and Maven.

1. Download [scifact.zip](https://public.ukp.informatik.tu-darmstadt.de/thakur/BEIR/datasets/scifact.zip) and unzip it into `data/`, so that `data/scifact/corpus.jsonl` exists. The `data/` folder is ignored by git.
2. Run the tests and the programs:

```
mvn test
mvn -q compile exec:java "-Dexec.mainClass=pocketsearch.SciFactEval"
mvn -q compile exec:java "-Dexec.mainClass=pocketsearch.IndexBenchmark"
mvn -q compile exec:java "-Dexec.mainClass=pocketsearch.SearchCli"
```

Each program also accepts a dataset folder as its first argument, for example `"-Dexec.args=path/to/scifact"`, so any dataset in the BEIR layout works.

`SearchCli` reads queries from the console:

```
query> vitamin d deficiency pregnancy
 1.  20.62  30720103  Vitamin D status: measurement, interpretation, and clinical application.
 2.  20.46  23267371  Vitamin D: The "sunshine" vitamin.
 3.  20.09  275294    Environmental factors that influence the cutaneous production of vitamin D
```

## Project layout

```
src/main/java/pocketsearch/
  Tokenizer.java        text to terms
  InvertedIndex.java    postings, document lengths, merging segments
  ParallelIndexer.java  multi-threaded index build
  Bm25Searcher.java     BM25 scoring and top-k
  BeirDataset.java      reads the corpus, queries and relevance labels
  Metrics.java          nDCG@10 and percentiles
  SciFactEval.java      ranking quality and query latency
  IndexBenchmark.java   index build time vs. thread count
  SearchCli.java        interactive search
src/test/java/pocketsearch/
  31 JUnit 5 tests
```

## Limitations

- No stemming, phrase queries or field boosting.
- The index lives in memory and is rebuilt at every start. Writing compressed posting lists to disk and memory-mapping them would be the next step.
- Indexing and searching are separate phases. Adding documents while queries are running would need copy-on-write segments or a read-write lock.

## References

- N. Thakur et al., "BEIR: A Heterogeneous Benchmark for Zero-shot Evaluation of Information Retrieval Models", NeurIPS 2021 Datasets and Benchmarks Track.
- D. Wadden et al., "Fact or Fiction: Verifying Scientific Claims", EMNLP 2020.
