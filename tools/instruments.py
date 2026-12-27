"""Generate the RS instrument housings, dials and loader recipes. Requires Pillow."""
import json
from pathlib import Path
from math import radians, sin, cos
from PIL import Image, ImageDraw, ImageFont

root = Path(__file__).resolve().parents[1]
mod = 'machinometry_refined_storage'
assets = root / 'shared/src/main/resources/assets' / mod
names = ['node_activity','device_counter','energy_reserve','item_stock','fluid_stock','crafting_monitor','pattern_index','disk_occupancy','saturation_alarm','crafting_progress','energy_demand','item_disk_capacity','fluid_disk_capacity']
units = ['ON','NODES','FE','ITEMS','mB','JOBS','PAT','SLOTS','FULL','%','FE/t','ITEMS','mB']
parts = ['redstone_torch','comparator','redstone_block','chest','bucket','crafting_table','book','hopper','redstone_lamp','clock','repeater','barrel','cauldron']
labels = {}


def write(path, value):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(value, indent=2)+'\n')


def box(a,b,tex):
    return dict(zip(('from','to','faces'), [a,b,{face:{'texture':'#'+tex,'uv':[0,0,16,16]}
                                                   for face in ('down','up','north','south','east','west')}]))


for i, name in enumerate(names):
    labels['block.'+mod+'.'+name] = name.replace('_',' ').title()
    image = Image.new('RGB',(128,128),'#162437')
    pen = ImageDraw.Draw(image)
    pen.ellipse((2,2,125,125),fill='#102031',outline='#4c7186',width=4)
    for k in range(25):
        angle = radians(k*10-120)
        def at(r):
            return (64+sin(angle)*r,64-cos(angle)*r)
        pen.line([at(44 if k%4==0 else 49),at(55)],fill='#ff9956' if k>=21 else '#9cffff',width=3 if k%4==0 else 1)
    fabric_unit={'FE':'E','mB':'droplets','FE/t':'E/t'}.get(units[i])
    if fabric_unit:
        alternate=image.copy()
        ImageDraw.Draw(alternate).text((64,89),fabric_unit,anchor='mm',font=ImageFont.load_default(size=14),fill='#dfffff')
        extra=root/'platforms/fabric-1.21.1/src/main/resources/assets'/mod/'textures/block'/(name+'.png')
        extra.parent.mkdir(parents=True,exist_ok=True)
        alternate.save(extra)
    pen.text((64,89),units[i],anchor='mm',font=ImageFont.load_default(size=15),fill='#dfffff')
    path = assets / ('textures/block/'+name+'.png')
    path.parent.mkdir(parents=True,exist_ok=True)
    image.save(path)
    variants = {}
    for on in [False,True]:
        model = mod+':block/'+name+('_alarm' if on else '')
        for side,x,y in [('north',0,0),('east',0,90),('south',0,180),('west',0,270),('up',270,0),('down',90,0)]:
            variants[f'facing={side},powered={str(on).lower()}'] = dict(model=model,x=x,y=y)
        textures = {k:'minecraft:block/'+v for k,v in {
            'particle':'smooth_stone','body':'light_gray_concrete','trim':'polished_deepslate',
            'blue':'cyan_concrete','lamp':'redstone_block' if on else 'sea_lantern'}.items()}
        textures['face']=mod+':block/'+name
        pieces=[box([3,3,12],[13,13,16],'trim'),box([2,2,5],[14,14,12],'body'),
                box([1.5,1.5,3],[14.5,14.5,5],'trim'),box([3,3,2],[13,13,3],'face'),
                box([6,13.25,2.25],[10,14.25,3],'lamp')]
        if i==0:
            pieces += [box([x,4,6],[x+1,12,10],'lamp') for x in (1,14)]
        elif i==1:
            pieces += [box([x,14,5],[x+1,15,10],'blue') for x in range(3,14,3)]
        elif i==2:
            pieces += [box([1,y,6],[15,y+1,11],'trim') for y in range(3,13,2)]
        elif i==3:
            pieces += [box([1,1,z],[15,15,z+1],'blue') for z in (6,10)]
        elif i==4:
            pieces += [box([x,1,7],[x+2,15,9],'blue') for x in (1,13)]
        elif i==5:
            pieces += [box([x,1,6],[x+2,15,11],'trim') for x in (1.75,12.25)]
        elif i >= 11:
            pieces += [box([x,1.5,6],[x+1,14.5,11],'blue' if i==11 else 'trim') for x in (1,14)]
            pieces += [box([3,14,6],[13,15,7],'blue')]
        elif i >= 7:
            pieces += [box([1,1.75,z],[15,14.25,z+0.5],'blue' if i%2 else 'trim') for z in range(6,6+i-5)]
        else:
            pieces += [box([1,y,6],[15,y+1,11.75],'blue') for y in (3,7,11)]
        write(assets/('models/'+model.split(':')[1]+'.json'),dict(parent='minecraft:block/block',textures=textures,elements=pieces))
    write(assets/('blockstates/'+name+'.json'),dict(variants=variants))
    write(assets/('models/item/'+name+'.json'),dict(parent=mod+':block/'+name))
    for target in ['forge-1.20.1','neoforge-1.21.1']:
        modern=target.startswith('neo')
        result={'id' if modern else 'item':mod+':'+name}
        keys={c:{'item':material} for c,material in zip('IGPS',['minecraft:iron_ingot','minecraft:glass_pane','refinedstorage:improved_processor','minecraft:'+parts[i]])}
        loot = dict(type='minecraft:block',pools=[dict(rolls=1,entries=[dict(type='minecraft:item',name=mod+':'+name)],conditions=[dict(condition='minecraft:survives_explosion')])])
        write((root/'shared/modern/resources/data' if modern else root/'platforms'/target/'src/main/resources/data')/mod/('loot_table' if modern else 'loot_tables')/'blocks'/(name+'.json'),loot)
        recipe=dict(type='minecraft:crafting_shaped',pattern=['IGI','PSP',' I '],key=keys,result=result)
        write((root/'shared/modern/resources/data' if modern else root/'platforms'/target/'src/main/resources/data')/mod/('recipe' if modern else 'recipes')/(name+'.json'), recipe)
write(assets/'lang/en_us.json',labels)
