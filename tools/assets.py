"""Exact Minecraft model, resource data and localised UI generation."""
import json
from pathlib import Path
from PIL import Image, ImageDraw
ROOT=Path(__file__).resolve().parents[1]
RES=ROOT/'src/main/resources';A=RES/'assets/arcanatarot';D=RES/'data'
def write(path,obj):
 path.parent.mkdir(parents=True,exist_ok=True);path.write_text(json.dumps(obj,ensure_ascii=False,indent=2)+'\n')
cloth=ROOT/'art-source/table-cloth-generated.png'
if cloth.exists():
 im=Image.open(cloth).convert('RGB').resize((256,256),Image.Resampling.LANCZOS)
 im.save(A/'textures/block/table_cloth.png')
# Deterministic block geometry. Existing vanilla textures supply wood, bone and wax.
faces=['north','south','east','west','up','down']
def cube(a,b,texture,uv=None):return {'from':a,'to':b,'faces':{face:{'texture':'#'+texture,'uv':uv or [0,0,16,16]} for face in faces}}
elements=[]
elements.append(cube([0,8,0],[16,10.5,16],'wood'))
elements.append(cube([-.15,10.5,-.15],[16.15,10.8,16.15],'cloth'))
for x in [1.5,12.5]:
 for z in [1.5,12.5]:
  elements.append(cube([x,0,z],[x+2,8,z+2],'wood'))
  elements.append(cube([x-.2,1,z-.2],[x+2.2,1.6,z+2.2],'gold',[1,1,14,14]))
# Long skirt of the embroidered cloth on the front edge.
elements.append(cube([0,8,-.2],[16,10.8,0],'cloth',[0,12,16,16]))
# Three physical cards resting in their embroidered spaces.
for i,x in enumerate([3.3,7.0,10.7]):
 card=cube([x,10.81,2.2],[x+2.3,10.85,6.3],'back');elements.append(card)
# Skull uses Minecraft's skeleton skin UVs without redistributing a vanilla asset.
skull=cube([5.4,11,9.6],[10.6,16.2,14.8],'skull')
for f,uv in {'north':[2,4,4,8],'east':[4,4,6,8],'south':[6,4,8,8],'west':[0,4,2,8],'up':[2,0,4,4],'down':[4,0,6,4]}.items():skull['faces'][f]['uv']=uv
elements.append(skull)
# Two different heights, candle dishes, wax columns and wicks; particles provide animated flames.
for x,z,height in [(1.5,11.0,4.8),(12.5,10.0,5.4)]:
 elements.append(cube([x-.6,10.8,z-.6],[x+2.1,11.2,z+2.1],'gold',[2,2,14,14]))
 c=cube([x,11.2,z],[x+1.5,11.2+height,z+1.5],'candle',[0,8,2,14]);c['faces']['up']['uv']=[0,6,2,8];elements.append(c)
 elements.append(cube([x+.6,11.2+height,z+.6],[x+.9,11.7+height,z+.9],'wood',[0,0,1,1]))
model={'parent':'minecraft:block/block','ambientocclusion':True,'textures':{'particle':'minecraft:block/dark_oak_planks','wood':'minecraft:block/dark_oak_planks','cloth':'arcanatarot:block/table_cloth','gold':'minecraft:block/gold_block','skull':'minecraft:entity/skeleton/skeleton','candle':'minecraft:block/white_candle_lit','back':'arcanatarot:cards/back'},'elements':elements,
 'display':{'gui':{'rotation':[30,225,0],'translation':[0,-1,0],'scale':[.7,.7,.7]},'ground':{'translation':[0,3,0],'scale':[.3,.3,.3]},'fixed':{'rotation':[0,0,0],'translation':[0,0,0],'scale':[.65,.65,.65]}}}
write(A/'models/block/tarot_table.json',model)
write(RES/'assets/minecraft/atlases/blocks.json',{'sources':[{'type':'minecraft:single','resource':'arcanatarot:cards/back'},{'type':'minecraft:single','resource':'minecraft:entity/skeleton/skeleton'}]})
write(A/'models/item/tarot_table.json',{'parent':'arcanatarot:block/tarot_table'})
write(A/'blockstates/tarot_table.json',{'variants':{'facing='+f:{'model':'arcanatarot:block/tarot_table','y':r} for f,r in [('north',0),('east',90),('south',180),('west',270)]}})
# Original back is a reusable crop of the AI-generated cloth, preserving its palette.
if cloth.exists():
 im=Image.open(cloth).convert('RGBA').resize((112,192),Image.Resampling.LANCZOS)
 ImageDraw.Draw(im).rectangle((2,2,109,189),outline='#ddc18b',width=3)
 (A/'textures/cards').mkdir(exist_ok=True);im.save(A/'textures/cards/back.png')
 # A closed physical deck with gilt page edges.
 icon=Image.new('RGBA',(64,64));draw=ImageDraw.Draw(icon)
 draw.rounded_rectangle((13,6,52,59),radius=4,fill='#dbc7a0',outline='#6e4c2d',width=2)
 for y in [51,54,57]:draw.line((16,y,49,y),fill='#8c714e')
 icon.alpha_composite(im.resize((34,47),Image.Resampling.LANCZOS),(15,6));icon.save(A/'textures/item/tarot_deck.png')
 pack=Image.new('RGBA',(64,64));draw=ImageDraw.Draw(pack)
 draw.rounded_rectangle((12,4,52,60),radius=3,fill='#7e577e',outline='#dec28e',width=2)
 pack.alpha_composite(im.resize((34,46),Image.Resampling.LANCZOS),(15,8));draw=ImageDraw.Draw(pack)
 draw.rectangle((12,27,52,34),fill='#c9a15d');draw.ellipse((27,24,39,37),fill='#9e3c56',outline='#edbf85',width=2)
 pack.save(A/'textures/item/sealed_arcana.png')
