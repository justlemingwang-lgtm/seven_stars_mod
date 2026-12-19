"""Export an editable, textured Blockbench rig after gradlew compileJava."""
import base64
import json
import subprocess
import uuid
from math import degrees
from collections import defaultdict
from azure_dragon import ASSETS, SIZE, bones, tiles, paint


def uid(name):
    return str(uuid.uuid5(uuid.NAMESPACE_URL, "sevenstars:azure_dragon/"+name))


def compact(values, tolerance):
    """Keep the endpoints and split where linear interpolation exceeds the tolerance."""
    keep = {0,len(values)-1}
    pending = [(0,len(values)-1)]
    while pending:
        start,end = pending.pop()
        if end-start < 2:
            continue
        error,index = max((max(abs(v-a-(b-a)*(i-start)/(end-start))
                               for v,a,b in zip(values[i],values[start],values[end])),i)
                          for i in range(start+1,end))
        if error > tolerance:
            keep.add(index)
            pending.extend([(start,index),(index,end)])
    return sorted(keep)


def clips():
    result = subprocess.run(["java","-cp","build/classes/java/main","tools/SampleAzureDragon.java"],
                            check=True, text=True, capture_output=True)
    data = defaultdict(lambda: defaultdict(list))
    for row in result.stdout.splitlines():
        clip,tick,bone,*coords = row.split()
        assert bone in bones and len(data[clip][bone]) == int(tick)
        data[clip][bone].append(tuple(map(float,coords)))
    for clip,tracks in data.items():
        animators = {}
        for name,track in tracks.items():
            parent,pos,_,_ = bones[name]
            channels = {"rotation":([tuple(map(degrees,b[3:6])) for b in track],1.2)}
            if parent=="root":
                x,y,z = pos
                channels["position"] = ([(b[0]-x,y-b[1],b[2]-z) for b in track],0.24)
                channels["scale"] = ([(1,1,b[6]) for b in track],0.035)
            if name.endswith("_sword"):
                channels["scale"] = ([(b[6],)*3 for b in track],0.015)
            keyframes = []
            for channel,(values,tolerance) in channels.items():
                default = 1 if channel=="scale" else 0
                if all(abs(v-default)<0.001 for vec in values for v in vec):
                    continue
                for tick in compact(values,tolerance):
                    point = dict(zip("xyz",[round(v,4) for v in values[tick]]))
                    keyframes.append(dict(channel=channel,data_points=[point],time=tick/20,
                                          interpolation="linear",uuid=uid(f"{clip}/{name}/{channel}/{tick}")))
            if keyframes:
                animators[uid(name)] = dict(name=name,type="bone",keyframes=keyframes)
        yield dict(name=clip,uuid=uid(clip),snapping=20,length=(len(tracks["head"])-1)/20,
                   loop="loop" if clip in ("idle","movement") else "once",animators=animators)


def export():
    paint()
    elements,groups = [],{}
    for name,(parent,pos,rot,boxes) in bones.items():
        base = groups[parent]["origin"] if parent else (0,0,0)
        x,y,z = origin = [base[0]-pos[0],base[1]-pos[1],base[2]+pos[2]]
        groups[name] = dict(uuid=uid(name),name=name,origin=origin,rotation=[-rot[0],-rot[1],rot[2]],children=[])
        if parent:
            groups[parent]["children"].append(groups[name])
        for i,(key,(dx,dy,dz)) in enumerate(boxes):
            mat,w,h,d = key
            u,v = tiles[key]
            element = dict(name=mat,type="cube",uuid=uid(f"{name}/{i}"),origin=origin,
                           to=[x-dx,y-dy,z+dz+d],box_uv=True,uv_offset=[u,v])
            element["from"] = [x-dx-w,y-dy-h,z+dz]
            element["faces"] = {face:dict(uv=coords,texture=0) for face,coords in [
                ("west",[u,v+d,u+d,v+d+h]),("north",[u+d,v+d,u+d+w,v+d+h]),
                ("east",[u+d+w,v+d,u+2*d+w,v+d+h]),("south",[u+2*d+w,v+d,u+2*d+2*w,v+d+h]),
                ("up",[u+d+w,v+d,u+d,v]),("down",[u+d+2*w,v,u+d+w,v+d])]}
            elements.append(element)
            groups[name]["children"].append(element["uuid"])
    texture = (ASSETS/"textures/entity/azure_dragon.png").read_bytes()
    source = "data:image/png;base64,"+base64.b64encode(texture).decode()
    doc = dict(meta=dict(format_version="4.10",model_format="free",box_uv=True),name="azure_dragon",
               resolution=dict(width=SIZE,height=SIZE),elements=elements,outliner=[groups["root"]],
               textures=[dict(name="azure_dragon.png",uuid=uid("atlas"),id="0",source=source,
                              width=SIZE,height=SIZE,uv_width=SIZE,uv_height=SIZE,mode="bitmap")],
               animations=list(clips()))
    output = ASSETS/"models/entity/azure_dragon.bbmodel"
    output.parent.mkdir(exist_ok=True)
    output.write_text(json.dumps(doc,separators=(",",":"))+"\n",encoding="utf8")
    print(len(groups),"bones,",len(elements),"cuboids,",len(doc["animations"]),"animations")


if __name__=="__main__":
    export()
