# Build and release notes

This document keeps installer, Gradle plugin and release commands out of the root README.

## Common commands

Fresh clone setup and full local validation:

```bash
./gradlew prepareWorkspace
```

Normal distribution build:

```bash
./gradlew dist
```

Optional single-JAR experiment:

```bash
./gradlew allJar
```

Stage release files for every supported Minecraft adapter:

```bash
./gradlew publishLayout
```

Build only the local Maven repository for mod developers:

```bash
./gradlew publishMavenLayout
```

`publishMavenLayout` updates `.publishing/maven` in place. It overwrites files for the same coordinates but keeps older published versions in the local Maven tree.

Build/test the Gradle plugin:

```bash
./gradlew :repos:NowsGradlePlugin:build
```

Build the user-facing installer:

```bash
./gradlew :repos:NowsInstaller:assemble
```

Build all offline installers without staging the full release layout:

```bash
./gradlew :repos:NowsInstaller:allOfflineJars
```

Build distribution artifacts inside Docker. This uses one Gradle worker by default and stores Gradle and Minecraft caches in Docker volumes:

```bash
docker compose run --rm nows-build
```

Build the signed upload layout inside Docker. This service mounts `${HOME}/.gnupg` so `publishMavenLayout` can use the normal GPG signing key:

```bash
docker compose run --rm nows-release
```

Open a container shell with the same toolchain and caches:

```bash
docker compose run --rm nows-shell
```

Run NowsWeb through Vite when the optional private checkout exists at `repos/NowsWeb`:

```bash
git submodule update --init repos/NowsWeb
docker compose up nows-web
```

## Version management

Update the coordinated project version:

```bash
./gradlew setNowsVersion -Pnew_nows_version=12.0.0
```

Inspect the coordinated version state:

```bash
./gradlew versionReport
```

`gradle.properties` is the source of truth for the Loader-owned modules. `setNowsVersion` changes only the Loader version. Projects under `repos/` keep their own project versions, compatibility pins and release lifecycle. The Gradle plugin, Remapper, Installer, API mod and MCreator generator are not published as Loader Maven artifacts by this repository.

## Installer

`repos/NowsInstaller` is internet-first. It downloads a release manifest from:

```text
https://files.nows.space/releases/nows/<nows-version>/<minecraft-version>/install.properties
```

The installer writes Nows modules and libraries into the normal `.minecraft/libraries` tree, then generates an inherited Official Launcher version with `space.nows.loader.runtime.NowsLauncher` as the main class.

Existing launcher profiles are preserved and `launcher_profiles.json` is backed up before modification.

Default Minecraft directories:

- Windows: `%APPDATA%\.minecraft`
- Linux: `~/.minecraft`
- macOS: `~/Library/Application Support/minecraft`

The normal installed profile id is:

```text
nows-<nows-version>-<minecraft-version>
```

The installer does not set `gameDir` by default. The normal mod folder is therefore:

```text
.minecraft/mods
```

Nows also scans this optional profile overlay:

```text
.minecraft/nows/profiles/nows-<nows-version>-<minecraft-version>/mods
```

For launcher-managed instances, pass `--launcher <modrinth|curseforge|prism|multimc|generic>` and `--instanceDir <path>`. Official installs update `launcher_profiles.json`. Prism and MultiMC installs write instance pack metadata (`mmc-pack.json` plus `patches/space.nows.json`) so the launcher can run Nows directly. Modrinth, CurseForge and generic instance installs write mods into the selected instance game folder and write `nows/launcher-profile.properties` with the generated Nows version id; native app launch support still depends on that launcher accepting custom Minecraft version ids.

The generated launcher metadata keeps `space.nows.modded.minecraft:adapter-*` adapters out of launcher-owned libraries and passes `-Dnows.minecraftAdapterPath=<adapter.jar>` instead. That adapter must be loaded by Nows' game classloader, not by the launcher classpath, because it imports `net.minecraft.*` classes directly.

