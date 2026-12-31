import os,sys
from playwright.sync_api import sync_playwright
R='file:///home/claude/wallpaperapp/app/build/store/'; F='file:///home/claude/fonts/'; import shutil
shutil.rmtree('/home/claude/store/out',ignore_errors=True); OUT='/home/claude/store/out/'
T={'de':['Dein Hintergrund zeigt das Wetter bei dir','Tag, Abend, Nacht und Winter','51 Orte, von Luzern bis Tokio','Feuerwerk, Laternen und ein Banner mit deinem Text','Deine Tage, deine Effekte','Das Widget, wie du es magst','Regen, Schnee und Sturm wie draussen','Und Orte, die es nicht gibt'],
'en':['Your wallpaper shows the weather where you are','Day, evening, night and winter','51 places, from Lucerne to Tokyo','Fireworks, lanterns and a banner with your words','Your days, your effects','The widget, the way you like it','Rain, snow and storm as outside','And places that do not exist'],
'fr':['Ton fond d’écran montre la météo de chez toi','Jour, soir, nuit et hiver','51 lieux, de Lucerne à Tokyo','Feux d’artifice, lanternes et une bannière avec ton texte','Tes jours, tes effets','Le widget comme tu l’aimes','Pluie, neige et tempête comme dehors','Et des lieux qui n’existent pas'],
'it':['Lo sfondo mostra il meteo dove sei','Giorno, sera, notte e inverno','51 luoghi, da Lucerna a Tokyo','Fuochi, lanterne e uno striscione con le tue parole','I tuoi giorni, i tuoi effetti','Il widget come piace a te','Pioggia, neve e tempesta come fuori','E luoghi che non esistono']}
CSS=f'''<style>@font-face{{font-family:P;src:url({F}plexvar.ttf);font-weight:100 700}}@font-face{{font-family:X;src:url({F}pixelify.ttf);font-weight:400 700}}
*{{margin:0;box-sizing:border-box}}body{{width:1080px;height:1920px;background:#0B1512;font-family:P;overflow:hidden;position:relative}}
h1{{position:absolute;left:60px;right:60px;top:0;height:320px;display:flex;align-items:center;justify-content:center;text-align:center;font-size:66px;line-height:80px;font-weight:600;color:#EDE8D5;text-wrap:balance}}
.b{{position:absolute;left:60px;top:320px;width:960px;height:1600px;border-radius:44px 44px 0 0;overflow:hidden}} img{{position:absolute;display:block}}</style>'''
def cut(n,x,w,y,h,src): return f'<div style="position:absolute;left:{x}px;top:{y}px;width:{w}px;height:{h}px;overflow:hidden">{src}</div>'
def page(l,k):
    h=f'<h1>{T[l][k]}</h1>'
    if k in(0,3): b=f'<img src="{R}{k+1}_{l}.png" style="width:960px;top:{-60 if k==0 else 0}px">'
    elif k==1: b=''.join(cut('',i*240,240,0,1600,f'<img src="{R}2_{i}.png" style="width:960px;left:{-i*240}px;top:-140px">')+(f'<div style="position:absolute;left:{i*240-3}px;top:0;width:6px;height:1600px;background:#0B1512"></div>' if i else '') for i in range(4))
    elif k==6: b=''.join(cut('',i*323,314,0,1600,f'<img src="{R}7_{i}.png" style="width:960px;left:{x}px;top:-150px">') for i,x in enumerate((-370,-300,-500)))
    elif k==7: b=''.join(cut('',(i%2)*485,475,(i//2)*805,795,f'<img src="{R}8_{i}.png" style="width:{w}px;left:{x}px;top:{y}px">') for i,(w,x,y) in enumerate(((620,-70,-190),(620,-130,-190),(620,-70,-370),(620,-72,-190))))
    else: return CSS+h+f'<div class="b" style="left:119px;width:842px;height:1590px;border-radius:44px;box-shadow:0 0 0 4px #1B2F25"><img src="{R}{k+1}_{l}.png" style="width:842px"></div>'
    return CSS+h+f'<div class="b">{b}</div>'
FEAT=CSS+f'''<div style="position:absolute;width:1024px;height:500px;overflow:hidden">{''.join(cut('',i*257,253,0,500,f'<img src="{R}{n}.png" style="width:{w}px;left:{x}px;top:{y}px">') for i,(n,w,x,y) in enumerate((('7_1',440,-95,-130),('2_2',470,-200,-250),('8_0',420,-84,-190),('8_3',400,-88,-190))))}
<div style="position:absolute;left:50%;transform:translateX(-50%);bottom:44px;white-space:nowrap;padding:16px 40px 22px;background:#0B1512;border-radius:22px;font-family:X;font-weight:600;font-size:84px;line-height:92px;color:#E8B85A">Pixel Panorama</div></div>'''
with sync_playwright() as p:
    b=p.chromium.launch(); g=b.new_page(viewport={'width':1080,'height':1920})
    def shot(html,path,w,h):
        g.set_viewport_size({'width':w,'height':h}); open('/tmp/p.html','w').write('<meta charset=utf-8>'+html); g.goto('file:///tmp/p.html'); g.evaluate('document.fonts.ready'); g.wait_for_timeout(120); g.screenshot(path=path)
    for l in T:
        os.makedirs(OUT+l,exist_ok=True)
        for k in range(8): shot(page(l,k),f'{OUT}{l}/{k+1}.png',1080,1920)
    shot(FEAT,OUT+'Titelbild 1024x500.png',1024,500)
    print(g.evaluate('document.fonts.size'))
from PIL import Image
import glob,shutil
shutil.copy('/home/claude/store/Symbol 512.png',OUT+'Symbol 512x512.png')
for f in glob.glob(OUT+'**/*.png',recursive=True):
    if 'Symbol' in f: continue
    Image.open(f).convert('RGB').save(f[:-4]+'.jpg',quality=93,subsampling=0); os.remove(f)
def sheet(o,l,W=480):
    im=Image.new('RGB',(4*(W+10),2*(W*16//9+10)),(70,80,76))
    for k in range(8): im.paste(Image.open(f'{OUT}{l}/{k+1}.jpg').resize((W,W*16//9),Image.LANCZOS),(k%4*(W+10),k//4*(W*16//9+10)))
    im.save(o)
sheet('/tmp/s_de.png','de'); sheet('/tmp/s_fr.png','fr',300)
