"""Each built jar on the dedicated server of its version, checked by rcon: server.py <loader>-<version>... (all when none).

The checks are in server_checks.py; client.py --join gives its own ones to run() as `visit`. N=2 servers at once. Folders of failed servers stay in /tmp/blocker-servers, with their logs."""
import json, os, shutil, socket, struct, subprocess, sys, time, urllib.request, urllib.parse
from concurrent.futures import ThreadPoolExecutor
sys.path.insert(0,os.path.dirname(os.path.abspath(__file__))); sys.dont_write_bytecode=True
import server_checks
ROOT=os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__)))); BASE='/tmp/blocker-servers'
VERS="1.20.1 1.21.1 1.21.4 1.21.8 1.21.11 26.1.2 26.2 26.3 26.4.1".split()
def properties(path):
    return dict(x.split('=',1) for x in open(path).read().splitlines() if '=' in x)
def props(cell):
    l,v=cell.split('-',1); return properties(f'{ROOT}/versions/{l}/{v}/gradle.properties')
def get(url,path):
    if not os.path.exists(path):
        r=urllib.request.Request(url,headers={'User-Agent':'mod-test'}); open(path+'.p','wb').write(urllib.request.urlopen(r,timeout=120).read()); os.rename(path+'.p',path)
class Rcon:
    def __init__(s,port):
        s.s=socket.create_connection(('127.0.0.1',port),timeout=int(os.environ.get('TEST_WAIT',90))); s.n=0; s.send(3,'x')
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
class Server:
    """One dedicated server: its folder, its settings file and its process."""
    def __init__(s,cell,shift=0):
        s.loader,s.version=cell.split('-',1); s.props=props(cell); s.rank=VERS.index(s.version); s.dir=f'{BASE}/{cell}'; s.process=None
        s.port=26000+10*s.rank+{'fabric':0,'neoforge':1,'forge':2}[s.loader]+shift; s.game_port=s.port+200
        s.cfg=s.dir+'/config/oas/mobs_blocker/mobs_blocker.json'; s.java=f"/usr/lib/jvm/java-{s.props['java_version']}-openjdk/bin/java"
        s.env=dict(os.environ,JAVA_HOME=os.path.dirname(os.path.dirname(s.java)),PATH=os.path.dirname(s.java)+':'+os.environ['PATH']); s.env.pop('LD_LIBRARY_PATH',None)
    def prepare(s,jar):
        for old in os.listdir(s.dir+'/mods'):
            if old.startswith('mobs_blocker'): os.remove(f'{s.dir}/mods/{old}')
        shutil.copy(jar or f"{ROOT}/build/jars/mobs_blocker-{s.loader}-{s.version}-{properties(ROOT+'/gradle.properties')['mod_version']}.jar",s.dir+'/mods/')
        s.command=[s.java,'-Xmx1400M']+(s.fabric() if s.loader=='fabric' else s.installer())+['nogui']
        open(s.dir+'/eula.txt','w').write('eula=true\n')
        open(s.dir+'/server.properties','w').write(f'online-mode=false\nwhite-list=false\nserver-port={s.game_port}\nenable-rcon=true\nrcon.port={s.port}\nrcon.password=x\nlevel-seed=42\nview-distance=4\nsimulation-distance=4\nserver-ip=127.0.0.1\nmax-tick-time=-1\nmax-players=200\nallow-flight=true\npause-when-empty-seconds=-1\nspawn-protection=0\nop-permission-level={os.environ.get("OP_LEVEL","4")}\n')
    def fabric(s):
        get(f"https://meta.fabricmc.net/v2/versions/loader/{s.version}/{s.props['loader_version']}/1.1.1/server/jar",s.dir+'/server.jar')
        q=urllib.parse.quote(json.dumps([s.version])); r=json.load(urllib.request.urlopen(urllib.request.Request(f'https://api.modrinth.com/v2/project/fabric-api/version?game_versions={q}',headers={'User-Agent':'mod-test'}),timeout=60))
        f=[x for x in r if x['version_number']==s.props['fabric_version']][0]['files'][0]; get(f['url'],f"{s.dir}/mods/{f['filename']}")
        return ['-jar','server.jar']
    def installer(s):
        n=s.props['loader_version']
        if s.loader=='neoforge': u=f'https://maven.neoforged.net/releases/net/neoforged/neoforge/{n}/neoforge-{n}-installer.jar'; opt='--install-server'
        else: n=f'{s.version}-{n}'; u=f'https://maven.minecraftforge.net/net/minecraftforge/forge/{n}/forge-{n}-installer.jar'; opt='--installServer'
        get(u,s.dir+'/i.jar'); r=subprocess.run([s.java,'-jar','i.jar',opt],cwd=s.dir,env=s.env,capture_output=True,text=True,timeout=600)
        if r.returncode: raise RuntimeError('installer '+r.stdout[-400:]+r.stderr[-300:])
        a=[os.path.join(x,'unix_args.txt') for x,_,fs in os.walk(s.dir+'/libraries') if 'unix_args.txt' in fs]
        return ['@'+a[0]] if a else ['-jar',[x for x in os.listdir(s.dir) if x.startswith('forge-') and x.endswith('.jar')][0]]
    def log(s,n): return open(f'{s.dir}/boot{n}.log',errors='replace').read()
    def boot(s,n):
        s.process=subprocess.Popen(['nice','-n','10']+s.command,cwd=s.dir,env=s.env,stdin=subprocess.PIPE,stdout=open(f'{s.dir}/boot{n}.log','w'),stderr=subprocess.STDOUT)
        t=time.time()
        while time.time()-t<420:
            if s.process.poll() is not None: raise RuntimeError('server stopped: '+s.log(n)[-900:])
            if 'RCON running' in s.log(n): return Rcon(s.port)
            time.sleep(.5)
        raise RuntimeError('no start')
    def stop(s,c):
        try: c('stop')
        except (OSError,EOFError): pass
        s.process.wait(120)
    def kill(s,stack):
        if not s.process or s.process.poll() is not None: return
        if stack: open(s.dir+'/stack.txt','w').write(subprocess.run([s.java[:-4]+'jstack',str(s.process.pid)],capture_output=True,text=True,timeout=60).stdout)
        s.process.kill(); s.process.wait()