## Loader release manifests

`publishLayout` stages release folders for every supported `mc/<minecraft-version>` adapter:

```text
.publishing/releases/nows/<nows-version>/<minecraft-version>/
```

Each staged Minecraft version contains Loader and runtime libraries, a processed `install.properties`, and `SHA256SUMS`. Minecraft client JARs are not staged or uploaded by Nows; the separately released installer prepares the local profile client from the user's vanilla install or Mojang's official services.

The Loader release layout intentionally does not stage an Installer JAR or offline installer JAR. `repos/NowsInstaller` is maintained and released independently; its release must target the Loader version in `nows.version` and understand the coordinates in the generated manifest. This avoids rebuilding and versioning an unchanged Installer whenever Loader code changes.

## KDL4J resolution rule

`com.github.kdl-org:kdl4j:v1.0.1` is resolved from JitPack first. GitHub Packages remains configured after JitPack for release environments that still need legacy fallback access. Installer builds resolve the original JAR once and store it inside installer JARs under:

```text
META-INF/nows/embedded-libs/kdl4j-v1.0.1.jar
```

At install time, the installer copies that untouched JAR to:

```text
.minecraft/libraries/com/github/kdl-org/kdl4j/v1.0.1/kdl4j-v1.0.1.jar
```

Players do not need `GITHUB_TOKEN` to install or run Nows.

Build credentials:

```properties
gpr.user=YOUR_GITHUB_USER
gpr.token=TOKEN_WITH_READ_PACKAGES
```

`gpr.key` is still accepted as a compatibility alias.

## Developer Maven layout

Generated release files are written under:

```text
.publishing/releases/nows/<nows-version>/<minecraft-version>/
```

Developer-facing Maven artifacts are written under:

```text
.publishing/maven/
```

The B2 origin is the bucket `nows-space-files`. Maven objects are stored under `maven/space/...`, so the exact Maven upload destination is `b2:nows-space-files/maven` (not `.../maven/maven`). Gcore serves the public repository at `https://files.nows.space/maven`; public clients never use the B2 bucket URL.

For a local credential and destination dry-run, keep a `.env` file in the repository root with these keys:

```dotenv
keyID=YOUR_B2_APPLICATION_KEY_ID
keyName=YOUR_B2_KEY_NAME
applicationKey=YOUR_B2_APPLICATION_KEY
```

Run the staging build first, then simulate both Maven and release copies:

```bash
./gradlew publishLayout
./scripts/b2-dry-run.sh
```

The script reads only those three fields without sourcing `.env` as shell code, uses `keyID` and `applicationKey` for rclone's native B2 backend, and displays `keyName` only as a label. It runs `rclone copy --dry-run`; it does not upload, overwrite, or delete objects. Dry-run confirms authentication, bucket/path listing and the planned transfer set, but cannot prove that the key has write capability. The B2 key must be scoped to `nows-space-files` and allow access to both `maven/` and `releases/nows/` (or be bucket-scoped without a prefix restriction).

The GitHub Actions `workflow_dispatch` input `dry_run` defaults to `true`. Turn it off only when you intend to publish. Tag pushes perform a real upload. The workflow uses `B2_APPLICATION_KEY_ID` and `B2_APPLICATION_KEY` Actions secrets; never commit `.env` or paste its values into chat.

After uploading `.publishing/maven/` to `https://files.nows.space/maven/`, external mod projects can resolve Loader libraries with:

```kotlin
repositories {
    maven("https://files.nows.space/maven")
    mavenCentral()
}
```

This Loader repository does not publish the `space.nows.gradle` plugin marker. Configure `pluginManagement.repositories` for the independently released NowsGradlePlugin repository when that project publishes its plugin marker.

Maven publishing always uses local GPG signing, even for `.publishing/maven/`. Make sure `gpg` has a usable signing key before running `publishMavenLayout`. The local Maven tree is updated in place; it does not delete older versions.

### Public coordinates

