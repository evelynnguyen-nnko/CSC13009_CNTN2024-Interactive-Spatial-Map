"""Meaningful negative checks: a green validation report must reject broken maps."""
import copy
import unittest

from mall_geometry import rectangle
from validate_mall import load_bundle, validate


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
        self.assertTrue(any("Invalid/nonconvex geometry:" in e for e in errors))

    def test_door_inside_store_fails(self):
        s=self.bundle[1]["stores"][0]
        s["frontage"]["segment"]=[[400,200],[420,200]]
        errors,_=validate(self.bundle)
        self.assertTrue(any("Door not on actual shape edge:" in e for e in errors))

    def test_disconnected_walkway_fails(self):
        self.bundle[0]["walkways"].append(dict(id="ISOLATED",geometry=rectangle(250,100,8,40)))
        errors,_=validate(self.bundle)
        self.assertIn("Disconnected public walkway cells",errors)


if __name__=="__main__":
    unittest.main()
