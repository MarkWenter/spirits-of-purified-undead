"""Export an editable, self-contained copy of the Guardian. Run with Python 3.9+.
Only the orbit bone and its flecks live in the model. The game draws the ribbon.
"""
import base64
import json
import struct
import uuid
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
ASSETS = ROOT / "src/main/resources/assets/purified_undead"
OUTPUT = ROOT / "outputs/guardian-art/Guardian.bbmodel"
DIRECTIONS = ("north", "south", "east", "west", "up", "down")


def uid(key):
    return str(uuid.uuid5(uuid.NAMESPACE_URL, "purified_undead:blighted_guardian/" + key))


def transform(part):
    # Bedrock to Blockbench, as in sync_ferin_blockbench.native.
    x, y, z = part.get("pivot", (0, 0, 0))
    rx, ry, rz = part.get("rotation", (0, 0, 0))
    return {"origin": [-x, y, z], "rotation": [-rx, -ry, rz]}


def face(direction, data):
    if data is None:
        return {"texture": None, "uv": [0, 0, 0, 0]}
    u, v = data["uv"]
    w, h = data["uv_size"]
    # Preserve signed sizes. Blockbench reverses both axes on the end caps.
    uv = [u + w, v + h, u, v] if direction in ("up", "down") else [u, v, u + w, v + h]
    return {"texture": 0, "uv": uv, "rotation": data.get("uv_rotation", 0)}


def cube(bone, index, part):
    x, y, z = part["origin"]
    w, h, d = part["size"]
    name = f"{bone['name']}_{index:02}"
    return {
        "name": name, "uuid": uid("cube/" + name), "type": "cube",
        "from": [-x - w, y, z], "to": [-x, y + h, z + d], **transform(part),
        "box_uv": False, "autouv": 0, "inflate": part.get("inflate", bone.get("inflate", 0)),
        "faces": {side: face(side, part["uv"].get(side)) for side in DIRECTIONS},
    }


def orbit(groups):
    path = ASSETS / "animations/item/blighted_guardian.animation.json"
    name = "animation.blighted_guardian.orbit"
    clip = json.loads(path.read_text(encoding="utf-8"))["animations"][name]
    frames = []
    for time, data in clip["bones"]["vortex"]["rotation"].items():
        # The 4.10 project format stores animated rotations in Bedrock axes.
        frames.append({"uuid": uid("orbit/" + time), "channel": "rotation", "time": float(time),
                       "interpolation": "linear", "data_points": [dict(zip("xyz", data["vector"]))]})
    track = {"name": "vortex", "type": "bone", "keyframes": frames}
    return {"name": name, "uuid": uid(name), "loop": "loop", "snapping": 20,
            "length": clip["animation_length"], "animators": {groups["vortex"]["uuid"]: track}}


def main():
    geo = ASSETS / "geo/item/blighted_guardian.geo.json"
    model, = json.loads(geo.read_text(encoding="utf-8"))["minecraft:geometry"]
    desc, bones = model["description"], model["bones"]
    atlas = ASSETS / "textures/item/blighted_guardian_hand.png"
    png = atlas.read_bytes()
    width, height = struct.unpack_from(">II", png, 16)
    if png[:8] != b"\x89PNG\r\n\x1a\n" or (width, height) != (desc["texture_width"], desc["texture_height"]):
        raise ValueError("Check Guardian PNG and geometry dimensions")
    size = {"width": width, "height": height}
    texture = {"name": atlas.name, "id": "0", "uuid": uid("texture"), "mode": "bitmap", **size,
               "uv_width": width, "uv_height": height,
               "source": "data:image/png;base64," + base64.b64encode(png).decode("ascii")}
    groups = {b["name"]: {"name": b["name"], "uuid": uid("bone/" + b["name"]),
                          **transform(b), "children": []} for b in bones}
    roots, elements = [], []
    for bone in bones:
        node = groups[bone["name"]]
        siblings = groups[bone["parent"]]["children"] if "parent" in bone else roots
        siblings.append(node)
        for index, part in enumerate(bone.get("cubes", []), 1):
            element = cube(bone, index, part)
            elements.append(element)
            node["children"].append(element["uuid"])
    project = {
        "meta": {"format_version": "4.10", "model_format": "bedrock", "box_uv": False},
        "name": "Guardian", "model_identifier": desc["identifier"].removeprefix("geometry."),
        "visible_box": [desc["visible_bounds_width"], desc["visible_bounds_height"],
                        desc["visible_bounds_offset"][1]],
        "resolution": size, "elements": elements, "outliner": roots,
        "textures": [texture], "animations": [orbit(groups)],
    }
    OUTPUT.parent.mkdir(parents=True, exist_ok=True)
    OUTPUT.write_text(json.dumps(project, allow_nan=False, separators=(",", ":")) + "\n", encoding="utf-8")
    print(OUTPUT, len(groups), "bones", len(elements), "cubes", f"{width}x{height}")


if __name__ == "__main__":
    main()
