"""Generate the 1.5 ritual props from original pixel art and box geometry."""
from pathlib import Path
import json, random
from PIL import Image, ImageDraw
from native_visuals import Mesh, item_model, MATERIALS, MESHES

ROOT=Path(__file__).resolve().parents[1]
ASSETS=ROOT/'src/main/resources/assets/arcanatarot'
TEX=ASSETS/'textures'

def pixel_texture(name, base, patches, seed):
    rng=random.Random(seed)
    im=Image.new('RGB',(32,32),base); d=ImageDraw.Draw(im)
    for _ in range(90):
        x,y=rng.randrange(32),rng.randrange(32)
        delta=rng.randint(-10,10)
        col=tuple(max(0,min(255,c+delta)) for c in base)
        d.rectangle((x,y,x+rng.randrange(1,4),y+rng.randrange(1,4)),fill=col)
    for rect,col in patches:d.rectangle(rect,fill=col)
    im.save(TEX/'block/ritual_materials'/(name+'.png'))
    MATERIALS[name]=(name,(1,1,1,1))

def animal(name,skin,face,hoof,horns=False):
    m=Mesh()
    m.box((4,4.2,5.3),(12,11.8,11),skin)
    m.box((4.8,0.8,4.2),(11.2,4.6,10),skin)
    m.box((5.5,1.3,3.8),(10.5,3.3,4.4),face)
    for x in (4.4,9.6):
        m.box((x,10.7,6.1),(x+2,14.4,8.4),skin)
        m.box((x,13.8,6.1),(x+2,14.5,8.4),hoof)
        m.box((x,2.1,10),(x+2,5,11.8),skin)
        m.box((x,2.0,10.4),(x+2,2.8,11.9),hoof)
    for x in (4.7,10.1):m.box((x,2.6,3.75),(x+1.1,3.15,3.9),'black_wax')
    if horns:
        for x in (3.4,11.6):m.box((x,3.4,4.6),(x+1,4.4,6.4),'bone_color')
    else:
        for x in (3.5,11.5):m.box((x,2.8,5.2),(x+1,3.5,7.3),skin)
    m.box((7.75,14.1,7.3),(8.25,15.9,7.9),'steel')
    item_model(name,m)

def icon_animal(name,body,face,hoof,spots=False,horns=False):
    im=Image.new('RGBA',(64,64));d=ImageDraw.Draw(im)
    d.rectangle((24,4,27,17),fill=hoof);d.rectangle((37,4,40,17),fill=hoof)
    d.rectangle((19,15,45,43),fill=body);d.rectangle((22,40,42,58),fill=body)
    d.rectangle((25,51,39,58),fill=face)
    d.rectangle((23,46,26,48),fill=hoof);d.rectangle((38,46,41,48),fill=hoof)
    if spots:
        for r in [(21,19,29,25),(35,28,44,35),(22,34,27,41)]:d.rectangle(r,fill=(56,48,42,255))
    if horns:d.rectangle((17,41,21,46),fill=(215,201,170));d.rectangle((43,41,47,46),fill=(215,201,170))
    im.resize((256,256),Image.Resampling.NEAREST).save(TEX/'item'/(name+'_icon.png'))

def sigil(name,base,accent,symbol):
    im=Image.new('RGBA',(64,64));d=ImageDraw.Draw(im)
    d.ellipse((6,6,58,58),fill=base,outline=accent,width=3);d.ellipse((12,12,52,52),outline=accent,width=1)
    d.line(symbol,fill=accent,width=3,joint='curve')
    im.resize((256,256),Image.Resampling.NEAREST).save(TEX/'item'/(name+'.png'))

pixel_texture('cow_hide',(218,209,187),[((2,2,12,10),(65,53,44)),((19,19,30,27),(57,48,43))],11)
pixel_texture('sheep_wool',(218,215,203),[],12)
pixel_texture('animal_face',(181,145,129),[],13)
pixel_texture('bone_color',(221,210,177),[],14)
pixel_texture('hoof_color',(65,56,52),[],15)
with (MESHES/'ritual_materials.mtl').open('a',encoding='utf-8') as f:
    for name in ('cow_hide','sheep_wool','animal_face','bone_color','hoof_color'):
        f.write(f'\nnewmtl {name}\nKa 0 0 0\nKd 1 1 1 1\nmap_Kd arcanatarot:block/ritual_materials/{name}\n')
animal('cow_carcass','cow_hide','animal_face','hoof_color',True)
animal('sheep_carcass','sheep_wool','animal_face','hoof_color')
icon_animal('cow_carcass',(210,203,185),(182,147,133),(54,46,42),True,True)
icon_animal('sheep_carcass',(223,220,210),(182,147,133),(68,60,55))
sigil('black_flame_sigil',(35,19,25,255),(223,73,54,255),[(32,14),(25,28),(30,27),(23,39),(32,49),(41,39),(35,29),(37,35),(32,14)])
sigil('void_heart',(24,17,40,255),(169,101,222,255),[(32,46),(17,31),(18,23),(24,19),(32,25),(40,19),(46,23),(47,31),(32,46)])
sigil('bone_oracle',(68,55,48,255),(229,216,180,255),[(16,32),(25,23),(32,20),(39,23),(48,32),(39,41),(32,44),(25,41),(16,32),(48,32)])
print('1.5 ritual assets generated')
