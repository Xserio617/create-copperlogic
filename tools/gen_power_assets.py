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
    for bulb in ("round_bulb", "twister_bulb"):
        standing(bulb, {"false": bulb + "_off", "true": bulb + "_lit"}, "lit")
    for name in ("resistor", "diode", "zener_diode", "capacitor", "rheostat"):
        lying(name)
        write_json(ASSETS / f"models/item/{name}.json", {"parent": f"{CC}block/{name}"})
    joined("rheostat", CC + "block/rheostat", CC + "block/rheostat_slider")
    lying("circuit_keyboard")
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
    for name, wide in (("battery_bank", False), ("creative_battery", False), ("industrial_battery", True)):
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


def creative_battery():
    """The Workshop Battery in purple."""
    for part in ("single", "posts", "flat", "low", "high"):
        write_json(ASSETS / f"models/block/creative_battery_{part}.json", {
            "parent": f"{CC}block/battery_bank_{part}", "textures": {"0": f"{CC}block/creative_battery", "particle": f"{CC}block/creative_battery"}})


WOODS = ("jungle", "oak", "birch", "acacia", "dark_oak", "mangrove", "cherry", "bamboo", "crimson", "warped")  # and spruce, whose blocks are plain "workshop_..."
BUILDING = {"workshop_planks": "workshop_planks", "workshop_parquet": "workshop_parquet", "workshop_panel": "workshop_panel",
            **{f"{w}_workshop_{k}": f"{w}_workshop_{k}" for w in WOODS for k in ("planks", "parquet", "panel")},
            "machine_plating": "machine_plating", "dark_plating": "dark_plating", "hazard_plating": "hazard_stripes",
            "steel_plating": "steel_plating", "corrugated_plating": "corrugated_plating", "banded_plating": "banded_plating", "vent_panel": "vent_panel", "workshop_plaster": "workshop_plaster",
            "copper_plating": "copper_plating", "brass_plating": "brass_plating", "tread_plating": "tread_plating", "concrete_panel": "concrete_panel", "workshop_bricks": "workshop_bricks", "pipe_panel": "pipe_panel", "cable_panel": "cable_panel", "indicator_panel": "indicator_panel", "timbered_plaster": "timbered_plaster", "workshop_tiles": "workshop_tiles"}
WOODEN = ("workshop_planks", "workshop_stairs", "workshop_slab", "workshop_parquet", "workshop_panel", "workshop_beam",
          *(f"{w}_workshop_{k}" for w in WOODS for k in ("planks", "stairs", "slab", "parquet", "panel", "beam")))
PLATING = ("machine_plating", "dark_plating", "hazard_plating", "steel_plating", "corrugated_plating", "banded_plating", "vent_panel", "workshop_plaster",
           "copper_plating", "brass_plating", "tread_plating", "concrete_panel", "workshop_bricks", "pipe_panel", "cable_panel", "indicator_panel", "timbered_plaster", "workshop_tiles")
CAPPED = ("banded_plating", "pipe_panel", "cable_panel", "indicator_panel")  # with a top and bottom of their own
SHAPED = ("machine_plating", "dark_plating", "hazard_plating", "steel_plating", "corrugated_plating", "workshop_plaster", "copper_plating", "brass_plating", "tread_plating", "concrete_panel", "workshop_bricks", "workshop_tiles")  # these come as stairs and slabs too
STAIRS = ("workshop_stairs", *(w + "_workshop_stairs" for w in WOODS), *(b + "_stairs" for b in SHAPED))
SLABS = ("workshop_slab", *(w + "_workshop_slab" for w in WOODS), *(b + "_slab" for b in SHAPED))
PLATING += tuple(b + "_stairs" for b in SHAPED) + tuple(b + "_slab" for b in SHAPED)


