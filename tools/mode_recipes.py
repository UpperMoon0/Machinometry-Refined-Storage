"""Regenerate and verify the one-item conversions for each supported recipe tree."""
import json
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
MOD = 'machinometry_refined_storage'
FAMILIES = [
    ['item_disk_exhaustion', 'item_disk_depletion'],
    ['fluid_disk_exhaustion', 'fluid_disk_depletion'],
    ['item_insertion', 'item_extraction', 'fluid_insertion', 'fluid_extraction'],
]
TREES = [
    'platforms/forge-1.12.2/src/main/resources/assets/machinometry_refined_storage/recipes',
    'platforms/forge-1.20.1/src/main/resources/data/machinometry_refined_storage/recipes',
    'shared/modern/resources/data/machinometry_refined_storage/recipe',
]


def apply_cycles(write=False):
    for path in TREES:
        folder = ROOT / path
        field = 'id' if folder.name == 'recipe' else 'item'
        expected = {}
        for family in FAMILIES:
            modes = [name if ':' in name else MOD + ':' + name for name in family
                     if ':' in name or (folder / (name + '.json')).exists()]
            if len(modes) < 2:
                continue
            for i, target in enumerate(modes):
                name = ('' if i else 'cycle_') + target.split(':')[1]
                expected[name] = {
                    'type': 'minecraft:crafting_shapeless',
                    'ingredients': [{'item': modes[i - 1]}],
                    'result': {field: target}
                }
        for name, recipe in expected.items():
            file = folder / (name + '.json')
            if write:
                file.write_text(json.dumps(recipe, indent=2) + '\n', encoding='utf8')
            assert json.loads(file.read_text()) == recipe, file
        assert {p.stem for p in folder.glob('cycle_*.json')} == {
            name for name in expected if name.startswith('cycle_')
        }, folder
        for file in folder.parent.glob('advancement*/recipes/*.json'):
            data = json.loads(file.read_text())
            rewards = data.get('rewards', {}).get('recipes', [])
            for name, recipe in expected.items():
                if name.startswith('cycle_') and recipe['ingredients'][0]['item'] in rewards:
                    key = MOD + ':' + name
                    if write and key not in rewards:
                        rewards.append(key)
                        file.write_text(json.dumps(data, indent=2) + '\n', encoding='utf8')
                    assert key in rewards, file
