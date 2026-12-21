# GearSmith v0.40.0-beta.1 — public beta release gate

## 1. Local verification (owner)
- [ ] Apply the update to the working v0.36.0-beta.1 project.
- [ ] Run the existing Gradle wrapper with Java 11: .\gradlew.bat clean build
- [ ] Run the standalone GearSmithCatalogValidationTest main (optional).
- [ ] Launch the development client with GearSmithPluginTest or .\gradlew.bat run if configured.
- [ ] Follow RuneLite's Jagex account development login guidance if needed.
- [ ] Confirm new version and existing custom sidebar icon.
- [ ] Run LIVE-TEST-CHECKLIST.md. Record actual outcomes; no assumed passes.
- [ ] Run Test-GearSmithRelease.ps1 from the repository root after a clean build.
      It is a read-only heuristic, not a replacement for the official checks.

## 2. Repository preparation (review before editing)
- [ ] Confirm the public GitHub repository and owner-chosen author name.
- [ ] Ensure LICENSE exists and retains a permissive license (RuneLite recommends BSD-2-Clause).
      Preserve existing copyright and attribution; do not change licensing blindly.
- [ ] In runelite-plugin.properties verify:
      displayName=GearSmith
      author=<existing public author name>
      description=Account-aware equipment upgrade recommendations within a GP budget.
      tags=gear,equipment,upgrades,budget,ironman
      plugins=com.gearsmith.GearSmithPlugin
      version=0.40.0-beta.1
      build=standard (only if existing Gradle project needs no custom dependency/build steps)
- [ ] Verify build.gradle uses GearSmithPluginTest, Java 11 and latest.release.
- [ ] Verify settings.gradle project name, Java package and config group are GearSmith.
- [ ] Keep the 48x48 root icon and resource icon; keep README.md.
- [ ] Ensure both icons and equipment.csv are in Git, and the compiled JAR contains resources.
- [ ] Review ignored and tracked paths: no local config, IDE state, build output or secrets.
      Gradle wrapper JAR is expected. Do not publish credentials or account screenshots.
- [ ] Review entire Git history for committed credentials and private data.
- [ ] Remove unused Example* template artifacts or unused config class only after checking references.
- [ ] Check source for restricted API usage, including code not present in this update bundle.
- [ ] Commit reviewed source, then push the exact tested revision. Do not use force push.
- [ ] Verify the public repository shows the tested commit.

## 3. Submission (only when owner authorizes)
- [ ] Fork https://github.com/runelite/plugin-hub and create a branch.
- [ ] Confirm the manifest name gearsmith is available.
- [ ] Create just plugins/gearsmith in the fork, with:
      repository=<actual public HTTPS clone URL>
      commit=<actual full 40-character tested commit SHA>
- [ ] Commit the manifest and open one PR against runelite/plugin-hub.
- [ ] Use the provided PR-DRAFT.md as a starting point, not as a claim of test results.
      Include accurate AI-assistance attribution in accordance with template guidance.
- [ ] Check official CI and review feedback and resolve it in the same PR.
- [ ] Wait for explicit approval/merge. Passing tests does not imply approval.

References reviewed:
https://github.com/runelite/plugin-hub/blob/master/README.md
https://github.com/runelite/example-plugin/blob/master/AGENTS.md
https://github.com/runelite/runelite/wiki/Plugin-Hub-Review
https://github.com/runelite/runelite/wiki/Rejected-or-Rolled-Back-Features
https://github.com/runelite/runelite/wiki/Using-Jagex-Accounts

Status: candidate only. The actual Windows repository, license, metadata, Gradle
dependencies and live RuneLite behavior have not been inspected or executed here.
No submission has been made.
