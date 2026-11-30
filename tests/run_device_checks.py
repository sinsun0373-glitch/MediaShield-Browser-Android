"""Require actual instrumentation results, not just Gradle's exit status."""
import os, pathlib, re, subprocess, sys

PKG = "com.example.privacymediabrowser"
APK = "app/build/outputs/apk/debug/app-debug.apk"
TEST_APK = "app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk"
log_dir = pathlib.Path("app/build/device-checks")
log_dir.mkdir(parents=True, exist_ok=True)
devices = subprocess.check_output(["adb", "devices"], text=True)
serials = re.findall(r"^(\S+)\s+device$", devices, re.M)
assert len(serials) == 1 and serials[0].startswith("emulator-"), "CI emulator required"
adb = ["adb", "-s", serials[0]]

def run(*args, timeout=45):
    return subprocess.run([*adb, *args], capture_output=True, text=True, timeout=timeout)

def signer(path):
    tool = pathlib.Path(os.environ["ANDROID_HOME"]) / "build-tools/36.0.0/apksigner"
    result = subprocess.check_output([str(tool), "verify", "--print-certs", path], text=True)
    match = re.search(r"Signer #1 certificate SHA-256 digest: ([0-9a-f]+)", result)
    assert match, "Missing signer certificate"
    return match.group(1)

assert signer(APK) == signer(TEST_APK), "App and instrumentation APK signatures differ"
smoke = subprocess.call([sys.executable, "tests/android_smoke.py"])
playback = 1
try:
    # Only the disposable CI emulator is modified. Install the already-built pair;
    # a second Gradle build can re-sign an APK after the UI suite installed it.
    for package in (PKG + ".test", PKG):
        run("uninstall", package)
    for path in (APK, TEST_APK):
        result = run("install", "-t", path, timeout=90)
        assert result.returncode == 0 and "Success" in result.stdout, result.stdout + result.stderr
    result = run("shell", "pm", "grant", PKG, "android.permission.POST_NOTIFICATIONS")
    assert result.returncode == 0, result.stderr
    result = run("shell", "am", "instrument", "-w", "-r", "-e", "class",
                 "com.example.bravemediasaver.PlaybackDeviceTest",
                 PKG + ".test/androidx.test.runner.AndroidJUnitRunner", timeout=240)
    output = result.stdout + result.stderr
    (log_dir / "playback.txt").write_text(output)
    print(output, flush=True)
    assert result.returncode == 0, "Instrumentation command failed"
    assert re.search(r"OK\s*\(3 tests\)", output), "Three passing video tests are required"
    assert "INSTRUMENTATION_FAILED" not in output and "FAILURES!!!" not in output, "Video tests failed"
    playback = 0
except Exception as error:
    print("Playback verification failed:", error, flush=True)
    logs = run("logcat", "-d", "-s", "AndroidRuntime:E")
    (log_dir / "crashes.txt").write_text(logs.stdout + logs.stderr)
print(f"Device suites: UI={smoke}, playback={playback}", flush=True)
sys.exit(0 if smoke == 0 and playback == 0 else 1)
