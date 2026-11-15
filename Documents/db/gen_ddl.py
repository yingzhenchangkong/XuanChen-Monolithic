#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
XuanChen 多数据库 DDL 生成器（schema 单一真源）

输入：Documents/xuanchen-monolithic.sql（Navicat MySQL 8 全库导出，唯一的人工维护源）
输出：
  Documents/db/schema.json                 结构化 schema（可人工修订的第二真源）
  Documents/db/{mysql,postgresql,dm}/V1__init.sql   三库建表脚本
  Documents/db/{mysql,postgresql,dm}/V1__seed.sql   带列名的初始化数据脚本

用法（在本脚本所在目录或仓库根目录执行）：
  python Documents/db/gen_ddl.py            # 从主 dump 重新解析并覆盖 schema.json
  python Documents/db/gen_ddl.py --from-schema   # 只按已有 schema.json 重新生成 SQL

设计要点：
  1. 三库脚本由同一份 schema 生成，禁止手工改生成的 SQL；
  2. INSERT 一律补列名，避免列顺序漂移；
  3. MySQL 字符串字面量里的反斜杠转义（Navicat 导出的 \" \\ \\n 等）
     解码后按标准 SQL 重新编码（只把 ' 变成 ''），PG/达梦才能读到正确内容；
  4. json 列统一映射为 MySQL longtext / PG text / DM CLOB：实体侧都是 String，
     业务层自行解析 JSON，用 text/CLOB 可避开 jsonb 的 JDBC 绑定差异；
  5. tinyint(1) 统一映射为 PG smallint / DM NUMBER(1)，保持 0/1 语义，
     不用 boolean，避免与 WHERE del_flag = 0 及 sb3(Integer)/sb4(Boolean) 冲突；
  6. 达梦未加引号的标识符折叠为大写，因此 DM 脚本统一大写裸标识符；
     PG 用小写裸标识符；MySQL 用反引号小写标识符。
"""
from __future__ import annotations

import argparse
import json
import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
DUMP = ROOT / "Documents" / "xuanchen-monolithic.sql"
OUT = ROOT / "Documents" / "db"
VENDORS = ("mysql", "postgresql", "dm")

# 需要加引号的列名：项目里已确认与 PG / 达梦关键字或函数名冲突
SPECIAL_COLUMNS = {"offset", "scale", "lag", "date", "type", "level", "user", "order", "key", "value", "desc"}

CREATE_RE = re.compile(
    r"CREATE TABLE `([^`]+)`\s*\((.*?)\)\s*ENGINE[^;]*COMMENT\s*=\s*'((?:[^']|'')*)'[^;]*;",
    re.S,
)
CREATE_RE_NO_COMMENT = re.compile(r"CREATE TABLE `([^`]+)`\s*\((.*?)\)\s*ENGINE[^;]*;", re.S)
INSERT_HEAD_RE = re.compile(r"INSERT INTO `([^`]+)`\s*(?:\(([^)]*)\)\s*)?VALUES\s*\(")
COL_RE = re.compile(r"^`([^`]+)`\s+([A-Za-z]+(?:\s*\([^)]*\))?)\s*(.*)$", re.S)
COMMENT_RE = re.compile(r"COMMENT\s+'((?:[^']|'')*)'")
DEFAULT_RE = re.compile(r"DEFAULT\s+('(?:[^'\\]|\\.|'')*'|[^,\s]+)", re.S)
INDEX_RE = re.compile(r"^(UNIQUE\s+INDEX|INDEX|KEY)\s+`([^`]+)`\s*\((.*?)\)", re.S)
PK_RE = re.compile(r"^PRIMARY KEY\s*\((.*?)\)", re.S)


def decode_comment(raw: str) -> str:
    """Navicat 注释里的 '' 与 \\' 还原成普通字符串"""
    return raw.replace("''", "'").replace("\\'", "'").replace("\\\\", "\\")


