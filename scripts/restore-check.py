#!/usr/bin/env python3
"""Verifica SHA256 y restaura en una BD temporal dentro del contenedor correspondiente; elimina la BD temporal al terminar."""
import argparse, hashlib, json, os, pathlib, subprocess, uuid
parser=argparse.ArgumentParser(); parser.add_argument('folder',type=pathlib.Path); args=parser.parse_args()
folder=args.folder.resolve(); manifest=json.loads((folder/'manifest.json').read_text()); os.chdir(pathlib.Path(__file__).resolve().parents[1])
for service in ('postgres-db','notification-db','reporting-db'):
    path=folder/(service+'.dump')
    with path.open('rb') as f: assert hashlib.file_digest(f,'sha256').hexdigest()==manifest[path.name], f'Checksum inválido: {path}'
    name='restore_check_'+uuid.uuid4().hex
    prefix=['docker','compose','exec','-T',service,'sh','-ec']
    subprocess.run(prefix+['createdb -U "$POSTGRES_USER" "$1"','sh',name],check=True)
    try:
        with path.open('rb') as f: subprocess.run(prefix+['pg_restore --exit-on-error --no-owner --no-privileges -U "$POSTGRES_USER" -d "$1"','sh',name],stdin=f,check=True)
    finally: subprocess.run(prefix+['dropdb -U "$POSTGRES_USER" "$1"','sh',name],check=True)
print('OK: restauración de prueba de las tres bases')
