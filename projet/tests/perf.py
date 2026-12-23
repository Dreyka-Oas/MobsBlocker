"""Speed, start-up and memory of two jars on the same server, neoforge-1.21.1: perf.py <old jar> <new jar> [runs]. One core each time, jars in turn, one JSON line per run; the first pair makes the world and is thrown away."""
import datetime, json, os, re, shutil, statistics, subprocess, sys, time
sys.path.insert(0,os.path.dirname(os.path.abspath(__file__))); sys.dont_write_bytecode=True
import server
CELL='neoforge-1.21.1'; BASE='/tmp/mobsblocker-perf'; server.BASE=BASE; JDK='/usr/lib/jvm/java-21-openjdk/bin'; HERE=os.path.dirname(os.path.abspath(__file__))
SPAWNED=['zombie','pig','skeleton','cow','creeper','sheep','spider','bat']; WARM,TICKS,TOTAL=2400,3000,12000
def agent():
    out=f'{BASE}/agent'; shutil.rmtree(out,ignore_errors=True); os.makedirs(out)
    subprocess.run([f'{JDK}/javac','-d',out,f'{HERE}/PerfAgent.java'],check=True)
    open(f'{out}/m','w').write('Agent-Class: PerfAgent\nCan-Redefine-Classes: true\n')
    subprocess.run([f'{JDK}/jar','cfm',f'{BASE}/agent.jar',f'{out}/m','-C',out,'.'],check=True)
def pid():
    return next(p for p in subprocess.run(['pgrep','-P',str(os.getpid())],capture_output=True,text=True).stdout.split() if open(f'/proc/{p}/comm').read().strip()=='java')
def ask(word):
    out=f'{BASE}/answer'
    if os.path.exists(out): os.remove(out)
    r=subprocess.run([f'{JDK}/jcmd',pid(),'JVMTI.agent_load',f'{BASE}/agent.jar',f'"{out} {word}"'],capture_output=True,text=True,timeout=300)
    e=time.time()+120
    while not os.path.exists(out) and time.time()<e: time.sleep(.2)
    time.sleep(.2); text=open(out).read() if os.path.exists(out) else r.stdout+r.stderr
    if 'ERROR' in text or not os.path.exists(out): raise RuntimeError(text[-800:])
    return text
def rss(): return int(re.search(r'VmRSS:\s+(\d+)',open(f'/proc/{pid()}/status').read())[1])/1024
def pack(d):
    p=f'{d}/world/datapacks/perf'; os.makedirs(f'{p}/data/perf/function',exist_ok=True); os.makedirs(f'{p}/data/minecraft/tags/function',exist_ok=True)
    json.dump({'pack':{'pack_format':48,'description':'perf'}},open(f'{p}/pack.mcmeta','w'))
    json.dump({'values':['perf:tick']},open(f'{p}/data/minecraft/tags/function/tick.json','w'))
    lines=['execute unless score on perf matches 1 run return 0','kill @e[type=!player]']+[f'summon {SPAWNED[i%8]} {2+i%5*3} 200 {2+i//5*3}' for i in range(20)]
    open(f'{p}/data/perf/function/tick.mcfunction','w').write('\n'.join(lines)+'\n')
def rules_of(new): return f'{BASE}/{CELL}/config/oas/mobs_blocker/mobs_blocker.json' if new else f'{BASE}/{CELL}/config/oas/mobs_blocker.json'
def set_rules(c,new,rules):
    f=rules_of(new); j=json.load(open(f)); (j['general'] if new else j)['rules']=rules; json.dump(j,open(f,'w'))
    e=time.time()+30
    while time.time()<e:
        if (ask('blocks')=='true')==bool(rules): return
        time.sleep(.5)
    raise RuntimeError('rules not read')
def hundred(types): return {t:['command'] for t in [t for t in types if t.split(':')[1] not in SPAWNED and t!='minecraft:player'][:100]}
def sprint(c,ticks):
    log=f'{BASE}/{CELL}/boot1.log'; n=len(re.findall('Sprint completed',open(log,errors='replace').read())); a=int(ask('info').split()[1]); c(f'tick sprint {ticks}'); e=time.time()+900
    while time.time()<e:
        m=re.findall(r'Sprint completed with .*?([\d.,]+) ms per tick',open(log,errors='replace').read())
        if len(m)>n: return float(m[-1].replace(',','.')),(int(ask('info').split()[1])-a)/1e6/ticks
        time.sleep(.5)
    raise RuntimeError('sprint never ends')
