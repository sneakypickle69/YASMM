# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

YASMM (Yet Another Server Manager for Minecraft) is a Spring Boot 4 + Vaadin 25 Flow app (Java 25, UI in pure Java) that creates and controls Minecraft servers as Docker containers based on the `itzg/minecraft-server` image.

## Commands

```bash
./mvnw spring-boot:run                      # run on http://localhost:8080 (override with PORT=8081)
./mvnw compile                              # quick compile check
./mvnw test                                 # all tests
./mvnw test -Dtest=ClassName#methodName     # single test
./mvnw package                              # production build, then: java -jar target/*.jar
```

There is no linter. `src/test` only holds the shared browserless Vaadin context (`BrowserlessContextConfiguration`); there are no actual tests yet.

A running Docker daemon is needed for anything that touches servers. The app and any Spring test context open the real user database and sync it against Docker (see below), so point them at a scratch location when experimenting:

```bash
XDG_CONFIG_HOME=/tmp/yasmm-config XDG_DATA_HOME=/tmp/yasmm-data PORT=8099 ./mvnw spring-boot:run
```

## Architecture

**State lives in three places** that have to stay consistent: the H2 database (`Server` entity), Docker (containers), and the file system (one data folder per server, mounted as `/data`).

- `YasmmConfig` defines the `DataSource`: a file database `config.mv.db` in `/config` if that directory exists, otherwise the per-OS user config folder. `AUTO_SERVER=TRUE` lets other tools open it while the app runs. Server data defaults to the per-OS user data folder (`PathUtils`), always in a subfolder named after the server.
- The schema is managed by `ddl-auto=update`, which only adds things. New columns must be nullable because existing rows have no value, and `ServerStatus` is stored as a native H2 `ENUM`, so adding a constant needs a manual `ALTER TABLE` in existing databases.
- `Server.status` only describes creation (`CREATING`, `CREATED`, `FAILED`). Whether a server is running or starting is never stored; it is read from Docker.

**Service responsibilities** (`services/server`, `services/stats`):

- `ServerService`: database lifecycle of a server (`startCreating`, `markCreated`, `markFailed`) and recovery of entries left in `CREATING` after a restart. A `FAILED` entry is reused when the name is used again.
- `ServerControlService`: start and stop, waiting for the container health check, starts queued while a server is still being created, and server icons.
- `ServerSyncService`: at startup, on overview load, before creating a server and every 60 s, deletes database entries whose container no longer exists (never the data folder) and flags missing folders. Does nothing if Docker is unreachable.
- `ResourceStatsService`: polls system, network, storage and container state on its own threads, but only while a listener is registered. It is also the UI's refresh tick.

The dependency direction is `ServerService` → `ServerControlService` / `ServerSyncService` → `ResourceStatsService`; keep it acyclic.

**Creation flow** (`ServerCreationView.createServer`): create the data folder, save the entry as `CREATING`, write the icon, navigate to the overview, then pull the image and create the container in a `CompletableFuture`. Database updates happen outside `ui.access` so they are not lost when the tab is closed. Containers are created but not started.

`ServerSettingsMenu` collects the container's environment variables in a map (`TYPE`, `VERSION`, `MEMORY`, ...). `Server` copies only a few of them into columns, so a container cannot be fully rebuilt from the database. The image tag is chosen from the Minecraft version in `ServerCreationView.getImage`, because old versions do not work on new Java releases.

**Live UI**: `@Push` is enabled in `Application`. Overview components subscribe to `ResourceStatsService` in `onAttach`, unsubscribe in `onDetach`, and re-render through `ui.access`. `ServerList` compares `ServerState` records and replaces only changed cards; anything new that affects a card must be added to that record and its `equals`.

**Frontend**: the theme is Aura, so use the generic variants (`ButtonVariant.PRIMARY`, `NotificationVariant.ERROR`), not the `LUMO_*` ones. Component CSS lives in `src/main/resources/META-INF/resources/components` and is loaded with `@StyleSheet`. ECharts is wrapped by hand in `src/main/frontend/usage-ring.js` / `UsageRing`. `src/main/frontend/generated` and `vite.generated.ts` are generated.

## Conventions

- Code contains no comments.
- Commit messages follow `ClassOrFileName: What changed`, usually one file or topic per commit.
