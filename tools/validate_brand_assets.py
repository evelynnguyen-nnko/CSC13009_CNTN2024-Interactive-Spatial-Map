"""Validate the bundled, offline logo contract against all 180 existing tenants."""
import hashlib,json
from pathlib import Path
from PIL import Image

ROOT=Path(__file__).resolve().parents[1]
def main():
    catalog=json.loads((ROOT/'tools/tenant_catalog.json').read_text(encoding='utf8'))['stores']
    expected={s['id']:s['name'] for s in catalog}
    entries=json.loads((ROOT/'app/src/main/assets/data/brand_logos.json').read_text(encoding='utf8'))['logos']
    assert len(entries)==180 and {e['storeId']:e['name'] for e in entries}==expected, 'Logo manifest/catalog mismatch'
    used=set();decoded_bytes=0;ready=0
    for entry in entries:
        if not entry['asset']:
            assert entry.get('reason'), 'Fallback needs an explanation'
            continue
        path=ROOT/'app/src/main/assets'/entry['asset'];used.add(path.name)
        data=path.read_bytes();assert hashlib.sha256(data).hexdigest()==entry['sha256'], 'Logo hash mismatch'
        with Image.open(path) as image:
            assert image.format=='PNG' and image.mode=='RGBA', 'Expected transparent RGBA PNG'
            assert max(image.size)<=256 and image.size==(entry['width'],entry['height']), 'Image size mismatch'
            assert image.getchannel('A').getbbox(), 'Empty logo'
            assert all(image.getpixel(p)[3]==0 for p in [(0,0),(image.width-1,0),(0,image.height-1),(image.width-1,image.height-1)]), 'Opaque outer matte'
            decoded_bytes+=image.width*image.height*4
        assert entry['sourceUrl'].startswith('https://') and entry['sourcePage'].startswith('https://'), 'Missing source'
        ready+=1
    assert used=={p.name for p in (ROOT/'app/src/main/assets/brand_logos').glob('*.png')}, 'Orphan/missing image'
    assert decoded_bytes<=12*1024*1024, 'Logo memory budget exceeded'
    print(f'PASS: 180 manifest IDs; {ready} local RGBA logos; {180-ready} explicit name fallbacks; {decoded_bytes} decoded bytes')

if __name__=='__main__':main()
