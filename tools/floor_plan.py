"""Revision 3: explicit orthogonal retail blocks and measured frontage bays.

No Voronoi, random seeds, polygon subdivision or automatic area quotas. Every
block has a chosen depth, frontage widths and public-facing side. Shapely only
assembles/checks these authored shapes offline; Android receives fixed vertices.
"""
from shapely.geometry import Polygon,box
from shapely.ops import unary_union

OUTLINE=[(60,60),(2940,60),(2940,1940),(60,1940)]
LOOP=[(450,450),(1250,450),(1250,380),(2550,380),(2550,1450),
      (1900,1450),(1900,1550),(450,1550),(450,450)]
GARDEN=[(1470,1110),(1590,1110),(1590,1250),(1470,1250)]


def simple_points(polygon):
    points=list(polygon.exterior.coords)[:-1]
    changed=True
    while changed and len(points)>3:
        changed=False
        for i,p in enumerate(points):
            a,b=points[i-1],points[(i+1)%len(points)]
            if abs((p[0]-a[0])*(b[1]-p[1])-(p[1]-a[1])*(b[0]-p[0]))<1e-7:
                points.pop(i);changed=True;break
    return [[round(x,5),round(y,5)] for x,y in points]


def shape(polygon):
    points=simple_points(polygon)
    if len(points)==4 and abs(polygon.area-polygon.envelope.area)<0.00001:
        x,y,r,b=polygon.bounds
        return dict(type="rectangle",x=x,y=y,width=r-x,height=b-y)
    return dict(type="polygon",vertices=points)


