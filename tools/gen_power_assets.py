"""Blockstates, recipes, loot tables and tags of the power blocks. Run: python tools/gen_power_assets.py

The shapes are models for Blockbench, see docs/MODELS.md. This only writes which model stands where, and turned copies that point to them.
"""
import json
import pathlib

ROOT = pathlib.Path(__file__).resolve().parent.parent
RES = ROOT / "src/main/resources"
ASSETS = RES / "assets/create_circuit"
DATA = RES / "data/create_circuit"
CC = "create_circuit:"


def write_json(path, obj):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(obj, indent=2) + "\n", encoding="utf-8", newline="\n")


# blockstates and item models

SIX = {"up": {}, "down": {"x": 180}, "north": {"x": 90}, "east": {"x": 90, "y": 90}, "south": {"x": 90, "y": 180}, "west": {"x": 90, "y": 270}}


FACES = {"floor": 0, "ceiling": 180}
AROUND = ("north", "east", "south", "west")


def turned(model, turn):
    """The same model after quarter turns around its upright axis; a block state can only tilt it afterwards."""
    if not turn:
        return CC + "block/" + model
    write_json(ASSETS / f"models/block/{model}_turn{turn}.json", {"parent": f"{CC}block/{model}", "transform": {"rotation": [0, -90 * turn, 0], "origin": "center"}})
    return f"{CC}block/{model}_turn{turn}"


def around_shaft(model, turn):
    """A piece of the ring after quarter turns clockwise, seen from the front."""
    if not turn:
        return CC + "block/" + model
    write_json(ASSETS / f"models/block/{model}_{turn}.json", {"parent": f"{CC}block/{model}", "transform": {"rotation": [0, 0, -90 * turn], "origin": "center"}})
    return f"{CC}block/{model}_{turn}"


def standing(name, models, prop=""):
    """Six sides and four turns, as Turnable.Standing. models: value of the other property -> model."""
    write_json(ASSETS / f"blockstates/{name}.json", {"variants": {
        ",".join(sorted([f"facing={d}", f"turn={t}"] + ([f"{prop}={v}"] if prop else []))): {"model": turned(m, t), **r}
        for v, m in models.items() for d, r in SIX.items() for t in range(4)}})


def lying(name):
    """As Turnable.Lying: turn only counts on walls."""
    out = {}
    for i, d in enumerate(AROUND):
        for t in range(4):
            for face, x in FACES.items():
                y = (90 * i + x) % 360
                out[f"face={face},facing={d},turn={t}"] = {"model": f"{CC}block/{name}", **({"x": x} if x else {}), **({"y": y} if y else {})}
            out[f"face=wall,facing={d},turn={t}"] = {"model": turned(name, t), **SIX[d]}
    write_json(ASSETS / f"blockstates/{name}.json", {"variants": out})


def states():
    for name in ("wire_connector", "copper_coil", "electric_motor", "power_socket", "voltage_converter", "transformer", "high_voltage_insulator"):
        standing(name, {"": name})
        write_json(ASSETS / f"models/item/{name}.json", {"parent": f"{CC}block/{name}"})
    for name in ("contactor", "power_switch", "fuse_box"):
        standing(name, {"false": name + "_open", "true": name + "_closed"}, "closed")
        write_json(ASSETS / f"models/item/{name}.json", {"parent": f"{CC}block/{name}_" + ("closed" if name == "fuse_box" else "open")})
    standing("electric_bulb", {"false": "electric_bulb_off", "true": "electric_bulb_lit"}, "lit")
    lying("resistor")
    lying("circuit_keyboard")
    write_json(ASSETS / "models/item/resistor.json", {"parent": f"{CC}block/resistor"})
    for name in ("industrial_generator", "utility_generator"):
        write_json(ASSETS / f"blockstates/{name}.json", {"variants": {
            f"facing={d}": {"model": f"{CC}block/{name}", **({"y": y} if y else {})} for d, y in (("north", 0), ("east", 90), ("south", 180), ("west", 270))}})
        # the frame and its rotor, small enough for a slot
        shown = json.loads((ASSETS / "models/item/utility_generator.json").read_text(encoding="utf-8"))["display"] if name == "utility_generator" else None
        joined(name, f"{CC}block/{name}", f"{CC}block/{name.replace('generator', 'rotor')}", display=shown)
    write_json(ASSETS / "blockstates/utility_generator_part.json", {"variants": {"": {"model": f"{CC}block/utility_generator_part"}}})
    write_json(ASSETS / "blockstates/generator_housing.json", {"variants": {
        f"axis={a},shape={s},turn={t}": {"model": around_shaft("generator_housing_corner", t) if s == "corner" else around_shaft("generator_housing_edge", t if s == "edge" else 0),
                                         **({"y": 90} if a == "x" else {})}
        for a in ("x", "z") for s in ("loose", "edge", "corner") for t in range(4)}})
    write_json(ASSETS / "models/item/generator_housing.json", {"parent": f"{CC}block/generator_housing_edge"})
    for name in ("copper_wire", "power_cord", "high_voltage_line"):
        write_json(ASSETS / f"models/item/{name}.json", {"parent": "minecraft:item/generated", "textures": {"layer0": f"{CC}item/{name}"}})


