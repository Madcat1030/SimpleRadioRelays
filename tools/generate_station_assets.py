"""Generate the station/deck/scanner's small, editable Minecraft model and texture assets."""
from pathlib import Path
import json,random,wave,struct,subprocess
from PIL import Image,ImageDraw
ROOT=Path(__file__).resolve().parents[1]/'stations/src/main/resources'
ASSETS=ROOT/'assets/simpleradio_repeaters'
MODERN='minecraft_version=1.21.1' in (ROOT.parents[3]/'gradle.properties').read_text()
def save(path,obj):
 p=ASSETS/path;p.parent.mkdir(parents=True,exist_ok=True);p.write_text(json.dumps(obj,indent=2)+'\n')
def texture(name,rgb):
 rng=random.Random(947);im=Image.new('RGB',(16,16));pixels=im.load()
 for y in range(16):
  for x in range(16):
   offset=rng.randrange(-5,6);pixels[x,y]=tuple(max(0,min(255,c+offset)) for c in rgb)
 draw=ImageDraw.Draw(im);draw.rectangle((0,0,15,15),outline=tuple(int(c*.7) for c in rgb))
 p=ASSETS/'textures/block'/f'{name}.png';p.parent.mkdir(parents=True,exist_ok=True);im.save(p)
for name,color in {'station_casing':(72,81,92),'station_panel':(24,33,43),'station_control':(150,162,174),'station_screen':(9,22,19),'station_green':(104,220,83),'station_orange':(248,153,40),'station_dark':(40,45,39)}.items():texture(name,color)
def cube(a,b,tex,shade=True):
 return {'from':a,'to':b,'shade':shade,'faces':{f:{'texture':'#'+tex} for f in ['north','south','east','west','up','down']}}
tex={n:'simpleradio_repeaters:block/station_'+n for n in ['casing','panel','control','screen','green','orange','dark']}
tex['particle']=tex['casing']
for mode in range(3):
 for active in [False,True]:
  parts=[cube([0,0,0],[16,16,16],'casing'),cube([.8,1,-.12],[15.2,15.2,0],'panel'),
   cube([5.2,10,-.22],[10.8,12,0],'screen'),cube([5,16,2],[11,16.08,4],'screen'),cube([5.2+mode*1.8,16.08,2],[6.8+mode*1.8,16.25,4],'control'),cube([5.4+mode*1.8,9.9,-.4],[7+mode*1.8,12.1,-.2],'control'),
   cube([5.5,3.5,-.22],[10.5,7.8,0],'screen'),cube([1,1.5,-.2],[5,6.5,0],'screen'),cube([11,1.5,-.2],[15,6.5,0],'screen'),
   cube([13.4,12,-.3],[14.4,13,0],'green' if active else 'dark',False)]
  for x in [1.2,14.1]:
   for y in [1.2,14.1]:parts.append(cube([x,y,-.3],[x+.7,y+.7,0],'control'))
  save(Path('models/block')/f'radio_station_{mode}_{int(active)}.json',{'parent':'minecraft:block/block','textures':tex,'elements':parts})
variants={}
for facing,rotation in [('north',0),('east',90),('south',180),('west',270)]:
 for mode in range(3):
  for active in [False,True]:variants[f'facing={facing},mode={mode},active={str(active).lower()}']={'model':f'simpleradio_repeaters:block/radio_station_{mode}_{int(active)}','y':rotation}
save(Path('blockstates/radio_station.json'),{'variants':variants})
save(Path('models/item/radio_station.json'),{'parent':'simpleradio_repeaters:block/radio_station_0_0'})
parts=[cube([0,0,0],[16,5,16],'casing'),cube([.7,.6,-.1],[15.3,4.5,0],'panel'),cube([3,4.9,3],[13,5.05,13],'screen'),
 cube([1,1,-.25],[5,3,0],'control'),cube([6,1,-.25],[10,3,0],'control'),cube([11,1,-.25],[15,3,0],'control'),
 cube([12,5.05,4],[12.5,5.5,12],'control'),cube([8,5.05,11.5],[12.5,5.5,12],'control')]
