# Nows Loader release layout

The Loader release is versioned independently from tooling projects under `repos/`. Its public Maven coordinates are defined in `gradle/nows-maven.properties`.

Build the signed Maven tree and per-Minecraft install manifests with:

```bash
./gradlew publishLayout
```

Generated files:

```text
.publishing/maven/
.publishing/releases/nows/<nows-version>/<minecraft-version>/
├── install.properties
├── SHA256SUMS
└── libraries/
    └── <Maven repository layout>
```

The release manifest uses the `space.nows.modded` coordinate families and contains SHA-256 hashes and download URLs for the staged Loader/runtime artifacts and required runtime libraries. Minecraft client JARs are not redistributed; the Installer prepares them from the user's local vanilla installation or Mojang's official services.

This repository no longer stages Installer, Gradle Plugin or Remapper binaries as part of the Loader release. Those projects are released independently. `repos/NowsInstaller` is still used as the source of the install-manifest template and third-party runtime library list, so it must be present when generating the release layout.

## Automated upload

`.github/workflows/release.yml` publishes on a `v<version>` tag or manual workflow dispatch. It copies `.publishing/maven/` directly to `b2:nows-space-files/maven/`, producing the Maven group path `b2:nows-space-files/maven/space/...`. It copies `.publishing/releases/nows/<version>/` to `b2:nows-space-files/releases/nows/<version>/`. Manual workflow dispatch defaults to `dry_run=true`; turn it off explicitly to publish. Tag pushes publish normally.

For local checks, use `scripts/b2-dry-run.sh` with a repository-root `.env` containing `keyID`, `keyName` and `applicationKey`. The script reads the values without executing the file and runs both rclone copies in dry-run mode. It does not prove write permission.

Gcore fronts the B2 origin for public downloads. The public Maven URL remains `https://files.nows.space/maven`; do not include the B2 bucket name in repository URLs. The workflow uses `rclone copy` and never removes remote files. Clearing existing Nows Loader objects from B2 is a separate manual action.