def battery_states():
    """Every block has the model for its place in the battery: a corner, the middle of a wall, or the middle of the lid."""
    ways = ("north", "east", "south", "west")
    layers = {"flat": (False, False), "low": (False, True), "mid": (True, True), "high": (True, False)}
    for name, wide in (("battery_bank", False), ("industrial_battery", True)):
        def part(model, when, y=0):
            return {"when": {k: str(v).lower() for k, v in when.items()}, "apply": {"model": f"{CC}block/{name}_{model}", **({"y": y} if y else {})}}
        out = [part("single", dict.fromkeys(ways, False)), *(part("posts", {"terminals": True, "turn": t}, 90 * t) for t in range(4))]
        for layer, (down, up) in layers.items():
            if layer == "mid" and not wide:
                continue
            at = {"down": down, "up": up}
            for i in range(4):
                front, right, back, left = (ways[(i + n) % 4] for n in range(4))
                out.append(part(("corner_" if wide else "") + layer, {front: False, left: False, right: True, back: True, **at}, 90 * i))
                if wide:
                    out.append(part("edge_" + layer, {front: False, left: True, right: True, back: True, **at}, 90 * i))
        if wide:
            inner = dict.fromkeys(ways, True)
            out += [part("fan", {**inner, "up": False}), part("floor", {**inner, "down": False})]
        write_json(ASSETS / f"blockstates/{name}.json", {"multipart": out})
        joined(name, f"{CC}block/{name}_single", f"{CC}block/{name}_posts")


def parted(name, states):
    """A body and its terminals, which are a model of their own. states: (properties, model, rotation)."""
    write_json(ASSETS / f"blockstates/{name}.json", {"multipart": [
        {**({"when": when} if when else {}), "apply": {"model": model, **{k: v for k, v in turn.items() if v}}}
        for when, models, turn in states for model in models]})


def joined(name, *models, display=None):
    """An item that shows several block models at once."""
    write_json(ASSETS / f"models/item/{name}.json", {"parent": "minecraft:block/block", "loader": "neoforge:composite",
                                                     "children": {f"part_{i}": {"parent": m} for i, m in enumerate(models)},
                                                     **({"display": display} if display else {})})


