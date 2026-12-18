#!/usr/bin/env python3
"""Check the docs and agents contract of this repository.

Prints one line per problem as ``path:line: message`` and exits 1 when it finds any, 0 when the
tree is clean and 2 on a usage error. Standard library only, so it runs on any machine with
Python 3.8 or newer, before Gradle or any other tool.
"""

from __future__ import annotations

import argparse
import datetime
import ipaddress
import os
import re
import subprocess
import sys
from pathlib import Path, PurePosixPath
from typing import Iterable
from urllib.parse import unquote

AGENTS_MAX_LINES = 150
AGENTS_MAX_BYTES = 8192
SKILL_MAX_LINES = 500
SKILL_NAME_MAX = 64
SKILL_DESCRIPTION_MAX = 1024

DOC_TYPES = ("rule", "spec", "adr", "plan", "runbook", "reference")
DOC_STATUSES = ("draft", "active", "accepted", "deprecated", "superseded")
DOC_REQUIRED_KEYS = ("id", "type", "status", "scope", "updated")
ADR_KEYS = ("supersedes", "superseded_by")
SKILL_KEYS = ("name", "description", "license", "compatibility", "metadata", "allowed-tools")

DOCS_TOP_DIRS = (
    "rules",
    "product-specs",
    "adr",
    "exec-plans",
    "runbooks",
    "references",
    "generated",
)
EXEC_PLAN_DIRS = ("active", "completed")
SKILL_DIRS = ("scripts", "references", "assets")

SPEC_SECTIONS = ("Behavior", "Edge cases", "Acceptance criteria", "Differences from J2K")
PLAN_SECTIONS = ("Objective", "Context", "Steps", "Next step", "Verification")

# Agent files of one vendor's harness. The repository keeps AGENTS.md and .agents/ instead.
VENDOR_FILES = (
    "CLAUDE.md",
    "GEMINI.md",
    ".cursorrules",
    ".windsurfrules",
    ".github/copilot-instructions.md",
)
VENDOR_DIRS = (".claude", ".gemini", ".cursor")
VENDOR_NAMES_ANYWHERE = ("CLAUDE.md", "GEMINI.md")
# Root files whose content moved into docs/. Plans go to docs/exec-plans, specs to docs/product-specs.
MOVED_ROOT_FILES = {
    "TODO.md": "docs/exec-plans/active/",
    "SPEC.md": "docs/product-specs/",
}

EXEMPT_NAMES = ("README.md", "SKILL.md", "AGENTS.md")
IGNORED_NAMES = (".gitkeep",)
PRUNED_DIRS = (".git", ".gradle", ".kotlin", ".idea", "build", "node_modules", "__pycache__")
BINARY_SUFFIXES = (
    ".png",
    ".jpg",
    ".jpeg",
    ".gif",
    ".webp",
    ".ico",
    ".bmp",
    ".pdf",
    ".zip",
    ".gz",
    ".jar",
    ".ttf",
    ".otf",
    ".woff",
    ".woff2",
    ".mp4",
    ".webm",
    ".pyc",
)

SLUG = re.compile(r"^[a-z0-9]+(?:-[a-z0-9]+)*$")
SCRIPT_STEM = re.compile(r"^[a-z0-9]+(?:[-_][a-z0-9]+)*$")
EXTENSION = re.compile(r"^\.[a-z0-9]+$")
ADR_NAME = re.compile(r"^\d{4}-[a-z0-9]+(?:-[a-z0-9]+)*\.md$")
ADR_ID = re.compile(r"^\d{4}-[a-z0-9]+(?:-[a-z0-9]+)*$")
PLAN_NAME = re.compile(r"^\d{4}-\d{2}-\d{2}-[a-z0-9]+(?:-[a-z0-9]+)*\.md$")
DATE = re.compile(r"^\d{4}-\d{2}-\d{2}$")
FLAT_LINE = re.compile(r"^([a-z_]+): (\S.*)$")
YAML_KEY = re.compile(r"^([A-Za-z0-9_-]+):(?:\s+(.*))?$")
HEADING = re.compile(r"^#{1,6}\s+(.+?)\s*#*\s*$")
FENCE = re.compile(r"^\s{0,3}(`{3,}|~{3,})")