def decode_mysql_string(body: str) -> str:
    """解码 MySQL 单引号字符串内容（不含外层引号），按 MySQL 转义规则"""
    out = []
    i = 0
    simple = {"0": "\0", "b": "\b", "n": "\n", "r": "\r", "t": "\t", "Z": "\x1a", "\\": "\\", "'": "'", '"': '"'}
    while i < len(body):
        ch = body[i]
        if ch == "'" and i + 1 < len(body) and body[i + 1] == "'":
            out.append("'")
            i += 2
            continue
        if ch == "\\" and i + 1 < len(body):
            nxt = body[i + 1]
            if nxt in ("%", "_"):
                out.append("\\" + nxt)  # LIKE 通配符转义，保留
            else:
                out.append(simple.get(nxt, nxt))
            i += 2
            continue
        out.append(ch)
        i += 1
    return "".join(out)


def sql_string(text: str) -> str:
    """标准 SQL 字符串字面量：只转义单引号，换行等字符原样保留"""
    return "'" + text.replace("'", "''") + "'"


def split_values(raw: str):
    """把 INSERT ... VALUES (...) 的括号内容按顶层逗号切成值列表"""
    values, buf = [], []
    in_str = False
    depth = 0
    i = 0
    while i < len(raw):
        ch = raw[i]
        if in_str:
            buf.append(ch)
            if ch == "'" and i + 1 < len(raw) and raw[i + 1] == "'":
                buf.append("'")
                i += 2
                continue
            if ch == "\\" and i + 1 < len(raw):
                buf.append(raw[i + 1])
                i += 2
                continue
            if ch == "'":
                in_str = False
            i += 1
            continue
        if ch == "'":
            in_str = True
            buf.append(ch)
        elif ch == "(":
            depth += 1
            buf.append(ch)
        elif ch == ")":
            depth -= 1
            buf.append(ch)
        elif ch == "," and depth == 0:
            values.append("".join(buf).strip())
            buf = []
        else:
            buf.append(ch)
        i += 1
    if buf:
        values.append("".join(buf).strip())
    return values


def normalize_value(value: str):
    """把 MySQL 值字面量转成标准 SQL 值字面量；返回 (sql, 是否发生转义转换)"""
    value = value.strip()
    if not value.startswith("'"):
        return value, False
    # 找到配对的结束单引号
    i, body = 1, []
    while i < len(value):
        ch = value[i]
        if ch == "'" and i + 1 < len(value) and value[i + 1] == "'":
            body.append("''")
            i += 2
            continue
        if ch == "\\" and i + 1 < len(value):
            body.append(value[i:i + 2])
            i += 2
            continue
        if ch == "'":
            break
        body.append(ch)
        i += 1
    raw = "".join(body)
    decoded = decode_mysql_string(raw)
    return sql_string(decoded), ("\\" in raw or "''" in raw)


def parse_dump(text: str):
    tables = []
    for match in CREATE_RE.finditer(text):
        name, body, comment = match.group(1), match.group(2), decode_comment(match.group(3))
        tables.append(parse_table(name, body, comment))
    if not tables:
        for match in CREATE_RE_NO_COMMENT.finditer(text):
            tables.append(parse_table(match.group(1), match.group(2), ""))
    if not tables:
        raise SystemExit("未解析到任何 CREATE TABLE，请检查主 dump 格式")

    inserts = []
    pos = 0
    while True:
        found = INSERT_HEAD_RE.search(text, pos)
        if not found:
            break
        start = found.end()
        depth, in_str, i = 1, False, start
        while i < len(text):
            ch = text[i]
            if in_str:
                if ch == "'" and i + 1 < len(text) and text[i + 1] == "'":
                    i += 2
                    continue
                if ch == "\\" and i + 1 < len(text):
                    i += 2
                    continue
                if ch == "'":
                    in_str = False
                i += 1
                continue
            if ch == "'":
                in_str = True
            elif ch == "(":
                depth += 1
            elif ch == ")":
                depth -= 1
                if depth == 0:
                    break
            i += 1
        explicit = found.group(2)
        columns = None
        if explicit:
            columns = [x.strip().strip("`") for x in explicit.split(",")]
        inserts.append((found.group(1), columns, split_values(text[start:i])))
        pos = i + 1
    return tables, inserts


