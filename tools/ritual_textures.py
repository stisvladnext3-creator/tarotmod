"""Rebuild the three generated ritual albedos; native geometry is in resources/models."""
from pathlib import Path
from PIL import Image
root=Path(__file__).resolve().parents[1]
src=root/'art-source/rituals';dest=root/'src/main/resources/assets/arcanatarot/textures/block'
dest.mkdir(parents=True,exist_ok=True)
floor=Image.open(src/'ritual-floor-generated.png').convert('RGB').resize((96,96),Image.Resampling.BOX)
for i in range(9):floor.crop((i%3*32,i//3*32,i%3*32+32,i//3*32+32)).save(dest/f'ritual_tile_{i}.png')
for name,file,size in [('chant-cloth','chant_cloth',64),('salt-ore','rock_salt_ore',32)]:Image.open(src/(name+'-generated.png')).convert('RGB').resize((size,size),Image.Resampling.BOX).save(dest/(file+'.png'))
