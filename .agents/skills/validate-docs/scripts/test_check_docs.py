"""Unit tests for check_docs.py. Run with: python3 -B -m unittest discover -s <this folder>."""

from __future__ import annotations

import io
import os
import shutil
import subprocess
import sys
import tempfile
import unittest
from contextlib import redirect_stdout
from pathlib import Path

sys.dont_write_bytecode = True
sys.path.insert(0, str(Path(__file__).resolve().parent))

import check_docs  # noqa: E402

ASSETS = Path(__file__).resolve().parent.parent / "assets"
DATE = "2026-12-18"
# Split so that this file does not hold the patterns that the checker rejects.
HOME = "/" + "home/"
GITHUB_TOKEN = "gh" + "p_" + "a1B2c3D4e5F6g7H8i9J0"
PRIVATE_IP = ".".join(("192", "168", "1", "20"))

AGENTS = "# Agents\n\nRules.\n"
SKILL = "---\nname: {name}\ndescription: Does one thing. Use when you need that thing.\n---\n\n# Skill\n"


def front(doc_id: str, doc_type: str = "reference", status: str = "active", scope: str = "repo", **extra: str) -> str:
    lines = ["---", "id: " + doc_id, "type: " + doc_type, "status: " + status, "scope: " + scope, "updated: " + DATE]
    lines += [f"{key}: {value}" for key, value in extra.items()]

    return "\n".join(lines + ["---", "", "# Title", ""])


def adr(doc_id: str, status: str = "accepted", supersedes: str = "none", superseded_by: str = "none") -> str:
    return front(doc_id, "adr", status, supersedes=supersedes, superseded_by=superseded_by)


class TreeTest(unittest.TestCase):
    def setUp(self) -> None:
        self.root = Path(tempfile.mkdtemp(prefix="check-docs-"))
        self.addCleanup(shutil.rmtree, self.root)
        self.write("AGENTS.md", AGENTS)
        self.write("docs/README.md", "# Docs\n")
        self.write("docs/references/module-map.md", front("module-map"))
        self.write(".agents/skills/README.md", "# Skills\n")
        self.write(".agents/skills/sample/SKILL.md", SKILL.format(name="sample"))

    def write(self, path: str, text: str) -> Path:
        return self.write_bytes(path, text.encode("utf-8"))

    def write_bytes(self, path: str, data: bytes) -> Path:
        target = self.root / path
        target.parent.mkdir(parents=True, exist_ok=True)
        target.write_bytes(data)

        return target

    def problems(self) -> list[str]:
        return [str(problem) for problem in check_docs.Checker(self.root, use_git=False).run()]

    def assertClean(self) -> None:
        self.assertEqual([], self.problems())

    def assertProblem(self, path: str, fragment: str) -> None:
        problems = self.problems()
        matching = [problem for problem in problems if problem.startswith(path + ":") and fragment in problem]

        self.assertTrue(matching, f"no problem on {path} with '{fragment}' in {problems}")


class BaselineTest(TreeTest):
    def test_minimal_tree_is_clean(self) -> None:
        self.assertClean()

    def test_main_exits_zero_on_a_clean_tree_and_one_with_problems(self) -> None:
        with redirect_stdout(io.StringIO()) as output:
            clean = check_docs.main(["--root", str(self.root), "--no-git"])

        self.assertEqual((0, ""), (clean, output.getvalue()))

        self.write("docs/references/Bad_Name.md", front("Bad_Name"))

        with redirect_stdout(io.StringIO()) as output:
            failing = check_docs.main(["--root", str(self.root), "--no-git"])

        self.assertEqual(1, failing)
        self.assertRegex(output.getvalue(), r"^docs/references/Bad_Name\.md:\d+: ")


class AgentsMdTest(TreeTest):
    def test_more_than_150_lines_fails(self) -> None:
        self.write("AGENTS.md", "x\n" * 151)

        self.assertProblem("AGENTS.md", "151 lines")

    def test_150_lines_pass(self) -> None:
        self.write("AGENTS.md", "x\n" * 150)

        self.assertClean()

    def test_more_than_8192_bytes_fails(self) -> None:
        self.write("AGENTS.md", ("y" * 99 + "\n") * 82 + "z" * 100)

        self.assertProblem("AGENTS.md", "bytes, limit 8192")

    def test_missing_root_agents_md_fails(self) -> None:
        (self.root / "AGENTS.md").unlink()

        self.assertProblem("AGENTS.md", "missing root AGENTS.md")


