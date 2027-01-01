import base64
import hashlib
import hmac
import json
import os
import subprocess
import sys
import tempfile
import time
import urllib.error
import urllib.request
import uuid
import zipfile

import web_shared

REPO = 'shiro-ka/kagari'
TAG = 'firefox-kagari'
TITLE = 'Firefox'
ADDON_ID = 'kagari@cafe49'
WEB = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
API = 'https://api.github.com/repos/' + REPO
DOWNLOAD = 'https://github.com/' + REPO + '/releases/download/' + TAG + '/'
NODE_BIN = os.path.expanduser('~/App/node/bin')
SECRETS = ('GH_TOKEN', 'WEB_EXT_API_KEY', 'WEB_EXT_API_SECRET')


def api(method, url, data=None, content_type='application/json'):
    req = authorized(url, 'Bearer ' + os.environ['GH_TOKEN'], data=data, method=method, headers={
        'Accept': 'application/vnd.github+json',
        'Content-Type': content_type,
    })
    with urllib.request.urlopen(req) as res:
        body = res.read()
        return json.loads(body) if body else None


def authorized(url, authorization, **kwargs):
    req = urllib.request.Request(url, **kwargs)
    req.add_unredirected_header('Authorization', authorization)
    return req


def node_env(*keep):
    env = {k: v for k, v in os.environ.items() if k not in SECRETS or k in keep}
    return dict(env, NODE_USE_ENV_PROXY='1', PATH=NODE_BIN + ':' + os.environ.get('PATH', ''))


def amo_token():
    def b64(data):
        return base64.urlsafe_b64encode(data).rstrip(b'=')
    now = int(time.time())
    head = b64(json.dumps({'alg': 'HS256', 'typ': 'JWT'}).encode())
    claims = b64(json.dumps({'iss': os.environ['WEB_EXT_API_KEY'], 'jti': str(uuid.uuid4()), 'iat': now,
                             'exp': now + 60}).encode())
    sig = b64(hmac.new(os.environ['WEB_EXT_API_SECRET'].encode(), head + b'.' + claims, hashlib.sha256).digest())
    return (head + b'.' + claims + b'.' + sig).decode()


def amo_versions():
    url = 'https://addons.mozilla.org/api/v5/addons/addon/%s/versions/?filter=all_with_unlisted&page_size=50' % ADDON_ID
    versions = []
    while url:
        req = authorized(url, 'JWT ' + amo_token())
        try:
            with urllib.request.urlopen(req) as res:
                page = json.load(res)
        except urllib.error.HTTPError as e:
            if e.code == 404 and not versions:
                return []
            raise
        versions += [v['version'] for v in page['results']]
        url = page.get('next')
    return versions


def next_version(base, versions):
    major = base.split('.')[0]
    minors = [int(v.split('.')[1]) for v in versions if len(v.split('.')) == 2 and v.split('.')[0] == major]
    return '%s.%d' % (major, max(minors, default=0) + 1)


def build(version):
    web_shared.install_for(web_shared.require_clean_head())
    subprocess.run(['node', 'scripts/build-extension.mjs'], cwd=WEB, env=node_env(), check=True, stdout=sys.stderr)
    work = tempfile.mkdtemp()
    src = os.path.join(work, 'src')
    build_dir = os.path.join(WEB, 'build')
    for root, _dirs, files in os.walk(build_dir):
        for name in files:
            rel = os.path.relpath(os.path.join(root, name), build_dir)
            dest = os.path.join(src, rel)
            os.makedirs(os.path.dirname(dest), exist_ok=True)
            with open(os.path.join(root, name), 'rb') as f:
                data = f.read()
            if rel == 'manifest.json':
                manifest = json.loads(data)
                manifest['version'] = version
                manifest['browser_specific_settings']['gecko']['update_url'] = DOWNLOAD + 'updates.json'
                data = (json.dumps(manifest, ensure_ascii=False, indent=2) + '\n').encode()
            with open(dest, 'wb') as f:
                f.write(data)
    return src


def submit(src):
    out = tempfile.mkdtemp()
    tool = web_shared.web_ext(node_env())
    subprocess.run([tool, 'sign', '--channel=unlisted', '--source-dir', src, '--artifacts-dir', out,
                    '--approval-timeout', '0'], env=node_env('WEB_EXT_API_KEY', 'WEB_EXT_API_SECRET'), stdout=sys.stderr)


def amo_version(version):
    url = 'https://addons.mozilla.org/api/v5/addons/addon/%s/versions/v%s/' % (ADDON_ID, version)
    req = authorized(url, 'JWT ' + amo_token())
    try:
        with urllib.request.urlopen(req) as res:
            return json.load(res)
    except urllib.error.HTTPError as e:
        if e.code == 404:
            return None
        raise


def signed_xpi(version):
    found = amo_version(version)
    if found is None:
        raise SystemExit('AMO に %s が無い' % version)
    if found['file']['status'] != 'public':
        return None
    req = authorized(found['file']['url'], 'JWT ' + amo_token())
    with urllib.request.urlopen(req) as res:
        return res.read()


def release():
    try:
        return api('GET', API + '/releases/tags/' + TAG)
    except urllib.error.HTTPError as e:
        if e.code != 404:
            raise
    return api('POST', API + '/releases', json.dumps({
        'tag_name': TAG, 'target_commitish': 'dev', 'name': TITLE, 'prerelease': True, 'body': ''
    }).encode())


def upload(rel, name, data, content_type):
    url = rel['upload_url'].split('{')[0] + '?name=' + name
    return api('POST', url, data, content_type)


def rename_asset(asset, name):
    api('PATCH', API + '/releases/assets/%d' % asset['id'], json.dumps({'name': name}).encode())


def publish(version, data):
    name = 'kagari-%s.xpi' % version
    updates = {'addons': {ADDON_ID: {'updates': [{'version': version, 'update_link': DOWNLOAD + name}]}}}
    rel = release()
    for asset in rel.get('assets', []):
        if asset['name'] in ('updates.json.next', 'updates.json.old'):
            api('DELETE', API + '/releases/assets/%d' % asset['id'])
    old = [asset for asset in rel.get('assets', [])
           if asset['name'] not in (name, 'updates.json.next', 'updates.json.old')]
    upload(rel, name, data, 'application/x-xpinstall')
    staged = upload(rel, 'updates.json.next', json.dumps(updates, indent=2).encode(), 'application/json')
    current = next((asset for asset in old if asset['name'] == 'updates.json'), None)
    if current:
        rename_asset(current, 'updates.json.old')
    try:
        rename_asset(staged, 'updates.json')
    except Exception:
        if current:
            rename_asset(current, 'updates.json')
        raise
    for asset in old:
        api('DELETE', API + '/releases/assets/%d' % asset['id'])
    print(version, DOWNLOAD + name)


def finish(version):
    data = signed_xpi(version)
    if data is None:
        print('%s は署名待ち。済んだら --resume %s' % (version, version))
        return 2
    publish(version, data)
    return 0


def main():
    if len(sys.argv) == 3 and sys.argv[1] == '--resume':
        return finish(sys.argv[2])
    with open(os.path.join(WEB, 'extension', 'manifest.json')) as f:
        version = next_version(json.load(f)['version'], amo_versions())
    submit(build(version))
    return finish(version)


if __name__ == '__main__':
    sys.exit(main())
