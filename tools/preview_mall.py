"""Review artifacts read the JSON assets, never an independent floor-plan model."""
import html
import json
import math
import textwrap
from pathlib import Path

from mall_geometry import bounds, vertices

ROOT = Path(__file__).resolve().parents[1]
DATA = ROOT / "app/src/main/assets/data"
DOCS = ROOT / "artifacts/previews"


def store_labels(store,width):
    if store["kind"]=="ANCHOR":
        return [(store["name"],-8,30),(store["id"],23,15)]
    if store["kind"]=="KIOSK":
        return [(store["id"],5,8)]
    radius=store.get("labelRadius",width/2)
    if radius<28:
        chars=max(4,int(radius*1.5/5.4))
        name=store["name"] if len(store["name"])<=chars else store["name"][:chars-1]+"…"
        return [(name,-6,9),(store["id"],7,min(8,max(6,int(radius*.5))))]
    safe_width=min(width,radius*1.5)
    chars=max(6,min(23,int(safe_width/6.5)))
    wrapped=textwrap.wrap(store["name"],width=chars)
    lines=wrapped[:2]
    if len(wrapped)>2:lines[-1]=lines[-1][:-1]+"…"
    first=-7 if len(lines)==1 else -12
    return [(value,first+i*13,11) for i,value in enumerate(lines)]+[(store["id"],19,9)]


def load():
    return [json.loads((DATA/f"{name}.json").read_text(encoding="utf-8"))
            for name in ("mall_layout","stores","zones","facilities")]