class EncodingTest(TreeTest):
    def test_crlf_fails(self) -> None:
        self.write_bytes("docs/references/module-map.md", front("module-map").replace("\n", "\r\n").encode())

        self.assertProblem("docs/references/module-map.md", "CRLF")

    def test_bom_fails(self) -> None:
        self.write_bytes(".agents/skills/README.md", b"\xef\xbb\xbf# Skills\n")

        self.assertProblem(".agents/skills/README.md", "byte order mark")

    def test_non_utf8_fails_with_its_line(self) -> None:
        self.write_bytes("AGENTS.md", b"# Agents\n\ncaf\xe9\n")

        self.assertProblem("AGENTS.md:3", "not valid UTF-8")

    def test_files_outside_the_contract_are_not_read(self) -> None:
        self.write_bytes("app/notes.md", b"caf\xe9\r\n" + HOME.encode() + b"x\n")

        self.assertClean()


class NamingTest(TreeTest):
    def test_uppercase_or_underscore_in_docs_fails(self) -> None:
        self.write("docs/references/Module_Map.md", front("Module_Map"))

        self.assertProblem("docs/references/Module_Map.md", "lowercase letters, digits and hyphens")

    def test_non_markdown_file_in_docs_fails(self) -> None:
        self.write("docs/references/notes.txt", "notes\n")

        self.assertProblem("docs/references/notes.txt", "must be Markdown")

    def test_uppercase_folder_fails(self) -> None:
        self.write("docs/references/Extra/page.md", front("page"))

        self.assertProblem("docs/references/Extra/page.md", "folder name 'Extra'")

    def test_exempt_names_gitkeep_and_binary_assets_pass(self) -> None:
        self.write("docs/exec-plans/completed/.gitkeep", "")
        self.write_bytes("docs/references/Screen_Shot.png", b"\x89PNG\r\n\x1a\n\x00")
        self.write(".agents/skills/sample/references/AGENTS.md", "# Nested\n")

        self.assertClean()

    def test_scripts_may_use_underscores_and_other_extensions(self) -> None:
        self.write(".agents/skills/sample/scripts/run_gate.sh", "#!/bin/sh\n")
        self.write(".agents/skills/sample/assets/template-file.kt", "class A\n")

        self.assertClean()

    def test_underscore_outside_scripts_fails(self) -> None:
        self.write(".agents/skills/sample/references/big_table.md", "# Table\n")

        self.assertProblem(".agents/skills/sample/references/big_table.md", "file name 'big_table.md'")

    def test_uppercase_script_fails(self) -> None:
        self.write(".agents/skills/sample/scripts/Run.py", "pass\n")

        self.assertProblem(".agents/skills/sample/scripts/Run.py", "underscores")

    def test_adr_name_needs_four_digits(self) -> None:
        self.write("docs/adr/use-something.md", adr("use-something"))

        self.assertProblem("docs/adr/use-something.md", "ADR name must be NNNN-verb-slug.md")

    def test_plan_name_needs_a_date(self) -> None:
        self.write("docs/exec-plans/active/pr1-parity.md", front("pr1-parity", "plan"))

        self.assertProblem("docs/exec-plans/active/pr1-parity.md", "plan name must be YYYY-MM-DD-slug.md")

    def test_python_caches_are_ignored(self) -> None:
        self.write_bytes(".agents/skills/sample/scripts/__pycache__/Check.cpython-313.pyc", b"\x00")

        self.assertClean()


