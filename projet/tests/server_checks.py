"""The 55 checks of server.py on one server, in order: each part starts from the rules left by the one before."""
import json, os, re, shutil, sys, time
sys.path.append(os.path.expanduser('~/projets/oas/outils/mcweb'))
from game_clock import Clock
AT='8 200 8 {NoAI:1b,NoGravity:1b,PersistenceRequired:1b}'
ANIMALS=['cow','pig','sheep','chicken','rabbit','horse','wolf','fox','goat','donkey','llama']
def settings(file):
    return {k: v for group in json.load(open(file)).values() for k, v in group.items()}
def change(file, **new):
    j=json.load(open(file)); j['general'].update(new); json.dump(j,open(file,'w'))
def until(f,t=20):
    e=time.time()+t
    while time.time()<e:
        if f(): return True
        time.sleep(.2)
    return False
class World:
    """The world of the running server `s`, asked through its console `c`."""
    def __init__(w,s,ok): w.s=s; w.ok=ok; w.c=s.boot(1); w.wait=Clock(lambda command:w.c(command)).wait
    def by_hand(w,text):
        said=lambda:w.s.log(1).count(os.path.basename(w.s.cfg)+':'); n=said(); open(w.s.cfg,'w').write(text); until(lambda:said()>n,2.5); time.sleep(.3); w.wait(.2)
    def loaded(w): return until(lambda:'passed' in w.c('execute if loaded 8 200 8').lower())
    def count(w,t):
        m=re.search(r'(?:count|nombre)\D*(\d+)',w.c(f'execute if entity @e[type={t}]'),re.I); return int(m[1]) if m else 0
    def summon(w,t,at='8 200 8'): w.c(f'kill @e[type={t}]'); until(lambda:w.count(t)==0,5); w.c(f'summon {t} {at}'); w.wait(.3); return w.count(t)
    def egg(w,t):
        w.c(f'kill @e[type={t}]'); until(lambda:w.count(t)==0,5); n='Count:1b' if w.s.rank==0 else 'count:1'
        w.c('setblock 8 200 8 air'); w.c('setblock 8 199 8 air'); w.c(f'setblock 8 200 8 dispenser[facing=up]{{Items:[{{Slot:0b,id:"minecraft:{t}_spawn_egg",{n}}}]}}'); w.c('setblock 8 199 8 redstone_block'); w.wait(1); k=w.count(t); w.c('setblock 8 199 8 air'); w.c('setblock 8 200 8 air'); return k
    def land(w,x,wanted):
        w.c('kill @e[type=!player]'); w.c(f'forceload add {x} 48 {x+255} 303')
        g=until(lambda:'passed' in w.c(f'execute if loaded {x+250} 100 300').lower() and 'passed' in w.c(f'execute if loaded {x+8} 100 56').lower(),200); m=0
        for _ in range(12): 
            m=max(m,sum(w.count(a) for a in ANIMALS))
            if m and wanted: break
            time.sleep(.5)
        return m if g else -1
    def restart(w,rules,remove):
        w.s.stop(w.c); change(w.s.cfg,rules=rules,removeExistingMobs=remove); w.c=w.s.boot(3); w.loaded(); until(lambda:w.count('zombie')==1,10); w.wait(1)
def start(w):
    """Default settings, and a loaded place where nothing spawns by itself."""
    w.ok('config cree',os.path.exists(w.s.cfg)); j=settings(w.s.cfg) if os.path.exists(w.s.cfg) else {}
    w.ok('valeurs par defaut',j=={'enabled':True,'removeExistingMobs':True,'commandPermissionLevel':4,'rules':{}},j)
    w.c('difficulty normal'); w.c('gamerule doMobSpawning false'); w.c('gamerule spawn_mobs false'); w.c('gamerule doDaylightCycle false'); w.c('time set midnight'); w.c('forceload add 0 0 31 31')
    w.ok('zone prete',until(lambda:'passed' in w.c('execute if loaded 8 200 8').lower(),60),w.c('execute if loaded 8 200 8'))
def commands(w):
    """What /summon answers and does."""
    w.ok('zombie sans regle',w.summon('zombie')==1)
    r=w.c('spawnblocker add minecraft:zombie command'); w.ok('add command',w.summon('zombie')==0,r)
    r=w.c('summon zombie 8 200 8'); w.ok('refus annonce','blocks this command' in r and 'ummoned' not in r,r); r=w.c('execute positioned 8 200 8 run summon zombie'); w.ok('refus annonce par execute','ummoned' not in r and w.count('zombie')==0,r)
    r=w.c('summon husk 8 200 8'); w.ok('reponse du jeu gardee','ummoned' in r,r); r=w.c('summon lightning_bolt 8 200 8'); w.ok('reponse gardee, pas un mob','ummoned' in r,r)
    w.c('spawnblocker add zombie !command'); w.ok('!command laisse /summon',w.summon('zombie')==1)
