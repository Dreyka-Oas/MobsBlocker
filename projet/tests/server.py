"""Each built jar on the dedicated server of its version, checked by rcon: server.py <loader>-<version>... (all when none).

client.py --join gives its own checks to run() as `visit`. N=2 servers at once. Folders of failed servers stay in /tmp/blocker-servers, with their logs."""
import json, os, re, shutil, socket, struct, subprocess, sys, time, urllib.request, urllib.parse
from concurrent.futures import ThreadPoolExecutor
ROOT=os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__)))); BASE='/tmp/blocker-servers'
VERS="1.20.1 1.21.1 1.21.4 1.21.8 1.21.11 26.1.2 26.2 26.3 26.4.1".split()
def properties(path):
    return dict(x.split('=',1) for x in open(path).read().splitlines() if '=' in x)
def props(cell):
    l,v=cell.split('-',1); return properties(f'{ROOT}/versions/{l}/{v}/gradle.properties')
def settings(file):
    return {k: v for group in json.load(open(file)).values() for k, v in group.items()}
def change(file, **new):
    j=json.load(open(file)); j['general'].update(new); json.dump(j,open(file,'w'))
def get(url,path):
    if not os.path.exists(path):
        r=urllib.request.Request(url,headers={'User-Agent':'mod-test'}); open(path+'.p','wb').write(urllib.request.urlopen(r,timeout=120).read()); os.rename(path+'.p',path)
class Rcon:
    def __init__(s,port):
        s.s=socket.create_connection(('127.0.0.1',port),timeout=90); s.n=0; s.send(3,'x')
    def post(s,t,b):
        s.n+=1; d=struct.pack('<ii',s.n,t)+b.encode()+b'\0\0'; s.s.sendall(struct.pack('<i',len(d))+d)
    def send(s,t,b):
        s.post(t,b)
        while True:
            r=s.rd(struct.unpack('<i',s.rd(4))[0])
            if struct.unpack('<i',r[:4])[0] in (s.n,-1): return r[8:-2].decode('utf8','replace')
    def rd(s,n):
        b=b''
        while len(b)<n:
            c=s.s.recv(n-len(b))
            if not c: raise EOFError
            b+=c
        return b
    def __call__(s,c):
        try: return s.send(2,c)
        except TimeoutError: raise TimeoutError('no answer to: '+c[:200])
