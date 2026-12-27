"""Check all loader models, machine recipes, loot and dial variants."""
import json
from pathlib import Path
import re

root = Path(__file__).resolve().parents[1]
mod = 'machinometry_refined_storage'
assets = root / 'shared/src/main/resources/assets' / mod
dials = re.findall(r'^    ([A-Z_]+)\(', next((root/'shared/src/main').rglob('Dial.java')).read_text(), re.M)
names = json.loads((assets / 'lang/en_us.json').read_text())
assert len(dials) == 17
for key in dials:
    name = key.lower()
    assert f'block.{mod}.{name}' in names
    states = json.loads((assets / 'blockstates' / (name+'.json')).read_text())['variants']
    assert len(states)==12
    for face in ('north','east','south','west','up','down'):
        for power in ('false','true'):
            model = states[f'facing={face},powered={power}']['model'].split(':')[1]
            body = json.loads((assets / 'models' / (model+'.json')).read_text())
            if 'elements' not in body:
                body = json.loads((assets / 'models/block' / (name+'.json')).read_text())
            assert len(body['elements']) >= 7
            assert (assets / 'textures/block' / 'workshop/cyan_dial.png').is_file()
    for modern, data in [(False, root/'platforms/forge-1.20.1/src/main/resources/data'),
                         (True, root/'shared/modern/resources/data')]:
        recipe = json.loads((data/mod/('recipe' if modern else 'recipes')/(name+'.json')).read_text())
        loot = json.loads((data/mod/('loot_table' if modern else 'loot_tables')/'blocks'/(name+'.json')).read_text())
        assert recipe['result']['id' if modern else 'item'] == loot['pools'][0]['entries'][0]['name'] == mod+':'+name
print('All seventeen dials, 204 variants, recipes and drops verified.')
