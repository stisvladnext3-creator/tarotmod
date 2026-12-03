"""Keep sprite and cuboid items inside the first-person view, in either hand.

Run after the other asset generators. Inventory/third-person geometry and icons
are preserved. Native ritual meshes already have their own matching transforms.
"""
from pathlib import Path
import json

root = Path(__file__).resolve().parents[1] / 'src/main/resources/assets/arcanatarot/models/item'
for path in sorted(root.glob('*.json')):
    model = json.loads(path.read_text())
    if model.get('loader') or model.get('parent', '').startswith('arcanatarot:item/'):
        continue
    display = model.setdefault('display', {})
    for side, angle in [('right', -12), ('left', 12)]:
        display['firstperson_' + side + 'hand'] = {
            'rotation': [0, 0, angle], 'translation': [-3, 4.5, -4],
            'scale': [.54, .54, .54]
        }
    path.write_text(json.dumps(model, ensure_ascii=False, indent=2) + '\n')
print('Updated first-person framing without replacing inventory models.')
