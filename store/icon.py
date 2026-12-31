import math
from PIL import Image,ImageDraw
N=48; hx=lambda s:tuple(int(s[i:i+2],16) for i in(1,3,5)); mix=lambda a,b,t:tuple(round(x+(y-x)*max(0,min(1,t))) for x,y in zip(a,b))
S=[hx(c) for c in('#0E2A33','#17404A','#2C5F66','#6E7F72','#C98A55','#EFAA5C','#F6C87A')]; shore=31
px={}
for y in range(N):
    for x in range(N):
        t=max(0,min(1,(y-6)/(shore-7)))*(len(S)-1); i=min(int(t),len(S)-2); px[x,y]=S[i] if t-i<.34 else mix(S[i],S[i+1],.5) if t-i<.67 else S[i+1]
cx,cy,r=30.5,19.5,5.2
for y in range(N):
    for x in range(N):
        if math.hypot(x+.5-cx,y+.5-cy)<r: px[x,y]=hx('#FFE9B0')
for x,y in((13,11),(17,9),(35,10),(29,8),(11,17),(38,14)): px[x,y]=hx('#EDE8D5')
# far ridge
for x in range(N):
    h=26+round(1.6*math.sin(x/3.1)+1.3*math.sin(x/1.9+2))
    for y in range(h,shore): px[x,y]=hx('#4C6A68')
# the peak: a bent horn, light from the right
top=(21,10); L=[(10,21),(11,20),(12,20),(13,19),(14,19),(15,18),(16,18),(17,17),(18,16),(19,16),(20,15),(21,14),(22,13),(23,12),(24,11),(25,10),(26,9),(27,8),(28,7),(29,6),(30,5)]
R=[22,23,24,25,25,26,27,28,29,30,30,31,32,33,34,35,36,37,38,39,40]
for k,(y,l) in enumerate(L):
    rr=R[k]; ridge=21+[0,0,1,1,1,2,2,1,1,2,3,3,2,2,3,4,4,3,3,4,4][k]
    for x in range(l,rr+1):
        lit=x>ridge; base=hx('#8E9A97') if lit else hx('#3E5558')
        if (x*3+y*5)%7==0: base=mix(base,hx('#22383C'),.35)
        snow=y<18+(2 if (x*5)%7<3 else 0)-(1 if (x%3==0) else 0)
        if snow: base=hx('#F4F1E6') if lit else hx('#9FB4BC')
        px[x,y]=base
for x in range(N):       # firs on the shore
    h=[3,4,2,3,5,3,2,4][x%8]-(1 if 17<x<31 else 0)
    for y in range(shore-h,shore): px[x,y]=hx('#12332A') if (x+y)%5 else hx('#1C4636')
for x in range(31,36):   # a hut with light
    for y in range(28,31): px[x,y]=hx('#7A5236')
for x in range(30,37): px[x,27]=hx('#C4553D')
for x in range(31,36): px[x,26]=hx('#C4553D')
px[32,29]=px[33,29]=hx('#FFE08E')
for y in range(shore,N):
    for x in range(N):
        d=y-shore; w=round(math.sin(y*1.9+x*.12)*(.5+d*.09)); sy=shore-1-round(d*1.25); c=px[max(0,min(N-1,x+w)),max(0,sy)]
        c=mix(c,hx('#0F3640'),.42+d*.014)
        if (y*7+x//3)%11==0: c=mix(c,hx('#F6C87A'),.25)
        if d==0: c=hx('#7FA79B') if (x*7)%5 else hx('#A9C4B0')
        px[x,y]=c
im=Image.new('RGB',(N,N)); [im.putpixel(k,v) for k,v in px.items()]
im.save('/home/claude/store/icon48.png')
im.resize((432,432),Image.NEAREST).save('/home/claude/wallpaperapp/app/src/main/res/drawable-xxxhdpi/ic_launcher_art.png',optimize=True)
s=im.crop((8,8,40,40)).resize((512,512),Image.NEAREST).convert('RGBA'); s.save('/home/claude/store/Symbol 512.png')
# as seen on a phone
o=Image.new('RGB',(900,520),(40,50,48)); o.paste(s,(0,0)); m=Image.new('L',(512,512)); ImageDraw.Draw(m).ellipse((0,0,511,511),fill=255); c=Image.new('RGB',(512,512),(40,50,48)); c.paste(s,(0,0),m)
for k,z in enumerate((192,96,48)): o.paste(c.resize((z,z),Image.LANCZOS),(560,20+[0,220,340][k]))
o.save('/tmp/icon.png')