def ways_and_groups(w):
    """Eggs, groups, exceptions and the global rule."""
    w.ok('!command bloque oeuf',w.egg('zombie')==0); w.ok('oeuf sans regle',w.egg('husk')>=1)
    w.c('spawnblocker add husk egg'); w.ok('egg bloque oeuf',w.egg('husk')==0); w.ok('egg laisse /summon',w.summon('husk')==1)
    w.c('spawnblocker preset monsters all'); w.ok('preset bloque',w.summon('creeper')==0); w.ok('preset laisse vache',w.summon('cow')==1)
    w.c('spawnblocker add creeper none'); w.ok('exception none',w.summon('creeper')==1)
    w.c('spawnblocker global all'); w.ok('global bloque vache',w.summon('cow')==0); w.c('summon armor_stand 8 200 8'); w.wait(.3); w.ok('global laisse armor_stand',w.count('armor_stand')>=1)
    r=w.c('spawnblocker list'); w.ok('list','minecraft:husk' in r and 'MONSTERS' in r,r); r=w.c('spawnblocker config'); w.ok('config dit ou aller','/oas mobs_blocker' in r,r); r=w.c('spawnblocker preset nothing all'); w.ok('groupe inconnu','nknown' in r,r)
    r=w.c('spawnblocker add husk blabla'); w.ok('regle inconnue','nknown' in r,r)
def file_by_hand(w):
    """The settings file changed while the server runs."""
    w.ok('json suit',settings(w.s.cfg)['rules'].get('minecraft:husk')==['egg'],open(w.s.cfg).read())
    change(w.s.cfg,rules={'minecraft:cow':['all']}); w.ok('fichier relu seul',until(lambda:'cow' in w.c('spawnblocker list') and 'husk' not in w.c('spawnblocker list')) and w.summon('cow')==0 and w.summon('zombie')==1)
    change(w.s.cfg,enabled=False); w.ok('mod eteint',until(lambda:'switched off' in w.c('spawnblocker list')) and w.summon('cow')==1)
    good=open(w.s.cfg).read(); w.by_hand('{oops'); w.ok('fichier casse sans effet','cow' in w.c('spawnblocker list')); open(w.s.cfg,'w').write(good); change(w.s.cfg,enabled=True,rules={}); until(lambda:'No active' in w.c('spawnblocker list'))
def riders(w):
    """A jockey made by a refused mob, and a rider let in whose mount is refused."""
    w.c('spawnblocker add chicken all'); w.c('kill @e[type=!player]'); w.wait(1.5)
    w.c('summon zombie 8 200 8 {NoAI:1b,NoGravity:1b}'); w.wait(.2)
    w.c('kill @e[type=zombie]'); w.wait(1.2); w.c('summon chicken 8 200 8 {Passengers:[{id:"minecraft:zombie",NoAI:1b,NoGravity:1b,PersistenceRequired:1b}]}'); w.wait(.4); w.ok('monture refusee',w.count('chicken')==0,w.count('zombie')); w.c('spawnblocker reset')
def guarantees(w):
    """G1, G3, G9 and G10: not a mob, order of the rules, removal, answer with data."""
    w.c('kill @e[type=!player]'); w.wait(1); w.c('spawnblocker global all'); w.c('spawnblocker preset misc all')
    boat='boat' if w.s.rank<2 else 'oak_boat'
    for thing in (boat,'arrow','armor_stand'):
        w.c(f'summon {thing} 8 200 8 {{NoGravity:1b}}'); w.wait(.3); w.ok(f'G1 pas un mob: {thing}',w.count(thing)>=1); w.c(f'kill @e[type={thing}]')
    w.c('spawnblocker preset creatures none'); w.ok('G3 groupe avant global',w.summon('cow')==1 and w.summon('zombie')==0)
    w.c('spawnblocker add cow all'); w.ok('G3 mob avant groupe',w.summon('cow')==0 and w.summon('pig')==1)
    w.c('spawnblocker reset'); w.c('spawnblocker add zombie command')
    r=w.c('summon zombie 8 200 8 {NoAI:1b}'); w.ok('G10 avec nbt: reponse vraie',('ummoned' in r)==(w.count('zombie')>0),r)
    w.c('spawnblocker add zombie all'); w.c('kill @e[type=zombie]'); r=w.c('summon zombie 8 200 8 {NoAI:1b}'); w.ok('G10 all avec nbt',w.count('zombie')==0 and 'ummoned' not in r,r)
    w.c('spawnblocker reset'); w.c('spawnblocker add husk all'); w.c('spawnblocker preset water all'); w.c('spawnblocker global egg')
    r=w.c('spawnblocker reload'); w.ok('G9 reload',r and 'nknown' not in r and 'ncorrect' not in r,r)
    for what in ('husk','preset water','global'):
        r=w.c(f'spawnblocker remove {what}'); w.ok(f'G9 remove {what}','nknown' not in r and 'ncorrect' not in r,r)
    w.ok('G9 tout retire',settings(w.s.cfg)['rules']=={},settings(w.s.cfg)); r=w.c('spawnblocker remove zombie'); w.ok('G9 remove absent','zombie' in r and settings(w.s.cfg)['rules']=={},r)