UNIX_PATH = re.compile(r"(?<![A-Za-z0-9_.\-])/(?:home|Users|mnt|tmp)/")
# A drive letter after "^" or before "|" is a grep pattern such as ^e:\|, not a path.
WINDOWS_PATH = re.compile(r"(?<![A-Za-z0-9^])[A-Za-z]:[\\/](?![\\/|])")
IPV4 = re.compile(r"(?<![\d.])(\d{1,3})\.(\d{1,3})\.(\d{1,3})\.(\d{1,3})(?![\d]|\.\d)")
# Built from octets so this file does not hold the addresses it rejects.
LOCAL_NETWORKS = tuple(
    ipaddress.IPv4Network((bytes(octets), prefix))
    for octets, prefix in (
        ((10, 0, 0, 0), 8),
        ((172, 16, 0, 0), 12),
        ((192, 168, 0, 0), 16),
        ((127, 0, 0, 0), 8),
        ((169, 254, 0, 0), 16),
        ((100, 64, 0, 0), 10),
    )
)
# Each prefix must be followed by a token body, so a doc can still name the prefix itself.
SECRETS = (
    ("GitHub token", re.compile(r"\bgh[pousr]_[A-Za-z0-9_]{8,}")),
    ("GitHub fine-grained token", re.compile(r"\bgithub_pa[t]_[A-Za-z0-9_]{8,}")),
    ("AWS access key", re.compile(r"\bAKIA[0-9A-Z]{16}\b")),
    ("PEM block", re.compile(r"-{5}BEGIN [A-Z]")),
    ("Slack token", re.compile(r"\bxox[bp]-[A-Za-z0-9]")),
)

INLINE_LINK = re.compile(
    r"!?\[(?:[^\[\]]|\[[^\[\]]*\])*\]\(\s*(<[^>]*>|[^)\s]+)(?:\s+(?:\"[^\"]*\"|'[^']*'|\([^)]*\)))?\s*\)"
)
REFERENCE_LINK = re.compile(r"^\s{0,3}\[[^\]]+\]:\s*(<[^>]*>|\S+)")
SCHEME = re.compile(r"^[A-Za-z][A-Za-z0-9+.\-]*:")
INLINE_CODE = re.compile(r"(`+)(.+?)\1")


class Problem:
    def __init__(self, path: str, line: int, message: str) -> None:
        self.path = path
        self.line = line
        self.message = message

    def __str__(self) -> str:
        return f"{self.path}:{self.line}: {self.message}"

    def __repr__(self) -> str:
        return f"Problem({str(self)!r})"


