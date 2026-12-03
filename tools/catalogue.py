"""Build the canonical 78-card catalogue and exact English/Russian tooltips."""
import json
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
ASSETS = ROOT / 'src/main/resources/assets/arcanatarot'
ru = json.loads((ASSETS/'lang/ru_ru.json').read_text())
en = json.loads((ASSETS/'lang/en_us.json').read_text())

major = [
 ('fool','FALL',.12,'ALWAYS'),('magician','XP',.08,'ALWAYS'),
 ('high_priestess','OXYGEN',.25,'ALWAYS'),('empress','HEAL',.10,'ALWAYS'),
 ('emperor','ARMOR',1.5,'ALWAYS'),('hierophant','HEALTH',2,'ALWAYS'),
 ('lovers','PROTECTION',.06,'HEALTHY'),('chariot','SPEED',.08,'SPRINTING'),
 ('strength','DAMAGE',.08,'ALWAYS'),('hermit','MINING',.10,'UNDERGROUND'),
 ('wheel_of_fortune','LUCK',.75,'ALWAYS'),('justice','PROTECTION',.05,'ALWAYS'),
 ('hanged_man','SAFE_FALL',1,'ALWAYS'),('death','DAMAGE',.12,'LOW_HEALTH'),
 ('temperance','HEAL',.12,'STILL'),('devil','DAMAGE',.10,'NETHER'),
 ('tower','EXPLOSION_PROTECTION',.12,'ALWAYS'),('star','XP',.10,'NIGHT'),
 ('moon','SNEAK',.08,'NIGHT'),('sun','SPEED',.06,'DAY'),
 ('judgement','PROJECTILE_DAMAGE',.08,'ALWAYS'),('world','MINING',.06,'ALWAYS')]
minor = {
 'wands': [('DAMAGE',.03,'ALWAYS'),('SPEED',.02,'ALWAYS'),('REACH',.2,'SURFACE'),('ARMOR',.6,'SURFACE'),('ATTACK_SPEED',.04,'ALWAYS'),('XP',.04,'HEALTHY'),('KNOCKBACK',.05,'ALWAYS'),('SPEED',.05,'SPRINTING'),('PROTECTION',.04,'LOW_HEALTH'),('MINING',.05,'SURFACE'),('FIRE_TIME',.08,'ALWAYS'),('ATTACK_SPEED',.05,'SPRINTING'),('DAMAGE',.05,'DAY'),('DAMAGE',.06,'HEALTHY')],
 'cups': [('HEAL',.04,'ALWAYS'),('OXYGEN',.10,'ALWAYS'),('SWIM',.08,'ALWAYS'),('PROTECTION',.025,'STILL'),('HEAL',.07,'LOW_HEALTH'),('HEALTH',1,'ALWAYS'),('LUCK',.3,'RAIN'),('SPEED',.04,'WATER'),('HEAL',.05,'HEALTHY'),('ARMOR',.8,'WATER'),('OXYGEN',.15,'SNEAKING'),('SWIM',.12,'SPRINTING'),('HEAL',.08,'NIGHT'),('SUBMERGED_MINING',.04,'ALWAYS')],
 'swords': [('ATTACK_SPEED',.03,'ALWAYS'),('PROTECTION',.03,'SNEAKING'),('DAMAGE',.05,'LOW_HEALTH'),('HEAL',.06,'STILL'),('PROJECTILE_DAMAGE',.04,'ALWAYS'),('FALL',.06,'ALWAYS'),('SNEAK',.04,'ALWAYS'),('ARMOR',.8,'LOW_HEALTH'),('PROTECTION',.04,'NIGHT'),('KNOCKBACK',.06,'LOW_HEALTH'),('PROJECTILE_DAMAGE',.05,'SURFACE'),('SPEED',.04,'HEALTHY'),('ATTACK_SPEED',.05,'NIGHT'),('DAMAGE',.05,'ALWAYS')],
 'pentacles': [('MINING',.04,'ALWAYS'),('XP',.03,'ALWAYS'),('REACH',.15,'UNDERGROUND'),('ARMOR',.7,'ALWAYS'),('PROTECTION',.04,'UNDERGROUND'),('XP',.05,'SURFACE'),('MINING',.05,'SNEAKING'),('MINING',.06,'UNDERGROUND'),('LUCK',.4,'ALWAYS'),('TOUGHNESS',.8,'ALWAYS'),('SUBMERGED_MINING',.03,'ALWAYS'),('KNOCKBACK',.04,'ALWAYS'),('HEALTH',1,'HEALTHY'),('XP',.06,'UNDERGROUND')]
}
ranks = ['ace','two','three','four','five','six','seven','eight','nine','ten','page','knight','queen','king']
stats = {
 'DAMAGE': ('урон ближнего боя','melee damage','%'), 'ATTACK_SPEED':('скорость атаки','attack speed','%'),
 'SPEED':('скорость передвижения','movement speed','%'),'MINING':('скорость добычи','mining speed','%'),
 'ARMOR':('броня','armor',''), 'HEALTH':('максимальное здоровье','maximum health',' HP'),
 'TOUGHNESS':('твёрдость брони','armor toughness',''),'KNOCKBACK':('сопротивление отбрасыванию','knockback resistance','%'),
 'OXYGEN':('бонус кислорода','oxygen bonus',''),'SWIM':('эффективность движения в воде','water movement efficiency','%'),
 'FALL':('урон от падения','fall damage','%'),'SAFE_FALL':('безопасная высота падения','safe fall distance',' block'),
 'REACH':('дальность взаимодействия с блоками','block reach',' block'),'SNEAK':('скорость крадущегося движения','sneaking speed','%'),
 'FIRE_TIME':('длительность горения','burning duration','%'),'LUCK':('удача (только поддерживающая её добыча)','luck (loot that supports luck only)',''),
 'XP':('получаемый опыт','experience gained','%'),'HEAL':('получаемое лечение','healing received','%'),
 'PROTECTION':('получаемый обычный урон','ordinary damage taken','%'),
 'EXPLOSION_PROTECTION':('получаемый урон взрывом','explosion damage taken','%'),
 'PROJECTILE_DAMAGE':('урон снарядов','projectile damage','%'),
 'SUBMERGED_MINING':('множитель добычи под водой','underwater mining multiplier','')}
