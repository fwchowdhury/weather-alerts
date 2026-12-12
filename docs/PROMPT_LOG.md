# AI prompt log: Part 2 (weather alerts)

Tool: Claude (Anthropic), in chat sessions on Dec 11, 2026.

1. Read the spec and planned both parts.
2. Chose the weather alerts app with Open-Meteo, a REST API, and Kafka.
3. Wrote the Part 2 architecture: services, topics, and endpoints.
4. Built the services with an in-memory broker, plus a Kafka adapter.
5. Wrote a first-draft version and refactored it. The assistant wrote the first draft to show the design path, not from a prompt on the spec.
6. Generated PlantUML class and sequence diagrams from the code.

I ran all 9 tests locally. The Kafka adapter and live API call have not been run yet.