`gradle/nows-maven.properties` is the single source of truth for Loader-owned public Maven coordinates. It defines:

| Module | Coordinate (version omitted) |
|---|---|
| Core | `space.nows.modded:core` |
| Minecraft support | `space.nows.modded:minecraft` |
| Runtime | `space.nows.modded:runtime` |
| Minecraft 26.2 | `space.nows.modded.minecraft:adapter-26.2` |
| KDL | `space.nows.modded.integration:kdl` |
| GEB | `space.nows.modded.integration:geb` |
| Logging | `space.nows.modded.integration:logging` |
| Network | `space.nows.modded.integration:network` |
| Mixin | `space.nows.modded.integration:mixin` |

Example manual dependency:

```kotlin
dependencies {
    compileOnly("space.nows.modded:core:12.0.0")
    compileOnly("space.nows.modded.minecraft:adapter-26.2:12.0.0")
    compileOnly("space.nows.modded.integration:mixin:12.0.0")
}
```

Only modules owned by this repository are included. Gradle Plugin, Remapper, Installer, NowsApiMod and MCreator Generator keep independent versions and must be released from their own repositories. The Gradle plugin's dependency wiring must be updated in its repository before it can resolve these new coordinates; this Loader release does not publish a replacement Gradle plugin.

## Gradle plugin

Plugin id remains `space.nows.gradle`, but the plugin version is independent from Loader version. Use the version published by the NowsGradlePlugin repository rather than assuming it matches `12.0.0`:

```kotlin
plugins {
    id("space.nows.gradle") version "<gradle-plugin-version>"
}

nows {
    minecraftVersion.set("26.2")
    nowsVersion.set("12.0.0")
}
```

The plugin owns Minecraft development setup rather than Loader core. `nowsPrepareMinecraft` downloads the official client artifact and official `client_mappings` metadata. For modern unobfuscated Minecraft it detects Mojang-named classes and skips remapping. For older obfuscated versions it uses the independently versioned NowsRemapper project to read Mojang's ProGuard mapping file and remap obfuscated names to official Mojang names locally.

The plugin repository is responsible for keeping its compile-time coordinates aligned with the Loader Maven catalog. The current plugin source still resolves the old `space.nows:*` Loader coordinates when used outside this composite build; update that separate project before using it against Loader 12.0.0. Its release is deliberately not part of this repository's Loader release workflow.

The Installer also needs an independent compatibility update before consuming these manifests: its current adapter classifier recognizes `space.nows:nows-mc-*`. Update it to recognize `space.nows.modded.minecraft:adapter-*`; otherwise an adapter could be placed on the launcher library classpath instead of being passed to the Nows game classloader. Do not publish a new Loader manifest for general users until the independently released Installer understands this coordinate format.

## GitHub Actions release

`.github/workflows/release.yml` builds the signed Maven repository and per-Minecraft release manifests, then uploads them to the Backblaze B2 bucket `nows-space-files` using rclone's native `b2` backend. It runs for a `v<version>` tag or through `workflow_dispatch`; the selected version must exactly match `nows_version` in `gradle.properties`.

The upload destinations are fixed to the existing storage layout:

```text
Buckets/
└── nows-space-files/
    ├── maven/
    │   └── space/
    │       └── nows/...
    └── releases/
        └── nows/
            └── <version>/...
```

The Maven repository root is `nows-space-files/maven/`; `.publishing/maven/space/...` is copied directly into that prefix, producing `nows-space-files/maven/space/...`. The public Maven URL remains `https://files.nows.space/maven`, served through the existing Gcore domain/CDN configuration. The bucket name is an origin/storage detail and must not be added to public Maven coordinates or repository URLs.

Release manifests and release libraries are copied to `nows-space-files/releases/nows/<version>/`. Their public download URLs continue to use `https://files.nows.space/releases/nows/<version>/...`.

Configure this repository variable:

- `GPG_KEY_ID`

Configure these repository secrets:

