"""Contract checks with independent examples, no application, database or network required."""
import copy
from pathlib import Path
import sys
import tempfile
import unittest

sys.path.insert(0, str(Path(__file__).resolve().parent))
import generate_recruiting as generator


class CatalogTest(unittest.TestCase):
    def setUp(self):
        self.source = generator.load_contract(generator.SOURCE)

    def test_current_grant_boundary(self):
        data = generator.catalog(self.source)
        self.assertEqual(56, len(data["actions"]))
        self.assertEqual(52, data["maximumActionsPerGrant"])
        self.assertEqual({"R03": 25, "R04": 44, "R06": 1, "R07": 2, "R08": 1, "R09": 2, "R11": 1},
                         {key: len(item["actions"]) for key, item in data["roles"].items()})
        self.assertIn("APPLICATION_MIGRATE", data["roles"]["R04"]["actions"])
        self.assertNotIn("PRIVACY_EXECUTE", data["roles"]["R04"]["actions"])
        self.assertEqual("application:formPublish", data["configuration"]["FORM_PUBLISH"]["menu"])
        self.assertNotIn("R02", data["roles"])
        self.assertEqual([], data["roles"]["R09"]["fields"])

    def test_duplicate_and_unknown_codes_are_errors(self):
        for error in ("action", "label", "role", "field", "configuration", "width"):
            data = copy.deepcopy(self.source)
            actions = data["groups"][0]["actions"]
            with self.subTest(error=error), self.assertRaises(ValueError):
                if error == "action":
                    actions.append(actions[0])
                elif error == "label":
                    actions[0]["label"] = " "
                elif error == "role":
                    actions[0]["roles"].append("R02")
                elif error == "field":
                    data["roles"]["R03"]["fields"].append("UNKNOWN")
                elif error == "configuration":
                    data["management"]["configuration"][0]["code"] = actions[0]["code"]
                else:
                    data["maximumActionsPerGrant"] = 1
                generator.catalog(data)

    def test_drift_does_not_rewrite_the_workspace(self):
        with tempfile.TemporaryDirectory() as folder:
            root = Path(folder)
            paths = generator.outputs(self.source)
            generator.sync(root, paths, check=False)
            self.assertFalse(generator.sync(root, paths, check=True))
            for path in paths:
                with self.subTest(file=path):
                    target = root / path
                    target.write_text("deliberate drift", encoding="utf-8")
                    self.assertEqual([path], generator.sync(root, paths, check=True))
                    self.assertEqual("deliberate drift", target.read_text(encoding="utf-8"))
                    generator.sync(root, paths, check=False)
                    target.unlink()
                    self.assertEqual([path], generator.sync(root, paths, check=True))
                    generator.sync(root, paths, check=False)


if __name__ == "__main__":
    unittest.main()
