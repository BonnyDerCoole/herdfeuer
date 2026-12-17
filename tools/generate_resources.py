"""Writes all Herdfeuer model/blockstate/data JSON files (except language files)."""
import json
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
ASSETS = ROOT / 'src/main/resources/assets/herdfeuer'
DATA = ROOT / 'src/main/resources/data/herdfeuer'
MC_TAGS = ROOT / 'src/main/resources/data/minecraft/tags'


def write(path, obj):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(obj, indent=2, ensure_ascii=False) + '\n', encoding='utf-8')


# ---------------------------------------------------------------------------
# Blockstates
# ---------------------------------------------------------------------------
for name in ('glutkristall_erz', 'glutstein', 'glutglas', 'wegstein'):
    write(ASSETS / f'blockstates/{name}.json', {'variants': {'': {'model': f'herdfeuer:block/{name}'}}})
write(ASSETS / 'blockstates/herdfeuer.json', {'variants': {
    'lit=false': {'model': 'herdfeuer:block/herdfeuer_off'},
    'lit=true': {'model': 'herdfeuer:block/herdfeuer_on'},
}})

# ---------------------------------------------------------------------------
# Block models
# ---------------------------------------------------------------------------
for name in ('glutkristall_erz', 'glutstein'):
    write(ASSETS / f'models/block/{name}.json', {'parent': 'minecraft:block/cube_all', 'textures': {'all': f'herdfeuer:block/{name}'}})
write(ASSETS / 'models/block/glutglas.json', {
    'parent': 'minecraft:block/cube_all',
    'render_type': 'minecraft:translucent',
    'textures': {'all': 'herdfeuer:block/glutglas'},
})

write(ASSETS / 'models/block/wegstein.json', {
    'parent': 'minecraft:block/block',
    'textures': {
        'side': 'herdfeuer:block/wegstein_side',
        'top': 'herdfeuer:block/wegstein_top',
        'crystal': 'herdfeuer:block/wegstein_crystal',
        'particle': 'herdfeuer:block/wegstein_side',
    },
    'elements': [
        {
            'name': 'base',
            'from': [4, 0, 4], 'to': [12, 2, 12],
            'faces': {
                'down': {'texture': '#top', 'uv': [0, 0, 16, 16], 'cullface': 'down'},
                'up': {'texture': '#top', 'uv': [0, 0, 16, 16]},
                'north': {'texture': '#side', 'uv': [0, 14, 16, 16]},
                'south': {'texture': '#side', 'uv': [0, 14, 16, 16]},
                'west': {'texture': '#side', 'uv': [0, 14, 16, 16]},
                'east': {'texture': '#side', 'uv': [0, 14, 16, 16]},
            },
        },
        {
            'name': 'pillar',
            'from': [5, 2, 5], 'to': [11, 11, 11],
            'faces': {
                'down': {'texture': '#top', 'uv': [0, 0, 16, 16]},
                'up': {'texture': '#top', 'uv': [0, 0, 16, 16]},
                'north': {'texture': '#side', 'uv': [0, 0, 16, 16]},
                'south': {'texture': '#side', 'uv': [0, 0, 16, 16]},
                'west': {'texture': '#side', 'uv': [0, 0, 16, 16]},
                'east': {'texture': '#side', 'uv': [0, 0, 16, 16]},
            },
        },
        {
            'name': 'crystal',
            'from': [4, 11, 4], 'to': [12, 16, 12],
            'faces': {
                'down': {'texture': '#crystal', 'uv': [0, 0, 16, 16]},
                'up': {'texture': '#crystal', 'uv': [0, 0, 16, 16]},
                'north': {'texture': '#crystal', 'uv': [0, 0, 16, 16]},
                'south': {'texture': '#crystal', 'uv': [0, 0, 16, 16]},
                'west': {'texture': '#crystal', 'uv': [0, 0, 16, 16]},
                'east': {'texture': '#crystal', 'uv': [0, 0, 16, 16]},
            },
        },
    ],
})


