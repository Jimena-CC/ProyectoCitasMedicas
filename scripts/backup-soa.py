#!/usr/bin/env python3
"""Copias lógicas de las tres BD. Ejecutar con escrituras detenidas para consistencia global."""
import datetime, hashlib, json, os, pathlib, subprocess
root=pathlib.Path(__file__).resolve().parents[1]
os.chdir(root)
folder=root/'backups'/datetime.datetime.now(datetime.timezone.utc).strftime('%Y%m%dT%H%M%S%fZ')
folder.mkdir(parents=True, mode=0o700)
manifest={}
for service in ('postgres-db','notification-db','reporting-db'):
    path=folder/(service+'.dump')
    try:
        with path.open('xb') as out:
            subprocess.run(['docker','compose','exec','-T',service,'sh','-ec','pg_dump -U "$POSTGRES_USER" -d "$POSTGRES_DB" -Fc'],stdout=out,check=True)
        with path.open('rb') as inp:
            subprocess.run(['docker','compose','exec','-T',service,'pg_restore','-l'],stdin=inp,stdout=subprocess.DEVNULL,check=True)
        manifest[path.name]=hashlib.file_digest(path.open('rb'),'sha256').hexdigest()
    except BaseException:
        path.unlink(missing_ok=True)
        raise
(folder/'manifest.json').write_text(json.dumps(manifest,indent=2))
print(folder)
