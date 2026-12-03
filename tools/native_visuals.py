"""Reproducible native NeoForge 1.21.1 meshes for the 1.4.1 art update.

Run after visual_textures.py. Geometry is actual OBJ mesh geometry, not sprites.
Coordinates below use Minecraft's 16-unit modeling grid; OBJ exports use blocks.
"""
from pathlib import Path
import math, json, random

ROOT = Path(__file__).resolve().parents[1]
ASSETS = ROOT / 'src/main/resources/assets/arcanatarot'
MODELS = ASSETS / 'models'
MESHES = MODELS / 'native'
MESHES.mkdir(parents=True, exist_ok=True)
TAU = math.tau

def add(a, b): return tuple(x + y for x, y in zip(a, b))
def sub(a, b): return tuple(x - y for x, y in zip(a, b))
def mul(a, s): return tuple(x * s for x in a)
def dot(a, b): return sum(x * y for x, y in zip(a, b))
def cross(a, b): return (a[1]*b[2]-a[2]*b[1], a[2]*b[0]-a[0]*b[2], a[0]*b[1]-a[1]*b[0])
def unit(a): return mul(a, 1 / max(1e-10, math.sqrt(dot(a, a))))
def rotate(p, rx=0, ry=0, rz=0):
    x,y,z=p
    for axis, angle in [('x',rx),('y',ry),('z',rz)]:
        c,s=math.cos(math.radians(angle)),math.sin(math.radians(angle))
        if axis=='x': y,z=y*c-z*s,y*s+z*c
        elif axis=='y': x,z=x*c+z*s,-x*s+z*c
        else: x,y=x*c-y*s,x*s+y*c
    return x,y,z

MATERIALS = {n:(n,(1,1,1,1)) for n in ['steel','brass','glass','blood','burlap','soil','black_salt','white_salt','black_wax','walnut','basalt','pottery','pig_skin','parchment','red_wax','hemp','earth_parchment','salt_parchment']}
MATERIALS.update({
    'glass':('glass',(.95,1,1,.22)),
    'inner_ear':('pig_skin',(.86,.63,.64,1)),
    'snout':('pig_skin',(.95,.76,.74,1)),
    'hoof':('basalt',(.55,.44,.39,1)),
    'ink':('black_wax',(.4,.28,.27,1)),
    'ember':('blood',(1,.55,.25,1)),
    'root':('hemp',(1,.88,.72,1)),
    'cloth':('arcanatarot:block/chant_cloth',(1,1,1,1)),
    'pig_vanilla':('minecraft:entity/pig/pig',(1,1,1,1)),
})
for i in range(9): MATERIALS['floor_'+str(i)]=('arcanatarot:block/ritual_tile_'+str(i),(1,1,1,1))

