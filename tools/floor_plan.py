"""Revision 4: imported Katy Mills footprints; Onni styling stays unchanged.

Only geometry is imported. Neither the PDF nor its typography/colors are app assets.
"""
import json
from pathlib import Path
from shapely.geometry import Polygon,box,Point
from shapely.ops import unary_union,nearest_points

SOURCE=json.loads(Path(__file__).with_name('katy_geometry.json').read_text(encoding='utf8'))
SCALE=1.22
LEFT,TOP=SOURCE['sourceBounds'][:2]
def point(x,y):return [(x-LEFT)*SCALE+60,(y-TOP)*SCALE+60]
def imported(vertices):return Polygon([point(x,y) for x,y in vertices])
def simple_points(polygon):
    polygon=polygon.simplify(0,preserve_topology=True)
    return [[round(x,5),round(y,5)] for x,y in list(polygon.exterior.coords)[:-1]]
def shape(polygon):
    points=simple_points(polygon)
    if len(points)==4 and abs(polygon.area-polygon.envelope.area)<.00001:
        x,y,r,b=polygon.bounds
        return dict(type='rectangle',x=x,y=y,width=r-x,height=b-y)
    return dict(type='polygon',vertices=points)

LOOP=[point(x,y) for x,y in [(950,505),(1410,505),(2000,505),(2520,505),
                            (2450,610),(2360,730),(1740,730),(1100,730),(965,620),(950,505)]]
ANCHORS={'K-194-0-':'CGV','K-223-0-':'MUJI','K-221-0-':'UNIQLO',
         'K-217-0-':'H&M','K-202-0-':'KOHNAN'}
def zone_for(p):
    x=(p.centroid.x-60)/SCALE+LEFT;y=(p.centroid.y-60)/SCALE+TOP
    if 1270<x<1490 and 500<y<730:return 'F'
    if x<920 and y<540:return 'C'
    if x<1250:return 'B'
    if x>2000:return 'D'
    if y<515:return 'A'
    return 'E'

def build_geometry():
    floor=imported(SOURCE['outline']);lots=[];blocks=[]
    for i,parcel in enumerate(SOURCE['parcels']):
        p=imported(parcel['vertices'])
        anchor=next((name for prefix,name in ANCHORS.items() if parcel['sourceId'].startswith(prefix)),None)
        bid=f'KATY-{i:03d}'
        lots.append(dict(polygon=p,blockId=bid,blockName=parcel['sourceId'],zoneId=zone_for(p),
                         kind='ANCHOR' if anchor else 'SHOP',anchor=anchor,sourceId=parcel['sourceId']))
        blocks.append(p)
    public=floor.difference(unary_union(blocks))
    preferred=Point(point(780,485));candidates=[]
    for x in range(730,840,4):
        for y in range(440,530,4):
            cx,cy=point(x,y);g=box(cx-14,cy-18,cx+14,cy+18)
            if public.buffer(-6).covers(g):candidates.append((preferred.distance(g.centroid),g))
    if not candidates:raise ValueError('No courtyard area for Garden Court')
    garden=min(candidates,key=lambda item:item[0])[1]
    return floor,public.difference(garden),garden,blocks,lots

def against_wall(public,lots,p,max_gap=4):
    """Facilities sit beside a retail lot wall instead of floating mid-corridor."""
    if not lots:return p
    pt=Point(p);lot=min(lots,key=lambda l:l["polygon"].distance(pt))["polygon"]
    if lot.distance(pt)<=max_gap:return p
    q=nearest_points(lot,pt)[0]
    dx,dy=p[0]-q.x,p[1]-q.y;n=(dx*dx+dy*dy)**.5
    if n<1e-9:return p
    for offset in (7,5,3,1.5):
        c=Point(q.x+dx/n*offset,q.y+dy/n*offset)
        if public.buffer(-.5).covers(c) and not lot.covers(c):return [c.x,c.y]
    return p

def directory_details(public,garden,lots=None):
    def on_public(x,y,clearance=0):
        desired=Point(point(x,y));space=public.buffer(-clearance) if clearance else public
        if space.is_empty:space=public
        q=nearest_points(space,desired)[0]
        return [q.x,q.y]
    zones=[('A','North Arcade',on_public(1750,507)),('B','West Mews',on_public(980,724)),
           ('C','Garden Court',[garden.centroid.x,garden.bounds[3]+12]),
           ('D','East Gallery',on_public(2480,620)),('E','South Gallery',on_public(1740,730)),
           ('F','Dining Terrace',on_public(1370,620))]
    facilities=[]
    entries=[('1',948,499),('2',1410,508),('3',2005,500),('4',2530,513),
             ('5',2420,748),('6',1778,843),('6B',1301,930),('7',1080,908),('8',777,650)]
    for label,x,y in entries:
        p=on_public(x,y,2)
        facilities.append(dict(id='ENTRY-'+label,type='ENTRANCE',name='Entrance '+label,position=p,accessPoint=p))
    for label,t,x,y in [('WC-W','RESTROOM',1255,568),('WC-C','RESTROOM',1478,655),
                         ('WC-E','RESTROOM',1930,644),('WC-NE','RESTROOM',2390,580),
                         ('INFO','INFORMATION',1263,606),('ATM-W','ATM',934,650),
                         ('ATM-C','ATM',1410,510),('ATM-E','ATM',1995,718)]:
        facilities.append(dict(id=label,type=t,name=label.replace('-',' '),position=against_wall(public,lots,on_public(x,y,1))))
    decorations=[dict(type='FOUNTAIN',position=[garden.centroid.x,garden.centroid.y],radius=7),
                 dict(type='TREE',position=[garden.bounds[0]+7,garden.bounds[3]-7],radius=4),
                 dict(type='TREE',position=[garden.bounds[2]-7,garden.bounds[1]+7],radius=4)]
    for x,y in [(1370,575),(1370,680)]:
        cx,cy=point(x,y);g=box(cx-22,cy-22,cx+22,cy+22)
        if not public.covers(g):raise ValueError('Dining table outside food court')
        decorations.append(dict(type='DINING_TABLE',position=[cx,cy],geometry=shape(g)))
    return zones,facilities,decorations
