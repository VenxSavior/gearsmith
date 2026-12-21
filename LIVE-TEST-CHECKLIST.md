# GearSmith — owner live test record
Record pass/fail/not tested for each case. Do not mark cases tested by assumption.
Use development client manually; never automate game input.

| ID | Scenario | Expected | Result |
|---|---|---|---|
| 01 | Build and launch | Version v0.40.0-beta.1, custom icon, three tabs | |
| 02 | Log out with cards displayed | Previous gear and player information cleared promptly | |
| 03 | Log in and hop worlds | Fresh account/world gear, no old recommendations | |
| 04 | Disable/re-enable while analysis is queued | Only new instance can update UI | |
| 05 | Switch accounts | New profile/ownership, no other player data | |
| 06 | Set 0 GP with empty inventory | Only verified free or owned options | |
| 07 | Set finite GP | Sum of selected upgrades stays within budget | |
| 08 | Blank GP | Unlimited planned budget | |
| 09 | Invalid input | Existing valid settings remain applied | |
| 10 | Restart | Budget/style/set preference restored | |
| 11 | Reset | Unlimited budget, Slash, preserve sets | |
| 12 | Open/close bank | Open bank contributes; closed bank not assumed | |
| 13 | F2P | Members-only candidates not immediate upgrades | |
| 14 | Ironman | Unowned items appear as goals, not GE purchases | |
| 15 | Quest completed / diary claimed / real level gained | Tracked progression updates, without needing gear change | |
| 16 | Two-handed melee | No incompatible shield recommended | |
| 17 | Bows and crossbows | Only compatible ammunition and offhand | |
| 18 | Special gear and charged effects | Readiness notes, no invented DPS | |
| 19 | Recognized worn set | Protection works; override respected | |
| 20 | Missing item data | Clear status; no fabricated price/bonuses | |
| 21 | Usable degraded/ornamented variant | No duplicate purchase of verified equivalent | |
| 22 | Fire cape / diary reward unowned | Correct unlock or goal distinctions | |
| 23 | Price check | Values agree with RuneLite cached price; documented shop exceptions | |
| 24 | Play normally with panel open/closed | No noticeable lag or repeating error logs | |

Known boundaries: curated catalog, conservative unlocks, no DPS, no accounts
other than current player, no GE trading automation, no separate network service.
Prices follow RuneLite settings and cache and may not match actual GE fills.
Test on F2P, members, Ironman and accounts with varying progression where possible.
If unavailable, mark not tested. Do not create or seek access to other players'
accounts to cover missing cases.

For failures: note version, relevant item IDs, combat style, budget, steps,
expected vs actual. Redact account identifiers, private chat and credentials.