class Mesh:
    def __init__(self): self.faces=[]
    def face(self, pts, mat, uv=None, outward=None):
        pts=list(pts)
        if len(pts)<3:return
        n=unit(cross(sub(pts[1],pts[0]),sub(pts[2],pts[0])))
        if dot(n,n)<.1:return
        uv=list(uv or [(0,0),(0,1),(1,1),(1,0)][:len(pts)])
        if outward is not None and dot(n,outward)<0:pts.reverse();uv.reverse()
        self.faces.append((pts,mat,uv))
    def box(self, a, b, mat, top=None):
        x,y,z=a;X,Y,Z=b
        for ps,out,m in [
            ([(x,y,z),(x,Y,z),(X,Y,z),(X,y,z)],(0,0,-1),mat),
            ([(x,y,Z),(X,y,Z),(X,Y,Z),(x,Y,Z)],(0,0,1),mat),
            ([(x,y,z),(x,y,Z),(x,Y,Z),(x,Y,z)],(-1,0,0),mat),
            ([(X,y,z),(X,Y,z),(X,Y,Z),(X,y,Z)],(1,0,0),mat),
            ([(x,Y,z),(x,Y,Z),(X,Y,Z),(X,Y,z)],(0,1,0),top or mat),
            ([(x,y,z),(X,y,z),(X,y,Z),(x,y,Z)],(0,-1,0),mat)]:
            # OBJ V is flipped by the loader; match vanilla UP-face UVs so the
            # nine different pentagram tiles remain one continuous floor.
            uv=[(0,1),(0,0),(1,0),(1,1)] if out==(0,1,0) else None
            self.face(ps,m,uv,outward=out)
    def ring_body(self, rings, mat, sides=12, caps=True, phase=0):
        # Rings: (centerX, height, centerZ, radiusX, radiusZ).
        rows=[]
        for x,y,z,rx,rz in rings:
            rows.append([(x+rx*math.cos(TAU*i/sides+phase),y,z+rz*math.sin(TAU*i/sides+phase)) for i in range(sides)])
        for j in range(len(rows)-1):
            for i in range(sides):
                k=(i+1)%sides; v0=j/(len(rows)-1);v1=(j+1)/(len(rows)-1)
                center=mul(add(rings[j][:3],rings[j+1][:3]),.5)
                self.face([rows[j][i],rows[j+1][i],rows[j+1][k],rows[j][k]],mat,
                          [(i/sides,v0),(i/sides,v1),(k/sides if k else 1,v1),(k/sides if k else 1,v0)],
                          outward=(math.cos(TAU*(i+.5)/sides+phase),0,math.sin(TAU*(i+.5)/sides+phase)))
        if caps:
            for row,ring,sign in [(rows[0],rings[0],-1),(rows[-1],rings[-1],1)]:
                for i in range(sides):
                    k=(i+1)%sides
                    self.face([ring[:3],row[i],row[k]],mat,[(.5,.5),(.5+.5*math.cos(TAU*i/sides+phase),.5+.5*math.sin(TAU*i/sides+phase)),(.5+.5*math.cos(TAU*k/sides+phase),.5+.5*math.sin(TAU*k/sides+phase))],outward=(0,sign,0))
    def cylinder(self, a, b, radius, mat, sides=12, radius2=None, caps=True):
        axis=unit(sub(b,a));u=unit(cross(axis,(0,0,1) if abs(axis[2])<.9 else (0,1,0)));v=unit(cross(axis,u))
        r2=radius if radius2 is None else radius2
        rows=[[add(c,add(mul(u,r*math.cos(TAU*i/sides)),mul(v,r*math.sin(TAU*i/sides)))) for i in range(sides)] for c,r in [(a,radius),(b,r2)]]
        for i in range(sides):
            k=(i+1)%sides; out=add(mul(u,math.cos(TAU*(i+.5)/sides)),mul(v,math.sin(TAU*(i+.5)/sides)))
            self.face([rows[0][i],rows[1][i],rows[1][k],rows[0][k]],mat,[(i/sides,0),(i/sides,1),((i+1)/sides,1),((i+1)/sides,0)],out)
        if caps:
            for j,center in enumerate([a,b]):
                for i in range(sides):
                    k=(i+1)%sides
                    self.face([center,rows[j][i],rows[j][k]],mat,[(.5,.5),(.5+.5*math.cos(TAU*i/sides),.5+.5*math.sin(TAU*i/sides)),(.5+.5*math.cos(TAU*k/sides),.5+.5*math.sin(TAU*k/sides))],mul(axis,1 if j else -1))
    def ellipsoid(self, c, r, mat, sides=12, bands=8):
        x,y,z=c;rx,ry,rz=r
        self.ring_body([(x,y-ry*math.cos(math.pi*j/bands),z,max(.015,rx*math.sin(math.pi*j/bands)),max(.015,rz*math.sin(math.pi*j/bands))) for j in range(bands+1)],mat,sides)
    def torus(self,c,major,minor,mat,normal=(0,1,0),sides=16,tube=6):
        axis=unit(normal);u=unit(cross(axis,(0,0,1) if abs(axis[2])<.9 else (0,1,0)));v=unit(cross(axis,u));rows=[]
        for i in range(sides):
            radial=add(mul(u,math.cos(TAU*i/sides)),mul(v,math.sin(TAU*i/sides)))
            rows.append([add(c,add(mul(radial,major+minor*math.cos(TAU*j/tube)),mul(axis,minor*math.sin(TAU*j/tube)))) for j in range(tube)])
        for i in range(sides):
            for j in range(tube):
                k,l=(i+1)%sides,(j+1)%tube
                center=add(c,add(mul(u,major*math.cos(TAU*(i+.5)/sides)),mul(v,major*math.sin(TAU*(i+.5)/sides))))
                pts=[rows[i][j],rows[k][j],rows[k][l],rows[i][l]]
                average=mul(tuple(sum(p[q] for p in pts) for q in range(3)),.25)
                self.face(pts,mat,outward=sub(average,center))
    def line(self,points,radius,mat,sides=6):
        for a,b in zip(points,points[1:]):self.cylinder(a,b,radius,mat,sides)
    def include(self,other,at=(0,0,0),scale=1,pivot=(0,0,0),rot=(0,0,0),replace=None):
        replace=replace or {}
        for pts,mat,uv in other.faces:
            if replace.get(mat,mat) is None:continue
            self.face([add(at,rotate(mul(sub(p,pivot),scale),*rot)) for p in pts],replace.get(mat,mat),uv)
    def write(self,name):
        verts=[];uvs=[];normals=[];faces=[];last=None
        for pts,mat,uv in self.faces:
            n=unit(cross(sub(pts[1],pts[0]),sub(pts[2],pts[0])))
            if mat!=last:faces.append('usemtl '+mat);last=mat
            base=len(verts)+1;normal=len(normals)+1;normals.append(n)
            for p,t in zip(pts,uv):verts.append(mul(p,1/16));uvs.append(t)
            faces.append('f '+' '.join(f'{base+i}/{base+i}/{normal}' for i in range(len(pts))))
        text=['# Arcana Tarot 1.4.1 native geometry. Rebuild: python tools/native_visuals.py','mtllib ritual_materials.mtl','o '+name]
        text.extend('v '+' '.join(f'{v:.6f}' for v in p) for p in verts)
        text.extend('vt '+' '.join(f'{v:.6f}' for v in p) for p in uvs)
        text.extend('vn '+' '.join(f'{v:.6f}' for v in p) for p in normals)
        text.extend(faces);(MESHES/(name+'.obj')).write_text('\n'.join(text)+'\n')
        return len(self.faces)

