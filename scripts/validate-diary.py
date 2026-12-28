"""Check one edition with python scripts/validate-diary.py [project-directory]."""

import json
import re
import struct
import sys
from pathlib import Path

base = Path(sys.argv[1]) if len(sys.argv) > 1 else Path(__file__).resolve().parents[1]
res = base / 'src/main/resources'
ns = 'purified_undead:'
book = 'white_witch_diary'
assets = res / 'assets/purified_undead'
data = res / 'data/purified_undead'
root = assets / 'patchouli_books' / book
neo = (res / 'META-INF/neoforge.mods.toml').exists()
recipes = data / ('recipe' if neo else 'recipes')


def read(path):
    return json.loads(path.read_text(encoding='utf-8'))


def recipes_in(entry):
    return [(page['recipe'], page.get('flag')) for page in entry['pages'] if 'recipe' in page]


definition = read(data / 'patchouli_books' / book / 'book.json')
assert definition['use_resource_pack'] is True
assert not definition.get('dont_generate_book', False)
assert definition['model'] == ns + book
assert definition['text_overflow_mode'] == 'overflow'

recipe = read(recipes / (book + '.json'))
assert sorted(i['item'] for i in recipe['ingredients']) == ['minecraft:book', ns + 'blight_fragment']
assert 'conditions' not in recipe and 'neoforge:conditions' not in recipe
if neo:
    assert recipe['type'] == 'minecraft:crafting_shapeless'
    assert recipe['result'] == {'id': 'patchouli:guide_book', 'count': 1, 'components': {'patchouli:book': ns + book}}
else:
    assert recipe['type'] == 'patchouli:shapeless_book_recipe' and recipe['book'] == ns + book

for path, size in {
    'item/lily_diary.png': (64, 64),
    'item/white_witch_diary.png': (64, 64),
    'gui/white_witch_diary.png': (512, 256),
    'gui/diary_question.png': (16, 16),
    'gui/diary_author.png': (32, 32),
}.items():
    image = (assets / 'textures' / path).read_bytes()
    assert image[:8] == b'\x89PNG\r\n\x1a\n' and struct.unpack('>II', image[16:24]) == size, path

tools = 'sword shovel axe hoe pickaxe'.split()
armor = 'helmet chestplate leggings boots'.split()
drops = set('experimental_sludge candle_stub dirty_snow sinner_shackles blighted_twig broken_knight_sword'.split())
weapons = set("""
    western_merchant castle_town_maiden rot_dragon_orphan fungal_sorcerer floral_witch
    fungi_and_flowers elder_crypt_keeper fallen_archer cliff_village_chief guardian_siegrid
    guardian_chief fallen_sentinel hidden_subject dark_executioner half_blighted_criminal
    forbidden_warrior one_eyed_kings_shield
""".split())
cooldowns = {
    'thorn_cleave': 3, 'lions_blood_roar': 4, 'blasphemous_lance': 7, 'cleansing_needle_rain': 6,
    'blighted_howl': 6, 'blighted_orbs': 3, 'wolf_slam': 4, 'wraith_talons': 180,
}
grimoire = 'blighted_witch_book'
arcsteel = {'immaculate_' + slot for slot in tools + armor}
ore = {'breathgold', 'breathgold_ore'}
gold = {'breathgold_' + slot for slot in tools + armor} | {'breathgold_ingot'}
chapters = {
    'contract_path': drops | ore | gold,
    'purified_items': {'immaculate_' + slot for slot in tools},
    'blighted_weapons': weapons,
    'blighted_ultimates': set(cooldowns) | {grimoire, 'secret_fragment'},
}
new_items = set.union(*chapters.values())
assert len(new_items) == 50
defaults = (res / 'defaults/purified_undead-ultimates.properties').read_text(encoding='utf-8')
for key, seconds in cooldowns.items():
    assert f'{key}.cooldownTicks={20 * seconds}' in defaults.splitlines(), key

# These alternate diagrams share an output. Exactly one grimoire must be visible per mod set.
variants = {
    grimoire: '!mod:irons_spellbooks',
    grimoire + '_iron': '&mod:irons_spellbooks,!purified_undead:paper_grimoire',
    grimoire + '_iron_paper': '&mod:irons_spellbooks,purified_undead:paper_grimoire',
}
expected = {key: key for key in (new_items - ore - drops) | arcsteel | {'blighted_guardian'}}
expected.update({key: grimoire for key in variants})
for kind in ('smelting', 'blasting'):
    expected['breathgold_ingot_from_' + kind] = 'breathgold_ingot'
assert len(expected) == 51

lily_entries = {
    'contract_path': {'ungifted_painting', 'forbidden_experiment_log'},
    'purified_items': {'white_priestess_vessel', 'eye_of_purification'},
    'relics': {'tired_heart', 'lost_keepsake'},
    'ancient_contract': {'eleine_warrior'},
}
eye_gate = 'journey/dawn_prayer'
assert (data / ('advancement' if neo else 'advancements') / (eye_gate + '.json')).is_file()
for key in ('ungifted_painting', 'tired_heart', 'eye_of_purification'):
    expected[key] = key