conditions = {'ALWAYS':('',''),'DAY':('днём','during the day'),'NIGHT':('ночью','at night'),
 'UNDERGROUND':('ниже Y=32','below Y=32'),'LOW_HEALTH':('при здоровье ≤50%','at health ≤50%'),
 'HEALTHY':('при здоровье ≥90%','at health ≥90%'),'WATER':('в воде','in water'),
 'SPRINTING':('во время спринта','while sprinting'),'SNEAKING':('присев','while sneaking'),
 'NETHER':('в Незере','in the Nether'),'RAIN':('под дождём','in rain'),
 'SURFACE':('под открытым небом','under open sky'),'STILL':('стоя на месте','while still')}
cards = []
def add(id, stat, amount, cond, is_major, suit):
 bonuses = [dict(stat=stat,amount=amount,condition=cond)]
 if id == 'world': bonuses.append(dict(stat='SPEED',amount=.03,condition='ALWAYS'))
 cards.append(dict(id=id,major=is_major,suit=suit,bonuses=bonuses))
 for lang,dest,pos in [('ru',ru,0),('en',en,1)]:
  lines=[]
  for bonus in bonuses:
   s,a,c=bonus['stat'],bonus['amount'],bonus['condition']
   v=a*100 if stats[s][2]=='%' else a
   sign='−' if s in ['FALL','FIRE_TIME','PROTECTION','EXPLOSION_PROTECTION'] else '+'
   suffix=stats[s][2]
   if lang=='ru' and suffix==' block': suffix=' блока'
   desc=f'{sign}{v:g}{suffix} {stats[s][pos]}'
   if conditions[c][pos]: desc+=' '+conditions[c][pos]
   lines.append(desc)
  dest['bonus.arcanatarot.'+id]='; '.join(lines)
for row in major:add(*row,True,'major')
for suit,rows in minor.items():
 for rank,row in zip(ranks,rows):add(rank+'_of_'+suit,*row,False,suit)
assert len(cards)==78 and len({c['id'] for c in cards})==78
(ASSETS/'cards.json').write_text(json.dumps(cards,ensure_ascii=False,indent=2)+'\n')
for lang,data in [('ru_ru',ru),('en_us',en)]:
 (ASSETS/f'lang/{lang}.json').write_text(json.dumps(data,ensure_ascii=False,indent=2)+'\n')
print('Catalogue: 78 cards / 22 major arcana; 78 concrete bonus descriptions')
