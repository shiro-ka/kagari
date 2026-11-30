import json
import os
import subprocess
import sys
import tempfile

WEB = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
ROOT = os.path.dirname(WEB)
NODE_BIN = os.path.expanduser('~/App/node/bin')
WASM_DIR = os.path.join(ROOT, 'web-shared', 'build', 'dist', 'wasmJs', 'productionLibrary')


def node_env():
    return dict(os.environ, NODE_USE_ENV_PROXY='1', PATH=NODE_BIN + ':' + os.environ.get('PATH', ''))


def git(*args):
    return subprocess.run(['git', *args], cwd=ROOT, check=True, capture_output=True, text=True).stdout


def main():
    if len(sys.argv) != 2:
        raise SystemExit('使い方: release-listed.py <amo-metadata.json>')
    metadata = os.path.abspath(sys.argv[1])
    if git('status', '--porcelain').strip():
        raise SystemExit('コミットしていない変更がある')
    if not os.path.isdir(WASM_DIR):
        raise SystemExit('web-shared の組み立て結果が無い: ' + WASM_DIR)

    with open(os.path.join(WEB, 'extension', 'manifest.json')) as f:
        manifest = json.load(f)
    version = manifest['version']
    if 'update_url' in manifest['browser_specific_settings']['gecko']:
        raise SystemExit('manifest に update_url がある')

    subprocess.run(['node', 'scripts/build-extension.mjs'], cwd=WEB, env=node_env(), check=True, stdout=sys.stderr)

    out = tempfile.mkdtemp()
    source = os.path.join(out, 'kagari-source-%s.zip' % version)
    git('archive', '--format=zip', '-o', source, 'HEAD')

    subprocess.run(['npx', '-y', 'web-ext@8', 'sign', '--channel=listed', '--source-dir', os.path.join(WEB, 'build'),
                    '--artifacts-dir', out, '--upload-source-code', source, '--amo-metadata', metadata,
                    '--approval-timeout', '0'], check=True, env=node_env(), stdout=sys.stderr)
    print(version, git('rev-parse', 'HEAD').strip(), source)


if __name__ == '__main__':
    sys.exit(main())