# Patchouli shares templates from en_us. All user-visible strings in them must
# either be translatable or supplied by the entry in the active language.
for path in (root / 'en_us').rglob('*.json'):
    assert not re.search('[一-龥]', path.read_text(encoding='utf-8')), path
english = read(assets / 'lang/en_us.json')
for key, value in english.items():
    if key.startswith('book.purified_undead.white_witch_diary.'):
        assert value and not re.search('[一-龥]', value), key

for lang in ('zh_cn', 'en_us'):
    categories = {p.stem: read(p) for p in (root / lang / 'categories').glob('*.json')}
    entries = {p.stem: read(p) for p in (root / lang / 'entries').glob('*.json')}
    assert len(categories) == 8 and len(entries) == 121, lang
    assert max(categories, key=lambda k: categories[k]['sortnum']) == 'future'
    assert len({c['name'] for c in categories.values()}) == len(categories)
    assert len({e['name'] for e in entries.values()}) == len(entries)
    assert entries['author_note']['category'] == ns + 'future'
    assert entries['royal_knight_conversion']['category'] == ns + 'contract_path'
    for key in arcsteel:
        pages = entries[key]['pages']
        assert pages[-1]['type'] == 'patchouli:smithing' and pages[-1]['recipe'] == ns + key, key
        if neo:
            assert len(pages) == 4 and 'flag' not in pages[2], key
        else:
            # Patchouli 84.x omits the template from the recipe. Keep both layouts four pages long.
            flag = ns + 'legacy_smithing'
            assert len(pages) == 5 and pages[2].get('flag') == '!' + flag, key
            assert pages[3].get('flag') == flag and pages[3]['type'] == 'patchouli:spotlight', key
            assert pages[3]['item'] == ns + 'purified_arcsteel_upgrade_smithing_template', key
            assert pages[3]['text'].startswith(pages[2]['text']), key
    for category, keys in chapters.items():
        for key in keys:
            assert entries[key]['category'] == ns + category and entries[key]['icon'] == ns + key, key
    for key, seconds in cooldowns.items():
        text = entries[key]['pages'][0]['text']
        phrase = f'基础冷却 {seconds} 秒' if lang == 'zh_cn' else f'Base cooldown: {seconds}s'
        assert phrase in text, key

    names = read(assets / 'lang' / (lang + '.json'))
    if lang == 'zh_cn':
        chinese = entries
    else:
        assert set(entries) == set(chinese)
        for key, entry in entries.items():
            for field in ('category', 'icon', 'sortnum', 'advancement', 'secret'):
                assert entry.get(field) == chinese[key].get(field), (key, field)
            assert recipes_in(entry) == recipes_in(chinese[key]), key
    for category, keys in lily_entries.items():
        for key in keys:
            e = entries[key]
            assert e['category'] == ns + category and e['icon'] == ns + key, key
            assert e['pages'][0]['item'] == ns + key and e['name'] == names['item.purified_undead.' + key], key
    eye = entries['eye_of_purification']
    assert eye['advancement'] == ns + eye_gate and eye['secret'] is True
    assert entries['broken_knight_sword']['sortnum'] < entries['forbidden_experiment_log']['sortnum'] < entries['breathgold_ore']['sortnum']
    assert entries['ungifted_painting']['name'] in entries['eleine_warrior']['pages'][0]['text']
    assert entries['lost_keepsake']['pages'][0]['text'].startswith('$(#777777)')
    seen = set()
    for key, entry in entries.items():
        assert entry['category'].removeprefix(ns) in categories and entry['pages'], key
        for page in entry['pages']:
            kind = page['type']
            if kind.startswith(ns):
                template = root / 'en_us/templates' / (kind.removeprefix(ns) + '.json')
                for component in read(template)['components']:
                    for field in ('text', 'image'):
                        value = component.get(field, '')
                        if value.startswith('#'):
                            assert value[1:] in page, (key, value)
            else:
                assert kind in {'patchouli:' + t for t in ('text', 'spotlight', 'crafting', 'smithing', 'smelting', 'blasting')}, kind
            if 'recipe' not in page:
                continue
            rid = page['recipe'].removeprefix(ns)
            raw = read(recipes / (rid + '.json'))
            if rid not in expected:
                continue
            assert rid not in seen and expected[rid] == key, (key, rid)
            seen.add(rid)
            result = raw['result']
            if isinstance(result, dict):
                result = result['id' if neo else 'item']
            assert result == ns + key, (rid, result)
            if rid in variants:
                assert page['flag'] == variants[rid], rid
            if rid in arcsteel:
                assert raw['base']['item'] == ns + rid.replace('immaculate_', 'breathgold_'), rid
            page_type = {'minecraft:smithing_transform': 'smithing', 'minecraft:smelting': 'smelting',
                         'minecraft:blasting': 'blasting'}.get(raw['type'], 'crafting')
            assert kind == 'patchouli:' + page_type, rid
    assert seen == set(expected), set(expected) - seen

print(('NeoForge 1.21.1' if neo else 'Forge 1.20.1') +
      ' diary OK: zh_cn + en_us, 8 chapters, 121 entries, 54 recipe IDs, 8 cooldowns, Lily entries and eye gate')
