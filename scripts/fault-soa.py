#!/usr/bin/env python3
"""Prueba destructiva solo en desarrollo: detiene temporalmente Reporting y verifica aislamiento del núcleo."""
import os, pathlib, subprocess, time
from urllib.request import urlopen
from urllib.error import HTTPError, URLError
root=pathlib.Path(__file__).resolve().parents[1]; os.chdir(root)
base=os.environ.get('BASE_URL','http://127.0.0.1:3000')
def status(path):
    try:
        with urlopen(base+path,timeout=15) as response: return response.status
    except HTTPError as e: return e.code
subprocess.run(['docker','compose','stop','reporting-service'],check=True)
try:
    assert status('/api/v1/locations')==200
    assert status('/api/v1/admin/reports/appointments') in (502,503,504)
finally:
    subprocess.run(['docker','compose','start','reporting-service'],check=True)
for _ in range(60):
    try:
        if status('/api/v1/admin/reports/appointments')==401: break
    except URLError: pass
    time.sleep(2)
else: raise RuntimeError('Reporting no recuperado')
print('OK: aislamiento y recuperación de Reporting')
