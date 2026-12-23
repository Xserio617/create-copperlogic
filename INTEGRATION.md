# Create: Copperlogic — Integration Guide

How the mod works with Create 6, NeoForge 1.21.1 and other electricity and computer mods.

---

## 1. Create

The mod uses the API of Create 6.0.10 directly. Nothing has to be configured.

### 1.1 Making a board
Printing and etching happen in a Basin (Press and Mixer, `compat/BoardRecipe`). Drilling, fitting and soldering are done by hand or by a **Deployer** (`item/Fabrication`). The table of steps is in [docs/PRODUCTION_CHAIN.md](docs/PRODUCTION_CHAIN.md).

- Every step keeps the `CIRCUIT`, `FITTED` and `SOLDERED` data components.
- Hand Drill and Soldering Iron do not break at their last durability; a Deployer waits until the tool is refilled.

### 1.2 Display Link (`DisplayLinks`)
- **Source:** `create_circuit:terminal` for `circuit_board` and `circuit_rack`. The text of the `terminal` part of a circuit appears on a **Display Board** or **Nixie Tube**.
- **Target:** `circuit_screen` (`create_circuit:circuit_screen`). Any display source of Create or another mod can write on a **Screen**.

### 1.3 Rotation Speed Controller (`CreateBridge.setSpeed`)
The `speed_out` part of a circuit and the speed modes of the **Interface Module** (`SPEED_OUT`, `SPEED_REVERSE_OUT`) set the target speed (RPM and direction) of the **Rotation Speed Controller** next to them.

### 1.4 Redstone Link (`CreateBridge.Link`)
The parts `link_in`, `link_out` and `link_aout` join Create's `REDSTONE_LINK_NETWORK_HANDLER`.
- A frequency is written as `"namespace:item|namespace:item"`.
- The link is removed when the board breaks, loses power or its chunk unloads (`onChunkUnloaded`), so no signal is left behind.

### 1.5 Engineer's Goggles (`IHaveGoggleInformation`)
With goggles on, a Circuit Board or Circuit Rack shows the name of its design and its state (running, not enough energy, not soldered yet and so on). A Workshop Dynamo shows how many FE it makes each tick.

### 1.6 Workshop Dynamo (`DynamoBlock`)
Turns rotation (SU / RPM) into NeoForge **FE** and hands it to boards, racks and any other neighbour that takes FE. It makes `RPM / 4` FE/t and costs 36 SU for each RPM (144 SU for one FE), so that it cannot feed a motor of another mod in an endless loop.

---

## 2. NeoForge capabilities

`Sensors` and `CircuitHostEntity` use the standard capabilities of NeoForge:

- **Energy (`Capabilities.EnergyStorage.BLOCK`):** offered by `circuit_board`, `circuit_rack`, `circuit_dynamo` and `voltage_converter`. The `voltage_converter` only gives energy: it turns the high voltage of large generators into at most 20,000 FE per tick. Boards and racks only take it (`canReceive() == true`, `canExtract() == false`).
- **Sensors (`Sensors.read`):**
  - `ITEMS` / `ITEM_COUNT` → `Capabilities.ItemHandler.BLOCK` (chests, vaults, machines)
  - `FLUID` → `Capabilities.FluidHandler.BLOCK` (tanks, pipes)
  - `ENERGY` → `Capabilities.EnergyStorage.BLOCK` (how full a battery or generator is)
  - `SPEED` / `REVERSED` / `STRESS` → Create's `KineticBlockEntity` and `StressGaugeBlockEntity`
  - `COMPARATOR` / `LIGHT` → block state and light level

---

## 3. CC: Tweaked (`ComputerCraft`)

With `computercraft` installed, `circuit_board` and `circuit_rack` are peripherals of the type **`circuit_board`**. Without it none of its classes are loaded.
Slots and front panel parts count from **1**; `slot` is 1 if left out. Bus channels are 0–15, values 0–255.

| Function | What it does |
| :--- | :--- |
| `getSlots()` | Number of slots (board 1, rack 8). |
| `getDesign([slot])` | Name of the design, `nil` for an empty slot. |
| `getStatus([slot])` | `"ok"`, `"no_power"`, `"missing"`, `"broken"`, `"overload"`, `"oscillating"`, `"unsoldered"` or `"empty"`. |
| `getEnergy()` / `getEnergyCapacity()` | Stored FE and capacity. |
| `readBus(channel)` | Value of a channel of the ribbon cable network. |
| `writeBus(channel, value)` | Writes a channel. The value stays until you change it or the computer leaves. |
| `setInput(channel, value [, slot])` | Sets the `data_in` parts of this channel. |
| `getText([slot])` | Lines of the first `terminal` part. |
| `getPanel([slot])` | Front panel parts: `id`, `type`, `label`, `value`. |
| `setPanel(id, value [, slot])` | Sets a switch (0/1) or dial (0–255), presses a button. |

```lua
local pcb = peripheral.find("circuit_board")
print(pcb.getDesign(), pcb.getStatus())
pcb.writeBus(0, 42)
for _, line in ipairs(pcb.getText()) do
    print(line)
end
```

---

## 4. Electricity mods

### 4.1 TFMG — The Factory Must Grow (`ElectricMods`)
- **Energy:** blocks of TFMG that give FE feed boards and racks directly.
- **Voltage sensor (`VOLTAGE`):** reads `com.drmangotea.tfmg.content.electricity.base.IElectric` by reflection (`getData().getVoltage()`, limited to 0–255). TFMG is not needed to build or run the mod.

### 4.2 Create: Power Grid (`ElectricMods`)
- **Energy:** its FE converters feed boards through standard NeoForge FE.
- **Voltage sensor (`VOLTAGE`):** reads `org.patryk3211.powergrid.electricity.base.ElectricBlockEntity` by reflection (difference of `getElectricBehaviour().getTerminal(0..1).getVoltage()`).
- Power Grid has circuit boards of its own; the two mods run side by side.

### 4.3 Create: New Age and Create Crafts & Additions
Both use the standard `IEnergyStorage` on NeoForge 1.21.1, so they exchange energy with boards, racks and the Workshop Dynamo **without extra code**, and the `ENERGY` sensor reads their storage.

---

## 5. Better Computer

The wireless modules of Better Computer use Create's **Redstone Link** network. `link_in`, `link_out` and `link_aout` join the same `REDSTONE_LINK_NETWORK_HANDLER`, so signals pass between the two mods without a wire.
