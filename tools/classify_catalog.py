"""GearSmith developer-only offline triage of audit_catalog.py CSV results.

No catalog edits, game client integration, or network requests. Labels are
review suggestions, never verified canonical IDs, equip eligibility or exclusions.
Python 3.8+ standard library only.
"""
import argparse
from audit_catalog import excluded_by_policy
import collections
import csv
import json
import hashlib
import re
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
STATS = ("astab","aslash","acrush","amagic","arange","dstab","dslash",
         "dcrush","dmagic","drange","str","rstr","mdmg","prayer")
# Manually selected from December 2026 audit. These are review priorities,
# not a production catalog or validated equip requirements.
PICKS = {
    1059: ("early-game","Basic gloves: verify starter equipment and zero requirements."),
    1171: ("early-game","Basic shield; verify free-to-play progression."),
    1540: ("specialist","Anti-dragon protection; do not value as ordinary shield alone."),
    35: ("early-game","Quest reward weapon; verify requirements and reclaim route."),
    1718: ("prayer","F2P prayer equipment; explicit prayer objective needed."),
    1724: ("prayer","Prayer equipment; verify quest and acquisition."),
    542: ("prayer","Monk's robe; prayer-only objective needed."),
    544: ("prayer","Monk's robe top; prayer-only objective needed."),
    2579: ("magic","Early magic boots; verify eligibility."),
    3753: ("melee","Warrior helm; verify Fremennik quest and Defence."),
    3755: ("magic","Farseer helm; verify Fremennik quest and Defence."),
    28810: ("melee","Zombie axe; verify 65 Attack and same-speed comparisons."),
    30895: ("defence","Steel ring; defensive ranking rather than offensive BIS."),
    11133: ("specialist","Regen bracelet; healing effect not captured by raw stats."),
    11128: ("specialist","Berserker necklace; existing set protection is not purchase support."),
    22111: ("prayer","Dragonbone necklace; prayer and bone effects."),
    22986: ("prayer","Bonecrusher necklace; prayer and bone effects; component route."),
    19707: ("variant-review","Eternal glory has utility; compare with existing glory before scoring."),
    12598: ("prayer","Holy sandals; verify prayer gate and acquisition."),
    19997: ("prayer","Holy wraps; verify prayer gate and acquisition."),
    28933: ("prayer","Sunfire fanatic helm; verify 40 Defence and 60 Prayer."),
    28936: ("prayer","Sunfire fanatic cuirass; verify 40 Defence and 60 Prayer."),
    28939: ("prayer","Sunfire fanatic chausses; verify 40 Defence and 60 Prayer."),
    25434: ("specialist","Zealot set; bone-saving effect and acquisition."),
    25436: ("specialist","Zealot set; bone-saving effect and acquisition."),
    25438: ("specialist","Zealot set; bone-saving effect and acquisition."),
    25440: ("specialist","Zealot set; bone-saving effect and acquisition."),
    20220: ("prayer","Blessing ammo slot; preserve weapon/ammunition compatibility."),
    20223: ("prayer","Blessing ammo slot; preserve weapon/ammunition compatibility."),
    20226: ("prayer","Blessing ammo slot; preserve weapon/ammunition compatibility."),
    20229: ("prayer","Blessing ammo slot; preserve weapon/ammunition compatibility."),
    20232: ("prayer","Blessing ammo slot; preserve weapon/ammunition compatibility."),
    20235: ("prayer","Blessing ammo slot; preserve weapon/ammunition compatibility."),
    22254: ("ranged","Wooden ranged shield progression; verify skill gates."),
    22257: ("ranged","Wooden ranged shield progression; verify skill gates."),
    22260: ("ranged","Wooden ranged shield progression; verify skill gates."),
    22263: ("ranged","Wooden ranged shield progression; verify skill gates."),
    22266: ("ranged","Wooden ranged shield progression; verify skill gates."),
    21895: ("melee","Dragon kiteshield; verify requirements and acquisition."),
    11284: ("specialist","Dragonfire shield state; check charge/dragonfire mechanics."),
    21634: ("specialist","Ancient wyvern shield state; check charge/dragonfire mechanics."),
    28327: ("specialist","Ring of shadows; quest/reclaim and utility."),
    23971: ("specialist","Crystal armour; existing set protection, verify canonical/charge state."),
    23975: ("specialist","Crystal armour; existing set protection, verify canonical/charge state."),
    23979: ("specialist","Crystal armour; existing set protection, verify canonical/charge state."),
    11235: ("specialist","Dark bow; attack speed, two-hit and ammunition mechanics."),
    4734: ("specialist","Karil's crossbow; bolt racks, degradation, set interaction."),
    19478: ("specialist","Light ballista; javelin compatibility."),
    19481: ("specialist","Heavy ballista; javelin compatibility and quest gate."),
    27610: ("specialist","Venator bow; charged and multi-target mechanics."),
    26237: ("specialist","Zaryte bow; verify live item identity and restrictions first."),
    25865: ("already-handled","Bowfa recognized by charge readiness; not raw-stat recommendation."),
    25867: ("already-handled","Corrupted Bowfa recognized by readiness; verify ownership routes."),
    27275: ("already-handled","Shadow charged state recognized by magic readiness."),
    22325: ("specialist","Scythe charged style; existing hands and acquisition helpers."),
    24780: ("specialist","Blood fury; component, life-steal and charge treatment."),
    10588: ("specialist","Salve amulet enhancement; undead and set interactions."),
    12018: ("specialist","Salve amulet imbue; undead and set interactions."),
    28945: ("specialist","Echo boots; validate component and charge handling."),
    34401: ("new-content","Necklace of Fangs; verify live requirements and effect."),
    34407: ("new-content","Elemental amulet family; verify spell-specific effects."),
    34413: ("new-content","Elemental amulet family; verify spell-specific effects."),
    34419: ("new-content","Elemental amulet family; verify spell-specific effects."),
    34425: ("new-content","Elemental amulet family; verify spell-specific effects."),
    34428: ("new-content","Elemental amulet; verify combination and spell mechanics."),
    34762: ("new-content","Amulet of sight; verify live requirements and effect."),
    33601: ("specialist","Seeking broad arrows; verify weapon/ammo compatibility."),
    33038: ("restricted-review","Dogsword; verify official game mode and acquisition."),
    33041: ("restricted-review","Thunder khopesh; verify official game mode and acquisition."),
    33172: ("restricted-review","Same display name as catalogued max Avernic treads; verify ID/mode."),
}
READINESS = re.compile(r"^(?:toxic blowpipe|bow of faerdhinen|crystal bow|iban's staff|"
                       r"trident of the (?:seas|swamp)|uncharged (?:toxic )?trident|"
                       r"sanguinesti staff|tumeken's shadow|warped sceptre|eye of ayak)(?:$|[ (])")
