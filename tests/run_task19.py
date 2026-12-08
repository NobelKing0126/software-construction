"""Run task 19 storage checks in independent Java 8 working directories."""
from __future__ import annotations

import argparse
import json
from pathlib import Path
import subprocess
import sys

ROOT = Path(__file__).resolve().parents[1]
JDK = Path(r"C:\Users\22614\AppData\Local\Programs\Temurin8\jdk8u504-b01")
SCENARIOS = (
    "file", "missing-config", "invalid-config", "empty-files",
    "corrupt-user", "corrupt-reserve", "corrupt-log",
    "db-missing-config", "db-missing-driver", "db-connection-error", "db-sql-error",
    "db-log-error",
)


def run(command, cwd):
    return subprocess.run([str(part) for part in command], cwd=cwd,
                          capture_output=True, text=True, encoding="utf-8",
                          errors="replace", timeout=30)


def main():
    sys.stdout.reconfigure(encoding="utf-8")
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--source-root", type=Path, default=ROOT / "src")
    parser.add_argument("--output-root", type=Path, required=True)
    parser.add_argument("--scenario", action="append", choices=SCENARIOS)
    args = parser.parse_args()
    output = args.output_root.resolve()
    output.mkdir(parents=True, exist_ok=False)
    classes = output / "classes"
    classes.mkdir()
    java = JDK / "bin" / "java.exe"
    javac = JDK / "bin" / "javac.exe"
    version = run([java, "-version"], output)
    (output / "java-version.stderr").write_text(version.stderr, encoding="utf-8")
    if version.returncode != 0 or 'version "1.8.' not in version.stderr:
        print("需要实际 Temurin JDK 8。")
        return 2
    sources = sorted(args.source_root.resolve().rglob("*.java"))
    command = [javac, "-encoding", "UTF-8", "-d", classes,
               *sources, ROOT / "tests" / "Task19StorageCheck.java"]
    compiled = run(command, output)
    (output / "compile.stdout").write_text(compiled.stdout, encoding="utf-8")
    (output / "compile.stderr").write_text(compiled.stderr, encoding="utf-8")
    if compiled.returncode:
        print(compiled.stderr)
        return 2
    results = []
    for scenario in args.scenario or SCENARIOS:
        cwd = output / scenario
        cwd.mkdir()
        if scenario not in ("missing-config",):
            props = "storageType=file\n"
            if scenario == "invalid-config":
                props = "storageType=other\n"
            elif scenario == "db-missing-config":
                props = "storageType=db\n"
            elif scenario == "db-missing-driver":
                props = ("storageType=db\ndb.driver=missing.Driver\n"
                         "db.url=jdbc:mysql://127.0.0.1:3306/task19\n"
                         "db.user=test\ndb.password=SENTINEL_SECRET\n")
            elif scenario in ("db-connection-error", "db-sql-error", "db-log-error"):
                fault = "sql" if scenario == "db-sql-error" else "connection"
                props = ("storageType=db\ndb.driver=Task19StorageCheck$FailingDriver\n"
                         f"db.url=jdbc:task19:{fault}\n"
                         "db.user=test\ndb.password=SENTINEL_SECRET\n")
            (cwd / "application.properties").write_text(props, encoding="utf-8")
        if scenario == "empty-files":
            for name in ("user.txt", "resource.txt", "reserve.txt", "operation_log.txt"):
                (cwd / name).write_bytes(b"")
        elif scenario == "corrupt-user":
            (cwd / "user.txt").write_bytes(b"damaged\n")
        elif scenario == "corrupt-reserve":
            (cwd / "reserve.txt").write_bytes(b"bad|record\n")
        elif scenario == "corrupt-log":
            (cwd / "operation_log.txt").write_bytes(b"bad|log\n")
        command = [java, "-Dfile.encoding=UTF-8", "-cp", classes,
                   "Task19StorageCheck", scenario]
        completed = run(command, cwd)
        (cwd / "stdout.log").write_text(completed.stdout, encoding="utf-8")
        (cwd / "stderr.log").write_text(completed.stderr, encoding="utf-8")
        result = {"scenario": scenario, "command": [str(x) for x in command],
                  "cwd": str(cwd), "exit_code": completed.returncode,
                  "passed": completed.returncode == 0,
                  "stdout": completed.stdout, "stderr": completed.stderr,
                  "files": {p.name: p.stat().st_size for p in cwd.glob("*.txt")}}
        results.append(result)
        print(("PASS " if completed.returncode == 0 else "FAIL ") + scenario)
        if scenario.startswith("db-"):
            command = [java, "-Dfile.encoding=UTF-8", "-cp", classes,
                       "ui.console.SystemMain"]
            console = run(command, cwd)
            transcript = console.stdout + console.stderr
            passed = (console.returncode == 0 and "失败" in transcript
                      and "SENTINEL_SECRET" not in transcript
                      and not (cwd / "user.txt").exists())
            (cwd / "cli.stdout.log").write_text(console.stdout, encoding="utf-8")
            (cwd / "cli.stderr.log").write_text(console.stderr, encoding="utf-8")
            results.append({"scenario": scenario + "-cli", "command": [str(x) for x in command],
                            "cwd": str(cwd), "exit_code": console.returncode,
                            "passed": passed, "stdout": console.stdout,
                            "stderr": console.stderr})
            print(("PASS " if passed else "FAIL ") + scenario + "-cli")
    (output / "results.json").write_text(json.dumps(results, ensure_ascii=False, indent=2),
                                           encoding="utf-8")
    return 0 if all(item["passed"] for item in results) else 1


if __name__ == "__main__":
    raise SystemExit(main())