class Checker:
    def __init__(self, root: Path, use_git: bool | None = None) -> None:
        self.root = root
        self.files = list_files(root, use_git)
        self.file_set = set(self.files)
        self.problems: list[Problem] = []

    def report(self, path: str, line: int, message: str) -> None:
        self.problems.append(Problem(path, line, message))

    def run(self) -> list[Problem]:
        self.check_vendor_files()
        self.check_agents_md()

        for path in self.files:
            if not in_scope(path):
                continue

            self.check_name(path)

            if is_binary(path):
                continue

            data = (self.root / path).read_bytes()
            text = self.check_encoding(path, data)

            if text is None:
                continue

            self.check_content(path, text)

            if path.endswith(".md"):
                self.check_links(path, text)

            if path.startswith("docs/") and path.endswith(".md"):
                self.check_doc_frontmatter(path, text)

            if is_skill_file(path):
                self.check_skill(path, text)

        self.check_docs_layout()
        self.check_skills_layout()
        self.problems.sort(key=lambda problem: (problem.path, problem.line, problem.message))

        return self.problems

    def check_vendor_files(self) -> None:
        for path in self.files:
            parts = path.split("/")

            if path in VENDOR_FILES or parts[0] in VENDOR_DIRS:
                self.report(path, 1, "vendor harness file; keep agent rules in AGENTS.md and .agents/")
            elif parts[-1] in VENDOR_NAMES_ANYWHERE:
                self.report(path, 1, "vendor harness file; use a nested AGENTS.md instead")
            elif path in MOVED_ROOT_FILES:
                self.report(path, 1, f"root {path} is retired; its content lives in {MOVED_ROOT_FILES[path]}")

    def check_agents_md(self) -> None:
        if "AGENTS.md" not in self.file_set:
            self.report("AGENTS.md", 1, "missing root AGENTS.md")

            return

        data = (self.root / "AGENTS.md").read_bytes()
        lines = data.decode("utf-8", errors="replace").splitlines()

        if len(lines) > AGENTS_MAX_LINES:
            self.report(
                "AGENTS.md",
                AGENTS_MAX_LINES + 1,
                f"AGENTS.md has {len(lines)} lines, limit {AGENTS_MAX_LINES}",
            )

        if len(data) > AGENTS_MAX_BYTES:
            self.report("AGENTS.md", 1, f"AGENTS.md has {len(data)} bytes, limit {AGENTS_MAX_BYTES}")

    def check_name(self, path: str) -> None:
        parts = path.split("/")
        name = parts[-1]

        if parts[0] not in ("docs", ".agents"):
            return

        for directory in parts[1:-1]:
            if not SLUG.match(directory):
                self.report(path, 1, f"folder name '{directory}' must use lowercase letters, digits and hyphens")

                return

        if name in IGNORED_NAMES or name in EXEMPT_NAMES or is_binary(path):
            return

        stem, suffix = split_name(name)
        in_scripts = len(parts) >= 5 and parts[:2] == [".agents", "skills"] and parts[3] == "scripts"
        free_suffix = len(parts) >= 5 and parts[:2] == [".agents", "skills"] and parts[3] in ("scripts", "assets")
        stem_pattern = SCRIPT_STEM if in_scripts else SLUG

        if not stem_pattern.match(stem):
            allowed = (
                "lowercase letters, digits, hyphens and underscores"
                if in_scripts
                else "lowercase letters, digits and hyphens"
            )
            self.report(path, 1, f"file name '{name}' must use {allowed}")
        elif free_suffix and not EXTENSION.match(suffix):
            self.report(path, 1, f"file name '{name}' needs a lowercase extension")
        elif not free_suffix and suffix != ".md":
            self.report(path, 1, f"file '{name}' must be Markdown (.md) or a binary asset")

        if len(parts) == 3 and parts[:2] == ["docs", "adr"] and not ADR_NAME.match(name):
            self.report(path, 1, "ADR name must be NNNN-verb-slug.md")

        if len(parts) == 4 and parts[:2] == ["docs", "exec-plans"] and parts[2] in EXEC_PLAN_DIRS:
            if not PLAN_NAME.match(name):
                self.report(path, 1, "plan name must be YYYY-MM-DD-slug.md")

    def check_encoding(self, path: str, data: bytes) -> str | None:
        if data.startswith(b"\xef\xbb\xbf"):
            self.report(path, 1, "UTF-8 byte order mark")
            data = data[3:]

        try:
            text = data.decode("utf-8")
        except UnicodeDecodeError as error:
            line = data[: error.start].count(b"\n") + 1
            self.report(path, line, "not valid UTF-8")

            return None

        for number, line in enumerate(text.split("\n"), start=1):
            if "\r" in line:
                self.report(path, number, "CRLF or CR line ending; use LF")

                break

        return text

    def check_content(self, path: str, text: str) -> None:
        for number, line in enumerate(text.split("\n"), start=1):
            for match in UNIX_PATH.finditer(line):
                if not inside_web_url(line, match.start()):
                    self.report(
                        path,
                        number,
                        f"absolute OS path '{match.group(0)}'; use a repo-relative path or a placeholder",
                    )

            for match in WINDOWS_PATH.finditer(line):
                if not inside_web_url(line, match.start()):
                    self.report(
                        path,
                        number,
                        f"absolute Windows path '{match.group(0)}'; use a repo-relative path or a placeholder",
                    )

            for match in IPV4.finditer(line):
                if is_local_ip(match.group(0)):
                    self.report(
                        path,
                        number,
                        f"local or private IP address '{match.group(0)}'; use a placeholder such as <phone-ip>",
                    )

            for label, pattern in SECRETS:
                if pattern.search(line):
                    self.report(path, number, f"looks like a secret ({label})")

    def check_links(self, path: str, text: str) -> None:
        base = PurePosixPath(path).parent

        for number, line in markdown_lines(text):
            targets = [match.group(1) for match in INLINE_LINK.finditer(line)]
            reference = REFERENCE_LINK.match(line)

            if reference:
                targets.append(reference.group(1))

            for target in targets:
                problem = self.link_problem(base, target)

                if problem:
                    self.report(path, number, problem)

    def link_problem(self, base: PurePosixPath, raw: str) -> str | None:
        target = raw[1:-1].strip() if raw.startswith("<") and raw.endswith(">") else raw

        if not target or target.startswith("#") or SCHEME.match(target) or target.startswith("//"):
            return None

        target = unquote(target.split("#", 1)[0].split("?", 1)[0])

        if not target:
            return None

        joined = PurePosixPath(target.lstrip("/")) if target.startswith("/") else base / target
        resolved = normalize(joined)

        if resolved is None:
            return f"link '{raw}' points outside the repository"

        if not (self.root / resolved).exists():
            return f"broken link '{raw}'"

        return None

    def check_doc_frontmatter(self, path: str, text: str) -> None:
        parts = path.split("/")

        if path == "docs/README.md" or parts[1] == "generated":
            return

        fields = self.parse_flat_frontmatter(path, text)

        if fields is None:
            return

        stem = parts[-1][: -len(".md")]
        is_adr_path = parts[1] == "adr"

        for key in DOC_REQUIRED_KEYS:
            if key not in fields:
                self.report(path, 1, f"frontmatter is missing '{key}'")

        allowed = DOC_REQUIRED_KEYS + (ADR_KEYS if is_adr_path or fields.get("type", ("", 0))[0] == "adr" else ())

        for key, (_value, line) in fields.items():
            if key not in allowed:
                self.report(path, line, f"unknown frontmatter key '{key}'")

        def value_of(key: str) -> tuple[str | None, int]:
            value, line = fields.get(key, (None, 1))

            return value, line

        doc_id, line = value_of("id")

        if doc_id is not None and doc_id != stem:
            self.report(path, line, f"id '{doc_id}' must equal the file name '{stem}'")

        doc_type, line = value_of("type")

        if doc_type is not None and doc_type not in DOC_TYPES:
            self.report(path, line, "type '{}' must be one of {}".format(doc_type, ", ".join(DOC_TYPES)))

        status, line = value_of("status")

        if status is not None and status not in DOC_STATUSES:
            self.report(path, line, "status '{}' must be one of {}".format(status, ", ".join(DOC_STATUSES)))

        scope, line = value_of("scope")

        if scope is not None and scope != "repo":
            self.check_scope(path, line, scope)

        updated, line = value_of("updated")

        if updated is not None and not valid_date(updated):
            self.report(path, line, f"updated '{updated}' must be a date YYYY-MM-DD")

        if is_adr_path and doc_type is not None and doc_type != "adr":
            self.report(path, value_of("type")[1], "files in docs/adr must have type adr")

        if doc_type == "adr":
            if not is_adr_path:
                self.report(path, value_of("type")[1], "type adr belongs in docs/adr")

            self.check_adr_links(path, fields, status)

        if doc_type == "spec":
            self.check_sections(path, text, SPEC_SECTIONS)

        if doc_type == "plan" and len(parts) == 4 and parts[1] == "exec-plans" and parts[2] in EXEC_PLAN_DIRS:
            self.check_sections(path, text, PLAN_SECTIONS)

    def parse_flat_frontmatter(self, path: str, text: str) -> dict[str, tuple[str, int]] | None:
        lines = text.split("\n")

        if not lines or lines[0] != "---":
            self.report(path, 1, "missing frontmatter; start the file with '---'")

            return None

        fields: dict[str, tuple[str, int]] = {}

        for index in range(1, len(lines)):
            line = lines[index]
            number = index + 1

            if line == "---":
                return fields

            match = FLAT_LINE.match(line)

            if not match:
                self.report(path, number, "frontmatter must be flat 'key: value' lines")

                continue

            key, value = match.group(1), match.group(2).strip()

            if key in fields:
                self.report(path, number, f"duplicate frontmatter key '{key}'")

            fields[key] = (value, number)

        self.report(path, 1, "frontmatter is not closed with '---'")

        return None

    def check_scope(self, path: str, line: int, scope: str) -> None:
        cleaned = scope.rstrip("/")
        resolved = normalize(PurePosixPath(cleaned))

        if not cleaned or scope.startswith("/") or resolved is None or str(resolved) != cleaned:
            self.report(path, line, f"scope '{scope}' must be 'repo' or a relative path prefix")
        elif not (self.root / cleaned).exists():
            self.report(path, line, f"scope '{scope}' is not a path in the repository")

    def check_adr_links(self, path: str, fields: dict[str, tuple[str, int]], status: str | None) -> None:
        for key in ADR_KEYS:
            if key not in fields:
                self.report(path, 1, f"ADR frontmatter is missing '{key}'")

                continue

            value, line = fields[key]

            if value == "none":
                continue

            if not ADR_ID.match(value):
                self.report(path, line, f"{key} '{value}' must be 'none' or an ADR id")
            elif f"docs/adr/{value}.md" not in self.file_set:
                self.report(path, line, f"{key} '{value}' names no ADR in docs/adr")

        superseded_by = fields.get("superseded_by", ("none", 1))[0]

        if superseded_by != "none" and status != "superseded":
            self.report(path, fields["superseded_by"][1], "an ADR with superseded_by must have status superseded")

    def check_sections(self, path: str, text: str, sections: Iterable[str]) -> None:
        headings = {heading.lower() for heading in markdown_headings(text)}

        for section in sections:
            if section.lower() not in headings:
                self.report(path, 1, f"missing section '{section}'")

    def check_skill(self, path: str, text: str) -> None:
        folder = path.split("/")[2]
        lines = text.split("\n")
        count = len(text.splitlines())

        if count > SKILL_MAX_LINES:
            self.report(path, SKILL_MAX_LINES + 1, f"SKILL.md has {count} lines, limit {SKILL_MAX_LINES}")

        if not lines or lines[0] != "---":
            self.report(path, 1, "SKILL.md needs YAML frontmatter with name and description")

            return

        try:
            end = lines.index("---", 1)
        except ValueError:
            self.report(path, 1, "frontmatter is not closed with '---'")

            return

        fields = parse_yaml_frontmatter(lines[1:end])

        for key, (_, line) in fields.items():
            if key not in SKILL_KEYS:
                self.report(path, line, f"unknown SKILL.md frontmatter key '{key}'")

        name, line = fields.get("name", (None, 1))

        if not name:
            self.report(path, line, "SKILL.md frontmatter is missing 'name'")
        elif name != folder:
            self.report(path, line, f"name '{name}' must equal the folder name '{folder}'")
        elif not SLUG.match(name) or len(name) > SKILL_NAME_MAX:
            self.report(
                path,
                line,
                f"name '{name}' must be lowercase letters, digits and hyphens, at most {SKILL_NAME_MAX}",
            )

        description, line = fields.get("description", (None, 1))

        if not description:
            self.report(path, line, "SKILL.md frontmatter is missing 'description'")
        elif len(description) > SKILL_DESCRIPTION_MAX:
            self.report(path, line, f"description has {len(description)} characters, limit {SKILL_DESCRIPTION_MAX}")

    def check_docs_layout(self) -> None:
        for path in self.files:
            parts = path.split("/")

            if parts[0] != "docs" or len(parts) < 2:
                continue

            if len(parts) == 2:
                if parts[1] not in ("README.md",) + IGNORED_NAMES:
                    self.report(
                        path, 1, "docs/ holds only README.md and the folders {}".format(", ".join(DOCS_TOP_DIRS))
                    )
            elif parts[1] not in DOCS_TOP_DIRS:
                self.report(
                    path, 1, "unknown docs folder '{}'; use one of {}".format(parts[1], ", ".join(DOCS_TOP_DIRS))
                )
            elif parts[1] == "exec-plans" and len(parts) > 3 and parts[2] not in EXEC_PLAN_DIRS:
                self.report(path, 1, "docs/exec-plans holds only active/, completed/ and loose plan files")

        if "docs/README.md" not in self.file_set and any(path.startswith("docs/") for path in self.files):
            self.report("docs/README.md", 1, "missing docs index docs/README.md")

    def check_skills_layout(self) -> None:
        skills = set()

        for path in self.files:
            parts = path.split("/")

            if parts[0] != ".agents":
                continue

            if len(parts) == 2 or parts[1] != "skills":
                self.report(path, 1, ".agents/ holds only skills/")

                continue

            if len(parts) == 3:
                if parts[2] not in ("README.md",) + IGNORED_NAMES:
                    self.report(path, 1, ".agents/skills/ holds only README.md and skill folders")

                continue

            skills.add(parts[2])

            if len(parts) == 4 and parts[3] != "SKILL.md" and parts[3] not in IGNORED_NAMES:
                self.report(path, 1, "a skill folder holds SKILL.md and the folders scripts/, references/, assets/")
            elif len(parts) > 4 and parts[3] not in SKILL_DIRS:
                self.report(path, 1, f"unknown skill folder '{parts[3]}'; use scripts/, references/ or assets/")

        for skill in sorted(skills):
            if f".agents/skills/{skill}/SKILL.md" not in self.file_set:
                self.report(f".agents/skills/{skill}/SKILL.md", 1, "skill folder without SKILL.md")


