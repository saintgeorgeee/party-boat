# Party Boat Paper 1.21.4

Server component for the Party Boat Fabric client mod.

## Install

1. Run a Paper 1.21.4 server with Java 21.
2. Put `party-boat-paper-1.1.2.jar` in the server's `plugins` directory.
3. Put the matching Fabric client jar and Fabric API in each participating player's `mods` directory.
4. Start the server and reconnect the clients.

## Commands

- `/partyboat invite <player>` sends a party request.
- `/partyboat accept` accepts the pending request.
- `/partyboat decline` declines the pending request.
- `/partyboat leave` ends the two-player party.
- `/partyboat operator` opens the live Party Boat panel for server operators.

The host drives with W/S. The invited player drives with A/D. Once the host is driving a boat, the plugin moves the invited player into that boat as a passenger, including across distance or worlds. Leaving the party or disconnecting ends the party.

The plugin does not modify boat velocity or rotation. It combines key states and returns them to the driving host's Fabric client, which uses Minecraft's normal boat control path.

## Disclaimer

This project was coded with AI assistance. The source is published as-is; review, test, and adapt it before using it on a production server.
