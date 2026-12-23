"""The new jar in one game beside his other mods: beside.py <loader>-<version> <other jar>..."""
import os, re, sys, time
sys.path.insert(0,os.path.dirname(os.path.abspath(__file__))); sys.dont_write_bytecode=True
import client
from client import mc, chat, ready
cell,others=sys.argv[1],sys.argv[2:]; l,v=cell.split('-',1); res=[]
def ok(n,c,i=''): res.append((n,bool(c),str(i)[:200]))
out=mc('play',v,l,f'{client.ROOT}/build/jars/mobs_blocker-{l}-{v}-{client.VERSION}.jar',*others,'--lock','--new','--wait','240')
ok('demarrage',client.started(out),out[-300:]+client.log()[-500:])
ok('tchat pret',ready())
r=chat('/spawnblocker add creeper command'); r=chat('/summon creeper ~ ~1 ~2'); ok('mod actif','bloque cet ordre' in r,r)
mc('key','KeyT'); time.sleep(.35); mc('type','/oas'); time.sleep(.15); mc('key','Enter'); time.sleep(3); mc('shot',f'{client.SHOTS}/{cell}-beside.png'); mc('key','Escape'); time.sleep(.5)
chat('/spawnblocker reset')
bad=[x[:200] for x in client.log().splitlines() if re.search(r'/ERROR|Exception',x) and re.search(r'oas|mobs.?blocker|vein|clear.?lag',x,re.I) and not re.search(r'version.?check',x,re.I)]
ok('journal propre',not bad,bad[:3]); mc('stop')
fail=[x for x in res if not x[1]]; print('other mods',cell,f'{len(res)-len(fail)}/{len(res)}, {len(fail)} failed',flush=True)
for x in fail: print('   ',x[0],'|',x[2],flush=True)
