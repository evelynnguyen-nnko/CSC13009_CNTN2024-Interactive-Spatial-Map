"""Meaningful negative checks: a green validation report must reject broken maps."""
import copy
import unittest

from validate_mall import load_bundle, validate, connected_grid
from shapely.geometry import box
from shapely.ops import unary_union


class MallValidationTest(unittest.TestCase):
    def setUp(self):
        self.bundle=load_bundle()

    def test_generated_assets_are_valid(self):
        errors,stats=validate(self.bundle)
        self.assertEqual([],errors)
        self.assertEqual(180,stats["total"])
        self.assertGreater(stats["walkableCells"],0)
        self.assertEqual(stats["walkableCells"],stats["reachableCells"])

    def test_missing_store_fails(self):
        self.bundle[1]["stores"].pop()
        errors,_=validate(self.bundle)
        self.assertIn("Expected exactly 180 stores",errors)

    def test_duplicate_id_fails(self):
        stores=self.bundle[1]["stores"]
        stores[1]["id"]=stores[0]["id"]
        errors,_=validate(self.bundle)
        self.assertIn("Invalid/duplicate store ID",errors)

    def test_positive_area_overlap_fails(self):
        stores=self.bundle[1]["stores"]
        stores[1]["geometry"]=copy.deepcopy(stores[0]["geometry"])
        errors,_=validate(self.bundle)
        self.assertTrue(any("Stores overlap:" in e for e in errors))

    def test_self_intersecting_polygon_fails(self):
        s=self.bundle[1]["stores"][0]
        s["geometry"]={"type":"polygon","vertices":[[260,80],[600,340],[260,340],[600,80]]}
        errors,_=validate(self.bundle)
        self.assertTrue(any("Invalid store geometry:" in e for e in errors))

    def test_door_inside_store_fails(self):
        s=self.bundle[1]["stores"][0]
        s["frontage"]["segment"]=[[400,200],[420,200]]
        errors,_=validate(self.bundle)
        self.assertTrue(any("Door not on actual shape edge:" in e for e in errors))

    def test_disconnected_walkway_fails(self):
        public=unary_union([box(0,0,40,40),box(70,0,100,40)])
        cells,reached=connected_grid(public,[],(0,0,100,50),(0,0))
        self.assertGreater(len(cells),len(reached))

    def test_semantic_catalog_preserved(self):
        import json
        from validate_mall import ROOT
        catalog=json.loads((ROOT/"tools/tenant_catalog.json").read_text(encoding="utf-8"))["stores"]
        actual={s["id"]:s for s in self.bundle[1]["stores"]}
        self.assertEqual(180,len(catalog))
        for original in catalog:
            for field,value in original.items():
                self.assertEqual(value,actual[original["id"]][field])

    def test_unallocated_corner_gap_fails(self):
        from validate_mall import polygon
        from mall_geometry import vertices
        store=next(s for s in self.bundle[1]["stores"] if s['kind']=='SHOP' and len(vertices(s['geometry']))<=6)
        inset=polygon(store['geometry']).buffer(-2,join_style='mitre')
        store['geometry']={'type':'polygon','vertices':list(inset.exterior.coords)[:-1]}
        errors,_=validate(self.bundle)
        self.assertIn('Unallocated gaps/corner cutouts in floor',errors)

    def test_revision3_regular_shops_are_rectangular(self):
        from mall_geometry import vertices
        layout,sd,_,_=self.bundle
        outline=vertices(layout['outline'])
        self.assertEqual(4,len(outline))
        for a,b in zip(outline,outline[1:]+outline[:1]):
            self.assertTrue(a[0]==b[0] or a[1]==b[1])
        stores=sd['stores']
        self.assertEqual(178,sum(s['geometry']['type']=='rectangle' for s in stores))
        for s in stores:
            self.assertLessEqual(len(vertices(s['geometry'])),6)
            if s['kind']=='SHOP':self.assertEqual('rectangle',s['geometry']['type'])


if __name__=="__main__":
    unittest.main()