class LayoutTest(TreeTest):
    def test_loose_file_at_docs_top_level_fails(self) -> None:
        self.write("docs/performance.md", front("performance"))

        self.assertProblem("docs/performance.md", "docs/ holds only README.md")

    def test_unknown_docs_folder_fails(self) -> None:
        self.write("docs/notes/idea.md", front("idea"))

        self.assertProblem("docs/notes/idea.md", "unknown docs folder 'notes'")

    def test_unknown_exec_plans_folder_fails(self) -> None:
        self.write("docs/exec-plans/later/2026-12-18-x.md", front("2026-12-18-x", "plan"))

        self.assertProblem("docs/exec-plans/later/2026-12-18-x.md", "docs/exec-plans holds only")

    def test_missing_docs_index_fails(self) -> None:
        (self.root / "docs/README.md").unlink()

        self.assertProblem("docs/README.md", "missing docs index")

    def test_skill_folder_without_skill_md_fails(self) -> None:
        self.write(".agents/skills/empty/references/notes.md", "# Notes\n")

        self.assertProblem(".agents/skills/empty/SKILL.md", "skill folder without SKILL.md")

    def test_unknown_skill_subfolder_fails(self) -> None:
        self.write(".agents/skills/sample/docs/notes.md", "# Notes\n")

        self.assertProblem(".agents/skills/sample/docs/notes.md", "unknown skill folder 'docs'")

    def test_loose_file_in_a_skill_folder_fails(self) -> None:
        self.write(".agents/skills/sample/notes.md", "# Notes\n")

        self.assertProblem(".agents/skills/sample/notes.md", "a skill folder holds SKILL.md")

    def test_files_beside_skills_fail(self) -> None:
        self.write(".agents/journal.md", "# Journal\n")

        self.assertProblem(".agents/journal.md", ".agents/ holds only skills/")


class VendorFileTest(TreeTest):
    def test_root_claude_md_fails(self) -> None:
        self.write("CLAUDE.md", AGENTS)

        self.assertProblem("CLAUDE.md", "vendor harness file")

    @unittest.skipUnless(hasattr(os, "symlink"), "no symlinks")
    def test_claude_md_symlink_fails(self) -> None:
        try:
            os.symlink("AGENTS.md", str(self.root / "CLAUDE.md"))
        except OSError:
            self.skipTest("symlinks need extra rights on this system")

        self.assertProblem("CLAUDE.md", "vendor harness file")

    def test_gemini_files_fail(self) -> None:
        self.write("GEMINI.md", AGENTS)
        self.write(".gemini/settings.json", "{}\n")

        self.assertProblem("GEMINI.md", "vendor harness file")
        self.assertProblem(".gemini/settings.json", "vendor harness file")

    def test_nested_claude_md_fails(self) -> None:
        self.write("feature/reader/CLAUDE.md", AGENTS)

        self.assertProblem("feature/reader/CLAUDE.md", "nested AGENTS.md")

    def test_retired_root_plan_and_spec_fail(self) -> None:
        self.write("TODO.md", "# TODO\n")
        self.write("SPEC.md", "# SPEC\n")

        self.assertProblem("TODO.md", "docs/exec-plans/active/")
        self.assertProblem("SPEC.md", "docs/product-specs/")


class ForbiddenContentTest(TreeTest):
    def test_absolute_unix_paths_fail_even_in_code_blocks(self) -> None:
        self.write(".agents/skills/sample/references/paths.md", "# Paths\n\n```bash\ncat " + HOME + "me/x\n```\n")

        self.assertProblem(".agents/skills/sample/references/paths.md:4", "absolute OS path")

    def test_every_unix_root_is_rejected(self) -> None:
        roots = ["/" + name + "/" for name in ("home", "Users", "mnt", "tmp")]
        self.write(
            "docs/references/module-map.md", front("module-map") + "\n".join("see " + root + "a" for root in roots)
        )

        problems = [problem for problem in self.problems() if "absolute OS path" in problem]

        self.assertEqual(4, len(problems))

    def test_windows_paths_fail(self) -> None:
        self.write("AGENTS.md", "Build in C" + ":\\" + "src and D" + ":/" + "work\n")

        self.assertEqual(2, len([problem for problem in self.problems() if "absolute Windows path" in problem]))

    def test_grep_patterns_are_not_windows_paths(self) -> None:
        self.write("AGENTS.md", 'grep -n "^e' + ':\\|FAILED" log\n')

        self.assertClean()

    def test_web_urls_and_relative_paths_pass(self) -> None:
        self.write("AGENTS.md", "See https://example.com/home/x and build/tmp/out and https://a.b/c:/d.\n")

        self.assertClean()

    def test_private_and_local_ipv4_fail(self) -> None:
        addresses = [
            ".".join(("10", "0", "0", "5")),
            ".".join(("172", "20", "1", "1")),
            PRIVATE_IP,
            ".".join(("127", "0", "0", "1")),
            ".".join(("100", "100", "1", "2")),
        ]
        self.write("AGENTS.md", "\n".join("adb connect " + address + ":5555" for address in addresses) + "\n")

        self.assertEqual(5, len([problem for problem in self.problems() if "private IP" in problem]))

    def test_public_ips_versions_and_placeholders_pass(self) -> None:
        self.write("AGENTS.md", "adb connect <phone-ip>:5555, DNS 1.1.1.1, version 10.0.0.1.2, 172.32.0.1\n")

        self.assertClean()

    def test_tokens_fail(self) -> None:
        tokens = [
            GITHUB_TOKEN,
            "github" + "_pat_" + "11ABCDEFG0123456789",
            "AK" + "IA" + "ABCDEFGHIJKLMNOP",
            "-" * 5 + "BEGIN OPENSSH PRIVATE KEY" + "-" * 5,
            "xo" + "xb-" + "1234",
        ]
        self.write(".agents/skills/sample/references/tokens.md", "# Tokens\n\n" + "\n".join(tokens) + "\n")

        self.assertEqual(5, len([problem for problem in self.problems() if "looks like a secret" in problem]))

    def test_bare_token_prefixes_pass(self) -> None:
        self.write("AGENTS.md", "Never commit tokens that start with " + "gh" + "p_ or " + "xo" + "xb-.\n")

        self.assertClean()