def parse_table(name: str, body: str, comment: str):
    columns, indexes, primary = [], [], []
    for line in body.split("\n"):
        line = line.strip().rstrip(",")
        if not line:
            continue
        pk = PK_RE.match(line)
        if pk:
            primary = [x.strip().strip("`") for x in pk.group(1).split(",")]
            continue
        idx = INDEX_RE.match(line)
        if idx:
            cols = [x.strip().replace(" ASC", "").replace(" DESC", "").strip().strip("`")
                    for x in idx.group(3).split(",")]
            indexes.append({"name": idx.group(2), "unique": idx.group(1).startswith("UNIQUE"), "columns": cols})
            continue
        col = COL_RE.match(line)
        if not col:
            continue
        col_name, col_type, rest = col.group(1), re.sub(r"\s+", "", col.group(2)), col.group(3)
        rest = re.sub(r"CHARACTER SET\s+\S+\s*", "", rest)
        rest = re.sub(r"COLLATE\s+\S+\s*", "", rest)
        cm = COMMENT_RE.search(rest)
        col_comment = decode_comment(cm.group(1)) if cm else ""
        dm = DEFAULT_RE.search(rest)
        default = dm.group(1) if dm else None
        columns.append({
            "name": col_name,
            "type": col_type.lower(),
            "nullable": "NOT NULL" not in rest.upper(),
            "default": default,
            "comment": col_comment,
        })
    return {"name": name, "comment": comment, "columns": columns, "primaryKey": primary, "indexes": indexes}


def map_type(mysql_type: str, vendor: str) -> str:
    m = re.match(r"^([a-z]+)(?:\(([^)]*)\))?", mysql_type)
    base, params = m.group(1), (m.group(2) or "").replace(" ", "")
    if base == "varchar":
        n = params or "255"
        return {"mysql": f"varchar({n})", "postgresql": f"varchar({n})", "dm": f"VARCHAR2({n})"}[vendor]
    if base == "char":
        return {"mysql": f"char({params or 1})", "postgresql": f"char({params or 1})", "dm": f"CHAR({params or 1})"}[vendor]
    if base in ("tinyint", "smallint", "mediumint"):
        return {"mysql": "tinyint(1)" if base == "tinyint" else base,
                "postgresql": "smallint", "dm": "NUMBER(1)" if base == "tinyint" else "INT"}[vendor]
    if base in ("int", "integer"):
        return {"mysql": "int", "postgresql": "integer", "dm": "INT"}[vendor]
    if base == "bigint":
        return {"mysql": "bigint", "postgresql": "bigint", "dm": "BIGINT"}[vendor]
    if base in ("decimal", "numeric"):
        return {"mysql": f"decimal({params})", "postgresql": f"numeric({params})", "dm": f"NUMBER({params})"}[vendor]
    if base == "float":
        return {"mysql": "float", "postgresql": "real", "dm": "FLOAT"}[vendor]
    if base == "double":
        return {"mysql": "double", "postgresql": "double precision", "dm": "DOUBLE"}[vendor]
    if base in ("text", "mediumtext", "longtext"):
        return {"mysql": "longtext", "postgresql": "text", "dm": "CLOB"}[vendor]
    if base == "json":
        # 实体侧是 String、业务层解析 JSON；统一长文本，避开 jsonb 绑定差异
        return {"mysql": "longtext", "postgresql": "text", "dm": "CLOB"}[vendor]
    if base in ("blob", "mediumblob", "longblob", "binary", "varbinary"):
        return {"mysql": "longblob", "postgresql": "bytea", "dm": "BLOB"}[vendor]
    if base in ("datetime", "timestamp"):
        return {"mysql": "datetime", "postgresql": "timestamp", "dm": "TIMESTAMP"}[vendor]
    if base == "date":
        return {"mysql": "date", "postgresql": "date", "dm": "DATE"}[vendor]
    if base == "time":
        return {"mysql": "time", "postgresql": "time", "dm": "TIME"}[vendor]
    return mysql_type


