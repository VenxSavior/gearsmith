"""Read-only development audit. Python 3.8+, no packages required."""
import argparse
import csv
import datetime
import json
import hashlib
import re
from pathlib import Path
import sys
from urllib.request import Request, urlopen

STATS = "https://raw.githubusercontent.com/runelite/static.runelite.net/gh-pages/item/stats.json"
MAPPING = "https://prices.runescape.wiki/api/v1/osrs/mapping"
SLOTS = {0:"HEAD",1:"CAPE",2:"AMULET",3:"WEAPON",4:"BODY",5:"SHIELD",
         7:"LEGS",9:"GLOVES",10:"BOOTS",12:"RING",13:"AMMO"}
BONUSES = ("astab","aslash","acrush","amagic","arange","dstab","dslash",
           "dcrush","dmagic","drange","str","rstr","mdmg","prayer")
ROOT = Path(__file__).resolve().parent.parent

THIRD_AGE_IDS = {10330,10332,10334,10336,10338,10340,10342,10344,10346,10348,10350,10352,12422,12424,12426,12437,20011,20014,23185,23242,23336,23339,23342,23345,28226}
def excluded_by_policy(iid, name=""):
    return iid in THIRD_AGE_IDS or bool(re.search(r"\b(?:3rd|third)[\s_-]+age\b", str(name).casefold()))

def load_json(path, url):
    if path:
        with Path(path).open(encoding="utf-8-sig") as f:
            return json.load(f)
    req = Request(url, headers={"User-Agent":"GearSmith-development-catalog-audit/1.0 (github.com/VenxSavior/gearsmith)"})
    with urlopen(req, timeout=60) as resp:
        return json.load(resp)

def read_catalog(path):
    rows = {}
    issues = []
    with Path(path).open(encoding="utf-8-sig", newline="") as f:
        for n, line in enumerate(f, 1):
            if not line.strip() or line.lstrip().startswith("#"):
                continue
            fields = next(csv.reader([line]))
            if len(fields)!=15 or not fields[0].strip().isdigit() or fields[1] not in SLOTS.values():
                issues.append({"id":fields[0] if fields else "", "issue":"MALFORMED_ROW", "detail":f"line {n}"})
                continue
            iid = int(fields[0])
            if iid in rows:
                issues.append({"id":iid,"issue":"DUPLICATE_ID","detail":f"line {n}"})
            else:
                rows[iid] = fields
    if not rows:
        raise ValueError("Catalog contains no valid records")
    return rows, issues

def audit(rows, issues, stats, mapping):
    if not isinstance(stats, dict) or not stats or not all(str(k).isdigit() and isinstance(v, dict) for k,v in stats.items()):
        raise ValueError("Unexpected RuneLite stats schema (expected item-ID keyed object)")
    if not isinstance(mapping, list) or not mapping or not all(isinstance(x,dict) and "id" in x and "name" in x for x in mapping):
        raise ValueError("Unexpected Wiki mapping schema")
    names = {int(x["id"]):x for x in mapping}
    known = {int(k):v for k,v in stats.items()}
    usable = {}
    for iid, v in known.items():
        eq = v.get("equipment")
        if isinstance(eq, dict):
            slot = SLOTS.get(eq.get("slot"))
            if slot is None and isinstance(eq.get("slot"),str):
                slot = eq["slot"].upper()
            if slot in SLOTS.values():
                usable[iid]=(v,eq,slot)
    if not usable:
        raise ValueError("No recognized equipment records; source schema may have changed")
    for iid,fields in rows.items():
        if excluded_by_policy(iid, names.get(iid,{}).get("name") or known.get(iid,{}).get("name","")):
            issues.append({"id":iid,"issue":"POLICY_EXCLUDED","detail":"Third Age is intentionally outside the recommendation catalog"})
        if iid not in usable:
            issues.append({"id":iid,"issue":"NO_EQUIPMENT_STATS","detail":"missing or unsupported source equipment slot"})
            continue
        v,eq,slot=usable[iid]
        if slot != fields[1]:
            issues.append({"id":iid,"issue":"SLOT_CONFLICT","detail":f"catalog {fields[1]}; RuneLite {slot}"})
        m=names.get(iid,{})
        members=v.get("members",m.get("members"))
        if isinstance(members,bool) and members != (fields[4].lower()=="true"):
            issues.append({"id":iid,"issue":"MEMBERS_CONFLICT","detail":f"catalog {fields[4]}; source {members}"})
    missing=[]
    for iid,(v,eq,slot) in sorted(usable.items()):
        if iid in rows:
            continue
        m=names.get(iid,{})
        name=m.get("name") or v.get("name") or f"Item {iid}"
        combat=any(isinstance(eq.get(k), (int,float)) and eq[k]!=0 for k in BONUSES)
        missing.append({"id":iid,"name":name,"slot":slot,
                        "priority":"combat-stats" if combat else "zero-stats / utility review",
                        "wiki_mapping":"present" if iid in names else "absent (not proof of untradeable)",
                        "members":v.get("members",m.get("members","unknown")),
                        **{k:eq.get(k,0) for k in BONUSES}})
    return missing,issues,len(usable)

