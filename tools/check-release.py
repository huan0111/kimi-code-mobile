"""Check public download links, build versions and optional Git homepage summaries offline."""
import argparse
import json
from pathlib import Path
import re
import subprocess
import xml.etree.ElementTree as ET

root = Path(__file__).resolve().parents[1]
parser = argparse.ArgumentParser(description=__doc__)
parser.add_argument('apk', nargs='?', type=Path, help='official APK for filename and size checks')
parser.add_argument('--git', action='store_true', help='check last commit messages for top-level entries in HEAD')
args = parser.parse_args()
android = '{http://schemas.android.com/apk/res/android}'
manifest = ET.parse(root / 'AndroidManifest.xml').getroot()
version = manifest.attrib[android + 'versionName']
code = manifest.attrib[android + 'versionCode']
filename = f'Kimi-Code-Mobile-{version}.apk'
errors = []


def check(condition, message):
    if not condition:
        errors.append(message)


def git(*params):
    return subprocess.check_output(['git', *params], cwd=root, encoding='utf-8').strip()


build = (root / 'build.sh').read_text(encoding='utf-8').splitlines()
check(f'VERSION_NAME="{version}"' in build and f'VERSION_CODE={code}' in build,
      'build.sh and AndroidManifest.xml disagree')
page = (root / 'docs/index.html').read_text(encoding='utf-8')
readme = (root / 'README.md').read_text(encoding='utf-8')
metadata = json.loads(page.split('<script type="application/ld+json">', 1)[1].split('</script>', 1)[0])
urls = {f'https://{host}/huan0111/kimi-code-mobile{suffix}/releases/download/{version}/{filename}'
        for host, suffix in [('github.com', ''), ('cnb.cool', '/-')]}
for name, text in [('README.md', readme), ('docs/index.html', page)]:
    found = set(re.findall(r'https://[^\s"()<>]+/releases/download/[^\s"()<>]+\.apk', text))
    check(found == urls and f'{version} 正式版' in text, f'{name}: check version and APK links')
    check(not re.search(r'\d+\.\d+\.\d+-ka01\.\d+', text), f'{name}: legacy release identifier')
for mode in ['light', 'dark']:
    image = f'assets/projects-{mode}.png'
    check(image in readme and (root / image).is_file(), f'Missing preview or link: {image}')
check(metadata['softwareVersion'] == version and metadata['downloadUrl'] in urls, 'Check product metadata')
if args.apk:
    check(args.apk.name == filename, f'Expected {filename}')
    check(int(metadata['fileSize']) == args.apk.stat().st_size, 'Update fileSize in docs/index.html')
if args.git:
    if Path(git('rev-parse', '--show-toplevel')).resolve() != root:
        parser.error('Run --git in a checkout of this repository')
    for entry in git('ls-tree', '--name-only', 'HEAD').splitlines():
        subject = git('log', '-1', '--format=%s', '--', entry)
        print(f'{entry}\t{subject}')
        check(not re.search(r'-ka01\.\d+|^(?:发布\s*)?v?\d+\.\d+|当前版本\s*\d+\.\d+|\d+\.\d+\s*版本名', subject),
              f'{entry}: use a descriptive commit subject without a release number')
if errors:
    raise SystemExit('\n'.join(errors))
print(f'OK  {filename}')