def identifier(name: str, vendor: str) -> str:
    if vendor == "mysql":
        return "`" + name + "`"
    if vendor == "postgresql":
        return '"' + name + '"' if name in SPECIAL_COLUMNS else name
    if vendor == "dm":
        return '"' + name + '"' if name in SPECIAL_COLUMNS else name.upper()
    raise ValueError(vendor)


def default_expr(default, vendor: str):
    if default is None:
        return ""
    value = default.strip()
    upper = value.upper()
    if upper == "NULL":
        return " DEFAULT NULL"
    if upper in ("CURRENT_TIMESTAMP", "CURRENT_TIMESTAMP()", "NOW()"):
        return " DEFAULT CURRENT_TIMESTAMP"
    if value.startswith("'"):
        body = value[1:value.rfind("'")]
        return " DEFAULT " + sql_string(decode_mysql_string(body))
    return " DEFAULT " + value


def emit_init(tables, vendor: str) -> str:
    lines = [
        "-- XuanChen 初始化脚本（由 Documents/db/gen_ddl.py 生成，请勿手工修改）",
        f"-- 目标数据库：{vendor}  |  表数量：{len(tables)}",
        "-- 说明：主键为应用层雪花 ID（varchar(32)），不使用自增/序列；",
        "--       时间由应用层写入；json/长文本统一映射为长文本类型。",
        "",
    ]
    for table in tables:
        t = identifier(table["name"], vendor)
        defs = []
        for col in table["columns"]:
            c = identifier(col["name"], vendor)
            expr = c + " " + map_type(col["type"], vendor)
            expr += " NULL" if col["nullable"] else " NOT NULL"
            expr += default_expr(col["default"], vendor)
            if vendor == "mysql" and col["comment"]:
                expr += " COMMENT " + sql_string(col["comment"])
            defs.append(expr)
        if table["primaryKey"]:
            defs.append("PRIMARY KEY (" + ", ".join(identifier(c, vendor) for c in table["primaryKey"]) + ")")
        lines.append("CREATE TABLE " + t + " (")
        lines.append("  " + ",\n  ".join(defs))
        if vendor == "mysql":
            lines.append(") ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = " + sql_string(table["comment"]) + ";")
        else:
            lines.append(");")
        if vendor != "mysql":
            if table["comment"]:
                lines.append("COMMENT ON TABLE " + t + " IS " + sql_string(table["comment"]) + ";")
            for col in table["columns"]:
                if col["comment"]:
                    lines.append("COMMENT ON COLUMN " + t + "." + identifier(col["name"], vendor)
                                 + " IS " + sql_string(col["comment"]) + ";")
        for idx in table["indexes"]:
            name = idx["name"] if vendor != "dm" else idx["name"].upper()
            cols = ", ".join(identifier(c, vendor) for c in idx["columns"])
            lines.append(("CREATE UNIQUE INDEX " if idx["unique"] else "CREATE INDEX ")
                         + name + " ON " + t + " (" + cols + ");")
        lines.append("")
    return "\n".join(lines)


