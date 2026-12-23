"""Each built jar played in mcweb: client.py [--join [--plain] | --forged] <loader>-<version>...

Without --join: the settings screen, then commands, spawner and nature, each result read in the log or the file.
With --join: the player joins the dedicated server of server.py, without then with operator rights.
With --plain too: the player has no mod.
With --forged: no game, a player written here sends made-up packets to the server (1.21.1 only). --join runs it too."""
import collections, glob, json, os, re, socket, struct, subprocess, sys, threading, time, zlib
sys.path.insert(0,os.path.dirname(os.path.abspath(__file__))); sys.dont_write_bytecode=True
import server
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
def until(f,t):
    e=time.time()+t
    while time.time()<e:
        if f(): return True
        time.sleep(.2)
    return False
def play(cell):
    l,v=cell.split('-',1); res=[]
    def ok(n,c,i=''): res.append((n,bool(c),str(i)[:200]))
    subprocess.run([sys.executable,'-I',os.path.expanduser('~/.claude/skills/resource-guard/scripts/guard.py'),'wait'],capture_output=True)
    out=mc('play',v,l,f'{ROOT}/build/jars/mobs_blocker-{l}-{v}-{VERSION}.jar','--lock','--rule','spawn_mobs=true','--new','--wait','240')
    if not started(out): return [('demarrage',False,out[-300:]+log()[-500:])]
    inst=next((os.path.dirname(m) for m in glob.glob(os.path.expanduser('~/.local/share/mcweb/instances/*/.mcweb-slot'),include_hidden=True) if open(m).read().strip()==SLOT),''); cfg=inst+'/config/oas/mobs_blocker/mobs_blocker.json'
    if not os.path.isdir(inst): return [('dossier',False,inst)]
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
    ok('cage libre',until(lambda:count(f'type=zombie,{near}')>0,15)); chat('/spawnblocker add zombie spawner'); chat('/kill @e[type=zombie]'); time.sleep(4); n=count(f'type=zombie,distance=..7'); ok('cage bloquee',n==0,n); chat('/fill ~-9 ~-3 ~-9 ~9 ~6 ~9 air replace spawner')
    say('Test 3 : la nuit, puis monstres de la nature bloqués'); chat('/spawnblocker reset'); wild=lambda:sum(max(0,count(f'type={t}')) for t in ('zombie','skeleton','creeper','spider'))
    ok('nature libre',until(lambda:wild()>0,45)); chat('/spawnblocker preset monsters natural'); chat('/kill @e[type=!player]'); time.sleep(1.2); chat('/kill @e[type=!player]'); time.sleep(12); shot('5b-nature'); n=wild(); ok('nature bloquee',n==0,(n,rules(),{t:count(f'type={t}') for t in ('zombie','skeleton','creeper','spider')},chat('/kill @e[type=!player]')))
    screen(); mc('click',*GROUPS); time.sleep(.3); shot('6-groupes'); mc('click',*MONSTERS_BACK); ok('clic remettre',until(lambda:'preset:monsters' not in rules(),3),rules()); mc('key','Escape'); chat('/spawnblocker reset'); chat('/time set noon'); say('Tout est bon')
    bad=[x[:200] for x in log().splitlines() if re.search(r'mobs.?blocker',x,re.I) and re.search(r'ERROR|/WARN|Exception',x) and 'the old file' not in x and not re.search(r'version.?check',x,re.I)]; ok('journal propre',not bad,bad[:2]); open(f'{SHOTS}/{cell}-play.log','w').write(log()); mc('stop')
    return res
def varint(n):
    b=b''
    while True:
        n,low=n>>7,n&127
        if not n: return b+bytes([low])
        b+=bytes([low|128])
def text(t): t=t.encode(); return varint(len(t))+t
class Reader:
    def __init__(s,b): s.b=b; s.i=0
    def varint(s):
        n=shift=0
        while True:
            c=s.b[s.i]; s.i+=1; n|=(c&127)<<shift; shift+=7
            if c<128: return n
    def text(s): n=s.varint(); s.i+=n; return s.b[s.i-n:s.i].decode()
