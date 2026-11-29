"""Optional source refresh: curated URLs -> small local transparent PNGs + manifest.

Install Pillow/PyMuPDF for this offline asset tool only. Gradle/Android use the
committed PNGs and never require Python, SVG decoding, network or an API key.
Raw downloads/contact sheets stay under ignored artifacts/.
"""
import hashlib,io,json,re,urllib.request,concurrent.futures
from collections import deque
from pathlib import Path
from PIL import Image,ImageChops,ImageDraw,ImageFont
import pymupdf as fitz

ROOT=Path(__file__).resolve().parents[1]
CACHE=ROOT/'artifacts/asset-research/raw';OUT=ROOT/'app/src/main/assets/brand_logos'

def transparent_png(raw,source):
    svg=raw.lstrip().startswith(b'<svg') or b'<svg' in raw[:500]
    transforms=[]
    if svg:
        if source.get('hex'):
            raw=re.sub(br'<svg\b',b'<svg fill="#'+source['hex'].encode()+b'"',raw,count=1)
            transforms.append('Monochrome source uses the documented brand color')
        doc=fitz.open(stream=raw,filetype='svg');page=doc[0]
        pix=page.get_pixmap(matrix=fitz.Matrix(768/max(page.rect.width,page.rect.height),768/max(page.rect.width,page.rect.height)),alpha=True)
        image=Image.frombytes('RGBA',(pix.width,pix.height),pix.samples)
        transforms.append('SVG rasterized with alpha; aspect ratio retained')
    else:
        image=Image.open(io.BytesIO(raw)).convert('RGBA')
    # Some official directory exports put the original mark on a white matte.
    # Remove only edge-connected near-white pixels, retaining enclosed whites,
    # colored brand plates, the mark's colors and its proportions.
    corners=[image.getpixel(p) for p in [(0,0),(image.width-1,0),(0,image.height-1),(image.width-1,image.height-1)]]
    matte=all(min(p[:3])>=244 and p[3]>=250 for p in corners)
    if matte:
        diff=ImageChops.difference(image.convert('RGB'),Image.new('RGB',image.size,'white')).convert('L').point(lambda v:255 if v>12 else 0)
        bounds=diff.getbbox()
        if bounds:image=image.crop(bounds)
    else:
        bounds=image.getchannel('A').getbbox()
        if bounds:image=image.crop(bounds)
    edge=source.get('maxEdge',192)-8
    image.thumbnail((edge,edge),Image.Resampling.LANCZOS)
    if matte:
        pixels=image.load();seen=set();queue=deque()
        for x in range(image.width):queue.extend(((x,0),(x,image.height-1)))
        for y in range(image.height):queue.extend(((0,y),(image.width-1,y)))
        while queue:
            x,y=queue.popleft()
            if (x,y) in seen or not (0<=x<image.width and 0<=y<image.height):continue
            seen.add((x,y));r,g,b,a=pixels[x,y]
            if min(r,g,b)<244:continue
            pixels[x,y]=(r,g,b,0)
            queue.extend(((x-1,y),(x+1,y),(x,y-1),(x,y+1)))
        transforms.append('Edge-connected near-white directory matte made transparent; enclosed whites preserved')
    bounds=image.getchannel('A').getbbox()
    if not bounds:raise ValueError('Empty logo')
    image=image.crop(bounds)
    result=Image.new('RGBA',(image.width+8,image.height+8));result.paste(image,(4,4))
    buffer=io.BytesIO();result.save(buffer,format='PNG',optimize=True)
    return buffer.getvalue(),result,transforms

