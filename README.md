# pgmq4s2

Scala 2.13 client for [pgmq](https://github.com/pgmq/pgmq) (Postgres Message Queue). JVM only.

> Derived from [pgmq4s](https://github.com/matejcerny/pgmq4s) by Matej Cerny (MIT). This is a Scala 2.13 fork with a narrower scope.

Requires **PGMQ v1.11.0+** (topic-based routing). Core messaging works with v1.10.0.

## Scope

- **Database**: Slick
- **JSON codec**: Play JSON

## Architecture

pgmq4s2 provides two main traits:

- **`PgmqClient[F]`** — message operations (send, read, pop, archive, delete)
- **`PgmqAdmin[F]`** — queue management and observability (create, drop, list, metrics)

The Slick backend provides both: `SlickPgmqClient` and `SlickPgmqAdmin`.

## Getting Started

pgmq4s2 is not published to Maven Central. To use it, publish locally:

```sh
sbt publishLocal
```

Then add to your `build.sbt`:

```scala
libraryDependencies ++= Seq(
  "io.github.ipetkovic" %% "pgmq4s2-slick" % "0.1.0",
  "io.github.ipetkovic" %% "pgmq4s2-play-json" % "0.1.0"
)
```

See `examples/` for working samples (`SlickPgmqClientApp`, `OrderService`).

## Local Development

Start the Postgres + PGMQ container:

```sh
docker compose up -d
```

Run tests:

```sh
sbt test               # unit tests (core, slick, play-json)
sbt integration/test   # integration tests (requires Postgres from docker compose)
```

Stop Postgres when done:

```sh
docker compose down
```

## License

MIT. See [LICENSE](LICENSE). Original work is copyright (c) 2026 Matej Cerny; modifications and additions in this fork are copyright (c) 2026 Ivo Petkovic.
