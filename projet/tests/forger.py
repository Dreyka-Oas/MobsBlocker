"""A made-up player of 1.21.1 that sends the server what no real game sends: forged() holds its checks, run by client.py --forged."""
import collections, json, os, re, socket, struct, threading, time, zlib
from server_checks import until
def varint(n):
    b=b''
    while True:
        n,low=n>>7,n&127
        if not n: return b+bytes([low])
        b+=bytes([low|128])
def text(t): t=t.encode(); return varint(len(t))+t
def read_varint(next_byte):
    n=shift=0
    while True:
        c=next_byte(); n|=(c&127)<<shift; shift+=7
        if c<128: return n
class Reader:
    def __init__(s,b): s.b=b; s.i=0
    def byte(s): s.i+=1; return s.b[s.i-1]
    def varint(s): return read_varint(s.byte)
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
        try:
            while True:
                r=Reader(f.read(read_varint(lambda:f.read(1)[0])))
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
    def ask(s,mod,key,value):
        n=len(s.answers()); s.edit(mod,key,value); until(lambda:len(s.answers())>n or not s.alive,5); new=s.answers()[n:]; time.sleep(.06)
        return new[0][3] or 'ACCEPTED' if new else 'silence' if s.alive else 'kicked'
    def close(s):
        try: s.s.shutdown(socket.SHUT_RDWR)
        except OSError: pass
        s.s.close(); until(lambda:not s.alive,10)
def forged(c,port,cfg,ok):
    home=os.path.dirname(os.path.dirname(os.path.dirname(os.path.dirname(cfg)))); forge=os.path.basename(home).startswith('forge-'); read=lambda: open(cfg).read(); rules=lambda: json.load(open(cfg))['general']['rules']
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