PROTECTED = re.compile(r"(?:slayer helmet|^black mask(?:$|[ (])|^void (?:knight|melee|ranger|mage)|^elite void )")
RESTRICTED = re.compile(r"\b(?:deadman|last man standing|league(?:s)?|speedrun trophy|"
                        r"trailblazer(?: reloaded)?|raging echoes|demonic pacts|mangled)\b|\((?:lms|nz|beta)\)")
VARIANT = re.compile(r"\s*\((?:g|t|or|o|cr|h[1-5]|t[1-6]|[1-6])\)$|^"
                     r"(?:gilded |team[- ]\d+ cape|(?:bronze|iron|steel|adamant|rune) heraldic helm)")
STATE = re.compile(r"\s*\((?:p\+*|kp|e|ei|i|ri|c|r|charged|uncharged|empty|"
                   r"inactive|damaged|broken|used|full|\d+)\)$|\s(?:100|75|50|25|0)$")
SPECIAL_AMMO = re.compile(r"\b(?:javelin|brutal|bolt rack|blessing|tar|fire arrow|seeking)\b")
UTILITY_HINT = re.compile(r"\b(?:trophy|ham|clue hunter|camo|skilling|pickaxe|harpoon|felling axe|"
                          r"max cape|skillcape|ironman|decorative|blackjack|banner|balloons|flowers)\b")

def norm(name):
    return " ".join(name.casefold().replace("’","'").split())

def signature(row):
    return (row["slot"],norm(row["name"]),*(row[k] for k in STATS))

DECISION_STATES = {"recognized-advisory", "recognized-readiness", "conditional-variant", "quarantined", "deferred"}