def building():
    """Blocks to build with; they have no recipes yet."""
    def model(name, parent, **textures):
        write_json(ASSETS / f"models/block/{name}.json", {"parent": f"minecraft:block/{parent}", "textures": {k: f"{CC}block/{v}" for k, v in textures.items()}})

    def item(name, parent=None):
        write_json(ASSETS / f"models/item/{name}.json", {"parent": f"{CC}block/{parent or name}"})

    for name, texture in BUILDING.items():
        if name in CAPPED:
            model(name, "cube_column", end=name + "_top", side=texture)
        elif name == "workshop_tiles":  # light and dark tiles go on round the corners only if every other side is swapped
            a, b = texture, texture + "_alt"
            model(name, "cube", particle=a, north=a, south=a, east=b, west=b, up=b, down=b)
        else:
            model(name, "cube_all", all=texture)
        item(name)
        write_json(ASSETS / f"blockstates/{name}.json", {"variants": {"": {"model": f"{CC}block/{name}"}}})
    for base, name in {"workshop_planks": "workshop", **{f"{w}_workshop_planks": f"{w}_workshop" for w in WOODS}, **{b: b for b in SHAPED}}.items():
        faces = {k: BUILDING[base] for k in ("bottom", "top", "side")}
        if base == "workshop_tiles":
            faces.update(bottom=base + "_alt", top=base + "_alt")
        slab, stairs = name + "_slab", name + "_stairs"
        model(slab, "slab", **faces)
        model(slab + "_top", "slab_top", **faces)
        item(slab)
        write_json(ASSETS / f"blockstates/{slab}.json", {"variants": {
            f"type={t}": {"model": f"{CC}block/{m}"} for t, m in (("bottom", slab), ("top", slab + "_top"), ("double", base))}})
        for suffix, parent in (("", "stairs"), ("_inner", "inner_stairs"), ("_outer", "outer_stairs")):
            model(stairs + suffix, parent, **faces)
        item(stairs)
        out = {}
        for i, facing in enumerate(("east", "south", "west", "north")):
            for half in ("bottom", "top"):
                for shape in ("straight", "inner_left", "inner_right", "outer_left", "outer_right"):
                    y = 90 * (i + (0 if shape == "straight" else -1 if (half == "bottom") == shape.endswith("left") and half == "bottom" else
                                   1 if half == "top" and shape.endswith("right") else 0)) % 360
                    kind = shape.split("_")[0]
                    out[f"facing={facing},half={half},shape={shape}"] = {
                        "model": f"{CC}block/{stairs}" + ("" if kind == "straight" else "_" + kind),
                        **({"x": 180} if half == "top" else {}), **({"y": y} if y else {}), **({"uvlock": True} if y or half == "top" else {})}
        write_json(ASSETS / f"blockstates/{stairs}.json", {"variants": out})
    for beam in ("workshop_beam", *(w + "_workshop_beam" for w in WOODS)):
        model(beam, "cube_column", end=beam + "_end", side=beam)
        model(beam + "_horizontal", "cube_column_horizontal", end=beam + "_end", side=beam)
        item(beam)
        write_json(ASSETS / f"blockstates/{beam}.json", {"variants": {
            "axis=y": {"model": f"{CC}block/{beam}"}, "axis=x": {"model": f"{CC}block/{beam}_horizontal", "x": 90, "y": 90},
            "axis=z": {"model": f"{CC}block/{beam}_horizontal", "x": 90}}})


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
    parted("electric_grinder", [({"facing": d}, (b + "electric_grinder",), {"y": y}) for d, y in yaw.items()])
    joined("electric_grinder", b + "electric_grinder", b + "electric_grinder_roller")
    write_json(ASSETS / "blockstates/electric_heater.json", {"variants": {f"blaze={h},facing={d}": {"model": b + "electric_heater" + m, **({"y": y} if y else {})}
               for h, m in (("none", ""), ("smouldering", ""), ("fading", "_on"), ("kindled", "_on"), ("seething", "_hot")) for d, y in yaw.items()}})
    write_json(ASSETS / "models/item/electric_heater.json", {"parent": b + "electric_heater"})
    for name in ("silica_powder", "silicon", "silicon_wafer", "microchip", "incomplete_microchip", "bakelite", "steel_ingot", "steel_plate", "enameled_wire",
                 "laminated_core", "winding", "carbon_brush"):
        write_json(ASSETS / f"models/item/{name}.json", {"parent": "item/generated", "textures": {"layer0": CC + "item/" + name}})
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


def made(name, kind, count, *ingredients, **more):
    """Any other recipe of Create's; ingredients as in {@link compact}."""
    compact(name, count, *ingredients)
    path = DATA / f"recipe/{name}.json"
    write_json(path, {**json.loads(path.read_text(encoding="utf-8")), "type": "create:" + kind, **more})


def assembled(name, count, pattern, **key):
    """Create's Mechanical Crafters, up to 9 by 9."""
    write_json(DATA / f"recipe/{name}.json", {"type": "create:mechanical_crafting", "accept_mirrored": True, "category": "misc",
               "key": {k: {"tag": v[1:]} if v[0] == "#" else {"item": v} for k, v in key.items()}, "pattern": pattern,
               "result": {"id": CC + name, "count": count}, "show_notification": False})


def shaped(name, count, pattern, **key):
    write_json(DATA / f"recipe/{name}.json", {"type": "minecraft:crafting_shaped", "pattern": pattern,
               "key": {k: {"tag": v[1:]} if v[0] == "#" else {"item": v} for k, v in key.items()}, "result": {"id": CC + name, "count": count}})


