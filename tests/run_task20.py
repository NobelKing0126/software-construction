"""Compile with Temurin JDK 8 and run isolated Swing integration scenarios."""
from __future__ import annotations

import argparse
import hashlib
import json
import os
from pathlib import Path
import subprocess
import sys

ROOT = Path(__file__).resolve().parents[1]
JDK = Path(r"C:\Users\22614\AppData\Local\Programs\Temurin8\jdk8u504-b01")
LOMBOK = ROOT / "lib" / "lombok-1.18.30.jar"
DATA_FILES = ("user.txt", "resource.txt", "reserve.txt", "operation_log.txt")


def run(command, cwd, timeout=180):
    return subprocess.run([str(part) for part in command], cwd=cwd, capture_output=True,
                          text=True, encoding="utf-8", errors="replace", timeout=timeout)


def hashes(cwd):
    return {name: hashlib.sha256((cwd / name).read_bytes()).hexdigest()
            for name in DATA_FILES if (cwd / name).exists()}


def main():
    sys.stdout.reconfigure(encoding="utf-8")
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--source-root", type=Path, default=ROOT)
    parser.add_argument("--output-root", required=True, type=Path)
    parser.add_argument("--db-credential-file", type=Path)
    parser.add_argument("--db-schema", default="campus_reserve_v60")
    parser.add_argument("--db-jar", type=Path,
                        default=ROOT / ".v52-verification-20261208"
                        / "mysql-connector-j-8.0.33.jar")
    parser.add_argument("--screenshots", type=Path, default=ROOT / "docs" / "demo")
    args = parser.parse_args()
    if args.db_schema not in ("campus_reserve_v60", "campus_reserve_v60_index"):
        parser.error("Only the dedicated V6.0 test schemas are supported")
    source = args.source_root.resolve()
    out = args.output_root.resolve()
    out.mkdir(parents=True, exist_ok=False)
    classes = out / "classes"
    classes.mkdir()
    java = JDK / "bin" / "java.exe"
    javac = JDK / "bin" / "javac.exe"
    version = run([java, "-version"], out)
    (out / "java-version.stderr").write_text(version.stderr, encoding="utf-8")
    if version.returncode or 'version "1.8.' not in version.stderr:
        print("实际 Temurin JDK 8 不可用。")
        return 2
    sources = sorted((source / "src").rglob("*.java"))
    sources.append(source / "tests" / "Task20SwingCheck.java")
    command = [javac, "-encoding", "UTF-8", "-cp", LOMBOK,
               "-processorpath", LOMBOK, "-d", classes, *sources]
    compiled = run(command, out)
    (out / "compile.stdout").write_text(compiled.stdout, encoding="utf-8")
    (out / "compile.stderr").write_text(compiled.stderr, encoding="utf-8")
    if compiled.returncode:
        print(compiled.stderr)
        return 2
    print("编译", len(sources) - 1, "个生产源码及 GUI 测试入口：PASS")

    results = []

    def scenario(name, cwd, main_class, arguments=(), classpath=None, properties=None,
                 expected=None, headless=False):
        cwd.mkdir(exist_ok=True)
        if properties is not None:
            (cwd / "application.properties").write_text(properties, encoding="utf-8")
        command = [java, "-Dfile.encoding=UTF-8"]
        if headless:
            command.append("-Djava.awt.headless=true")
        command += ["-cp", classpath or str(classes), main_class, *arguments]
        result = run(command, cwd)
        (cwd / (name + ".stdout")).write_text(result.stdout, encoding="utf-8")
        (cwd / (name + ".stderr")).write_text(result.stderr, encoding="utf-8")
        passed = result.returncode == 0 and (expected is None or expected in
                                             result.stdout + result.stderr)
        record = {"scenario": name, "command": [str(part) for part in command],
                  "cwd": str(cwd), "input": properties and "application.properties",
                  "stdout": result.stdout, "stderr": result.stderr,
                  "exit_code": result.returncode, "sha256": hashes(cwd),
                  "passed": passed}
        results.append(record)
        print(("PASS " if passed else "FAIL ") + name)

    scenario("headless", out / "headless", "view.swing.SwingMain",
             properties="storageType=file\n", expected="当前环境不支持图形界面", headless=True)

    file_cwd = out / "file-workflow"
    scenario("file-workflow", file_cwd, "view.swing.Task20SwingCheck",
             arguments=("workflow", str(args.screenshots.resolve())),
             properties="storageType=file\n", expected="PASS swing-workflow")
    if results[-1]["passed"]:
        scenario("file-restart", file_cwd, "view.swing.Task20SwingCheck",
                 arguments=("restart",), expected="PASS swing-restart")

    failure = out / "file-failure"
    failure.mkdir()
    (failure / "user.txt").write_bytes(b"damaged\n")
    before = hashes(failure)
    scenario("file-failure", failure, "view.swing.Task20SwingCheck",
             arguments=("failure",), properties="storageType=file\n",
             expected="PASS swing-failure")
    results[-1]["passed"] &= hashes(failure).get("user.txt") == before["user.txt"]

    scenario("db-failure", out / "db-failure", "view.swing.Task20SwingCheck",
             arguments=("failure",),
             properties=("storageType=db\ndb.driver=missing.Driver\n"
                         "db.url=jdbc:mysql://127.0.0.1:33061/" + args.db_schema + "\n"
                         "db.user=missing\ndb.password=SENTINEL_SECRET\n"),
             expected="PASS swing-failure")
    results[-1]["passed"] &= "SENTINEL_SECRET" not in (
        results[-1]["stdout"] + results[-1]["stderr"])

    if args.db_credential_file:
        props = dict(line.split("=", 1) for line in
                     args.db_credential_file.read_text(encoding="utf-8").splitlines()
                     if "=" in line)
        config = ("storageType=db\ndb.driver=com.mysql.cj.jdbc.Driver\n"
                  "db.url=jdbc:mysql://127.0.0.1:33061/" + args.db_schema + "?"
                  "useSSL=false&allowPublicKeyRetrieval=true\n"
                  "db.user=" + props["db.user"] + "\n"
                  "db.password=" + props["db.password"] + "\n")
        cp = os.pathsep.join((str(classes), str(args.db_jar.resolve())))
        db_cwd = out / "db-workflow"
        scenario("db-workflow", db_cwd, "view.swing.Task20SwingCheck",
                 arguments=("workflow", str((out / "db-screenshots").resolve())),
                 classpath=cp, properties=config, expected="PASS swing-workflow")
        if results[-1]["passed"]:
            scenario("db-restart", db_cwd, "view.swing.Task20SwingCheck",
                     arguments=("restart",), classpath=cp, expected="PASS swing-restart")

    (out / "results.json").write_text(json.dumps(results, ensure_ascii=False, indent=2),
                                       encoding="utf-8")
    return 0 if all(item["passed"] for item in results) else 1


if __name__ == "__main__":
    raise SystemExit(main())
