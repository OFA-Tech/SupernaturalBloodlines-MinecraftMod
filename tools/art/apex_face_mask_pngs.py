import json,sys
from pathlib import Path
sys.path.insert(0,"tools/art")
from _png import write_png
d=json.load(open("src/main/resources/assets/supernaturalbloodlines/race_forms/apex_masks.json",encoding="utf-8"))
ramp=[tuple(int(c[i:i+2],16) for i in (0,2,4)) for c in d["ramp"]]
out=Path("src/main/resources/assets/supernaturalbloodlines/textures/entity/race_forms/pieces")
for name,g in d["masks"].items():
    cells={}
    for y,row in enumerate(g):
        for x,c in enumerate(row):
            if c=="." : continue
            a=128 if c=="f" else 255
            s=2 if c=="f" else int(c)
            cells[(x,y)]=ramp[s]+(a,)
    write_png(out/(name+".png"),64,64,lambda x,y,c=cells:c.get((x-8,y-8),(0,0,0,0)))
print(len(d["masks"]))
