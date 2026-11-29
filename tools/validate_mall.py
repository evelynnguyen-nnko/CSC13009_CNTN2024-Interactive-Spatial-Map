"""Validate saved Android geometry, including concave corner units and full coverage.

Uses Shapely offline only. Grid connectivity is not a building-code certification.
"""
import hashlib
import json
import math
from collections import Counter,deque
from pathlib import Path

from shapely import contains_xy
from shapely.geometry import Polygon,Point,LineString
from shapely.ops import unary_union
from mall_geometry import vertices

ROOT=Path(__file__).resolve().parents[1]
DATA=ROOT/"app/src/main/assets/data"
EXPECTED=dict(FASHION_SPORTS=45,FOOD_BEVERAGE=42,BEAUTY_WELLNESS=20,
              JEWELRY_ACCESSORIES=18,HOME_LIFESTYLE=25,TECHNOLOGY=12,
              ENTERTAINMENT=8,SERVICES_SPECIALTY=10)
STEP=10
# Source vertices are rounded to 5 decimals. These are sub-pixel construction
# tolerances, never permission for visible gaps, overlaps or invented cutouts.
AREA_TOL=0.05
DIST_TOL=0.0001


def polygon(geometry):
    return Polygon(vertices(geometry))


def load_bundle():
    return [json.loads((DATA/f"{name}.json").read_text(encoding="utf-8"))
            for name in ("mall_layout","stores","zones","facilities")]