save(Path('models/block/station_player.json'),{'parent':'minecraft:block/block','textures':tex,'elements':parts})
save(Path('blockstates/station_player.json'),{'variants':{f'facing={f}':{'model':'simpleradio_repeaters:block/station_player','y':r} for f,r in [('north',0),('east',90),('south',180),('west',270)]}})
save(Path('models/item/station_player.json'),{'parent':'simpleradio_repeaters:block/station_player'})
for state,color in [('off','dark'),('orange','orange'),('green','green')]:
 parts=[cube([5,1,5.5],[11,13,9.5],'casing'),cube([5.4,11.8,5.3],[10.6,13.5,9.2],'panel'),cube([5.7,13,7],[6.5,22,7.8],'panel'),
  cube([5.5,6.5,5.3],[10.5,10.8,5.5],'screen'),cube([6,2,5],[10,4.5,5.5],'control'),cube([9.2,11.7,5.05],[10.2,12.7,5.35],color,False)]
 for y in [7,8,9,10]:parts.append(cube([6,y,5.1],[10,y+.25,5.3],'control'))
 for y in [1.5,5,10.7]:parts.append(cube([4.8,y,6],[5.2,y+.5,9],'panel'))
 model={'textures':tex,'elements':parts,'gui_light':'front','display':{
  'thirdperson_righthand':{'rotation':[0,0,0],'translation':[0,2,0],'scale':[.8,.8,.8]},
  'thirdperson_lefthand':{'rotation':[0,0,0],'translation':[0,2,0],'scale':[.8,.8,.8]},
  'firstperson_righthand':{'rotation':[0,-12,0],'translation':[1.8,2.2,1],'scale':[.9,.9,.9]},
  'firstperson_lefthand':{'rotation':[0,12,0],'translation':[1.8,2.2,1],'scale':[.9,.9,.9]},
  'gui':{'rotation':[15,-25,0],'translation':[0,-2,0],'scale':[.8,.8,.8]},
  'ground':{'rotation':[0,0,0],'translation':[0,2,0],'scale':[.5,.5,.5]},
  'fixed':{'rotation':[0,0,0],'translation':[0,0,0],'scale':[1,1,1]}}}
 save(Path('models/item')/f'scanner_{state}.json',model)
save(Path('models/item/scanner.json'),{'parent':'simpleradio_repeaters:item/scanner_off','overrides':[
 {'predicate':{'simpleradio_repeaters:signal':1},'model':'simpleradio_repeaters:item/scanner_orange'},
 {'predicate':{'simpleradio_repeaters:signal':2},'model':'simpleradio_repeaters:item/scanner_green'}]})
save(Path('sounds.json'),{'scanner_static':{'sounds':[{'name':'simpleradio_repeaters:scanner_static','stream':True}]}})
# A quiet hiss with occasional small impulses. Long enough to avoid frequent stream restarts.
sound=ASSETS/'sounds/scanner_static.ogg';sound.parent.mkdir(parents=True,exist_ok=True)
if not sound.exists():
 temp=Path('/tmp/radio-scanner-static.wav');rng=random.Random(1617)
 with wave.open(str(temp),'wb') as out:
  out.setnchannels(1);out.setsampwidth(2);out.setframerate(24000)
  out.writeframes(b''.join(struct.pack('<h',int(rng.uniform(-11000,11000)+(9000 if i%17911<4 else 0))) for i in range(24000*8)))
 subprocess.run(['ffmpeg','-v','error','-y','-i',str(temp),'-c:a','libvorbis','-q:a','2',str(sound)],check=True)
for name,pattern,keys in [
 ('radio_station',['IRI','CMC','III'],{'I':'minecraft:iron_ingot','R':'simpleradio:transmitter','C':'minecraft:copper_ingot','M':'simpleradio:microphone'}),
 ('station_player',['III','IJI','ICI'],{'I':'minecraft:iron_ingot','J':'minecraft:jukebox','C':'minecraft:copper_ingot'}),
 ('scanner',[' C ','IRI',' I '],{'C':'minecraft:copper_ingot','I':'minecraft:iron_ingot','R':'simpleradio:receiver'})]:
 p=ROOT/('data/simpleradio_repeaters/recipe' if MODERN else 'data/simpleradio_repeaters/recipes')/f'{name}.json';p.parent.mkdir(parents=True,exist_ok=True)
 p.write_text(json.dumps({'type':'minecraft:crafting_shaped','category':'redstone','pattern':pattern,'key':{k:{'item':v} for k,v in keys.items()},'result':{('id' if MODERN else 'item'):f'simpleradio_repeaters:{name}'}},indent=2)+'\n')
 p=ROOT/('data/simpleradio_repeaters/loot_table/blocks' if MODERN else 'data/simpleradio_repeaters/loot_tables/blocks')/f'{name}.json'
 if name!='scanner':
  p.parent.mkdir(parents=True,exist_ok=True);p.write_text(json.dumps({'type':'minecraft:block','pools':[{'rolls':1,'entries':[{'type':'minecraft:item','name':f'simpleradio_repeaters:{name}'}],'conditions':[{'condition':'minecraft:survives_explosion'}]}]},indent=2)+'\n')
lang=ASSETS/'lang/en_us.json';values=json.loads(lang.read_text());values.update({
 'block.simpleradio_repeaters.radio_station':'Radio Station','block.simpleradio_repeaters.station_player':'Station Disc Player',
 'item.simpleradio_repeaters.scanner':'Radio Scanner','tooltip.simpleradio_repeaters.scanner':'Right-click: scan up. Sneak + right-click: scan down. Turn toward a signal to resolve its audio.'});lang.write_text(json.dumps(values,indent=2,ensure_ascii=False)+'\n')
for filename in [('data/minecraft/tags/block/mineable/pickaxe.json' if MODERN else 'data/minecraft/tags/blocks/mineable/pickaxe.json')]:
 p=ROOT/filename;values=json.loads(p.read_text());values['values']+=['simpleradio_repeaters:radio_station','simpleradio_repeaters:station_player'];values['values']=list(dict.fromkeys(values['values']));p.write_text(json.dumps(values,indent=2)+'\n')
print('Generated station, player and scanner assets.')