def save_json(path,data):
    path.parent.mkdir(parents=True,exist_ok=True);path.write_text(json.dumps(data,ensure_ascii=False,indent=2)+'\n')

def obj_model(name,display=None,translucent=False):
    return {'loader':'neoforge:obj','model':'arcanatarot:models/native/'+name+'.obj',
        'automatic_culling':False,'shade_quads':True,'flip_v':True,'emissive_ambient':False,
        'render_type':'minecraft:translucent' if translucent else 'minecraft:cutout',
        'textures':{'particle':'arcanatarot:block/ritual_materials/walnut'},
        **({'display':display} if display else {})}

DISPLAY={
    'thirdperson_righthand':{'rotation':[0,180,0],'translation':[0,1.5,1],'scale':[.65,.65,.65]},
    'thirdperson_lefthand':{'rotation':[0,180,0],'translation':[0,1.5,1],'scale':[.65,.65,.65]},
    'firstperson_righthand':{'rotation':[0,165,-12],'translation':[-3,5,-4],'scale':[.54,.54,.54]},
    'firstperson_lefthand':{'rotation':[0,195,12],'translation':[-3,5,-4],'scale':[.54,.54,.54]},
    'ground':{'rotation':[0,0,0],'translation':[0,3,0],'scale':[.55,.55,.55]},
    'fixed':{'rotation':[0,0,0],'translation':[0,0,0],'scale':[1,1,1]},
    'gui':{'rotation':[25,135,0],'translation':[0,0,0],'scale':[.85,.85,.85]},
}

def item_model(name,mesh,translucent=False,display=None):
    count=len(mesh.faces)
    if translucent:
        # Render opaque contents before glass so the liquid survives depth tests.
        body=Mesh();glass=Mesh()
        for face in mesh.faces:(glass if face[1]=='glass' else body).faces.append(face)
        body.write(name+'_body');glass.write(name+'_glass')
        (MESHES/(name+'.obj')).unlink(missing_ok=True)
        native={'loader':'neoforge:composite','textures':{'particle':'arcanatarot:block/ritual_materials/steel'},
            'display':display or DISPLAY,'children':{
                'body':obj_model(name+'_body'),
                'glass':obj_model(name+'_glass',translucent=True)}}
    else:
        mesh.write(name);native=obj_model(name,display or DISPLAY)
    save_json(MODELS/'item/native'/(name+'.json'),native)
    save_json(MODELS/'item'/(name+'.json'),{
        'loader':'neoforge:separate_transforms','gui_light':'front',
        'textures':{'particle':'arcanatarot:item/'+name+'_icon'},
        'base':{'parent':'arcanatarot:item/native/'+name},
        'perspectives':{'gui':{'parent':'minecraft:item/generated','textures':{'layer0':'arcanatarot:item/'+name+'_icon'}}},
    })
    print(name,count,'faces')

