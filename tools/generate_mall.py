"""Generate the reviewed mall assets; GIS is used offline, never in Android."""
import json
import math
from collections import Counter
from pathlib import Path

from shapely import constrained_delaunay_triangles
from shapely.geometry import Polygon,Point
from shapely.ops import unary_union, polylabel
from floor_plan import build_geometry,shape,LOOP,directory_details,SOURCE
from mall_geometry import rectangle

ROOT=Path(__file__).resolve().parents[1]
DATA=ROOT/"app/src/main/assets/data"
CATEGORIES=[
    ("FASHION_SPORTS","Fashion & Sports",45,"#CBBDD6"),
    ("FOOD_BEVERAGE","Food & Beverage",42,"#DFC5A6"),
    ("BEAUTY_WELLNESS","Beauty & Wellness",20,"#DEC0CD"),
    ("JEWELRY_ACCESSORIES","Jewelry & Accessories",18,"#DDCEA1"),
    ("HOME_LIFESTYLE","Home & Lifestyle",25,"#BFCEB0"),
    ("TECHNOLOGY","Technology",12,"#B8CDD6"),
    ("ENTERTAINMENT","Entertainment",8,"#B6ACC7"),
    ("SERVICES_SPECIALTY","Services & Specialty",10,"#C1C5BD"),
]
PREFERENCES={
    "A":["FASHION_SPORTS","JEWELRY_ACCESSORIES","BEAUTY_WELLNESS"],
    "B":["FASHION_SPORTS","ENTERTAINMENT","SERVICES_SPECIALTY","HOME_LIFESTYLE"],
    "C":["BEAUTY_WELLNESS","JEWELRY_ACCESSORIES","FASHION_SPORTS","SERVICES_SPECIALTY"],
    "D":["TECHNOLOGY","HOME_LIFESTYLE","FASHION_SPORTS","ENTERTAINMENT"],
    "E":["HOME_LIFESTYLE","SERVICES_SPECIALTY","ENTERTAINMENT","FASHION_SPORTS"],
    "F":["FOOD_BEVERAGE","FOOD_BEVERAGE","BEAUTY_WELLNESS"],
}


def frontage(polygon,public,walkways,obstacles):
    points=list(polygon.exterior.coords)
    edges=sorted(zip(points,points[1:]),key=lambda pair:-math.dist(*pair))
    for a,b in edges:
        length=math.dist(a,b)
        if length<12:continue
        cx,cy=(a[0]+b[0])/2,(a[1]+b[1])/2
        if public.distance(Point(cx,cy))>0.001:continue
        dx,dy=(b[0]-a[0])/length,(b[1]-a[1])/length
        for sign in (1,-1):
            access=Point(cx-dy*5*sign,cy+dx*5*sign)
            if not public.covers(access) or polygon.covers(access):continue
            if any(p.covers(access) for p in obstacles):continue
            walkway_id=next((i for i,w in walkways if w.covers(access) or w.distance(access)<0.0001),None)
            if walkway_id is None:continue
            half=min(12,length/4)
            return dict(segment=[[cx-dx*half,cy-dy*half],[cx+dx*half,cy+dy*half]],
                        accessPoint=list(access.coords[0]),walkwayId=walkway_id)
    raise ValueError("No public frontage for parcel "+str(polygon.bounds))


