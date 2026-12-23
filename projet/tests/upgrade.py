"""A world and rules made by the published 1.2.0 jar, then the new jar put in: upgrade.py <loader>-<version>."""
import glob, json, os, sys, time
sys.path.insert(0,os.path.dirname(os.path.abspath(__file__))); sys.dont_write_bytecode=True
import server, server_checks
cell=sys.argv[1]; l,v=cell.split('-',1); server.BASE='/tmp/mobsblocker-upgrade'; os.makedirs(server.BASE,exist_ok=True)
old=f'{server.BASE}/mobs_blocker-1.2.0.jar'
def published():
    q=json.load(server.urllib.request.urlopen(server.urllib.request.Request('https://api.modrinth.com/v2/project/mobsblocker/version',headers={'User-Agent':'mod-test'}),timeout=60))
    return next(x for x in q if x['version_number']=='1.2.0' and l in x['loaders'] and v in x['game_versions'])['files'][0]['url']
server.get(published(),old)
RULES=['zombie command','skeleton egg','creeper natural','cow !command']
before={}
def make(c,port,cfg,ok):
    d=f'{server.BASE}/{cell}'
    for r in RULES: c(f'spawnblocker add minecraft:{r}')
    c('setblock 3 100 3 diamond_block'); c('save-all flush'); time.sleep(2)
    file=glob.glob(d+'/config/spawnblocker.json')
    ok('1.2.0 ecrit ses regles',bool(file),os.listdir(d+'/config'))
    if file: before.update(json.load(open(file[0])))
    ok('1.2.0 a les 4 regles',len(before)==4,before)
def check(c,port,cfg,ok):
    rules=server_checks.settings(cfg)['rules'] if os.path.exists(cfg) else {}
    ways=['natural','spawner','egg','command']
    want={k:sorted(w for w in ways if '!'+w not in x) if any(y.startswith('!') for y in x) else sorted(x) for k,x in before.items()}
    ok('regles gardees',{k:sorted(x) for k,x in rules.items()}==want,(before,rules))
    c('forceload add 0 0 15 15'); time.sleep(3)
    ok('monde garde','passed' in c('execute if block 3 100 3 diamond_block').lower())
    r=c('summon zombie 3 101 3'); ok('regle appliquee','blocks this command' in r,r)
server.shutil.rmtree(f"{server.BASE}/{cell}",ignore_errors=True)
res=server.run(cell,make,jar=old,shift=300)[1]
res+=server.run(cell,check,shift=300)[1]
log=open(f'{server.BASE}/{cell}/boot1.log',errors='replace').read()
res.append(('journal propre',not [x for x in log.splitlines() if 'mobs_blocker' in x.lower() and '/ERROR' in x],''))
bad=[x for x in res if not x[1]]; print('upgrade',cell,f'{len(res)-len(bad)}/{len(res)}',flush=True)
for x in bad: print('   ',x[0],'|',x[2],flush=True)
