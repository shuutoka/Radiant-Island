from nb import read
from pathlib import Path
import zipfile,collections
import sys
proj=Path(__file__).resolve().parents[1]
z=zipfile.ZipFile(sys.argv[1])
rows=[];desert=collections.Counter()
for f in z.namelist():
 if not f.startswith('data/minecraft/structure/village/') or not f.endswith('.nbt'):continue
 n=read(z.read(f));pal=n['palette']; b={tuple(v['pos']):pal[v['state']] for v in n['blocks']}
 path=f.split('structure/')[1][:-4]; street='/streets/' in path
 if not street and '/houses/' not in path:continue
 if '/desert/' in path:desert.update(v['id'] for v in b.values() if 'door' in v['id'] or 'fence' in v['id'])
 mask={}; doors=[]
 for (x,y,k),v in b.items():
  name=v['id'].split(':')[-1]
  if name.endswith('_door') and v.get('properties',{}).get('half')=='lower':
   doors.append((x,y,k,v['properties']['facing']))
  if y>1 or name in ('air','structure_void','jigsaw','water','lava') or any(t in name for t in ['torch','door','fence','flower','sapling','short_grass','carpet','slab','pressure','stairs','leaves','bush','pane','button','sign']):continue
  if street and name not in ('dirt_path','grass_block','gravel','cobblestone','sandstone','acacia_planks','spruce_planks','oak_planks'):continue
  mask[x,k]=min(mask.get((x,k),y),y)
 if mask: rows.append(path+' '+','.join('%d:%d:%d'%(x,y,k) for (x,k),y in sorted(mask.items()))+' '+','.join('%d:%d:%d:%s'%d for d in doors))
(proj/'src/main/resources/village-footprints.txt').write_text('\n'.join(rows)+'\n')
print(len(rows),desert)
