"""Separate coincident exterior faces when exporting Java cuboids. UV sizes stay integral."""
from itertools import combinations


def clashes(a, b):
    # Opposing faces of abutting boxes are interior; only matching normals fight.
    for axis in range(3):
        if any(min(a[k+3],b[k+3]) <= max(a[k],b[k]) + 1e-5 for k in range(3) if k!=axis):
            continue
        if any(abs(a[i]-b[i]) < 1e-5 for i in (axis,axis+3)):
            yield axis


def check_surfaces(boxes):
    for (name,a),(other,b) in combinations(boxes,2):
        assert not list(clashes(a,b)), (name,other,a,b)


def separate(bones):
    """Resolve in drawing order, raising the detail only along the affected normal."""
    poses, groups, result = {}, {}, {}
    for name,(parent,offset,rotation,boxes) in bones.items():
        space,origin = poses.get(parent,("root",(0,0,0)))
        if any(rotation):
            space,origin = name,(0,0,0)
        origin = tuple(x+y for x,y in zip(offset,origin))
        poses[name] = space,origin
        placed = groups.setdefault(space,[])
        for i,((material,*size),corner) in enumerate(boxes):
            start = tuple(x+y for x,y in zip(corner,origin))
            delta = [0,0,0]
            while True:
                bounds = tuple(x-g for x,g in zip(start,delta)) + tuple(x+w+g for x,w,g in zip(start,size,delta))
                axes = {axis for _,prev in placed for axis in clashes(bounds,prev)}
                if not axes:
                    break
                for axis in axes:
                    delta[axis] += 0.08
                if max(delta)>0.32:
                    raise ValueError((name,material,"adjust overlapping geometry"))
            placed.append(((name,i),bounds))
            if any(delta):
                result[name,i] = ', new CubeDeformation(' + ', '.join(f'{v:g}F' for v in delta) + ')'
    for placed in groups.values():
        check_surfaces(placed)
    return result
