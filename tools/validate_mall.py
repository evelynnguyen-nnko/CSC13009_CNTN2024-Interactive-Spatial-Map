"""Independent checks of the saved Android assets; exits nonzero for invalid data.

Connectivity is a conservative 10-world-unit grid check, not an architectural
clearance/accessibility certification or a runtime routing implementation.
"""
import hashlib
import json
import math
from collections import Counter, deque
from pathlib import Path

from mall_geometry import (EPS, area, bounds, contains, convex_overlap, cross,
                           on_segment, segments_intersect, vertices)

ROOT = Path(__file__).resolve().parents[1]
DATA = ROOT / "app/src/main/assets/data"
EXPECTED = dict(FASHION_SPORTS=45,FOOD_BEVERAGE=42,BEAUTY_WELLNESS=20,
                JEWELRY_ACCESSORIES=18,HOME_LIFESTYLE=25,TECHNOLOGY=12,
                ENTERTAINMENT=8,SERVICES_SPECIALTY=10)
STEP = 10


def valid_shape(shape, convex=False):
    if shape.get("type") not in ("rectangle","polygon"):
        return False
    if shape["type"]=="rectangle":
        if any(not isinstance(shape.get(k),(int,float)) or not math.isfinite(shape[k])
               for k in ("x","y","width","height")):
            return False
        return shape["width"]>0 and shape["height"]>0
    points=shape.get("vertices",[])
    if len(points)<3 or any(len(p)!=2 or any(not isinstance(n,(int,float)) or not math.isfinite(n)
                                            for n in p) for p in points):
        return False
    if len(set(map(tuple,points)))!=len(points) or area(shape)<=EPS:
        return False
    edges=list(zip(points,points[1:]+points[:1]))
    for i,(a,b) in enumerate(edges):
        for j,(c,d) in enumerate(edges):
            if j<=i+1 or (i==0 and j==len(edges)-1):
                continue
            if segments_intersect(a,b,c,d):
                return False
    turns=[cross(points[i-1],points[i],points[(i+1)%len(points)]) for i in range(len(points))]
    return not convex or all(t>=-EPS for t in turns) or all(t<=EPS for t in turns)


def contained(inner,outer):
    """Check each edge interval against a possibly concave outer polygon."""
    ps,qs=vertices(inner),vertices(outer)
    if not all(contains(outer,p) for p in ps):
        return False
    for a,b in zip(ps,ps[1:]+ps[:1]):
        dx,dy=b[0]-a[0],b[1]-a[1]
        cuts=[0.0,1.0]
        for c,d in zip(qs,qs[1:]+qs[:1]):
            ex,ey=d[0]-c[0],d[1]-c[1]
            denom=dx*ey-dy*ex
            if abs(denom)>EPS:
                t=((c[0]-a[0])*ey-(c[1]-a[1])*ex)/denom
                u=((c[0]-a[0])*dy-(c[1]-a[1])*dx)/denom
                if -EPS<=t<=1+EPS and -EPS<=u<=1+EPS:
                    cuts.append(min(1,max(0,t)))
        cuts=sorted(set(cuts))
        for t,u in zip(cuts,cuts[1:]):
            mid=(t+u)/2
            if not contains(outer,[a[0]+dx*mid,a[1]+dy*mid]):
                return False
    return True


def load_bundle():
    return [json.loads((DATA/f"{n}.json").read_text(encoding="utf-8"))
            for n in ("mall_layout","stores","zones","facilities")]


