from pathlib import Path
import json
root=Path(__file__).resolve().parents[1]
recipes=root/'src/main/resources/data/arcanatarot/recipe'
for name,ingredients in {
    'black_flame_sigil':['arcanatarot:blank_spirit_mark','minecraft:blaze_powder','minecraft:charcoal'],
    'void_heart':['arcanatarot:blank_spirit_mark','minecraft:ender_pearl','minecraft:amethyst_shard'],
    'bone_oracle':['arcanatarot:blank_spirit_mark','minecraft:bone','minecraft:echo_shard'],
}.items():
    data={'type':'minecraft:crafting_shapeless','category':'misc','ingredients':[{'item':item} for item in ingredients], 'result':{'id':'arcanatarot:'+name,'count':1}}
    (recipes/(name+'.json')).write_text(json.dumps(data,indent=2)+'\n',encoding='utf-8')
