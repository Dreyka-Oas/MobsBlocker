"""Metadata of the built jars: jars.py [folder of the jars]."""
import glob, io, json, os, sys, zipfile

ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
SITE = 'https://mobs-blocker.persodreykaoas.workers.dev'
ISSUES = 'https://github.com/Dreyka-Oas/MobsBlocker/issues'


def properties(path):
    return dict(line.split('=', 1) for line in open(path).read().splitlines() if '=' in line and not line.startswith('#'))


def check(jar, loader, minecraft, common):
    version, oascore = common['mod_version'], common['oascore_version']
    wrong = []
    with zipfile.ZipFile(jar) as z:
        names = z.namelist()
        meta = {'fabric': 'fabric.mod.json', 'neoforge': 'META-INF/neoforge.mods.toml', 'forge': 'META-INF/mods.toml'}[loader]
        if loader == 'neoforge' and meta not in names:
            meta = 'META-INF/mods.toml'
        text = z.read(meta).decode()
        if '${' in text:
            wrong.append('unreplaced ${...}')
        for wanted in (version, minecraft, SITE, ISSUES, 'MIT'):
            if wanted not in text:
                wrong.append(f'{meta} lacks {wanted}')
        if 'LICENSE' not in names:
            wrong.append('no LICENSE')
        folder = 'META-INF/jars/' if loader == 'fabric' else 'META-INF/jarjar/'
        inside = [n for n in names if n.startswith(folder) and n.endswith('.jar')]
        expected = f'{folder}oascore-{loader}-{minecraft}-{oascore}.jar'
        if inside != [expected]:
            wrong.append(f'carries {inside}, wants {expected}')
        else:
            with zipfile.ZipFile(io.BytesIO(z.read(expected))) as carried:
                if not carried.namelist():
                    wrong.append('empty OasCore')
    return wrong


def main(folder):
    common = properties(f'{ROOT}/gradle.properties')
    cells = sorted(glob.glob(f'{ROOT}/versions/*/*'))
    failed = 0
    for cell in cells:
        loader, minecraft = cell.split(os.sep)[-2:]
        jar = f"{folder}/mobs_blocker-{loader}-{minecraft}-{common['mod_version']}.jar"
        wrong = check(jar, loader, minecraft, common) if os.path.exists(jar) else ['jar missing']
        failed += bool(wrong)
        if wrong:
            print(f'{loader}-{minecraft}: {"; ".join(wrong)}')
    print(f'jars {len(cells) - failed}/{len(cells)}')
    return 1 if failed or len(cells) != 26 else 0


if __name__ == '__main__':
    sys.exit(main(sys.argv[1] if len(sys.argv) > 1 else f'{ROOT}/build/jars'))
