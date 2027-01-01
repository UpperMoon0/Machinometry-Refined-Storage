"""Check all loader models, machine recipes, loot and dial variants."""
import json
from pathlib import Path
from mode_recipes import apply_cycles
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
        grid = recipe.get('ingredients') or [[recipe['key'].get(c) for c in row[::direction]] for row in recipe['pattern']]
        signature = json.dumps(grid, sort_keys=True)
        assert recipes.setdefault(signature, name) == name, (recipes[signature],name)
print('Forge 1.12.2 has the same 27 instruments, 162 placement variants and distinct recipes.')

# Match the workshop review from front and side. The idle body must be
# distinguishable even with the dial, alarm colour and registry label hidden.
silhouettes = {}
fronts = {}
for path in sorted((assets/'blockstates').glob('*.json')):
    elements = json.loads((assets/'models/block'/path.name).read_text())['elements']
    views = tuple(frozenset((x, y) for box in elements
                            for x in range(box['from'][a], box['to'][a])
                            for y in range(box['from'][b], box['to'][b]))
                  for a, b in [(0, 1), (2, 1), (0, 2)])
    assert views not in silhouettes, (path.stem, silhouettes.get(views))
    silhouettes[views] = path.stem
    fronts[path.stem] = views[0]

# A player looking down a row of meters sees the face, not the rear hardware.
assert len(fronts['fluid_insertion'] ^ fronts['fluid_extraction']) >= 12, 'Same fluid meter profile'

for key in dials:
    name = key.lower()
    title = names[f'block.{mod}.{name}']
    assert f'tile.{mod}.{name}.name={title}' in legacy_names
    for field in ('mount', 'scope'):
        tip = f'tooltip.{mod}.{name}.{field}'
        assert names[tip].strip() and f'{tip}={names[tip]}' in legacy_names, tip
    assert names[f'machinometry.ponder.{mod}_{name}.header'] == title
    for index in (root/'platforms').glob('*/src/main/resources/assets/*/guides/machinometry/workshop/index.md'):
        assert f'[{title}]({name}.md)' in index.read_text()
        chapter = index.with_name(name + '.md').read_text()
        assert f'  title: "{title}"' in chapter and f'\n# {title}\n' in chapter

apply_cycles()