write(A/'models/item/sealed_arcana.json',{'parent':'minecraft:item/generated','textures':{'layer0':'arcanatarot:item/sealed_arcana'}})
# Collection replaces the old individually craftable-card prototype.
for f in (D/'arcanatarot/recipe').glob('*.json'):f.unlink()
write(D/'arcanatarot/recipe/tarot_deck.json',{'type':'minecraft:crafting_shaped','category':'misc','pattern':['PAP','PLP',' P '],'key':{'P':{'item':'minecraft:paper'},'A':{'item':'minecraft:amethyst_shard'},'L':{'item':'minecraft:leather'}},'result':{'id':'arcanatarot:tarot_deck','count':1}})
write(D/'arcanatarot/recipe/tarot_table.json',{'type':'minecraft:crafting_shaped','category':'decorations','pattern':['CBC','PAP','PGP'],'key':{'C':{'item':'minecraft:white_candle'},'B':{'item':'minecraft:bone_block'},'P':{'tag':'minecraft:planks'},'A':{'item':'minecraft:amethyst_shard'},'G':{'item':'minecraft:gold_ingot'}},'result':{'id':'arcanatarot:tarot_table','count':1}})
write(D/'arcanatarot/recipe/recycle_cards.json',{'type':'minecraft:crafting_shapeless','category':'misc','ingredients':[{'tag':'arcanatarot:tarot_cards'}]*3+[{'item':'minecraft:amethyst_shard'}],'result':{'id':'arcanatarot:sealed_arcana','count':1}})
cards=json.loads((A/'cards.json').read_text())
write(D/'arcanatarot/tags/item/tarot_cards.json',{'replace':False,'values':['arcanatarot:'+c['id'] for c in cards]})
write(D/'minecraft/tags/block/mineable/axe.json',{'replace':False,'values':['arcanatarot:tarot_table']})
write(D/'arcanatarot/loot_table/blocks/tarot_table.json',{'type':'minecraft:block','pools':[{'rolls':1,'entries':[{'type':'minecraft:item','name':'arcanatarot:tarot_table'}],'conditions':[{'condition':'minecraft:survives_explosion'}]}]})
chests=['simple_dungeon','abandoned_mineshaft','desert_pyramid','jungle_temple','stronghold_corridor','stronghold_crossing','stronghold_library','buried_treasure','shipwreck_treasure','pillager_outpost','woodland_mansion','ancient_city','nether_bridge','bastion_treasure','bastion_other','end_city_treasure','ruined_portal']
write(D/'neoforge/loot_modifiers/global_loot_modifiers.json',{'replace':False,'entries':['arcanatarot:card_discovery']})
write(D/'arcanatarot/loot_modifiers/card_discovery.json',{'type':'arcanatarot:card_discovery','conditions':[{'condition':'minecraft:any_of','terms':[{'condition':'neoforge:loot_table_id','loot_table_id':'minecraft:chests/'+c} for c in chests]},{'condition':'minecraft:random_chance','chance':.60}]})
for dim,names in {'overworld':['mineshaft','mineshaft_mesa','stronghold','ancient_city','desert_pyramid','jungle_pyramid','trail_ruins','mansion','pillager_outpost','trial_chambers'],'nether':['fortress','bastion_remnant'],'end':['end_city']}.items():
 write(D/f'arcanatarot/tags/worldgen/structure/divinable_{dim}.json',{'replace':False,'values':[{'id':'minecraft:'+v,'required':False} for v in names]})
write(D/'arcanatarot/tags/worldgen/structure/divinable.json',{'replace':False,'values':['#arcanatarot:divinable_overworld','#arcanatarot:divinable_nether','#arcanatarot:divinable_end']})
# Repair prototype metadata.
toml=RES/'META-INF/neoforge.mods.toml'
s=toml.read_text().replace('version="0.1.0"','version="1.0.0"').replace('versionRange="[21.1,)"','versionRange="[21.1.262,)"')
if 'modId="jei"' not in s:s+='''
[[dependencies.arcanatarot]]
modId="jei"
type="optional"
versionRange="[19.64,)"
ordering="AFTER"
side="CLIENT"
'''
toml.write_text(s)
write(RES/'pack.mcmeta',{'pack':{'pack_format':34,'description':'Arcana Tarot resources for Minecraft 1.21.1'}})
print(f'Table model: {len(elements)} elements; 3 crafting recipes; 17 vanilla chest loot additions.')
