"""Task 14 checks in isolated working directories; Python standard library only.

Run after implementing the guide, with an actual JDK 8. The adjacent Java file
asserts DTO values; this runner also checks CLI flows and unchanged data files.
"""
from __future__ import annotations

import argparse
import hashlib
import json
from pathlib import Path
import subprocess
import sys
import tempfile

HERE = Path(__file__).resolve().parent
DEFAULT_JDK = Path(r"C:\Users\22614\AppData\Local\Programs\Temurin8\jdk8u504-b01")
DATA_FILES = ("user.txt", "resource.txt", "reserve.txt")


def find_project():
    for candidate in HERE.parents:
        if (candidate / "src" / "ui" / "console" / "SystemMain.java").is_file():
            return candidate
    raise ValueError("Cannot locate project; pass --project-root explicitly.")


def fixtures(kind="mixed"):
    users = "admin|admin123|admin|2026-01-01T00:00\nalice|alice123|student|2026-01-01T00:00\nbob|bob123|student|2026-01-01T00:00\n"
    state = "AVAILABLE" if kind in ("empty", "sparse") else "OCCUPIED"
    resources = (f"rB|RoomBeta|lab|{state}|B|demo\nrC|RoomGamma|lab|{state}|C|demo\n"
                 f"rA|RoomAlpha|classroom|{state}|A|demo\nrUnused|UnusedRoom|lab|AVAILABLE|D|demo\n")
    rows = [
        ("b1", "rB", "alice", "PASS"), ("g1", "rGone", "bob", "REJECT"),
        ("a1", "rA", "alice", "PASS"), ("a2", "rA", "alice", "PENDING"),
        ("a3", "rA", "bob", "REJECT"), ("a4", "rA", "bob", "CANCEL"),
        ("b2", "rB", "bob", "PASS"), ("b3", "rB", "bob", "PENDING"),
        ("c1", "rC", "alice", "PASS"),
    ]
    if kind == "empty":
        rows = []
    elif kind == "sparse":
        rows = [("a2", "rA", "alice", "PENDING")]
    def record_line(row):
        record, resource, user, status = row
        hour = 12 if record == "b2" else 10
        return (f"{record}|{resource}|{user}|2026-01-01T09:00|2099-01-01T{hour:02d}:00"
                f"|2099-01-01T{hour + 1:02d}:00|{status}|demo\n")
    reserves = "".join(record_line(row) for row in rows)
    return dict(zip(DATA_FILES, (users, resources, reserves)))


def prepare(cwd, kind="mixed"):
    cwd.mkdir()
    for name, contents in fixtures(kind).items():
        (cwd / name).write_text(contents, encoding="utf-8")
    (cwd / ".task14-fixture").write_text("isolated task14 fixture\n", encoding="utf-8")


def hashes(cwd):
    return {name: hashlib.sha256((cwd / name).read_bytes()).hexdigest() for name in DATA_FILES}


def run(command, cwd, data=None):
    try:
        return subprocess.run([str(part) for part in command], cwd=cwd, input=data,
                              capture_output=True, text=True, encoding="utf-8", errors="replace", timeout=45)
    except subprocess.TimeoutExpired:
        return subprocess.CompletedProcess(command, 124, "", "TIMEOUT after 45 seconds\n")


