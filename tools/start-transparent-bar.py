#!/usr/bin/env python3
"""Start the optional Xperia icon bridge with the already-authorized adb shell identity.
No permissions are granted; nothing is written to secure settings or SystemUI.
The app must be installed. Run again after reboot or application process termination.
"""
import sys
import shlex
import subprocess

result = subprocess.run(["adb", "shell", "pm", "path", "dev.retro.xperiashade"], check=True, capture_output=True, text=True)
paths = [line.removeprefix("package:").strip() for line in result.stdout.splitlines() if line.startswith("package:")]
if not paths:
    raise SystemExit("Instala primero Xperia Shade.")
apk = next((path for path in paths if path.endswith("/base.apk")), paths[0])
if "--foreground" in sys.argv:
    command="CLASSPATH=" + shlex.quote(apk) + " app_process /system/bin dev.retro.xperiashade.AdbStatusBarDaemon"
else:
    command = ("CLASSPATH=" + shlex.quote(apk) + " nohup app_process /system/bin "
               "dev.retro.xperiashade.AdbStatusBarDaemon </dev/null "
               ">/data/local/tmp/xperia-statusbar-bridge.log 2>&1 &")
subprocess.run(["adb", "shell", command], check=True)
print("Conexión ADB iniciada. Abre Xperia Shade y activa ‘Barra Xperia transparente · conexión ADB’.")
print("Diagnóstico: adb shell cat /data/local/tmp/xperia-statusbar-bridge.log")
