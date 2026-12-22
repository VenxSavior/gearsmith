import unittest
from classify_catalog import classify, STATS, check_freshness, check_snapshot, fingerprint, load_decisions
from pathlib import Path
import tempfile

def entry(i,name,slot="WEAPON",priority="combat-stats",mapping="present"):
    return {"id":str(i),"name":name,"slot":slot,"priority":priority,
            "wiki_mapping":mapping,"members":"unknown",**{k:"0" for k in STATS}}

class TriageTests(unittest.TestCase):
    def test_curated_and_readiness(self):
        r=list(classify([entry(28810,"Zombie axe"),entry(99991,"Bow of Faerdhinen (c)")]))
        self.assertEqual(r[0]["review_category"],"curated-review")
        self.assertEqual(r[1]["review_category"],"existing-feature-review")
    def test_same_recorded_signature_does_not_delete(self):
        r=list(classify([entry(99990,"Sample"),entry(99991,"Sample")]))
        self.assertEqual(len(r),2)
        self.assertTrue(all(x["review_category"]=="same-name-stats-review" for x in r))
        self.assertTrue(all(x["same_recorded_signature_count"]==2 for x in r))
    def test_utility_charge_and_restriction(self):
        r=list(classify([entry(99990,"Example",priority="zero-stats / utility review"),
                        entry(99991,"Sample sword(p++)"),
                        entry(99992,"Sample sword (Deadman)")]))
        self.assertEqual([x["review_category"] for x in r],
                         ["zero-stats-review","state-review","mode-review"])
    def test_stale_report(self):
        with tempfile.TemporaryDirectory() as d:
            p=Path(d)/"equipment.csv"
            p.write_text("1321,WEAPON,ATTACK,1,false,,1,,,,,SLASH,SCIMITAR,,\n",encoding="utf-8")
            check_freshness([entry(1322,"Other")],p)
            with self.assertRaisesRegex(ValueError,"Stale report"):
                check_freshness([entry(1321,"Bronze scimitar")],p)
    def test_snapshot_hash_detects_deleted_catalog_rows(self):
        import hashlib, json
        with tempfile.TemporaryDirectory() as d:
            root=Path(d)
            catalog=root/"equipment.csv"; report=root/"missing-equipment.csv"; summary=root/"summary.json"
            catalog.write_bytes(b"catalog"); report.write_bytes(b"report")
            summary.write_text(json.dumps({"catalog_sha256":hashlib.sha256(catalog.read_bytes()).hexdigest(),
                "missing_csv_sha256":hashlib.sha256(report.read_bytes()).hexdigest()}))
            self.assertTrue(check_snapshot(report,catalog,summary))
            catalog.write_bytes(b"")
            with self.assertRaisesRegex(ValueError,"Stale report"):
                check_snapshot(report,catalog,summary)

    def test_persistent_review_fingerprint(self):
        r=entry(28810,"Zombie axe")
        d={28810:{"status":"recognized-advisory","reason":"Test decision","fingerprint":fingerprint(r)}}
        a=list(classify([r],d))[0]
        self.assertEqual(a["review_category"],"recorded-review")
        self.assertEqual(a["decision_status"],"recognized-advisory")
        changed=dict(r,aslash="1")
        a=list(classify([changed],d))[0]
        self.assertEqual(a["review_category"],"curated-review")
        self.assertEqual(a["decision_status"],"stale-review")
        self.assertEqual(len(list(classify([r,entry(99990,"Other")],d))),2)

    def test_deferred_still_reviewable(self):
        r=entry(28810,"Zombie axe")
        d={28810:{"status":"deferred","reason":"Not verified","fingerprint":fingerprint(r)}}
        a=list(classify([r],d))[0]
        self.assertEqual(a["review_category"],"curated-review")

    def test_third_age_policy(self):
        r=list(classify([entry(10330,"Item 10330","BODY"),entry(99990,"Third Age new variant"),entry(99991,"3rd Age ring","RING","zero-stats / utility review"),entry(99992,"Rune full helm")]))
        self.assertTrue(all(x["review_category"]=="excluded-policy" for x in r[:3]))
        self.assertNotEqual(r[3]["review_category"],"excluded-policy")

    def test_unmapped_is_unresolved(self):
        r=list(classify([entry(99990,"Sample",mapping="absent (not proof of untradeable)")]))
        self.assertEqual(r[0]["review_category"],"unmapped-combat-review")

if __name__=="__main__":
    unittest.main()
