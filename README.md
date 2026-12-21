# GearSmith

GearSmith is a RuneLite plugin that helps you choose the best available equipment
upgrades for the account currently logged into the client, within one total
upgrade budget. It compares equipment bonuses, not theoretical DPS.

## Features

- A curated catalog of 729 base and specialist item IDs across melee, ranged
  and magic.
- Automatic current equipment, real skill levels, relevant quest progress and
  achievement diary reward-state detection.
- One recommended change per equipment slot when it fits the shared budget.
- Compatible loadout allocation, including two-handed melee and offhand checks.
- RuneLite price estimates, tradeability and equipment-slot checks, clear unknown-price handling and per-slot comparisons.
- Saved combat style, budget and set-protection preferences in the active RuneLite configuration profile.
- Automatic periodic checks of real skill, quest and diary progression.
- Verified inventory and open-bank ownership; unobserved Ironman items are
  acquisition goals rather than GE purchases.
- Conservative matching of supported equal-stat ornamented, poisoned, trimmed,
  gilded and usable degraded Barrows variants.
- Protection for recognized gear sets and special equipment.
- Separate readiness information for charged or specialist weapons.

## Usage

1. Open the GearSmith sidebar.
2. Log in and select the combat style.
3. Enter your total GP budget (leave blank for no budget limit).
4. Press **Analyze**. Open your bank before analyzing if you want its contents
   included. GearSmith does not retain the bank snapshot after closing it.
5. Review the Upgrades, Gear and Player tabs. Reset restores the default preferences.
6. Press Analyze whenever you need a fresh price/ownership snapshot.

Recommendations are informational. GearSmith does not click, buy, equip,
move items or send character information to a separate service.

## Limitations

The catalog is curated, not comprehensive. Variant recognition is limited to
RuneLite variation groups and matching named, same-stat items; it is not a
universal item alias database. Imbues, special-effect gear, broken items and
distinct charge modes are not assumed to be interchangeable. RuneLite prices
are estimates, not execution quotes. Current charge balances, repair costs,
special attacks, target-specific damage, all passive effects and DPS are
not modeled. Different weapon speeds and incompatible magic/ranged families
are intentionally not ranked against one another.

Full Barbarian Training completion is accepted. The partial Smithing unlock
is treated as unverified unless supported by a currently worn hasta/lance.
Some diary checks conservatively require the reward to have been claimed.
Unseen activity rewards are shown as goals, not assumed available.

The live metadata checks exclude conflicts in evaluated catalog candidates, not every possible item. Requirements, current item metadata, and missing gear still need ongoing human review.

This is a development beta candidate, not an approved Plugin Hub release.

## Local development (Windows)

Use your existing Java 11 setup and Gradle wrapper:

```powershell
.\gradlew.bat clean build
```

Launch your existing GearSmithPluginTest configuration (or the template's
run task if configured). Report issues with the version, selected style,
budget, expected result and actual result. Avoid including account secrets.

## Privacy

Character progress and item containers are read locally via RuneLite APIs.
The plugin relies on RuneLite's item metadata and price services and does not
add a separate networking service, player lookup, telemetry or account storage.
Only the chosen budget, combat style and set-protection option are saved using
RuneLite configuration. These preferences may follow the active RuneLite
configuration profile; no character names, gear or quest/diary snapshots are
saved by GearSmith.

## Status

v0.40.0-beta.1 is a public beta candidate for local testing. It is not yet
listed in the Plugin Hub; review and live testing remain pending.