class Forger:
    """A player of 1.21.1 (protocol 767) made of bare packets: it can send what no real screen sends."""
    KINDS=('rule_values','rules_schema','edit_result','open_screen','edit_rule')
    def __init__(s,port,name,forge=False,silent=False):
        s.forge=forge; s.silent=silent
        s.s=socket.create_connection(('127.0.0.1',port),timeout=60); s.lock=threading.Lock(); s.packed=False; s.state='login'; s.got=[]; s.commands=b''; s.alive=True; s.ready=threading.Event()
        s.send(0,varint(767)+text('127.0.0.1')+struct.pack('>H',port)+varint(2)); s.send(0,text(name)+bytes(16)); threading.Thread(target=s.listen,daemon=True).start()
        if not s.ready.wait(60): raise RuntimeError('the made-up player could not join: '+s.state)
    def send(s,kind,data=b''):
        b=varint(kind)+data
        if s.packed: b=varint(len(b))+zlib.compress(b) if len(b)>=256 else b'\0'+b
        with s.lock: s.s.sendall(varint(len(b))+b)
    def payload(s,name,data=b''): s.send(0x12 if s.state=='play' else 2,text(name)+data)
    def oas(s,kind,data=b''): s.payload('oascore:main',varint(s.KINDS.index(kind))+data) if s.forge else s.payload(f'oascore:{kind}_v1',data)
    def edit(s,mod,key,value): s.oas('edit_rule',text(mod)+text(key)+text(value))
    def listen(s):
        f=s.s.makefile('rb')
        def size():
            n=shift=0
            while True:
                c=f.read(1)[0]; n|=(c&127)<<shift; shift+=7
                if c<128: return n
        try:
            while True:
                r=Reader(f.read(size()))
                if s.packed and r.varint(): r=Reader(zlib.decompress(r.b[r.i:]))
                s.on(r.varint(),r)
        except (OSError,IndexError,zlib.error): s.alive=False
    def on(s,kind,r):
        rest=r.b[r.i:]; channels=b'' if s.silent else b'oascore:main' if s.forge else '\0'.join(f'oascore:{p}_v1' for p in s.KINDS[:3]).encode()
        if s.state=='login':
            if kind==3: s.packed=True
            elif kind==4: s.send(2,varint(r.varint())+b'\0')
            elif kind==2: s.send(3); s.state='configuration'; s.send(0,text('en_us')+b'\2\0\1\0\1\0\1'); s.payload('minecraft:register',channels)
        elif s.state=='configuration':
            if kind==5: s.send(5,rest)
            elif kind==4: s.send(4,rest)
            elif kind==14: s.send(7,b'\0')
            elif kind==3: s.send(3); s.state='play'; s.payload('minecraft:register',channels); s.ready.set()
        elif kind==0x26: s.send(0x18,rest)
        elif kind==0x35: s.send(0x27,rest)
        elif kind==0x40: s.send(0,varint(Reader(rest[33:]).varint()))
        elif kind==0x0c: s.send(8,struct.pack('>f',9))
        elif kind==0x11: s.commands=rest
        elif kind==0x19:
            name=r.text()
            if name.startswith('oascore:'): kind=s.KINDS[r.varint()] if s.forge else name[8:-3]; s.got.append((kind,r.b[r.i:]))
    def answers(s):
        found=[]
        for name,b in list(s.got):
            if name=='edit_result': r=Reader(b); found.append(tuple(r.text() for _ in range(4)))
        return found
    def ask(s,mod,key,value,t=5):
        n=len(s.answers()); s.edit(mod,key,value); until(lambda:len(s.answers())>n or not s.alive,t); new=s.answers()[n:]; time.sleep(.06)
        return new[0][3] or 'ACCEPTED' if new else 'silence' if s.alive else 'kicked'
    def close(s):
        try: s.s.shutdown(socket.SHUT_RDWR)
        except OSError: pass
        s.s.close(); until(lambda:not s.alive,10)
