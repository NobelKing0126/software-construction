"""Run independent Java 8 regressions without accessing the project's live data files."""
from __future__ import annotations

import argparse
import hashlib
import json
from pathlib import Path
import subprocess
import sys
import tempfile

ROOT = Path(__file__).resolve().parents[1]
DEFAULT_JDK = Path(r"C:\Users\22614\AppData\Local\Programs\Temurin8\jdk8u504-b01")
LOMBOK = ROOT / "lib" / "lombok-1.18.30.jar"
KNOWN_SCENARIOS = ["register-rollback", "resource-add-rollback", "resource-modify-rollback", "resource-delete-rollback", "null-validation", "data-access-cause", "dao-partial-save", "readonly-delete-rollback"]
BUSINESS_SCENARIOS = ["users", "resources", "permissions", "reservations", "history", "escaping", "dao-contracts",
                      "reserve-submit-rollback", "reserve-approve-record-rollback", "reserve-approve-resource-rollback",
                      "reserve-reject-rollback", "reserve-cancel-resource-rollback", "dao-replace-failure"]


def run(command, cwd, data=None):
    command = [str(part) for part in command]
    try:
        return subprocess.run(command, cwd=cwd, input=data, capture_output=True,
                              text=True, encoding="utf-8", errors="replace", timeout=30)
    except subprocess.TimeoutExpired as error:
        stdout = error.stdout or b""
        stderr = error.stderr or b""
        if isinstance(stdout, bytes):
            stdout = stdout.decode("utf-8", errors="replace")
        if isinstance(stderr, bytes):
            stderr = stderr.decode("utf-8", errors="replace")
        return subprocess.CompletedProcess(command, 124, stdout, stderr + "\nTIMEOUT after 30 seconds\n")