- `B2_APPLICATION_KEY_ID` and `B2_APPLICATION_KEY` (a Backblaze B2 Application Key restricted to bucket `nows-space-files` and, where possible, the prefixes `maven/` and `releases/nows/`)
- `GPG_PRIVATE_KEY` (armored private signing key)
- `GPG_PASSPHRASE` (only when the signing key is protected)

Create a dedicated Backblaze Application Key restricted to the `nows-space-files` bucket and the required file-name prefixes. Grant Read and Write access so rclone can list existing objects, compare checksums, and upload files. Do not use the account master key. Rclone is configured through `RCLONE_CONFIG_B2_TYPE=b2`, `RCLONE_CONFIG_B2_ACCOUNT` and `RCLONE_CONFIG_B2_KEY`; no S3-compatible endpoint is configured.

The workflow uses `rclone copy`, not `sync`, so it does not prune unrelated or older bucket objects. Clearing the existing Nows Loader objects from B2 remains a separate manual operation. Gcore only fronts the origin for public downloads; the workflow uploads directly to B2 and does not change Gcore configuration.

The release workflow stages and uploads Loader Maven artifacts and install manifests only. Installer, Gradle Plugin and Remapper binaries are not uploaded by this workflow and retain independent release cycles.

## Runtime verification

A passing build does not show that the loader starts or that an outside mod can use the API. One script checks that on every `mc/<version>` adapter:

```powershell
pwsh scripts/verify.ps1 -JdkRoots G:\Java
```

For each adapter it runs `build check`, inspects the produced jars (policy and mixin configs, service files, doubled or unremapped classes), builds the consumer mod in `fixtures/consumer` through the Gradle plugin, starts the real client with that mod and waits for the main menu and the fixture's summary line. With `-SkipGradle` it first lets Gradle rebuild any jar that is out of date and fails if one had to be rebuilt. It then scans the full logs for failure patterns, compares the API results between adapters and, with `-BaselineFile`, the startup time against an earlier run. It exits non-zero on any failure, a missing summary line, a hang, a failure-pattern hit or a stale jar.

Requirements: PowerShell 7, a Java 25 JDK for Gradle (`-GradleJdk` or `JAVA_HOME`), the JDKs Minecraft needs for each adapter under `-JdkRoots` (17, 21 and 25 cover the supported versions), network access for Mojang's launcher metadata, libraries and assets (cached in `.nows/smoke`), and a display. Launching is implemented for Windows x64. No GPG key is needed.

Client launches use the dummy token `--accessToken 0`, so Mojang's online services log a fixed set of authentication and Realms errors. The script allows exactly those log entries, matched by their full message, and nothing else.

- Startup time: with `-StartupRuns` (default 5) each adapter is started that many times without the consumer mod and the median time to the main menu is compared with the median in `-BaselineFile`. A median more than 15 percent slower fails. Record a baseline on another checkout with `-NoMod -WriteBaselineFile baseline.json`.
- Public API: `-ApiBaseRef <ref>` builds that ref in a temporary worktree and compares the public signatures of every module jar. A removed or changed signature fails unless `scripts/api-changes.txt` lists it as `<jar prefix>: <signature>`. Additions are printed.
- JVM crashes: every launch writes a JVM crash file to `.nows/verify/hs_err_<version>_<pid>.log`. If a launch dies with an access violation (exit code `0xC0000005`) before the main menu, it is repeated once and the retry is printed in the output and in the summary. A second crash fails. The 1.18.2 adapter has shown this about once in 100 launches. A 1.16.4 launch once ended with a normal Minecraft shutdown after 175 seconds and did not recur in a 332 second hold, so it has no special handling.

The script does not start a dedicated server and does not load a world. Dedicated server loading does not work yet, see [Metadata](development/metadata.md). Minecraft has no way to join a world from the command line before 1.20.1, and the later versions need a prepared save, so the player API, server and level ticks, and block entity and menu registration are reported as not exercised.