def in_scope(path: str) -> bool:
    return path == "AGENTS.md" or path.endswith("/AGENTS.md") or path.startswith((".agents/", "docs/"))


def is_skill_file(path: str) -> bool:
    parts = path.split("/")

    return len(parts) == 4 and parts[:2] == [".agents", "skills"] and parts[3] == "SKILL.md"


def is_binary(path: str) -> bool:
    return PurePosixPath(path).suffix.lower() in BINARY_SUFFIXES


def split_name(name: str) -> tuple[str, str]:
    dot = name.rfind(".")

    if dot <= 0:
        return name, ""

    return name[:dot], name[dot:]


def normalize(path: PurePosixPath) -> PurePosixPath | None:
    parts: list[str] = []

    for part in path.parts:
        if part in ("", "."):
            continue

        if part == "..":
            if not parts:
                return None

            parts.pop()
        else:
            parts.append(part)

    return PurePosixPath(*parts) if parts else PurePosixPath(".")


def valid_date(value: str) -> bool:
    if not DATE.match(value):
        return False

    try:
        datetime.date(int(value[0:4]), int(value[5:7]), int(value[8:10]))
    except ValueError:
        return False

    return True


def is_local_ip(value: str) -> bool:
    try:
        address = ipaddress.ip_address(value)
    except ValueError:
        return False

    return any(address in network for network in LOCAL_NETWORKS)


