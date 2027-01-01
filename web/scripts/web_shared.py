import io
import json
import os
import shutil
import subprocess
import urllib.request
import zipfile

REPO = 'shiro-ka/kagari'
API = 'https://api.github.com/repos/' + REPO
WEB = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
ROOT = os.path.dirname(WEB)
BUILD = os.path.join(ROOT, 'web-shared', 'build')
PARTS = [os.path.join('dist', 'wasmJs', 'productionLibrary'), os.path.join('generated', 'web-presenters')]


def git(*args):
    return subprocess.run(['git', *args], cwd=ROOT, check=True, capture_output=True, text=True).stdout


def api(url):
    req = urllib.request.Request(url, headers={'Accept': 'application/vnd.github+json'})
    req.add_unredirected_header('Authorization', 'Bearer ' + os.environ['GH_TOKEN'])
    with urllib.request.urlopen(req) as res:
        return res.read()


def require_clean_head():
    if git('status', '--porcelain').strip():
        raise SystemExit('コミットしていない変更がある')
    return git('rev-parse', 'HEAD').strip()


def install_for(commit):
    runs = json.loads(api(API + '/actions/workflows/kagari-extension.yml/runs?status=success&head_sha=' + commit))
    for run in runs.get('workflow_runs', []):
        artifacts = json.loads(api(API + '/actions/runs/%d/artifacts' % run['id']))['artifacts']
        artifact = next((a for a in artifacts if a['name'] == 'web-shared' and not a['expired']), None)
        if artifact is None:
            continue
        data = api(API + '/actions/artifacts/%d/zip' % artifact['id'])
        for part in PARTS:
            shutil.rmtree(os.path.join(BUILD, part), ignore_errors=True)
        zipfile.ZipFile(io.BytesIO(data)).extractall(BUILD)
        for part in PARTS:
            if not os.path.isdir(os.path.join(BUILD, part)):
                raise SystemExit('Actions の web-shared に %s が無い' % part)
        return run['id']
    raise SystemExit('%s を Actions で組んだ web-shared が無い。dev に push して kagari extension が成功してから流し直す' % commit[:9])


def web_ext(env):
    folder = os.path.join(WEB, 'scripts', 'web-ext')
    subprocess.run(['npm', 'ci', '--ignore-scripts', '--no-audit', '--no-fund'], cwd=folder, env=env, check=True,
                   stdout=subprocess.DEVNULL)
    return os.path.join(folder, 'node_modules', '.bin', 'web-ext')
