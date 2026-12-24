import sys
import tempfile
import unittest
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent.parent))

from check_docs import problems


class CheckDocsTest(unittest.TestCase):
    def check(self, text: str) -> list[str]:
        with tempfile.TemporaryDirectory() as folder:
            root = Path(folder).resolve()
            (root / "other.md").write_text("# Other\n", encoding="utf-8")
            (root / "page.md").write_text(text, encoding="utf-8")

            return problems(root / "page.md", root)

    def test_accepts_links_that_resolve_and_code(self) -> None:
        text = "[a](other.md#part) [b](https://example.org/home/x) `[c](gone.md)`\n```\n[d](gone.md)\n```\n"

        self.assertEqual([], self.check(text))

    def test_reports_a_broken_link_with_its_line(self) -> None:
        self.assertEqual(["page.md:2: broken link 'gone.md'"], self.check("ok\n[a](gone.md)\n"))

    def test_reports_machine_paths_private_addresses_and_secrets(self) -> None:
        # Joined here so this file does not hold what the check rejects.
        for text in ("/ho" + "me/me/x", "C:" + "\\me", "192.168" + ".0.4", "gh" + "p_" + "a" * 12):
            self.assertEqual(1, len(self.check(text)), text)


if __name__ == "__main__":
    unittest.main()