def syringe(filled=False):
    m=Mesh()
    # Open octagonal glass barrel, visible piston, steel/brass end ferrules.
    m.cylinder((8,5.0,8),(8,10.5,8),.94,'glass',16,caps=False)
    m.cylinder((8,5.02,8),(8,10.48,8),.84,'glass',16,caps=False)
    m.cylinder((8,5.1,8),(8,5.55,8),1.05,'brass',16)
    m.cylinder((8,10.05,8),(8,10.65,8),1.09,'steel',16)
    m.torus((8,5.55,8),.94,.1,'steel')
    m.torus((8,9.97,8),.95,.11,'brass')
    if filled:m.cylinder((8,5.62,8),(8,9.0,8),.77,'blood',16)
    m.cylinder((8,9.1 if filled else 6.0,8),(8,9.5 if filled else 6.4,8),.79,'black_wax',12)
    m.cylinder((8,9.4 if filled else 6.3,8),(8,13.7,8),.28,'steel',10)
    m.cylinder((8,13.35,8),(8,13.72,8),.8,'brass',12)
    m.torus((8,14.5,8),.91,.22,'steel',(0,0,1),20,6)
    # Actual open finger rings, not solid rectangular wings.
    for x in (5.8,10.2):
        m.torus((x,10.8,8),.88,.19,'steel',(0,0,1),16,6)
    m.box((6.45,10.25,7.7),(9.55,10.65,8.3),'steel')
    m.cylinder((8,4.2,8),(8,5.05,8),.47,'brass',12,radius2=.68)
    m.cylinder((8,3.75,8),(8,4.4,8),.25,'steel',8,radius2=.4)
    m.cylinder((8,.6,8),(8,3.8,8),.07,'steel',6,radius2=.10)
    m.face([(7.96,.6,7.96),(8.05,.6,8.04),(8.01,.13,8.01)],'steel')
    # Small raised scale marks stay legible on a narrow cylinder.
    for i in range(7):
        yy=5.9+i*.48;m.box((8.04,yy,7.045),(8.50 if i%2==0 else 8.32,yy+.065,7.08),'ink')
    return m

def grains(m,center,radius,count,seed,kind='black'):
    r=random.Random(seed);cx,cy,cz=center
    for i in range(count):
        angle=r.random()*TAU;d=radius*math.sqrt(r.random());x,z=cx+math.cos(angle)*d,cz+math.sin(angle)*d
        h=.35+r.random()*.58;y=cy+(.8*(1-d/radius))
        mat=('white_salt' if i%3 else 'soil') if kind=='mixture' else ('black_salt' if i%5 else 'basalt')
        if kind=='earth':mat='soil' if i%8 else 'basalt'
        crystal=Mesh();crystal.box((-h/2,0,-h/2),(h/2,h*.9,h/2),mat)
        m.include(crystal,(x,y,z),rot=(r.uniform(-20,20),r.random()*90,r.uniform(-15,15)))

def rock_salt():
    m=Mesh();m.ellipsoid((8,4.6,8),(4.8,1.1,3.9),'basalt',10,4)
    for x,y,z,s,ry,rz in [(7.7,4.7,8,4.2,12,-8),(11.2,4.5,7.3,2.8,-20,12),(4.6,4.8,6.6,2.2,14,-18),(6,4.8,10.6,2.4,25,6),(11.5,4.4,10.7,1.7,5,-10),(4.7,4.5,10,1.3,40,12),(9.4,4.7,5.6,1.8,22,-11)]:
        c=Mesh();c.box((-s/2,0,-s/2),(s/2,s*1.12,s/2),'white_salt');m.include(c,(x,y,z),rot=(5,ry,rz))
    return m

