# Catan

https://gkuch22.github.io/catan/

LAN-first multiplayer Catan web application built with Spring Boot, React, TypeScript, and WebSocket/STOMP.

Project's goal is to make Catan playable by several people on the same local network without depending on a stable internet connection. One player's computer runs the game server, and the other players join from a browser using the shared local address or QR code.

![Catan lobby](docs/images/lobby.png)

![Catan game page](docs/images/game_page.png)

![Catan finish page](docs/images/finish.png)

## Features

- Local-network multiplayer: host a game from one machine and let nearby players join from laptops, phones, or tablets.
- Browser-based clients: players do not need to install a separate game client.
- Lobby flow: join, leave, mark readiness, view connected players, and start when everyone is ready.
- Shareable connection info: the app exposes the host address and QR code for easier mobile joining.
- Interactive Catan board: build roads, build settlements, upgrade to cities, move the robber, and track board state in real time.
- Turn/event system: dice, building, trading, robber, development card, and end-turn events are coordinated by the server.
- Trading support: bank trades, port trades, and player-to-player exchange offers.
- Player panels: resources, development cards, building bank, bank state, scoreboard, and game log.
- Development cards: knight, road building, year of plenty, monopoly, and victory point handling.
- Game completion screen: final player statistics and controlled server shutdown flow.
- Reliability mechanics: server-authoritative state, ordered public events, version-based sync checks, and sequential command processing to reduce race conditions.

## Tech Stack

| Layer | Technology |
| --- | --- |
| Backend | Java 21, Spring Boot 4, Gradle |
| Realtime communication | Spring WebSocket, STOMP, SockJS |
| Frontend | React 19, TypeScript, Vite |
| Styling | CSS modules/files per feature area |
| Testing | JUnit Platform, Spring Boot Test |
| Packaging | Spring Boot executable jar, Launch4j Windows exe, jpackage Linux app image |
| Containers | Docker, Docker Compose |

## Architecture

The application uses a centralized client-server architecture.

- The Spring Boot server owns the game state and validates all player actions.
- React clients connect through `/ws` and send commands to `/app/...` STOMP destinations.
- The server broadcasts shared updates through `/topic/...` destinations and private updates through `/user/queue/...`.
- Game actions and timed events are processed through the backend game/event model so state changes happen in a consistent order.
- Clients keep themselves synchronized with the authoritative server state through game sync messages and ordered event handling.

High-level backend areas:

```text
src/main/java/com/catanteam/catan
|-- configuration      WebSocket and SPA routing configuration
|-- controller         Lobby, board, game, home, and finish controllers
|-- model             Board, lobby, game, turn, achievement, and message models
`-- service           Game, board, lobby, logging, network, and shutdown services
```

High-level frontend areas:

```text
frontend/src
|-- board              Board rendering and interaction layers
|-- lobby              Lobby UI and lobby socket handling
|-- control_pannel     Turn controls and game socket orchestration
|-- resource-panel     Player resource display
|-- dev-panel          Development card UI and actions
|-- exchange-panel     Bank, port, and player exchange flows
|-- scoreboard-panel   Player score/stat display
|-- logger-panel       Game log display
|-- bank-panel         Shared resource bank display
`-- game_finished      Finish page and final statistics
```

## Requirements

- Java 21
- Node.js 20 or newer
- npm
- Docker and Docker Compose, optional

The Gradle build runs the frontend install/build automatically before packaging backend resources.

## Running Locally

### Full Application With Gradle

From the repository root:

```bash
./gradlew bootRun
```

Open:

```text
http://localhost:8080/lobby
```

Other players on the same LAN can join through the host/IP address shown in the lobby or game connection popover.

### Frontend Development Server

Run the backend:

```bash
./gradlew bootRun
```

In another terminal, run the Vite dev server:

```bash
cd frontend
npm ci
npm run dev -- --host
```

Open the Vite URL, usually:

```text
http://localhost:5173
```

## Build

Create the Spring Boot jar:

```bash
./gradlew bootJar
```

The generated artifact is:

```text
build/libs/catan.jar
```

Run it with:

```bash
java -jar build/libs/catan.jar
```

Build the frontend only:

```bash
cd frontend
npm ci
npm run build
```

## Packaging

Windows executable packaging is configured through Launch4j:

```bash
./gradlew createExe
```

Linux app-image packaging is configured through `jpackage`:

```bash
./gradlew packageLinux
```

## Tests

Run backend tests:

```bash
./gradlew test
```

Run frontend linting:

```bash
cd frontend
npm run lint
```

The backend test suite covers core game behavior such as resource banks, building logic, dice actions, development cards, lobby behavior, game state, longest road, largest army, exchange-related flows, and game logging.

## Main Routes

| Route | Purpose |
| --- | --- |
| `/` | Redirects to the active application stage |
| `/lobby` | Lobby page |
| `/game` | Main game page |
| `/board` | Board-only route |

## Network Play

1. Make sure all players are connected to the same local network. A phone hotspot also works.
2. Start the server on the host machine with `./gradlew bootRun` or `java -jar build/libs/catan.jar`.
3. Open `http://localhost:8080/lobby` on the host.
4. Share the displayed LAN address or QR code with the other players.
5. Players join, mark themselves ready, and start the game from the lobby.

If other devices cannot connect, check that the host firewall allows inbound traffic on port `8080`.
