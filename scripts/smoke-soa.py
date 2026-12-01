#!/usr/bin/env python3
"""Pruebas HTTP de la arquitectura desplegada; no modifica citas ni pacientes."""
import datetime, json, os, pathlib, time
from urllib.request import Request, urlopen
from urllib.error import HTTPError, URLError

root = pathlib.Path(__file__).resolve().parents[1]
settings = {}
if (root / '.env').exists():
    for line in (root / '.env').read_text(encoding='utf-8').splitlines():
        if line.strip() and not line.lstrip().startswith('#') and '=' in line:
            k, v = line.split('=', 1)
            settings[k.strip()] = v.strip().strip('"').strip("'")
def env(key, default):
    return os.environ.get(key, settings.get(key, default))
base = 'http://127.0.0.1:' + env('WEB_PORT', '3000')
prom = 'http://127.0.0.1:' + env('PROMETHEUS_PORT', '9090')
def call(path, method='GET', payload=None, token=None, origin=base):
    headers = {'Accept': 'application/json'}
    if token: headers['Authorization'] = 'Bearer ' + token
    if payload is not None: headers['Content-Type'] = 'application/json'
    req = Request(origin + path, data=json.dumps(payload).encode() if payload is not None else None, headers=headers, method=method)
    try:
        with urlopen(req, timeout=15) as res: return res.status, res.headers, res.read()
    except HTTPError as ex:
        return ex.code, ex.headers, ex.read()
def expect(path, code, **kw):
    status, headers, body = call(path, **kw)
    assert status == code, f'{path}: esperado {code}, recibido {status}'
    return headers, body
for attempt in range(30):
    try:
        expect('/actuator/health', 200)
        break
    except (URLError, AssertionError):
        if attempt == 29: raise
        time.sleep(2)
expect('/', 200)
expect('/login', 200)
expect('/actuator/prometheus', 404)
h, _ = expect('/api/v1/locations', 200)
assert h.get('X-MediCitas-Service') == 'core'
assert h.get('X-Request-ID'), 'Falta correlación HTTP'
def login(username, password):
    _, body = expect('/api/v1/auth/login', 200, method='POST', payload={'username': username, 'password': password})
    return json.loads(body)['token']
token = login('admin', env('DEMO_ADMIN_PASSWORD', 'admin123'))
front = login('admision', env('DEMO_FRONT_DESK_PASSWORD', 'admision123'))
expect('/api/v1/auth/me', 200, token=token)
today = datetime.date.today(); since = today - datetime.timedelta(days=7)
path = f'/api/v1/admin/reports/appointments?from={since}&to={today}'
expect(path, 401)
expect(path, 403, token=front)
h, _ = expect(path, 200, token=token)
assert h.get('X-MediCitas-Service') == 'reporting'
for attempt in range(30):
    try:
        _, body = expect('/api/v1/query?query=up%7Bjob%3D%22spring%22%7D', 200, origin=prom)
        targets = json.loads(body)['data']['result']
        assert {x['metric']['service'] for x in targets if x['value'][1] == '1'} == {'core', 'reporting'}, 'Ambos servicios deben estar UP'
        break
    except (URLError, AssertionError):
        if attempt == 29: raise
        time.sleep(2)
print('OK: SPA, API, JWT, roles, reportes, correlación y métricas de ambos servicios.')
