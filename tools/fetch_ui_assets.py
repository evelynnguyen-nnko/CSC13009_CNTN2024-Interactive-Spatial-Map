"""Optional, network-only refresh of the locally bundled fonts/Lucide vectors.

Not required by Gradle. Runtime never fetches fonts or icons from the network.
"""
import hashlib,json,re,sys,urllib.request,xml.etree.ElementTree as ET
from pathlib import Path

ROOT=Path(__file__).resolve().parents[1]
RES=ROOT/'app/src/main/res';LICENSES=ROOT/'app/src/main/assets/licenses'
LUCIDE='44bfe3f3ba0ec3667e1d282aa639e9f1c9bfb975'
FILES={
 'res/font/be_vietnam_pro_regular.ttf':'https://raw.githubusercontent.com/google/fonts/main/ofl/bevietnampro/BeVietnamPro-Regular.ttf',
 'res/font/be_vietnam_pro_semibold.ttf':'https://raw.githubusercontent.com/google/fonts/main/ofl/bevietnampro/BeVietnamPro-SemiBold.ttf',
 'res/font/cormorant_garamond_medium.ttf':'https://raw.githubusercontent.com/CatharsisFonts/Cormorant/master/fonts/ttf/CormorantGaramond-Medium.ttf',
 'assets/licenses/be-vietnam-pro-OFL.txt':'https://raw.githubusercontent.com/google/fonts/main/ofl/bevietnampro/OFL.txt',
 'assets/licenses/cormorant-OFL.txt':'https://raw.githubusercontent.com/CatharsisFonts/Cormorant/master/OFL.txt',
 'assets/licenses/lucide-ISC.txt':f'https://raw.githubusercontent.com/lucide-icons/lucide/{LUCIDE}/LICENSE',
 'assets/licenses/lucide-lab-ISC.txt':'https://raw.githubusercontent.com/lucide-icons/lucide-lab/main/LICENSE',
}

def fetch(url):
    with urllib.request.urlopen(urllib.request.Request(url,headers={'User-Agent':'Florea-Mobile-Midterm'}),timeout=25) as response:
        return response.read()

def normalize_path(value):
    """Separate compact SVG arc flags (e.g. 0010) for Android PathParser."""
    number=re.compile(r'[-+]?(?:\d*\.\d+|\d+\.?\d*)(?:[eE][-+]?\d+)?')
    arities={'M':2,'L':2,'H':1,'V':1,'C':6,'S':4,'Q':4,'T':2,'A':7}
    out=[];pos=0;command=None;index=0
    while pos<len(value):
        if value[pos] in ' ,\t\n\r':pos+=1;continue
        if value[pos].isalpha():
            command=value[pos];out.append(command);pos+=1;index=0
            if command.upper()=='Z':command=None
            continue
        if command is None:raise ValueError('SVG number without command')
        if command.upper()=='A' and index%7 in (3,4):
            if value[pos] not in '01':raise ValueError('Invalid arc flag')
            token=value[pos];pos+=1
        else:
            match=number.match(value,pos)
            if not match:raise ValueError('Invalid SVG path')
            token=match[0];pos=match.end()
        out.append(token+',');index=(index+1)%arities[command.upper()]
    return ''.join(out).replace(',Z','Z').replace(',z','z').rstrip(',')

# White glyphs drawn on the coloured category badge of the Canvas map.
CATEGORY_ICONS={'cat_fashion':'shirt','cat_food':'utensils','cat_beauty':'sparkles','cat_jewelry':'gem',
                'cat_home':'sofa','cat_tech':'smartphone','cat_entertainment':'clapperboard',
                'cat_services':'concierge-bell'}

