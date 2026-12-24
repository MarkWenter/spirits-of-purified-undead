"""White Parish. Run from the Forge project root with Python 3.10+.
Local datum is the grass surface block (0). South = +Z. NBT origin 10 below grade.
Container loot references and the occupied pedestal are part of the template.
"""
from collections import deque
from pathlib import Path
from random import Random
from math import sin, cos, hypot, pi, ceil
import struct, gzip

rng = Random(470078)
V = {}
air = 'air'
N,S,E,W = 'north','south','east','west'
vec = {N:(0,-1), S:(0,1), E:(1,0), W:(-1,0)}
opp = {N:S,S:N,E:W,W:E}
stone,cut,trim,dark,base,carve = ('stone_bricks','polished_andesite','polished_diorite',
                                  'deepslate_tiles','deepslate_bricks','chiseled_stone_bricks')
gilt='waxed_cut_copper'
lamp='ochre_froglight'
blue='sea_lantern'
bars='iron_bars'
web='cobweb'
moss='mossy_stone_bricks'
sl='stone_brick_slab'
cap='deepslate_tile_slab'
roof='bricks'

def put(x,y,z,b):
    V[x,y,z]=b
def get(x,y,z):
    return V.get((x,y,z),air)
def span(a,b):
    return range(a,b+1)
def box(x,y,z,X,Y,Z,b):
    for i in span(x,X):
        for j in span(y,Y):
            for k in span(z,Z):
                put(i,j,k,b)
def col(x,z,y,Y,b):
    box(x,y,z,x,Y,z,b)
def stair(mat,face,top=False):
    return mat+'_stairs[facing='+face+',half='+('top' if top else 'bottom')+']'
def wick(n=3):
    return f'white_candle[candles={n},lit=true]'
def age(x,y,z):
    wet=sin(x*.66+z*.3+y*.21)+cos(z*.57-y*.47)+(.86 if y<5 else 0)
    r=rng.random()
    if wet>1.57 and r<.7:return moss if r<.45 else 'tuff'
    if r<.12:return 'cracked_stone_bricks'
    return stone if r<.76 else 'andesite' if r<.87 else 'stone'
def tile(x,y,z):
    if sin(.54*x+.3*z)+cos(.46*z-y*.8)>1.6:
        return rng.choice(['waxed_weathered_cut_copper','waxed_exposed_cut_copper','granite'])
    return rng.choice([roof]*6+['polished_granite','granite','mud_bricks'])

def axis(x,z,f):
    dx,dz=vec[f]
    def at(u,y,off,b):
        put(x+u*dz+off*dx,y,z-u*dx+off*dz,b)
    return at

def pier(x,z,lo,hi):
    for y in span(lo,hi):
        d=min(hi-y,y-lo)
        put(x,y,z,[base,carve,trim][d] if d<3 else cut if d==3 else age(x,y,z))
def lancet(x,z,f,lo,hi,r=1,mode='tide'):
    """Splayed sill, dark reveal and a stepped two-centred arch."""
    at=axis(x,z,f)
    colors={'tide':['cyan','light_blue','white','blue','yellow','light_blue','cyan','pink'],
            'dawn':['red','orange','pink','yellow','magenta','light_blue','blue','purple'],
            'ash':['gray','light_gray','gray','cyan','light_gray','gray','light_gray','yellow']}[mode]
    for u in range(-r-1,r+2):
        h=hi-abs(u)-(abs(u)==r+1)
        if abs(u)<=r:
            at(u,lo-1,0,cut)
            at(u,lo-1,1,stair('stone_brick',opp[f]))
            for y in span(lo,h):
                t=y-lo
                c=colors[(t+2*abs(u))%8]
                if t%6==3-abs(u) or t%6==3+abs(u):c='yellow' if mode!='ash' else 'white'
                if y==h:c='light_blue' if mode=='tide' else 'yellow'
                at(u,y,0,c+'_stained_glass')
                if (u==0 and r and t%6 not in (2,3,4)) or (t%6==0 and r):
                    at(u,y,1,bars)
        else:
            for y in span(lo-1,h):at(u,y,1,carve if y in (lo-1,h) else 'andesite_wall')
        if r:
            at(u,h+1,0,dark)
            at(u,h+1,1,trim if u==0 else cut)
            at(u,h+2,1,stair('polished_andesite',opp[f]) if u else 'stone_brick_wall')
def bay():
    for x in span(0,6):
        for y in span(0,17):put(x,y,0,age(x,y,0))
    lancet(3,0,S,5,14)
    for x in (0,6):pier(x,1,0,17)

if __name__=='__main__' and '--bay' in __import__('sys').argv:
    bay()
    for y in range(17,-1,-1):
        print('  '.join(''.join(' ' if get(x,y,z)==air else '|' if get(x,y,z)==bars else '*' if 'glass' in get(x,y,z) else '#' for x in span(0,6)) for z in (1,0)))
    raise SystemExit

# Main church. Clipped corners, raised floor, perimeter cornice, ambulatory.
def hall():
    for x in span(29,63):
        for z in span(5,39):
            a,b=abs(x-46),abs(z-22)
            if a+b>29:continue
            edge=min(16-max(a,b),28-a-b)
            if edge>=0:
                col(x,z,-1,1,base)
                put(x,2,z,dark if a in (2,9,15) or b in (12,15) else cut if (a+b)%4 else stone)
                if not edge:
                    for y in span(3,18):
                        put(x,y,z,carve if y==17 else trim if y in(4,16) else age(x,y,z))
            if edge<0:
                put(x,2,z,stair('deepslate_brick',E if x==29 else W if x==63 else S if z<=22 else N))
            put(x,18,z,cap+'[type=top]')
            t=max(a,b)
            if t>=10:
                put(x,19,z,base)
                h=19+(18-t)//2
                col(x,z,20,h,tile(x,h,z))
                if t%2: put(x,h+1,z,'brick_slab')
    for f in vec:
        dx,dz=vec[f]
        for i in (-12,-6,0,6,12):
            x,z=46+dx*17+dz*i,22+dz*17-dx*i
            pier(x,z,0,18)
            col(x+dx,z+dz,0,4,age(x,1,z))
            put(x+dx,5,z+dz,stair('stone_brick',opp[f]))
            col(x+dx,z+dz,6,12,'stone_brick_wall')
            put(x+dx,13,z+dz,stair('polished_andesite',opp[f]))
        for i in (-9,-3,3,9):
            if f==N:continue
            if abs(i)==3 and f in (S,E,W):continue
            lancet(46+dx*16+dz*i,22+dz*16-dx*i,f,5,14)
    for i in (-6,0,6):
        lancet(46+i,6,N,5,16 if i==0 else 14,2,'dawn')
    # Barrel vaults and inner clustered columns.
    for s in (-1,1):
        for z in (10,16,22,28,34):
            x=46+9*s
            pier(x,z,3,17)
            for i in (-1,1):
                col(x,z+i,3,4,cut)
                col(x,z+i,5,13,'stone_brick_wall')
                col(x,z+i,14,15,trim)
            for i in span(1,8):
                y=13+[1,3,4,5,6,6,7,7][i-1]
                col(x-i*s,z,y,22 if 12<z<32 else 19,cut if i%3 else stone)
                put(x-i*s,y-1,z,stair('stone_brick',E if s==-1 else W,True))
            if z in (16,28):
                col(x-s,z,7,8,'stone_brick_wall')
                put(x-s,9,z,wick(4))
            if z!=34:
                for i in span(1,5):
                    y=13+min(i,6-i)
                    col(x,z+i,y,18,stone)
                    put(x,y-1,z+i,stair('stone_brick',N if i<3 else S,True) if i!=3 else carve)
            if z in (10,22,34):
                for i in span(1,6):col(x+i*s,z,12+min(i,7-i),18,stone)
                col(x+4*s,z,11,14,'chain')
                put(x+4*s,10,z,'lantern[hanging=true]')
            col(46,z,19,22 if 12<z<32 else 19,carve)
    for z in (10,34):
        box(40,20,z,52,20,z,stone)
    # Continuous upper gallery drum behind the ribs.
    for x in span(36,56):
        for z in span(12,32):
            if max(abs(x-46),abs(z-22))==10:col(x,z,19,23,stone)
            else:put(x,23,z,dark)