def generate():
    floor,public,garden,blocks,lots=build_geometry()
    catalog=json.loads((ROOT/"tools/tenant_catalog.json").read_text(encoding="utf-8"))["stores"]
    pool={s["name"]:dict(s) for s in catalog}
    assigned=[]
    # Anchors have deliberate destinations around the loop; other large-format
    # tenants receive larger parcels instead of arbitrary narrow slivers.
    for lot in lots:
        if lot["anchor"]:
            assigned.append((lot,pool.pop(lot["anchor"])))
    regular=sorted([lot for lot in lots if lot["kind"]=="SHOP"],key=lambda l:-l["polygon"].area)
    large=["Timezone","tiNiWorld","Decathlon","MINISO","JYSK","Nitori","Index Living Mall",
           "BAYA","MyKingdom","LEGO","Watsons","Guardian","GoGi House","Haidilao","Manwah"]
    for name in large:
        # Large-format destinations get large source footprints before zoning;
        # a restaurant is not squeezed into a tiny Food Court counter by category.
        assigned.append((regular.pop(0),pool.pop(name)))
    # Dining terraces get food operators before the remaining mixed galleries.
    ordered=sorted(regular,key=lambda lot:(lot["zoneId"]!="F",lot["polygon"].centroid.y,lot["polygon"].centroid.x))
    for index,lot in enumerate(ordered):
        prefs=PREFERENCES[lot["zoneId"]]
        if lot["zoneId"]!="F":
            offset=index%len(prefs);prefs=prefs[offset:]+prefs[:offset]
        category=next((c for c in prefs if any(s["category"]==c for s in pool.values())),None)
        tenant=next((s for s in pool.values() if s["category"]==category),next(iter(pool.values())))
        assigned.append((lot,pool.pop(tenant["name"])))
    assert not pool and len(assigned)==180

    zones,facilities,decorations=directory_details(public,garden)
    from mall_geometry import vertices
    furniture=[Polygon(vertices(d['geometry'])) for d in decorations if 'geometry' in d]
    public=public.difference(unary_union(furniture)).simplify(0,preserve_topology=True)
    # Hole-free convex pieces: plain Canvas Paths, with no GIS operations in app.
    triangles=list(constrained_delaunay_triangles(public).geoms)
    triangles=sorted(triangles,key=lambda g:(round(g.centroid.y,5),round(g.centroid.x,5)))
    walkways=[(f"PUBLIC-{i:03d}",g) for i,g in enumerate(triangles) if g.area>0.001]
    store_polys=[];stores=[]
    for lot,tenant in assigned:
        geometry=shape(lot["polygon"])
        from mall_geometry import vertices
        polygon=Polygon(vertices(geometry))
        store_polys.append((lot,tenant,geometry,polygon))
    obstacles=[p for _,_,_,p in store_polys]
    for lot,tenant,geometry,polygon in store_polys:
        label=polylabel(polygon,tolerance=0.5)
        radius=label.distance(polygon.boundary)
        tenant.update(zoneId=lot["zoneId"],kind=lot["kind"],blockId=lot["blockId"],geometry=geometry,
                      labelPoint=list(label.coords[0]),labelRadius=radius,
                      shapeStyle="rectangle" if geometry["type"]=="rectangle" else "source-polygon",
                      templateParcel=lot['sourceId'],
                      frontage=frontage(polygon,public,walkways,obstacles))
        cx,cy=tenant["labelPoint"]
        offset=min(radius*.65,26)
        tenant["statusPoint"]=[cx+offset,cy-offset]
        if tenant["kind"]=="KIOSK":
            tenant["statusPoint"]=[cx,polygon.bounds[1]+6]
        stores.append(tenant)
    stores.sort(key=lambda s:s["id"])
    layout=dict(schemaVersion=1,layoutRevision=4,layoutSource=dict(name=SOURCE["source"],sha256=SOURCE["sha256"],geometryOnly=True),floorId="G",name="Floréa — Shopping Gallery",
                disclaimer="Fictional mall. All locations, hours and operating states are mock data.",
                worldBounds=rectangle(0,0,3000,1280),outline=shape(floor),
                categories=[dict(id=i,name=n,expectedCount=c,color=color) for i,n,c,color in CATEGORIES],
                walkways=[dict(id=i,geometry=shape(g)) for i,g in walkways],
                gardens=[dict(id="GARDEN",name="Garden Court",geometry=shape(garden))],
                decorations=decorations,
                circulation=dict(mainLoop=[list(p) for p in LOOP],
                                 mainWidth=40,secondaryWidthRange=[8,60]),
                blocks=[dict(id=lots[i]['blockId'],geometry=shape(g)) for i,g in enumerate(blocks)])
    DATA.mkdir(parents=True,exist_ok=True)
    for filename,value in {"mall_layout":layout,"stores":dict(schemaVersion=1,stores=stores),
                           "zones":dict(schemaVersion=1,zones=[dict(id=i,name=n,labelPoint=p) for i,n,p in zones]),
                           "facilities":dict(schemaVersion=1,facilities=facilities)}.items():
        (DATA/f"{filename}.json").write_text(json.dumps(value,ensure_ascii=False,indent=2)+"\n",encoding="utf-8")
    from preview_mall import render
    render()
    print("Generated revision 4 (Katy Mills):",len(stores),"stores,",len(blocks),"imported retail parcels,",len(walkways),"public path pieces")
    print("Category counts:",dict(Counter(s["category"] for s in stores)))


if __name__=="__main__":
    generate()
