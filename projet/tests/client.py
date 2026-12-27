"""Each built jar played in mcweb: client.py [--join [--plain] | --forged] <loader>-<version>...

Without --join: the settings screen, then commands, spawner and nature, each result read in the log or the file.
With --join: the player joins the dedicated server of server.py, without then with operator rights.
With --plain too: the player has no mod.
With --forged: no game, a player written here sends made-up packets to the server (1.21.1 only). --join runs it too."""
import glob, json, os, re, subprocess, sys, time
sys.path.insert(0,os.path.dirname(os.path.abspath(__file__))); sys.dont_write_bytecode=True
import server
from forger import forged
from server_checks import until
ROOT=os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__)))); LOG=''; VERSION=server.properties(f'{ROOT}/gradle.properties')['mod_version']; SHOTS='/tmp/mobsblocker-shots'; os.makedirs(SHOTS,exist_ok=True)
def mc(*a,**k): return subprocess.run(['mcweb',*map(str,a)],capture_output=True,text=True,**k).stdout
def log(): return open(LOG,errors='replace').read() if LOG else ''
def started(out):
    """mcweb picks the first free place: its log and the folder of the game follow from it."""
    global LOG, SLOT
    m=re.search(r'"log": "([^"]+)"',mc('status')); LOG=m[1] if m else ''; m=re.search(r'slot(\d+)',LOG); SLOT=m[1] if m else ''
    return 'in the world' in out
def chat(text,t=4):
    for _ in range(3):
        n=len(log()); mc('key','KeyT'); time.sleep(.35); mc('type',text); time.sleep(.15); mc('key','Enter'); e=time.time()+t
        while time.time()<e:
            new=[l.split('[CHAT]',1)[1].strip() for l in log()[n:].splitlines() if '[CHAT]' in l]
            if any(l.startswith('<') for l in new): break
            if new: return ' '.join(new)
            time.sleep(.1)
        else: return ''
    return ''
def ready():
    for _ in range(10):
        if chat('/time set noon',3): return True
        mc('key','Escape'); time.sleep(1)
    return False
def say(t): chat('/title @s actionbar '+json.dumps({'text':t,'color':'gold'},ensure_ascii=False))
def count(sel):
    r=chat(f'/execute if entity @e[{sel}]'); m=re.search(r'(?:quantit|compte|count|total|nombre)[^0-9]*(\d+)',r,re.I); return int(m[1]) if m else 0 if re.search('chou|chec|ail',r) else -1
GROUPS, MOBS, SEARCH = (120,299), (120,359), (640,87)
EGG, ORDER = (1012,212), (1103,212)
MONSTERS_BACK = (1185,492)
def play(cell):
    l,v=cell.split('-',1); res=[]
    def ok(n,c,i=''): res.append((n,bool(c),str(i)[:200]))
    subprocess.run([sys.executable,'-I',os.path.expanduser('~/.claude/skills/resource-guard/scripts/guard.py'),'wait'],capture_output=True)
    out=mc('play',v,l,f'{ROOT}/build/jars/mobs_blocker-{l}-{v}-{VERSION}.jar','--lock','--rule','spawn_mobs=true','--new','--wait','240')
    if not started(out): return [('demarrage',False,out[-300:]+log()[-500:])]
    inst=next((os.path.dirname(m) for m in glob.glob(os.path.expanduser('~/.local/share/mcweb/instances/*/.mcweb-slot'),include_hidden=True) if open(m).read().strip()==SLOT),''); cfg=inst+'/config/oas/mobs_blocker/mobs_blocker.json'
    if not os.path.isdir(inst): mc('stop'); return [('dossier',False,f'slot={SLOT} log={LOG}')]
    ok('config cree',until(lambda:os.path.exists(cfg),5)); time.sleep(1.5)
    rules=lambda: json.load(open(cfg))['general']['rules']
    shot=lambda n: mc('shot',f'{SHOTS}/{cell}-{n}.png')
    ok('tchat pret',ready()); chat('/spawnblocker reset'); chat('/difficulty normal'); chat('/gamerule spawn_monsters true') if tuple(map(int,v.split('.')))>=(1,21,9) else None; chat('/time set midnight')
    def screen():
        mc('key','KeyT'); time.sleep(.35); mc('type','/oas mobs_blocker'); time.sleep(.15); mc('key','Enter'); time.sleep(.9)
    say('Test 1 : je bloque le creeper dans l’écran'); screen(); shot('1-general'); mc('click',*GROUPS); time.sleep(.3); shot('2-groupes'); mc('click',*MOBS); time.sleep(.3); shot('3-mobs')
    mc('click',*SEARCH); time.sleep(.2); mc('type','creeper'); time.sleep(.4); mc('click',*ORDER); a=until(lambda:rules().get('minecraft:creeper')==['command'],3); ok('clic Ordre',a,rules()); mc('click',*EGG); ok('clic Oeuf',until(lambda:rules().get('minecraft:creeper')==['egg','command'],3),rules()); time.sleep(.2); shot('4-creeper'); mc('key','Escape'); time.sleep(.4)
    near='distance=..14'
    r=chat('/summon creeper ~ ~1 ~2'); n=count(f'type=creeper,{near}'); ok('creeper refuse',n==0,(n,r)); chat('/summon cow ~ ~1 ~2'); n=count(f'type=cow,{near}'); ok('vache acceptee',n>=1,n); shot('5-vache')
    chat('/fill ~-9 ~-3 ~-9 ~9 ~6 ~9 air replace spawner')
    say('Test 2 : cage à zombies, puis bloquée'); chat('/kill @e[type=zombie]')
    chat('/setblock ~2 ~2 ~ spawner{SpawnData:{entity:{id:"minecraft:zombie"}},Delay:5s,MinSpawnDelay:10s,MaxSpawnDelay:20s,SpawnCount:4s,MaxNearbyEntities:6s,RequiredPlayerRange:16s}')
    ok('cage libre',until(lambda:count(f'type=zombie,{near}')>0,15)); chat('/spawnblocker add zombie spawner'); chat('/kill @e[type=zombie]'); time.sleep(4); n=count('type=zombie,distance=..7'); ok('cage bloquee',n==0,n); chat('/fill ~-9 ~-3 ~-9 ~9 ~6 ~9 air replace spawner')
    say('Test 3 : la nuit, puis monstres de la nature bloqués'); chat('/spawnblocker reset'); wild=lambda:sum(max(0,count(f'type={t}')) for t in ('zombie','skeleton','creeper','spider'))
    ok('nature libre',until(lambda:wild()>0,45)); chat('/spawnblocker preset monsters natural'); chat('/kill @e[type=!player]'); time.sleep(1.2); chat('/kill @e[type=!player]'); time.sleep(12); shot('5b-nature'); n=wild(); ok('nature bloquee',n==0,(n,rules(),{t:count(f'type={t}') for t in ('zombie','skeleton','creeper','spider')},chat('/kill @e[type=!player]')))
    screen(); mc('click',*GROUPS); time.sleep(.3); shot('6-groupes'); mc('click',*MONSTERS_BACK); ok('clic remettre',until(lambda:'preset:monsters' not in rules(),3),rules()); mc('key','Escape'); chat('/spawnblocker reset'); chat('/time set noon'); say('Tout est bon')
    bad=[x[:200] for x in log().splitlines() if re.search(r'mobs.?blocker',x,re.I) and re.search(r'ERROR|/WARN|Exception',x) and 'the old file' not in x and not re.search(r'version.?check',x,re.I)]; ok('journal propre',not bad,bad[:2]); open(f'{SHOTS}/{cell}-play.log','w').write(log()); mc('stop')
    return res
