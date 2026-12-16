# Stacks and Queues Experiments

Java correctness verification and queue performance benchmarks comparing bounded array and linked implementations.

## Repository Structure

- `correctness/Checks.java` — Exhaustive 6-step verification against a list model, reference-shift counting, circular wraparound check, Tower of Hanoi trace, and bank FIFO/LIFO simulation.
- `correctness/results.txt` — Recorded output from `Checks.java`.
- `benchmark/QueueTiming.java` — Microbenchmark measuring nanoseconds per operation for `ShiftingQueue`, `RingQueue`, `LinkedQueue`, and `ArrayDeque` under `batch` and `alternate` workloads.
- `benchmark/results.csv` — Raw timing observations (168 rows: 2 workloads × 3 sizes × 4 implementations × 7 measured trials after 5 warm-up rounds).
- `benchmark/summary.csv` — Median, minimum, and maximum `ns_per_operation` per configuration.
- `environment.txt` — Hardware, OS, JDK version, and JVM heap flags used for the run.

## Environment

- **OS:** Microsoft Windows 11 Home Single Language
- **CPU:** 11th Gen Intel(R) Core(TM) i5-1135G7 @ 2.40GHz
- **RAM:** 15.77 GB
- **JDK:** OpenJDK 21.0.12 LTS (`Temurin-21.0.12+8`, 64-Bit Server VM)
- **JVM Flags:** `-Xms256m -Xmx256m`

## How to Run

```bash
java correctness/Checks.java > correctness/results.txt
java -Xms256m -Xmx256m benchmark/QueueTiming.java > benchmark/results.csv
```

## Summary of Results

### 1. Correctness & Case Studies (`correctness/results.txt`)

- **Exhaustive 6-step tests (`capacities 1..3`, 4,096 sequences each):**
  - `Stack`: `12,288` runs, `73,728` steps, `EMPTY=16,452`, `FULL=10,916`, `mismatches=0`
  - `Shifting queue`: `12,288` runs, `73,728` steps, `EMPTY=16,452`, `FULL=10,916`, `mismatches=0`
  - `Ring queue`: `12,288` runs, `73,728` steps, `EMPTY=16,452`, `FULL=10,916`, `mismatches=0`
- **Reference shifts during removal:**
  - Batch fill-then-drain (`ShiftingQueue`): `6` (`m=4`), `120` (`m=16`), `2,016` (`m=64`), `32,640` (`m=256`), `523,776` (`m=1024`), matching $m(m-1)/2$.
  - `RingQueue` (batch & alternate) and `ShiftingQueue` (alternate): `0` shifts across all sizes.
- **Circular wraparound (5-slot array):** `storage=[F, null, C, D, E]`, `front=2`, `logical=[C, D, E, F]`.
- **Tower of Hanoi (3 disks):** Solved in `7` moves, ending with `C=[3, 2, 1]`.
- **Single-teller bank simulation:**
  - `FIFO`: service order `ABCD`, waits `[0, 3, 6, 7]`, mean `4.0`, max `7`.
  - `LIFO`: service order `ACDB`, waits `[0, 11, 2, 3]`, mean `4.0`, max `11`.

### 2. Queue Timing Benchmark (`benchmark/summary.csv`)

Median time in nanoseconds per operation (over 7 measured trials):

| Workload  | Size | ShiftingQueue | RingQueue | LinkedQueue | ArrayDeque |
| --------- | ---: | ------------: | --------: | ----------: | ---------: |
| batch     |  128 |       129.778 |    12.436 |       8.168 |     11.417 |
| batch     | 1024 |       602.701 |     8.638 |      11.377 |      7.225 |
| batch     | 4096 |      1687.497 |     4.662 |       5.912 |      4.279 |
| alternate |  128 |        13.474 |    16.209 |      16.058 |     12.585 |
| alternate | 1024 |         6.583 |     6.482 |       6.136 |      6.212 |
| alternate | 4096 |         3.991 |     4.741 |       5.399 |      4.192 |

Under the `batch` workload, `ShiftingQueue` scales linearly per operation (quadratic total shifts) as queue occupancy grows, whereas `RingQueue`, `LinkedQueue`, and `ArrayDeque` remain near constant time per operation. Under `alternate` (insert followed immediately by remove), at most one item is stored at a time, so `ShiftingQueue` performs zero shifts and matches the other implementations.