class LinkTest(TreeTest):
    def test_broken_relative_link_fails(self) -> None:
        self.write("docs/README.md", "# Docs\n\n[map](references/missing.md)\n")

        self.assertProblem("docs/README.md:3", "broken link 'references/missing.md'")

    def test_existing_links_with_fragments_and_titles_pass(self) -> None:
        text = "\n".join(
            [
                "# Docs",
                "[map](references/module-map.md#modules)",
                '[map](<references/module-map.md> "Map")',
                "![chart](references/)",
                "[agents](../AGENTS.md)",
                "[root](/AGENTS.md)",
                "[ref]: references/module-map.md",
            ]
        )
        self.write("docs/README.md", text + "\n")

        self.assertClean()

    def test_external_links_and_anchors_are_ignored(self) -> None:
        self.write("docs/README.md", "# Docs\n\n[a](https://x.y/z) [b](mailto:a@b.c) [c](#top) [d](http://x)\n")

        self.assertClean()

    def test_links_in_code_are_ignored(self) -> None:
        self.write("docs/README.md", "# Docs\n\n`[a](missing.md)`\n\n```md\n[b](missing.md)\n```\n")

        self.assertClean()

    def test_link_outside_the_repository_fails(self) -> None:
        self.write("docs/README.md", "# Docs\n\n[x](../../outside.md)\n")

        self.assertProblem("docs/README.md:3", "outside the repository")

    def test_broken_reference_definition_fails(self) -> None:
        self.write(".agents/skills/README.md", "# Skills\n\n[gone]: sample/missing.md\n")

        self.assertProblem(".agents/skills/README.md:3", "broken link 'sample/missing.md'")


class FrontmatterTest(TreeTest):
    path = "docs/rules/testing.md"

    def test_valid_rule_passes(self) -> None:
        self.write(self.path, front("testing", "rule", scope="docs"))

        self.assertClean()

    def test_missing_frontmatter_fails(self) -> None:
        self.write(self.path, "# Testing\n")

        self.assertProblem(self.path, "missing frontmatter")

    def test_missing_key_fails(self) -> None:
        self.write(self.path, front("testing", "rule").replace("status: active\n", ""))

        self.assertProblem(self.path, "missing 'status'")

    def test_nested_frontmatter_fails(self) -> None:
        self.write(self.path, front("testing", "rule").replace("scope: repo", "scope:\n  - repo"))

        self.assertProblem(self.path, "flat 'key: value'")

    def test_unclosed_frontmatter_fails(self) -> None:
        self.write(self.path, "---\nid: testing\n")

        self.assertProblem(self.path, "not closed")

    def test_bad_enums_fail(self) -> None:
        self.write(self.path, front("testing", "guide", "done"))

        self.assertProblem(self.path, "type 'guide'")
        self.assertProblem(self.path, "status 'done'")

    def test_bad_dates_fail(self) -> None:
        self.write(self.path, front("testing", "rule").replace(DATE, "2026-13-01"))

        self.assertProblem(self.path, "updated '2026-13-01'")

    def test_id_must_equal_file_name(self) -> None:
        self.write(self.path, front("tests", "rule"))

        self.assertProblem(self.path, "id 'tests' must equal the file name 'testing'")

    def test_unknown_and_duplicate_keys_fail(self) -> None:
        self.write(self.path, front("testing", "rule", owner="me").replace("type: rule", "type: rule\ntype: rule"))

        self.assertProblem(self.path, "unknown frontmatter key 'owner'")
        self.assertProblem(self.path, "duplicate frontmatter key 'type'")

    def test_scope_must_be_repo_or_an_existing_relative_path(self) -> None:
        (self.root / "feature/reader/novel").mkdir(parents=True)
        self.write("docs/rules/a.md", front("a", "rule", scope="feature/reader/novel"))
        self.write("docs/rules/b.md", front("b", "rule", scope="feature/missing"))
        self.write("docs/rules/c.md", front("c", "rule", scope="../outside"))

        problems = self.problems()

        self.assertFalse([problem for problem in problems if problem.startswith("docs/rules/a.md")])
        self.assertProblem("docs/rules/b.md", "not a path in the repository")
        self.assertProblem("docs/rules/c.md", "relative path prefix")

    def test_docs_index_and_generated_need_no_frontmatter(self) -> None:
        self.write("docs/generated/table.md", "# Generated\n")

        self.assertClean()


