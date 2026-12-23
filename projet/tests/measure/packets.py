"""What crosses the network with a real player, and start-up of his game, neoforge-1.21.1: packets.py <old jar> <new jar> [runs]. A relay between game and server counts every packet."""
import datetime, glob, json, os, re, shutil, socket, statistics, subprocess, sys, threading, time, zlib
HERE=os.path.dirname(os.path.abspath(__file__)); sys.path[:0]=[HERE,os.path.dirname(HERE)]; sys.dont_write_bytecode=True
import perf, server
MINE=re.compile(r'^(mobs_blocker|oascore):'); NAME=re.compile(r'^[a-z0-9_.-]+:[a-z0-9_./-]+$'); SHAKE=re.compile(r'^(minecraft:(un)?register|c:|neoforge:)')
def mc(*a): return subprocess.run(['mcweb',*map(str,a)],capture_output=True,text=True).stdout
def varint(b,i):
    n=s=0
    while True:
        x=b[i]; i+=1; n|=(x&127)<<s; s+=7
        if x<128: return n,i
class Relay:
    def __init__(s,target):
        s.seen=[]; s.target=target; s.door=socket.create_server(('127.0.0.1',0)); s.port=s.door.getsockname()[1]; threading.Thread(target=s.take,daemon=True).start()
    def take(s):
        while True:
            try: a,_=s.door.accept()
            except OSError: return
            b=socket.create_connection(('127.0.0.1',s.target)); state={'packed':False}
            for x,y,way in ((a,b,'up'),(b,a,'down')): threading.Thread(target=s.pass_on,args=(x,y,way,state),daemon=True).start()
    def pass_on(s,x,y,way,state):
        kept=b''
        try:
            while data:=x.recv(65536):
                kept+=data
                while True:
                    try: size,i=varint(kept,0)
                    except IndexError: break
                    if len(kept)<i+size: break
                    s.read(kept[i:i+size],i+size,way,state); kept=kept[i+size:]
                y.sendall(data)
        except OSError: pass
        for z in (x,y):
            try: z.shutdown(socket.SHUT_RDWR)
            except OSError: pass
    def read(s,body,wire,way,state):
        if state['packed']:
            size,i=varint(body,0); body=zlib.decompress(body[i:]) if size else body[i:]
        kind,i=varint(body,0)
        if not state['packed'] and way=='down' and kind==3: state['packed']=True
        name=''
        try:
            n,j=varint(body,i); text=body[j:j+n].decode('ascii')
            if 2<n<100 and NAME.match(text): name=text
        except (IndexError,UnicodeDecodeError): pass
        s.seen.append((time.time(),way,wire,len(body),name))
    def count(s,since):
        got=[x for x in s.seen if x[0]>=since]; mine=[x for x in got if MINE.match(x[4])]; shake=[x for x in got if SHAKE.match(x[4])]
        return {'all':[len(got),sum(x[2] for x in got)],'mod':[len(mine),sum(x[2] for x in mine)],'mod_raw':sum(x[3] for x in mine),'channel_lists':[len(shake),sum(x[2] for x in shake)],'names':sorted({f'{x[1]} {x[4]}' for x in mine})}
def moment(line): return datetime.time.fromisoformat(re.search(r'\d\d:\d\d:\d\d\.\d+',line)[0])
def between(a,b): d=datetime.date.today(); return (datetime.datetime.combine(d,moment(b))-datetime.datetime.combine(d,moment(a))).total_seconds()
def play(jar,new,runs,got):
    def visit(c,port,cfg,ok):
        types=perf.ask('types').split(); full=perf.hundred(types); c('gamerule doMobSpawning false'); c('difficulty peaceful')
        for n in range(runs):
            perf.set_rules(c,new,{}); relay=Relay(port); t=time.time()
            subprocess.run([sys.executable,'-I',os.path.expanduser('~/.claude/skills/resource-guard/scripts/guard.py'),'wait'],check=True,capture_output=True)
            out=mc('play','1.21.1','neoforge',jar,'--lock','--join',f'127.0.0.1:{relay.port}','--wait','240')
            if 'in the world' not in out: raise RuntimeError(out[-600:])
            inst=next(os.path.dirname(m) for m in glob.glob(os.path.expanduser('~/.local/share/mcweb/instances/*/.mcweb-slot'),include_hidden=True) if open(m).read().strip()==os.environ['MCWEB_SLOT'])
            lines=open(inst+'/logs/latest.log',errors='replace').read().splitlines(); r={'jar':'after' if new else 'before','run':n}
            r['client_start_s']=round(between(lines[0],next(x for x in lines if 'Connecting to' in x)),2); time.sleep(20); r['join']=relay.count(t)
            def step(name,do,wait):
                a=time.time(); do(); time.sleep(wait); r[name]=relay.count(a)
            step('idle_60s',lambda:None,60)
            step('change',lambda:c('spawnblocker add zombie all'),4)
            step('hundred_set',lambda:perf.set_rules(c,new,full),4)
            step('change_hundred',lambda:c('spawnblocker add zombie all'),4)
            who=re.search(r': *(\w+)',c('list'))[1]; c(f'op {who}'); time.sleep(1)
            def screen(): mc('key','KeyT'); time.sleep(.5); mc('type','/oas mobs_blocker' if new else '/spawnblocker config'); time.sleep(.3); mc('key','Enter')
            step('screen',screen,4); mc('shot',f'{perf.BASE}/screen-{r["jar"]}.png'); c(f'deop {who}')
            r['load']=os.getloadavg()[0]; mc('stop'); relay.door.close(); got.append(r); print(json.dumps(r),flush=True); time.sleep(3)
    d=f'{perf.BASE}/{perf.CELL}'; shutil.rmtree(d+'/config/oas',ignore_errors=True)
    for x in server.run(perf.CELL,visit,jar=jar,shift=700)[1]:
        if not x[1]: print('ERROR',x[2],flush=True)
if __name__=='__main__':
    old,new=sys.argv[1:3]; runs=int(sys.argv[3]) if len(sys.argv)>3 else 3; os.makedirs(perf.BASE,exist_ok=True); perf.agent(); got=[]
    for n in range(runs):
        for i in ((0,1) if n%2==0 else (1,0)):
            path=f'{perf.BASE}/mobs_blocker-{("before","after")[i]}.jar'; shutil.copy((old,new)[i],path); play(path,i==1,1,got)
    for which in ('before','after'):
        v=sorted(g['client_start_s'] for g in got if g['jar']==which); print(which,'game start-up',statistics.median(v) if v else None,v)
        for k in ('join','idle_60s','change','change_hundred','screen'): print(which,k,[(g[k]['mod'],g[k]['all']) for g in got if g['jar']==which])