def pouch(earth=False):
    m=Mesh()
    m.ring_body([(8,3.4,8,2.2,2.0),(8,3.8,8,3.6,3.2),(8,5.2,8,4.2,3.7),(8,6.5,8,3.8,3.5),(8,7.1,8,3.5,3.2)],'burlap',12,caps=True,phase=.2)
    m.torus((8,6.45,8),3.7,.16,'brass' if earth else 'red_wax',(0,1,0),20,5)
    m.ring_body([(8,7.0,8,3.6,3.25),(8,7.6,8,3.95,3.5),(8,7.8,8,3.55,3.1),(8,7.1,8,3.25,2.9)],'burlap',12,caps=False,phase=.2)
    if earth:
        m.ellipsoid((8,7.25,8),(3.45,1.75,3.05),'soil',12,6);grains(m,(8,7.9,8),3.1,35,451,'earth')
        # Root fibers drape over the clod and wrap, with tiny glowing fissures.
        for i in range(6):
            a=TAU*i/6+.3;cs,sn=math.cos(a),math.sin(a)
            points=[(8+cs*d,y,8+sn*d) for d,y in [(.9,8.85),(1.8,8.5),(2.8,8),(3.6,7.4),(3.9,6.2)]]
            m.line(points,.09,'root',5)
        for points in [[(7.4,9.03,6.5),(7.6,9.14,7.5),(8.2,9.2,8.2),(7.6,9.02,9.1)],[(6.1,8.6,7),(6.9,9.03,7.4),(7.6,9.14,7.5)],[(8.2,9.2,8.2),(9.1,8.94,8.4),(9.7,8.6,9)]]:m.line(points,.065,'red_wax',5)
    else:
        m.ellipsoid((8,7.2,8),(3.4,.85,3.0),'soil',12,4);grains(m,(8,7.3,8),3.1,52,872,'mixture')
        m.torus((11.6,6.2,6.5),.4,.13,'red_wax',(0,0,1),10,5)
        m.line([(11.4,6.2,6.3),(11.8,5.0,6.1),(11.9,4.1,6.3)],.12,'red_wax')
    return m

def bowl(finished=False):
    m=Mesh()
    if finished:
        rings=[(8,3.3,8,2.8,2.8),(8,3.6,8,3.65,3.65),(8,5.0,8,4.0,4.0),(8,6.25,8,3.5,3.5),(8,6.8,8,3.05,3.05),(8,8.1,8,3.05,3.05),(8,8.3,8,2.7,2.7),(8,7.6,8,2.6,2.6)]
        m.ring_body(rings,'pottery',16,caps=False)
        for y,r in [(3.6,3.65),(6.2,3.5),(8.1,3.03)]:m.torus((8,y,8),r,.14,'brass',(0,1,0),20,6)
        m.torus((8,6.85,8),3.07,.15,'red_wax',(0,1,0),20,5)
        m.ellipsoid((8,7.75,8),(2.65,.6,2.65),'black_salt',16,4);grains(m,(8,7.85,8),2.5,42,19)
        for x in (7.9,8.25):m.line([(x,6.8,4.94),(x,5.9,4.6),(x,4.5,4.25)],.09,'red_wax',5)
        m.cylinder((8,5.65,4.55),(8,5.65,4.15),.67,'red_wax',12)
        m.torus((8,5.65,4.10),.5,.06,'brass',(0,0,1),12,4)
        for i in range(8):
            a=TAU*i/8;m.line([(8+math.cos(a)*.12,5.65+math.sin(a)*.12,4.08),(8+math.cos(a)*.39,5.65+math.sin(a)*.39,4.08)],.033,'brass',4)
    else:
        m.ring_body([(8,3.6,8,2.7,2.7),(8,3.8,8,3.8,3.8),(8,5.1,8,4.5,4.5),(8,6.6,8,4.65,4.65),(8,7.0,8,4.3,4.3),(8,6.9,8,3.95,3.95),(8,5.2,8,3.6,3.6)],'basalt',16,caps=False)
        m.ellipsoid((8,5.8,8),(3.8,.95,3.8),'black_salt',16,4);grains(m,(8,6.0,8),3.6,60,321)
        for x,z in [(6,7),(9,8),(8,10)]:m.box((x-.2,6.4,z-.2),(x+.2,6.65,z+.2),'ember')
    return m