def run(cell,visit=None,jar=None,shift=0):
    """`shift` moves the ports of a run that has its own BASE: its folder is used again and kept."""
    s=Server(cell,shift); res=[]
    if not shift: shutil.rmtree(s.dir,ignore_errors=True)
    os.makedirs(s.dir+'/mods',exist_ok=bool(shift))
    def ok(name,cond,info=''): res.append((name,bool(cond),str(info)[:200]))
    try:
        s.prepare(jar)
        if visit: c=s.boot(1); visit(c,s.game_port,s.cfg,ok); s.stop(c)
        else: server_checks.check(s,ok)
    except Exception as e: res.append(('ARRET',False,repr(e)[-900:]))
    finally:
        s.kill(any(r[0]=='ARRET' for r in res))
        if not shift and res and all(r[1] for r in res): shutil.rmtree(s.dir,ignore_errors=True)
    return cell,res
if __name__=='__main__':
    os.makedirs(BASE,exist_ok=True)
    with ThreadPoolExecutor(int(os.environ.get('N','2'))) as ex:
        for cell,res in ex.map(run,sys.argv[1:] or [f'{l}-{v}' for v in VERS for l in ('fabric','neoforge','forge') if (v,l)!=('1.20.1','neoforge')]):
            bad=[r for r in res if not r[1]]; print(cell,f'{len(res)-len(bad)}/{len(res)}','OK' if not bad else '',flush=True)
            for r in bad: print('   ',r[0],'|',r[2],flush=True)
