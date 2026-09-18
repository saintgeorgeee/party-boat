# Party Boat

Party Boat lets two Fabric players share control of a Minecraft boat on a Paper 1.21.4 server.

## Projects

- `fabric-client`: the Fabric client mod required by both players.
- `paper-plugin`: the Paper server plugin.

## Current Setup

Install the Fabric client mod and Fabric API on both participating clients. Install the Paper plugin on the server. The host controls throttle with W/S; the invited passenger controls steering with A/D.

Current commands:

- `/partyboat invite <player>`
- `/partyboat accept`
- `/partyboat decline`
- `/partyboat leave`
- `/partyboat operator` for server operators

See the README inside each active module for build and installation details.

## Disclaimer

This project was coded with AI assistance. The source is published as-is; review, test, and adapt it before using it on a production server.
