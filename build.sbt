ThisBuild / scalaVersion := "2.13.18"
ThisBuild / organization := "io.github.ipetkovic"
ThisBuild / licenses := Seq("MIT" -> url("https://opensource.org/licenses/MIT"))

// === LIBRARY VERSIONS ===
val PostgresV = "42.7.10"
val PlayJsonV = "3.0.4"
val SlickV = "3.6.1"
val WeaverV = "0.12.0"
val H2V = "2.3.232"

lazy val publishSettings = Seq(
  publishMavenStyle := true,
  publishTo := Some("GitHub Packages" at "https://maven.pkg.github.com/ipetkovic/pgmq4s2"),
  credentials ++= sys.env.get("GITHUB_TOKEN").map { token =>
    Credentials(
      "GitHub Package Registry",
      "maven.pkg.github.com",
      sys.env.getOrElse("GITHUB_ACTOR", "x-access-token"),
      token
    )
  }.toSeq
)

lazy val core = (project in file("core"))
  .settings(publishSettings)
  .settings(
    name := "pgmq4s2-core",
    libraryDependencies ++= Seq(
      "org.typelevel" %% "weaver-cats" % WeaverV % Test,
      "org.scala-lang" % "scala-reflect" % scalaVersion.value % Provided
    )
  )

lazy val slick = (project in file("module/database/slick"))
  .dependsOn(core)
  .settings(publishSettings)
  .settings(
    name := "pgmq4s2-slick",
    libraryDependencies += "com.typesafe.slick" %% "slick" % SlickV
  )

lazy val playJson = (project in file("module/json/play-json"))
  .dependsOn(core % "compile->compile;test->test")
  .settings(publishSettings)
  .settings(
    name := "pgmq4s2-play-json",
    libraryDependencies ++= Seq(
      "org.playframework" %% "play-json" % PlayJsonV,
      "org.typelevel" %% "weaver-cats" % WeaverV % Test
    )
  )

lazy val examples = (project in file("examples"))
  .dependsOn(core, slick, playJson)
  .settings(
    name := "pgmq4s2-examples",
    publish / skip := true,
    libraryDependencies ++= Seq(
      "org.postgresql" % "postgresql" % PostgresV
    )
  )

// `integration` is deliberately excluded from `root` aggregator: tests require Postgres.
lazy val integration = (project in file("it"))
  .dependsOn(core, slick, playJson)
  .settings(
    name := "pgmq4s2-it",
    publish / skip := true,
    Test / parallelExecution := false,
    libraryDependencies ++= Seq(
      "com.typesafe.slick" %% "slick-hikaricp" % SlickV % Test,
      "org.postgresql" % "postgresql" % PostgresV % Test,
      "org.typelevel" %% "weaver-cats" % WeaverV % Test
    )
  )

lazy val root = (project in file("."))
  .aggregate(core, slick, playJson, examples)
  .settings(
    name := "pgmq4s2",
    publish / skip := true
  )