def scroll(salt=False):
    m=Mesh();paper='salt_parchment' if salt else 'earth_parchment'
    # The center is gently curved and has a separately textured reverse.
    rows=10
    for j in range(rows):
        y0=4.0+j*.8;y1=4.0+(j+1)*.8
        z0=7.78+.20*math.cos(j/rows*TAU);z1=7.78+.20*math.cos((j+1)/rows*TAU)
        points=[(3.1,y0,z0),(3.1,y1,z1),(12.9,y1,z1),(12.9,y0,z0)]
        uv=[(0,j/rows),(0,(j+1)/rows),(1,(j+1)/rows),(1,j/rows)]
        m.face(points,paper,uv,(0,0,-1))
        m.face([(x,y,z+.11) for x,y,z in points],'parchment',uv,(0,0,1))
        for x,sign in [(3.1,-1),(12.9,1)]:m.face([(x,y0,z0),(x,y1,z1),(x,y1,z1+.11),(x,y0,z0+.11)],'parchment',outward=(sign,0,0))
    # Continuous spiral sheets form real open curls, including layered ends.
    for cy,sign in [(3.4,-1),(12.6,1)]:
        m.cylinder((2.25,cy,8),(13.75,cy,8),.48,'walnut',16)
        for x,sgn in [(2.15,-1),(13.85,1)]:
            m.cylinder((x-.24,cy,8),(x+.24,cy,8),.68,'brass',16)
            m.cylinder((x+sgn*.17,cy,8),(x+sgn*.6,cy,8),.38,'brass',12,radius2=.22)
        steps=40
        for j in range(steps):
            a0=-math.pi*.5+sign*j/steps*TAU*1.15;a1=-math.pi*.5+sign*(j+1)/steps*TAU*1.15
            r0=.64+j/steps*.52;r1=.64+(j+1)/steps*.52
            yz0=(cy+r0*math.cos(a0),8+r0*math.sin(a0));yz1=(cy+r1*math.cos(a1),8+r1*math.sin(a1))
            pts=[(3,*yz0),(13,*yz0),(13,*yz1),(3,*yz1)]
            m.face(pts,'parchment',[(0,0),(1,0),(1,1),(0,1)])
            inn0=(cy+(r0-.085)*math.cos(a0),8+(r0-.085)*math.sin(a0));inn1=(cy+(r1-.085)*math.cos(a1),8+(r1-.085)*math.sin(a1))
            m.face([(3,*inn0),(3,*inn1),(13,*inn1),(13,*inn0)],'parchment')
            for x,out in [(3,(-1,0,0)),(13,(1,0,0))]:m.face([(x,*yz0),(x,*yz1),(x,*inn1),(x,*inn0)],'parchment',outward=out)
    sealx=4.6 if salt else 11.4;sealmat='black_wax' if salt else 'red_wax';ribbon='brass' if salt else 'red_wax'
    m.box((sealx-.32,1.15,6.69),(sealx+.32,4.4,6.81),ribbon)
    m.cylinder((sealx,3.4,6.9),(sealx,3.4,6.47),.92,sealmat,16)
    m.torus((sealx,3.4,6.40),.72,.06,'brass',(0,0,1),16,5)
    if salt:
        for i in range(8):
            a=TAU*i/8;m.line([(sealx+math.cos(a)*.19,3.4+math.sin(a)*.19,6.36),(sealx+math.cos(a)*.53,3.4+math.sin(a)*.53,6.36)],.04,'brass',4)
    else:
        m.line([(sealx,2.97,6.36),(sealx,3.78,6.36)],.05,'brass',4)
        for s in (-1,1):
            m.line([(sealx,3.4,6.36),(sealx+s*.39,3.68,6.36)],.04,'brass',4)
            m.line([(sealx,3.08,6.36),(sealx+s*.36,2.96,6.36)],.04,'brass',4)
    return m

