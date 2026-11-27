"""Run both device suites, then fail if either fails."""
import subprocess, sys
smoke = subprocess.call([sys.executable, "tests/android_smoke.py"])
playback = subprocess.call(["gradle", "--no-daemon", ":app:connectedDebugAndroidTest"])
print(f"Device suites: UI={smoke}, playback={playback}", flush=True)
sys.exit(0 if smoke == 0 and playback == 0 else 1)
