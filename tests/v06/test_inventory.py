"""Run with python -I -B -m unittest discover -s tests/v06."""
import sys
import unittest
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
sys.path.insert(0, str(ROOT / "database"))
from inventory import inventory, check_inventory
from verify_postgres import temporary_database, psycopg


class InventoryTest(unittest.TestCase):
    def test_every_table_and_column_requires_review(self):
        with temporary_database() as params, psycopg.connect(**params) as db:
            catalog = inventory()
            self.assertIn("pdf", catalog["t_resume_asset"]["content"])
            check_inventory(db, catalog)
            with self.assertRaisesRegex(ValueError, "t_candidate"):
                check_inventory(db, {k: v for k, v in catalog.items() if k != "t_candidate"})
            altered = dict(catalog)
            altered["t_portal_account"] = dict(catalog["t_portal_account"], columns="account_id")
            with self.assertRaisesRegex(ValueError, "t_portal_account"):
                check_inventory(db, altered)
