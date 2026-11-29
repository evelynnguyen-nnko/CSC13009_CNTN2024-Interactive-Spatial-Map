"""One-time vector import of the student-supplied Katy Mills directory.

Requires PyMuPDF only for import. The saved lightweight geometry is sufficient
for generation/build; PDF, source graphics and inspection renders stay local.
"""
import argparse
import hashlib
import json
import math
from pathlib import Path
from shapely import set_precision
from shapely.geometry import Polygon, box
from shapely.ops import unary_union

ROOM_COLORS={(0.439,.510,.753),(.584,.769,.855),(.420,.478,.635),(.576,.639,.784),
             (.949,.890,.580),(.922,.855,.086),(1.,.886,.459),(.894,.753,.631),(1.,.780,.345)}

def paths(items):
    current=[];result=[]
    def flush():
        nonlocal current
        if len(current)>=3:
            polygon=Polygon(current)
            if not polygon.is_valid:polygon=polygon.buffer(0)
            if polygon.geom_type=='Polygon' and polygon.area>2:result.append(polygon)
        current=[]
    for item in items:
        if item[0]=='re':
            flush();result.append(box(*item[1]));continue
        if item[0]=='qu':
            flush();q=item[1];result.append(Polygon([q[0],q[1],q[3],q[2]]));continue
        if item[0]=='l':
            a,b=item[1:]
            if current and math.dist(current[-1],a)>.1:flush()
            if not current:current=[a]
            current.append(b)
        elif item[0]=='c':
            a,b,c,d=item[1:]
            if current and math.dist(current[-1],a)>.1:flush()
            if not current:current=[a]
            for step in range(1,9):
                t=step/8
                current.append([(1-t)**3*a[k]+3*(1-t)**2*t*b[k]+3*(1-t)*t*t*c[k]+t**3*d[k] for k in range(2)])
    flush();return result

def polygons(geometry):
    if geometry.is_empty:return []
    if geometry.geom_type=='Polygon':return [geometry]
    if not hasattr(geometry,'geoms'):return []
    return [p for g in geometry.geoms for p in polygons(g)]

def import_pdf(pdf,output):
    import pymupdf
    with pymupdf.open(pdf) as document:
        if len(document)!=1:raise ValueError('Expected the supplied single-page directory')
        drawings=document[0].get_drawings()
    # This directory uses one connected black outline, color blocks, then the
    # internal division layer. Indices identify layers of this exact source PDF.
    outline=Polygon(paths(drawings[191]['items'])[0].exterior).simplify(.4)
    outline=set_precision(outline,.1)
    blocks=[]
    for i,drawing in enumerate(drawings):
        fill=drawing.get('fill')
        if not fill or tuple(round(v,3) for v in fill) not in ROOM_COLORS:continue
        if drawing['rect'].y0<40 or drawing['rect'].y1>1050 or (i>315 and i!=464):continue
        for j,p in enumerate(paths(drawing['items'])):
            if p.area>20:blocks.append((f'K-{i}-{j}',set_precision(p.intersection(outline),.1)))
    walls=unary_union([p for i,d in enumerate(drawings)
                      if (i==191 or 321<=i<=463) and d.get('fill') and max(d['fill'])<.2
                      for p in paths(d['items'])]).buffer(1,join_style='mitre')
    walls=set_precision(walls,.1)
    parcels=[];painted=Polygon()
    for source,block in reversed(blocks):
        # Honor later PDF overlays (notably the unit above the west future-major).
        block=set_precision(block.difference(painted),.1)
        painted=painted.union(block)
        if block.is_empty:continue
        if source=='K-188-0':continue # former unlabelled counter becomes information service
        cores=sorted([p for p in polygons(block.difference(walls)) if p.area>100],
                     key=lambda p:(round(p.centroid.y,2),round(p.centroid.x,2)))
        if not cores:raise ValueError('No retail core: '+source)
        recovered=[];remaining=block
        # Restore the sub-pixel stroke bands to adjoining units. This preserves
        # actual source partitions; it does not generate new frontage divisions.
        for core in cores:
            grown=set_precision(core.buffer(2,join_style='mitre').intersection(remaining),.1)
            pieces=polygons(grown)
            parcel=max(pieces,key=lambda p:p.area)
            recovered.append(parcel);remaining=set_precision(remaining.difference(parcel),.1)
        for gap in polygons(remaining):
            owner=max(range(len(recovered)),key=lambda k:recovered[k].boundary.intersection(gap.boundary).length)
            merged=set_precision(recovered[owner].union(gap),.1)
            if merged.geom_type!='Polygon':raise ValueError('Disconnected restored wall '+source)
            recovered[owner]=merged
        for index,p in enumerate(recovered):
            if p.interiors:raise ValueError('Unexpected hole '+source)
            parcels.append(dict(sourceId=f'{source}-{index}',vertices=list(p.exterior.coords)[:-1]))
    # Three paired frontages become larger combined tenancies. Keep the source
    # perimeter/circulation and all other source partitions, with exactly 180 IDs.
    for prefix in ('K-192-0-','K-227-0-','K-291-0-'):
        choices=[]
        for i,a in enumerate(parcels):
            if not a['sourceId'].startswith(prefix):continue
            pa=Polygon(a['vertices'])
            for j,b in enumerate(parcels[i+1:],i+1):
                if not b['sourceId'].startswith(prefix):continue
                pb=Polygon(b['vertices'])
                if pa.boundary.intersection(pb.boundary).length>4:
                    merged=pa.union(pb)
                    if merged.geom_type=='Polygon' and not merged.interiors:
                        choices.append((merged.area,i,j,merged))
        if not choices:raise ValueError('No adjacent pair in '+prefix)
        _,i,j,merged=min(choices,key=lambda item:item[:3])
        combined=dict(sourceId=parcels[i]['sourceId']+'+'+parcels[j]['sourceId'],
                      vertices=list(merged.exterior.coords)[:-1])
        parcels.pop(j);parcels.pop(i);parcels.append(combined)
    parcels.sort(key=lambda u:u['sourceId'])
    if len(parcels)!=180:raise ValueError(f'Expected 180 retail parcels, got {len(parcels)}')
    occupied=Polygon()
    for parcel in parcels:
        # Resolve tiny crossings introduced by PDF stroke snapping once globally.
        # No precision-grid rounding after this shared-edge operation.
        p=Polygon(parcel['vertices']).difference(occupied)
        if p.geom_type!='Polygon' or p.interiors:raise ValueError('Invalid final parcel '+parcel['sourceId'])
        parcel['vertices']=list(p.exterior.coords)[:-1]
        occupied=occupied.union(p)
    result=dict(source='Student-supplied Katy Mills directory, labelled 11/07',
                sourceFile='katy mills.pdf',sha256=hashlib.sha256(pdf.read_bytes()).hexdigest(),
                note='Geometry only. Tenant data, category colors, typography and UI remain Florea.',
                sourceBounds=list(outline.bounds),outline=list(outline.exterior.coords)[:-1],parcels=parcels)
    output.write_text(json.dumps(result,ensure_ascii=False,indent=2)+'\n',encoding='utf8')
    print('Imported',len(parcels),'source retail units into',output)

if __name__=='__main__':
    parser=argparse.ArgumentParser();parser.add_argument('pdf',type=Path)
    parser.add_argument('--output',type=Path,default=Path(__file__).with_name('katy_geometry.json'))
    args=parser.parse_args();import_pdf(args.pdf,args.output)