def machine_states():
    """Rotations as in Create's block states; MachineTurn.java holds the same table for the ends of the wires."""
    yaw = {"south": 0, "west": 90, "north": 180, "east": 270}
    b = CC + "block/"
    for name in ("electric_mixer", "hydraulic_press"):
        parted(name, [({"facing": d}, (b + name, b + name + "_posts"), {"y": (y + 180) % 360}) for d, y in yaw.items()])
    saw, deployer = [], []
    for along in (False, True):
        a = str(along).lower()
        for d in ("up", "down"):
            for flipped in (False, True):
                y = (270 if along else 0) + (180 if flipped else 0)
                saw.append(({"facing": d, "axis_along_first": a, "flipped": str(flipped).lower()}, (b + "electric_saw_vertical", b + "electric_saw_vertical_posts"),
                            {"x": 180 if d == "down" else 0, "y": y % 360}))
            deployer.append(({"facing": d, "axis_along_first": a}, (b + "electric_deployer", b + "electric_deployer_horizontal_posts"),
                             {"x": 270 if d == "down" else 90, "y": 0 if along else 90}))
        for d, y in yaw.items():
            way = "vertical" if along == (d in ("east", "west")) else "horizontal"
            deployer.append(({"facing": d, "axis_along_first": a}, (b + "electric_deployer", b + f"electric_deployer_{way}_posts"), {"y": y}))
    saw += [({"facing": d}, (b + "electric_saw_horizontal", b + "electric_saw_horizontal_posts"), {"y": y}) for d, y in yaw.items()]
    parted("electric_saw", saw)
    parted("electric_deployer", deployer)
    for name in ("voltmeter", "ammeter"):
        meter = []
        for turned in (False, True):
            t = str(turned).lower()
            # the dials stay upright whichever way the rest is turned
            for d, x in (("up", 0), ("down", 180)):
                meter += [({"facing": d, "turned": t}, (b + name + "_base",), {"x": x, "y": 90 * turned}),
                          ({"facing": d, "turned": t}, (b + name + "_floor",), {"y": 90 * turned})]
            for d, y in yaw.items():
                meter.append(({"facing": d, "turned": t}, (b + name + "_base_wall",), {"x": 90 * turned, "y": (y + 90) % 360}))
        for d, y in yaw.items():
            meter.append(({"facing": d}, (b + name + "_wall",), {"y": (y + 90) % 360}))
        parted(name, meter)
        joined(name, b + name + "_base", b + name + "_floor", "create:block/gauge/dial")
    joined("electric_mixer", b + "electric_mixer", b + "electric_mixer_posts", b + "electric_mixer_rotor", b + "electric_mixer_head")
    joined("electric_saw", b + "electric_saw_horizontal", b + "electric_saw_horizontal_posts", "create:block/mechanical_saw/blade_horizontal_inactive")
    joined("electric_deployer", b + "electric_deployer", b + "electric_deployer_vertical_posts", b + "electric_deployer_pole", "create:block/deployer/hand_pointing")
    joined("hydraulic_press", b + "hydraulic_press", b + "hydraulic_press_posts", b + "hydraulic_press_ram")
    write_json(ASSETS / "blockstates/molten_rosin.json", {"variants": {"": {"model": b + "molten_rosin"}}})
    write_json(ASSETS / "models/block/molten_rosin.json", {"textures": {"particle": b + "molten_rosin_still"}})
    write_json(ASSETS / "models/item/molten_rosin_bucket.json", {"parent": "item/generated", "textures": {
        "layer0": "minecraft:item/bucket", "layer1": CC + "item/molten_rosin_bucket"}})


# data

def compact(name, count, *ingredients):
    out = []
    for i in ingredients:
        what, _, n = i.partition(" x")
        out += [{"tag": what[1:]} if what[0] == "#" else {"type": "neoforge:single", "fluid": what[1:], "amount": int(n)} if what[0] == "~" else {"item": what}] * (1 if what[0] == "~" else int(n or 1))
    assert len(out) <= 9, name
    write_json(DATA / f"recipe/{name}.json", {"type": "create:compacting", "ingredients": out,
                                             "results": [{"id": CC + name, "count": count}]})


BLOCKS = ("alternator", "electric_motor", "copper_coil", "battery_bank", "wire_connector", "power_socket", "contactor", "electric_bulb",
          "industrial_generator", "utility_generator", "generator_housing", "voltage_converter",
          "power_switch", "resistor", "transformer", "high_voltage_insulator", "fuse_box", "industrial_battery", "voltmeter", "ammeter", "electric_mixer", "electric_saw", "electric_deployer", "hydraulic_press")