def drawable(svg,filled=False,color='@color/forest_green'):
    root=ET.fromstring(svg);paths=[]
    for element in root:
        tag=element.tag.split('}')[-1];a=element.attrib;d=None
        if tag=='path':d=a['d']
        elif tag=='circle':
            x,y,r=map(float,(a['cx'],a['cy'],a['r']))
            d=f'M{x-r},{y}a{r},{r} 0,1 0,{r*2},0a{r},{r} 0,1 0,{-r*2},0'
        elif tag=='line':d=f'M{a["x1"]},{a["y1"]}L{a["x2"]},{a["y2"]}'
        elif tag=='rect':
            x,y,w,h=map(float,(a.get('x',0),a.get('y',0),a['width'],a['height']));r=float(a.get('rx',0))
            d=f'M{x+r},{y}H{x+w-r}Q{x+w},{y} {x+w},{y+r}V{y+h-r}Q{x+w},{y+h} {x+w-r},{y+h}H{x+r}Q{x},{y+h} {x},{y+h-r}V{y+r}Q{x},{y} {x+r},{y}Z'
        elif tag in ('polyline','polygon'):d='M'+' L'.join(a['points'].strip().split())+('Z' if tag=='polygon' else '')
        if d:paths.append(f'    <path android:pathData="{normalize_path(d)}" android:fillColor="'+(color if filled else '@android:color/transparent')+f'" android:strokeColor="{color}" android:strokeWidth="1.8" android:strokeLineCap="round" android:strokeLineJoin="round" />')
    if not paths:raise ValueError('Unsupported SVG')
    return '<vector xmlns:android="http://schemas.android.com/apk/res/android" android:width="24dp" android:height="24dp" android:viewportWidth="24" android:viewportHeight="24">\n'+'\n'.join(paths)+'\n</vector>\n'

def main():
    category_only='--category-icons' in sys.argv
    sources=[]
    index=ROOT/'docs/references/ui-asset-sources.json'
    if category_only:
        sources=[s for s in json.loads(index.read_text(encoding='utf8')) if '/ic_cat_' not in s['file'].replace('\\','/')]
    for relative,url in ({} if category_only else FILES).items():
        data=fetch(url);path=ROOT/'app/src/main'/relative;path.parent.mkdir(parents=True,exist_ok=True);path.write_bytes(data)
        sources.append(dict(file=relative,url=url,sha256=hashlib.sha256(data).hexdigest(),bytes=len(data)))
    icons={'search':'search','close':'x','chevron':'chevron-up','heart_outline':'heart','locate':'map-pin',
           'reset':'rotate-ccw','legend':'info','leaf':'leaf','entrance':'door-open',
           'restroom':'toilet','atm':'banknote','facility_info':'info',
           'escalator':'https://raw.githubusercontent.com/lucide-icons/lucide-lab/main/icons/escalator-arrow-up-right.svg'}
    for name,slug in ({} if category_only else icons).items():
        url=slug if slug.startswith('https://') else f'https://raw.githubusercontent.com/lucide-icons/lucide/{LUCIDE}/icons/{slug}.svg'
        data=fetch(url);target=RES/'drawable'/f'ic_{name}.xml';target.write_text(drawable(data),encoding='utf8')
        if slug=='heart':(RES/'drawable/ic_heart_filled.xml').write_text(drawable(data,True),encoding='utf8')
        sources.append(dict(file=str(target.relative_to(ROOT)),url=url,sha256=hashlib.sha256(data).hexdigest(),transformation='SVG elements to Android VectorDrawable; stroke 1.8, forest tint'))
    from concurrent.futures import ThreadPoolExecutor
    urls={name:f'https://raw.githubusercontent.com/lucide-icons/lucide/{LUCIDE}/icons/{slug}.svg' for name,slug in CATEGORY_ICONS.items()}
    with ThreadPoolExecutor(8) as pool:downloaded=dict(zip(urls,pool.map(fetch,urls.values())))
    for name,slug in CATEGORY_ICONS.items():
        url=urls[name]
        data=downloaded[name];target=RES/'drawable'/f'ic_{name}.xml';target.write_text(drawable(data,color='@color/ivory_paper'),encoding='utf8')
        sources.append(dict(file=str(target.relative_to(ROOT)),url=url,sha256=hashlib.sha256(data).hexdigest(),transformation='SVG elements to Android VectorDrawable; stroke 1.8, ivory tint for category badge'))
    index.write_text(json.dumps(sources,ensure_ascii=False,indent=2)+'\n',encoding='utf8')
    print('Bundled category badge icons' if category_only else 'Bundled 3 font files, 13 Lucide/Lucide Lab icons, category badge icons and license notices')

if __name__=='__main__':main()
