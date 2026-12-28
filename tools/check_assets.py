"""Check all loader models, machine recipes, loot and dial variants."""
import json
from pathlib import Path
import re

root = Path(__file__).resolve().parents[1]
mod = 'machinometry_refined_storage'
assets = root / 'shared/src/main/resources/assets' / mod
dials = re.findall(r'^    ([A-Z_]+)\(', next((root/'shared/src/main').rglob('Dial.java')).read_text(), re.M)
names = json.loads((assets / 'lang/en_us.json').read_text())
assert len(dials) == 27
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
print('All twenty-seven dials, 324 variants, recipes and drops verified.')

legacy = root/'platforms/forge-1.12.2/src/main'
resources = legacy/'resources/assets'/mod
legacy_names = (resources/'lang/en_us.lang').read_text().splitlines()
legacy_keys = re.findall(r'^    ([A-Z_]+)\(', next(legacy.rglob('Dial.java')).read_text(), re.M)
assert sorted(legacy_keys) == sorted(dials)
recipes = {}
for key in dials:
    name = key.lower()
    assert any(line.startswith(f'tile.{mod}.{name}.name=') for line in legacy_names)
    states = json.loads((resources/'blockstates'/(name+'.json')).read_text())['variants']
    assert len(states) == 6 and all(s['model'] == mod+':'+name for s in states.values())
    recipe = json.loads((resources/'recipes'/(name+'.json')).read_text())
    assert recipe['result']['item'] == mod+':'+name
    # Forge accepts both left- and right-handed versions of a shaped recipe.
    for direction in (1,-1):
        grid = [[recipe['key'].get(c) for c in row[::direction]] for row in recipe['pattern']]
        signature = json.dumps(grid, sort_keys=True)
        assert recipes.setdefault(signature, name) == name, (recipes[signature],name)
print('Forge 1.12.2 has the same 27 instruments, 162 placement variants and distinct recipes.')
