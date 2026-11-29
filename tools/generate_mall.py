"""Generate the reviewed mall assets; GIS is used offline, never in Android."""
import json
import math
from collections import Counter
from pathlib import Path

from shapely import constrained_delaunay_triangles
from shapely.geometry import Polygon,Point
from shapely.ops import unary_union, polylabel
from floor_plan import build_geometry,shape,LOOP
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
KIOSK_NAMES=["KOI Thé","Shuyi","Garden Gelato","Verdant Tea Bar","The Alley","Ding Tea",
             "Casio","Garmin","Anker","Gallery Gifts","Art Paper Club"]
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
    kiosks=[lot for lot in lots if lot["kind"]=="KIOSK"]
    for lot,name in zip(kiosks,KIOSK_NAMES):
        assigned.append((lot,pool.pop(name)))
    regular=sorted([lot for lot in lots if lot["kind"]=="SHOP"],key=lambda l:-l["polygon"].area)
    large=["Timezone","tiNiWorld","Decathlon","MINISO","JYSK","Nitori","Index Living Mall",
           "BAYA","MyKingdom","LEGO","Watsons","Guardian","GoGi House","Haidilao","Manwah"]
    for name in large:
        tenant=pool[name]
        candidates=[i for i,lot in enumerate(regular) if tenant["category"] in PREFERENCES[lot["zoneId"]]]
        i=candidates[0] if candidates else 0
        assigned.append((regular.pop(i),pool.pop(name)))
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

    # Dining furniture is allocated space too, and excluded from traversable area.
    table_centres=[(2120,620),(2250,620),(2120,740),(2250,740),(2180,840)]
    decorations=[dict(type="FOUNTAIN",position=[1530,1170],radius=22),
                 dict(type="TREE",position=[1505,1220],radius=12),
                 dict(type="TREE",position=[1560,1220],radius=12)]
    furniture=[]
    for x,y in table_centres:
        g=Polygon([(x-22,y-22),(x+22,y-22),(x+22,y+22),(x-22,y+22)])
        assert public.covers(g),g.bounds
        assert not any(l["polygon"].intersects(g) for l in kiosks)
        furniture.append(g)
        decorations.append(dict(type="DINING_TABLE",position=[x,y],geometry=shape(g)))
    for x,y in [(750,350),(2720,1605)]:
        g=Polygon([(x-20,y-6),(x+20,y-6),(x+20,y+6),(x-20,y+6)])
        assert public.covers(g)
        furniture.append(g)
        decorations.append(dict(type="SEATING",position=[x,y],geometry=shape(g)))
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
                      shapeStyle="rectangle" if geometry["type"]=="rectangle" else
                                 "fitted-corner" if polygon.convex_hull.area-polygon.area>0.1 else "frontage-polygon",
                      frontage=frontage(polygon,public,walkways,obstacles))
        cx,cy=tenant["labelPoint"]
        offset=min(radius*.65,26)
        tenant["statusPoint"]=[cx+offset,cy-offset]
        if tenant["kind"]=="KIOSK":
            tenant["statusPoint"]=[cx,polygon.bounds[1]+6]
        stores.append(tenant)
    stores.sort(key=lambda s:s["id"])
    zones=[("A","North Arcade",[1600,380]),("B","West Mews",[800,740]),
           ("C","Garden Court",[1530,1275]),("D","East Gallery",[2550,990]),
           ("E","South Gallery",[1710,1550]),("F","Dining Terrace",[2200,905])]
    facilities=[]
    for i,t,name,p in [("ENTRY-N","ENTRANCE","North entrance",[1250,90]),
                       ("ENTRY-S","ENTRANCE","South entrance",[1900,1910]),
                       ("ENTRY-W","ENTRANCE","West entrance",[90,740]),
                       ("ENTRY-E","ENTRANCE","East entrance",[2910,990]),
                       ("ENTRY-SW","ENTRANCE","Southwest entrance",[450,1910]),
                       ("ENTRY-NE","ENTRANCE","Northeast entrance",[2150,90]),
                       ("WC-W","RESTROOM","West restrooms",[450,1170]),
                       ("WC-E","RESTROOM","East restrooms",[2550,680]),
                       ("INFO","INFORMATION","Information desk",[1360,1000]),
                       ("ATM-N","ATM","North ATM",[1250,240]),
                       ("ATM-S","ATM","South ATM",[1900,1810]),
                       ("REST","REST_AREA","Garden seating",[1440,1080]),
                       ("LOBBY-NW","REST_AREA","Northwest anchor foyer",[715,325]),
                       ("LOBBY-SE","REST_AREA","Southeast anchor foyer",[2680,1570])]:
        assert public.covers(Point(p)),(i,p)
        assert not any(poly.covers(Point(p)) for poly in obstacles),(i,"inside a store")
        facilities.append(dict(id=i,type=t,name=name,position=p,**({"accessPoint":p} if t=="ENTRANCE" else {})))
    layout=dict(schemaVersion=1,layoutRevision=3,floorId="G",name="Floréa — Shopping Gallery",
                disclaimer="Fictional mall. All locations, hours and operating states are mock data.",
                worldBounds=rectangle(0,0,3000,2000),outline=shape(floor),
                categories=[dict(id=i,name=n,expectedCount=c,color=color) for i,n,c,color in CATEGORIES],
                walkways=[dict(id=i,geometry=shape(g)) for i,g in walkways],
                gardens=[dict(id="GARDEN",name="Garden Court",geometry=shape(garden))],
                decorations=decorations,
                circulation=dict(mainLoop=[list(p) for p in LOOP],
                                 mainWidth=120,secondaryWidthRange=[70,100]),
                blocks=[dict(id=f"BLOCK-{i:02d}",geometry=shape(g)) for i,g in enumerate(blocks)])
    DATA.mkdir(parents=True,exist_ok=True)
    for filename,value in {"mall_layout":layout,"stores":dict(schemaVersion=1,stores=stores),
                           "zones":dict(schemaVersion=1,zones=[dict(id=i,name=n,labelPoint=p) for i,n,p in zones]),
                           "facilities":dict(schemaVersion=1,facilities=facilities)}.items():
        (DATA/f"{filename}.json").write_text(json.dumps(value,ensure_ascii=False,indent=2)+"\n",encoding="utf-8")
    from preview_mall import render
    render()
    print("Generated revision 3:",len(stores),"stores,",len(blocks),"authored retail blocks,",len(walkways),"public path pieces")
    print("Category counts:",dict(Counter(s["category"] for s in stores)))


if __name__=="__main__":
    generate()