def inside_web_url(line: str, index: int) -> bool:
    start = index

    while start > 0 and not line[start - 1].isspace() and line[start - 1] not in "(<\"'`[":
        start -= 1

    token = line[start:index]
    scheme = token.find("://")

    return scheme > 0 and not token[:scheme].lower().endswith("file")


def markdown_lines(text: str) -> Iterable[tuple[int, str]]:
    """Yields the lines outside fenced code blocks, with inline code removed."""
    fence: str | None = None

    for number, line in enumerate(text.split("\n"), start=1):
        match = FENCE.match(line)

        if fence is not None:
            if match and match.group(1)[0] == fence[0] and len(match.group(1)) >= len(fence):
                fence = None

            continue

        if match:
            fence = match.group(1)

            continue

        yield number, INLINE_CODE.sub("", line)


def markdown_headings(text: str) -> Iterable[str]:
    for _, line in markdown_lines(text):
        match = HEADING.match(line)

        if match:
            yield match.group(1).strip()


def parse_yaml_frontmatter(lines: list[str]) -> dict[str, tuple[str, int]]:
    """Reads top-level scalars, block scalars (> and |) and skips nested maps and lists."""
    fields: dict[str, tuple[str, int]] = {}
    index = 0

    while index < len(lines):
        line = lines[index]
        match = YAML_KEY.match(line)
        index += 1

        if not match:
            continue

        key, value = match.group(1), (match.group(2) or "").strip()
        number = index + 1
        block: list[str] = []

        while index < len(lines) and (not lines[index].strip() or lines[index][:1] in (" ", "\t")):
            block.append(lines[index].strip())
            index += 1

        if value[:1] in (">", "|"):
            separator = "\n" if value[0] == "|" else " "
            value = separator.join(part for part in block if part)
        elif value[:1] in ("'", '"') and value[-1:] == value[:1] and len(value) >= 2:
            value = value[1:-1]

        fields[key] = (value, number)

    return fields