def pig_carcass():
    """Vanilla-style cuboids with the real Minecraft pig UV layout."""
    m=Mesh()
    def pig_box(a,b,uv,size,upside=False):
        first=len(m.faces);m.box(a,b,'pig_vanilla');u,v=uv;w,h,d=size
        rects=[(u+d,v+d,u+d+w,v+d+h),(u+2*d+w,v+d,u+2*d+2*w,v+d+h),
            (u,v+d,u+d,v+d+h),(u+d+w,v+d,u+2*d+w,v+d+h),
            (u+d,v,u+d+w,v+d),(u+d+w,v,u+d+2*w,v+d)]
        for j,(u0,v0,u1,v1) in enumerate(rects):
            pts,mat,_=m.faces[first+j]
            values=[(u0/64,1-v1/32),(u0/64,1-v0/32),(u1/64,1-v0/32),(u1/64,1-v1/32)]
            if upside:values=[(x,2-(v0+v1)/32-y) for x,y in values]
            m.faces[first+j]=(pts,mat,values)
    pig_box((4.5,4.1,5.2),(11.5,11.8,10.8),(28,8),(10,16,8))
    pig_box((5.2,.6,3.9),(10.8,4.6,9.5),(0,0),(8,8,8))
    pig_box((6.6,1.35,3.15),(9.4,3.1,3.92),(16,16),(4,3,1))
    for a,b in [((4.1,11.3,7),(5.85,14.05,9)),((10.15,11.3,7),(11.9,14.05,9))]:
        pig_box(a,b,(0,16),(4,6,4),True)
        m.box((a[0]-.03,13.7,a[2]-.03),(b[0]+.03,14.1,b[2]+.03),'hoof')
        for yy in (13.1,13.32):
            x0,x1=a[0]-.1,b[0]+.1;z0,z1=a[2]-.1,b[2]+.1
            for lo,hi in [((x0,yy,z0),(x1,yy+.14,z0+.14)),((x0,yy,z1-.14),(x1,yy+.14,z1)),((x0,yy,z0),(x0+.14,yy+.14,z1)),((x1-.14,yy,z0),(x1,yy+.14,z1))]:m.box(lo,hi,'hemp')
    for a,b in [((3.9,2.6,6.3),(5.55,5.8,8.3)),((10.45,2.6,6.3),(12.1,5.8,8.3))]:
        pig_box(a,b,(0,16),(4,6,4));m.box((a[0],2.55,a[2]),(b[0],2.9,b[2]),'hoof')
    for a,b in [((4.85,3.2,4.45),(5.5,4.6,5.4)),((10.5,3.2,4.45),(11.15,4.6,5.4))]:pig_box(a,b,(0,0),(2,2,1))
    for a,b in [((4.7,14.55,7.75),(11.3,14.95,8.25)),((4.55,14,7.75),(5,14.9,8.25)),((11,14,7.75),(11.45,14.9,8.25)),
        ((7.62,14.95,7.8),(7.78,16,8.2)),((8.22,14.95,7.8),(8.38,16,8.2)),((7.62,15.84,7.8),(8.38,16,8.2))]:m.box(a,b,'steel')
    return m

def candle(m,x,z,base,height,radius=.7):
    m.cylinder((x,base,z),(x,base+.35,z),radius+.43,'basalt',12)
    m.torus((x,base+.37,z),radius+.27,.10,'brass',(0,1,0),12,5)
    m.cylinder((x,base+.35,z),(x,height,z),radius,'black_wax',12)
    m.cylinder((x,height-.13,z),(x,height+.05,z),radius*.8,'black_wax',12,radius2=radius*.65)
    for i in range(4):
        a=TAU*i/4+.35;rx,rz=x+math.cos(a)*radius,z+math.sin(a)*radius
        m.cylinder((rx,height-.2,z+math.sin(a)*radius),(rx,height-.8-(i%2)*.4,rz),.10,'black_wax',6,radius2=.14)
    m.cylinder((x,height,z),(x,height+.4,z),.07,'ink',5)

def floor_tile(i):
    m=Mesh();m.box((0,0,0),(16,2,16),'basalt','floor_'+str(i))
    if i in (0,2,6,8):
        candle(m,8,8,2.05,10.6,.86)
        candle(m,4.1,5.0,2.05,6.7,.55)
        candle(m,11.7,10.5,2.05,5.7,.5)
    if i==7:
        m.box((4.8,2,4.8),(11.2,3.9,11.2),'basalt')
        m.box((6,3.9,6),(10,16,10),'walnut')
        for y in (4.2,13.3):m.box((5.6,y,5.6),(10.4,y+1.5,10.4),'steel')
        # Bolted foot plates visibly anchor the upright into the plinth.
        for x,z in [(5.3,5.3),(10.3,5.3),(5.3,10.3),(10.3,10.3)]:m.cylinder((x,3.9,z),(x,4.22,z),.22,'brass',8)
    return m

