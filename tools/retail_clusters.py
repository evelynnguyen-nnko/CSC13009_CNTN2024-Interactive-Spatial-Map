"""Authored tenant placement on the approved, unchanged Katy Mills parcels.

Parcel numbers are the stable KATY block indices in floor_plan.build_geometry.
This allocates operators to existing lots; it never edits a wall or walkway.
"""
from collections import Counter

CATEGORY_PARCELS = {
    # Cinema / games / children: the west court around CGV.
    'ENTERTAINMENT': [9, 10, 11, 25, 6, 7, 8, 87],
    # Garden-facing beauty boutiques and the next two west retail rows.
    'BEAUTY_WELLNESS': [26, 27, 28, 29, 30, 31, 43, 44, 45, 46,
                        47, 48, 49, 50, 162, 163, 164, 165, 166, 167],
    # Two home destinations: southwest KOHNAN and northeast MUJI.
    'HOME_LIFESTYLE': [13, 14, 38, 32, 179, 33, 34, 35, 36, 37, 39, 40,
                       41, 42, 51, 52, 53, 12, 24, 111, 143, 144, 145, 146, 147],
    # All food-court counters, restaurants on adjoining galleries and cafes.
    'FOOD_BEVERAGE': [61, 62, 76, 80, 93, 94, 95, 169, 170, 171, 172,
                      173, 174, 175, 176, 177, 178, 86, 88, 89, 90, 91, 56,
                      58, 60, 68, 69, 54, 55, 98, 102, 96, 100, 97, 74,
                      78, 75, 77, 82, 57, 59, 73],
    # A connected shopping precinct on both sides of the central-east gallery.
    'JEWELRY_ACCESSORIES': [99, 101, 107, 106, 105, 104, 79, 81, 84,
                             0, 1, 2, 3, 83, 85, 124, 123, 125],
    # Electronics comparison-shopping strip, immediately east of accessories.
    'TECHNOLOGY': [5, 108, 109, 113, 118, 121, 115, 116, 114, 120, 112, 117],
    # Bookstores in the large southern lots, small services by the entrance.
    'SERVICES_SPECIALTY': [15, 16, 63, 64, 65, 66, 67, 70, 71, 72],
    # Fashion anchors and their neighbouring north/east/southeast galleries.
    'FASHION_SPORTS': [17, 18, 19, 20, 21, 22, 23, 4, 92, 103, 110, 119,
                        122, 126, 127, 128, 129, 130, 131, 132, 133, 134,
                        135, 136, 137, 138, 139, 140, 141, 142, 148, 149,
                        150, 151, 152, 153, 154, 155, 156, 157, 158, 159,
                        160, 161, 168],
}

# A few deliberate destinations; anchors remain in their approved footprints.
PINNED = {9: 'CGV', 13: 'KOHNAN', 24: 'MUJI', 23: 'UNIQLO', 21: 'H&M',
          10: 'Timezone', 11: 'tiNiWorld', 25: 'MyKingdom', 6: 'LEGO',
          111: 'MINISO'}

# Within each cluster, larger-format operators receive larger available lots.
# The rest retain catalog order, then get decreasing parcel areas.
LARGE_FORMAT = {
    'FASHION_SPORTS': ['Decathlon', 'Urban Revivo', 'GAP', 'Mango', 'Tommy Hilfiger', 'Nike',
                       'Adidas', 'Levi\'s', 'Calvin Klein', 'Lacoste'],
    'HOME_LIFESTYLE': ['JYSK', 'Nitori', 'Index Living Mall', 'BAYA', 'JAJU',
                       'Daiso', "Home's Harmony", 'Petemo', 'AEON Bicycle'],
    'BEAUTY_WELLNESS': ['Watsons', 'Guardian', 'Beauty Box', 'Bath & Body Works'],
    'FOOD_BEVERAGE': ['Haidilao', 'Manwah', 'GoGi House', 'Sumo Yakiniku',
                      "Pizza 4P's", 'Kichi-Kichi', 'Hotpot Story', 'Chang Kang Kung',
                      'Pizza Hut', 'Ippudo', 'ThaiExpress', 'McDonald\'s', 'KFC',
                      'Texas Chicken', 'Marukame Udon', 'Bonchon', 'Pepper Lunch',
                      'Sukiya', 'Boat Noodle', 'Lotus Bowl', 'Starbucks',
                      'The Coffee House', 'Highlands Coffee', 'Phúc Long',
                      'Trung Nguyên Legend', 'Paris Baguette', 'TOUS les JOURS',
                      'BreadTalk', 'Yamazaki', 'Chateraise'],
    'JEWELRY_ACCESSORIES': ['Samsonite', 'Coach', 'Charles & Keith', 'PEDRO',
                             'ALDO', 'LYN', 'PNJ', 'Bảo Tín Mạnh Hải'],
    'TECHNOLOGY': ['Samsung', 'Sony', 'Xiaomi', 'Huawei', 'Dyson', 'Oppo', 'Vivo'],
    'SERVICES_SPECIALTY': ['FAHASA', 'Phương Nam Bookstore', 'Pharmacity',
                            'Long Châu', 'Gallery Gifts', 'Art Paper Club'],
    'ENTERTAINMENT': ['Dream Games', 'Playtime', 'Botanical Arcade'],
}


def assign_tenants(lots, catalog):
    indices = [i for group in CATEGORY_PARCELS.values() for i in group]
    if len(indices) != len(set(indices)) or set(indices) != set(range(len(lots))):
        raise ValueError('Functional clusters must allocate every parcel exactly once')
    counts = Counter(s['category'] for s in catalog)
    if counts != Counter({c: len(ids) for c, ids in CATEGORY_PARCELS.items()}):
        raise ValueError('Cluster capacities must match the unchanged tenant catalog')
    pool = {s['name']: dict(s) for s in catalog}
    assigned = []
    for category, indices in CATEGORY_PARCELS.items():
        available = []
        for index in indices:
            lot = lots[index]
            name = PINNED.get(index)
            if name:
                tenant = pool.pop(name)
                if tenant['category'] != category or (lot['anchor'] and lot['anchor'] != name):
                    raise ValueError('Pinned operator does not fit its category/anchor')
                assigned.append((lot, tenant))
            else:
                if lot['anchor']:
                    raise ValueError('An approved anchor must stay in place')
                available.append(lot)
        available.sort(key=lambda lot: (-lot['polygon'].area, lot['blockId']))
        operators = [s for s in pool.values() if s['category'] == category]
        rank = {name: i for i, name in enumerate(LARGE_FORMAT.get(category, []))}
        operators.sort(key=lambda s: rank.get(s['name'], len(rank)))
        if len(available) != len(operators):
            raise ValueError('Cluster has an unassigned operator or parcel')
        for lot, tenant in zip(available, operators):
            assigned.append((lot, pool.pop(tenant['name'])))
    if pool or len(assigned) != 180:
        raise ValueError('Expected all 180 operators to be placed once')
    return assigned