def build_geometry():
    floor=Polygon(OUTLINE);garden=Polygon(GARDEN)
    blocks=[];lots=[]

    def block(name,x,y,w,h,zone,rows=None,anchor=None,polygon=None):
        envelope=polygon if polygon is not None else box(x,y,x+w,y+h)
        bid=f"BLOCK-{len(blocks):02d}"
        blocks.append(envelope)
        if anchor:
            lots.append(dict(polygon=envelope,blockId=bid,blockName=name,zoneId=zone,kind="ANCHOR",anchor=anchor))
            return
        for ry,depth,widths in rows:
            assert sum(widths)==w,(name,"frontage does not fill block")
            cursor=x
            for width in widths:
                lots.append(dict(polygon=box(cursor,ry,cursor+width,ry+depth),blockId=bid,blockName=name,
                                 zoneId=zone,kind="SHOP",anchor=None))
                cursor+=width
        own=[lot["polygon"] for lot in lots if lot["blockId"]==bid]
        assert unary_union(own).symmetric_difference(envelope).area<0.001,name

    def row(name,x,y,w,h,widths,zone):
        block(name,x,y,w,h,zone,[(y,h,widths)])

    # Anchors are destinations with practical entrance recesses at two corners.
    # These two L shapes wrap actual public foyers; ordinary shops stay rectangular.
    block("ANCHOR-NW",60,60,720,330,"A",anchor="UNIQLO",
          polygon=Polygon([(60,60),(780,60),(780,260),(650,260),(650,390),(60,390)]))
    block("ANCHOR-NE",2610,60,330,530,"D",anchor="H&M")
    block("ANCHOR-SW",510,1050,420,440,"B",anchor="CGV")
    block("ANCHOR-S",1320,1610,520,330,"E",anchor="MUJI")
    block("ANCHOR-SE",2610,1510,330,430,"E",anchor="KOHNAN",
          polygon=Polygon([(2750,1510),(2940,1510),(2940,1940),(2610,1940),(2610,1630),(2750,1630)]))

    # North perimeter: medium/deep stores, separated by genuine entrance halls.
    row("NORTH-WEST",780,60,410,330,[140,120,150],"A")
    row("NORTH-CENTRAL",1310,60,790,260,[110,85,100,90,120,85,105,95],"A")
    row("NORTH-EAST",2200,60,410,260,[90,110,100,110],"A")

    # West wing: corner retailers + a compact double-fronted local gallery.
    row("WEST-CORNER",60,390,180,310,[180],"B")
    block("WEST-ENTRY-SHOPS",240,390,150,310,"B",
          [(390,155,[150]),(545,155,[150])])
    block("WEST-GALLERY",60,780,330,350,"B",
          [(780,175,[120,90,120]),(955,175,[100,130,100])])
    block("WEST-SOUTH",60,1210,330,300,"B",
          [(1210,150,[110,120,100]),(1360,150,[330])])

    # East perimeter faces the main loop; the main entrance aligns with cross hall.
    block("EAST-NORTH",2610,590,330,340,"D",
          [(590,110,[330]),(700,120,[330]),(820,110,[330])])
    block("EAST-SOUTH",2610,1050,330,460,"D",
          [(1050,110,[330]),(1160,130,[330]),(1290,100,[330]),(1390,120,[330])])

    # Boutique neighbourhood: four small islands, unequal depths and bay widths.
    # Back-to-back shops face north/south public alleys, with one clear side link.
    block("BOUTIQUE-NW",510,510,380,190,"B",
          [(510,90,[90,100,85,105]),(600,100,[120,80,95,85])])
    block("BOUTIQUE-NE",970,510,340,190,"B",
          [(510,110,[70,95,85,90]),(620,80,[100,75,90,75])])
    block("BOUTIQUE-SW",510,780,380,150,"B",
          [(780,70,[110,85,95,90]),(850,80,[70,85,75,80,70])])
    block("BOUTIQUE-SE",970,780,340,150,"B",
          [(780,80,[80,90,75,95]),(860,70,[95,70,85,90])])

    # Dining wing has larger restaurant bays and a terrace served from both ends.
    block("DINING-NORTH",1410,440,640,230,"F",
          [(440,110,[100,120,95,105,110,110]),(550,120,[150,110,130,120,130])])
    block("DINING-SOUTH",1410,750,640,180,"F",
          [(750,90,[80,100,90,85,95,100,90]),(840,90,[140,110,120,150,120])])
    row("FOOD-COUNTERS",2050,440,440,100,[90,85,95,80,90],"F")
    block("TERRACE-RESTAURANTS",2370,610,120,250,"F",[(610,125,[120]),(735,125,[120])])

    # South interior: entertainment frontage, home/tech bays and a garden recess.
    block("CINEMA-NORTH-SHOPS",930,1050,380,190,"B",
          [(1050,90,[95,105,80,100]),(1140,100,[130,110,140])])
    block("CINEMA-SOUTH-SHOPS",930,1310,380,180,"B",
          [(1310,90,[120,140,120]),(1400,90,[100,80,110,90])])
    row("EAST-INNER-NORTH",1650,1050,840,150,[110,90,120,100,95,115,100,110],"D")
    row("EAST-INNER-SOUTH",1650,1270,840,120,[100,115,90,120,105,100,110,100],"D")
    row("GARDEN-FRONT",1410,1310,240,80,[130,110],"C")
    row("GARDEN-SOUTH",1410,1390,430,100,[70,80,65,75,70,70],"C")

    # South outer promenade: a shallow double-sided arcade and anchor approaches.
    row("SOUTH-WEST-UPPER",60,1510,330,210,[80,90,70,90],"E")
    row("SOUTH-WEST-LOWER",60,1800,330,140,[110,100,120],"E")
    row("SOUTH-ARCADE-N",510,1610,690,130,[100,120,110,130,115,115],"E")
    row("SOUTH-ARCADE-S",510,1820,690,120,[120,100,130,110,115,115],"E")
    row("SOUTH-EAST-N",1960,1510,530,190,[120,90,110,95,115],"E")
    row("SOUTH-EAST-S",1960,1780,530,160,[150,120,140,120],"E")

    assert len(lots)==169,len(lots)
    occupied=unary_union([lot["polygon"] for lot in lots])
    public=floor.difference(occupied.union(garden))
    # Eleven small kiosks on selected broad public edges, never in shop back walls.
    kiosks=[(930,450,48,34,"A"),(1750,380,48,34,"A"),(450,960,44,32,"B"),
            (800,1550,48,34,"E"),(2550,1200,44,32,"D"),(1560,990,48,34,"C"),
            (2430,570,46,30,"F"),(2430,895,46,30,"F"),(2090,880,50,34,"F"),
            (2240,1740,42,30,"E"),(220,740,44,30,"B")]
    for x,y,w,h,zone in kiosks:
        p=box(x-w/2,y-h/2,x+w/2,y+h/2)
        assert public.covers(p),(x,y)
        lots.append(dict(polygon=p,blockId="KIOSKS",zoneId=zone,kind="KIOSK",anchor=None))
    assert len(lots)==180
    return floor,public,garden,blocks,lots
