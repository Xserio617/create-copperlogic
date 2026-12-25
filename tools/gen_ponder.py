"""Writes the small worlds behind the W scenes (assets/create_circuit/ponder/*.nbt). Run: python tools/gen_ponder.py

Every layout lists only what stands on the base plate; what happens in a scene is in client/ponder.
"""
import gzip
import pathlib
import struct

OUT = pathlib.Path(__file__).resolve().parent.parent / "src/main/resources/assets/create_circuit/ponder"


def text(s):
    b = s.encode("utf-8")
    return struct.pack(">H", len(b)) + b


def kind(v):
    if isinstance(v, bool):
        return 1
    if isinstance(v, int):
        return 3
    if isinstance(v, str):
        return 8
    return 9 if isinstance(v, list) else 10


def value(v):
    k = kind(v)
    if k == 1:
        return struct.pack(">b", v)
    if k == 3:
        return struct.pack(">i", v)
    if k == 8:
        return text(v)
    if k == 9:
        return struct.pack(">bi", kind(v[0]) if v else 0, len(v)) + b"".join(map(value, v))
    return b"".join(struct.pack(">b", kind(x)) + text(n) + value(x) for n, x in v.items()) + b"\0"


def save(name, size, height, blocks):
    palette, placed = [], []

    def put(pos, state):
        block, _, props = state.partition("[")
        entry = {"Name": block if ":" in block else "minecraft:" + block}
        if props:
            entry["Properties"] = dict(p.split("=") for p in props.rstrip("]").split(","))
        if entry not in palette:
            palette.append(entry)
        placed.append({"pos": list(pos), "state": palette.index(entry)})

    for x in range(size):
        for z in range(size):
            put((x, 0, z), "snow_block" if (x + z) % 2 else "white_concrete")
    for b in blocks:
        put(*b)
    root = {"size": [size, height, size], "entities": [], "blocks": placed, "palette": palette, "DataVersion": 3955}
    OUT.mkdir(parents=True, exist_ok=True)
    data = struct.pack(">b", 10) + text("") + value(root)
    (OUT / f"{name}.nbt").write_bytes(gzip.compress(data, mtime=0))


CC = "create_circuit:"
CASING = "create:andesite_casing"


def machine(tool, basin="create:basin[facing=down]"):
    """A basin or depot with a machine above it, driven from behind."""
    out = [((2, 1, 2), basin), ((2, 3, 2), tool)]
    if tool == "create:mechanical_mixer":
        return out + [((2, 3, 3), "create:cogwheel[axis=y,waterlogged=false]"),
                      ((2, 2, 3), "create:creative_motor[facing=up]"), ((2, 1, 3), CASING)]
    return out + [((2, 3, 3), "create:shaft[axis=z,waterlogged=false]"), ((2, 3, 4), "create:creative_motor[facing=north]"),
                  ((2, 1, 4), CASING), ((2, 2, 4), CASING)]


save("table", 5, 4, [
    ((3, 1, 2), CC + "engineers_table[facing=north]"),
    ((1, 1, 3), CASING), ((1, 2, 3), CASING), ((1, 2, 2), CC + "circuit_board[facing=north,turn=north]")])
save("volts", 5, 4, [
    ((2, 1, 3), CASING), ((2, 2, 3), CASING), ((2, 2, 2), CC + "circuit_board[facing=north,turn=north]")])
save("print", 5, 5, machine("create:mechanical_press[facing=south]"))
save("etch", 5, 5, machine("create:mechanical_mixer"))
save("spill", 5, 3, [((x, 1, z), ("stone", "stone_bricks", "polished_blackstone_bricks")[x - 1])
                     for x in range(1, 4) for z in range(1, 4)] + [((2, 2, 2), CC + "etching_acid[level=0]")])
save("assemble", 5, 5, machine("create:deployer[axis_along_first=false,facing=down]", "create:depot"))
save("board", 5, 4, [
    ((2, 1, 2), CC + "circuit_board[facing=up,turn=north]"),
    ((1, 1, 2), "redstone_wire[east=side,west=side,north=none,south=none,power=0]"),
    ((0, 1, 2), "stone_button[face=floor,facing=west,powered=false]"),
    ((3, 1, 2), "redstone_lamp[lit=false]"),
    ((1, 1, 4), CASING), ((1, 2, 4), CASING), ((1, 2, 3), CC + "circuit_board[facing=north,turn=north]")])
save("module", 5, 3, [
    ((4, 1, 3), "barrel[facing=up,open=false]"),
    ((3, 1, 3), CC + "interface_module[facing=east]"),
    ((2, 1, 3), CC + "ribbon_cable[north=false,south=false,east=true,west=true,up=false,down=false]"),
    ((1, 1, 3), CC + "ribbon_cable[north=true,south=false,east=true,west=false,up=false,down=false]"),
    ((1, 1, 2), CC + "circuit_board[facing=up,turn=north]"),
    ((2, 1, 2), "redstone_lamp[lit=false]")])
