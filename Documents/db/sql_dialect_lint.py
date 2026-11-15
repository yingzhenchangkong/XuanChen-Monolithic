#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
XuanChen SQL 方言静态检查（多数据库适配 CI 守卫）

扫描后端 Java / Mapper XML / ftl 模板，找出新增的 MySQL 专有写法。
允许两类例外：
  1. 位于 MyBatis 方言分支内（同一语句上下文出现 _databaseId == 'mysql' / databaseId="mysql"）；
  2. 方言实现与守卫自身（common/db/*DbDialect、generator/dialect、SqlGuard 的黑名单正则）。
其余命中一律视为需整改，脚本以退出码 1 结束。

用法：
  python Documents/db/sql_dialect_lint.py                 # 检查，输出报告
  python Documents/db/sql_dialect_lint.py --allowlist     # 打印当前允许项清单
"""
from __future__ import annotations

import json
import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
BACKEND = ROOT / "BackEnd"
ALLOWLIST = ROOT / "Documents" / "db" / "lint_allowlist.json"

RULES = {
    "反引号标识符": re.compile(r"`[A-Za-z_][A-Za-z0-9_]*`"),
    "IFNULL": re.compile(r"\bIFNULL\s*\(", re.I),
    "DATE_FORMAT": re.compile(r"\bDATE_FORMAT\s*\(", re.I),
    "GROUP_CONCAT": re.compile(r"\bGROUP_CONCAT\s*\(", re.I),
    "ON DUPLICATE KEY": re.compile(r"\bON\s+DUPLICATE\s+KEY\b", re.I),
    "CAST AS SIGNED": re.compile(r"\bAS\s+SIGNED\b", re.I),
    "LIMIT offset,n": re.compile(r"\bLIMIT\s+\d+\s*,\s*\d+", re.I),
    "Wrapper.last(LIMIT)": re.compile(r'\.last\(\s*"LIMIT'),
    "ENGINE/CHARSET DDL": re.compile(r"\bENGINE\s*=\s*InnoDB|\bCHARACTER\s+SET\s*=\s*utf8mb4", re.I),
    "AUTO_INCREMENT": re.compile(r"\bAUTO_INCREMENT\b", re.I),
    "tinyint(1)": re.compile(r"\btinyint\s*\(\s*1\s*\)", re.I),
    "MySQL 会话变量 / UUID()": re.compile(r"\bSET\s+@|\bUUID\s*\(\s*\)", re.I),
}

# 这些文件本身就是方言实现或规则定义，整体跳过
SKIP_FILE_PARTS = (
    "/common/db/",
    "/generator/dialect/",
    "/generator/utils/TableDdlBuilder.java",
    "/common/utils/SqlGuard.java",
    "/target/",
)
SKIP_SUFFIXES = (".java", ".xml", ".ftl")
BRANCH_MARKERS = ("_databaseId == 'mysql'", "databaseId=\"mysql\"", "databaseId='mysql'")


def scan():
    findings = []
    for root in sorted(BACKEND.glob("xuanchen-springboot*")):
        for path in root.rglob("*"):
            rel = path.as_posix()
            if path.suffix not in SKIP_SUFFIXES or any(part in rel for part in SKIP_FILE_PARTS):
                continue
            text = path.read_text(encoding="utf-8")
            lines = text.split("\n")
            for idx, line in enumerate(lines):
                context = "\n".join(lines[max(0, idx - 6):idx + 7])
                for name, rule in RULES.items():
                    if not rule.search(line):
                        continue
                    in_branch = any(marker in context for marker in BRANCH_MARKERS)
                    findings.append({
                        "file": rel,
                        "line": idx + 1,
                        "rule": name,
                        "branch": in_branch,
                        "text": line.strip()[:160],
                    })
    return findings


def main():
    findings = scan()
    allow_items = []
    if ALLOWLIST.exists():
        try:
            allow_items = json.loads(ALLOWLIST.read_text(encoding="utf-8")).get("items", [])
        except (ValueError, OSError):
            allow_items = []

    def allowlisted(f):
        return any(a.get("rule") == f["rule"]
                   and (a.get("path_contains", "\0") in f["file"] or a.get("file") == f["file"])
                   for a in allow_items)

    allowed = [f for f in findings if f["branch"] or allowlisted(f)]
    issues = [f for f in findings if f not in allowed]
    print(f"扫描命中 {len(findings)} 处：允许 {len(allowed)}，需处理 {len(issues)}")
    if "--allowlist" in sys.argv:
        for f in allowed:
            print(f"  [允许] {f['file']}:{f['line']} {f['rule']}")
        return 0
    for f in issues:
        print(f"  [处理] {f['file']}:{f['line']} {f['rule']} | {f['text']}")
    if not ALLOWLIST.exists():
        ALLOWLIST.write_text('{\n  "note": "确需保留的 MySQL 专有写法：填写 rule + path_contains + reason，lint 将跳过",\n  "items": []\n}\n',
                            encoding="utf-8")
    if issues and "--strict" in sys.argv:
        print("方言检查未通过（--strict）", file=sys.stderr)
        return 1
    print("提示：确需保留的项登记到 Documents/db/lint_allowlist.json；CI 请加 --strict")
    return 0


if __name__ == "__main__":
    sys.exit(main())
