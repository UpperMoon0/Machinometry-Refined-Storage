"""Generate recipes and language data. Use the foundation workshop for models."""
import json
from pathlib import Path
from mode_recipes import apply_cycles

root = Path(__file__).resolve().parents[1]
mod = 'machinometry_refined_storage'
assets = root / 'shared/src/main/resources/assets' / mod
names = ['node_activity','device_counter','energy_reserve','item_stock','fluid_stock','crafting_monitor','pattern_index','disk_occupancy','saturation_alarm','crafting_progress','energy_demand','item_disk_capacity','fluid_disk_capacity','item_insertion','item_extraction','fluid_insertion','fluid_extraction']
parts = ['redstone_torch','comparator','redstone_block','chest','bucket','crafting_table','book','hopper','redstone_lamp','clock','repeater','barrel','cauldron','dropper','dispenser','glass_bottle','piston']
local_parts = {
    'crafting_backlog': 'bookshelf',
    'crafting_errors': 'tripwire_hook',
    'selected_item_stock': 'item_frame',
    'wireless_range': 'ender_pearl',
    'crafter_slots': 'paper',
    'external_item_storage': 'chest_minecart',
}
names.extend(local_parts)
parts.extend(local_parts.values())
labels = {}
titles = {
    'node_activity': 'Node Activity Indicator',
    'energy_reserve': 'Network Energy Gauge',
    'item_stock': 'Network Item Stock Gauge',
    'fluid_stock': 'Network Fluid Stock Gauge',
    'crafting_monitor': 'Crafting Job Counter',
    'pattern_index': 'Pattern Counter',
    'disk_occupancy': 'Disk Occupancy Gauge',
    'saturation_alarm': 'Full Disk Indicator',
    'crafting_progress': 'Crafting Progress Gauge',
    'energy_demand': 'Network Energy Demand Meter',
    'item_disk_capacity': 'Item Disk Capacity Gauge',
    'fluid_disk_capacity': 'Fluid Disk Capacity Gauge',
    'item_insertion': 'Network Item Insertion Meter',
    'item_extraction': 'Network Item Extraction Meter',
    'fluid_insertion': 'Network Fluid Insertion Meter',
    'fluid_extraction': 'Network Fluid Extraction Meter',
    'crafting_backlog': 'Crafting Backlog Gauge',
    'crafting_errors': 'Crafting Error Counter',
    'selected_item_stock': 'Selected Item Stock Gauge',
    'wireless_range': 'Wireless Range Gauge',
    'crafter_slots': 'Crafter Slot Gauge',
    'external_item_storage': 'External Item Storage Gauge',
    'device_counter': 'Device Counter',
}


def write(path, value):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(value, indent=2)+'\n')


forecasts = {
    'item_disk_exhaustion': ('barrel', 'compass', 'Estimated Time to Full Item Disks'),
    'item_disk_depletion': ('barrel', 'clock', 'Estimated Time to Empty Item Disks'),
    'fluid_disk_exhaustion': ('cauldron', 'compass', 'Estimated Time to Full Fluid Disks'),
    'fluid_disk_depletion': ('cauldron', 'clock', 'Estimated Time to Empty Fluid Disks'),
}
names.extend(forecasts)
parts.extend(spec[0] for spec in forecasts.values())
for i, name in enumerate(names):
    labels['block.'+mod+'.'+name] = titles[name] if name in titles else forecasts[name][2]
    write(assets/('models/item/'+name+'.json'),dict(parent=mod+':block/'+name))
    for target in ['forge-1.20.1','neoforge-1.21.1']:
        modern=target.startswith('neo')
        result={'id' if modern else 'item':mod+':'+name}
        keys={c:{'item':material} for c,material in zip('IGPS',['minecraft:iron_ingot','minecraft:glass_pane','refinedstorage:improved_processor','minecraft:'+parts[i]])}
        loot = dict(type='minecraft:block',pools=[dict(rolls=1,entries=[dict(type='minecraft:item',name=mod+':'+name)],conditions=[dict(condition='minecraft:survives_explosion')])])
        write((root/'shared/modern/resources/data' if modern else root/'platforms'/target/'src/main/resources/data')/mod/('loot_table' if modern else 'loot_tables')/'blocks'/(name+'.json'),loot)
        recipe=dict(type='minecraft:crafting_shaped',pattern=['IGI','PSP',' I '],key=keys,result=result)
        if name in forecasts:
            _, timer, _ = forecasts[name]
            recipe['pattern'][2] = ' T '
            keys['T'] = {'item': 'minecraft:' + timer}
        write((root/'shared/modern/resources/data' if modern else root/'platforms'/target/'src/main/resources/data')/mod/('recipe' if modern else 'recipes')/(name+'.json'), recipe)
for name, (mount, reading) in json.loads((root/'tools/lessons.json').read_text()).items():
    key = f'machinometry.ponder.{mod}_{name}'
    labels[key+'.header'] = labels[f'block.{mod}.{name}']
    labels[key+'.text_1'] = mount
    labels[key+'.text_2'] = reading
help_text = json.loads((root/'tools/tooltips.json').read_text())
assert set(help_text) == set(names)
for name, (mount, scope) in help_text.items():
    labels[f'tooltip.{mod}.{name}.mount'] = mount
    labels[f'tooltip.{mod}.{name}.scope'] = scope
write(assets/'lang/en_us.json',labels)

legacy = root/'platforms/forge-1.12.2/src/main/resources/assets'/mod
language = legacy/'lang/en_us.lang'
for name, part in local_parts.items():
    recipe = json.loads((legacy/'recipes/item_stock.json').read_text())
    recipe['key']['S']['item'] = 'minecraft:'+part
    recipe['result']['item'] = mod+':'+name
    write(legacy/'recipes'/(name+'.json'),recipe)
    state = (legacy/'blockstates/item_stock.json').read_text().replace(':item_stock', ':'+name)
    (legacy/'blockstates'/(name+'.json')).write_text(state)
lines = [f"tile.{mod}.{name}.name=" + labels[f"block.{mod}.{name}"] for name in names]
lines.extend(f'{key}={value}' for key, value in labels.items() if key.startswith('tooltip.'))
language.write_text('\n'.join(lines)+'\n')

# Keep GuideME navigation and chapter headings aligned with the item names.
for index in (root/'platforms').glob('*/src/main/resources/assets/*/guides/machinometry/workshop/index.md'):
    intro = index.read_text().split('- [', 1)[0]
    entries = []
    for key in sorted(names):
        title = labels[f'block.{mod}.{key}']
        entries.append(f'- [{title}]({key}.md)\n')
        chapter = index.with_name(key + '.md')
        lines = chapter.read_text().splitlines()
        for i, line in enumerate(lines):
            if line.startswith('  title:'):
                lines[i] = f'  title: "{title}"'
            elif line.startswith('# '):
                lines[i] = '# ' + title
        chapter.write_text('\n'.join(lines) + '\n')
    index.write_text(intro + ''.join(entries))

apply_cycles(write=True)
