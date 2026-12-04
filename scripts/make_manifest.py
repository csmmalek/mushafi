#!/usr/bin/env python3
"""يولّد content/manifest.json: يرفع version تلقائياً ويحسب SHA-256 لكل ملف في content/."""
import hashlib, json, os, sys
d = os.path.join(os.path.dirname(__file__), '..', 'content')
mp = os.path.join(d, 'manifest.json')
old = json.load(open(mp)) if os.path.exists(mp) else {'version': 0}
files = {}
for n in sorted(os.listdir(d)):
    if n.endswith('.json') and n != 'manifest.json':
        files[n] = {'sha256': hashlib.sha256(open(os.path.join(d, n), 'rb').read()).hexdigest()}
if files != old.get('files'):
    json.dump({'version': old['version'] + 1, 'files': files}, open(mp, 'w'), indent=1)
    print('manifest ->', old['version'] + 1)
else:
    print('no change')
