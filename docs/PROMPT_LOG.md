# AI prompt log: Part 2 (weather alerts)

Tool: Claude (Anthropic), in chat sessions on Dec 11, 2026.

## What I did

- Chose the weather alerts app, the Open-Meteo API, and Kafka, and set the scope before any code.
- Reviewed the Part 2 architecture before building: services, topics, and endpoints.
- Asked for the services, REST API, and tests, then directed changes when Kafka and the live API couldn't run in the build environment.
- Asked for a first-draft version and a refactor, so the design path can be shown and explained.
- Set up the Git history, reset commit authors, and pushed the repo to GitHub.

## Prompts used

1. Read the spec and planned both parts.
2. Chose the weather alerts app with Open-Meteo, a REST API, and Kafka.
3. Wrote the Part 2 architecture: services, topics, and endpoints.
4. Built the services with an in-memory broker, plus a Kafka adapter.
5. Wrote a first-draft version and refactored it. The assistant wrote the first draft to show the design path, not from a prompt on the spec.
6. Generated PlantUML class and sequence diagrams from the code.

All 9 tests pass locally. The Kafka path and the live Open-Meteo call were run end to end against Kafka in Docker. A Kafka round-trip test is included.