def brazier_model(state_on):
    suffix = 'on' if state_on else 'off'
    return {
        'parent': 'minecraft:block/block',
        'textures': {
            'side': f'herdfeuer:block/herdfeuer_side_{suffix}',
            'top': f'herdfeuer:block/herdfeuer_top_{suffix}',
            'embers': f'herdfeuer:block/herdfeuer_embers_{suffix}',
            'particle': f'herdfeuer:block/herdfeuer_side_{suffix}',
        },
        'elements': [
            {
                'name': 'base',
                'from': [0, 0, 0], 'to': [16, 3, 16],
                'faces': {
                    'down': {'texture': '#top', 'uv': [0, 0, 16, 16], 'cullface': 'down'},
                    'up': {'texture': '#top', 'uv': [0, 0, 16, 16]},
                    'north': {'texture': '#side', 'uv': [0, 13, 16, 16]},
                    'south': {'texture': '#side', 'uv': [0, 13, 16, 16]},
                    'west': {'texture': '#side', 'uv': [0, 13, 16, 16]},
                    'east': {'texture': '#side', 'uv': [0, 13, 16, 16]},
                },
            },
            {
                'name': 'bowl',
                'from': [1, 3, 1], 'to': [15, 7, 15],
                'faces': {
                    'down': {'texture': '#top', 'uv': [1, 1, 15, 15]},
                    'up': {'texture': '#top', 'uv': [0, 0, 16, 16]},
                    'north': {'texture': '#side', 'uv': [0, 0, 16, 16]},
                    'south': {'texture': '#side', 'uv': [0, 0, 16, 16]},
                    'west': {'texture': '#side', 'uv': [0, 0, 16, 16]},
                    'east': {'texture': '#side', 'uv': [0, 0, 16, 16]},
                },
            },
            {
                'name': 'embers',
                'from': [3, 7, 3], 'to': [13, 10, 13],
                'faces': {
                    'down': {'texture': '#embers', 'uv': [0, 0, 16, 16]},
                    'up': {'texture': '#embers', 'uv': [0, 0, 16, 16]},
                    'north': {'texture': '#embers', 'uv': [0, 0, 16, 16]},
                    'south': {'texture': '#embers', 'uv': [0, 0, 16, 16]},
                    'west': {'texture': '#embers', 'uv': [0, 0, 16, 16]},
                    'east': {'texture': '#embers', 'uv': [0, 0, 16, 16]},
                },
            },
            {
                'name': 'log_a',
                'from': [2, 8, 6], 'to': [14, 11, 10],
                'faces': {
                    'down': {'texture': '#embers', 'uv': [0, 0, 16, 16]},
                    'up': {'texture': '#embers', 'uv': [0, 0, 16, 16]},
                    'north': {'texture': '#embers', 'uv': [0, 0, 16, 16]},
                    'south': {'texture': '#embers', 'uv': [0, 0, 16, 16]},
                    'west': {'texture': '#embers', 'uv': [0, 0, 16, 16]},
                    'east': {'texture': '#embers', 'uv': [0, 0, 16, 16]},
                },
            },
            {
                'name': 'log_b',
                'from': [6, 8, 2], 'to': [10, 11, 14],
                'faces': {
                    'down': {'texture': '#embers', 'uv': [0, 0, 16, 16]},
                    'up': {'texture': '#embers', 'uv': [0, 0, 16, 16]},
                    'north': {'texture': '#embers', 'uv': [0, 0, 16, 16]},
                    'south': {'texture': '#embers', 'uv': [0, 0, 16, 16]},
                    'west': {'texture': '#embers', 'uv': [0, 0, 16, 16]},
                    'east': {'texture': '#embers', 'uv': [0, 0, 16, 16]},
                },
            },
        ],
    }


write(ASSETS / 'models/block/herdfeuer_off.json', brazier_model(False))
write(ASSETS / 'models/block/herdfeuer_on.json', brazier_model(True))

# ---------------------------------------------------------------------------
# Item models
# ---------------------------------------------------------------------------
for name in ('glutkristall_erz', 'glutstein', 'glutglas'):
    write(ASSETS / f'models/item/{name}.json', {'parent': f'herdfeuer:block/{name}'})
for name in ('glutkristall', 'glutkern', 'glutamulett', 'aschengeist_spawn_egg'):
    write(ASSETS / f'models/item/{name}.json', {'parent': 'minecraft:item/generated', 'textures': {'layer0': f'herdfeuer:item/{name}'}})

