"""Prepare only the isolated ModDev run profile for the ritual client smoke tests."""
from pathlib import Path
import shutil
root=Path(__file__).resolve().parents[1];run=root/'run';source=run/'world';dest=run/'saves/arcana-tarot-qa'
if not source.is_dir():raise SystemExit('Run ./gradlew runGameTestServer first.')
if not dest.exists():
 dest.parent.mkdir(parents=True,exist_ok=True)
 shutil.copytree(source,dest,ignore=shutil.ignore_patterns('session.lock'))
 print('Created isolated QA world:',dest)
else:print('Keeping existing isolated QA world:',dest)
settings={'lang':'ru_ru','guiScale':'2','renderDistance':'6','simulationDistance':'5','maxFps':'40','fov':'0.125','mipmapLevels':'0','tutorialStep':'none','onboardAccessibility':'false','joinedFirstServer':'true','soundCategory_master':'0.0'}
options=run/'options.txt';values={}
if options.exists():
 for line in options.read_text().splitlines():
  if ':' in line:
   k,v=line.split(':',1);values[k]=v
values.update(settings);options.write_text(''.join(k+':'+v+'\n' for k,v in values.items()))
print('Updated only the ModDev run/options.txt profile.')
