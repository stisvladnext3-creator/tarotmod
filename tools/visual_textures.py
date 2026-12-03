"""Mechanical preparation of the original generated 1.4.0/1.4.1 art for Minecraft.

Original art and generation prompts are retained in art-source. This script only
resizes, crops and pads existing art; it does not draw substitute artwork.
"""
from pathlib import Path
from PIL import Image

ROOT=Path(__file__).resolve().parents[1]
SRC=ROOT/'art-source/visual-1.4.0'
TEXTURES=ROOT/'src/main/resources/assets/arcanatarot/textures'
MATERIALS=TEXTURES/'block/ritual_materials'
MATERIALS.mkdir(parents=True,exist_ok=True)
NAMES=['steel','brass','glass','blood','burlap','soil','black_salt','white_salt','black_wax','walnut','basalt','pottery','pig_skin','parchment','red_wax','hemp']

def main():
    aliases={'syringe_empty':'blood_syringe','syringe_blood':'filled_blood_syringe'}
    for name in ['syringe_empty','syringe_blood','rock_salt','salt_mixture','calcined_salt','thursday_salt','enchanted_earth','earth_chant_scroll','salt_chant_scroll','pig_carcass']:
        im=Image.open(SRC/(name+'.png')).convert('RGBA')
        # Ignore almost invisible outer glow when centering the actual object.
        bounds=im.getchannel('A').point(lambda p:255 if p>48 else 0).getbbox()
        im=im.crop(bounds);im.thumbnail((224,224),Image.Resampling.LANCZOS)
        icon=Image.new('RGBA',(256,256));icon.alpha_composite(im,((256-im.width)//2,(256-im.height)//2))
        icon.save(TEXTURES/'item'/(aliases.get(name,name)+'_icon.png'))
    atlas=Image.open(SRC/'material_atlas.png').convert('RGB');w,h=atlas.size
    for i,name in enumerate(NAMES):
        box=(int((i%4+.02)*w/4),int((i//4+.02)*h/4),int((i%4+.98)*w/4),int((i//4+.98)*h/4))
        atlas.crop(box).resize((64,64),Image.Resampling.BOX).save(MATERIALS/(name+'.png'))
    for name in ('earth_parchment','salt_parchment'):
        Image.open(SRC/(name+'.png')).convert('RGB').resize((256,256),Image.Resampling.BOX).save(MATERIALS/(name+'.png'))
    Image.open(SRC/'rock_salt_ore.png').convert('RGB').resize((64,64),Image.Resampling.BOX).save(TEXTURES/'block/rock_salt_ore.png')
    newer=ROOT/'art-source/visual-1.4.1'
    for name,output in [('ritual_knife','ritual_knife'),('blank_spirit_mark','blank_spirit_mark'),('pig_carcass_cubic','pig_carcass_icon')]:
        im=Image.open(newer/(name+'.png')).convert('RGBA')
        im=im.crop(im.getchannel('A').point(lambda p:255 if p>48 else 0).getbbox())
        if name=='ritual_knife':im=im.transpose(Image.Transpose.ROTATE_180)
        im.thumbnail((224,224),Image.Resampling.LANCZOS)
        icon=Image.new('RGBA',(256,256));icon.alpha_composite(im,((256-im.width)//2,(256-im.height)//2))
        icon.save(TEXTURES/'item'/(output+'.png'))

if __name__=='__main__':main()
