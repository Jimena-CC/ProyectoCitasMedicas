#!/usr/bin/env python3

import os
import pathlib
import subprocess
import time
import datetime

from urllib.request import urlopen
from urllib.error import HTTPError, URLError

root = pathlib.Path(__file__).resolve().parents[1]
os.chdir(root)

base = os.environ.get("BASE_URL", "http://127.0.0.1:3000")

today = datetime.date.today()
since = today - datetime.timedelta(days=7)

report_path = f"/api/v1/admin/reports/appointments" f"?from={since}&to={today}"


def status(path):
    try:
        with urlopen(base + path, timeout=15) as response:
            return response.status
    except HTTPError as e:
        return e.code
    except (URLError, TimeoutError):
        return 0


assert status(report_path) == 401, "Reporting no disponible antes de la prueba"

print("Deteniendo Reporting...")

subprocess.run(["docker", "compose", "stop", "reporting-service"], check=True)

try:
    assert status("/api/v1/locations") == 200
    assert status(report_path) in (502, 503, 504)

    print("OK: Core funciona sin Reporting")

finally:
    print("Reiniciando Reporting...")

    subprocess.run(
        [
            "docker",
            "compose",
            "up",
            "-d",
            "--wait",
            "--wait-timeout",
            "180",
            "reporting-service",
        ],
        check=True,
    )

for attempt in range(60):
    code = status(report_path)

    print(f"Intento {attempt + 1}: HTTP {code}")

    if code == 401:
        break

    time.sleep(2)

else:
    raise RuntimeError("Reporting no recuperado")

print("OK: aislamiento y recuperación de Reporting")
