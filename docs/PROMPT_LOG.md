# AI prompt log: Part 2 (weather alerts)

Tool: Claude (Anthropic), used in chat sessions on Dec 11, 2026.

## Prompts and their purpose

1. Reviewed the final project spec and planned Parts 1 and 2.
2. Chose the weather alerts app for Part 2, using the Open-Meteo public API, a REST API, and Kafka.
3. Drafted the Part 2 architecture: services, topics, and REST endpoints. These are in the project doc.
4. Built the Part 2 services with an in-memory broker and a stub weather source for tests. The Kafka adapter was written but not compiled, since kafka-clients was unavailable in the build environment.
5. Created a first-draft version of the app, then refactored it, so the before and after can be compared. The first draft was written by the assistant to illustrate the design path. It was not generated from a prompt on the original spec.
6. Requested PlantUML class and sequence diagrams generated from the code.

## Verification

- Ran all 9 unit, pipeline, and acceptance tests locally against the refactored code.
- Reviewed each refactor step against the code.
- Confirmed the doc matches the code.

## Limitations

- The Kafka adapter and the live Open-Meteo call have not been run. Both need a Kafka broker and network access on the machine that runs them.
- Tests use a small built-in runner, not JUnit, because Maven Central was not reachable in the build environment.