def broken_files(w):
    """G7: a broken file leaves the rules in use."""
    w.c('spawnblocker add zombie all'); good=open(w.s.cfg).read()
    for name,text in (('vide',''),('type faux',json.dumps({'general':{'enabled':True,'rules':'x'}})),('enorme','x'*2000000),('mob inconnu',json.dumps({'general':{'rules':{'no:thing':['all'],'minecraft:zombie':['all']}}}))):
        w.by_hand(text); w.ok(f'G7 fichier {name}','zombie' in w.c('spawnblocker list') and w.summon('zombie')==0); open(w.s.cfg,'w').write(good); time.sleep(2.5)
def new_land(w):
    """Animals made with new land come by nature."""
    w.c('spawnblocker reset'); w.c('kill @e[type=!player]'); w.wait(1)
    w.c('gamerule doMobSpawning true'); w.c('gamerule spawn_mobs true'); n1=0
    for x in (48,304,560,816,1072,1328,1584):
        n1=w.land(x,True); w.c('forceload remove all')
        if n1>0: break
    w.c('spawnblocker preset creatures natural'); n2=w.land(x+256,False); w.c('forceload remove all'); n2+=w.land(x+512,False); w.ok('nature: nouvelles terres',n1>0 and n2==0,f'sans {n1}, avec {n2}')
def after_restart(w):
    """G5, G11 and G12: mobs already there, rules kept, rider without its mount."""
    w.c('spawnblocker reset'); w.c('forceload remove all'); w.c('forceload add 0 0 31 31'); w.loaded(); w.wait(1)
    w.ok('cochon garde',w.summon('pig',AT)==1); w.c('save-all flush')
    stay='{NoGravity:1b,PersistenceRequired:1b,NoAI:1b'
    w.c(f'summon chicken 8 200 8 {stay},Passengers:[{{id:"minecraft:zombie",NoAI:1b,PersistenceRequired:1b}}]}}'); w.c('save-all flush')
    blocked={'minecraft:pig':['all'],'minecraft:chicken':['all']}
    w.restart(blocked,False); w.ok('G5 mobs gardes',w.count('pig')>=1 and w.count('chicken')==1); w.ok('G11 regle apres redemarrage','minecraft:pig' in w.c('spawnblocker list')); w.c('save-all flush')
    w.restart(blocked,True); w.ok('G5 mobs enleves',w.count('pig')==0 and w.count('chicken')==0)
    w.c.post(2,'execute as @e[type=zombie] on vehicle run say riding'); w.c('list'); w.ok('G12 cavalier sans monture',w.count('zombie')==1 and 'riding' not in w.s.log(3),w.count('zombie'))
    change(w.s.cfg,rules={},removeExistingMobs=True)
def old_files(w):
    """The three generations of old files, one per version line; the second and third can be there together."""
    w.s.stop(w.c); d=w.s.dir; line=w.s.rank%3
    shutil.rmtree(os.path.dirname(w.s.cfg)); os.makedirs(d+'/config/oas_work',exist_ok=True)
    if line==0:
        json.dump({'enabled':True,'remove_existing_mobs':True,'command_permission_level':3,'file_check_seconds':1,'rules':{'minecraft:pig':['all'],'minecraft:creeper':['all'],'minecraft:husk':[],'preset:water':[]}},open(d+'/config/oas/mobs_blocker.json','w'))
    else:
        open(d+'/config/oas_work/mobs.oas','w').write('minecraft:pig\n'); open(d+'/config/spawnblocker.json','w').write('["minecraft:creeper"]' if line==1 else '{"minecraft:creeper":["all","natural"],"minecraft:husk":[],"preset:water":[],"global_settings":["!egg","oops"]}')
    w.c=w.s.boot(2); j=settings(w.s.cfg); want={'minecraft:pig':['all'],'minecraft:creeper':['all']}
    if line!=1: want['minecraft:husk']=[]
    if line==2: want['global_settings']=['natural','spawner','command']
    w.ok('anciens fichiers repris',j['rules']==want and j['commandPermissionLevel']==(3 if line==0 else 4),j)
    w.loaded(); until(lambda:w.count('zombie')==1,2); w.wait(1); w.ok('mob deja la enleve',w.count('pig')==0); w.s.stop(w.c)
def logs(w):
    """No error of the mod in the two logs."""
    for n in (1,2):
        bad=[x for x in w.s.log(n).splitlines() if re.search(r'mobs.?blocker',x,re.I) and re.search(r'ERROR|WARN|Exception',x) and 'Assets URL' not in x and 'the old file' not in x and 'JsonSyntax' not in x and 'versioncheck' not in x.lower() and not (n==1 and 'mobs_blocker.json' in x)]
        w.ok(f'journal {n} propre',not bad,bad[:2])
def check(s,ok):
    w=World(s,ok)
    for part in (start,commands,ways_and_groups,file_by_hand,riders,guarantees,broken_files,new_land,after_restart,old_files,logs): part(w)