save("rack", 5, 3, [
    ((2, 1, 2), CC + "circuit_rack[facing=north]"),
    ((3, 1, 2), CC + "ribbon_cable[north=false,south=false,east=false,west=true,up=true,down=false]"),
    ((3, 2, 2), CC + "circuit_screen[facing=north]")])
screens = [((x, y, 3), CC + "circuit_screen[facing=north]") for x in range(1, 4) for y in (1, 2)]
save("screen", 5, 4, screens + [
    ((2, 1, 2), CC + "circuit_keyboard[facing=north]"), ((0, 1, 3), CC + "circuit_rack[facing=north]")])
save("dynamo", 5, 3, [
    ((4, 1, 2), "create:creative_motor[facing=west]"), ((3, 1, 2), "create:shaft[axis=x,waterlogged=false]"),
    ((2, 1, 2), CC + "circuit_dynamo[facing=west]"),
    ((2, 1, 1), CC + "circuit_rack[facing=north]")])
save("rule", 5, 3, [
    ((4, 1, 3), CC + "engineers_table[facing=north]"), ((2, 1, 3), "barrel[facing=up,open=false]"),
    ((2, 1, 2), CC + "circuit_board[facing=north,turn=north]"), ((3, 1, 2), "redstone_lamp[lit=false]")])
BULB = CC + "electric_bulb[lit=false]"
save("wires", 5, 5, [
    ((3, 1, 1), CC + "battery_bank"), ((0, 1, 1), BULB), ((0, 1, 3), BULB),
    ((3, 1, 3), CASING), ((3, 2, 3), CASING), ((3, 3, 3), CC + "wire_connector[facing=up]")])
save("power", 5, 4, [
    ((4, 1, 2), "create:creative_motor[facing=west]"), ((3, 1, 2), "create:shaft[axis=x,waterlogged=false]"),
    ((2, 1, 2), CC + "alternator[facing=west]"), ((2, 2, 2), CC + "copper_coil[facing=down]"),
    ((2, 1, 0), CC + "voltage_converter[facing=up]"),
    ((0, 1, 1), CC + "battery_bank"), ((0, 1, 3), BULB)])
save("rectifier", 5, 5, [
    ((4, 1, 1), "create:creative_motor[facing=west]"), ((3, 1, 1), CC + "alternator[facing=west]"),
    ((1, 1, 1), CC + "voltage_converter[facing=up]"), ((0, 1, 0), CC + "battery_bank")])


def generator(kind, middle, radius, housing=CC + "generator_housing"):
    """A large rotor with its closed ring and a motor behind it, shaft along z."""
    x0, y0, z = middle
    out = [((x0, y0, z), f"{CC}{kind}[facing=north]"), ((x0, y0, z + 1), "create:creative_motor[facing=north]")]
    for y in range(-radius, radius + 1):
        for x in range(-radius, radius + 1):
            if max(abs(x), abs(y)) == radius:
                corner = abs(x) == abs(y)
                turn = ((0 if x > 0 else 3) if y > 0 else (1 if x > 0 else 2)) if corner else 0 if y == radius else 1 if x == radius else 2 if y == -radius else 3
                out.append(((x0 + x, y0 + y, z), f"{housing}[axis=z,shape={'corner' if corner else 'edge'},turn={turn}]"))
            elif x or y:
                out.append(((x0 + x, y0 + y, z), f"{CC}utility_generator_part[axis=z,place={(y + 1) * 3 + x + 1}]"))
    return out


save("housing", 5, 5, generator("industrial_generator", (3, 2, 3), 1) + [
    ((0, 1, 3), CC + "transformer[facing=up]"), ((0, 1, 1), CC + "voltage_converter[facing=up]"),
    ((2, 1, 0), CC + "battery_bank"), ((4, 1, 0), BULB)])
save("utility", 5, 7, generator("utility_generator", (2, 3, 3), 2) + [
    ((4, 1, 1), CC + "transformer[facing=up]"), ((2, 1, 1), CC + "circuit_rack[facing=north]"),
    ((2, 2, 1), CC + "power_socket[facing=up]"), ((0, 1, 1), CC + "electric_motor[facing=north]")])
save("motor", 5, 4, [
    ((4, 1, 1), CC + "battery_bank"), ((2, 1, 2), CC + "electric_motor[facing=west]"),
    ((1, 1, 2), "create:shaft[axis=x,waterlogged=false]"), ((0, 1, 2), "create:cogwheel[axis=x,waterlogged=false]"),
    ((2, 2, 2), CC + "copper_coil[facing=down]"), ((2, 1, 3), CC + "copper_coil[facing=north]")])