def run(cell, visit=None, jar=None, keep=False, shift=0):
    l,v=cell.split('-',1); p=props(cell); i=VERS.index(v); d=f'{BASE}/{cell}'; port=26000+10*i+{'fabric':0,'neoforge':1,'forge':2}[l]+shift
    if not keep: shutil.rmtree(d,ignore_errors=True)
    os.makedirs(d+'/mods',exist_ok=keep); java=f"/usr/lib/jvm/java-{p['java_version']}-openjdk/bin/java"
    env=dict(os.environ,JAVA_HOME=os.path.dirname(os.path.dirname(java)),PATH=os.path.dirname(java)+':'+os.environ['PATH']); env.pop('LD_LIBRARY_PATH',None)
    res=[]; proc=None
    def ok(name,cond,info=''): res.append((name,bool(cond),str(info)[:200]))
    try:
        for old in os.listdir(d+'/mods'):
            if old.startswith('mobs_blocker'): os.remove(f'{d}/mods/{old}')
        shutil.copy(jar or f"{ROOT}/build/jars/mobs_blocker-{l}-{v}-{properties(ROOT+"/gradle.properties")["mod_version"]}.jar",d+'/mods/')
        if l=='fabric':
            get(f"https://meta.fabricmc.net/v2/versions/loader/{v}/{p['loader_version']}/1.1.1/server/jar",d+'/server.jar')
            q=urllib.parse.quote(json.dumps([v])); r=json.load(urllib.request.urlopen(urllib.request.Request(f'https://api.modrinth.com/v2/project/fabric-api/version?game_versions={q}',headers={'User-Agent':'mod-test'}),timeout=60))
            f=[x for x in r if x['version_number']==p['fabric_version']][0]['files'][0]; get(f['url'],f"{d}/mods/{f['filename']}")
            cmd=[java,'-Xmx1400M','-jar','server.jar','nogui']
        else:
            if l=='neoforge': u=f"https://maven.neoforged.net/releases/net/neoforged/neoforge/{p['loader_version']}/neoforge-{p['loader_version']}-installer.jar"; opt='--install-server'
            else: n=f"{v}-{p['loader_version']}"; u=f"https://maven.minecraftforge.net/net/minecraftforge/forge/{n}/forge-{n}-installer.jar"; opt='--installServer'
            get(u,d+'/i.jar'); r=subprocess.run([java,'-jar','i.jar',opt],cwd=d,env=env,capture_output=True,text=True,timeout=600)
            if r.returncode: raise RuntimeError('installer '+r.stdout[-400:]+r.stderr[-300:])
            a=[os.path.join(x,'unix_args.txt') for x,_,fs in os.walk(d+'/libraries') if 'unix_args.txt' in fs]
            cmd=[java,'-Xmx1400M']+(['@'+a[0]] if a else ['-jar',[x for x in os.listdir(d) if x.startswith('forge-') and x.endswith('.jar')][0]])+['nogui']
        open(d+'/eula.txt','w').write('eula=true\n')
        open(d+'/server.properties','w').write(f'online-mode=false\nwhite-list=false\nserver-port={port+200}\nenable-rcon=true\nrcon.port={port}\nrcon.password=x\nlevel-seed=42\nview-distance=4\nsimulation-distance=4\nserver-ip=127.0.0.1\nmax-tick-time=-1\nmax-players=200\nallow-flight=true\npause-when-empty-seconds=-1\nspawn-protection=0\nop-permission-level={os.environ.get("OP_LEVEL","4")}\n')
        cfg=d+'/config/oas/mobs_blocker/mobs_blocker.json'
        def boot(n):
            nonlocal proc
            lg=open(f'{d}/boot{n}.log','w'); proc=subprocess.Popen(['nice','-n','10']+cmd,cwd=d,env=env,stdin=subprocess.PIPE,stdout=lg,stderr=subprocess.STDOUT)
            t=time.time()
            while time.time()-t<420:
                if proc.poll() is not None: raise RuntimeError('server stopped: '+open(f'{d}/boot{n}.log',errors='replace').read()[-900:])
                if 'RCON running' in open(f'{d}/boot{n}.log',errors='replace').read(): return Rcon(port)
                time.sleep(.5)
            raise RuntimeError('no start')
        def stop(c):
            try: c('stop')
            except (OSError,EOFError): pass
            proc.wait(120)
        def until(f,t=20):
            e=time.time()+t
            while time.time()<e:
                if f(): return True
                time.sleep(.25)
            return False
        def count(c,t):
            m=re.search(r'(?:count|nombre)\D*(\d+)',c(f'execute if entity @e[type={t}]'),re.I); return int(m[1]) if m else 0
        c=boot(1)
        if visit: visit(c,port+200,cfg,ok); stop(c); return cell,res
        ok('config cree',os.path.exists(cfg)); j=settings(cfg) if os.path.exists(cfg) else {}
        ok('valeurs par defaut',j=={'enabled':True,'removeExistingMobs':True,'commandPermissionLevel':4,'rules':{}},j)
        c('difficulty normal'); c('gamerule doMobSpawning false'); c('gamerule spawn_mobs false'); c('gamerule doDaylightCycle false'); c('time set midnight'); c('forceload add 0 0 31 31')
        ok('zone prete',until(lambda:'passed' in c('execute if loaded 8 200 8').lower() ,60),c('execute if loaded 8 200 8'))
        at='8 200 8 {NoAI:1b,NoGravity:1b,PersistenceRequired:1b}'
        def summon(t,at='8 200 8'): c(f'kill @e[type={t}]'); until(lambda:count(c,t)==0,5); c(f'summon {t} {at}'); time.sleep(.3); return count(c,t)
        ok('zombie sans regle',summon('zombie')==1)
        r=c('spawnblocker add minecraft:zombie command'); ok('add command',summon('zombie')==0,r)
        r=c('summon zombie 8 200 8'); ok('refus annonce','blocks this command' in r and 'ummoned' not in r,r); r=c('execute positioned 8 200 8 run summon zombie'); ok('refus annonce par execute','ummoned' not in r and count(c,'zombie')==0,r)
        r=c('summon husk 8 200 8'); ok('reponse du jeu gardee','ummoned' in r,r); r=c('summon lightning_bolt 8 200 8'); ok('reponse gardee, pas un mob','ummoned' in r,r)
        c('spawnblocker add zombie !command'); ok('!command laisse /summon',summon('zombie')==1)
        def egg(t):
            c(f'kill @e[type={t}]'); until(lambda:count(c,t)==0,5); n='Count:1b' if i==0 else 'count:1'
            c('setblock 8 200 8 air'); c('setblock 8 199 8 air'); c(f'setblock 8 200 8 dispenser[facing=up]{{Items:[{{Slot:0b,id:"minecraft:{t}_spawn_egg",{n}}}]}}'); c('setblock 8 199 8 redstone_block'); time.sleep(1); k=count(c,t); c('setblock 8 199 8 air'); c('setblock 8 200 8 air'); return k
        ok('!command bloque oeuf',egg('zombie')==0); ok('oeuf sans regle',egg('husk')>=1)
        c('spawnblocker add husk egg'); ok('egg bloque oeuf',egg('husk')==0); ok('egg laisse /summon',summon('husk')==1)
        c('spawnblocker preset monsters all'); ok('preset bloque',summon('creeper')==0); ok('preset laisse vache',summon('cow')==1)
        c('spawnblocker add creeper none'); ok('exception none',summon('creeper')==1)
        c('spawnblocker global all'); ok('global bloque vache',summon('cow')==0); c('summon armor_stand 8 200 8'); time.sleep(.3); ok('global laisse armor_stand',count(c,'armor_stand')>=1)
        r=c('spawnblocker list'); ok('list','minecraft:husk' in r and 'MONSTERS' in r,r); r=c('spawnblocker config'); ok('config dit ou aller','/oas mobs_blocker' in r,r); r=c('spawnblocker preset nothing all'); ok('groupe inconnu','nknown' in r,r)
        r=c('spawnblocker add husk blabla'); ok('regle inconnue','nknown' in r,r)
        ok('json suit',settings(cfg)['rules'].get('minecraft:husk')==['egg'],open(cfg).read())
        change(cfg,rules={'minecraft:cow':['all']}); ok('fichier relu seul',until(lambda:'cow' in c('spawnblocker list') and 'husk' not in c('spawnblocker list')) and summon('cow')==0 and summon('zombie')==1)
        change(cfg,enabled=False); ok('mod eteint',until(lambda:'switched off' in c('spawnblocker list')) and summon('cow')==1)
        good=open(cfg).read(); open(cfg,'w').write('{oops'); time.sleep(2.5); ok('fichier casse sans effet','cow' in c('spawnblocker list')); open(cfg,'w').write(good); change(cfg,enabled=True,rules={}); until(lambda:'No active' in c('spawnblocker list'))
        # Passengers: a jockey made by a refused mob, and a rider let in whose mount is refused.
        c('spawnblocker add chicken all'); c('kill @e[type=!player]'); time.sleep(1.5)
        c('summon zombie 8 200 8 {NoAI:1b,NoGravity:1b}'); time.sleep(.2)
        c('kill @e[type=zombie]'); time.sleep(1.2); c('summon chicken 8 200 8 {Passengers:[{id:"minecraft:zombie",NoAI:1b,NoGravity:1b,PersistenceRequired:1b}]}'); time.sleep(.4); ok('monture refusee',count(c,'chicken')==0,count(c,'zombie')); c('spawnblocker reset')
        c('kill @e[type=!player]'); time.sleep(1); c('spawnblocker global all'); c('spawnblocker preset misc all')
        boat='boat' if i<2 else 'oak_boat'
        for thing in (boat,'arrow','armor_stand'):
            c(f'summon {thing} 8 200 8 {{NoGravity:1b}}'); time.sleep(.3); ok(f'G1 pas un mob: {thing}',count(c,thing)>=1); c(f'kill @e[type={thing}]')
        c('spawnblocker preset creatures none'); ok('G3 groupe avant global',summon('cow')==1 and summon('zombie')==0)
        c('spawnblocker add cow all'); ok('G3 mob avant groupe',summon('cow')==0 and summon('pig')==1)
        c('spawnblocker reset'); c('spawnblocker add zombie command')
        r=c('summon zombie 8 200 8 {NoAI:1b}'); ok('G10 avec nbt: reponse vraie',('ummoned' in r)==(count(c,'zombie')>0),r)
        c('spawnblocker add zombie all'); c('kill @e[type=zombie]'); r=c('summon zombie 8 200 8 {NoAI:1b}'); ok('G10 all avec nbt',count(c,'zombie')==0 and 'ummoned' not in r,r)
        c('spawnblocker reset'); c('spawnblocker add husk all'); c('spawnblocker preset water all'); c('spawnblocker global egg')
        r=c('spawnblocker reload'); ok('G9 reload',r and 'nknown' not in r and 'ncorrect' not in r,r)
        for what in ('husk','preset water','global'):
            r=c(f'spawnblocker remove {what}'); ok(f'G9 remove {what}','nknown' not in r and 'ncorrect' not in r,r)
        ok('G9 tout retire',settings(cfg)['rules']=={},settings(cfg)); r=c('spawnblocker remove zombie'); ok('G9 remove absent','zombie' in r and settings(cfg)['rules']=={},r)
        c('spawnblocker add zombie all'); good=open(cfg).read()
        for name,text in (('vide',''),('type faux',json.dumps({'general':{'enabled':True,'rules':'x'}})),('enorme','x'*2000000),('mob inconnu',json.dumps({'general':{'rules':{'no:thing':['all'],'minecraft:zombie':['all']}}}))):
            open(cfg,'w').write(text); time.sleep(2.5); ok(f'G7 fichier {name}','zombie' in c('spawnblocker list') and summon('zombie')==0); open(cfg,'w').write(good); time.sleep(2.5)
        c('spawnblocker reset'); c('kill @e[type=!player]'); time.sleep(1)
        # Animals made with new land: natural.
        an=['cow','pig','sheep','chicken','rabbit','horse','wolf','fox','goat','donkey','llama']
        def land(x):
            c('kill @e[type=!player]'); c(f'forceload add {x} 48 {x+255} 303')
            g=until(lambda:'passed' in c(f'execute if loaded {x+250} 100 300').lower() and 'passed' in c(f'execute if loaded {x+8} 100 56').lower(),200)
            m=0
            for _ in range(12):
                m=max(m,sum(count(c,a) for a in an)); time.sleep(.5)
            return m if g else -1
        c('gamerule doMobSpawning true'); c('gamerule spawn_mobs true'); n1=0
        for x in (48,304,560,816,1072,1328,1584):
            n1=land(x); c('forceload remove all')
            if n1>0: break
        c('spawnblocker preset creatures natural'); n2=land(x+256); c('forceload remove all'); n2+=land(x+512); ok('nature: nouvelles terres',n1>0 and n2==0,f'sans {n1}, avec {n2}')
        c('spawnblocker reset'); c('forceload remove all'); c('forceload add 0 0 31 31'); until(lambda:'passed' in c('execute if loaded 8 200 8').lower()); time.sleep(1)
        ok('cochon garde',summon('pig',at)==1); c('save-all flush')
        def restart(rules,remove):
            nonlocal c
            stop(c); change(cfg,rules=rules,removeExistingMobs=remove); c=boot(3)
            until(lambda:'passed' in c('execute if loaded 8 200 8').lower()); time.sleep(3)
        stay='{NoGravity:1b,PersistenceRequired:1b,NoAI:1b'
        c(f'summon chicken 8 200 8 {stay},Passengers:[{{id:"minecraft:zombie",NoAI:1b,PersistenceRequired:1b}}]}}'); c('save-all flush')
        blocked={'minecraft:pig':['all'],'minecraft:chicken':['all']}
        restart(blocked,False); ok('G5 mobs gardes',count(c,'pig')>=1 and count(c,'chicken')==1); ok('G11 regle apres redemarrage','minecraft:pig' in c('spawnblocker list')); c('save-all flush')
        restart(blocked,True); ok('G5 mobs enleves',count(c,'pig')==0 and count(c,'chicken')==0)
        c.post(2,'execute as @e[type=zombie] on vehicle run say riding'); r=c('list'); ok('G12 cavalier sans monture',count(c,'zombie')==1 and 'riding' not in open(f'{d}/boot3.log',errors='replace').read(),count(c,'zombie'))
        change(cfg,rules={},removeExistingMobs=True)
        stop(c)
        # The three generations of old files, one per version line; the second and third can be there together.
        shutil.rmtree(os.path.dirname(cfg)); os.makedirs(d+'/config/oas_work',exist_ok=True)
        if i%3==0:
            json.dump({'enabled':True,'remove_existing_mobs':True,'command_permission_level':3,'file_check_seconds':1,'rules':{'minecraft:pig':['all'],'minecraft:creeper':['all'],'minecraft:husk':[],'preset:water':[]}},open(d+'/config/oas/mobs_blocker.json','w'))
        else:
            open(d+'/config/oas_work/mobs.oas','w').write('minecraft:pig\n'); open(d+'/config/spawnblocker.json','w').write('["minecraft:creeper"]' if i%3==1 else '{"minecraft:creeper":["all","natural"],"minecraft:husk":[],"preset:water":[],"global_settings":["!egg","oops"]}')
        c=boot(2); j=settings(cfg); want={'minecraft:pig':['all'],'minecraft:creeper':['all']}
        if i%3!=1: want['minecraft:husk']=[]
        if i%3==2: want['global_settings']=['natural','spawner','command']
        ok('anciens fichiers repris',j['rules']==want and j['commandPermissionLevel']==(3 if i%3==0 else 4),j)
        until(lambda:'passed' in c('execute if loaded 8 200 8').lower()); time.sleep(2); ok('mob deja la enleve',count(c,'pig')==0); stop(c)
        for n in (1,2):
            bad=[x for x in open(f'{d}/boot{n}.log',errors='replace') if re.search(r'mobs.?blocker',x,re.I) and re.search(r'ERROR|WARN|Exception',x) and 'Assets URL' not in x and 'the old file' not in x and 'JsonSyntax' not in x and 'versioncheck' not in x.lower() and not (n==1 and 'mobs_blocker.json' in x)]
            ok(f'journal {n} propre',not bad,bad[:2])
    except Exception as e: ok('ARRET',False,repr(e)[-900:]); res[-1]=('ARRET',False,repr(e)[-900:])
    finally:
        if proc and proc.poll() is None:
            if any(r[0]=='ARRET' for r in res):
                open(d+'/stack.txt','w').write(subprocess.run([java[:-4]+'jstack',str(proc.pid)],capture_output=True,text=True,timeout=60).stdout)
            proc.kill(); proc.wait()
        if not keep and res and all(r[1] for r in res): shutil.rmtree(d,ignore_errors=True)
    return cell,res
if __name__=='__main__':
    os.makedirs(BASE,exist_ok=True)
    with ThreadPoolExecutor(int(os.environ.get('N','2'))) as ex:
        for cell,res in ex.map(run,sys.argv[1:] or [f'{l}-{v}' for v in VERS for l in ('fabric','neoforge','forge') if (v,l)!=('1.20.1','neoforge')]):
            bad=[r for r in res if not r[1]]; print(cell,f'{len(res)-len(bad)}/{len(res)}','OK' if not bad else '',flush=True)
            for r in bad: print('   ',r[0],'|',r[2],flush=True)