def main():
    sources=json.loads((ROOT/'tools/brand_sources.json').read_text(encoding='utf8'))
    stores=json.loads((ROOT/'tools/tenant_catalog.json').read_text(encoding='utf8'))['stores']
    catalog={s['id']:s for s in stores}
    anchors={s['id'] for s in json.loads((ROOT/'app/src/main/assets/data/stores.json').read_text(encoding='utf8'))['stores'] if s['kind']=='ANCHOR'}
    CACHE.mkdir(parents=True,exist_ok=True);OUT.mkdir(parents=True,exist_ok=True)
    def convert(source):
        sid=source['storeId']
        try:
            if catalog[sid]['name']!=source['name']:raise ValueError('Source/catalog name mismatch')
            path=CACHE/(hashlib.sha256(source['url'].encode()).hexdigest()[:20]+'.source')
            if not path.exists():
                request=urllib.request.Request(source['url'],headers={'User-Agent':'FloreaAcademicMobileProject/1.0','Referer':source['page']})
                with urllib.request.urlopen(request,timeout=25) as response:raw=response.read()
                path.write_bytes(raw)
            raw=path.read_bytes();png,bitmap,transforms=transparent_png(raw,dict(source,maxEdge=256 if sid in anchors else 192))
            relative='brand_logos/'+sid.lower().replace('-','_')+'.png'
            (ROOT/'app/src/main/assets'/relative).write_bytes(png)
            return dict(storeId=sid,name=source['name'],asset=relative,width=bitmap.width,height=bitmap.height,
                        sourceUrl=source['url'],sourcePage=source['page'],license=source['license'],
                        sourceSha256=hashlib.sha256(raw).hexdigest(),sha256=hashlib.sha256(png).hexdigest(),
                        bytes=len(png),transforms=transforms)
        except Exception as error:
            print('Fallback',sid,source['name'],str(error))
            return dict(storeId=sid,name=source['name'],asset=None,reason='Source could not be decoded/downloaded: '+str(error))
    with concurrent.futures.ThreadPoolExecutor(max_workers=3) as executor:entries=list(executor.map(convert,sources['brands']))
    entries.extend(dict(storeId=s['storeId'],name=s['name'],asset=None,reason=s['reason']) for s in sources['fallbacks'])
    entries.sort(key=lambda e:e['storeId'])
    if len(entries)!=180 or len({e['storeId'] for e in entries})!=180:raise ValueError('Expected one logo/fallback entry per existing store')
    manifest=dict(schemaVersion=1,retrievedOn=sources['retrievedOn'],logos=entries)
    (ROOT/'app/src/main/assets/data/brand_logos.json').write_text(json.dumps(manifest,ensure_ascii=False,indent=2)+'\n',encoding='utf8')
    used={e['asset'].split('/')[-1] for e in entries if e['asset']}
    for p in OUT.glob('*.png'):
        if p.name not in used:p.unlink()
    lines=['# Nguồn logo thương hiệu — Floréa','','Ngày đối chiếu: '+sources['retrievedOn']+'. Logo nhận diện tenant mock; không thể hiện tài trợ/liên kết thương mại.',
           '','Ảnh được lưu local trong `app/src/main/assets/brand_logos/`; manifest `data/brand_logos.json` có nguồn, SHA-256, kích thước và biến đổi cho từng file. Không tải ảnh khi chạy app.',
           '','Nguồn AEON là directory chính thức; không suy diễn giấy phép mở cho nhãn hiệu. Với Commons, giữ license/attribution được ghi trên trang file. Simple Icons là bộ sưu tập CC0; quyền nhãn hiệu vẫn thuộc chủ sở hữu. Chưa xác minh quyền cho mục đích thương mại.',
           '','SVG được rasterize giữ alpha; ảnh directory có nền trắng được bỏ matte gần-trắng nối với biên, giữ trắng nằm kín trong logo. Không vẽ lại, đổi màu logo nhiều màu hoặc tạo logo giả cho tên hư cấu. File dài nhất 256 px, thêm lề alpha; giữ tỷ lệ. Raw/reference/contact sheets ở artifacts được ignore.',
           '','| Store | Brand | Local asset / fallback | Source / license |','|---|---|---|---|']
    source_by_id={s['storeId']:s for s in sources['brands']}
    for entry in entries:
        if entry['asset']:
            source=source_by_id[entry['storeId']]
            reference=f"[Source]({entry['sourcePage']}) · {entry['license']} · {source.get('attribution','')}"
            local=entry['asset']
        else:reference=entry['reason'];local='Tên thương hiệu'
        lines.append('| '+entry['storeId']+' | '+entry['name'].replace('|','/')+' | '+local+' | '+reference.replace('|','/')+' |')
    (ROOT/'docs/references/brand-asset-sources.md').write_text('\n'.join(lines)+'\n',encoding='utf8')
    ready=[e for e in entries if e['asset']]
    font=ImageFont.truetype('C:/Windows/Fonts/arial.ttf',15)
    for start in range(0,len(ready),40):
        batch=ready[start:start+40];sheet=Image.new('RGB',(1200,((len(batch)+4)//5)*130),'#F5F1E6');draw=ImageDraw.Draw(sheet)
        for i,e in enumerate(batch):
            x=i%5*240;y=i//5*130;im=Image.open(ROOT/'app/src/main/assets'/e['asset']);im.thumbnail((210,88))
            draw.rectangle((x+5,y+3,x+235,y+100),fill='#CED8C4');sheet.paste(im,(x+120-im.width//2,y+50-im.height//2),im)
            draw.text((x+5,y+104),e['storeId']+' '+e['name'][:23],font=font,fill='#294536')
        sheet.save(ROOT/f'artifacts/asset-research/verified-{start//40}.png')
    print('Logos',len(ready),'name fallbacks',180-len(ready),'PNG bytes',sum(e['bytes'] for e in ready))

if __name__=='__main__':main()
