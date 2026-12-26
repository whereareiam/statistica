# AGENTS.md

Statistica sends a plugin's usage statistics to bStats, FastStats or both, and reports its errors to
FastStats. Plugins declare their metrics once; each service gets its own form of them.

## Modules

- `statistica-api`: what plugins use. Metrics, counters, the election contract, error policies and
  reports. Public API: every change is compatibility-sensitive and needs complete Javadocs.
- `statistica-common`: the lifecycle, the shared builder, cached elections, error filtering and
  redaction. Each platform tells a plugin's code from others' through `PluginCode`: by class loader, or by
  Java module on NeoForge, whose mods share one.
- `statistica-integration/*`: one module per service, turning metrics into its form.
- `statistica-adapter/*`: elections through a technology, a database or Redis.
- `statistica-platform/*`: one module per platform; it names the services that support it in
  `platform { services(...) }`, and each is an optional Gradle feature (`bstats`, `faststats`) that brings its
  integration and library. `platform-neoforge` compiles against the oldest Minecraft it supports, builds one jar
  for all versions, and describes the server to FastStats' core itself, because FastStats' own NeoForge library
  is a mod with client screens and a jar per Minecraft version.

Keep a service's or platform's library out of every module but its own. A platform module reaches a
service's library through a separate class only, so a plugin without that library never loads it.

## Build and test

- `./gradlew test build` builds everything and runs the fast tests.
- `-PintegrationTests=true` also runs the tests that start containers; they need Docker.
- `VERSION=<version> ./gradlew publishToMavenLocal` lets a plugin build against a local version.

## Pull requests and releases

Build each change in its own `feature/...` branch and merge it into `dev` through a pull request.
Publishing a release draft tags `dev`, publishes the Maven artifacts and attaches the jars. A manual
run of `Development build` publishes a development build of the next release
(`1.0.1-dev.17+a92e014`: the release the draft resolves to, the commits since the last release, and
the commit), resolved by devops' `release/version/resolve`: to Maven, and as a GitHub pre-release of
that name with the jars and the changes since the previous pre-release (the release categories of
`.github/release-drafter.yml` under a development heading; the steps are devops'
`release/notes/compose`, `release/prerelease/create` and `release/files/attach`, the last one shared
with the release). The workflow token makes it, so it starts no release workflow and the release
draft keeps counting from the last release.

### Release notes

A merged pull request lands in the release draft as `* <title> ([#<number>](<url>))`, under the
category of its label. Readers are plugin developers.

- Titles use `Area: Description`, with a past-tense description of what changed for a plugin:
  `Introduced`, `Changed`, `Fixed`, `Removed`.
- Areas: `Metrics`, `Errors`, `Elections`, `bStats`, `FastStats`, `Velocity`, `BungeeCord`,
  `Bukkit`, `NeoForge`. Add an area only for a new service, platform or adapter, and add it to this list in
  the same pull request.

| Label | Use for |
| --- | --- |
| `feature` | something new for plugins |
| `change` | changed behavior or API |
| `bug` | a fix for a bug that shipped in a release |
| `dependencies` | a library update |
| `skip-changelog` | refactors, build, CI, tests and documentation, and fixes of bugs that never shipped |

Add `major` next to the category when plugins must change their code on upgrade.

Text written by hand, the subtitle, the summary and upgrade notes, lives in `.github/release-notes.md`;
it replaces the draft's placeholders while its `version` matches the drafted version. The release
workflow stops while a placeholder is left.
