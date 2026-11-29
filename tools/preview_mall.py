"""Review artifacts read the JSON assets, never an independent floor-plan model."""
import html
import json
from pathlib import Path

from mall_geometry import bounds, vertices

ROOT = Path(__file__).resolve().parents[1]
DATA = ROOT / "app/src/main/assets/data"
DOCS = ROOT / "docs"


def load():
    return [json.loads((DATA/f"{name}.json").read_text(encoding="utf-8"))
            for name in ("mall_layout","stores","zones","facilities")]


def render():
    layout, stores_doc, zones_doc, facilities_doc = load()
    stores, zones, facilities = stores_doc["stores"],zones_doc["zones"],facilities_doc["facilities"]
    colors = {c["id"]:c["color"] for c in layout["categories"]}
    svg = ['<svg xmlns="http://www.w3.org/2000/svg" width="2580" height="2210" viewBox="0 0 2580 2210">',
           '<rect width="2580" height="2210" fill="#F5F1E6"/>',
           '<style>text{fill:#294536;font-family:Arial,sans-serif}.brand{font-family:Georgia,serif}.small{font-size:18px}</style>']

    def text(x,y,value,size=16,extra="",anchor="middle"):
        svg.append(f'<text x="{x}" y="{y}" text-anchor="{anchor}" font-size="{size}" {extra}>{html.escape(str(value))}</text>')

    def polygon(shape,fill,stroke="#7A8575",width=1.5,extra=""):
        coords=" ".join(f"{x},{y}" for x,y in vertices(shape))
        svg.append(f'<polygon points="{coords}" fill="{fill}" stroke="{stroke}" stroke-width="{width}" {extra}/>')

    text(90,88,"Floréa",70,'class="brand"',"start")
    text(94,126,"S H O P P I N G   G A L L E R Y",17,anchor="start")
    text(2490,80,"GROUND FLOOR  /  180 STORES",22,anchor="end")
    text(2490,116,"Loop promenade · Botanical court · Six neighbourhoods",18,anchor="end")
    svg.append('<g transform="translate(90 170)">')
    polygon(layout["outline"],"#E9E5D9","#B6BAAA",3)
    for w in layout["walkways"]:
        polygon(w["geometry"],"#FFFCF5","none",0)
    for garden in layout["gardens"]:
        polygon(garden["geometry"],"#D5DFC8","#9BAC8D",2)
        x,y,r,b = bounds(garden["geometry"])
        for tx,ty in ((x+30,y+30),(r-30,y+30),(x+30,b-30),(r-30,b-30)):
            svg.append(f'<circle cx="{tx}" cy="{ty}" r="23" fill="#A4B58F"/><circle cx="{tx-5}" cy="{ty-5}" r="13" fill="#BAC7A6"/>')
    for d in layout["decorations"]:
        x,y=d["position"]
        if d["type"]=="FOUNTAIN":
            svg.append(f'<circle cx="{x}" cy="{y}" r="46" fill="#B8CDD0" stroke="#8AA7A7" stroke-width="3"/><circle cx="{x}" cy="{y}" r="27" fill="#D7E3DD"/><circle cx="{x}" cy="{y}" r="8" fill="#8AA7A7"/>')
        else:
            svg.append(f'<rect x="{x-20}" y="{y-6}" width="40" height="12" rx="4" fill="#B49A73"/>')
    for s in stores:
        sid,name=s["id"],s["name"]
        svg.append(f'<g id="store-{sid}"><title>{html.escape(sid+" · "+name+" · "+s["status"])}</title>')
        polygon(s["geometry"],colors[s["category"]],extra='opacity="0.82"' if s["status"]!="OPEN" else "")
        x,y,r,b=bounds(s["geometry"])
        w,h=r-x,b-y
        cx,cy=s["labelPoint"]
        if s["kind"]=="ANCHOR":
            text(cx,cy-8,name,30,'font-weight="bold"')
            text(cx,cy+23,sid,15)
        elif s["kind"]=="KIOSK":
            text(cx,cy+3,sid,8)
        elif w < 100 and h > 110:
            text(cx,cy-5,name,min(14,h/max(len(name)*0.6,1)),f'transform="rotate(-90 {cx} {cy})"')
            text(cx,cy+11,sid,10,f'transform="rotate(-90 {cx} {cy})"')
        else:
            text(cx,cy-4,name,min(12,w/max(len(name)*0.58,1)))
            text(cx,cy+12,sid,9)
        # Status is independent of category. The same symbols are shown in legend.
        sx,sy = cx,y+10
        if s["kind"] == "KIOSK":
            sx,sy=cx,y+5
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
        x,y=90+(i%4)*620,1980+(i//4)*45
        svg.append(f'<rect x="{x}" y="{y-18}" width="24" height="24" rx="3" fill="{c["color"]}" stroke="#88907F"/>')
        text(x+38,y,c["name"]+f'  /  {c["expectedCount"]}',18,anchor="start")
    svg.append('<circle cx="94" cy="2074" r="3" fill="#294536"/><circle cx="204" cy="2074" r="7" fill="none" stroke="#52684B"/><path d="M 200 2074 h 8 M 320 2069 l 10 10 M 330 2069 l -10 10" stroke="#52684B" stroke-width="2"/>')
    text(107,2080,"Open",18,anchor="start")
    text(220,2080,"Closed",18,anchor="start")
    text(344,2080,"Unavailable   |   IN Entrance · WC Restroom · i Information · ATM · R Rest area",18,anchor="start")
    text(90,2120,"Original fictional floor plan · All hours and states are mock data · Zoom SVG or use directory to inspect every unit.",17,anchor="start")
    text(90,2160,"PHASE 1 REVIEW  /  Canvas, touch gestures, favorites and filters follow in Phases 2–3.",16,anchor="start")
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
</style><main><h1>Floréa</h1><p>Phase 1 · 180 stores · One floor · 5 anchors · Botanical loop</p>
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
    image=Image.new("RGB",(2580,2210),"#F5F1E6")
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
    text(2490,80,"GROUND FLOOR  /  180 STORES",22,anchor="rm")
    text(2490,116,"Loop promenade · Botanical court · Six neighbourhoods",18,anchor="rm")
    poly(layout["outline"],"#E9E5D9","#B6BAAA",3)
    for w in layout["walkways"]:
        poly(w["geometry"],"#FFFCF5","#FFFCF5")
    for g in layout["gardens"]:
        poly(g["geometry"],"#D5DFC8","#9BAC8D")
        x,y,r,b=bounds(g["geometry"])
        for tx,ty in ((x+30,y+30),(r-30,y+30),(x+30,b-30),(r-30,b-30)):
            draw.ellipse((tx+67,ty+147,tx+113,ty+193),fill="#A4B58F")
    for d in layout["decorations"]:
        x,y=d["position"];x+=90;y+=170
        if d["type"]=="FOUNTAIN":
            draw.ellipse((x-46,y-46,x+46,y+46),fill="#B8CDD0",outline="#8AA7A7",width=3)
            draw.ellipse((x-27,y-27,x+27,y+27),fill="#D7E3DD")
        else:
            draw.rounded_rectangle((x-20,y-6,x+20,y+6),radius=4,fill="#B49A73")
    for s in stores:
        poly(s["geometry"],colors[s["category"]])
        x,y,r,b=bounds(s["geometry"]);w,h=r-x,b-y
        cx,cy=s["labelPoint"];cx+=90;cy+=170
        if s["kind"]=="ANCHOR":
            text(cx,cy-10,s["name"],30)
            text(cx,cy+23,s["id"],15)
        elif s["kind"]=="KIOSK":
            text(cx,cy+2,s["id"],8)
        elif w<100 and h>110:
            label=Image.new("RGBA",(int(h-8),38),(0,0,0,0))
            ld=ImageDraw.Draw(label)
            size=min(14,int((h-8)/max(len(s["name"])*0.6,1)))
            ld.text((label.width/2,9),s["name"],font=font(max(8,size)),anchor="mm",fill="#294536")
            ld.text((label.width/2,26),s["id"],font=font(10),anchor="mm",fill="#294536")
            label=label.rotate(90,expand=True)
            image.paste(label,(int(cx-label.width/2),int(cy-label.height/2)),label)
        else:
            text(cx,cy-5,s["name"],max(8,min(12,int(w/max(len(s["name"])*0.58,1)))))
            text(cx,cy+11,s["id"],9)
        sx,sy=cx,y+180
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
        x,y=90+(i%4)*620,1980+(i//4)*45
        draw.rounded_rectangle((x,y-17,x+24,y+7),radius=3,fill=c["color"],outline="#88907F")
        text(x+38,y-4,c["name"]+f'  /  {c["expectedCount"]}',18,anchor="lm")
    draw.ellipse((91,2077,97,2083),fill="#294536")
    draw.ellipse((197,2073,211,2087),outline="#52684B",width=2)
    draw.line((200,2080,208,2080),fill="#52684B",width=2)
    draw.line((320,2075,330,2085),fill="#52684B",width=2)
    draw.line((330,2075,320,2085),fill="#52684B",width=2)
    text(107,2080,"Open",18,anchor="lm")
    text(220,2080,"Closed",18,anchor="lm")
    text(344,2080,"Unavailable   |   IN Entrance · WC Restroom · i Information · ATM · R Rest area",18,anchor="lm")
    text(90,2120,"Original fictional floor plan · All hours and states are mock data · Full names in SVG and review directory.",17,anchor="lm")
    text(90,2160,"PHASE 1 REVIEW  /  Canvas and interaction follow in Phases 2–3.",16,anchor="lm")
    image.save(DOCS/"floor-plan-preview.png",optimize=True)


if __name__=="__main__":
    render()
