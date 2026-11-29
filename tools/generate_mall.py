"""Generate deterministic Phase 1 assets and review artifacts. No runtime dependency.

Run from any directory: python tools/generate_mall.py
SVG/HTML require only Python stdlib; PNG additionally uses Pillow if installed.
"""
import json
from collections import Counter, deque
from pathlib import Path

from mall_geometry import rectangle

ROOT = Path(__file__).resolve().parents[1]
DATA = ROOT / "app/src/main/assets/data"
DOCS = ROOT / "docs"

CATEGORIES = [
    ("FASHION_SPORTS", "Fashion & Sports", 45, "#CBBDD6", "Apparel, footwear and sports essentials."),
    ("FOOD_BEVERAGE", "Food & Beverage", 42, "#DFC5A6", "Food, refreshments and a place to take a break."),
    ("BEAUTY_WELLNESS", "Beauty & Wellness", 20, "#DEC0CD", "Beauty, personal care and everyday wellbeing."),
    ("JEWELRY_ACCESSORIES", "Jewelry & Accessories", 18, "#DDCEA1", "Jewelry, bags, eyewear and finishing touches."),
    ("HOME_LIFESTYLE", "Home & Lifestyle", 25, "#BFCEB0", "Useful objects and thoughtful details for daily living."),
    ("TECHNOLOGY", "Technology", 12, "#B8CDD6", "Devices, audio and connected accessories."),
    ("ENTERTAINMENT", "Entertainment", 8, "#B6ACC7", "Play, hobbies and experiences for all ages."),
    ("SERVICES_SPECIALTY", "Services & Specialty", 10, "#C1C5BD", "Books, practical services and specialty finds."),
]

# Curated brand examples; no claim that every name is an actual AEON tenant.
# Source IDs are attached only to names observed in the researched directories.
NAMES = [
    "UNIQLO|H&M|Mango|Levi's|Routine|Nike|Adidas|New Balance|Skechers|ASICS|An Phước|ANTA|Calvin Klein|Canifa|Couple TX|Ninomaxx|iBasic|Giordano|Tommy Hilfiger|MLB|GUESS|Lacoste|Converse|Vans|Puma|Reebok|Under Armour|Decathlon|Onitsuka Tiger|Li-Ning|361°|ABC-MART|Aristino|Belluni|Bala Bala|GAP|Urban Revivo|Olive Atelier|Linen House|Willow Studio|North Court Denim|Forme Active|Little Fern Kids|Atelier Nâu|Everyday Cotton",
    "Starbucks|Highlands Coffee|Phúc Long|McDonald's|KFC|Texas Chicken|BreadTalk|KOI Thé|Shuyi|Yamazaki|Chateraise|The Coffee House|Trung Nguyên Legend|Gong Cha|Tocotoco|Ding Tea|The Alley|Cheese Coffee|Paris Baguette|TOUS les JOURS|Dairy Queen|Baskin-Robbins|Häagen-Dazs|Marukame Udon|Sukiya|GoGi House|Manwah|Haidilao|Kichi-Kichi|Sumo Yakiniku|Pizza 4P's|Pizza Hut|Pepper Lunch|Bonchon|Boat Noodle|ThaiExpress|Ippudo|Chang Kang Kung|Hotpot Story|Verdant Tea Bar|Garden Gelato|Lotus Bowl",
    "Watsons|Guardian|Innisfree|Shiseido|The Face Shop|Beauty Box|Bath & Body Works|Lush|Laneige|Kiehl's|The Body Shop|L'Occitane|Yves Rocher|Nature Republic|SkinFood|Ohui|Sulwhasoo|Face Wash Fox|Olive Nail Atelier|Sage Wellness",
    "PNJ|Pandora|ALDO|PEDRO|Charles & Keith|LYN|Swarovski|IJC|JINS|OWNDAYS|Megane Prince|Fossil|Daniel Wellington|Casio|Samsonite|Bảo Tín Mạnh Hải|Coach|Huy Thanh",
    "MUJI|KOHNAN|MINISO|Daiso|JYSK|Lock&Lock|Nitori|Index Living Mall|Tupperware|Elmich|Sunhouse|Inochi|Hanoia|BAYA|JAJU|Komonoya|Home's Harmony|Petemo|AEON Bicycle|Zakka Living|Fern & Form|Ivory Table|The Woven Room|Moss Home|Paper Garden",
    "Samsung|Xiaomi|Sony|JBL|Garmin|Dyson|Anker|Huawei|Oppo|Vivo|Belkin|Ugreen",
    "CGV|Timezone|tiNiWorld|MyKingdom|LEGO|Playtime|Dream Games|Botanical Arcade",
    "FAHASA|Phương Nam Bookstore|Pharmacity|Long Châu|Photo Booth Studio|Stitch & Care|Key & Craft|Gallery Gifts|Art Paper Club|Green Parcel",
]
FICTIONAL = set("Olive Atelier|Linen House|Willow Studio|North Court Denim|Forme Active|Little Fern Kids|Atelier Nâu|Everyday Cotton|Verdant Tea Bar|Garden Gelato|Lotus Bowl|Olive Nail Atelier|Sage Wellness|Zakka Living|Fern & Form|Ivory Table|The Woven Room|Moss Home|Paper Garden|Botanical Arcade|Photo Booth Studio|Stitch & Care|Key & Craft|Gallery Gifts|Art Paper Club|Green Parcel".split("|"))
OBSERVED_BT = set("Adidas|Giordano|Levi's|Nike|UNIQLO|Tommy Hilfiger|Calvin Klein|MLB|GUESS|ALDO|Samsonite|Megane Prince|Charles & Keith|LYN|Swarovski|PEDRO|BreadTalk|Highlands Coffee|KFC|Phúc Long|McDonald's|Starbucks|Chateraise|KOHNAN|AEON Bicycle|Petemo|Dyson|Xiaomi|Bath & Body Works|PNJ|Beauty Box|Watsons|Pandora|IJC|Face Wash Fox|Couple TX|iBasic|Ninomaxx|Routine".split("|"))
OBSERVED_TP = set("BreadTalk|Texas Chicken|KFC|KOI Thé|Shuyi|Starbucks|McDonald's|Yamazaki|ALDO|Charles & Keith|PEDRO|PNJ|Beauty Box|LYN|Pandora|OWNDAYS|Nike|Fossil|Daniel Wellington|JINS|Coach|Bảo Tín Mạnh Hải|Lush|Huy Thanh|Swarovski".split("|"))
OBSERVED_DIR = set("ABC-MART|Adidas|ALDO|An Phước|ANTA|ASICS|Bala Bala|Bảo Tín Mạnh Hải|Bath & Body Works|Beauty Box|Belluni|Boat Noodle|Bonchon|BreadTalk|Calvin Klein|Canifa".split("|"))