def emit_seed(tables, inserts, vendor: str):
    by_name = {t["name"]: t for t in tables}
    lines = [
        "-- XuanChen 初始化数据（由 Documents/db/gen_ddl.py 生成，请勿手工修改）",
        f"-- 目标数据库：{vendor}  |  INSERT 条数：{len(inserts)}",
        "-- 所有 INSERT 均显式列出列名；MySQL 反斜杠转义已转换为标准 SQL 字面量。",
        "",
    ]
    converted = 0
    skipped = []
    fixes = []
    for name, explicit_cols, raw_values in inserts:
        values = list(raw_values)  # 不修改解析结果，保证三个 vendor 看到同一份原始数据
        table = by_name.get(name)
        if not table:
            skipped.append(name + ":表不存在")
            continue
        cols = table["columns"]
        if explicit_cols:
            # INSERT 已显式带列名（如定时任务新增的 sys_job）：按列名顺序对齐
            if len(values) != len(explicit_cols):
                skipped.append(f"{name}:显式列数 {len(explicit_cols)} != 值数 {len(values)}")
                continue
            col_names = explicit_cols
        else:
            col_names = [c["name"] for c in cols]
            if len(values) > len(cols):
                # 主 dump 里个别新增 INSERT 沿用了旧表列数；尾部多余的 NULL 可安全截断
                extra = [v.strip().upper() for v in values[len(cols):]]
                if all(v in ("NULL", "''") for v in extra):
                    values = values[:len(cols)]
                    fixes.append(f"{name}: 截断尾部 {len(extra)} 个多余 NULL（主 dump INSERT 为 {len(cols) + len(extra)} 值，表为 {len(cols)} 列）")
                else:
                    skipped.append(f"{name}:列数 {len(cols)} != 值数 {len(values)}，且多余值非 NULL")
                    continue
            elif len(values) < len(cols):
                # 新增列后未同步补值：按列定义补默认值（没有默认值则补 NULL）
                original = len(values)
                for col in cols[original:]:
                    fallback = col["default"]
                    values.append("NULL" if not fallback or fallback.upper() == "NULL" else fallback)
                fixes.append(f"{name}: 补足尾部 {len(cols) - original} 个新增列的默认值"
                             f"（主 dump INSERT 为 {original} 值，表为 {len(cols)} 列）")
        normalized = []
        for value in values:
            sql, changed = normalize_value(value)
            converted += 1 if changed else 0
            normalized.append(sql)
        col_sql = ", ".join(identifier(c, vendor) for c in col_names)
        lines.append("INSERT INTO " + identifier(name, vendor) + " (" + col_sql + ") VALUES ("
                     + ", ".join(normalized) + ");")
    return "\n".join(lines), converted, skipped, fixes


def main():
    parser = argparse.ArgumentParser(description="生成 MySQL / PostgreSQL / 达梦三套初始化脚本")
    parser.add_argument("--from-schema", action="store_true", help="只按已有 schema.json 重新生成 SQL")
    args = parser.parse_args()

    text = DUMP.read_text(encoding="utf-8")
    if args.from_schema:
        tables = json.loads((OUT / "schema.json").read_text(encoding="utf-8"))["tables"]
        _, inserts = parse_dump(text)
    else:
        tables, inserts = parse_dump(text)
        (OUT / "schema.json").write_text(
            json.dumps({"source": "Documents/xuanchen-monolithic.sql", "tables": tables},
                       ensure_ascii=False, indent=2) + "\n", encoding="utf-8")

    specials = sorted({c["name"] for t in tables for c in t["columns"] if c["name"] in SPECIAL_COLUMNS})
    all_fixes, all_skipped = [], []
    for vendor in VENDORS:
        folder = OUT / vendor
        folder.mkdir(parents=True, exist_ok=True)
        (folder / "V1__init.sql").write_text(emit_init(tables, vendor), encoding="utf-8")
        seed, converted, skipped, fixes = emit_seed(tables, inserts, vendor)
        (folder / "V1__seed.sql").write_text(seed, encoding="utf-8")
        all_fixes = fixes
        all_skipped = skipped
        print(f"[{vendor}] 表={len(tables)} INSERT={len(inserts) - len(skipped)} "
              f"转义转换={converted} 修复={len(fixes)} 跳过={len(skipped)}")
    (OUT / "data_fixes.json").write_text(
        json.dumps({"note": "主 dump 中与表结构不一致的 INSERT，生成 seed 时按此规则修复；建议同步修正主 dump",
                    "fixes": all_fixes, "skipped": all_skipped},
                   ensure_ascii=False, indent=2) + "\n", encoding="utf-8")
    if specials:
        print("需加引号的保留字列（建议后续业务侧改名）：" + ", ".join(specials))
    for item in all_fixes[:10]:
        print("  已修复：" + item)
    for item in all_skipped[:10]:
        print("  跳过：" + item)
    if all_skipped:
        print(f"共 {len(all_skipped)} 条 INSERT 被跳过，请人工核对", file=sys.stderr)


if __name__ == "__main__":
    main()