def forged(c,port,cfg,ok,forge=False):
    home=os.path.dirname(os.path.dirname(os.path.dirname(os.path.dirname(cfg)))); read=lambda: open(cfg).read(); rules=lambda: json.load(open(cfg))['general']['rules']
    def files(): return {os.path.join(x,f) for top in (home+'/config',home+'/mods') for x,_,fs in os.walk(top) for f in fs}|{os.path.join(x,f) for x in (home,os.path.dirname(home),os.path.dirname(os.path.dirname(home))) for f in os.listdir(x)}
    op=lambda p,yes: (c(f'{"op" if yes else "deop"} {p}'),time.sleep(1))
    c('spawnblocker reset'); p=Forger(port,'Forger',forge); time.sleep(2); before=read()
    if os.environ.get('OP_LEVEL')=='2':
        op('Forger',True); r=p.ask('mobs_blocker','commandPermissionLevel','0'); ok('S1 operateur de niveau 2 refuse',r=='NOT_ALLOWED' and read()==before,(r,read())); p.close(); return
    edits=[('rules/minecraft:zombie','all'),('rules','{"minecraft:zombie":["all"]}'),('enabled','false'),('commandPermissionLevel','0')]
    r=[p.ask('mobs_blocker',k,v) for k,v in edits]; ok('S1 sans droits, 4 changements faits a la main refuses',r==['NOT_ALLOWED']*4 and read()==before,(r,read()))
    p.send(4,text('spawnblocker add zombie all')); time.sleep(1); ok('S1 sans droits, commande envoyee a la main',read()==before,read()); ok('S1 sans droits, commande pas proposee',p.commands and b'spawnblocker' not in p.commands,len(p.commands))
    p.oas('open_screen'); until(lambda:any(n=='rules_schema' for n,_ in p.got),5); r=[b for n,b in p.got if n=='rules_schema']; ok('S1 sans droits, ecran vide',r==[b'\0\0'],r)
    time.sleep(1.1); n=len(p.answers()); t=time.time()
    for _ in range(3000): p.edit('mobs_blocker','enabled','false')
    r=c('list'); t=time.time()-t; time.sleep(2); a=p.answers()[n:]; ok('S2 3000 changements sans droits, presque sans reponse',p.alive and 'Forger' in r and read()==before and len(a)<=21*(t+3),(len(a),t)); print('   3000 made-up changes:',len(a),'answers, server answered',f'{t:.1f} s',flush=True)
    op('Forger',True); ok('S1 operateur accepte',p.ask('mobs_blocker','rules/minecraft:zombie','all')=='ACCEPTED' and rules()=={'minecraft:zombie':['all']},rules()); ok('S1 operateur, commande proposee',b'spawnblocker' in p.commands,len(p.commands))
    before,there=read(),files()
    r={(m,k):p.ask(m,k,'all') for m,k in (('../../evil','rules'),('..','enabled'),('/tmp/evil','rules'),('mobs_blocker/../oascore','rules'),('mobs_blocker','../../evil'),('mobs_blocker','rules/../../evil'),('mobs_blocker','rules//tmp/evil'),('mobs_blocker','rules/no:thing'))}
    ok('S3 chemin hors du dossier refuse',set(r.values())=={'UNKNOWN_OPTION'} and files()==there and read()==before,(r,files()^there))
    r=[p.ask('mobs_blocker',k,v) for k,v in (('commandPermissionLevel','99999999999'),('commandPermissionLevel','-1'),('enabled','perhaps'),('rules/minecraft:zombie','nope'),('rules','['*9000),('rules',json.dumps({f'no:{i:05}':['all'] for i in range(1700)},separators=(',',':'))),('rules/minecraft:zombie','x'*32000))]
    ok('S2 valeurs fausses ou trop longues refusees',p.alive and not {'ACCEPTED','silence','kicked'}&set(r) and read()==before,r)
    time.sleep(1.1); n=len(p.answers()); t=time.time()
    for i in range(400): p.edit('mobs_blocker','rules/minecraft:cow',('egg','natural')[i%2])
    c('list'); time.sleep(1.5); t=time.time()-t; a=[x[3] for x in p.answers()[n:]]; ok('S2 400 changements d’operateur: 20 par seconde au plus',20<=a.count('')<=20*(t+1) and 'TOO_FAST' in a and rules().get('minecraft:cow') in (['egg'],['natural']),(a.count(''),a.count('TOO_FAST'),t,rules()))
    c('spawnblocker reset'); time.sleep(1); p.got.clear(); time.sleep(10); ok('N1 rien ne part sans changement',not p.got,p.got)
    p.ask('mobs_blocker','rules/minecraft:pig','egg'); c('spawnblocker add pig egg'); p.ask('mobs_blocker','rules/minecraft:pig','egg'); time.sleep(1); r=[n for n,_ in p.got]; ok('N1 meme regle trois fois, un seul envoi',r.count('rule_values')==1,r)
    op('Forger',False); before=read(); ok('S1 meme joueur, droits retires',p.ask('mobs_blocker','rules/minecraft:zombie','all')=='NOT_ALLOWED' and read()==before,read())
    size=lambda: [len(b) for n,b in p.got if n=='rule_values']; sizes=[]
    for many in (0,50,500):
        p.got.clear(); j=json.load(open(cfg)); j['general']['rules']={f'mod:mob_{i:03}':['all'] for i in range(many)}|{'minecraft:pig':['egg'] if many else ['all']}; json.dump(j,open(cfg,'w')); until(size,5); sizes.append((many+1,sum(size())))
    print('   bytes sent to a player without rights at each change (rules, bytes):',sizes,flush=True)
    try: p.edit('mobs_blocker','rules','x'*60000)
    except OSError: pass
    ok('S2 paquet trop gros: ce joueur sort, le serveur reste',until(lambda:not p.alive,10) and 'players' in c('list')); p.close(); c('spawnblocker reset')
    q=Forger(port,'Silent',forge,silent=True); time.sleep(2); before=read(); q.edit('mobs_blocker','rules/minecraft:bat','all'); q.oas('open_screen'); time.sleep(2); ok('S1 joueur qui n’a rien annonce',read()==before and 'players' in c('list') and all(x[3]=='NOT_ALLOWED' for x in q.answers()),q.got); print('   player who announced nothing still connected:',q.alive,flush=True); q.close(); ok('joueurs fabriques partis',until(lambda:'Silent' not in c('list') and 'Forger' not in c('list'),10))
    bad=[x[:300] for x in open(home+'/boot1.log',errors='replace') if re.search(r'Exception|/ERROR',x)]; print('   server log, errors:',len(bad),collections.Counter(bad).most_common(3),flush=True)
def join(cell):
    l,v=cell.split('-',1)
    def visit(c,port,cfg,ok):
        if v=='1.21.1' and not plain:
            forged(c,port,cfg,ok,l=='forge')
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