def validate(bundle):
    layout,store_doc,zone_doc,facility_doc=bundle
    stores,zones,facilities=store_doc["stores"],zone_doc["zones"],facility_doc["facilities"]
    errors=[]
    def check(condition,message):
        if not condition:
            errors.append(message)
    check(all(d.get("schemaVersion")==1 for d in bundle),"schemaVersion must be 1")
    check(len(stores)==180,"Expected exactly 180 stores")
    for name,items in (("store",stores),("zone",zones),("facility",facilities),("walkway",layout["walkways"])):
        ids=[s.get("id") for s in items]
        check(None not in ids and len(ids)==len(set(ids)),f"Invalid/duplicate {name} ID")
    check(dict(Counter(s.get("category") for s in stores))==EXPECTED,"Category counts differ from brief")
    check({c["id"]:c["expectedCount"] for c in layout["categories"]}==EXPECTED,"Category metadata differs from brief")
    check(len({s.get("name","").casefold() for s in stores})==len(stores),"Duplicate store name")
    check(valid_shape(layout["outline"]),"Invalid mall outline")
    check(valid_shape(layout["worldBounds"]),"Invalid world bounds")
    check(contained(layout["outline"],layout["worldBounds"]),"Mall outline outside world bounds")
    zone_ids={s["id"] for s in zones}
    walkways={w["id"]:w["geometry"] for w in layout["walkways"]}
    for i,g in walkways.items():
        check(valid_shape(g,convex=True),f"Invalid walkway {i}")
        check(contained(g,layout["outline"]),f"Walkway outside mall: {i}")
    for g in layout["gardens"]:
        check(valid_shape(g["geometry"],convex=True),f"Invalid garden {g['id']}")
        check(contained(g["geometry"],layout["outline"]),f"Garden outside mall: {g['id']}")
        check(not any(convex_overlap(g["geometry"],w) for w in walkways.values()),f"Garden blocks walkway: {g['id']}")
    required={"id","name","category","zoneId","floorId","status","openingHours","description", "kind",
              "geometry","frontage","labelPoint","nameOrigin","referenceIds","shapeStyle"}
    for s in stores:
        sid=s.get("id","?")
        check(required<=s.keys(),f"Missing store fields: {sid}")
        if not required<=s.keys():
            continue
        check(s["zoneId"] in zone_ids,f"Invalid zone: {sid}")
        check(s["floorId"]==layout["floorId"]=="G",f"Invalid floor: {sid}")
        check(s["status"] in ("OPEN","CLOSED","UNAVAILABLE"),f"Invalid status: {sid}")
        check(s["kind"] in ("ANCHOR","SHOP","KIOSK"),f"Invalid kind: {sid}")
        check(s["nameOrigin"] in ("FICTIONAL","REAL_BRAND"),f"Invalid name origin: {sid}")
        check(set(s["referenceIds"])<={"aeon-bt","aeon-tp","aeon-directory"},f"Invalid reference: {sid}")
        check(all(isinstance(s[k],str) and s[k].strip() for k in ("name","description","openingHours")),f"Empty metadata: {sid}")
        check(valid_shape(s["geometry"],convex=True),f"Invalid/nonconvex geometry: {sid}")
    # Stop before geometry operations when the schema/shape is invalid.
    if errors:
        return errors,{}
    for s in stores:
        sid,g=s["id"],s["geometry"]
        check(contained(g,layout["outline"]),f"Store outside mall: {sid}")
        check(contains(g,s["labelPoint"]),f"Label outside shape: {sid}")
        check(not any(convex_overlap(g,garden["geometry"]) for garden in layout["gardens"]),f"Store overlaps garden: {sid}")
        if s["kind"]!="KIOSK":
            check(not any(convex_overlap(g,w) for w in walkways.values()),f"Store blocks public walkway: {sid}")
        frontage=s["frontage"]
        walkway=walkways.get(frontage.get("walkwayId"))
        check(walkway is not None,f"Invalid frontage walkway: {sid}")
        segment=frontage.get("segment",[])
        check(len(segment)==2,f"Invalid frontage segment: {sid}")
        if len(segment)!=2 or walkway is None:
            continue
        a,b=segment
        points=vertices(g)
        check(math.dist(a,b)>EPS and any(on_segment(a,u,v) and on_segment(b,u,v)
                                        for u,v in zip(points,points[1:]+points[:1])),f"Door not on actual shape edge: {sid}")
        access=frontage["accessPoint"]
        check(contains(walkway,access),f"Frontage access outside assigned walkway: {sid}")
        check(not any(contains(t["geometry"],access) for t in stores),f"Frontage access obstructed: {sid}")
        check(math.dist([(a[0]+b[0])/2,(a[1]+b[1])/2],access)<=6,f"Access point too far from door: {sid}")
        if s["kind"]=="KIOSK":
            check(contained(g,walkway),f"Kiosk outside assigned walkway: {sid}")
    for i,s in enumerate(stores):
        for t in stores[i+1:]:
            if convex_overlap(s["geometry"],t["geometry"]):
                errors.append(f"Stores overlap: {s['id']} / {t['id']}")
    for z in zones:
        check(contains(layout["outline"],z["labelPoint"]),f"Zone label outside mall: {z['id']}")
    for f in facilities:
        check(contains(layout["outline"],f["position"]),f"Facility outside mall: {f['id']}")
        check(not any(contains(s["geometry"],f["position"]) for s in stores),f"Facility inside store: {f['id']}")
    check(sum(s["kind"]=="ANCHOR" for s in stores)==5,"Expected 5 anchors")
    check(len({s["status"] for s in stores})==3,"Expected 3 base operating states")
    if errors:
        return errors,{}

    # Rasterize corridors minus kiosk footprints, then flood-fill from an entrance.
    # Rectangular broad phase keeps this small offline check fast enough to rerun.
    def fast_contains(shape,p):
        x,y,r,b=bounds(shape)
        return x<=p[0]<=r and y<=p[1]<=b and contains(shape,p)
    walk_shapes=list(walkways.values())
    occupied=[s["geometry"] for s in stores if s["kind"]=="KIOSK"]
    x0,y0,x1,y1=bounds(layout["worldBounds"])
    cells=set()
    for x in range(int(x0),int(x1),STEP):
        for y in range(int(y0),int(y1),STEP):
            p=[x+STEP/2,y+STEP/2]
            if any(fast_contains(w,p) for w in walk_shapes) and not any(fast_contains(g,p) for g in occupied):
                cells.add((x//STEP,y//STEP))
    def cell(p):
        return math.floor(p[0]/STEP),math.floor(p[1]/STEP)
    entrances=[f for f in facilities if f["type"]=="ENTRANCE"]
    check(bool(entrances),"No entrances")
    seed=cell(entrances[0]["accessPoint"]) if entrances else None
    check(seed in cells,"Entrance not on traversable grid")
    reached=set()
    if seed in cells:
        reached.add(seed)
        queue=deque([seed])
        while queue:
            x,y=queue.popleft()
            for n in ((x-1,y),(x+1,y),(x,y-1),(x,y+1)):
                if n in cells and n not in reached:
                    reached.add(n)
                    queue.append(n)
    check(len(reached)==len(cells),"Disconnected public walkway cells")
    for s in stores:
        check(cell(s["frontage"]["accessPoint"]) in reached,f"Unreachable storefront: {s['id']}")
    for f in entrances:
        check(cell(f["accessPoint"]) in reached,f"Unreachable entrance: {f['id']}")
    return errors,dict(total=len(stores),categories=dict(Counter(s["category"] for s in stores)),
                       shapes=dict(Counter(s["shapeStyle"] for s in stores)),
                       kinds=dict(Counter(s["kind"] for s in stores)),
                       states=dict(Counter(s["status"] for s in stores)),
                       nameOrigins=dict(Counter(s["nameOrigin"] for s in stores)),
                       walkableCells=len(cells),reachableCells=len(reached),gridStep=STEP)


def main():
    try:
        bundle=load_bundle()
        errors,stats=validate(bundle)
    except (KeyError,TypeError,ValueError,OSError) as error:
        errors,stats=[f"Invalid data/schema: {error}"],{}
    lines=["# Kết quả kiểm tra dữ liệu Phase 1","",f"**{'FAIL' if errors else 'PASS'}** — `python tools/validate_mall.py`.",""]
    if errors:
        lines += [f"- {error}" for error in errors]
    else:
        lines += ["Dữ liệu được đọc trực tiếp từ `app/src/main/assets/data/`. Đây là kiểm tra offline, chưa phải kiểm tra ứng dụng Canvas.","",
                  "| Hạng mục | Kết quả |","|---|---|",
                  f"| Stores / kinds | {stats['total']} / {stats['kinds']} |",
                  f"| Shape styles | {stats['shapes']} |",f"| Base states | {stats['states']} |",
                  f"| Tên thật / hư cấu | {stats['nameOrigins']} |",
                  "| IDs, tên, field bắt buộc, category counts, zone/floor/source refs | Hợp lệ |",
                  "| Geometry | Hữu hạn, diện tích dương, convex/simple; trong outline; nhãn trong shape |",
                  "| Store overlap / garden overlap / shop chắn corridor | Không có |",
                  "| Frontage | Segment trên đúng cạnh shape; accessPoint trong walkway và không bị chắn |",
                  f"| Corridor connectivity | {stats['reachableCells']} / {stats['walkableCells']} ô nối với entrance, grid {STEP} world units |",
                  "| Storefront / entrance | Tất cả nối vào vùng walkable đã flood-fill |","",
                  "## Category counts","","| Category | Count |","|---|---|"]
        lines += [f"| {name} | {count} |" for name,count in stats["categories"].items()]
        lines += ["","## Giới hạn kiểm tra","",
                  "Connectivity chỉ đúng ở grid 10 world units; chưa chứng nhận clearance kiến trúc hoặc accessibility. Kiosk là obstacle được trừ trước flood-fill. Facilities là ký hiệu, không phải obstacle vật lý. Preview cần được sinh viên duyệt về bố cục, nhãn và lối đi; map trên điện thoại, gesture, hit-test Java, animation, Bottom Sheet và rotation chưa triển khai/test.","",
                  "SVG/PNG/HTML được tạo bởi `tools/preview_mall.py` đọc cùng JSON với Android. PNG là ảnh tổng quan; SVG và bảng trong HTML cho phép xem ID/tên đầy đủ. Không dùng các ảnh này thay Canvas.","",
                  "## SHA-256 dữ liệu đã kiểm tra","","```text"]
        for path in sorted(DATA.glob("*.json")):
            lines.append(f"{hashlib.sha256(path.read_bytes()).hexdigest()}  {path.name}")
        lines += ["```",""]
    (ROOT/"docs/data-validation.md").write_text("\n".join(lines).rstrip()+"\n",encoding="utf-8")
    print(json.dumps(dict(result="FAIL" if errors else "PASS",errors=errors,**stats),ensure_ascii=False,indent=2))
    raise SystemExit(1 if errors else 0)


if __name__=="__main__":
    main()
