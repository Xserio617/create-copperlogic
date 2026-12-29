# Models

The shapes of all blocks and parts are model files for [Blockbench](https://www.blockbench.net). There is no script behind them: the file you edit is the file the game loads.

`src/main/resources/assets/create_circuit/models/block/`

## Change a model

1. In Blockbench: File > Open Model, and pick the `.json` file from the folder above. The textures come along.
2. Change it. Shapes are in the Edit tab, colours in the Paint tab.
3. Save the model with Ctrl+S. A changed texture is saved on its own: right click on it, Save. Textures that have a file in `design/aseprite` are changed there instead, see below.
4. Build the mod, or press F3+T if the game runs from the project.

Files that only have a `parent` have no shape of their own. Open the parent instead; its changes reach all of them.

Two rules:

- Keep the format version of the project at `1.9 - 1.21.5` (File > Project). Newer ones allow rotations that Minecraft 1.21.1 cannot load.
- For a new model, set Settings > Export > Default Java Block Version to the same.

## What is where

| Files | What they are |
|---|---|
| `alternator`, `transformer`, `resistor`, `diode`, `capacitor`, `rheostat` (its slider is `rheostat_slider`), ... | One file for each block |
| `contactor_open` / `_closed`, `fuse_box_...`, `power_switch_...` | The two states of a block; the body is in both files |
| `electric_mixer`, `_rotor`, `_head`, `_pole`, `_posts` | A machine, its moving pieces, and its terminals |
| `industrial_battery_corner_low`, `_edge_mid`, `_fan`, ... | Pieces that join to one large battery |
| `generator_housing_edge`, `_corner` | Pieces of the ring around a generator |
| `*_turn1` to `3`, `generator_housing_*_1` to `3` | Copies of the model without a number, each turned by 90 degrees more. Change them together with it |
| `part/` | Everything on a circuit board, and the cards in a rack |

The ends of the wires are set in the code (`terminal()` of the blocks). If a terminal moves in a model, the wire does not follow by itself.

## Parts on a board

- 4 units are one cell of the board. North is the top of the part, up is away from the board.
- `chip` (4 cells wide), `chip_large` (6), `chip_wide` (6, but low) and `chip_tiny` (3) are drawn for every chip. The game makes them longer to fit the number of pins; what is nearer than 3.2 units to an end keeps its size.
- `chip_leg`, `chip_large_leg` and `splitter_pin` are drawn once for each pin, on the left as they are and on the right turned around.
- `_memory`, `_math`, `_analog` and `_computer` have the shape of their parent with other colours: `textures/block/board_parts_*.png`.
- White faces with a tint get their colour from the game: lamps and the rings of the resistor.
- `led`, `switch`, `button`, `dial`, `hex`, `probe`, `resistor`, `capacitor`, `battery` and `diode_led` keep their height on every board size: one unit is a hundredth of a block.

## Tools in the hand

`models/item/tool/` has the Hand Drill, the Soldering Iron and the Flat Iron.

- `hand_drill` stands still, `hand_drill_bit` and `hand_drill_wheel` (the wheel with its crank) turn. The wheel turns around y = 11, which is also in `HandDrillRenderer`, with the speed.
- `soldering_iron_empty` is the same iron with another texture for `#head`: a cold tip, no fire in the stove and nothing on the spool.
- How a tool lies in the inventory, in the hand, on the ground and in an item frame is in the Display tab of its model.
- The drill and the soldering iron follow Create's Wrench: few plain boxes, two pixels to a unit, dull colours. Their 16x16 textures are in `textures/item/tool/`; the flat iron uses the four of its materials.

## What the code still draws

Wires between blocks, the traces on a board, the digits of the hex display and the picture on a screen. They change while the game runs, so they cannot be files.

## Change a texture

The files in `design/aseprite` are the source of the pictures: `item` for items and buckets, `block` for blocks, liquids and the face of the Multimeter, `gui` for windows, buttons and icons.

1. Open the file in Aseprite, change it and save it with Ctrl+S. Keep its size.
2. Save it as PNG as well (File > Export) under the same name in `textures/item`, `textures/block` or `textures/gui/sprites`.

- Liquids have 16 frames; the PNG is one strip with the frames below each other.
- Windows, panels and buttons are stretched in the game: the corners stay, the edges and the middle repeat. The `.png.mcmeta` file beside the picture in `textures/gui/sprites` says how wide the border is.
- Icons in `gui/icon` are white and gray; the game gives them the colour of the text.