class AdrTest(TreeTest):
    def test_valid_adr_passes(self) -> None:
        self.write("docs/adr/0001-follow-j2k-parity.md", adr("0001-follow-j2k-parity"))

        self.assertClean()

    def test_adr_needs_supersession_keys(self) -> None:
        self.write("docs/adr/0001-follow-j2k-parity.md", front("0001-follow-j2k-parity", "adr", "accepted"))

        self.assertProblem("docs/adr/0001-follow-j2k-parity.md", "missing 'supersedes'")
        self.assertProblem("docs/adr/0001-follow-j2k-parity.md", "missing 'superseded_by'")

    def test_supersession_must_name_an_existing_adr(self) -> None:
        self.write("docs/adr/0002-remove-flaresolverr.md", adr("0002-remove-flaresolverr", supersedes="0001-missing"))

        self.assertProblem("docs/adr/0002-remove-flaresolverr.md", "names no ADR")

    def test_superseded_adr_needs_status_superseded(self) -> None:
        self.write("docs/adr/0001-keep-x.md", adr("0001-keep-x", superseded_by="0002-drop-x"))
        self.write("docs/adr/0002-drop-x.md", adr("0002-drop-x", supersedes="0001-keep-x"))

        self.assertProblem("docs/adr/0001-keep-x.md", "status superseded")

        self.write("docs/adr/0001-keep-x.md", adr("0001-keep-x", "superseded", superseded_by="0002-drop-x"))

        self.assertClean()

    def test_type_and_folder_must_agree(self) -> None:
        self.write("docs/adr/0001-keep-x.md", front("0001-keep-x", "rule"))
        self.write("docs/rules/keep-x.md", adr("keep-x"))

        self.assertProblem("docs/adr/0001-keep-x.md", "must have type adr")
        self.assertProblem("docs/rules/keep-x.md", "type adr belongs in docs/adr")

    def test_supersession_keys_only_in_adrs(self) -> None:
        self.write("docs/rules/testing.md", front("testing", "rule", supersedes="none"))

        self.assertProblem("docs/rules/testing.md", "unknown frontmatter key 'supersedes'")


class SectionTest(TreeTest):
    def test_spec_needs_its_sections(self) -> None:
        self.write("docs/product-specs/library.md", front("library", "spec") + "## Behavior\n\nText.\n")

        self.assertProblem("docs/product-specs/library.md", "missing section 'Edge cases'")
        self.assertProblem("docs/product-specs/library.md", "missing section 'Differences from J2K'")

    def test_plan_in_active_needs_its_sections(self) -> None:
        path = "docs/exec-plans/active/2026-12-18-pr1-parity.md"
        self.write(path, front("2026-12-18-pr1-parity", "plan") + "## Objective\n")

        self.assertProblem(path, "missing section 'Next step'")

    def test_headings_in_code_blocks_do_not_count(self) -> None:
        sections = "".join("## " + name + "\n\n" for name in check_docs.SPEC_SECTIONS[:-1])
        self.write(
            "docs/product-specs/library.md", front("library", "spec") + sections + "```\n## Differences from J2K\n```\n"
        )

        self.assertProblem("docs/product-specs/library.md", "missing section 'Differences from J2K'")


