# AI prompt log: Part 2 (weather alerts)

Tool: Claude (Anthropic), used in chat sessions. Sessions were on Dec 11, 2026.

## Prompts and what they were used for

1. Read the final project spec and plan Parts 1 and 2.
2. Chose the weather alerts app for Part 2, using the Open-Meteo public API, a REST API, and Kafka.
3. Wrote the architecture for Part 2: services, topics, and REST endpoints (kept in the project doc).
4. Built the Part 2 services with an in-memory broker and a stub weather source for tests. The Kafka adapter was written but not compiled, because kafka-clients was not available in the build environment.
5. Built a first-draft version of the app, then refactored it, so the before and after can be compared. The assistant wrote the first draft to show the design path. It was not output from a generation prompt on the original spec.
6. Asked for PlantUML class and sequence diagrams generated from the code.

## What I checked and changed by hand

- Ran all 9 unit, pipeline, and acceptance tests locally against the refactored code.
- Reviewed the refactor steps and confirmed each one against the code.
- Checked that the doc matched the code.

## Known limits

- The Kafka adapter and the live Open-Meteo call have not been run. They need a Kafka broker and network access on the machine that runs them.
- Tests use a small built-in runner, not JUnit, because Maven Central was not reachable in the build environment.