def materials():
    rosin, step = f"~{CC}molten_rosin", CC + "incomplete_microchip"
    made("silica_powder", "milling", 2, "#c:gems/quartz", processing_time=200)
    made("silicon", "mixing", 1, CC + "silica_powder x4", "#minecraft:coals", heat_requirement="heated")
    made("silicon_wafer", "cutting", 4, CC + "silicon", processing_time=100)
    made("bakelite", "mixing", 4, "#minecraft:coals", "#minecraft:planks", rosin + " x250", heat_requirement="heated")
    made("steel_ingot", "mixing", 3, "#c:ingots/iron x3", "#minecraft:coals x2", heat_requirement="heated")
    made("steel_plate", "pressing", 1, "#c:ingots/steel")
    made("enameled_wire", "filling", 1, CC + "copper_wire", rosin + " x50")
    compact("laminated_core", 1, "#c:plates/iron x4", CC + "bakelite")
    compact("winding", 1, CC + "laminated_core", CC + "enameled_wire x4")
    compact("carbon_brush", 2, "#minecraft:coals x2", "#c:nuggets/copper x2")
    one = [{"id": step}]
    write_json(DATA / "recipe/microchip.json", {"type": "create:sequenced_assembly", "ingredient": {"item": CC + "silicon_wafer"}, "loops": 2,
               "transitional_item": {"id": step}, "results": [{"id": CC + "microchip"}], "sequence": [
        {"type": "create:filling", "ingredients": [{"item": step}, {"type": "neoforge:single", "fluid": CC + "etching_acid", "amount": 50}], "results": one},
        {"type": "create:deploying", "ingredients": [{"item": step}, {"tag": "c:nuggets/gold"}], "results": one},
        {"type": "create:deploying", "ingredients": [{"item": step}, {"item": CC + "enameled_wire"}], "results": one},
        {"type": "create:pressing", "ingredients": [{"item": step}], "results": one}]})
    for kind in ("ingots", "plates"):
        write_json(RES / f"data/c/tags/item/{kind}/steel.json", {"values": [CC + "steel_" + kind[:-1]]})
        write_json(RES / f"data/c/tags/item/{kind}.json", {"values": [f"#c:{kind}/steel"]})
    write_json(RES / "data/c/tags/item/silicon.json", {"values": [CC + "silicon"]})


BLOCKS = ("alternator", "electric_motor", "copper_coil", "battery_bank", "creative_battery", "wire_connector", "power_socket", "contactor", "electric_bulb", "round_bulb", "twister_bulb",
          "industrial_generator", "utility_generator", "generator_housing", "voltage_converter",
          "power_switch", "resistor", "diode", "zener_diode", "capacitor", "rheostat", "transformer", "high_voltage_insulator", "fuse_box", "industrial_battery", "voltmeter", "ammeter", "electric_mixer", "electric_saw", "electric_deployer", "hydraulic_press", "electric_grinder", "electric_heater")


