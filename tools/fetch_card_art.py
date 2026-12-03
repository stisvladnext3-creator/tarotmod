"""Import the 78 public-domain Pam-A scans from Wikimedia Commons.
Original artwork: Pamela Colman Smith (1909/1910), not modern recolourings.
"""
import concurrent.futures
import io
import json
import time
import urllib.parse
import urllib.request
from pathlib import Path
from PIL import Image, ImageDraw

ROOT=Path(__file__).resolve().parents[1]
ASSETS=ROOT/'src/main/resources/assets/arcanatarot'
CACHE=ROOT/'art-source'
CACHE.mkdir(exist_ok=True)
HEADERS={'User-Agent':'ArcanaTarot/1.0 (public-domain Minecraft educational art import)'}
def get(url):
 for attempt in range(4):
  try:
   with urllib.request.urlopen(urllib.request.Request(url,headers=HEADERS),timeout=40) as response:return response.read()
  except Exception:
   if attempt==3:raise
   time.sleep(1+attempt)

params=dict(action='query',format='json',generator='categorymembers',gcmtitle='Category:Rider-Waite-Smith tarot deck (TaionWC)',gcmtype='file',gcmlimit='50',prop='imageinfo',iiprop='url|extmetadata',iiurlwidth='256')
pages=[]
while True:
 data=json.loads(get('https://commons.wikimedia.org/w/api.php?'+urllib.parse.urlencode(params)))
 pages.extend(data.get('query',{}).get('pages',{}).values())
 if 'continue' not in data:break
 params.update(data['continue'])
assert len(pages)==78,len(pages)
cards=json.loads((ASSETS/'cards.json').read_text())
major=[c for c in cards if c['major']]
by_title={}
for i,c in enumerate(major):
 name=c['id'].replace('_',' ').title().replace(' Of ',' of ')
 by_title[f'File:RWS Tarot {i:02d} {name}.jpg']=c['id']
by_title['File:RWS Tarot 20 Judgement.jpg']='judgement'
ranks=['ace','two','three','four','five','six','seven','eight','nine','ten','page','knight','queen','king']
for prefix,suit in [('Wands','wands'),('Cups','cups'),('Swords','swords'),('Pents','pentacles')]:
 for i,rank in enumerate(ranks,1):by_title[f'File:{prefix}{i:02d}.jpg']=rank+'_of_'+suit

def process(page):
 title=page['title'];id=by_title[title];info=page['imageinfo'][0]
 license=info.get('extmetadata',{}).get('LicenseShortName',{}).get('value','')
 if 'public domain' not in license.lower():raise RuntimeError(f'Unexpected licence for {title}: {license}')
 raw=CACHE/f'{id}.jpg'
 if not raw.exists():raw.write_bytes(get(info.get('thumburl',info['url'])))
 src=Image.open(raw).convert('RGB')
 # Preserve the whole historic illustration and its original title.
 art=src.resize((68,116),Image.Resampling.LANCZOS)
 icon=Image.new('RGBA',(128,128),(0,0,0,0));d=ImageDraw.Draw(icon)
 d.rounded_rectangle((27,3,100,124),radius=3,fill='#352139',outline='#D9B66F',width=2)
 icon.paste(art,(30,6));icon.save(ASSETS/f'textures/item/{id}.png')
 gui=src.resize((112,192),Image.Resampling.LANCZOS)
 (ASSETS/'textures/cards').mkdir(exist_ok=True)
 gui.save(ASSETS/f'textures/cards/{id}.png')
 return dict(id=id,title=title,author='Pamela Colman Smith (1878–1951)',date='1909/1910',license=license,source=info['descriptionurl'],original_url=info['url'])
with concurrent.futures.ThreadPoolExecutor(max_workers=4) as pool:
 credits=list(pool.map(process,pages))
credits.sort(key=lambda x:next(i for i,c in enumerate(cards) if c['id']==x['id']))
(ROOT/'ART_CREDITS.json').write_text(json.dumps(credits,ensure_ascii=False,indent=2)+'\n')
print('Imported 78 verified public-domain illustrations with source credits.')