save("contactor", 5, 3, [
    ((2, 1, 4), CC + "battery_bank"), ((2, 1, 2), CC + "contactor[facing=up,closed=false]"), ((2, 1, 0), BULB),
    ((1, 1, 2), "lever[face=floor,facing=north,powered=false]")])
save("fuse_box", 5, 3, [
    ((2, 1, 4), CC + "battery_bank"), ((2, 1, 2), CC + "fuse_box[facing=up,closed=true]"), ((2, 1, 0), BULB)])
save("switch", 5, 3, [
    ((2, 1, 4), CC + "battery_bank"), ((2, 1, 2), CC + "power_switch[facing=up,closed=false]"), ((2, 1, 0), BULB)])
save("resistor", 5, 3, [
    ((4, 1, 1), CC + "battery_bank"), ((2, 1, 2), CC + "resistor[facing=north]"), ((0, 1, 1), BULB)])
save("diode", 5, 3, [
    ((4, 1, 1), CC + "battery_bank"), ((2, 1, 1), CC + "diode[facing=north]"), ((0, 1, 1), BULB),
    ((1, 1, 3), CC + "zener_diode[facing=north]"), ((3, 1, 3), CC + "capacitor[facing=north]")])
save("rheostat", 5, 3, [
    ((4, 1, 1), CC + "battery_bank"), ((2, 1, 1), CC + "rheostat[facing=north]"), ((0, 1, 1), BULB),
    ((2, 1, 2), CC + "interface_module[facing=north]"), ((2, 1, 3), CC + "circuit_board[facing=up,turn=north]")])
save("high_voltage", 5, 5, [
    ((3, 1, 0), "create:creative_motor[facing=east]"), ((4, 1, 0), CC + "alternator[facing=east]"), ((4, 1, 2), CC + "transformer[facing=up]"), ((0, 1, 2), CC + "transformer[facing=up]"), ((0, 1, 0), BULB)]
    + [((x, y, 4), CASING) for x in (0, 4) for y in (1, 2)] + [((x, 3, 4), CC + "high_voltage_insulator[facing=up]") for x in (0, 4)])
save("socket", 5, 4, [
    ((3, 1, 1), CC + "battery_bank"), ((1, 1, 1), CC + "circuit_rack[facing=north]"), ((1, 2, 1), CC + "power_socket[facing=up]"),
    ((4, 1, 3), "create:creative_motor[facing=west]"), ((3, 1, 3), "create:shaft[axis=x,waterlogged=false]"),
    ((2, 1, 3), CC + "circuit_dynamo[facing=west]"), ((2, 2, 3), CC + "power_socket[facing=up]")])
save("batteries", 5, 5, [((x, y, z), CC + "battery_bank") for x in (0, 1) for y in (1, 2) for z in (0, 1)]
     + [((x, y, z), CC + "industrial_battery") for x in (2, 3, 4) for y in (1, 2, 3) for z in (2, 3, 4)])
save("meters", 5, 3, [
    ((4, 1, 1), CC + "battery_bank"), ((2, 1, 1), CC + "voltmeter[facing=up,turned=true]"),
    ((2, 1, 3), CC + "ammeter[facing=up,turned=true]"), ((0, 1, 1), BULB)])
save("electric_mixer", 5, 5, [
    ((2, 1, 2), "create:basin[facing=down]"), ((2, 3, 2), CC + "electric_mixer"), ((4, 1, 1), CC + "battery_bank")])
save("electric_saw", 5, 5, [
    ((1, 1, 1), CC + "electric_saw[facing=up,axis_along_first=false,flipped=false]"), ((4, 1, 1), CC + "battery_bank"),
    ((2, 1, 3), "create:depot"), ((2, 3, 3), CC + "electric_deployer[facing=down,axis_along_first=false]")])
save("hydraulic_press", 5, 5, [
    ((2, 1, 2), "create:depot"), ((2, 3, 2), CC + "hydraulic_press[facing=north]"), ((4, 1, 1), CC + "battery_bank")])
save("electric_heater", 5, 5, [
    ((2, 1, 2), CC + "electric_heater"), ((2, 2, 2), "create:basin[facing=down]"), ((2, 4, 2), CC + "electric_mixer"),
    ((4, 1, 1), CC + "battery_bank")])
save("electric_grinder", 5, 4, [
    ((2, 1, 2), CC + "electric_grinder"), ((1, 1, 2), "create:andesite_funnel[facing=west,extracting=true,powered=false]"),
    ((4, 1, 1), CC + "battery_bank")])
print(len(list(OUT.glob("*.nbt"))), "scenes")