def fingerprint(row):
    fields = ["id", "name", "slot", "members", "priority", "wiki_mapping", *STATS]
    values = [str(row[k]) for k in fields]
    return hashlib.sha256(json.dumps(values, ensure_ascii=False, separators=(",",":")).encode("utf-8")).hexdigest()

def load_decisions(path):
    if not path.exists():
        return {}
    data = json.loads(path.read_text(encoding="utf-8"))
    if data.get("schema") != 1 or not isinstance(data.get("decisions"), list):
        raise ValueError("Invalid review decisions schema")
    result = {}
    for d in data["decisions"]:
        if not isinstance(d["id"], int) or d["id"] <= 0 or d["id"] in result or d["status"] not in DECISION_STATES or not re.fullmatch(r"[0-9a-f]{64}", d["fingerprint"]) or not d["reason"].strip():
            raise ValueError("Invalid or duplicate review decision")
        result[d["id"]] = d
    return result

def classify(rows, decisions=None):
    decisions = decisions or {}
    counts=collections.Counter(signature(r) for r in rows)
    for r in rows:
        i=int(r["id"]); n=norm(r["name"])
        decision = decisions.get(i)
        valid_decision = decision is not None and decision["fingerprint"] == fingerprint(r)
        decision_status = decision["status"] if valid_decision else "stale-review" if decision else "unreviewed"
        if excluded_by_policy(i,n):
            category,group,reason="excluded-policy","third-age","Intentionally excluded from GearSmith equipment recommendations."
            decision_status="excluded-policy"
        elif valid_decision and decision_status != "deferred":
            category,group,reason = "recorded-review",decision_status,decision["reason"]
        elif decision and not valid_decision:
            category,group,reason="curated-review","changed-snapshot","Prior review fingerprint no longer matches; review again."
        elif i in PICKS:
            group,reason=PICKS[i]
            category="curated-review"
        elif r["priority"]!="combat-stats":
            category,group,reason="zero-stats-review","utility","Zero listed combat stats; may still have utility or special effects."
        elif RESTRICTED.search(n):
            category,group,reason="mode-review","restriction","Name suggests a restricted mode or activity; verify, do not automatically exclude."
        elif READINESS.search(n) and r["slot"]=="WEAPON":
            category,group,reason="existing-feature-review","readiness","Weapon family appears in existing readiness code; exact ID and charge support need checking."
        elif PROTECTED.search(n):
            category,group,reason="existing-feature-review","set/slayer","Existing named gear protection or reward feature; exact support requires verification."
        elif STATE.search(n):
            category,group,reason="state-review","charge/poison/imbue","Name suggests variant state; confirm mechanics, canonical ID and cost separately."
        elif counts[signature(r)]>1:
            category,group,reason="same-name-stats-review","duplicate candidate","Multiple missing IDs have same display name, slot and recorded bonuses; may represent distinct states or modes."
        elif VARIANT.search(n):
            category,group,reason="variant-review","appearance/charge","Name suggests an alternate form; verify matching baseline, requirements, stats and tradeability."
        elif SPECIAL_AMMO.search(n) or r["slot"]=="AMMO":
            category,group,reason="special-ammo-review","ammunition","Ammunition slot requires compatibility and quantity handling; may instead be a blessing or utility."
        elif UTILITY_HINT.search(n):
            category,group,reason="utility-review","utility","Name suggests utility/cosmetic/activity gear; combat stats alone do not establish relevance."
        elif r["wiki_mapping"]=="present":
            category,group,reason="mapped-combat-review","new candidate","Combat stats and a Wiki mapping record; verify equip requirements, identity, mechanics and actual tradeability."
        else:
            category,group,reason="unmapped-combat-review","new candidate","Combat stats, no Wiki mapping record; verify canonical ID, acquisition and restrictions; absence is not proof of untradeability."
        yield {"review_category":category,"review_group":group,"review_reason":reason,
               "same_recorded_signature_count":counts[signature(r)],"decision_status":decision_status,**r}

def load(path):
    with path.open(encoding="utf-8-sig",newline="") as f:
        rd=csv.DictReader(f)
        required={"id","name","slot","priority","wiki_mapping","members",*STATS}
        if not required.issubset(rd.fieldnames or ()):
            raise ValueError("Unexpected missing-equipment.csv columns")
        rows=list(rd)
    ids=[int(r["id"]) for r in rows]
    if len(ids)!=len(set(ids)): raise ValueError("Duplicate IDs in missing-equipment.csv")
    return rows