def steeple(x,z,r,y,h,broken=False):
    for i in span(0,h):
        w=round((h-i)*r/h)
        for u in span(-w,w):
            for v in span(-w,w):
                if abs(u)+abs(v)>int(w*1.46+.1):continue
                if broken and i>h*.36 and u+v>1-(i-h*.36)*.6:continue
                b=tile(x+u,y+i,z+v)
                if u*v==0 and max(abs(u),abs(v))==w:b='polished_granite' if i else base
                put(x+u,y+i,z+v,'brick_wall' if w==0 else b)
    if not broken:
        col(x,z,y+h+1,y+h+2,'deepslate_tile_wall')
        put(x,y+h+3,z,'lightning_rod')

def turret(x,z,y,h,broken=False):
    for u in span(-2,2):
        for v in span(-2,2):
            if abs(u)+abs(v)>3:continue
            for j in span(0,h):
                b=trim if j in (1,h-1) else base if j in (0,h-2) else age(x+u,y+j,z+v)
                if 2<j<h-2 and u*v==0 and max(abs(u),abs(v))==2:b='gray_stained_glass'
                if 2<j<h-2 and u*v==0 and max(abs(u),abs(v))==1:b=lamp if j==4 else dark
                put(x+u,y+j,z+v,b)
    steeple(x,z,2,y+h,7,broken)

def tower():
    for r,y,H in [(10,23,29),(7,30,37),(5,38,44)]:
        for u in span(-r-1,r+1):
            for v in span(-r-1,r+1):
                a,b=abs(u),abs(v)
                x,z=46+u,22+v
                if a+b>2*r-1:continue
                if max(a,b)<=r:
                    if max(a,b)==r or a+b>=2*r-2:
                        for j in span(y,H):put(x,j,z,age(x,j,z))
                    put(x,H,z,dark)
                put(x,H+1,z,'polished_andesite_slab')
                if max(a,b)>r or a+b==2*r-1:put(x,H,z,'stone_brick_slab[type=top]')
        for f,(dx,dz) in vec.items():
            for i in ((-5,0,5) if r==10 else (0,)):
                lancet(46+dx*r+dz*i,22+dz*r-dx*i,f,y+1,H-2,1,'ash')
                for j in span(y+1,H-2):
                    put(46+dx*(r-1)+dz*i,j,22+dz*(r-1)-dx*i,lamp if j==y+2 else dark)
            for s in (-1,1):
                x,z=46+dx*(r+1)+dz*(r-2)*s,22+dz*(r+1)-dx*(r-2)*s
                col(x,z,y,H-1,cut)
                put(x,H,z,carve)
                put(x-dx,H+1,z-dz,'stone_brick_wall')
    steeple(46,22,5,45,9)
    for s in (-1,1):
        for t in (-1,1):
            turret(46+13*s,22+13*t,17,7,s==1 and t==-1)
            turret(46+9*s,22+9*t,26,7,s==-1 and t==1)
            x,z=46+s*6,22+t*6
            col(x,z,37,39,carve)
            col(x,z,40,41,'brick_wall')
            put(x,42,z,'lightning_rod')

# Rounded entrance to the south, smaller open east door on the saint's road.
def apse(f):
    dx,dz=vec[f]
    front=f==S
    x,z=46+dx*15,22+dz*15
    at=axis(x,z,f)
    for i in span(-7,7):
        d=[7,7,7,6,6,5,4,2][abs(i)]
        for j in span(0,d):
            for y in span(-1,18):
                b=base if y<2 else cut if y==2 else air
                if y>2 and (j==d or abs(i)==7 or (abs(i)==6 and j>2)):
                    b=trim if y in(4,16) else age(x+i,y,z+j)
                at(i,y,j,b)
            at(i,17,j,dark)
            h=18+round((7-hypot(i,j))*.56)
            for y in span(18,h):at(i,y,j,tile(x+i,y,z+j))
            if hypot(i,j)>6.3:at(i,18,j,'brick_slab')
        at(i,17,d+1,'polished_andesite_slab[type=top]')
        if abs(i) in (3,6,7):
            for y in span(0,17):at(i,y,d+1,carve if y in (3,15) else cut)
            at(i,18,d+1,sl)
        if abs(i) in (4,5):
            for y in span(5,14):
                at(i,y,d,['cyan','light_blue','yellow','blue','white'][(y+abs(i))%5]+'_stained_glass')
                if y%4==1:at(i,y,d+1,bars)
            at(i,15,d+1,stair('stone_brick',opp[f]))
    lancet(x+dx*7,z+dz*7,f,10,14,1,'tide')
    for u in span(-2,2):
        for y in span(3,8-abs(u)):
            at(u,y,7,('dark_oak_planks' if y not in (4,7) else 'dark_oak_log[axis=x]') if front else air)
        for j in (8,9):
            at(u,8-abs(u),j,trim)
            at(u,9-abs(u),j,cap)
        if abs(u)==2:
            for y in span(3,6):at(u,y,9,carve if y in(3,6) else cut)
            at(u,4,10,'lantern')
            at(u,3,10,stone)
        for j in span(7,11):
            for y in span(0,2):at(u,y,j,base if y<2 else cut)
        for j in (11,12):
            at(u,0,j,stone)
            if j==11:at(u,1,j,stone)
            at(u,13-j,j,stair('stone_brick',opp[f]))
    for u in (-3,3):
        for j in span(8,12):
            for y in span(0,min(4,14-j)):at(u,y,j,age(x+u,y,z+j))
            at(u,min(4,14-j)+1,j,sl)
    if front:
        for u in span(-2,2):
            for j in span(6,9):
                for y in span(3,3+max(0,4-abs(u+1)-abs(j-7)-rng.randrange(3))):
                    at(u,y,j,rng.choice([base,stone,'cobblestone',moss,'andesite']))
        for u in (-2,1,2):at(u,3,10,sl)
    else:
        for i in (-4,4):
            at(i,3,3,'chiseled_deepslate')
            at(i,4,3,'lantern')

