#!/usr/bin/env python3
"""Capture the debug-only demonstration screens. Never reads/posts real notifications.
Install app/build/outputs/apk/debug/app-debug.apk first. Requires one unlocked adb device.
"""
from pathlib import Path
import subprocess
import time

root = Path(__file__).resolve().parents[1]
out = root / 'docs' / 'screenshots'
out.mkdir(parents=True, exist_ok=True)
for name, grid, expanded in [
    ('panel-agrupado.png', True, False),
    ('grupo-desplegado.png', True, True),
    ('panel-una-fila.png', False, True),
]:
    subprocess.run(['adb', 'shell', 'am', 'force-stop', 'dev.retro.xperiashade'], check=True)
    subprocess.run(['adb', 'shell', 'am', 'start', '-W', '-n',
                    'dev.retro.xperiashade/.ScreenshotActivity',
                    '--ez', 'grid', str(grid).lower(), '--ez', 'expanded', str(expanded).lower()],
                   check=True, stdout=subprocess.DEVNULL)
    time.sleep(1.2)  # Wait for the demonstration fixture and first frame.
    data = subprocess.run(['adb', 'exec-out', 'screencap', '-p'], check=True, capture_output=True).stdout
    start = data.find(b'\x89PNG\r\n\x1a\n')
    if start < 0:
        raise SystemExit('El dispositivo no devolvió un PNG. Comprueba que esté desbloqueado.')
    (out / name).write_bytes(data[start:])
    print(out / name)