def connected_grid(public,obstacles,bounds,seed):
    x0,y0,x1,y1=bounds
    samples=[(x//STEP,y//STEP,x+STEP/2,y+STEP/2)
             for x in range(int(x0),int(x1),STEP) for y in range(int(y0),int(y1),STEP)]
    traversable=public.difference(unary_union(obstacles))
    included=contains_xy(traversable,[s[2] for s in samples],[s[3] for s in samples])
    cells={(x,y) for (x,y,_,_),yes in zip(samples,included) if yes}
    reached=set()
    if seed in cells:
        reached.add(seed);queue=deque([seed])
        while queue:
            x,y=queue.popleft()
            for neighbour in ((x-1,y),(x+1,y),(x,y-1),(x,y+1)):
                if neighbour in cells and neighbour not in reached:
                    reached.add(neighbour);queue.append(neighbour)
    return cells,reached


def connected_public_region(traversable,seed):
    # Exact topology is authoritative for narrow/diagonal source corridors.
    # Bridge only 1e-4-unit export rounding seams, never a real passage or wall.
    snapped=traversable.buffer(DIST_TOL)
    parts=list(snapped.geoms) if snapped.geom_type=='MultiPolygon' else [snapped]
    significant=[p for p in parts if p.area>AREA_TOL]
    region=next((p for p in significant if p.distance(Point(seed))<=DIST_TOL),Polygon())
    return region,len(significant)


def validate(bundle):
    layout,sd,zd,fd=bundle
    stores,zones,facilities=sd["stores"],zd["zones"],fd["facilities"]
    errors=[]
    def check(condition,message):
        if not condition:errors.append(message)
    check(all(d.get("schemaVersion")==1 for d in bundle),"schemaVersion must be 1")
    check(len(stores)==180,"Expected exactly 180 stores")
    for name,items in (("store",stores),("zone",zones),("facility",facilities),("walkway",layout["walkways"])):
        ids=[s.get("id") for s in items]
        check(None not in ids and len(ids)==len(set(ids)),f"Invalid/duplicate {name} ID")
    check(dict(Counter(s.get("category") for s in stores))==EXPECTED,"Category counts differ from brief")
    check({c["id"]:c["expectedCount"] for c in layout["categories"]}==EXPECTED,"Category metadata differs from brief")
    check(len({s.get("name","").casefold() for s in stores})==len(stores),"Duplicate store name")
    required={"id","name","category","zoneId","floorId","status","openingHours","description", "kind",
              "geometry","frontage","labelPoint","statusPoint","nameOrigin","referenceIds","shapeStyle","blockId"}
    zone_ids={z["id"] for z in zones}
    block_ids={b["id"] for b in layout.get("blocks",[])}
    polys={}
    for s in stores:
        sid=s.get("id","?")
        check(required<=s.keys(),f"Missing store fields: {sid}")
        if not required<=s.keys():continue
        check(s["zoneId"] in zone_ids,f"Invalid zone: {sid}")
        check(s["kind"]=="KIOSK" or s["blockId"] in block_ids,f"Invalid retail block: {sid}")
        check(s["floorId"]==layout["floorId"]=="G",f"Invalid floor: {sid}")
        check(s["status"] in ("OPEN","CLOSED","UNAVAILABLE"),f"Invalid status: {sid}")
        check(s["kind"] in ("ANCHOR","SHOP","KIOSK"),f"Invalid kind: {sid}")
        check(s["nameOrigin"] in ("REAL_BRAND","FICTIONAL"),f"Invalid name origin: {sid}")
        check(set(s["referenceIds"])<={"aeon-bt","aeon-tp","aeon-directory"},f"Invalid reference: {sid}")
        check(all(isinstance(s[k],str) and s[k].strip() for k in ("name","openingHours","description")),f"Empty metadata: {sid}")
        geometry=s["geometry"]
        points=vertices(geometry)
        check(geometry["type"] in ("rectangle","polygon") and 3<=len(points)<=32,f"Invalid/overcomplicated geometry: {sid}")
        check(all(len(p)==2 and all(isinstance(v,(float,int)) and math.isfinite(v) for v in p) for p in points),f"Nonfinite geometry: {sid}")
        p=polygon(geometry);polys[sid]=p
        check(p.is_valid and p.area>0,f"Invalid store geometry: {sid}")
    if errors:return errors,{}
    floor,world=polygon(layout["outline"]),polygon(layout["worldBounds"])
    check(floor.is_valid and world.covers(floor),"Invalid/outside mall outline")
    walks={w["id"]:polygon(w["geometry"]) for w in layout["walkways"]}
    gardens=[polygon(g["geometry"]) for g in layout["gardens"]]
    furniture=[polygon(d["geometry"]) for d in layout["decorations"] if "geometry" in d]
    for i,g in walks.items():
        check(g.is_valid and g.area>0,f"Invalid walkway: {i}")
        check(g.difference(floor).area<AREA_TOL,f"Walkway outside mall: {i}")
    public=unary_union(list(walks.values()))
    fixed=unary_union(gardens+furniture)
    check(public.intersection(fixed).area<AREA_TOL,"Garden/furniture blocks exported walkway")
    for s in stores:
        sid=s["id"];p=polys[sid]
        check(p.difference(floor).area<AREA_TOL,f"Store outside mall: {sid}")
        check(p.covers(Point(s["labelPoint"])),f"Label outside shape: {sid}")
        check(p.covers(Point(s["statusPoint"])),f"Status marker outside shape: {sid}")
        check(p.intersection(fixed).area<AREA_TOL,f"Store overlaps garden/furniture: {sid}")
        if s["kind"]=="KIOSK":
            check(p.difference(public).area<AREA_TOL,f"Kiosk outside public walkway: {sid}")
        else:
            check(p.intersection(public).area<AREA_TOL,f"Store blocks public walkway: {sid}")
        frontage=s["frontage"]
        segment=frontage.get("segment",[]);access=Point(frontage["accessPoint"])
        check(len(segment)==2,f"Invalid frontage segment: {sid}")
        if len(segment)==2:
            door=LineString(segment)
            check(door.length>1 and door.difference(p.boundary.buffer(DIST_TOL)).length<DIST_TOL,
                  f"Door not on actual shape edge: {sid}")
            check(door.interpolate(.5,normalized=True).distance(access)<=6,f"Access too far from door: {sid}")
        walkway=walks.get(frontage.get("walkwayId"))
        check(walkway is not None,f"Invalid frontage walkway: {sid}")
        if walkway is not None:
            check(walkway.distance(access)<DIST_TOL,f"Access outside assigned walkway: {sid}")
        check(public.distance(access)<DIST_TOL,f"Access outside public space: {sid}")
        check(not any(g.covers(access) for g in polys.values()),f"Frontage access obstructed: {sid}")
    for i,s in enumerate(stores):
        for t in stores[i+1:]:
            if polys[s["id"]].intersection(polys[t["id"]]).area>AREA_TOL:
                errors.append(f"Stores overlap: {s['id']} / {t['id']}")
    allocated=unary_union([polys[s["id"]] for s in stores if s["kind"]!="KIOSK"]+[public,fixed])
    unallocated=floor.difference(allocated).area
    check(unallocated<2,"Unallocated gaps/corner cutouts in floor")
    check(allocated.difference(floor).area<2,"Allocated geometry outside floor")
    for z in zones:
        check(floor.covers(Point(z["labelPoint"])),f"Zone label outside mall: {z['id']}")
    for f in facilities:
        point=Point(f["position"])
        check(public.covers(point),f"Facility outside public space: {f['id']}")
        check(not any(p.covers(point) for p in polys.values()),f"Facility inside store: {f['id']}")
    check(sum(s["kind"]=="ANCHOR" for s in stores)==5,"Expected 5 anchors")
    check(len({s["status"] for s in stores})==3,"Expected 3 base operating states")
    if errors:return errors,{}
    entrances=[f for f in facilities if f["type"]=="ENTRANCE"]
    cell=lambda point:(math.floor(point[0]/STEP),math.floor(point[1]/STEP))
    cells,reached=connected_grid(public,[polys[s["id"]] for s in stores if s["kind"]=="KIOSK"],
                                 world.bounds,cell(entrances[0]["accessPoint"]))
    traversable=public.difference(unary_union([polys[s["id"]] for s in stores if s["kind"]=="KIOSK"]))
    region,components=connected_public_region(traversable,entrances[0]['accessPoint'])
    check(components==1,"Disconnected public walkway geometry")
    for s in stores:
        check(region.distance(Point(s['frontage']['accessPoint']))<=DIST_TOL,f"Unreachable storefront: {s['id']}")
    for f in entrances:
        check(region.distance(Point(f['accessPoint']))<=DIST_TOL,f"Unreachable entrance: {f['id']}")
    normal=[polys[s["id"]] for s in stores if s["kind"]=="SHOP"]
    ratios=[]
    for p in normal:
        points=list(p.minimum_rotated_rectangle.exterior.coords)
        a,b=math.dist(points[0],points[1]),math.dist(points[1],points[2])
        ratios.append(max(a,b)/min(a,b))
    return errors,dict(total=len(stores),categories=dict(Counter(s["category"] for s in stores)),
                       shapes=dict(Counter(s["shapeStyle"] for s in stores)),
                       kinds=dict(Counter(s["kind"] for s in stores)),states=dict(Counter(s["status"] for s in stores)),
                       nameOrigins=dict(Counter(s["nameOrigin"] for s in stores)),
                       walkableCells=len(cells),reachableCells=len(reached),gridStep=STEP,
                       connectedPublicComponents=components,reachableStorefronts=len(stores) if not errors else None,
                       unallocatedArea=round(unallocated,5),gardenArea=round(sum(g.area for g in gardens)),
                       shopAreaMin=round(min(g.area for g in normal)),shopAreaMax=round(max(g.area for g in normal)),
                       shopsAspectOver3=sum(r>3 for r in ratios),maxStoreVertices=max(len(vertices(s["geometry"])) for s in stores))


def main():
    revision='?'
    try:
        bundle=load_bundle();revision=bundle[0].get('layoutRevision','?')
        errors,stats=validate(bundle)
    except (KeyError,ValueError,TypeError,OSError) as error:errors,stats=[str(error)],{}
    lines=[f"# Kiểm tra mặt bằng — revision {revision}","",f"**{'FAIL' if errors else 'PASS'}** — `python tools/validate_mall.py`.",""]
    if errors:lines += [f"- {error}" for error in errors]
    else:
        lines += ["Kiểm tra trực tiếp 4 JSON assets; không phải test Canvas/gesture Android.","",
                  "| Hạng mục | Kết quả |","|---|---|",f"| Stores / kinds | {stats['total']} / {stats['kinds']} |",
                  f"| Category counts | {stats['categories']} |",f"| Base states | {stats['states']} |",
                  "| ID/fields/zone/block/floor/source references | Hợp lệ |",
                  f"| Shape | {stats['shapes']}; tối đa {stats['maxStoreVertices']} đỉnh; nhãn/marker trong shape |",
                  "| Overlap / outside / shop chặn corridor | Không có vượt tolerance làm tròn tọa độ |",
                  f"| Khoảng hở chưa phân bổ | {stats['unallocatedArea']} world units²; tolerance tổng <2 world units² |",
                  "| Frontage | Cửa trên biên shape thật; accessPoint trong public Path, không bị gian khác chắn |",
                  f"| Connectivity chính xác | {stats['connectedPublicComponents']} thành phần public; {stats['reachableStorefronts']}/180 storefront và mọi entrance cùng mạng lối đi |",
                  f"| Grid tham khảo | {stats['reachableCells']}/{stats['walkableCells']} ô, bước {STEP}; grid 4 hướng bỏ sót một số đoạn chéo/hẹp, không dùng để kết luận topology |",
                  f"| SHOP diện tích min–max | {stats['shopAreaMin']}–{stats['shopAreaMax']} world units² |",
                  f"| SHOP có tỷ lệ dài/ngắn >3 | {stats['shopsAspectOver3']} / {stats['kinds']['SHOP']}; đo minimum rotated rectangle |",
                  f"| Garden Court | {stats['gardenArea']} world units² |","",
                  "## Phạm vi kiểm tra","",
                  "Exact polygon intersection dùng cho overlap, bounds và phủ kín floor: không chừa các góc vát trang trí trống. Tolerance từng giao diện tích 0,05 world units²; tọa độ xuất 5 chữ số thập phân. Public Paths đã trừ garden và footprint bàn/ghế; grid connectivity tiếp tục trừ kiosk.","",
                  "Topology public dùng union polygon chính xác với tolerance 1e-4 world unit để ghép sai số export; mọi accessPoint phải thuộc thành phần nối entrance. Grid chỉ là số liệu tham khảo; cả hai không phải chứng nhận clearance/accessibility công trình. WC/ATM là ký hiệu directory. Kết quả gesture Android ghi riêng trong docs/testing/katy-layout-android.txt.","",
                  "SVG/PNG/HTML đều đọc cùng JSON, nằm trong artifacts/previews được Git bỏ qua. Geometry lấy từ mẫu Katy Mills sinh viên cung cấp, tenant và style Floréa giữ nguyên. Tên đầy đủ ở tooltip SVG/bảng HTML. GIS chỉ chạy offline; APK không cần Python/Shapely/PDF.","",
                  "## SHA-256 dữ liệu đã kiểm tra","","```text"]
        lines += [f"{hashlib.sha256(p.read_bytes()).hexdigest()}  {p.name}" for p in sorted(DATA.glob("*.json"))]
        lines += ["```"]
    (ROOT/"docs/data-validation.md").write_text("\n".join(lines).rstrip()+"\n",encoding="utf-8")
    print(json.dumps(dict(result="FAIL" if errors else "PASS",errors=errors,**stats),ensure_ascii=False,indent=2))
    raise SystemExit(1 if errors else 0)


if __name__=="__main__":main()