def varied_widths(total, count, phase=0):
    weights = [0.85, 1.15, 0.95, 1.3, 0.8, 1.05]
    values = [weights[(i + phase) % len(weights)] for i in range(count)]
    result = [round(total * w / sum(values), 3) for w in values]
    result[-1] = round(total - sum(result[:-1]), 3)
    return result


def footprint(x, y, w, h, style, facing):
    if style == "rectangle":
        return rectangle(x, y, w, h)
    c = min(w * 0.18, h * 0.14, 38)
    if style == "octagon":
        points = [[x+c,y],[x+w-c,y],[x+w,y+c],[x+w,y+h-c],
                  [x+w-c,y+h],[x+c,y+h],[x,y+h-c],[x,y+c]]
    elif facing == "south":
        # Chamfer the back edge, leaving a complete storefront on the corridor.
        points = [[x+c,y],[x+w-c,y],[x+w,y+c],[x+w,y+h],[x,y+h],[x,y+c]]
    elif facing == "north":
        points = [[x,y],[x+w,y],[x+w,y+h-c],[x+w-c,y+h],[x+c,y+h],[x,y+h-c]]
    elif facing == "east":
        points = [[x+c,y],[x+w,y],[x+w,y+h],[x+c,y+h],[x,y+h-c],[x,y+c]]
    else:
        points = [[x,y],[x+w-c,y],[x+w,y+c],[x+w,y+h-c],[x+w-c,y+h],[x,y+h]]
    if style == "trapezoid":
        if facing == "south":
            points = [[x+c,y],[x+w-c,y],[x+w,y+h],[x,y+h]]
        elif facing == "north":
            points = [[x,y],[x+w,y],[x+w-c,y+h],[x+c,y+h]]
    return dict(type="polygon", vertices=[[round(a,3), round(b,3)] for a,b in points])