def write(path, rows, fields):
    with path.open("w",encoding="utf-8-sig",newline="") as f:
        w=csv.DictWriter(f,fieldnames=fields)
        w.writeheader()
        # Input is generated by audit_catalog.py, whose text fields are escaped.
        w.writerows(rows)

def check_snapshot(input_path, catalog, summary_path):
    if not summary_path.exists():
        return False
    summary = json.loads(summary_path.read_text(encoding="utf-8"))
    for key, path in (("catalog_sha256", catalog), ("missing_csv_sha256", input_path)):
        if key in summary and summary[key] != hashlib.sha256(path.read_bytes()).hexdigest():
            raise ValueError(f"Stale report: {key} mismatch; rerun audit_catalog.py.")
    return all(key in summary for key in ("catalog_sha256", "missing_csv_sha256"))

def check_freshness(rows, catalog):
    from audit_catalog import read_catalog
    known, issues = read_catalog(catalog)
    if issues:
        raise ValueError("Catalog contains malformed or duplicate rows; run audit_catalog.py.")
    overlap = sorted({int(r["id"]) for r in rows} & set(known))
    if overlap:
        raise ValueError(f"Stale report: {len(overlap)} missing IDs are already catalogued; rerun audit_catalog.py.")

def main():
    p=argparse.ArgumentParser(description=__doc__)
    p.add_argument("--input",type=Path,default=ROOT/"build/catalog-audit/missing-equipment.csv")
    p.add_argument("--out",type=Path,default=ROOT/"build/catalog-audit/triage")
    p.add_argument("--catalog",type=Path,default=ROOT/"src/main/resources/com/gearsmith/equipment.csv")
    p.add_argument("--decisions",type=Path,default=ROOT/"tools/catalog-review-decisions.json")
    p.add_argument("--summary",type=Path,help="audit summary; defaults to summary.json beside input")
    a=p.parse_args()
    src=load(a.input)
    try:
        check_freshness(src, a.catalog)
        verified_snapshot=check_snapshot(a.input,a.catalog,a.summary or a.input.parent/"summary.json")
        decisions=load_decisions(a.decisions)
    except ValueError as error:
        p.error(str(error))
    output=list(classify(src,decisions))
    shortlist=[r for r in output if r["review_category"]=="curated-review"]
    shortlist.sort(key=lambda r:(r["review_group"],int(r["id"])))
    fields=["review_category","review_group","review_reason","same_recorded_signature_count","decision_status",
            "id","name","slot","priority","wiki_mapping","members",*STATS]
    a.out.mkdir(parents=True,exist_ok=True)
    write(a.out/"classified-equipment.csv",output,fields)
    write(a.out/"priority-candidates.csv",shortlist,fields)
    reviewed=[r for r in output if r["review_category"] in ("excluded-policy","recorded-review")]
    actionable=[r for r in output if r["review_category"] not in ("excluded-policy","recorded-review")]
    write(a.out/"actionable-review.csv",actionable,fields)
    write(a.out/"reviewed-equipment.csv",reviewed,fields)
    summary={"snapshot_hashes_verified":verified_snapshot,
             "actionable_review_ids":len(actionable),
             "intentionally_excluded_ids":sum(r["review_category"]=="excluded-policy" for r in output),
             "recorded_review_ids":sum(r["review_category"]=="recorded-review" for r in output),
             "deferred_ids":sum(r["decision_status"]=="deferred" for r in output),
             "recorded_decisions_matching":sum(r["decision_status"] not in ("unreviewed","stale-review","excluded-policy") for r in output),
             "stale_decisions":sum(r["decision_status"]=="stale-review" for r in output),
             "total_reviewed":len(output),"curated_shortlist_ids":len(shortlist),
             "categories":dict(sorted(collections.Counter(r["review_category"] for r in output).items())),
             "shortlist_groups":dict(sorted(collections.Counter(r["review_group"] for r in shortlist).items())),
             "note":"Heuristic review labels only. No recommendation or automatic exclusion, no catalog files modified."}
    (a.out/"triage-summary.json").write_text(json.dumps(summary,indent=2)+"\n",encoding="utf-8")
    print(json.dumps(summary,indent=2))
    print("Reports:",a.out)

if __name__=="__main__":
    main()
