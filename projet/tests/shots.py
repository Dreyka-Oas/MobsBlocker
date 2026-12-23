"""The settings screen and a refused /summon, one picture each, in English and French: shots.py <loader>-<version>..."""
import os, subprocess, sys, time
sys.path.insert(0,os.path.dirname(os.path.abspath(__file__))); sys.dont_write_bytecode=True
import client
from client import mc, chat, ready
def screen(path):
    """A key press is sometimes lost: the search box of the screen is black once it is open."""
    for _ in range(4):
        mc('key','KeyT'); time.sleep(.5); mc('type','/oas mobs_blocker'); time.sleep(.2); mc('key','Enter')
        for _ in range(5):
            time.sleep(2); mc('shot',path)
            dark=subprocess.run(['magick',path,'-format','%[fx:p{800,58}.intensity<0.1]','info:'],capture_output=True,text=True).stdout=='1'
            if dark: mc('key','Escape'); time.sleep(.4); return True
    return False
for cell in sys.argv[1:]:
    l,v=cell.split('-',1); done=[]
    for lang,word in (('en_us','blocks this command'),('fr_fr','bloque cet ordre')):
        os.environ['MCWEB_LANG']=lang
        out=mc('play',v,l,f'{client.ROOT}/build/jars/mobs_blocker-{l}-{v}-{client.VERSION}.jar','--lock','--new','--wait','240')
        if not client.started(out): print(cell,lang,"no start",out[-300:],flush=True); done.append(False); continue
        time.sleep(3)
        if not ready(): print(cell,lang,"no chat",flush=True); mc("shot",f"{client.SHOTS}/{cell}-{lang}-bloque.png"); done.append(False); mc("stop"); continue
        chat('/spawnblocker reset'); chat('/spawnblocker add creeper command'); done.append(word in chat('/summon creeper ~ ~1 ~2'))
        time.sleep(1); mc('shot',f'{client.SHOTS}/{cell}-{lang}-refus.png')
        done.append(screen(f'{client.SHOTS}/{cell}-{lang}-ecran.png'))
        chat('/spawnblocker reset'); mc('stop')
    print(cell,f'{sum(done)}/{len(done)}',flush=True)
