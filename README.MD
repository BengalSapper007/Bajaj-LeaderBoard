# Quiz Leaderboard System

Internship assignment solution — Bajaj Finserv Health × SRM Java Qualifier.

## Problem Summary

Poll an external quiz API 10 times, deduplicate score events, aggregate per-participant totals, and submit a sorted leaderboard.

## How It Works

1. **10 Polls** — calls `GET /quiz/messages?regNo=...&poll=0..9` with a mandatory 5-second delay between each
2. **Deduplication** — uses a `HashSet` keyed on `roundId::participant` to skip events already seen
3. **Aggregation** — accumulates scores per participant in a `HashMap`
4. **Sort** — sorts by `totalScore` descending
5. **Submit** — POSTs the leaderboard to `POST /quiz/submit` exactly once

## Tech Stack

- Java 11+
- `java.net.http.HttpClient` (no external HTTP library needed)
- Jackson Databind (JSON parsing)
- Maven (build + fat JAR)

## Run Locally

### Prerequisites
- Java 11+
- Maven 3.x

### Steps

```bash
# Clone
git clone https://github.com/BengalSapper007/quiz-leaderboard.git
cd quiz-leaderboard

# Build fat JAR
mvn clean package -q

# Run (takes ~50 seconds)
java -jar target/quiz-leaderboard-1.0-SNAPSHOT.jar
```

### Expected Output

```
=== Starting 10 polls ===

Poll 0 → HTTP 200
  New events: 4 | Duplicates skipped: 0
  Waiting 5 seconds...

Poll 1 → HTTP 200
  New events: 2 | Duplicates skipped: 2
  Waiting 5 seconds...
...

=== Leaderboard ===
  Alice → 150
  Bob   → 120
Grand Total: 270

=== Submit Response (HTTP 200) ===
{"isCorrect":true,"isIdempotent":true,...}
```

## Key Design Decision

The deduplication key is `roundId + "::" + participant`.  
This means the same participant CAN have scores in different rounds — only exact duplicates (same round, same person) are discarded.