def data():
    for b in BLOCKS:
        write_json(DATA / f"loot_table/blocks/{b}.json", {
            "type": "minecraft:block",
            "pools": [{"rolls": 1, "entries": [{"type": "minecraft:item", "name": CC + b}],
                       "conditions": [{"condition": "minecraft:survives_explosion"}]}]})
    wire = CC + "copper_wire"
    write_json(DATA / "recipe/copper_wire.json", {"type": "create:cutting", "ingredients": [{"tag": "c:plates/copper"}],
                                                 "processing_time": 50, "results": [{"id": wire, "count": 4}]})
    compact("power_cord", 2, wire + " x4", "minecraft:dried_kelp x2")
    compact("wire_connector", 4, wire + " x2", "minecraft:clay_ball x2", "minecraft:iron_nugget x2")
    compact("copper_coil", 1, "#c:plates/iron x2", wire + " x6")
    compact("alternator", 1, "create:andesite_casing", "create:shaft x2", "#c:plates/iron x2", wire + " x4")
    compact("electric_motor", 1, "create:andesite_casing", "create:shaft", "#c:plates/iron x2", "minecraft:redstone", wire + " x4")
    compact("power_socket", 2, "create:andesite_alloy", "minecraft:clay_ball", wire + " x2")
    compact("contactor", 1, "create:andesite_alloy x2", "minecraft:redstone", "minecraft:clay_ball", wire + " x4")
    compact("generator_housing", 2, "create:andesite_alloy", "#c:plates/iron x3", wire + " x5")
    compact("industrial_generator", 1, "create:brass_casing", "create:shaft", "minecraft:iron_block x2", CC + "copper_coil x2", wire + " x3")
    compact("utility_generator", 1, "create:railway_casing", "create:precision_mechanism", "minecraft:iron_block x2", CC + "industrial_generator x2", CC + "copper_coil x3")
    compact("voltage_converter", 1, "create:andesite_alloy", "#c:plates/iron x2", "minecraft:redstone x4", wire + " x2")
    compact("power_switch", 1, "create:andesite_alloy x2", "minecraft:clay_ball", wire + " x4")
    compact("fuse_box", 1, "create:andesite_alloy", "#c:plates/iron x3", "minecraft:clay_ball", wire + " x4")
    compact("resistor", 2, "minecraft:clay_ball x3", "minecraft:charcoal", wire + " x2")
    compact("transformer", 1, "#c:plates/iron x4", CC + "wire_connector", wire + " x4")
    compact("high_voltage_insulator", 2, "minecraft:clay_ball x5", "#c:plates/iron", "minecraft:iron_nugget x2")
    compact("high_voltage_line", 4, wire + " x6", "#c:plates/iron x2")
    compact("multimeter", 1, "create:andesite_alloy", "minecraft:redstone", "minecraft:glass_pane", "minecraft:yellow_dye", wire + " x2")
    compact("industrial_battery", 1, CC + "battery_bank x2", "#c:plates/iron x4", "minecraft:redstone_block", wire + " x2")
    compact("voltmeter", 1, "create:andesite_casing", "minecraft:compass", "minecraft:blue_dye", wire + " x2")
    compact("ammeter", 1, "create:andesite_casing", "minecraft:compass", "minecraft:orange_dye", wire + " x2")
    motor = CC + "electric_motor"
    compact("electric_mixer", 1, "create:mechanical_mixer", motor, "#c:plates/iron x2", wire + " x4")
    compact("electric_saw", 1, "create:mechanical_saw", motor, "#c:plates/iron x2", wire + " x4")
    compact("electric_deployer", 1, "create:deployer", motor, wire + " x2")
    compact("hydraulic_press", 1, "create:mechanical_press", motor, "minecraft:iron_block x2", wire + " x2", f"~{CC}molten_rosin x1000")
    write_json(DATA / "recipe/molten_rosin.json", {"type": "create:mixing", "heat_requirement": "heated", "ingredients": [{"item": CC + "rosin_flux"}] * 4,
                                                  "results": [{"id": CC + "molten_rosin", "amount": 1000}]})
    write_json(RES / "data/c/tags/item/wires/copper.json", {"values": [wire]})
    write_json(RES / "data/c/tags/item/wires.json", {"values": ["#c:wires/copper"]})
    for path in (RES / "data/minecraft/tags/block/mineable/pickaxe.json", RES / "data/create/tags/block/wrench_pickup.json"):
        tag = json.loads(path.read_text(encoding="utf-8"))
        tag["values"] = [v for v in tag["values"] if v not in (CC + "power_cable", CC + "utility_generator_part") and v not in {CC + b for b in BLOCKS}] + [CC + b for b in BLOCKS]
        if path.name == "pickaxe.json":
            tag["values"].append(CC + "utility_generator_part")
        write_json(path, tag)
    for old in (ASSETS / "blockstates/power_cable.json", DATA / "recipe/power_cable.json", DATA / "loot_table/blocks/power_cable.json",
                ASSETS / "models/item/power_cable.json", ASSETS / "textures/block/power_cable.png", *ASSETS.glob("models/block/power_cable*.json")):
        old.unlink(missing_ok=True)


if __name__ == "__main__":
    states()
    battery_states()
    machine_states()
    data()
    print("power assets written")
