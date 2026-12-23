"""Many connected players and mobs while rules change: load.py <loader>-<version> [seed]. Needs mineflayer in /tmp/mobsblocker-bots."""
import json, os, random, re, subprocess, sys, time
sys.path.insert(0,os.path.dirname(os.path.abspath(__file__))); sys.dont_write_bytecode=True
import server
cell=sys.argv[1]; l,v=cell.split('-',1); server.BASE='/tmp/mobsblocker-load'; os.makedirs(server.BASE,exist_ok=True)
seed=int(sys.argv[2]) if len(sys.argv)>2 else random.randrange(10**6); rnd=random.Random(seed); print('seed',seed,flush=True)
MOBS=['zombie','skeleton','creeper','spider','cow','pig','sheep','chicken','husk','witch']; WAYS=['natural','spawner','egg','command']
def visit(c,port,cfg,ok):
    out=open(f'{server.BASE}/bots.log','w')
    script=os.path.join(os.path.dirname(os.path.abspath(__file__)),'bots.js')
    bots=subprocess.Popen(['nice','-n','10','node',script,str(port),v],env=dict(os.environ,NODE_PATH='/tmp/mobsblocker-bots/node_modules'),stdin=subprocess.PIPE,stdout=out,stderr=subprocess.STDOUT,text=True)
    want={}
    try:
        c('difficulty normal'); c('gamerule doMobSpawning true'); c('time set midnight'); c('gamerule doDaylightCycle false')
        for n in (1,10,50):
            bots.stdin.write(f'{n}\n'); bots.stdin.flush(); e=time.time()+90
            online=lambda: int(re.search(r'are (\d+)',c('list'))[1])
            while online()<n and time.time()<e: time.sleep(1)
            ok(f'{n} joueurs entres',online()==n,(online(),open(f'{server.BASE}/bots.log').read()[-300:]))
            c('spreadplayers 0 0 8 60 false @a'); c('effect give @a minecraft:resistance 600 4 true')
            for _ in range(40):
                mob=f'minecraft:{rnd.choice(MOBS)}'
                if mob in want and rnd.random()<0.4: c(f'spawnblocker remove {mob}'); del want[mob]
                else:
                    way=rnd.choice(WAYS); c(f'spawnblocker add {mob} {way}'); want.setdefault(mob,set()).add(way)
                for _ in range(3): c(f'execute at @r run summon minecraft:{rnd.choice(MOBS)} ~{rnd.randint(-6,6)} ~1 ~{rnd.randint(-6,6)}')
            time.sleep(8)
            got={k:set(WAYS) if x==['all'] else set(x) for k,x in server.settings(cfg)['rules'].items()}
            ok(f'{n} joueurs : aucune regle perdue',got=={k:x for k,x in want.items() if x},{k:(want.get(k),got.get(k)) for k in set(want)|set(got) if want.get(k)!=got.get(k)})
            refused=[m for m,x in want.items() if 'command' in x]
            ok(f'{n} joueurs : refus tenu',all('blocks this command' in c(f'execute at @r run summon {m}') or 'blocks this command' in c(f'summon {m} 0 100 0') for m in refused),refused)
            ok(f'{n} joueurs toujours la',online()==n,online())
            q=c('tick query'); m=re.search(r'Average time per tick: ([\d.]+)',q); print(f'{n} players, {c("execute if entity @e[type=!player]")}, {m[1]+' ms per tick' if m else 'no tick query before 1.20.3'}',flush=True)
    finally:
        bots.stdin.close(); bots.wait(30)
res=server.run(cell,visit,keep=True,shift=600)[1]
bad=[x[:200] for x in open(f'{server.BASE}/{cell}/boot1.log',errors='replace') if re.search(r'/ERROR|Exception',x) and re.search(r'mobs.?blocker|oascore',x,re.I)]
res.append(('journal propre',not bad,bad[:2]))
fail=[x for x in res if not x[1]]; print('load',cell,f'{len(res)-len(fail)}/{len(res)}',flush=True)
for x in fail: print('   ',x[0],'|',x[2],flush=True)
server.shutil.rmtree(f'{server.BASE}/{cell}',ignore_errors=True)