def main():
    sys.stdout.reconfigure(encoding="utf-8")
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--project-root", type=Path)
    parser.add_argument("--source-root", type=Path, help="Defaults to <project-root>/src")
    parser.add_argument("--java-home", type=Path, default=DEFAULT_JDK)
    parser.add_argument("--prepare-demo", action="store_true", help="Compile and create isolated manual demo data")
    args = parser.parse_args()
    root = (args.project_root or find_project()).resolve()
    source = (args.source_root or root / "src").resolve()
    output_parent = root / "out" / ("task14-demo" if args.prepare_demo else "task14-check")
    output_parent.mkdir(parents=True, exist_ok=True)
    output = Path(tempfile.mkdtemp(prefix="run-", dir=output_parent))
    classes = output / "classes"
    classes.mkdir()
    java, javac = (args.java_home / "bin" / name for name in ("java.exe", "javac.exe"))
    version = run([java, "-version"], output)
    environment = {"java_home": str(args.java_home), "java_version": version.stderr,
                   "python_version": sys.version, "source_root": str(source)}
    (output / "environment.json").write_text(json.dumps(environment, ensure_ascii=False, indent=2), encoding="utf-8")
    print(version.stderr.strip())
    print("Logs:", output)
    if version.returncode or 'version "1.8.' not in version.stderr:
        print("An actual JDK 8 is required; use --java-home.")
        return 2
    sources = sorted(source.rglob("*.java")) + [HERE / "Task14StatsCheck.java"]
    compiled = run([javac, "-encoding", "UTF-8", "-d", classes, *sources], output)
    (output / "compile.log").write_text(compiled.stdout + compiled.stderr, encoding="utf-8")
    if compiled.returncode:
        print(compiled.stderr)
        print("Compilation failed: finish task 14 first, or select its reference src with --source-root.")
        return 2
    if args.prepare_demo:
        cwd = output / "demo"
        prepare(cwd)
        command = ("Set-Location -LiteralPath '" + str(cwd).replace("'", "''")
                   + "'\n& '" + str(java).replace("'", "''")
                   + "' '-Dfile.encoding=UTF-8' '-cp' '" + str(classes).replace("'", "''")
                   + "' 'ui.console.SystemMain'\n")
        launcher = output / "start-demo.ps1"
        launcher.write_text(command, encoding="utf-8-sig")
        print("Demo accounts: admin/admin123, alice/alice123, bob/bob123")
        print("Working directory:", cwd)
        print("Classes:", classes)
        print('rtk proxy powershell -NoProfile -File "' + str(launcher) + '"')
        return 0
    results = []

    def execute(name, scenario=None, data=None, check=None, kind="mixed"):
        cwd = output / name
        prepare(cwd, kind)
        before = hashes(cwd)
        main_class = "Task14StatsCheck" if scenario else "ui.console.SystemMain"
        completed = run([java, "-Dfile.encoding=UTF-8", "-cp", classes, main_class]
                        + ([scenario] if scenario else []), cwd, data)
        transcript = completed.stdout + completed.stderr
        (cwd / "transcript.log").write_text(transcript, encoding="utf-8")
        after = hashes(cwd)
        passed = (completed.returncode == 0 and "Exception" not in transcript
                  and before == after and (check is None or check(transcript)))
        result = {"name": name, "passed": passed, "exit_code": completed.returncode,
                  "unchanged_files": before == after, "before_sha256": before, "after_sha256": after}
        results.append(result)
        print(("PASS " if passed else "FAIL ") + name)
        if not passed:
            print(transcript[-1800:])

    for scenario in ("mixed", "empty", "sparse", "permissions", "dynamic"):
        execute("api-" + scenario, scenario=scenario,
                kind=scenario if scenario in ("empty", "sparse") else "mixed")

    def admin(choices):
        return "1\nadmin\nadmin123\n" + choices + "0\n0\n"

    execute("cli-resources", data=admin("14\n"),
            check=lambda text: all(value in text for value in ("RoomAlpha", "RoomBeta", "RoomGamma", "资源已删除", "25.00%", "66.67%")) and "UnusedRoom" not in text)
    execute("cli-top2", data=admin("15\n2\n"),
            check=lambda text: "RoomBeta" in text and "RoomAlpha" in text
            and text.index("RoomBeta") < text.index("RoomAlpha") and "RoomGamma" not in text)
    execute("cli-users", data=admin("16\n"),
            check=lambda text: "alice" in text and "bob" in text)
    execute("cli-summary", data=admin("17\n"),
            check=lambda text: all(value in text for value in ("PENDING", "PASS", "REJECT", "CANCEL")))
    for label, value in (("text", "abc"), ("zero", "0"), ("negative", "-1"),
                         ("empty", ""), ("overflow", "2147483648")):
        execute("cli-invalid-topn-" + label, data=admin("15\n" + value + "\n"),
                check=lambda text: "TopN 必须为正整数。" in text
                and "RoomAlpha" not in text and "RoomBeta" not in text)
    execute("cli-eof-topn", data="1\nadmin\nadmin123\n15\n",
            check=lambda text: "输入已结束" in text and "RoomBeta" not in text)
    execute("cli-student-denied", data="1\nalice\nalice123\n14\n15\n16\n17\n0\n0\n",
            check=lambda text: text.count("权限不足") >= 4 and "请输入 TopN" not in text
            and all(value not in text for value in ("RoomAlpha", "RoomBeta", "RoomGamma", "资源已删除", "bob",
                "14. 资源使用统计", "15. 热门资源排行", "16. 用户预约统计", "17. 预约状态汇总")))
    (output / "results.json").write_text(json.dumps(results, ensure_ascii=False, indent=2), encoding="utf-8")
    print(f"Results: {sum(item['passed'] for item in results)}/{len(results)} passed; {output}")
    return 0 if all(item["passed"] for item in results) else 1


if __name__ == "__main__":
    raise SystemExit(main())