class SkillTest(TreeTest):
    def test_name_must_equal_folder(self) -> None:
        self.write(".agents/skills/sample/SKILL.md", SKILL.format(name="Sample"))

        self.assertProblem(".agents/skills/sample/SKILL.md:2", "must equal the folder name 'sample'")

    def test_folder_name_must_be_a_slug_of_at_most_64_characters(self) -> None:
        name = "a" * 65
        self.write(".agents/skills/" + name + "/SKILL.md", SKILL.format(name=name))

        self.assertProblem(".agents/skills/" + name + "/SKILL.md", "at most 64")

    def test_missing_description_fails(self) -> None:
        self.write(".agents/skills/sample/SKILL.md", "---\nname: sample\n---\n")

        self.assertProblem(".agents/skills/sample/SKILL.md", "missing 'description'")

    def test_long_folded_description_fails(self) -> None:
        body = "\n".join("  " + "word " * 20 for _ in range(12))
        self.write(".agents/skills/sample/SKILL.md", "---\nname: sample\ndescription: >-\n" + body + "\n---\n")

        self.assertProblem(".agents/skills/sample/SKILL.md:3", "limit 1024")

    def test_folded_and_quoted_descriptions_pass(self) -> None:
        folded = "---\nname: sample\ndescription: >-\n  Does one thing.\n  Use when needed.\nmetadata:\n  a: b\n---\n"
        self.write(".agents/skills/sample/SKILL.md", folded)
        self.write(".agents/skills/other/SKILL.md", "---\nname: 'other'\ndescription: \"Use when.\"\n---\n")

        self.assertClean()

    def test_unknown_key_fails(self) -> None:
        self.write(
            ".agents/skills/sample/SKILL.md", SKILL.format(name="sample").replace("---\n\n", "version: 1\n---\n\n")
        )

        self.assertProblem(".agents/skills/sample/SKILL.md", "unknown SKILL.md frontmatter key 'version'")

    def test_more_than_500_lines_fails(self) -> None:
        self.write(".agents/skills/sample/SKILL.md", SKILL.format(name="sample") + "line\n" * 500)

        self.assertProblem(".agents/skills/sample/SKILL.md", "limit 500")

    def test_missing_frontmatter_fails(self) -> None:
        self.write(".agents/skills/sample/SKILL.md", "# Sample\n")

        self.assertProblem(".agents/skills/sample/SKILL.md", "needs YAML frontmatter")


class TemplateTest(TreeTest):
    """The templates in assets/ pass the checker once their placeholders are filled in."""

    cases = {
        "adr.md": "docs/adr/0001-follow-j2k-parity.md",
        "spec.md": "docs/product-specs/library.md",
        "exec-plan.md": "docs/exec-plans/active/2026-12-18-pr1-parity.md",
        "rule.md": "docs/rules/testing.md",
        "runbook.md": "docs/runbooks/device-testing.md",
        "reference.md": "docs/references/performance.md",
    }

    def test_every_template_passes_when_filled_in(self) -> None:
        for template, path in self.cases.items():
            with self.subTest(template=template):
                text = (ASSETS / template).read_text(encoding="utf-8")
                stem = Path(path).stem
                self.write(path, text.replace("<file-name>", stem).replace("YYYY-MM-DD", DATE))

                self.assertEqual([], [problem for problem in self.problems() if problem.startswith(path)])

    def test_every_template_is_tested(self) -> None:
        self.assertEqual(sorted(self.cases), sorted(path.name for path in ASSETS.glob("*.md")))


class GitModeTest(unittest.TestCase):
    def test_git_mode_skips_ignored_files(self) -> None:
        if shutil.which("git") is None:
            self.skipTest("git is not installed")

        root = Path(tempfile.mkdtemp(prefix="check-docs-git-"))
        self.addCleanup(shutil.rmtree, root)
        (root / "AGENTS.md").write_text(AGENTS, encoding="utf-8")
        (root / ".gitignore").write_text(".agents/docs/\n", encoding="utf-8")
        (root / ".agents/docs").mkdir(parents=True)
        (root / ".agents/docs/Journal_Private.md").write_text("private\n", encoding="utf-8")

        if subprocess.run(["git", "init", "-q", str(root)], capture_output=True).returncode != 0:
            self.skipTest("git init failed")

        self.assertEqual([], [str(problem) for problem in check_docs.Checker(root, use_git=True).run()])


if __name__ == "__main__":
    unittest.main()