def data():
    for b in BLOCKS:
        write_json(DATA / f"loot_table/blocks/{b}.json", {
            "type": "minecraft:block",
            "pools": [{"rolls": 1, "entries": [{"type": "minecraft:item", "name": CC + b}],
                       "conditions": [{"condition": "minecraft:survives_explosion"}]}]})
    for b in WOODEN + PLATING:
        entry = {"type": "minecraft:item", "name": CC + b}
        if b.endswith("_slab"):
            entry["functions"] = [{"function": "minecraft:set_count", "count": 2, "add": False, "conditions": [
                {"condition": "minecraft:block_state_property", "block": CC + b, "properties": {"type": "double"}}]}, {"function": "minecraft:explosion_decay"}]
        write_json(DATA / f"loot_table/blocks/{b}.json", {"type": "minecraft:block", "pools": [
            {"rolls": 1, "entries": [entry], **({} if "functions" in entry else {"conditions": [{"condition": "minecraft:survives_explosion"}]})}]})
    for tag, names in (("stairs", STAIRS), ("slabs", SLABS), ("mineable/axe", ("engineers_table", *WOODEN))):
        write_json(RES / f"data/minecraft/tags/block/{tag}.json", {"values": [CC + n for n in names]})
    pickaxe = RES / "data/minecraft/tags/block/mineable/pickaxe.json"
    tag = json.loads(pickaxe.read_text(encoding="utf-8"))
    tag["values"] += [CC + n for n in PLATING if CC + n not in tag["values"]]
    write_json(pickaxe, tag)
    wire = CC + "copper_wire"
    write_json(DATA / "recipe/copper_wire.json", {"type": "create:cutting", "ingredients": [{"tag": "c:plates/copper"}],
                                                 "processing_time": 50, "results": [{"id": wire, "count": 4}]})
    compact("power_cord", 2, wire + " x4", "minecraft:dried_kelp x2")
    compact("wire_connector", 4, wire + " x2", "minecraft:clay_ball x2", "minecraft:iron_nugget x2")
    compact("copper_coil", 1, "#c:plates/iron x2", wire + " x6")
    compact("alternator", 1, "create:andesite_casing", "create:shaft x2", CC + "winding x2", CC + "carbon_brush x2", "#c:plates/iron x2")
    compact("electric_motor", 1, "create:andesite_casing", "create:shaft", CC + "winding x2", CC + "carbon_brush x2", "#c:plates/iron x2")
    compact("power_socket", 2, "create:andesite_alloy", CC + "bakelite", wire + " x2")
    compact("contactor", 1, "create:andesite_alloy x2", "minecraft:redstone", CC + "bakelite", CC + "enameled_wire x4")
    compact("generator_housing", 2, "create:andesite_alloy", "#c:plates/iron x3", wire + " x5")
    compact("industrial_generator", 1, "create:brass_casing", "create:shaft", "#c:plates/steel x2", CC + "winding x3", CC + "copper_coil x2")
    compact("utility_generator", 1, "create:railway_casing", "create:precision_mechanism", "minecraft:iron_block x2", CC + "industrial_generator x2", CC + "copper_coil x3")
    compact("voltage_converter", 1, "create:andesite_alloy", "#c:plates/iron x2", CC + "diode x4", wire + " x2")
    compact("power_switch", 1, "create:andesite_alloy x2", CC + "bakelite", wire + " x4")
    compact("fuse_box", 1, "create:andesite_alloy", "#c:plates/iron x3", CC + "bakelite x2", wire + " x3")
    compact("resistor", 2, "minecraft:clay_ball x3", "minecraft:charcoal", wire + " x2")
    compact("diode", 2, "minecraft:clay_ball x3", CC + "silicon_wafer", "minecraft:redstone", wire + " x2")
    compact("zener_diode", 1, CC + "diode", CC + "silicon_wafer", "minecraft:redstone")
    compact("capacitor", 1, CC + "bakelite", "#c:plates/iron x2", "minecraft:paper x2", wire + " x2")
    compact("rheostat", 1, CC + "resistor", "#c:plates/iron", "minecraft:lever", wire + " x4")
    compact("transformer", 1, CC + "winding x2", CC + "laminated_core", "#c:plates/iron x2", CC + "wire_connector x2")
    compact("high_voltage_insulator", 2, "minecraft:clay_ball x5", "#c:plates/iron", "minecraft:iron_nugget x2")
    compact("high_voltage_line", 4, wire + " x6", "#c:plates/iron x2")
    compact("multimeter", 1, "create:andesite_alloy", "minecraft:redstone", "minecraft:glass_pane", "minecraft:yellow_dye", wire + " x2")
    compact("industrial_battery", 1, CC + "battery_bank x2", "#c:plates/iron x4", "minecraft:redstone_block", wire + " x2")
    compact("voltmeter", 1, "create:andesite_casing", "minecraft:compass", "minecraft:blue_dye", wire + " x2")
    compact("ammeter", 1, "create:andesite_casing", "minecraft:compass", "minecraft:orange_dye", wire + " x2")
    materials()
    use = dict(M=CC + "electric_motor", W=CC + "winding", C=CC + "carbon_brush", K=CC + "bakelite", R=CC + "enameled_wire", E=CC + "microchip",
               S="#c:plates/steel", I="#c:ingots/steel", B="#c:plates/brass")

    def machine(name, base, *pattern):
        letters = set("".join(pattern)) - {" ", "X"}
        assembled(name, 1, list(pattern), X=base, **{k: use[k] for k in sorted(letters)})

    machine("electric_mixer", "create:mechanical_mixer", " SWS ", "SCMCS", "KRXRK", "SBEBS", " S S ")
    machine("electric_saw", "create:mechanical_saw", " SSS ", "SCMCS", "WRXRW", "KBEBK")
    machine("electric_deployer", "create:deployer", " KWK ", "SCMCS", "RBXBR", " KEK ")
    machine("hydraulic_press", "create:mechanical_press", "SSISS", "SCMCS", "KWXWK", "KRERK", "IS SI")
    machine("electric_grinder", "create:millstone", "SS SS", "SBBBS", "KRXRK", "SCMCS")
    machine("electric_heater", "minecraft:blast_furnace", "SRRRS", "KRRRK", "BWXWB", "SSESS")
    glass, wire2 = "minecraft:glass", CC + "enameled_wire"
    shaped("round_bulb", 1, [" G ", "GWG", " K "], G=glass, W=wire2, K=CC + "bakelite")
    shaped("electric_bulb", 1, ["GGG", "GWG", "KSK"], G=glass, W=wire2, K=CC + "bakelite", S="#c:ingots/iron")
    shaped("twister_bulb", 1, ["GGG", "LCL", "KSK"], G=glass, L="#c:dusts/glowstone", C=CC + "capacitor", K=CC + "bakelite", S=CC + "steel_plate")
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
    creative_battery()
    building()
    machine_states()
    data()
    print("power assets written")