def write_csv(path, fields, rows):
    # Prefix spreadsheet formula-like strings obtained from upstream feeds.
    def safe(v):
        return "'" + v if isinstance(v,str) and v.startswith(("=","+","-","@","\t","\r")) else v
    with path.open("w",encoding="utf-8-sig",newline="") as f:
        w=csv.DictWriter(f,fieldnames=fields)
        w.writeheader()
        for row in rows:
            w.writerow({k:safe(row.get(k,"")) for k in fields})

def main(argv=None):
    p=argparse.ArgumentParser(description=__doc__)
    p.add_argument("--catalog",type=Path,default=ROOT/"src/main/resources/com/gearsmith/equipment.csv")
    p.add_argument("--stats",type=Path,help="local RuneLite JSON snapshot instead of download")
    p.add_argument("--mapping",type=Path,help="local Wiki mapping JSON snapshot instead of download")
    p.add_argument("--out",type=Path,default=ROOT/"build/catalog-audit")
    p.add_argument("--fail-on-conflict",action="store_true")
    a=p.parse_args(argv)
    try:
        rows,issues=read_catalog(a.catalog)
        missing,issues,source_count=audit(rows,issues,load_json(a.stats,STATS),load_json(a.mapping,MAPPING))
        a.out.mkdir(parents=True,exist_ok=True)
        write_csv(a.out/"missing-equipment.csv",["id","name","slot","priority","wiki_mapping","members",*BONUSES],missing)
        write_csv(a.out/"catalog-conflicts.csv",["id","issue","detail"],issues)
        summary={"generated_utc":datetime.datetime.now(datetime.timezone.utc).isoformat(),
                 "catalog_sha256":hashlib.sha256(a.catalog.read_bytes()).hexdigest(),
                 "missing_csv_sha256":hashlib.sha256((a.out/"missing-equipment.csv").read_bytes()).hexdigest(),
                 "catalog_ids":len(rows),"source_equipment_ids":source_count,
                 "missing_ids_for_review":len(missing),
                 "intentionally_excluded_ids":sum(excluded_by_policy(x["id"],x["name"]) for x in missing),
                 "missing_after_policy_exclusions":sum(not excluded_by_policy(x["id"],x["name"]) for x in missing),"missing_with_combat_stats":sum(x["priority"]=="combat-stats" for x in missing),
                 "catalog_issues":len(issues),"stats_source":str(a.stats or STATS),"mapping_source":str(a.mapping or MAPPING),
                 "note":"Review candidates manually: variants, cosmetics, quest gear, special mechanics and requirements cannot be inferred from equipment stats alone. No catalog files changed."}
        (a.out/"summary.json").write_text(json.dumps(summary,indent=2)+"\n",encoding="utf-8")
        print(json.dumps(summary,indent=2))
        print("Reports:",a.out)
        return 1 if a.fail_on_conflict and issues else 0
    except (OSError,ValueError,TypeError,KeyError,csv.Error) as exc:
        print("Audit failed:",exc,file=sys.stderr)
        return 2

if __name__=="__main__":
    sys.exit(main())