def chant_table(earth,scroll_mesh,syringe_mesh):
    m=Mesh();m.box((.6,10.3,.6),(15.4,12,15.4),'walnut')
    for x in (1.4,12.7):
        for z in (1.4,12.7):
            m.box((x,0,z),(x+1.9,10.4,z+1.9),'walnut')
            for y in (.4,8.5):m.box((x-.12,y,z-.12),(x+2.02,y+.65,z+2.02),'brass')
    for z in (1.45,13.0):m.box((2.0,7.9,z),(14.0,10.3,z+.65),'walnut')
    for x in (1.45,13.0):m.box((x,7.9,2),(x+.65,10.3,14),'walnut')
    m.box((.8,11.65,.8),(15.2,11.96,1.06),'brass');m.box((.8,11.65,14.94),(15.2,11.96,15.2),'brass')
    # Burgundy embroidered runner, with two draped ends.
    m.box((1.2,12.015,2.2),(14.8,12.10,13.8),'cloth')
    m.box((1.2,8.8,2.12),(14.8,12.10,2.22),'cloth')
    m.box((1.2,9.4,13.79),(14.8,12.10,13.89),'cloth')
    m.include(scroll_mesh,(5.4,12.67,7.9),.5,(8,8,8),(90,0,0))
    m.include(earth,(11.4,12.12,4.9),.33,(8,3.4,8))
    m.include(syringe_mesh,(11.8,12.75,9.2),.46,(8,8,8),(90,18,0),{'glass':None})
    # Small brass tray under the resting syringe.
    m.box((10.5,12.12,6.1),(13.3,12.24,12.65),'brass')
    candle(m,2.4,12.7,12.12,16.8,.58)
    candle(m,13.4,12.8,12.12,17.5,.65)
    candle(m,10.8,13.3,12.12,15.45,.43)
    return m

def cuboid_json_to_mesh(name):
    d=json.loads((MODELS/'block'/(name+'.json')).read_text());m=Mesh()
    for el in d['elements']:
        # The unchanged beam/post models only contain unrotated cuboids.
        tex=next(iter(el['faces'].values()))['texture'].lstrip('#');m.box(el['from'],el['to'],'walnut' if tex=='wood' else 'steel')
    return m

def main():
    mtl=[]
    for name,(tex,color) in MATERIALS.items():
        ref=tex if ':' in tex else 'arcanatarot:block/ritual_materials/'+tex
        mtl.extend(['newmtl '+name,'Ka 0 0 0','Kd '+' '.join(str(x) for x in color),'map_Kd '+ref,''])
    (MESHES/'ritual_materials.mtl').write_text('\n'.join(mtl))
    items={
        'blood_syringe':syringe(False),'filled_blood_syringe':syringe(True),
        'rock_salt':rock_salt(),'salt_mixture':pouch(),'calcined_salt':bowl(),
        'thursday_salt':bowl(True),'enchanted_earth':pouch(True),
        'earth_chant_scroll':scroll(),'salt_chant_scroll':scroll(True),'pig_carcass':pig_carcass(),
    }
    for name,mesh in items.items():item_model(name,mesh,'syringe' in name)
    tiles={i:floor_tile(i) for i in range(9)}
    for i in (0,2,6,7,8):
        name='ritual_tile_'+str(i);tiles[i].write(name);save_json(MODELS/'block'/(name+'.json'),obj_model(name))
    bench=chant_table(items['enchanted_earth'],items['earth_chant_scroll'],items['filled_blood_syringe']);bench.write('chant_table')
    save_json(MODELS/'block/chant_table.json',obj_model('chant_table'))
    # Existing post/beam block IDs, footprints and saved states stay stable.
    for name in ('ritual_post','ritual_post_top','ritual_beam','ritual_hook'):
        p=MODELS/'block'/(name+'.json');d=json.loads(p.read_text())
        d['textures']['wood']='arcanatarot:block/ritual_materials/walnut';d['textures']['iron']='arcanatarot:block/ritual_materials/steel';d['textures']['particle']=d['textures']['wood'];save_json(p,d)
    mini=Mesh()
    for i,tile in tiles.items():mini.include(tile,((i%3-1)*16,(0),(i//3-1)*16))
    for name,at in [('ritual_post',(0,16,16)),('ritual_post',(0,32,16)),('ritual_post_top',(0,48,16)),('ritual_hook',(0,48,0)),('ritual_beam',(0,48,-16))]:mini.include(cuboid_json_to_mesh(name),at)
    mini_scaled=Mesh();mini_scaled.include(mini,(8,1,8),.24,(8,0,8));mini_scaled.write('ritual_site_item')
    save_json(MODELS/'item/ritual_site.json',obj_model('ritual_site_item',DISPLAY))
    print('chant table',len(bench.faces),'faces; corner candles = 3 each; anchored foot = tile 7')

if __name__=='__main__':main()
