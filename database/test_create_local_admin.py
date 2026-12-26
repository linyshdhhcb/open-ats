"""Local initialization safeguards. These tests never open a database connection."""
import os
import secrets
import unittest
from unittest.mock import MagicMock, patch

import create_local_admin as bootstrap


class LocalAdminTest(unittest.TestCase):
    def setUp(self):
        self.password = secrets.token_urlsafe(18) + "aA1!"
        self.enterContext(patch.dict(os.environ, {
            "OPENATS_DB_USER": "test",
            "OPENATS_DB_PASSWORD": secrets.token_urlsafe(18),
            "PGHOSTADDR": "192.0.2.1",
        }, clear=True))
        self.connect = self.enterContext(patch.object(bootstrap.psycopg, "connect"))
        self.tty = self.enterContext(patch.object(bootstrap.sys.stdin, "isatty", return_value=True))
        self.prompt = self.enterContext(patch.object(bootstrap.getpass, "getpass", return_value=self.password))

    def test_local_address_and_default_port(self):
        with patch.object(bootstrap, "create_admin") as create, patch("builtins.print"):
            bootstrap.main()
        options = self.connect.call_args.kwargs
        self.assertEqual((options["host"], options["hostaddr"]), ("127.0.0.1", "127.0.0.1"))
        self.assertEqual((options["port"], options["dbname"]), (5432, "openats"))
        create.assert_called_once_with(self.connect.return_value.__enter__.return_value, self.password)

    def test_reject_noninteractive_or_remote_before_prompt(self):
        for tty, host in [(False, "127.0.0.1"), (True, "192.0.2.1")]:
            self.tty.return_value = tty
            os.environ["OPENATS_DB_HOST"] = host
            with self.assertRaises(SystemExit):
                bootstrap.main()
        self.prompt.assert_not_called()
        self.connect.assert_not_called()

    def test_reject_mismatched_confirmation(self):
        self.prompt.side_effect = [self.password, self.password + "!"]
        with self.assertRaises(SystemExit):
            bootstrap.main()
        self.connect.assert_not_called()

    def test_database_error_does_not_disclose_details(self):
        detail = secrets.token_hex(16)
        self.connect.side_effect = bootstrap.psycopg.OperationalError(detail)
        with self.assertRaises(SystemExit) as caught:
            bootstrap.main()
        self.assertNotIn(detail, str(caught.exception))

    def test_weak_password_cannot_start_a_transaction(self):
        connection = MagicMock()
        with self.assertRaises(ValueError):
            bootstrap.create_admin(connection, "")
        connection.transaction.assert_not_called()