def generate():
    cats = [dict(id=i, name=n, expectedCount=c, color=color, description=d)
            for i,n,c,color,d in CATEGORIES]
    fashion, food, beauty, jewelry, home, tech, play, services = [c[0] for c in CATEGORIES]
    pools = {}
    for category, names in zip(cats, NAMES):
        names = names.split("|")
        assert len(names) == category["expectedCount"], (category["id"], len(names))
        pools[category["id"]] = deque(names)
    slots = []
    counts = Counter()

    def add(x,y,w,h,zone,facing,walkway,prefs,kind="SHOP",anchor=None,style=None):
        counts[zone] += 1
        sid = f"{zone}-{counts[zone]:03d}"
        style = style or ("chamfer" if len(slots)%4 == 0 else
                          "trapezoid" if len(slots)%7 == 0 and facing in ("north","south") else "rectangle")
        geometry = footprint(x,y,w,h,style,facing)
        cx,cy = round(x+w/2,3),round(y+h/2,3)
        half = min(12,w/4,h/4)
        if facing in ("north","south"):
            edge = y if facing == "north" else y+h
            segment = [[cx-half,edge],[cx+half,edge]]
            access = [cx,edge+(-5 if facing == "north" else 5)]
        else:
            edge = x if facing == "west" else x+w
            segment = [[edge,cy-half],[edge,cy+half]]
            access = [edge+(-5 if facing == "west" else 5),cy]
        slots.append(dict(id=sid,zoneId=zone,floorId="G",kind=kind,
                          geometry=geometry,shapeStyle=style,labelPoint=[cx,cy],
                          frontage=dict(segment=segment,accessPoint=access,walkwayId=walkway),
                          _preferences=prefs,_anchor=anchor))

    def row(x,y,total,h,count,zone,facing,walkway,prefs,phase=0):
        for w in varied_widths(total,count,phase):
            add(x,y,w,h,zone,facing,walkway,prefs)
            x = round(x+w,3)

    # Larger anchors terminate the north and south shopping arcades.
    add(260,80,340,260,"A","south","N",[fashion],"ANCHOR","UNIQLO","chamfer")
    row(600,100,1200,240,24,"A","south","N",[fashion,fashion,jewelry,beauty,home])
    add(1800,80,340,260,"A","south","N",[fashion],"ANCHOR","H&M","trapezoid")
    add(260,1420,340,260,"E","north","S",[home],"ANCHOR","MUJI","chamfer")
    row(600,1420,1200,240,22,"E","north","S",[home,home,services,fashion,tech],2)
    add(1800,1420,340,260,"E","north","S",[home],"ANCHOR","KOHNAN","chamfer")
    # Side galleries: alternating frontage depths retain a coherent outer wall.
    y = 440
    for h in varied_widths(880,12):
        add(40,y,120,h,"B","east","W",[beauty,jewelry,services,food])
        add(2240,y,120,h,"D","west","E",[tech,beauty,services,food])
        y = round(y+h,3)
    row(260,440,640,160,12,"A","north","N",[fashion,jewelry,beauty],1)
    row(260,600,640,160,12,"F","south","X",[food,food,fashion],4)
    row(1500,440,640,160,12,"D","north","N",[fashion,tech,jewelry],2)
    row(1500,600,640,160,12,"D","south","X",[beauty,jewelry,fashion],3)
    add(260,860,640,230,"B","north","X",[play],"ANCHOR","CGV","chamfer")
    row(260,1090,640,230,10,"B","south","S",[play,home,services,fashion],2)
    row(1500,860,640,230,10,"E","north","X",[home,play,fashion,tech],5)
    row(1500,1090,640,230,10,"E","south","S",[home,play,services,fashion],1)
    row(1000,440,400,100,8,"F","south","FC-N",[food])
    row(1000,1220,400,100,8,"C","north","FC-S",[food])
    # Small occupied footprints leave passing lanes on both sides of the loop.
    for x in (520,850,1510,1840):
        add(x,374,46,32,"A","south","N",[food,jewelry,tech],"KIOSK",style="octagon")
        add(x,1354,46,32,"E","north","S",[food,jewelry,tech],"KIOSK",style="octagon")
    for x in (1060,1180,1300):
        add(x,792,42,32,"C","south","X",[food,jewelry,tech],"KIOSK",style="octagon")
    assert len(slots) == 180

    # Reserve exact anchors and food stalls before choosing the mixed galleries.
    def assign(slot, name=None):
        choices = slot["_preferences"]
        category = next((c for c in choices if pools[c]),None)
        if name:
            category = next(c for c in pools if name in pools[c])
            pools[category].remove(name)
        else:
            # Vary repeated preferences within a band without changing geometry IDs.
            offset = int(slot["id"].split("-")[1]) % len(choices)
            rotated = choices[offset:]+choices[:offset]
            category = next((c for c in rotated if pools[c]),None)
            category = category or next(c for c in pools if pools[c])
            name = pools[category].popleft()
        slot.update(name=name,category=category,
                    nameOrigin="FICTIONAL" if name in FICTIONAL else "REAL_BRAND",
                    referenceIds=[source for source,names in
                                  (("aeon-bt",OBSERVED_BT),("aeon-tp",OBSERVED_TP),("aeon-directory",OBSERVED_DIR))
                                  if name in names],
                    openingHours="10:00 - 22:00",
                    description=next(c[4] for c in CATEGORIES if c[0]==category),status="OPEN")

    for s in slots:
        if s["_anchor"]:
            assign(s,s["_anchor"])
    for s in slots:
        if "name" not in s and len(s["_preferences"]) == 1:
            assign(s)
    for s in sorted(slots,key=lambda s:s["kind"] != "KIOSK"):
        if "name" not in s:
            assign(s)
    others = [s for s in slots if s["kind"] != "ANCHOR"]
    unavailable = others[::15][:12]
    closed = [s for s in others if s not in unavailable][::7][:24]
    for s in unavailable:
        s["status"] = "UNAVAILABLE"
    for s in closed:
        s["status"] = "CLOSED"
    for s in slots:
        del s["_preferences"],s["_anchor"]

    walkways = [("N",160,340,2080,100),("S",160,1320,2080,100),
                ("W",160,340,100,1080),("E",2140,340,100,1080),
                ("X",260,760,1880,100),("G-W",900,440,100,880),
                ("G-E",1400,440,100,880),("FC-N",1000,540,400,60),
                ("FC-S",1000,1160,400,60),
                ("LOBBY-NW",180,40,60,300),("LOBBY-NE",2160,40,60,300),
                ("LOBBY-SW",180,1420,60,300),("LOBBY-SE",2160,1420,60,300)]
    layout = dict(schemaVersion=1,floorId="G",name="Floréa — Shopping Gallery",
                  disclaimer="Fictional mall. All locations, hours and operating states are mock data.",
                  worldBounds=rectangle(0,0,2400,1760),
                  outline=dict(type="polygon",vertices=[[160,40],[2240,40],[2240,340],[2400,340],
                      [2400,1420],[2240,1420],[2240,1720],[160,1720],[160,1420],[0,1420],[0,340],[160,340]]),
                  categories=cats,
                  walkways=[dict(id=i,geometry=rectangle(x,y,w,h)) for i,x,y,w,h in walkways],
                  gardens=[dict(id="GARDEN-N",name="Dining Garden",geometry=rectangle(1000,600,400,160)),
                           dict(id="GARDEN-S",name="Botanical Court",geometry=rectangle(1000,860,400,300))],
                  decorations=[dict(type="FOUNTAIN",position=[1200,1035],radius=46),
                               dict(type="SEATING",position=[1100,575]),
                               dict(type="SEATING",position=[1300,575]),
                               dict(type="SEATING",position=[1100,1190]),
                               dict(type="SEATING",position=[1300,1190])])
    zones = [("A","North Arcade",[1200,395]),("B","West Gallery",[580,818]),
             ("C","Garden Court",[1200,940]),("D","East Gallery",[1820,818]),
             ("E","South Gallery",[1200,1380]),("F","Dining Terrace",[1200,685])]
    facilities = [dict(id=i,type=t,name=n,position=p,**({"accessPoint":p} if t=="ENTRANCE" else {}))
                  for i,t,n,p in [("ENTRY-N","ENTRANCE","North entrance",[210,45]),
                                  ("ENTRY-S","ENTRANCE","South entrance",[2190,1715]),
                                  ("ENTRY-W","ENTRANCE","West entrance",[175,810]),
                                  ("ENTRY-E","ENTRANCE","East entrance",[2225,810]),
                                  ("WC-N","RESTROOM","North restrooms",[215,200]),
                                  ("WC-S","RESTROOM","South restrooms",[2185,1570]),
                                  ("INFO","INFORMATION","Information desk",[950,810]),
                                  ("ATM-N","ATM","North ATM",[2190,200]),
                                  ("ATM-S","ATM","South ATM",[210,1560]),
                                  ("REST","REST_AREA","Garden seating",[1450,1035])]]
    DATA.mkdir(parents=True,exist_ok=True)
    for name,value in {"mall_layout":layout,"stores":dict(schemaVersion=1,stores=slots),
                       "zones":dict(schemaVersion=1,zones=[dict(id=i,name=n,labelPoint=p) for i,n,p in zones]),
                       "facilities":dict(schemaVersion=1,facilities=facilities)}.items():
        (DATA/f"{name}.json").write_text(json.dumps(value,ensure_ascii=False,indent=2)+"\n",encoding="utf-8")
    from preview_mall import render
    render()
    print(f"Generated {len(slots)} stores; categories: {dict(Counter(s['category'] for s in slots))}")


if __name__ == "__main__":
    generate()