def render():
    DOCS.mkdir(parents=True,exist_ok=True)
    layout, stores_doc, zones_doc, facilities_doc = load()
    stores, zones, facilities = stores_doc["stores"],zones_doc["zones"],facilities_doc["facilities"]
    colors = {c["id"]:c["color"] for c in layout["categories"]}
    svg = ['<svg xmlns="http://www.w3.org/2000/svg" width="3180" height="1740" viewBox="0 0 3180 1740">',
           '<rect width="3180" height="1740" fill="#F5F1E6"/>',
           '<style>text{fill:#294536;font-family:Arial,sans-serif}.brand{font-family:Georgia,serif}.small{font-size:18px}</style>']

    def text(x,y,value,size=16,extra="",anchor="middle"):
        svg.append(f'<text x="{x}" y="{y}" text-anchor="{anchor}" font-size="{size}" {extra}>{html.escape(str(value))}</text>')

    def polygon(shape,fill,stroke="#7A8575",width=1.5,extra=""):
        coords=" ".join(f"{x},{y}" for x,y in vertices(shape))
        svg.append(f'<polygon points="{coords}" fill="{fill}" stroke="{stroke}" stroke-width="{width}" {extra}/>')

    text(90,88,"Floréa",70,'class="brand"',"start")
    text(94,126,"S H O P P I N G   G A L L E R Y",17,anchor="start")
    text(3090,80,"GROUND FLOOR  /  180 STORES",22,anchor="end")
    text(3090,116,"Loop promenade · Botanical court · Six neighbourhoods",18,anchor="end")
    svg.append('<g transform="translate(90 170)">')
    polygon(layout["outline"],"#E9E5D9","#B6BAAA",3)
    for w in layout["walkways"]:
        polygon(w["geometry"],"#FFFCF5","none",0)
    for garden in layout["gardens"]:
        polygon(garden["geometry"],"#D5DFC8","#9BAC8D",2)
    for d in layout["decorations"]:
        x,y=d["position"]
        if d["type"]=="FOUNTAIN":
            radius=d["radius"]
            svg.append(f'<circle cx="{x}" cy="{y}" r="{radius}" fill="#B8CDD0" stroke="#8AA7A7" stroke-width="2"/><circle cx="{x}" cy="{y}" r="{radius*0.6}" fill="#D7E3DD"/>')
        elif d["type"]=="TREE":
            svg.append(f'<circle cx="{x}" cy="{y}" r="{d["radius"]}" fill="#91A47E"/>')
        elif d["type"]=="DINING_TABLE":
            svg.append(f'<rect x="{x-22}" y="{y-22}" width="44" height="44" rx="6" fill="#F1E9D8"/><circle cx="{x}" cy="{y}" r="12" fill="#B49A73"/>')
            for dx,dy in ((-18,0),(18,0),(0,-18),(0,18)):
                svg.append(f'<circle cx="{x+dx}" cy="{y+dy}" r="4" fill="#778768"/>')
        else:
            svg.append(f'<rect x="{x-20}" y="{y-6}" width="40" height="12" rx="4" fill="#B49A73"/>')
    for s in stores:
        sid,name=s["id"],s["name"]
        svg.append(f'<g id="store-{sid}"><title>{html.escape(sid+" · "+name+" · "+s["status"])}</title>')
        polygon(s["geometry"],colors[s["category"]],extra='opacity="0.82"' if s["status"]!="OPEN" else "")
        x,y,r,b=bounds(s["geometry"])
        w,h=r-x,b-y
        cx,cy=s["labelPoint"]
        coords=" ".join(f"{px},{py}" for px,py in vertices(s["geometry"]))
        svg.append(f'<clipPath id="label-{sid}"><polygon points="{coords}"/></clipPath><g clip-path="url(#label-{sid})">')
        for value,offset,size in store_labels(s,w):
            text(cx,cy+offset,value,size,'font-weight="bold"' if s["kind"]=="ANCHOR" else "")
        svg.append('</g>')
        # Status is independent of category; its point is inside the real polygon.
        sx,sy = s.get("statusPoint",[cx,y+10])
        if s["status"]=="OPEN":
            svg.append(f'<circle cx="{sx}" cy="{sy}" r="2.5" fill="#294536"/>')
        elif s["status"]=="CLOSED":
            svg.append(f'<circle cx="{sx}" cy="{sy}" r="5" fill="#F5F1E6" stroke="#52684B"/><path d="M {sx-3} {sy} h 6" stroke="#52684B"/>')
        else:
            svg.append(f'<path d="M {sx-4} {sy-4} l 8 8 M {sx+4} {sy-4} l -8 8" stroke="#52684B" stroke-width="2"/>')
        # A short doorway line is exact frontage, not another interactive object.
        a,bp = s["frontage"]["segment"]
        svg.append(f'<path d="M {a[0]} {a[1]} L {bp[0]} {bp[1]}" stroke="#FFFCF5" stroke-width="3"/>')
        svg.append('</g>')
    for z in zones:
        x,y=z["labelPoint"]
        text(x,y,z["name"].upper(),17,'letter-spacing="2" font-weight="bold"')
        text(x,y+21,f'ZONE {z["id"]}',10,'letter-spacing="2"')
    symbols={"ENTRANCE":"IN","RESTROOM":"WC","INFORMATION":"i","ATM":"ATM","REST_AREA":"R"}
    for f in facilities:
        x,y=f["position"]
        svg.append(f'<rect x="{x-19}" y="{y-16}" width="38" height="32" rx="8" fill="#294536"/>')
        svg.append(f'<text x="{x}" y="{y+5}" text-anchor="middle" font-family="Arial" font-size="12" style="fill:#FFFCF5">{symbols[f["type"]]}</text>')
    svg.append('</g>')
    for i,c in enumerate(layout["categories"]):
        x,y=90+(i%4)*800,1510+(i//4)*45
        svg.append(f'<rect x="{x}" y="{y-18}" width="24" height="24" rx="3" fill="{c["color"]}" stroke="#88907F"/>')
        text(x+38,y,c["name"]+f'  /  {c["expectedCount"]}',18,anchor="start")
    svg.append('<circle cx="94" cy="1604" r="3" fill="#294536"/><circle cx="204" cy="1604" r="7" fill="none" stroke="#52684B"/><path d="M 200 1604 h 8 M 320 1599 l 10 10 M 330 1599 l -10 10" stroke="#52684B" stroke-width="2"/>')
    text(107,1610,"Open",18,anchor="start")
    text(220,1610,"Closed",18,anchor="start")
    text(344,1610,"Unavailable   |   IN Entrance · WC Restroom · i Information · ATM · R Rest area",18,anchor="start")
    text(90,1650,"Katy Mills layout adaptation · Floréa tenants and styling · All hours and states are mock data.",17,anchor="start")
    text(90,1690,"FUNCTIONAL CLUSTER REVIEW  /  Existing Katy Mills footprints and geographic zones unchanged.",16,anchor="start")
    svg.append('</svg>')
    (DOCS/"floor-plan-preview.svg").write_text("\n".join(svg)+"\n",encoding="utf-8")
    rows=[]
    for s in stores:
        rows.append('<tr>'+''.join(f'<td>{html.escape(str(value))}</td>' for value in
                                  (s["id"],s["name"],s["category"].replace("_"," "),s["zoneId"],s["status"],s["kind"],s["shapeStyle"]))+'</tr>')
    page='''<!doctype html><html lang="en"><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1">
<title>Floréa · Floor plan review</title><style>
body{margin:0;background:#F5F1E6;color:#294536;font:15px Arial,sans-serif}main{max-width:1500px;margin:auto;padding:32px}
h1{font:48px Georgia,serif;margin:0 0 8px}p{line-height:1.5}a{color:inherit}section{background:#fffcf5;border:1px solid #c9cebe;padding:20px;margin:24px 0}
img{display:block;width:100%;height:auto}table{width:100%;border-collapse:collapse;font-size:13px}td,th{text-align:left;padding:10px;border-bottom:1px solid #ddd}
thead{background:#dce3d2}input{padding:12px;width:min(90%,450px);border:1px solid #8b9d7c;background:#fffdf8;font:inherit}.scroll{overflow:auto}
</style><main><h1>Floréa</h1><p>Functional clusters · 180 stores · One floor · 5 fixed anchors · Unchanged Katy Mills footprints</p>
<p>This is a review artifact generated from Android JSON assets, not the submitted app. <a href="floor-plan-preview.svg">Open full SVG to zoom into labels</a>.</p>
<section><img src="floor-plan-preview.svg" alt="Floréa floor plan with category colors, unit labels, walkways and gardens"></section>
<h2>Store directory</h2><p>All unit IDs and full names. Search this table to review a tenant, category, zone or shape.</p>
<input id="query" placeholder="Search ID, name, category, zone…" aria-label="Search store directory"><p id="count">180 stores</p>
<div class="scroll"><table><thead><tr><th>ID</th><th>Name</th><th>Category</th><th>Zone</th><th>State</th><th>Kind</th><th>Shape</th></tr></thead><tbody>'''+"\n".join(rows)+'''</tbody></table></div>
<p>All locations, descriptions, hours and states are fictional. This floor plan is not a measured architectural or accessibility assessment.</p></main>
<script>const input=document.getElementById('query');const rows=[...document.querySelectorAll('tbody tr')];input.addEventListener('input',()=>{const q=input.value.trim().toLocaleLowerCase();let n=0;for(const row of rows){row.hidden=!row.textContent.toLocaleLowerCase().includes(q);if(!row.hidden)n++}document.getElementById('count').textContent=n+' / 180 stores'});</script></html>'''
    (DOCS/"floor-plan-review.html").write_text(page+"\n",encoding="utf-8")
    render_png(layout,stores,zones,facilities,colors)


def render_png(layout,stores,zones,facilities,colors):
    try:
        from PIL import Image, ImageDraw, ImageFont
    except ImportError:
        print("Pillow unavailable; SVG/HTML generated, PNG skipped.")
        return
    image=Image.new("RGB",(3180,1740),"#F5F1E6")
    draw=ImageDraw.Draw(image)
    def font(size,serif=False):
        path=Path("C:/Windows/Fonts")/("georgia.ttf" if serif else "arial.ttf")
        return ImageFont.truetype(str(path),size) if path.exists() else ImageFont.load_default(size=size)
    def text(x,y,value,size=18,serif=False,anchor="mm"):
        draw.text((x,y),value,font=font(size,serif),fill="#294536",anchor=anchor)
    def poly(shape,fill,stroke="#7A8575",width=2):
        points=[(x+90,y+170) for x,y in vertices(shape)]
        draw.polygon(points,fill=fill,outline=stroke,width=width)
    text(90,80,"Floréa",70,True,"lm")
    text(94,122,"S H O P P I N G   G A L L E R Y",17,anchor="lm")
    text(3090,80,"GROUND FLOOR  /  180 STORES",22,anchor="rm")
    text(3090,116,"Loop promenade · Botanical court · Six neighbourhoods",18,anchor="rm")
    poly(layout["outline"],"#E9E5D9","#B6BAAA",3)
    for w in layout["walkways"]:
        poly(w["geometry"],"#FFFCF5","#FFFCF5")
    for g in layout["gardens"]:
        poly(g["geometry"],"#D5DFC8","#9BAC8D")
    for d in layout["decorations"]:
        x,y=d["position"];x+=90;y+=170
        if d["type"]=="FOUNTAIN":
            r=d["radius"]
            draw.ellipse((x-r,y-r,x+r,y+r),fill="#B8CDD0",outline="#8AA7A7",width=2)
            draw.ellipse((x-r*.6,y-r*.6,x+r*.6,y+r*.6),fill="#D7E3DD")
        elif d["type"]=="TREE":
            r=d["radius"]
            draw.ellipse((x-r,y-r,x+r,y+r),fill="#91A47E")
        elif d["type"]=="DINING_TABLE":
            draw.rounded_rectangle((x-22,y-22,x+22,y+22),radius=6,fill="#F1E9D8")
            draw.ellipse((x-12,y-12,x+12,y+12),fill="#B49A73")
            for dx,dy in ((-18,0),(18,0),(0,-18),(0,18)):
                draw.ellipse((x+dx-4,y+dy-4,x+dx+4,y+dy+4),fill="#778768")
        else:
            draw.rounded_rectangle((x-20,y-6,x+20,y+6),radius=4,fill="#B49A73")
    for s in stores:
        poly(s["geometry"],colors[s["category"]])
        x,y,r,b=bounds(s["geometry"]);w,h=r-x,b-y
        cx,cy=s["labelPoint"];cx+=90;cy+=170
        left,top=math.floor(x+90),math.floor(y+170)
        label=Image.new("RGBA",(math.ceil(w)+2,math.ceil(h)+2))
        ld=ImageDraw.Draw(label)
        for value,offset,size in store_labels(s,w):
            ld.text((cx-left,cy-top+offset),value,font=font(size),anchor="mm",fill="#294536")
        mask=Image.new("L",label.size)
        ImageDraw.Draw(mask).polygon([(px+90-left,py+170-top) for px,py in vertices(s["geometry"])],fill=255)
        label=Image.composite(label,Image.new("RGBA",label.size),mask)
        image.paste(label,(left,top),label)
        sx,sy=s.get("statusPoint",s["labelPoint"]);sx+=90;sy+=170
        if s["status"]=="OPEN":
            draw.ellipse((sx-2,sy-2,sx+2,sy+2),fill="#294536")
        elif s["status"]=="CLOSED":
            draw.ellipse((sx-5,sy-5,sx+5,sy+5),fill="#F5F1E6",outline="#52684B")
            draw.line((sx-3,sy,sx+3,sy),fill="#52684B",width=1)
        else:
            draw.line((sx-4,sy-4,sx+4,sy+4),fill="#52684B",width=2)
            draw.line((sx+4,sy-4,sx-4,sy+4),fill="#52684B",width=2)
        a,bp=s["frontage"]["segment"]
        draw.line((a[0]+90,a[1]+170,bp[0]+90,bp[1]+170),fill="#FFFCF5",width=3)
    for z in zones:
        x,y=z["labelPoint"]
        text(x+90,y+165,z["name"].upper(),17)
        text(x+90,y+190,"ZONE "+z["id"],10)
    symbols={"ENTRANCE":"IN","RESTROOM":"WC","INFORMATION":"i","ATM":"ATM","REST_AREA":"R"}
    for f in facilities:
        x,y=f["position"];x+=90;y+=170
        draw.rounded_rectangle((x-19,y-16,x+19,y+16),radius=8,fill="#294536")
        draw.text((x,y),symbols[f["type"]],font=font(12),anchor="mm",fill="#FFFCF5")
    for i,c in enumerate(layout["categories"]):
        x,y=90+(i%4)*800,1510+(i//4)*45
        draw.rounded_rectangle((x,y-17,x+24,y+7),radius=3,fill=c["color"],outline="#88907F")
        text(x+38,y-4,c["name"]+f'  /  {c["expectedCount"]}',18,anchor="lm")
    draw.ellipse((91,1607,97,1613),fill="#294536")
    draw.ellipse((197,1603,211,1617),outline="#52684B",width=2)
    draw.line((200,1610,208,1610),fill="#52684B",width=2)
    draw.line((320,1605,330,1615),fill="#52684B",width=2)
    draw.line((330,1605,320,1615),fill="#52684B",width=2)
    text(107,1610,"Open",18,anchor="lm")
    text(220,1610,"Closed",18,anchor="lm")
    text(344,1610,"Unavailable   |   IN Entrance · WC Restroom · i Information · ATM · R Rest area",18,anchor="lm")
    text(90,1650,"Katy Mills layout adaptation · Floréa tenants and styling · All hours and states are mock data.",17,anchor="lm")
    text(90,1690,"FUNCTIONAL CLUSTER REVIEW  /  Existing Katy Mills footprints and geographic zones unchanged.",16,anchor="lm")
    image.save(DOCS/"floor-plan-preview.png",optimize=True)


if __name__=="__main__":
    render()
