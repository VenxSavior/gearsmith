import tempfile
import unittest
from pathlib import Path
from audit_catalog import audit, read_catalog, main
import json

def row(i,slot="BOOTS"):
    return f"{i},{slot},DEFENCE,1,true,,1,,,,,ALL,,,\n"

class AuditTests(unittest.TestCase):
    def test_missing_and_conflicts(self):
        with tempfile.TemporaryDirectory() as d:
            p=Path(d)/"catalog.csv"
            p.write_text(row(1)+row(1)+row(2)+row(3), encoding="utf-8")
            rows,issues=read_catalog(p)
            missing,issues,count=audit(rows,issues,{"1":{"equipment":{"slot":10,"str":3}},
                "2":{"equipment":{"slot":3}},"4":{"equipment":{"slot":10,"str":8}},
                "5":{"equipment":{"slot":10}}},[{"id":4,"name":"New boots","members":True}])
            self.assertEqual(count,4)
            self.assertEqual([x["id"] for x in missing],[4,5])
            self.assertEqual(missing[0]["priority"],"combat-stats")
            self.assertEqual({x["issue"] for x in issues},{"DUPLICATE_ID","SLOT_CONFLICT","NO_EQUIPMENT_STATS"})
    def test_offline_cli(self):
        with tempfile.TemporaryDirectory() as d:
            p=Path(d); c=p/"cat.csv"; s=p/"stats.json"; m=p/"mapping.json"; o=p/"out"
            c.write_text(row(1),encoding="utf-8")
            s.write_text(json.dumps({"1":{"equipment":{"slot":10}},"2":{"equipment":{"slot":10,"str":1}}}))
            m.write_text(json.dumps([{"id":2,"name":"Boots"}]))
            args=["--catalog",str(c),"--stats",str(s),"--mapping",str(m),"--out",str(o),"--fail-on-conflict"]
            self.assertEqual(main(args),0)
            self.assertEqual(json.loads((o/"summary.json").read_text())["missing_ids_for_review"],1)
            self.assertEqual(c.read_text(),row(1))
    def test_third_age_policy_conflict(self):
        rows={10330:row(10330,"BODY").strip().split(","),90000:row(90000,"BODY").strip().split(",")}
        stats={"10330":{"equipment":{"slot":4}}, "90000":{"equipment":{"slot":4}}}
        missing,issues,_=audit(rows,[],stats,[{"id":90000,"name":"Third Age test variant"}])
        self.assertEqual({x["id"] for x in issues if x["issue"]=="POLICY_EXCLUDED"},{10330,90000})
        self.assertEqual(missing,[])

    def test_bad_schema(self):
        with self.assertRaises(ValueError):
            audit({1:[]},[],{},[])
if __name__=="__main__":
    unittest.main()