display = {'gui': {'rotation': [30, 225, 0], 'translation': [0, 0, 0], 'scale': [0.625, 0.625, 0.625]},
           'ground': {'rotation': [0, 0, 0], 'translation': [0, 3, 0], 'scale': [0.25, 0.25, 0.25]},
           'fixed': {'rotation': [0, 0, 0], 'translation': [0, 0, 0], 'scale': [0.5, 0.5, 0.5]},
           'thirdperson_righthand': {'rotation': [75, 45, 0], 'translation': [0, 2.5, 0], 'scale': [0.375, 0.375, 0.375]},
           'firstperson_righthand': {'rotation': [0, 45, 0], 'translation': [0, 0, 0], 'scale': [0.4, 0.4, 0.4]}}
write(ASSETS / 'models/item/herdfeuer.json', {'parent': 'herdfeuer:block/herdfeuer_on', 'display': display})
write(ASSETS / 'models/item/wegstein.json', {'parent': 'herdfeuer:block/wegstein', 'display': dict(display, gui={'rotation': [30, 225, 0], 'translation': [0, 0, 0], 'scale': [0.5, 0.5, 0.5]})})

# ---------------------------------------------------------------------------
# World generation
# ---------------------------------------------------------------------------
write(DATA / 'worldgen/configured_feature/glutkristall_erz.json', {
    'type': 'minecraft:ore',
    'config': {
        'size': 6,
        'discard_chance_on_air_exposure': 0.0,
        'targets': [
            {'target': {'predicate_type': 'minecraft:tag_match', 'tag': 'minecraft:stone_ore_replaceables'},
             'state': {'Name': 'herdfeuer:glutkristall_erz'}},
            {'target': {'predicate_type': 'minecraft:tag_match', 'tag': 'minecraft:deepslate_ore_replaceables'},
             'state': {'Name': 'herdfeuer:glutkristall_erz'}},
        ],
    },
})
write(DATA / 'worldgen/placed_feature/glutkristall_erz.json', {
    'feature': 'herdfeuer:glutkristall_erz',
    'placement': [
        {'type': 'minecraft:count', 'count': 4},
        {'type': 'minecraft:in_square'},
        {'type': 'minecraft:height_range', 'height': {
            'type': 'minecraft:uniform',
            'min_inclusive': {'absolute': -50},
            'max_inclusive': {'absolute': -1},
        }},
        {'type': 'minecraft:biome'},
    ],
})

# ---------------------------------------------------------------------------
# Tags
# ---------------------------------------------------------------------------
write(MC_TAGS / 'block/mineable/pickaxe.json', {'replace': False, 'values': [
    'herdfeuer:glutkristall_erz', 'herdfeuer:glutstein', 'herdfeuer:glutglas', 'herdfeuer:wegstein', 'herdfeuer:herdfeuer',
]})
write(MC_TAGS / 'block/needs_iron_tool.json', {'replace': False, 'values': [
    'herdfeuer:glutkristall_erz', 'herdfeuer:glutstein',
]})

# ---------------------------------------------------------------------------
# Loot tables (1.21 folder name: loot_table)
# ---------------------------------------------------------------------------
write(DATA / 'loot_table/blocks/glutkristall_erz.json', {
    'type': 'minecraft:block',
    'pools': [{
        'rolls': 1,
        'bonus_rolls': 0,
        'entries': [{
            'type': 'minecraft:item',
            'name': 'herdfeuer:glutkristall',
            'functions': [
                {'function': 'minecraft:set_count', 'count': {'type': 'minecraft:uniform', 'min': 1.0, 'max': 2.0}},
                {'function': 'minecraft:apply_bonus', 'enchantment': 'minecraft:fortune', 'formula': 'minecraft:ore_drops'},
                {'function': 'minecraft:explosion_decay'},
            ],
        }],
    }],
    'random_sequence': 'herdfeuer:blocks/glutkristall_erz',
})

for name in ('glutstein', 'glutglas', 'wegstein', 'herdfeuer'):
    write(DATA / f'loot_table/blocks/{name}.json', {
        'type': 'minecraft:block',
        'pools': [{
            'rolls': 1,
            'bonus_rolls': 0,
            'entries': [{
                'type': 'minecraft:item',
                'name': f'herdfeuer:{name}',
                'conditions': [{'condition': 'minecraft:survives_explosion'}],
            }],
        }],
        'random_sequence': f'herdfeuer:blocks/{name}',
    })