def altar():
    for x in span(39,53):
        for z in span(7,14):
            col(x,z,3,4 if z<=12 else 3,cut)
            if z>12:put(x,17-z,z,stair('stone_brick',N))
    box(44,5,10,48,5,10,'polished_blackstone_bricks')
    for x in span(44,48):
        put(x,6,10,wick(4) if x!=46 else 'flower_pot')
    # Bronze aureole with dark rim, inset heart and rays in front of the glass.
    for u in span(-6,6):
        for v in span(-5,7):
            r=hypot(u,v)
            x,y=46+u,10+v
            if 4.05<r<=4.85:put(x,y,8,'waxed_exposed_cut_copper')
            if r<4.2 and (not u or not v or abs(u)==abs(v) or abs(u)+abs(v)==2):
                put(x,y,8,gilt if r>1.5 else 'gold_block')
            if 4.85<r<=6 and u*v==0:put(x,y,8,'waxed_cut_copper')
            if (abs(u),abs(v)) in ((2,4),(4,2)):
                put(x,y,8,lamp)
                put(x,y,9,'iron_trapdoor[half=top,facing=south,open=true]')
    put(46,10,9,'shroomlight')
    for u in (-1,1):
        for i in span(0,4):
            col(46+u*(6-i//2),8+i//2,6+i,7+i,'mangrove_roots')
        for x,z,h in [(5,11,2),(3,12,1),(6,14,2),(3,16,1),(3,29,1),(5,33,1)]:
            x=46+u*x
            y=4 if z<=12 else 2
            col(x,z,y+1,y+h,'polished_blackstone_brick_wall')
            put(x,y+h+1,z,'lantern')
            put(x-u,y+1,z,wick(4))
        for z in (17,20,23,26,29):
            for i in span(3,7):
                if u==1 and z in (20,23) and i>=5:continue
                put(46+u*i,3,z,stair('dark_oak',S))
                if i in (3,7):put(46+u*i,3,z,'dark_oak_trapdoor[open=true,facing='+ (E if u<0 else W)+']')
        for x in (34,58):
            z=22+u*8
            box(x-1,3,z-1,x+1,3,z+1,base)
            put(x,4,z,carve)
            if (x,z)!=(34,30):
                col(x,z,5,6,trim)
                put(x,7,z,'chiseled_quartz_block')
                for a in (-1,1):
                    put(x+a,5,z,stair('diorite',E if a==-1 else W))
                    put(x+a,4,z,'diorite_slab')
                put(x,6,z-u,'diorite_slab[type=top]')
            else:
                put(x+2,3,z+1,trim)
                put(x+2,3,z+2,'diorite_slab')
    for z in span(15,36):
        for x in span(45,47):
            if z not in (24,32) or x==45:put(x,3,z,'red_carpet' if x==46 else 'brown_carpet')
    # Suspended iron wheels leave the view to the apse open.
    for z in (16,28):
        for i in (-2,2):
            col(46+i,z,14,19,'chain')
        for u in span(-2,2):
            for v in span(-2,2):
                if max(abs(u),abs(v))==2:
                    put(46+u,13,z+v,cap+'[type=top]')
                    if abs(u)==abs(v):
                        put(46+u,14,z+v,wick(4))
                        put(46+u,12,z+v,'lantern[hanging=true]')

def abbey():
    # Two storeys round the garden. The west transept is open to the rafters.
    for x in span(3,30):
        for z in span(10,34):
            d=min(x-3,30-x,z-10,34-z)
            if d>6:continue
            col(x,z,-1,1,base)
            put(x,2,z,cut if d in (1,5) else age(x,2,z))
            if d==0:
                for y in span(3,14):
                    put(x,y,z,cut if y in (8,14) else age(x,y,z))
            elif d==6:
                if (x in (9,24) and z in (16,22,28)) or (z in (16,28) and x%5==4):
                    pier(x,z,3,14)
                else:
                    for y in (7,13):put(x,y,z,stair('stone_brick',N if z>22 else S,True) if (x+z)%2 else stone)
                    put(x,9,z,'stone_brick_wall')
            if x>=9 or abs(z-22)>6:put(x,8,z,'dark_oak_planks')
            h=14+min(d,6-d)
            put(x,14,z,'dark_oak_wood')
            if d==3:put(x,18,z,cap)
            for y in span(15,h):put(x,y,z,tile(x,y,z))
            f=(E,W,S,N)[[x-3,30-x,z-10,34-z].index(d)]
            if d!=3:put(x,h+1,z,stair('brick',f if d<3 else opp[f]))
    for z,f in ((10,N),(34,S)):
        dz=vec[f][1]
        for x in range(3,30,5):
            pier(x,z+dz,0,14)
            for y in (5,11):
                lancet(x+2,z,f,y,y+2,1,'ash')
        for x in span(3,29):
            put(x,14,z+dz,sl+'[type=top]')
            put(x,8,z+dz,'polished_andesite_slab')
    for z in (11,15,19,25,29,33):pier(2,z,0,14)
    for z in (18,22,26):
        lancet(3,z,W,4,12 if z==22 else 10,1,'tide')
    for u,v in [(0,0),(-1,0),(1,0),(0,1),(0,-1),(-4,-1),(4,-1)]:
        put(3,14+v,22+u,'yellow_stained_glass' if u==0 else 'cyan_stained_glass')
    for z in (12,32):
        for y in (4,10):
            lancet(3,z,W,y,y+3,1,'ash')
    # Cloister openings and garden.
    for z in span(19,25):
        box(28,3,z,31,7-abs(z-22)//2,z,air)
        box(28,9,z,31,13-abs(z-22)//2,z,air)
    for y in (3,9):
        for z in (19,25):
            col(29,z,y,y+3,'stripped_dark_oak_wood')
            put(29,y+4,z,'lantern')
        for z in (20,24):
            for j in (0,1):
                put(29,y+j,z,'dark_oak_door[facing=east,half='+('upper' if j else 'lower')+',hinge='+('left' if z==20 else 'right')+',open=true]')
    for x in span(10,23):
        for z in span(17,27):
            col(x,z,0,1,'dirt')
            put(x,2,z,rng.choice(['grass_block','moss_block','rooted_dirt']) if abs(z-22)>1 else rng.choice([moss,'cobblestone','gravel','andesite']))
            if abs(z-22)>1 and rng.random()<.23:put(x,3,z,rng.choice(['azure_bluet','white_tulip','fern','oxeye_daisy']))
    for z in (13,31):
        for x in (7,14,21,27):
            for y in (8,14):
                col(x,z,y-2,y-1,'chain')
                put(x,y-3,z,'lantern[hanging=true]')
    for i in span(0,5):
        for z in (30,31,32):
            x=11+i
            col(x,z,3,2+i,'dark_oak_planks')
            put(x,3+i,z,stair('dark_oak',E))
            col(x,z,4+i,9,air)
    for x in (18,19,20,22,23,25,26):
        col(x,33,3,5,'bookshelf')
        col(x,33,9,10,'bookshelf')
    for x in (10,21,26):
        put(x,9,11,'spruce_slab[type=top]')
        put(x,10,11,wick(2))
        put(x+1,9,11,'bookshelf')
        put(x,9,12,stair('spruce',S))
    for z in (14,30):
        for x in (5,7):
            col(x,z,3,4,base)
            put(x,5,z,wick(4))
    # A single breach through the south walk; broken beams, corresponding fall below.
    for x in span(4,14):
        for z in span(26,35):
            r=hypot(x-9,z-31)+rng.random()*1.7
            if r<5.9:
                col(x,z,13+int(r*.32),19,air)
            if r<4.5:
                col(x,z,7,13,air)
            if z>=32 and r<5:
                col(x,z,4+rng.randrange(3),14,air)
            if z>=32 and r<6:
                col(x,z,3,3+rng.randrange(2),rng.choice([stone,'cobblestone',moss]))
                put(x,5 if get(x,4,z)!=air else 4,z,rng.choice([sl,'brick_slab',air]))
    for x in (7,11):
        box(x,8,27,x,8,30,'dark_oak_log[axis=z]')
    for x,y,z in [(5,12,29),(12,12,30),(13,6,33),(9,6,28),(4,13,19)]:put(x,y,z,web)

def vaults():
    # Connected excavations. Keep the undisturbed surrounding terrain out of the file.
    for x1,z1,x2,z2 in [(15,10,32,23),(16,22,29,33),(30,13,52,31)]:
        for x in span(x1,x2):
            for z in span(z1,z2):
                edge=x in (x1,x2) or z in (z1,z2)
                col(x,z,-10,0,base if edge else air)
                put(x,0,z,dark)
                put(x,-9,z,'polished_deepslate' if x%5==0 or z%5==0 else rng.choice([base,base,'deepslate_tiles','tuff']))
                if edge:
                    for y in span(-8,-1):
                        put(x,y,z,age(x,y,z) if y>-6 else rng.choice([base,'cracked_deepslate_bricks','tuff']))
    # Eleven steps down from north abbey walk.
    for i in span(0,11):
        x=16+i
        y=2-i
        for z in span(12,14):
            col(x,z,-9,y-1,base)
            put(x,y,z,stair('stone_brick',W) if i<11 else base)
            col(x,z,y+1,5 if i<=4 else 1 if i==5 else y+4,air)
        if i in (3,7,10):
            put(x,y+2,11,'soul_lantern')
            put(x,y+1,11,stone)
    for x in (18,23,28):
        for z in (16,21):
            pier(x,z,-8,-1)
            for i in (-1,1):
                for a in (1,2):
                    col(x+i*a,z,-4+a,-1,stone)
                    put(x+i*a,-5+a,z,stair('stone_brick',W if i>0 else E,True))
            put(x,-5,z+1,'soul_lantern')
            put(x,-6,z+1,carve)
    for x,z,h in [(17,17,3),(17,18,2),(18,18,2),(20,21,2),(21,21,3),(21,20,1),(25,16,2),(26,16,3),(26,17,1),(30,21,3)]:
        for j in range(h):
            put(x,j-8,z,rng.choice(['barrel[facing=south]','hay_block','spruce_planks','barrel[facing=east]']))
    box(29,-8,17,33,-4,20,air)
    # Hidden laboratory entered behind the last stacks.
    box(24,-8,21,26,-5,24,air)
    box(24,-8,23,24,-6,23,bars)
    box(20,-8,28,24,-8,30,cut)
    for x in (20,24):
        for z in (28,30):
            col(x,z,-7,-5,'diorite_wall')
            col(x,z,-3,-1,'chain')
    box(20,-4,28,24,-4,30,cap)
    put(22,-7,29,blue)
    put(22,-6,29,'soul_lantern')
    for x,z in [(21,29),(23,29),(22,28),(22,30)]:
        col(x,z,-7,-5,'light_blue_stained_glass')
    put(22,-5,29,blue)
    for x in (18,26):
        col(x,30,-8,-7,carve)
        put(x,-6,30,'soul_lantern')
        col(x,31,-8,-6,'bookshelf')
    # Chamber of awakening with a chained bronze baldachin and a broken screen.
    for z in (15,29):
        for x in (33,37,45,49):pier(x,z,-8,-1)
    for z in (16,26):
        for x in (34,48):
            pier(x,z,-8,-1)
            put(x,-5,z+1,'soul_lantern')
            put(x,-6,z+1,cut)
            for d in (-1,1):
                col(x+d,z,-3,-1,stone)
    for x in (33,49):
        for z in span(15,29):
            if 17<=z<=21 or z==25:continue
            col(x,z,-8,rng.randint(-7,-3),bars)
            col(x,z,-2,-1,bars)
    for x in span(36,46):
        for z in span(17,23):
            d=max(abs(x-41)-2,abs(z-20))
            if d<3:col(x,z,-8,-7,base)
            else:put(x,-8,z,stair('deepslate_brick',N if z==23 else S if z==17 else E if x<41 else W))
            if d==2:put(x,-7,z,stair('deepslate_tile',N if z==22 else S if z==18 else E if x<41 else W))
    for x in span(39,43):
        put(x,-6,20,gilt if x in (39,43) else 'smooth_quartz_slab')
    for x in (38,44):
        for z in (18,22):
            col(x,z,-2,-1,'chain')
            put(x,-4,z,'lantern[hanging=true]')
        for z in span(18,22):put(x,-3,z,'waxed_cut_copper_slab[type=top]')
    for x in span(39,43):
        for z in (18,22):put(x,-3,z,cap+'[type=top]')
    for x in (35,47):
        col(x,20,-8,-6,cut)
        put(x,-5,20,gilt)
        put(x,-4,20,wick(4))
    for x in (36,41,46):
        col(x,14,-8,-6,base)
        put(x,-5,14,'soul_lantern')
        put(x,-6,13,blue)
    for x,z in [(34,15),(35,16),(46,16),(47,16),(47,17),(48,23),(30,15),(20,25),(19,25)]:
        col(x,z,-rng.randint(1,3),-1,web)

def tree(x,y,z,s=1,alive=False):
    # Crooked trunk with forks in all three dimensions and narrowing branch tips.
    def twig(nodes,b):
        for a,c in zip(nodes,nodes[1:]):
            n=max(abs(i-j) for i,j in zip(a,c))
            last=a
            for i in span(0,n):
                u,v,w=[round(j+(k-j)*i/n) for j,k in zip(a,c)]
                if i and b==wood:
                    for A,B,C in [(last[0],v,last[2]),(u,v,last[2])]:
                        if get(x+s*A,y+B,z+C)==air:put(x+s*A,y+B,z+C,wood)
                last=u,v,w
                if get(x+s*u,y+v,z+w) in (air,'fern','azure_bluet','white_tulip','oxeye_daisy'):
                    put(x+s*u,y+v,z+w,b)
    wood='dark_oak_wood'
    twig([(0,1,0),(0,3,0),(1,4,0),(1,5,0),(0,6,0),(-1,8,1),(-1,9,1)],wood)
    for a,b in [(1,0),(-1,0),(0,1),(0,-1)]:twig([(0,2,0),(a,1,b)],wood)
    for path in [[(1,4,0),(3,5,-1),(3,7,-1),(4,8,-2)],[(0,5,0),(-2,5,-1),(-3,7,-1),(-4,7,-2)],[(0,6,0),(0,7,2),(2,8,3)], [(-1,8,1),(-2,9,1),(-3,10,2)],[(-1,9,1),(0,10,0),(0,11,-1)]]:
        twig(path,wood)
        a,b,c=path[-1]
        twig([(a,b,c),(a,b+1,c),(a+1,b+1,c)],'dark_oak_fence')
        if alive:
            for i in range(45):
                u,v,w=rng.randint(-2,2),rng.randint(-1,2),rng.randint(-2,2)
                if u*u+v*v+w*w<=5:
                    p=(x+s*a+u,y+b+v,z+c+w)
                    if get(*p)==air:put(*p,'azalea_leaves[persistent=true]')

def moat():
    """Closed contour around both wings. Classify the banks from the water mask,
    so the sample never depends on terrain, flowing water or a water tick."""
    water=set()
    inner=set()
    for x in span(-12,85):
        for z in span(-12,62):
            u,v=abs(x-36)-27,abs(z-24)-16
            d=hypot(max(0,u),max(0,v))+min(max(u,v),0)-11
            phase=sin(.24*x+.18*z)+.48*cos(.42*z-.35*x)
            d+=.72*phase
            width=6.2+sin(.38*x-.12*z)+.4*cos(z*.7)
            if x>68 and abs(z-22)<=6:
                d=x-74
                width=7
            if d<=0:inner.add((x,z))
            elif d<=width:water.add((x,z))
    shore=set()
    for x,z in sorted(water):
        for dx,dz in vec.values():
            pos=x+dx,z+dz
            if pos not in water:shore.add(pos)
        put(x,-4,z,rng.choice(['tuff','clay','gravel','deepslate']))
        col(x,z,-3,-2,'water')
        col(x,z,-1,0,air)
        if x<70 or abs(z-22)>4:
            if rng.random()<.021:put(x,-1,z,'lily_pad')
    for x,z in sorted(shore):
        inside=(x,z) in inner
        col(x,z,-4,-2,'tuff')
        put(x,-1,z,age(x,1,z) if inside else 'andesite')
        put(x,0,z,rng.choice([stone,moss,'cobblestone','mossy_cobblestone']) if inside else rng.choice(['rooted_dirt','grass_block','moss_block','coarse_dirt']))
        if abs(z-22)<=3 and x>67:continue
        if inside:
            if (x+z)%13==1:
                col(x,z,0,1,carve)
                put(x,2,z,sl if x%4 else 'lantern')
            elif sin(x*.31+z*.52)>.1:
                put(x,1,z,rng.choice([sl,'mossy_stone_brick_slab','cobblestone_slab']))
        elif rng.random()<.3:
            put(x,1,z,rng.choice(['moss_carpet','moss_block','mossy_cobblestone_slab','andesite_slab']))
    # Inset the abutments; do not obstruct the centre of the arch.
    for z in span(20,24):
        for x in (75,81):water.discard((x,z))
    accessible={(78,22)}
    q=deque(accessible)
    while q:
        x,z=q.popleft()
        for dx,dz in vec.values():
            p=x+dx,z+dz
            if p in water and p not in accessible:
                accessible.add(p)
                q.append(p)
    assert accessible==water and {(40,-6),(-6,22),(40,55)}<=water
    print('Continuous moat:',len(water),'water columns')

def finish():
    # Hinged doors and masonry balustrade at the west gallery.
    for x in (9,24):
        col(x,22,3,6,air)
        for z in (20,24):
            pier(x,z,3,7)
            put(x,6,z+(1 if z==20 else -1),stair('stone_brick',N if z==20 else S,True))
    for z in span(19,25):
        put(30,9,z,'stone_brick_wall')
    for x in span(17,22):
        for z in (11,15):
            if get(x,3,z)==air:put(x,3,z,'dark_oak_fence')
    for x in (18,21):
        put(x,3,15,carve)
        put(x,4,15,'lantern')
    # Cold pin lights on the dais and vault ribs; lanterns need a full underside.
    for x in (38,44):
        for z in (18,22):
            put(x,-3,z,gilt)
            put(x,-4,z,'lantern[hanging=true]')
        put(x,-7,21,blue)
        put(x,-6,21,wick(3))
    for x in (37,45):
        col(x,14,-8,-1,'polished_deepslate')
        col(x,14,-5,-3,'dark_prismarine')
        put(x,-4,14,blue)
        put(x,-4,15,bars)
    for x in (39,43):
        col(x,18,-2,-1,bars)
        put(x,-3,22,gilt)
        put(x,-4,22,'chain')
    for x in span(40,42):
        put(x,-7,20,blue)
        put(x,-6,20,'smooth_quartz_slab')
    for z in (16,28):
        for x in (44,48):
            for i in (-2,2):put(x,13,z+i,'polished_blackstone')
    # Unite each diagonal ray with the bronze ring. Stagger the fractured roots.
    for u in (-1,1):
        for v in (-1,1):
            for a,b in ((2,1),(3,2),(4,3),(2,3)):
                put(46+a*u,10+b*v,8,'waxed_exposed_cut_copper')
            put(46+u,10+v,9,'waxed_cut_copper_slab'+('[type=top]' if v<0 else ''))
        for x,y,z in [(6,5,8),(6,8,8),(5,8,8),(5,10,9),(4,10,9)]:
            put(46+x*u,y,z,'mangrove_roots')
    for x,y,z in [(6,13,35),(12,14,35),(5,12,29)]:
        put(x,y,z,air)
    box(10,8,27,11,8,28,'dark_oak_wood')
    box(11,8,26,11,8,27,'dark_oak_wood')
    col(14,31,11,13,air)
    # Rain damage and fallen masonry on the sunken corner of the south walk.
    for x,z in [(9,34),(11,34),(12,33),(6,32),(7,30),(16,36),(24,37),(31,39),(57,37),(60,36),(60,37)]:
        for i in range(17):
            u,v=x+rng.randrange(-2,3),z+rng.randrange(0,4)
            if get(u,1,v) in (air,'moss_carpet','fern','azure_bluet'):
                put(u,1,v,rng.choice([sl,moss,'andesite_slab','mossy_stone_brick_slab','granite_slab','brick_slab']))
    # The breach in the south-east aisle cuts through the eave and high window.
    for x in span(55,61):
        for z in span(32,39):
            r=hypot(x-57,z-36)+rng.random()*1.25
            if r<3.55:
                for y in span(12+round(1.6*r),23):
                    if x<58 or z>36:put(x,y,z,air)
    for x,y,z in [(55,11,38),(55,12,38),(56,10,38),(55,10,38),(56,9,38),(55,9,38)]:
        put(x,y,z,air)
        put(x,y,z+1,air)
    # Patchy hanging vegetation under the leaks, concentrated at the fractures.
    for x,y,z in [(7,12,35),(13,14,35),(20,14,35),(26,7,35),(31,13,38),(54,16,39),(58,15,38),(63,15,30),(42,16,44),(67,14,18),(30,15,7),(56,22,29),(37,27,31),(24,14,18),(9,14,26),(34,18,9)]:
        for u in (-1,0,1):
            h=rng.randrange(2,6)
            for j in span(0,h):
                a,b,c=x+u,y-j,z
                if get(a,b,c) in (air,'stone_bricks','andesite',moss,'stone') and any(get(a+dx,b+dy,c+dz)!=air for dx,dy,dz in [(0,1,0),(0,0,-1),(0,0,1),(1,0,0),(-1,0,0)]):
                    put(a,b,c,'oak_leaves[persistent=true]')
    # Weather-softened outer foundation and small groundcover clusters.
    for x,z in [(3,36),(11,36),(23,37),(37,40),(52,41),(61,35),(65,27),(68,15),(35,4),(31,9),(2,18),(3,29),(30,42),(53,44),(67,33)]:
        for j in range(24):
            a,c=x+rng.randrange(-2,3),z+rng.randrange(-2,3)
            if get(a,1,c)==air and get(a,0,c)!=air and get(a,2,c)==air:
                put(a,1,c,rng.choice(['moss_block','moss_carpet','oak_leaves[persistent=true]','mossy_cobblestone_slab']))
    for x,z in [(43,46),(49,46),(36,40),(56,40),(66,16),(66,28)]:
        col(x,z,0,1,base)
        put(x,2,z,carve)
        put(x,3,z,'lantern')

def grounds():
    for x in span(0,85):
        for z in span(0,52):
            if not (min(abs(z-22),abs(z-47)+abs(x-46)*.6)<3+rng.random() or
                    (x<66 and 3+sin(.27*x)*2<z<42+sin(.21*x)*3) or 69<x<85 and 4<z<41):continue
            if (x,0,z) in V:continue
            road=(x>67 and abs(z-22)<=2 or z>46 and abs(x-46)<=2)
            b=rng.choice(['andesite','cobblestone',moss,'gravel','coarse_dirt']) if road else rng.choice(['moss_block','grass_block','coarse_dirt','rooted_dirt','podzol'])
            put(x,0,z,b)
            if not road and rng.random()<.16 and get(x,1,z)==air:
                put(x,1,z,rng.choice(['moss_carpet','brown_mushroom','fern','azure_bluet']) if b!='coarse_dirt' else 'moss_carpet')
    # Narrow stone arch over rainwater. Banks and bed form a watertight basin.
    moat()
    for z in span(20,24):
        for x in span(73,83):
            a=abs(x-78)
            if a>=3:col(x,z,-4,0,base)
            if a>=2:put(x,0,z,stair('stone_brick',W if x<78 else E,True))
            if a<=3:
                put(x,1,z,age(x,1,z))
                if a<3:put(x,2,z,sl)
            elif a==4:put(x,1,z,stair('stone_brick',E if x<78 else W))
            if abs(z-22)==2:
                col(x,z,0 if a>=3 else 1,2,age(x,0,z))
                put(x,3,z,'stone_brick_wall' if a<4 else carve)
                if a==4:put(x,4,z,'lantern')
    for x,z,h in [(71,17,4),(72,27,3),(83,26,2),(52,46,2),(39,45,3),(24,40,1)]:
        col(x,z,0,h,age(x,2,z))
        put(x,h+1,z,carve)
        put(x,h+2,z,sl)
    for x,z,s in [(70,33,-1),(81,15,-1),(29,42,-1),(11,40,1)]:
        tree(x,0,z,s)
    tree(16,2,25,1,True)
    for x,z in [(12,19),(21,19)]:
        col(x,z,3,5,'dark_oak_fence')
        for u,v in ((0,0),(1,0),(0,1),(0,-1),(-1,0)):
            put(x+u,6,z+v,'azalea_leaves[persistent=true]')
    for x,z in [(31,35),(55,32),(36,33),(53,22),(54,23),(56,23),(4,24),(6,26),(7,27),(57,10),(59,11),(60,12)]:
        for i,j in [(1,0),(0,1),(0,0)]:
            if get(x+i,3,z+j)==air:
                put(x+i,3,z+j,rng.choice([sl,'cobblestone_slab','andesite_slab','mossy_stone_brick_slab',stone]))

def walk():
    def clear(x,y,z):
        return get(x,y,z) in (air,'fern','azure_bluet','white_tulip','oxeye_daisy')
    def floor(x,y,z):
        b=get(x,y,z)
        return (b not in (air,bars,web,'water','chain') and not any(a in b for a in ('wall','door','candle','fence','lantern','leaves'))) or (y==0 and (x,y,z) not in V)
    start=(84,0,22)
    prev={start:None}
    q=deque([start])
    while q:
        x,y,z=q.popleft()
        for dx,dz in vec.values():
            a,b=x+dx,z+dz
            if not (0<=a<=85 and 0<=b<=52):continue
            for h in (y,y-1,y+1):
                if (a,h,b) in prev or not floor(a,h,b):continue
                if all(clear(a,k,b) for k in span(h+1,max(y,h)+2)) and clear(x,max(y,h)+2,z):
                    prev[a,h,b]=(x,y,z)
                    q.append((a,h,b))
    for pos in [(46,3,33),(46,4,12),(6,2,22),(21,8,31),(21,2,22),(29,-9,14),(41,-9,25),(22,-9,26)]:
        if pos not in prev:
            print('Disconnected:',pos,[(x,y,z,get(x,y,z)) for x,y,z in prev if abs(x-pos[0])+abs(y-pos[1])+abs(z-pos[2])<3][:5])
            raise AssertionError(pos)
    print('Walkable routes from bridge to both floors, altar, cellar and laboratory OK')

def processional_walk():
    # Remains of the processional path between the blocked porch and cloister.
    # The route bends south around the old tree and stops at the washout.
    for x in span(6,69):
        center=round(43.5+2.4*sin((x-19)*.096))
        if x>49:center-=round((x-49)*.30)
        for z in span(38,50):
            if get(x,0,z)==air and (x,0,z) in V:continue
            if get(x,1,z) not in (air,'fern','moss_carpet','azure_bluet'):continue
            if get(x,0,z) in (carve,base,stone,moss):continue
            d=abs(z-center)
            if abs(x-46)<5 and z>=46:d=min(d,abs(x-46))
            if d<=1 or (d==2 and rng.random()<.63):
                put(x,0,z,rng.choice(['andesite','gravel',moss,'cobblestone','coarse_dirt',stone]) if d!=2 else age(x,0,z))
                if get(x,1,z)!='moss_carpet':put(x,1,z,air)
            elif d<5 and rng.random()<.5:
                put(x,0,z,rng.choice(['podzol','moss_block','grass_block','rooted_dirt']))
                if rng.random()<.24:put(x,1,z,rng.choice(['fern','azure_bluet','moss_carpet']))
    for x,z,h in [(18,39,4),(18,45,2),(24,40,3),(24,46,4),(33,42,2),(33,48,1),(57,40,3),(57,46,2)]:
        col(x,z,0,h,cut)
        put(x,1,z,carve)
        put(x,h+1,z,age(x,h,z))
        put(x,h+2,z,sl)
        for side,(dx,dz) in vec.items():
            if get(x+dx,1,z+dz)==air:put(x+dx,1,z+dz,stair('stone_brick',opp[side]))
        if h>2:
            put(x,h+1,z+1,stone)
            put(x,h+2,z+1,'mossy_stone_brick_slab')
            put(x,h,z+1,'lantern[hanging=true]')
    for x,z in [(14,44),(21,46),(26,43),(35,42),(39,43),(51,42),(55,45),(60,45),(62,37),(62,32)]:
        for j in range(15):
            u,v=x+rng.randrange(-2,3),z+rng.randrange(-1,2)
            if get(u,1,v)==air and get(u,2,v)==air:
                put(u,0,v,'moss_block')
                put(u,1,v,rng.choice(['lily_of_the_valley','azure_bluet','moss_carpet','fern','white_tulip']))
    # Two broken lengths of iron rail border the raised south bank.
    for x in (11,12,13,14,15,16,30,31,32,33,34,35,36,54,55,56,57,58):
        z=48 if x<18 else 49
        if get(x,1,z)!=air:continue
        put(x,0,z,moss)
        put(x,1,z,bars if x%5 else carve)
        if x%5==0:put(x,2,z,sl)
    # Help the wheel read across the length of the sanctuary.
    for s in (-1,1):
        for t in (-1,1):
            for a,b in ((2,3),(3,2),(3,3),(4,3),(3,4)):
                x,y=46+a*s,10+b*t
                put(x,y,8,'waxed_exposed_cut_copper' if a+b==6 else 'polished_blackstone' if a+b==7 else air)
            put(46+2*s,10+2*t,8,'waxed_cut_copper')
            put(46+3*s,10+3*t,9,'waxed_cut_copper_slab'+('[type=top]' if t<0 else ''))
            put(46+2*s,10+t,8,'waxed_exposed_cut_copper')
            put(46+2*s,10+4*t,9,'iron_bars')
            put(46+4*s,10+2*t,9,'iron_bars')

    # Full-footed pedestals for the last pew and porch after rubble placement.
    for x in (43,49):put(x,3,29,'polished_blackstone')
    for x in (44,48):put(x,3,47,carve)
    for (x,y,z),b in list(V.items()):
        support=get(x,y-1,z)
        if b in ('fern','azure_bluet','moss_carpet','brown_mushroom') and support==air:
            put(x,y,z,air)
        elif b=='brown_mushroom' and support!='podzol':
            put(x,y,z,'moss_carpet')
        elif b in ('fern','azure_bluet') and support not in ('grass_block','dirt','moss_block','coarse_dirt','rooted_dirt','podzol'):
            put(x,y,z,'moss_carpet')

def tower_quarters():
    """The three rooms are fitted inside the existing taper. Keep exterior light wells."""
    timber='stripped_dark_oak_log'
    oak='spruce_planks'
    beam='dark_oak_planks'
    fence='spruce_fence'
    shelf='spruce_slab[type=top]'

    def bed(x,y,z,face,color):
        dx,dz=vec[face]
        for part,i in [('head',0),('foot',1)]:
            put(x-i*dx,y,z-i*dz,f'{color}_bed[part={part},facing={face}]')

    def drop(x,ceiling,z,n=1):
        col(x,z,ceiling-n,ceiling-1,'chain')
        put(x,ceiling-n-1,z,'lantern[hanging=true]')

    # The back of the last western pillar conceals a continuous ladder.
    # Keep the original floor and both neighbours of the end pew.
    for x,z in [(38,29),(39,30),(37,30),(38,31)]:
        for y in span(3,23):
            if (x,z)==(38,31) and y<6:continue
            if (x,z)==(38,29) and y>=18:put(x,y,z,timber)
            elif y<18:put(x,y,z,carve if y in (4,15) else base if y in (3,16) else cut if y in (5,14) else stone)
            else:put(x,y,z,base)
    col(38,30,3,23,'ladder[facing=south]')
    for x in (37,39):
        col(x,31,3,4,base)
        put(x,5,31,carve)
        col(x,31,6,12,'stone_brick_wall')
        col(x,31,13,14,cut)
        put(x,15,31,stair('stone_brick',N))
    put(38,6,31,timber)
    put(39,4,32,stone)
    put(39,5,32,wick(2))
    for y in (8,15,21):put(38,y,31,'pearlescent_froglight')
    # Slim slots in the inner shell let a few points of light reach the rungs.
    for y in (8,15):put(38,y,32,bars)
    # Floors run under the furniture. Keep the old stone at the windows.
    for level,r in [(23,9),(29,6),(37,4)]:
        for x in span(46-r,46+r):
            for z in span(22-r,22+r):
                u,v=abs(x-46),abs(z-22)
                if u+v>=2*r or (level==23 and max(u,v)>7) or (level==23 and x==38 and z==30):continue
                if level>23 and get(x,level+1,z)=='polished_andesite_slab':
                    put(x,level+1,z,air)
                if level==23 or max(u,v)<r:
                    put(x,level,z,beam if u==r-1 or v==r-1 or (level==23 and u+v>10) else oak)
    # Framing and panelling. The end bays are part of the corner pinnacles.
    for x in (41,51):
        for z in (18,25):
            col(x,z,24,28,timber)
            put(x,24,z,'polished_deepslate')
            for dx in (-1,1):
                put(x+dx,28,z,stair('dark_oak',E if dx<0 else W,True))
        box(x,28,16,x,28,27,'dark_oak_log[axis=z]')
    for z in (18,25):
        box(41,28,z,51,28,z,'dark_oak_log[axis=x]')
    # Cloister kitchen, stone washbasin and cold hearth.
    for x in span(38,43):
        put(x,24,15,'barrel[facing=south]' if x in (39,42) else oak)
    put(38,24,15,'water_cauldron[level=2]')
    for x in (40,41):
        put(x,24,15,'smoker[facing=south]' if x==40 else 'furnace[facing=south]')
        col(x,15,25,28,stone)
        put(x,26,16,stair('stone_brick',N,True))
        put(x,27,16,sl)
    put(39,25,15,'flower_pot')
    put(42,25,15,'potted_fern')
    put(43,25,15,wick())
    for x,z,h in [(38,18,2),(38,19,1),(39,18,1),(43,14,1),(44,14,2)]:
        col(x,z,24,23+h,'barrel[facing=east]')
    put(38,25,19,'lantern')
    box(38,24,20,38,24,23,oak)
    put(38,25,21,'potted_brown_mushroom')
    put(38,25,23,'cake[bites=3]')
    for z in (20,21,22,23):
        put(38,27,z,'spruce_slab')
    for x,z in [(40,16),(45,16),(53,20),(40,26),(53,26)]:drop(x,29,z,1)
    # The last meal. Worn, asymmetrical runners, two opposing benches and a high seat.
    for x in span(42,50):
        put(x,24,22,oak if x in (42,46,50) else shelf)
        for z in (20,24):
            if x in (43,44,46,48,49) and (x,z)!=(49,24):
                put(x,24,z,stair('spruce',N if z==20 else S))
        if x in (43,49):put(x,25,22,wick(4))
        elif x in (44,48):put(x,25,22,'light_gray_carpet')
    put(46,25,22,'potted_lily_of_the_valley')
    put(50,25,22,'cake[bites=5]')
    put(41,24,22,stair('dark_oak',W))
    for x in (44,48):
        put(x,28,22,timber)
        drop(x,28,22)
    box(45,28,22,47,28,22,'dark_oak_log[axis=x]')
    for x in (39,40,51,52):
        for z in span(19,26):
            if get(x,24,z)==air and (x+z)%9:
                put(x,24,z,'brown_carpet' if x in (39,52) else 'red_carpet')
    # Small curtained infirmary at the quiet end, with linens and drying herbs.
    box(48,28,14,48,28,18,'dark_oak_log[axis=z]')
    box(48,28,18,53,28,18,'dark_oak_log[axis=x]')
    for x,z in [(48,14),(48,18),(53,18)]:
        col(x,z,24,27,timber)
    for x in (49,52):
        col(x,18,25,27,'light_gray_wool')
        put(x,24,18,beam)
    for x in (50,52):
        bed(x,24,14,N,'white')
        put(x,24,16,'cyan_carpet')
    put(51,24,14,'barrel[facing=south]')
    put(51,25,14,'lantern')
    put(49,24,15,'bookshelf')
    put(49,25,15,'potted_azure_bluet')
    put(54,24,17,'water_cauldron[level=1]')
    put(53,25,18,'bookshelf')
    drop(50,29,16,1)
    # Laundry corner, half empty stores and linen mending bench.
    for x in (51,52,53):
        put(x,24,29,oak if x!=52 else 'loom[facing=north]')
    put(51,25,29,'lantern')
    put(53,25,29,'white_carpet')
    put(52,24,28,stair('spruce',N))
    for x in (40,41,42):
        col(x,30,24,25 if x==41 else 24,'barrel[facing=north]')
    put(40,25,30,'lantern')
    put(39,24,30,'dark_oak_fence')
    put(38,24,31,'dark_oak_fence')
    for x,z in [(39,14),(53,29),(40,30)]:put(x,28,z,web)

    # Shared dormitory. Six alcoves under the paired rafters.
    for s in (-1,1):
        x=46+5*s
        f=W if s<0 else E
        for z in (18,21,24):
            bed(x,30,z,f,'light_gray' if z==21 else 'white')
            put(x,30,z+1,'barrel[facing='+opp[f]+']')
            put(x,31,z+1,'lantern' if z!=21 else wick(2))
            put(x-s,30,z+1,'blue_carpet')
        for z in (17,20,23):
            col(x,z,30,32,'bookshelf' if z==20 else beam)
            col(x-s,z,30,35,timber)
            col(x,z,33,35,'dark_oak_fence')
            put(x-s,36,z,carve)
            if z!=17:put(x-s,34,z+1,'light_gray_wool')
        for a in (x,x-s):
            box(a,35,17,a,35,25,'dark_oak_log[axis=z]')
            for z in (18,21,24):
                put(a,34,z,'spruce_slab[type=top]')
        for z in (18,24):
            for j in span(1,3):
                put(46+s*j,36,z,'stripped_dark_oak_log[axis=x]')
        for z in span(18,25):
            if s>0 and z<20:continue
            put(46+s*3,30,z,'cyan_carpet' if z%3==0 else 'gray_carpet')
    for z in (20,24):drop(48,37,z,2)
    put(48,30,17,'bookshelf')
    put(48,31,17,'potted_white_tulip')
    put(49,30,17,'water_cauldron[level=2]')
    put(47,30,17,air)
    put(46,39,26,air)
    for z in (20,21,22):
        put(47,30,z,'blue_carpet')
    put(51,36,25,web)
    # Watchkeeper's garret, with a small writing desk under the north light.
    for x in (43,49):
        for z in (19,25):
            col(x,z,38,43,timber)
            put(x,38,z,base)
            put(x,42,z,carve)
        box(x,43,19,x,43,25,'dark_oak_log[axis=z]')
    for z in (19,25):
        box(43,43,z,49,43,z,'dark_oak_log[axis=x]')
        put(44,42,z,stair('dark_oak',W,True))
        put(48,42,z,stair('dark_oak',E,True))
    box(46,43,19,46,43,25,'dark_oak_log[axis=z]')
    drop(46,43,22,2)
    bed(50,38,20,N,'blue')
    put(50,38,22,'barrel[facing=west]')
    put(50,39,22,'lantern')
    box(50,38,23,50,40,24,'bookshelf')
    box(49,38,23,49,38,24,'bookshelf')
    put(49,39,24,'potted_fern')
    for x in (45,46,47):
        put(x,38,19,'cartography_table' if x==46 else oak)
    put(45,39,19,'lantern')
    put(47,39,19,'potted_lily_of_the_valley')
    put(46,38,20,stair('spruce',S))
    put(48,38,20,'lectern[facing=south]')
    for z in (20,21,23,24):
        col(42,z,38,40 if z!=23 else 39,'bookshelf')
    put(42,40,23,wick(3))
    for z in span(21,25):
        for x in (46,47,48):
            put(x,38,z,'red_carpet' if x==47 and z%2==0 else 'brown_carpet')
    put(50,43,23,web)
    # Two wide flights. Remove the old half-slab skin and cut through the deck
    # only where the ascending player needs headroom.
    for bottom,steps,x,z,face in [(23,6,43,26,E),(29,8,44,18,S)]:
        top=bottom+steps
        dx,dz=vec[face]
        for i in range(steps):
            y=bottom+1+i
            for lane in (0,1):
                a,b=x+i*dx+lane*dz,z+i*dz+lane*dx
                col(a,b,bottom+1,y-1,beam if i%3 else timber)
                put(a,y,b,stair('spruce',face))
                col(a,b,y+1,y+3,air)
                if y>=top-3:col(a,b,top+1,top+2,air)
            # The banister follows the pitch and continues around the opening.
            a,b=x+i*dx+2*dz,z+i*dz+2*dx
            col(a,b,bottom+1,y,timber if i%3==0 else oak)
            put(a,y+1,b,fence)
            if y>=top-3:
                put(a,top+1,b,fence)
                put(x+i*dx-dz,top+1,z+i*dz-dx,fence)
        for lane in (0,1):
            put(x+(steps-5)*dx+lane*dz,top+1,z+(steps-5)*dz+lane*dx,fence)
    # Light landing, frayed handrail finials and open alcove below the stair.
    for x,y,z in ((43,26,28),(46,32,18),(48,31,28),(46,39,25)):
        put(x,y,z,'lantern')
    for x in (45,46,47):
        put(x,24,26,'bookshelf')
    put(48,24,26,'barrel[facing=north]')


def prune():
    # Remove flecks cut loose by the breach or the thinning canopy.
    connected={p for p,b in V.items() if p[1]<=1 and b!=air}
    q=deque(sorted(connected))
    while q:
        x,y,z=q.popleft()
        for p in ((x+1,y,z),(x-1,y,z),(x,y+1,z),(x,y-1,z),(x,y,z+1),(x,y,z-1)):
            if p not in connected and get(*p)!=air:
                connected.add(p)
                q.append(p)
    for p,b in V.items():
        if p not in connected and b!=air:
            assert 'leaves' in b or b==web,(p,b)
            V[p]=air

def link():
    for (x,y,z),b in list(V.items()):
        wall=b.endswith('_wall')
        if not (wall or b==bars or b.endswith('_fence')):continue
        parts=[]
        for f,(dx,dz) in vec.items():
            n=get(x+dx,y,z+dz).split('[')[0]
            yes=(n not in (air,'chain','water',web,'lantern','soul_lantern') and not n.endswith(('_slab','_stairs','carpet','candle','trapdoor')))
            if yes:parts.append(f+'='+('low' if wall else 'true'))
        if parts:put(x,y,z,b+'['+','.join(parts)+']')

def encode(version):
    def i(n):return struct.pack('>i',n)
    def txt(s):return struct.pack('>H',len(s))+s.encode('ascii')
    def string(k,s):return b'\x08'+txt(k)+txt(s)
    def ints(k,seq):return b'\x09'+txt(k)+b'\x03'+i(3)+struct.pack('>iii',*seq)
    def compounds(k,seq):return b'\x09'+txt(k)+b'\x0a'+i(len(seq))+b''.join(seq)
    def state(b):
        name,_,props=b.partition('[')
        a=string('Name',name if ':' in name else 'minecraft:'+name)
        if props:
            a+=b'\x0a'+txt('Properties')+b''.join(string(*p.split('=')) for p in props[:-1].split(','))+b'\0'
        return a+b'\0'
    palette={}
    blocks=[]
    for (x,y,z),b in sorted(V.items(),key=lambda v:v[0][1]):
        assert -12<=x<86 and -10<=y<58 and -12<=z<63,(x,y,z,b)
        record=ints('pos',(x+12,y+10,z+12))+b'\x03'+txt('state')+i(palette.setdefault(b,len(palette)))
        if b.startswith(('barrel[','chest[')):
            container=b.split('[')[0]
            if (x,y,z)==(48,38,24):
                table='purified_undead:chests/white_church/watchkeeper'
            elif (x,y,z)==(12,3,25):
                table='minecraft:chests/stronghold_library'
            else:
                table='purified_undead:chests/white_church/provisions'
            record+=b'\x0a'+txt('nbt')+string('id','minecraft:'+container)+string('LootTable',table)+b'\0'
        blocks.append(record+b'\0')
    data=b'\x0a\0\0\x03'+txt('DataVersion')+i(version)+ints('size',(98,68,75))
    data+=compounds('palette',[state(b) for b in palette])+compounds('blocks',blocks)+compounds('entities',[])+b'\0'
    print(version,len(palette),'states',len(blocks),'positions')
    return gzip.compress(data,compresslevel=6,mtime=0)

if __name__=='__main__':
    hall()
    tower()
    apse(S)
    apse(E)
    altar()
    abbey()
    vaults()
    grounds()
    finish()
    processional_walk()
    tower_quarters()
    # Awakening chamber, courtyard cache, and separate watchkeeper's strongbox.
    put(41,-6,20,'purified_undead:vessel_pedestal[occupied=true]')
    put(12,3,25,'barrel[facing=up]')
    put(48,38,24,'chest[facing=west]')
    prune()
    link()
    walk()
    for root,folder,version in [('.', 'structures',3465),('1.21.1neoforge版本','structure',3955)]:
        if not (Path(root)/"src/main/resources").is_dir():continue
        path=Path(root)/'src/main/resources/data/purified_undead'/folder/'white_church_ruins.nbt'
        path.parent.mkdir(exist_ok=True, parents=True)
        path.write_bytes(encode(version))