def measure(jar,new):
    got={'jar':'after' if new else 'before'}
    def visit(c,port,cfg,ok):
        born=int(ask('info').split()[0])/1000
        line=next(x for x in open(f'{BASE}/{CELL}/logs/latest.log') if 'RCON running' in x); ready=datetime.datetime.combine(datetime.date.today(),datetime.time.fromisoformat(re.search(r'\d\d:\d\d:\d\d\.\d+',line)[0])).timestamp()
        got['start_s']=round(ready-born,2)
        c('difficulty normal'); c('gamerule doMobSpawning false'); c('gamerule doMobLoot false'); c('gamerule doDaylightCycle false'); c('gamerule maxEntityCramming 0'); c('time set midnight'); c('forceload add 0 0 31 31'); time.sleep(8)
        def mem(): h,n=map(int,ask('gc').split()); return [round(h/1048576,1),round(n/1048576,1),round(rss())]
        got['mem_start']=mem(); types=ask('types').split(); full=hundred(types); got['rules']=len(full)
        c('scoreboard objectives add perf dummy'); c('scoreboard players set on perf 1')
        got['alive']=0; sprint(c,WARM); got['alive']=c('execute if entity @e[type=!player]')[-20:]
        set_rules(c,new,{}); got['none']=[round(float(x),2) for x in ask('bench').split()]; got['tick_none']=sprint(c,TICKS)
        set_rules(c,new,full); got['hundred']=[round(float(x),2) for x in ask('bench').split()]; got['tick_hundred']=sprint(c,TICKS)
        set_rules(c,new,{}); sprint(c,TOTAL-WARM-2*TICKS); c('scoreboard players set on perf 0'); c('kill @e[type=!player]'); time.sleep(3); got['mem_10min']=mem()
    d=f'{BASE}/{CELL}'; shutil.rmtree(d+'/config/oas',ignore_errors=True); shutil.rmtree(d+'/logs',ignore_errors=True); pack(d)
    core=int(subprocess.run(['mcweb','cores','1'],capture_output=True,text=True).stdout.split(',')[0]); os.sched_setaffinity(0,{core})
    try: res=server.run(CELL,visit,jar=jar,keep=True,shift=700)[1]
    finally: os.sched_setaffinity(0,range(os.cpu_count()))
    got['load']=os.getloadavg()[0]; got['core']=core
    for x in res:
        if not x[1]: got['error']=x[2]
    return got
if __name__=='__main__':
    old,new=sys.argv[1:3]; runs=int(sys.argv[3]) if len(sys.argv)>3 else 3; os.makedirs(BASE,exist_ok=True); agent(); jars=[]; first=0 if os.path.isdir(f'{BASE}/{CELL}/world/region') else -1
    for name,path in (('before',old),('after',new)): jars.append(f'{BASE}/mobs_blocker-{name}.jar'); shutil.copy(path,jars[-1])
    all_=[]
    for n in range(first,runs):
        for i in ((0,1) if n%2==0 else (1,0)):
            subprocess.run([sys.executable,'-I',os.path.expanduser('~/.claude/skills/resource-guard/scripts/guard.py'),'wait'],check=True,capture_output=True)
            g=measure(jars[i],i==1); g['run']=n; print(json.dumps(g),flush=True)
            if n>=0 and 'error' not in g: all_.append(g)
    def med(which,f): v=[f(g) for g in all_ if g['jar']==which]; return f'{statistics.median(v):.2f} ({min(v):.2f} to {max(v):.2f}, {len(v)} runs)' if v else 'none'
    for label,f in (('server start-up, s',lambda g:g['start_s']),('ms per tick, no rule',lambda g:g['tick_none'][0]),('ms per tick, 100 rules',lambda g:g['tick_hundred'][0]),('ms of CPU per tick, no rule',lambda g:g['tick_none'][1]),('ms of CPU per tick, 100 rules',lambda g:g['tick_hundred'][1]),('ns per spawn check, no rule',lambda g:g['none'][0]),('ns per spawn check, 100 rules',lambda g:g['hundred'][0]),('ns per entry check, no rule',lambda g:g['none'][1]),('ns per entry check, 100 rules',lambda g:g['hundred'][1]),('heap at start, MB',lambda g:g['mem_start'][0]),('heap after spawning, MB',lambda g:g['mem_10min'][0]),('beside heap at start, MB',lambda g:g['mem_start'][1]),('beside heap after spawning, MB',lambda g:g['mem_10min'][1])):
        print(f'{label}: before {med("before",f)}, after {med("after",f)}')