def join(cell):
    l,v=cell.split('-',1)
    def visit(c,port,cfg,ok):
        if v=='1.21.1' and not plain:
            forged(c,port,cfg,ok)
            if only: return
        out=mc('play',v,l,*([] if plain else [f'{ROOT}/build/jars/mobs_blocker-{l}-{v}-{VERSION}.jar']),'--lock','--join',f'127.0.0.1:{port}','--wait','240')
        ok('serveur rejoint',started(out),out[-300:]); time.sleep(2); who=re.search(r': *(\w+)',c('list'))[1]
        rules=lambda: json.load(open(cfg))['general']['rules']
        def creeper(shot):
            mc('key','KeyT'); time.sleep(.35); mc('type','/oas mobs_blocker'); time.sleep(.15); mc('key','Enter'); time.sleep(3); mc('shot',f'{SHOTS}/{cell}-{shot}-ouvert.png')
            mc('click',*SEARCH); time.sleep(.2); mc('type','creeper'); time.sleep(.5); mc('click',*ORDER); time.sleep(1); mc('shot',f'{SHOTS}/{cell}-{shot}.png'); mc('key','Escape'); time.sleep(.4)
        if plain:
            c(f'op {who}'); time.sleep(.7); r=chat('/spawnblocker add creeper command'); ok('sans le mod, commande acceptee',rules().get('minecraft:creeper')==['command'],r)
            r=chat('/summon creeper ~ ~1 ~2'); ok('sans le mod, refus lisible','Mobs Blocker' in r and 'cmd.spawnblocker' not in r,r); mc('stop'); return
        c(f'deop {who}')
        for level in range(5):
            j=json.load(open(cfg)); j['general'].update(rules={},commandPermissionLevel=level); json.dump(j,open(cfg,'w')); time.sleep(2.5)
            r=chat('/spawnblocker add creeper command'); time.sleep(1); ok(f'G8 joueur simple, niveau {level}',(rules()!={})==(level==0),(r,rules()))
        j=json.load(open(cfg)); j['general'].update(rules={},commandPermissionLevel=4); json.dump(j,open(cfg,'w')); time.sleep(2.5)
        r=c('spawnblocker list'); ok('G14 serveur repond en anglais','No active rules' in r,r)
        r=chat('/oas mobs_blocker'); ok('ecran refuse sans droits','rateur' in r,r)
        c(f'op {who}'); time.sleep(.7); creeper('join-operateur'); ok('operateur change une regle',rules().get('minecraft:creeper')==['command'],rules())
        r=chat('/summon creeper ~ ~1 ~2'); ok('refus dit en francais','bloque cet ordre' in r,r)
        r=chat('/spawnblocker list'); ok('liste en francais','creeper' in r or 'actives' in r,r)
        bad=[x[:200] for x in log().splitlines() if re.search(r'mobs.?blocker|oascore',x,re.I) and re.search(r'ERROR|/WARN|Exception',x) and 'the old file' not in x and 'versioncheck' not in x.lower()]; ok('journal du joueur propre',not bad,bad[:2]); open(f'{SHOTS}/{cell}-join.log','w').write(log()); mc('stop')
    return server.run(cell,visit)[1]
joined='--join' in sys.argv; plain='--plain' in sys.argv; only='--forged' in sys.argv
if __name__=='__main__':
    for cell in [a for a in sys.argv[1:] if not a.startswith('--')]:
        t=time.time()
        try: r=(join if joined or only else play)(cell)
        except Exception as e: r=[('ARRET',False,repr(e))]
        bad=[x for x in r if not x[1]]; print(cell,f'{len(r)-len(bad)}/{len(r)}',f'{time.time()-t:.0f} s',flush=True)
        for x in bad: print('   ',x[0],'|',x[2],flush=True)