write(DATA / 'loot_table/entities/aschengeist.json', {
    'type': 'minecraft:entity',
    'pools': [
        {
            'rolls': 1,
            'bonus_rolls': 0,
            'entries': [{
                'type': 'minecraft:item',
                'name': 'herdfeuer:glutkern',
                'functions': [{'function': 'minecraft:set_count', 'count': {'type': 'minecraft:uniform', 'min': 1.0, 'max': 2.0}}],
            }],
        },
        {
            'rolls': 1,
            'bonus_rolls': 0,
            'entries': [{
                'type': 'minecraft:item',
                'name': 'herdfeuer:glutkristall',
                'functions': [{'function': 'minecraft:set_count', 'count': {'type': 'minecraft:uniform', 'min': 0.0, 'max': 1.0}}],
            }],
        },
    ],
    'random_sequence': 'herdfeuer:entities/aschengeist',
})

# ---------------------------------------------------------------------------
# Recipes (1.21 folder name: recipe)
# ---------------------------------------------------------------------------
write(DATA / 'recipe/glutkern.json', {
    'type': 'minecraft:crafting_shapeless',
    'category': 'misc',
    'ingredients': [
        {'item': 'herdfeuer:glutkristall'},
        {'item': 'herdfeuer:glutkristall'},
        {'tag': 'minecraft:coals'},
    ],
    'result': {'id': 'herdfeuer:glutkern', 'count': 1},
})
for kind, cooking in (('smelting', 200), ('blasting', 100)):
    write(DATA / f'recipe/glutkern_from_{kind}.json', {
        'type': f'minecraft:{kind}',
        'ingredient': {'item': 'herdfeuer:glutkristall'},
        'result': {'id': 'herdfeuer:glutkern'},
        'experience': 0.5,
        'cookingtime': cooking,
    })
write(DATA / 'recipe/glutstein.json', {
    'type': 'minecraft:crafting_shaped',
    'category': 'building',
    'pattern': ['CC', 'CC'],
    'key': {'C': {'item': 'herdfeuer:glutkristall'}},
    'result': {'id': 'herdfeuer:glutstein', 'count': 2},
})
write(DATA / 'recipe/glutglas.json', {
    'type': 'minecraft:crafting_shaped',
    'category': 'building',
    'pattern': [' C ', 'CGC', ' C '],
    'key': {'C': {'item': 'herdfeuer:glutkristall'}, 'G': {'item': 'minecraft:glass'}},
    'result': {'id': 'herdfeuer:glutglas', 'count': 4},
})
write(DATA / 'recipe/glutamulett.json', {
    'type': 'minecraft:crafting_shaped',
    'category': 'equipment',
    'pattern': [' G ', 'GKG', ' S '],
    'key': {'G': {'item': 'minecraft:gold_ingot'}, 'K': {'item': 'herdfeuer:glutkern'}, 'S': {'item': 'minecraft:string'}},
    'result': {'id': 'herdfeuer:glutamulett', 'count': 1},
})
write(DATA / 'recipe/wegstein.json', {
    'type': 'minecraft:crafting_shaped',
    'category': 'misc',
    'pattern': [' B ', 'BKB', ' B '],
    'key': {'B': {'item': 'minecraft:stone_bricks'}, 'K': {'item': 'herdfeuer:glutkern'}},
    'result': {'id': 'herdfeuer:wegstein', 'count': 2},
})

# ---------------------------------------------------------------------------
# Advancements (1.21 folder name: advancement)
# ---------------------------------------------------------------------------
def advancement(icon, title_key, desc_key, frame, criterion):
    return {
        'display': {
            'icon': {'id': icon},
            'title': {'translate': title_key},
            'description': {'translate': desc_key},
            'frame': frame,
            'show_toast': True,
            'announce_to_chat': True,
            'hidden': False,
        },
        'criteria': {criterion: {'trigger': 'minecraft:impossible'}},
    }


write(DATA / 'advancement/erstes_feuer.json', advancement(
    'herdfeuer:glutkern', 'advancements.herdfeuer.erstes_feuer.title',
    'advancements.herdfeuer.erstes_feuer.description', 'task', 'lit_fire'))
write(DATA / 'advancement/netz_der_waerme.json', advancement(
    'herdfeuer:wegstein', 'advancements.herdfeuer.netz_der_waerme.title',
    'advancements.herdfeuer.netz_der_waerme.description', 'goal', 'connected'))
write(DATA / 'advancement/aschenjaeger.json', advancement(
    'herdfeuer:glutkern', 'advancements.herdfeuer.aschenjaeger.title',
    'advancements.herdfeuer.aschenjaeger.description', 'task', 'slain'))

print('Herdfeuer resource JSON files generated.')