def list_files(root: Path, use_git: bool | None) -> list[str]:
    files = git_files(root) if use_git is not False else None

    if files is None:
        if use_git:
            raise SystemExit(f"check_docs: {root} is not the top of a git work tree")

        files = walk_files(root)

    return sorted(path for path in files if not pruned(path) and os.path.lexists(root / path))


def git_files(root: Path) -> list[str] | None:
    try:
        top = subprocess.run(
            ["git", "-C", str(root), "rev-parse", "--show-toplevel"],
            capture_output=True,
            check=True,
            text=True,
        ).stdout.strip()

        if Path(top).resolve() != root.resolve():
            return None

        listed = subprocess.run(
            ["git", "-C", str(root), "ls-files", "-z", "--cached", "--others", "--exclude-standard"],
            capture_output=True,
            check=True,
        ).stdout
    except (OSError, subprocess.CalledProcessError):
        return None

    return sorted({path for path in listed.decode("utf-8", errors="replace").split("\0") if path})


def walk_files(root: Path) -> list[str]:
    files: list[str] = []

    for directory, folders, names in os.walk(root):
        folders[:] = [folder for folder in folders if folder not in PRUNED_DIRS]
        relative = Path(directory).relative_to(root)

        for name in names:
            files.append((relative / name).as_posix())

        for folder in folders:
            if os.path.islink(os.path.join(directory, folder)):
                files.append((relative / folder).as_posix())

    return files


def pruned(path: str) -> bool:
    return any(part in PRUNED_DIRS for part in path.split("/")[:-1]) or path.endswith(".pyc")


def main(argv: list[str] | None = None) -> int:
    parser = argparse.ArgumentParser(description="Check the docs and agents contract.")
    parser.add_argument("--root", type=Path, default=Path.cwd(), help="repository root (default: current folder)")
    parser.add_argument("--no-git", action="store_true", help="walk the folder instead of asking git for files")
    arguments = parser.parse_args(argv)
    root = arguments.root.resolve()

    if not root.is_dir():
        parser.error(f"{root} is not a folder")

    problems = Checker(root, use_git=False if arguments.no_git else None).run()

    for problem in problems:
        print(problem)

    return 1 if problems else 0


if __name__ == "__main__":
    sys.exit(main())