def main():
    sys.stdout.reconfigure(encoding="utf-8")
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--source-root", type=Path, default=ROOT / "src")
    parser.add_argument("--java-home", type=Path, default=DEFAULT_JDK)
    parser.add_argument("--label", default="current")
    parser.add_argument("--known-only", action="store_true")
    args = parser.parse_args()
    output_parent = ROOT / "out" / "regression"
    output_parent.mkdir(parents=True, exist_ok=True)
    output = Path(tempfile.mkdtemp(prefix=args.label + "-", dir=output_parent))
    classes = output / "classes"
    classes.mkdir()
    java = args.java_home / "bin" / "java.exe"
    javac = args.java_home / "bin" / "javac.exe"
    version = run([java, "-version"], output)
    print(version.stderr.strip())
    (output / "environment.json").write_text(json.dumps({"java_version": version.stderr, "java_home": str(args.java_home), "python_version": sys.version, "source_root": str(args.source_root.resolve())}, indent=2), encoding="utf-8")
    if version.returncode != 0 or 'version "1.8.' not in version.stderr:
        print("This regression suite requires an actual JDK 8; select one with --java-home.")
        return 2
    source_list = sorted(args.source_root.resolve().rglob("*.java")) + [ROOT / "tests" / "RegressionDriver.java"]
    compile_result = run([javac, "-encoding", "UTF-8", "-cp", LOMBOK,
                          "-processorpath", LOMBOK, "-d", classes, *source_list], output)
    (output / "compile.log").write_text(compile_result.stdout + compile_result.stderr, encoding="utf-8")
    if compile_result.returncode:
        print(compile_result.stderr)
        return 2
    results = []

    def execute(name, main_class="RegressionDriver", data=None, arguments=None, expectation="reject-date", fixtures=None, extra_check=None):
        cwd = output / name
        cwd.mkdir()
        (cwd / "application.properties").write_text("storageType=file\n", encoding="utf-8")
        if main_class != "RegressionDriver":
            (cwd / "user.txt").write_text("student|student123|student|2026-01-01T00:00\nadmin|admin123|admin|2026-01-01T00:00\n", encoding="utf-8")
            (cwd / "resource.txt").write_text("r1|Room|classroom|AVAILABLE|A|test\n", encoding="utf-8")
            (cwd / "reserve.txt").write_text("", encoding="utf-8")
            for filename, contents in (fixtures or {}).items():
                (cwd / filename).write_text(contents, encoding="utf-8")
        command = [java, "-Dfile.encoding=UTF-8", "-cp", classes, main_class, *(arguments or [])]
        completed = run(command, cwd, data)
        (cwd / "stdout.log").write_text(completed.stdout, encoding="utf-8")
        (cwd / "stderr.log").write_text(completed.stderr, encoding="utf-8")
        transcript = completed.stdout + completed.stderr
        if main_class == "RegressionDriver":
            passed = completed.returncode == 0
        elif name.startswith("cli-eof"):
            passed = completed.returncode == 0 and "Exception" not in transcript
        elif expectation == "reject-date":
            passed = completed.returncode == 0 and "预约申请提交成功" not in transcript and "时间格式错误" in transcript and not (cwd / "reserve.txt").read_text(encoding="utf-8")
        elif expectation == "accept-date":
            passed = completed.returncode == 0 and "预约申请提交成功" in transcript and "PENDING" in (cwd / "reserve.txt").read_text(encoding="utf-8")
        elif expectation == "startup-error":
            passed = completed.returncode == 0 and "失败" in transcript and "Exception" not in transcript and "1. 登录" not in transcript
        else:
            passed = completed.returncode == 0 and "登录成功" in transcript and "已退出系统" in transcript and "Exception" not in transcript
        if extra_check is not None:
            passed = passed and extra_check(transcript, cwd)
        (cwd / "transcript.log").write_text(transcript, encoding="utf-8")
        results.append({"name": name, "passed": passed, "exit_code": completed.returncode,
                        "command": [str(part) for part in command], "cwd": str(cwd),
                        "input": data, "files": {item.name: hashlib.sha256(item.read_bytes()).hexdigest()
                                                 for item in cwd.glob("*.txt")}})
        print(("PASS " if passed else "FAIL ") + name)
        if not passed:
            print(transcript[-1500:])
        if passed and main_class == "RegressionDriver":
            restart_command = [java, "-Dfile.encoding=UTF-8", "-cp", classes, "RegressionDriver", "restart"]
            restarted = run(restart_command, cwd)
            (cwd / "restart.stdout.log").write_text(restarted.stdout, encoding="utf-8")
            (cwd / "restart.stderr.log").write_text(restarted.stderr, encoding="utf-8")
            restart_log = restarted.stdout + restarted.stderr
            (cwd / "restart.log").write_text(restart_log, encoding="utf-8")
            restart_ok = restarted.returncode == 0
            results.append({"name": name + "-restart", "passed": restart_ok,
                            "exit_code": restarted.returncode,
                            "command": [str(part) for part in restart_command], "cwd": str(cwd),
                            "input": None,
                            "files": {item.name: hashlib.sha256(item.read_bytes()).hexdigest()
                                      for item in cwd.glob("*.txt")}})
            print(("PASS " if restart_ok else "FAIL ") + name + "-restart")
            if not restart_ok:
                print(restart_log[-1500:])

    for scenario in KNOWN_SCENARIOS + ([] if args.known_only else BUSINESS_SCENARIOS):
        execute(scenario, arguments=[scenario])
    execute("cli-eof-main", "app.SystemMain", "")
    execute("cli-eof-login", "app.SystemMain", "1\nstudent\n")
    execute("cli-invalid-date", "app.SystemMain", "1\nstudent\nstudent123\n4\nr1\n2099-02-30 10:00\n2099-03-01 11:00\ninvalid date\n0\n0\n")
    if not args.known_only:
        for name, data in {
            "register": "2\nnew-student\n",
            "student-menu": "1\nstudent\nstudent123\n",
            "reserve-id": "1\nstudent\nstudent123\n4\n",
            "reserve-time": "1\nstudent\nstudent123\n4\nr1\n2099-01-01 10:00\n",
            "reserve-remark": "1\nstudent\nstudent123\n4\nr1\n2099-01-01 10:00\n2099-01-01 11:00\n",
            "cancel": "1\nstudent\nstudent123\n6\n",
        }.items():
            execute("cli-eof-" + name, "app.SystemMain", data)
        execute("cli-valid-leap-date", "app.SystemMain", "1\nstudent\nstudent123\n4\nr1\n2096-02-29 10:00\n2096-02-29 11:00\nvalid leap day\n0\n0\n", expectation="accept-date")
        execute("cli-invalid-century-date", "app.SystemMain", "1\nstudent\nstudent123\n4\nr1\n2100-02-29 10:00\n2100-03-01 11:00\ninvalid century day\n0\n0\n")
        execute("cli-invalid-hour", "app.SystemMain", "1\nstudent\nstudent123\n4\nr1\n2099-01-01 24:00\n2099-01-02 11:00\ninvalid hour\n0\n0\n")
        execute("cli-login-logout", "app.SystemMain", "1\nstudent\nstudent123\n0\n0\n", expectation="login")
        execute("cli-password-spaces", "app.SystemMain", "2\n  trimmed  \n secret \n1\n trimmed \n secret \n0\n0\n", expectation="login", extra_check=lambda text, cwd: "trimmed| secret |student|" in (cwd / "user.txt").read_text(encoding="utf-8"))
        execute("cli-resource-trim", "app.SystemMain", "1\nadmin\nadmin123\n1\n  New name  \n  lab  \n  D  \n  text  \n0\n0\n", expectation="login", extra_check=lambda text, cwd: "|New name|lab|AVAILABLE|D|text\n" in (cwd / "resource.txt").read_text(encoding="utf-8"))
        execute("cli-remark-spaces", "app.SystemMain", "1\nstudent\nstudent123\n4\nr1\n2099-01-01 10:00\n2099-01-01 11:00\n  remark with spaces  \n0\n0\n", expectation="accept-date", extra_check=lambda text, cwd: "|PENDING|  remark with spaces  |" in (cwd / "reserve.txt").read_text(encoding="utf-8"))
        execute("cli-reject-reason-spaces", "app.SystemMain", "1\nadmin\nadmin123\n8\npending\n2\n  reason with spaces  \n0\n0\n", expectation="login", fixtures={"reserve.txt": "pending|r1|student|2026-01-01T09:00|2099-01-01T10:00|2099-01-01T11:00|PENDING|remark\n"}, extra_check=lambda text, cwd: "|REJECT|remark|  reason with spaces  |" in (cwd / "reserve.txt").read_text(encoding="utf-8"))
        execute("cli-student-admin-actions", "app.SystemMain", "1\nstudent\nstudent123\n7\n8\n13\n19\n99\n0\n0\n", expectation="login", extra_check=lambda text, cwd: text.count("无效选项") >= 5 and "权限不足" not in text and not any(label in text for label in ("新增资源", "查询全部资源", "修改资源", "删除资源", "查询全部预约", "按记录 ID 审核预约", "按条件查询预约", "查看全部待审核预约", "资源使用统计", "热门资源排行", "用户预约统计", "预约状态汇总", "查看全部操作日志", "按用户名查询操作日志")))
        execute("cli-admin-student-actions", "app.SystemMain", "1\nadmin\nadmin123\n17\n18\n19\n0\n0\n", expectation="login", extra_check=lambda text, cwd: text.count("无效选项") >= 3 and "权限不足" not in text and not any(label in text for label in ("查询可预约资源", "提交预约申请", "查询我的预约", "取消我的预约")))
        execute("cli-malformed-user", "app.SystemMain", "", expectation="startup-error", fixtures={"user.txt": "malformed\n"})
        execute("cli-malformed-reserve", "app.SystemMain", "", expectation="startup-error", fixtures={"reserve.txt": "bad|r1|student|2026-01-01T09:00|2099-01-01T10:00|2099-01-01T11:00|UNKNOWN|bad\n"})
    (output / "results.json").write_text(json.dumps(results, indent=2), encoding="utf-8")
    print(f"Results: {sum(item['passed'] for item in results)}/{len(results)} passed; {output}")
    return 0 if all(item["passed"] for item in results) else 1


if __name__ == "__main__":
    raise SystemExit(main())
