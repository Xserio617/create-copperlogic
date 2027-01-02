# Changelog

All notable changes to **Create: Copperlogic** are documented in this file.

## [1.0.4] - 2027-01-02

### Added
- 16-bit parts: constant, value probe, register, counter, adder, ALU, comparator, mux, net tag, chip input and chip output. They carry 0 to 65535 on a thicker trace. The 16-bit Merger and Splitter join them to the 8-bit parts, which stay as they are.
- 16-bit Microcontroller: runs Wrench with numbers up to 65535 everywhere, without `big`. 65,536 places of memory, 8192 program steps, up to 20,000 steps per tick. The 8-bit one and its programs stay as they are.
- Wrench and assembly on the 16-bit processor: `fmul`, `fdiv`, `sless` and `sshr` for numbers with a sign and eight bits behind the point.
- Picture Chip: paints walls, floors, figures and boxes of a 160 x 100 picture in 16 tones. Its textures come from your own folder in `config/create_circuit/cartridges`.
- Tone Screen: shows the picture of a Picture Chip. Screens side by side join as the other ones do. It takes a Picture Tube, which is made of glass and Phosphor Powder.
- 16-bit RAM with 65,536 places and 16-bit ROM.
- An 8-bit output may go straight into a 16-bit input.
- Printer: prints PNG and JPEG files from your computer on paper, to hang on a wall. Needs 20 V. The shape follows the picture, and each step larger (up to 3) costs one more sheet: 2x1, 4x2, 6x3. Paper can be fed with Funnels, Chutes, Hoppers and Mechanical Arms; Engineer's Goggles and Display Links show paper count and print progress.
- Handbook: a chapter about 16-bit parts. Live lessons: 17 new ones, 147 in all.

### Changed
- Recipes: most small parts, meters, switches and the Engineer's Table are made in a crafting table now. The Printer, the Multimeter, the three generators and the Logic and Advanced Component Kits are made in Mechanical Crafters.
- Picture Tube and Printed Picture: new item drawings.

### Fixed
- Hanging a Printed Picture in creative mode no longer consumes the item.
- Clicking Choose a picture twice no longer opens two file windows at once.
- Joined screens clear stale picture data on non-controller blocks.

## [1.0.4-A] - 2027-01-01 (alpha)

### Added
- Wrench: numbers up to 65535. Write `big score` at the top of the program; `+ - * / mod`, comparisons, loops, `print` and your own commands work with them. Pins, lists and `send` still carry 0 to 255.
- Wrench: libraries. Keep your own commands with `rpm save name`, then use them in any program with `import "name"`. Only the commands you use take room in the processor.
- Copperlogic RPM, on the new page Libraries of the program window: `rpm search`, `rpm bolt author/name`, `rpm unbolt`, `rpm update`, `rpm list`. A board keeps its own copy of a library and never changes by itself. Libraries come from GitHub, only on your command, and `libraryDownloads` in the client settings switches that off.
- Handbook: a page about libraries.

### Fixed
- Ctrl while placing an Electric Motor and other blocks with a direction works again when Ctrl is also the sneak key: Ctrl points the front where you look, Ctrl and Shift the other way.

## [1.0.3] - 2026-12-30

### Added
- Creative Engineer's Table: draw a circuit or a rule card and take the finished board at once, without paper, acid, drill or solder. Only in creative mode, it has no recipe.
- Pong: a ready board with a Wrench program. Play against the computer with a Keyboard and Screens.
- Right-click a Keyboard and the view goes in front of the Screen on its network. Esc brings it back.
- Click a part of a running board to read what it is, how it is set and what is on its pins right now. The code of a processor can be read there too.
- Change a card where it is: open a board or a card in the Rack, click a part and set its frequency, channel, time or code. No new print, no soldering.
- Sneak and right-click a Screen with an empty hand to write the program of the board behind the picture.
- Gauge Panel: three dials with four needles on a flat panel for a wall, the floor or a tank. Every needle has its own source.
- Electric Motor: set its speed and direction on the panels at its sides, up to 128 RPM. Hold right-click, like on Create's own motor.
- One-Button Remote: sneak and right-click opens its settings. Choose the two items of the frequency by typing their names, and choose if the button is held or switches on and off.

### Changed
- Electric Motor: new model. It keeps the speed that is set from 40 V on instead of turning twice as fast as the voltage; swapped wires still turn it round.
- Screen: new model. Joined screens share one frame and one back. The cable socket is where the Ribbon Cable comes in.
- Screens show changes in the next tick, join at once, and pictures cost far less to draw.
- The button of the One-Button Remote sits evenly on its pixels.
- Lessons in the circuit editor: Previous and Next go one step at a time, « and » go to another chapter. The editor remembers the exact step.
- Framed planks, Steel, Dark Machine and Brass Plating, the Concrete Panel and the Brass-Framed Vent grow together side by side and share one frame, like Create's casings.

### Fixed
- CC: Tweaked: a program no longer stops with an error when a card is put in or changed while it talks to the board.

## [1.0.3-B] - 2026-12-29 (beta)

### Added
- The wireless parts find their items by typing: "a" shows all items that begin with a.
- Lessons in the circuit editor: 130 small steps. 30 build the basics, from the first lamp to a board that talks to redstone, then comes one for every other part, and at last 21 about the language Wrench. Each one tells what the part is and why it did what it did. The ? button opens them.
- Create: Aeronautics: the handbook gets the page Vehicles, with a program for an airship, a car and a plane. It is only there while that mod is installed, and a note tells you once.
- Wrench knows how a vehicle moves: `speed`, `nose_up`, `nose_down`, `lean_left` and `lean_right`.
- Recipes for all building blocks and both doors. A Saw turns the planks of a tree into workshop planks, and those into slabs, stairs and beams.
- Machine Sensor and Interface Module read the sensors of Create: Aeronautics: altitude, speed, tilt and distance as real numbers.
- Gauge: a needle for speed, fluid, items, energy, stress or a vehicle sensor. Far away it shows a channel of the Ribbon Cable or a Redstone Link frequency.
- Speaker: plays the sounds of note blocks. A board sends the notes, and it can be heard from up to 64 blocks away. Cable and power go into its back.
- One-Button Remote: a cheap Linked Controller with one frequency.
- Save File and Open File in the Engineer's Table keep a design as a .txt file. A file can also be dropped on the editor.
- Advancement Autopilot, for a board that steers a vehicle or a train to a place.

### Changed
- The Electric Deployer is three times as fast as the one with a shaft. It needs up to 514 W now.
- The electric machines have a little less detail.
- The Steel Ingot, Steel Plate, Silica Powder and Bakelite have the shapes of the ingots, sheets and powders of Minecraft and Create.
- Handbook: gears, dials, boards and the NOT, XOR and XNOR gates are redrawn, and every picture has even pixels.

### Fixed
- Saving a new drawing no longer replaces another one with the same name on the table. It gets a number, like "Design 2".
- Rules that do not fit on a card are no longer lost without a word when the window closes. The first Esc warns, the second one leaves.
- The rubber takes one thing for each click, not the wire and the part below it.
- A board or rack that is turned with the Wrench gives its redstone to the new side at once.
- Turning an Electromagnet or another electric block updates the power grid.
- The rotor of the Utility Generator goes along with a vehicle of Create: Aeronautics as one piece and no longer drops extra ones.
- A rule like "below 20 until 90" waits for the lower limit when it starts between the two.
- The same design has the same id on every computer. Designs that are already in a world keep theirs.
- Generators and magnets no longer load the chunk next to them.
- Large analog circuits count their real work, so they cannot slow the server down.
- Chips that a design does not use are no longer kept in the world. `libraryMegabytes` limits the room for all designs.
- The game no longer crashes when a part is deleted in the middle of the first lesson.
- The game no longer crashes when a very long Wrench program is pasted.
- Wires on a vehicle of Create: Aeronautics no longer drop a second time when it is assembled. Only wires to the ground fall off.
- Wrench names that begin with an underscore no longer mix with the counters of repeat and for.
- A board keeps its state when a long program came over the Ribbon Cable.
- The name of a part stays in its field when the window changes its size.
- The search finds Turkish words with i and ı, in small and capital letters.
- Shift + Tab no longer moves the cursor on a line without an indent.
- Handbook: what a click on the Potentiometer does in the world, and what a Speed Controller does when its board has no energy.

## [1.0.2] - 2026-12-25

### Added
- Hold W on the Electric Heater and the Electric Grinder to see how they work.

## [1.0.1.10] - 2026-12-25

### Fixed
- Boards on an airship of Create: Aeronautics know where they really are. `go x, y, z` can fly a ship to a place now.
- Boards on an airship show their parts from near again.

## [1.0.1.9] - 2026-12-25

### Added
- Boards on one Ribbon Cable can talk: Send Message and Receive Message pass numbers on, Send Program and Receive Program copy a program from one processor to another. They are in the new class Board to Board of the editor.
- Wrench knows places: `go x, y, z`, then `distance`, `left`, `right`, `above`, `below` and `heading`. New words for messages too: `send`, `receive` and `waiting`.
- Boards and Racks keep working on trains and other moving contraptions. On a train a Speed Output sets the speed.
- Raw materials: Silica Powder, Silicon, Silicon Wafer, Microchip, Bakelite, Steel Ingot, Steel Plate, Enameled Wire, Laminated Core, Winding and Carbon Brush.
- Electric Grinder: a Millstone on wires, three times as fast.
- Electric Heater: heats a Basin with current, 200 W for heated and 800 W for superheated recipes.
- Building blocks: the workshop wood for every kind of tree with stairs and slabs, more platings, panels and plasters, a folding and a sliding door.
- Round Bulb and Twister Bulb.

### Changed
- Electric Mixer, Saw, Deployer and Hydraulic Press are built in Mechanical Crafters now, from the new materials. Motors, generators and other electric parts need them too.
- Bulbs cost more.
- New look for the Circuit Rack, Multimeter, Soldering Iron, Engineer's Table, Keyboard, Ribbon Cable, Steel Plating and Timbered Plaster.
- The Ribbon Cable lies flat on floors, walls and ceilings and no longer hangs in the air before boards and keyboards.

## [1.0.1.8] - 2026-12-24

### Added
- Creative Battery: the Workshop Battery in purple. It never runs out and takes any amount of power. Creative mode only.
- Blocks to build with: Workshop Planks with stairs and a slab, Workshop Parquet, Framed Workshop Planks, Workshop Beam, Machine Plating, Dark Machine Plating and Hazard Plating. They have no recipes yet.
- The Engineer's Handbook has a new last topic, Advanced. It explains every part of the circuit editor and how copper traces work, with moving pictures and examples.
- The Cable Scissors open and close when you right-click.

### Changed
- The handbook is a real book now: it opens, closes and turns its pages, and starts with a list of topics.
- Moving pictures in the handbook show how things work step by step.
- The circuit editor is simpler: fewer buttons at once, the rest is in menus.
- New icons for the handbook, the Salt Crystal and the Basic Component Kit.

## [1.0.1.7] - 2026-12-23

### Added
- Diode: lets current through one way only. Four of them make DC of AC, and with a Capacitor beside the load they give the same voltage as a Rectifier.
- Zener Diode: holds a voltage from 3 to 240 V. It needs a Resistor in front of it.
- Capacitor: charges up and gives the power back when it goes away, 1 to 100 mF.
- Rheostat: a resistor with a slider, up to 100 Ω, 1 kΩ or 10 kΩ. A computer can move the slider: with an Interface Module set to Rheostat Out, or with the `pact` command of a processor beside it.

### Fixed
- Opening another design in the editor no longer throws away unsaved changes, and saving by itself no longer replaces a different design with the same name.
- The Copy button on the table copies the design you clicked, not the one that is open.
- The power terminal example shows watts correctly.

## [1.0.1.6] - 2026-12-23

### Fixed
- The credits in the mod description and the readme were wrong in 1.0.1.5. The item icons and many models are redrawn by me; the logo and most block and window textures come from the AI-assisted versions.

## [1.0.1.5] - 2026-12-23

### Changed
- The mod description and the readme say who made what: all visual assets are my own work.

## [1.0.1.4] - 2026-12-23

### Added
- The Hand Drill, the Soldering Iron and the Flat Iron are 3D. A small wheel with a crank turns on the side of the drill, and the soldering iron has a little stove and a spool of solder.

### Fixed
- An empty Soldering Iron looks empty: cold, and without solder on its spool. Before, it always looked hot.

### Changed
- The mod accepts Minecraft 1.21.1 only.
- Item icons are redrawn at 16x16, the size of Minecraft's own items.
- The chips and small parts on a board, and the cards in a rack, are model files now. They look the same, and resource packs can change them.
- Every block shape is edited in Blockbench, see `docs/MODELS.md`.
- The Aseprite files in `design/aseprite` are the source of the textures of blocks, liquids and windows.

## [1.0.1.3] - 2026-12-23

### Added
- **Bulbs, resistors and keyboards go on walls and ceilings**, and everything with terminals can be turned around its own axis as well.
- **Create's Wrench turns every block that has a direction**, around the side that was clicked. Wires stay on. Sneak and right-click picks a block up, also the big rotor of the Utility Generator. The Wrench no longer opens a block's window.
- **Ctrl while placing** points the front of a block where you look, Ctrl and Shift the other way.
- The terminals of batteries and of the Electric Mixer can face any of the four sides.

### Changed
- Blocks turn correctly with contraptions and schematics in every direction.
- Server and players need the same version.

## [1.0.1.2] - 2026-12-22

Bug fixes and better performance.

### Fixed
- `/tick freeze` stops the electricity as well. Batteries went on losing charge and wires could burn while the rest of the game stood still.
- Turning several selected parts at once in the editor could put them on top of each other.
- A microcontroller that was sixteen calls deep forgot where to return to when the world was saved and loaded.
- The assembler no longer cuts the address of a far label in half without a word, and it reports a `.const` that is defined twice.
- A program too long to be stored is refused in the program window. Before, the drawing was lost later, when it was saved or printed.
- Copies of a drawing with a very long name could not be opened or deleted at the Engineer's Table.
- A board with chips inside kept a picture with holes if the chips arrived after the board.
- The Power Socket never asks a neighbour for a negative amount of energy.

### Changed
- Hanging wires take about a third of the time to draw and leave almost no garbage behind. Boards up close draw about a quarter faster.
- Large electric circuits are solved about twice as fast, with a third of the memory.

## [1.0.1] - 2026-12-22

The first version published for everyone. In the game it is the same as 1.0.0.

### Added
- A new title: COPPERLOGIC on a chip, for the project page and videos.
- A new readme with pictures, a Turkish one beside it, and the MIT license as a file.

## [1.0.0] - 2026-12-22

The first release, not published. It holds everything from the development builds below, which were numbered 2.0.0 to 2.15.1 and never released. A world made with 2.15.0 opens without changes.

### Added
- **Sounds for motors, generators and electric machines.** Seven loops made for this mod, none from Minecraft. They wind up and down with the shaft and get louder under load; the twelve nearest machines are heard. The volume is in the mod options (`machineVolume`). Every stroke of the Hydraulic Press lands with a bang.
- **The Multimeter is a real instrument in the hand**, an analog one: a needle over printed scales, a dial and two probes. The small text beside the needle is the full scale, the exact value is above the hotbar. Sneak and right-click turns the dial: automatic, volts, amps or ohms. Measuring works as before.
- **New logo**: the mod's own 8-bit microcontroller on a blueprint, exactly as it looks on a board.

### Changed
- **New models for the batteries, gauges and electric machines**, built in Blockbench with real depth: copper windings in open frames, a hydraulic cylinder with oil tanks, a motor under the saw blade. They no longer borrow the bodies of Create's machines.
- **A joined battery looks like one machine.** Corners, walls, layers and lid have their own shapes instead of the same side on every block.
- **All screens have a new look**: drawn windows with a copper title bar, a footer with a confirm button and the block in 3D beside them. The circuit editor has pictures for its tools, parts carry the colour of their kind, and the handbook got paper pages. The mouse wheel changes the Fuse Box limits and the bus channel, and the Interface Module window shows its value live.
- **Interface Module** built from scratch: two boards between brass posts, a processor, lamps, plugs for the cable and a probe that points at the machine.
- **Chips on a board have legs, steps and sides.** Clocks carry a metal can, splitters gold pins, relays a copper core, big chips a brass lid.
- **All item icons are drawn anew** with true 32 × 32 detail. The Cable Scissors look like scissors.
- The Ammeter is now called **Ampermeter**.
- The tutorial world is completely English. Its reset command is `/function copperlogic:reset`.
- Both sides need this version.

### Fixed
- Edges of joined batteries flickered where two faces lay in one plane.
- The Electric Mixer, Hydraulic Press and Electric Deployer leave one block free when placed on a Basin, Depot or belt, like Create's machines.
- The Electric Deployer clicks the side it points at. Before, a sideways one could place blocks turned the wrong way.
- An Electric Motor placed beside a shaft or belt turns its shaft to it. Before, it faced the other way.
- Mechanical Arms can serve the Electric Deployer and the Electric Saw.
- Wires turn with a contraption, and a wire torn off by one drops its pieces instead of vanishing.
- A board that was saved again before it had run once lost its memory.
- A redstone signal could stay on after loading although the circuit no longer gave it.
- **The Engineer's Table keeps its drawings when it is broken**, also in creative mode. Before, they were gone.

---

# Development builds

## [2.15.0] - 2026-12-22

### Added
- **Batteries grow together** like Create's Fluid Tanks. Charge and power add up, the voltage stays the same, and one pair of terminals is left on top. A single column does not join.
- **Industrial Battery**: 240 V, 1,000,000 FE per block, up to 3 × 3 blocks and 8 high. Stands 1000 V.
- **Voltmeter and Ammeter** with a needle, in the style of Create's gauges. Goggles show the exact number, Comparators and Display Links read them.
- **Electric Mixer and Electric Saw**: no shaft, three times the output at the same speed, and the cube of the stress: 64 SU for each RPM, 512 W at 256 RPM. The Saw fells trees three times as fast.
- **Hydraulic Press**: ten items with one stroke for ten times the power, 640 W at 256 RPM.
- **Electric Deployer**: the same work as Create's, on wires.
- **Molten Rosin**: 4 Rosin Flux, heated and mixed. One bucket goes into the Hydraulic Press.
- Five W scenes and two handbook parts for all of it.

### Changed
- **The Battery Bank is now the Workshop Battery** and has a new look. It grows to 2 × 2 blocks and two layers. Batteries in old worlds keep their charge and join once a battery next to them is placed again.
- Both sides need this version.

### Fixed
- Handbook tables with translated names could run over the edge of the page.

## [2.14.0] - 2026-12-22

### Changed
- **You wind the Transformer yourself.** Its window has a winding with 1 to 20 turns for each side instead of ten ready ratios: scroll over a side or drag its handle. 16 to 4 make 4 : 1, 20 to 3 make 6.67 : 1. The new turns apply when you stop moving, so nothing burns on the way there.
- Transformers in old worlds keep their ratio.
- Both sides need this version.

## [2.13.0] - 2026-12-22

### Added
- **AC and DC**: all three generators give alternating current now, as real ones do. Its frequency follows the speed: 125 RPM make 50 Hz. Goggles and Multimeter say whether they see AC or DC, and how many hertz.
- **Rectifier**: four diodes and a capacitor that turn AC into DC. It gives the peak of the wave, so 40 V AC become 55 V DC. It stands 1000 V AC, above that it burns.
- A W scene that shows how the four diodes work, and a handbook part about AC and DC.

### Changed
- **The Voltage Converter is now the Rectifier.** It does not lower the voltage and gives no FE any more: a Transformer does the first, a Power Socket the second. Its recipe is cheaper.
- **Transformers work only with AC.** The direct current of a battery does not pass.
- **Battery Bank and Electric Motor need DC.** Goggles warn when they get AC. Bulbs, Resistors, Electromagnets, Power Sockets and switches take both.
- The Power Socket carries up to 10 A, 3,000 W at 300 V, instead of 500 W.
- **Lines in old worlds must be rebuilt**: Generator, Transformer if the voltage is high, Rectifier, Battery Bank.
- Both sides need this version.

### Fixed
- Magnets that had just woken up could make a generator stall a weak shaft for a moment.

## [2.12.0] - 2026-12-22

### Added
- **Fuse Box**: hangs between a source and what it protects. It cuts both wires as soon as the current or the voltage reaches its limit, 16 A unless you change it. Sneak and click with empty hands to set both limits. Goggles show what came and which limit it reached. Only a click switches it on again, redstone does not.
- A W scene and handbook text for it, and one in the sample world.

### Changed
- **The Contactor no longer protects anything.** It is a switch for hands, redstone and processors, as in reality. Its limits have moved to the Fuse Box. Contactors in old worlds lose theirs: put a Fuse Box in front of them.
- Both sides need this version.

## [2.11.0] - 2026-12-22

### Added
- **Wrench for bigger programs**: `list a 8` holds values that change, `table t = 5, 7, "HI"` holds fixed ones without using memory, `for i = 1 to 10` counts (also `down to` and `step`), `break` leaves a loop, and defined commands take values and give one back with `return`.
- **Try page** in the program window: runs a Wrench program without a circuit, line by line or at full speed, and shows its values, pins and screen.
- The program window can select with mouse and keyboard, cut, undo and redo. Tab moves selected lines in and out. Long lines scroll sideways.
- The search box of the editor finds ready circuits too.
- A ready board, Password Door, and a longer handbook chapter.

### Changed
- Programs written before keep working, also those that use one of the new words as a name.

## [2.10.0] - 2026-12-22

### Added
- **Bare wires bite**: touching a live Copper Wire or High-Voltage Line hurts from 24 V up, half a heart at 48 V and more than four hearts at 4000 V, twice a second. The server setting `bareWiresHurt` turns it off. A Power Cord is safe.
- **Dried Kelp wraps a wire**: point at the wire and click. It gets a little thicker and is safe to touch. A wrapped wire takes any dye. The wire a click means lights up. Cable Scissors give the kelp back.

### Fixed
- The copper studs of the High-Voltage Insulator floated above the ceramic.

### Changed
- Both sides need this version.

## [2.9.0] - 2026-12-22

### Added
- **Volts and amps on circuit boards**: a new tab with Battery, Ground, Resistor, Potentiometer, Capacitor, Diode, Light-Emitting Diode, NPN and PNP Transistor, Volts to Number and Number to Volts. They sit on the same copper as the gates. A gate gives 0 or 5 V, an input reads 1 from 3 V up and 0 from 2 V down.
- Traces take their color from their voltage. Point at a part or trace to read volts and milliamperes, in the editor and on a board that runs.
- An LED with more than 50 mA burns out. Restarting the circuit repairs it.
- Four ready boards: Battery and LED, Capacitor Blinker, NAND from Transistors, Two-Transistor Flasher.
- A handbook chapter, a practice circuit for each of the new parts and a W scene.
- Point at a Text Terminal in the editor to read what it says.

### Changed
- The mod is now called **Create: Copperlogic**, before that Create: Logicworks. Its id stays `create_circuit`, so worlds and data packs keep working.
- The readme and the description in the mod list are written anew.
- Both sides need this version.

## [2.8.1] - 2026-12-22

### Added
- The Transformer has a window: click it to choose the ratio and to see volts and amps of both sides live. It warns when the low side carries more than 300 V.

### Fixed
- Wires were drawn inside out: one looked at their inner faces. Now they are round and solid, without gaps at the joints, and their pixels have the size of those on the machines. High-Voltage Lines are thinner and have a red or blue sleeve at each end.

### Changed
- A click on the Transformer no longer steps through the ratios.
- Both sides need this version.

## [2.8.0] - 2026-12-22

### Added
- **Multimeter**: touch two terminals to read the voltage between them, the current and loss of a wire, or volts, amps and watts of a block. Without voltage it shows the resistance, and it beeps when the two are joined.
- **Resistor**: a block with real color rings and its value written below them. Click it to choose the rings, from 1 Ω to 9.9 MΩ. It gives off up to 500 W as heat, then it burns.
- **Transformer**: steps voltage down or up by a ratio from 2:1 to 20:1. The handbook says openly that a real one needs alternating current.
- **High-Voltage Line** and **High-Voltage Insulator**: 4000 V, 40 A and 64 blocks in one span.
- **Power Switch**: joins and parts two pairs of wires by hand and protects nothing.
- **Contactor menu**: sneak and click with empty hands to set a voltage and a current limit. Goggles show which one was reached.
- A handbook chapter about measuring, Ohm's law, the color rings and high voltage; three W scenes; station 12 in the sample world.

### Changed
- Copper Wire, Power Cord and Wire Connector stand 300 V. Above that wires spark and melt. **Lines of older worlds that carry more than 300 V need a High-Voltage Line.** The server setting `overvoltage = NONE` turns this off too.
- The Contactor opens as soon as its current limit is reached, not after a while. The limit is 16 A unless you change it.
- Both sides need this version; older clients cannot join.

## [2.7.0] - 2026-12-22

### Added
- **Industrial Generator**: a rotor of one block that works only when eight Generator Housings close the ring around it, corners included. 2 V for each RPM, up to 40 A, 96 SU for each watt and 64 SU per RPM without load.
- **Utility Generator**: a rotor of 3x3 blocks inside a ring of sixteen housings. 8 V for each RPM, up to 120 A, 72 SU for each watt and 256 SU per RPM without load. It is placed and broken as one piece.
- **Generator Housing**: turns the right way by itself, carries the terminals of its generator, and tells through goggles how many blocks are missing.
- **Voltage Converter**: turns high voltage into 48 V for one cord and into FE for the blocks it touches, up to 20,000 FE/t.
- Damage by too much voltage: batteries, motors, magnets and sockets stand 300 V. Above that they spark and smoke, then burn; from three times the voltage on they explode. The server setting `overvoltage` can be `NONE`, `FIRE` or `EXPLOSION`. The Workshop Generator cannot reach that voltage alone.
- A logo in the mod list.
- Two W scenes, a section in the handbook and station 11 in the sample world.

### Changed
- "Generator" in the handbook is now called Workshop Generator, as the block is.

## [2.6.0] - 2026-12-22

### Added
- A practice circuit for every one of the 76 parts. In the handbook each part shows what it is for, what to try and a small live circuit to try it on.
- The sample world has a second wall with a lesson board for every part, next to the levers, barrels, screens and machines the part works with. The texts follow the language of the game, and the reset button covers this wall too.
- The live circuits of the handbook draw text screens, pixel screens and probes, and inputs from the world can be clicked.
- The readme and the mod description say why this mod exists (a tool to teach myself and pass my classes) and that it was made with AI, and which AI did what.

### Changed
- Cleaned the code of leftovers from AI tools: numbered comments, comments that repeat the next line, section bars, class names written out in full, unused texts.
- `INTEGRATION.md` describes the current production chain and dynamo.

## [2.5.3] - 2026-12-22

### Added
- Sample world for trying things out, built by `tools/demo_world.sh` (not part of the jar, texts in Turkish): ten working stations from a two-lever door to a computer, and a button that puts everything back as it was.
- `docs/YAPILANLAR.md`: overview of the mod in Turkish, with five ways to write text on a screen.

### Fixed
- A dial can be turned down in the window of a board: right click takes 1 away, with Shift 16. The mouse wheel turns it both ways, there and in the running editor. Before, right click only moved the picture.
- The number of a dial is no longer hidden behind its output pin.

## [2.5.2] - 2026-12-22

### Added
- **Cable Scissors**: a click takes the wire off a terminal, sneaking takes off all wires of the block, and they cut Ribbon Cable. Shears still take single wires off.

### Changed
- Making electricity is three times as heavy. The Generator takes 144 SU for each watt (was 48) and 6 SU per RPM without load (was 2); the Workshop Dynamo takes 36 SU per RPM (was 12). What they put out is unchanged. Magnets around a Generator cost about 700 SU each, so a weak shaft can no longer feed them.

## [2.5.1] - 2026-12-22

### Changed
- All Turkish texts are rewritten in natural Turkish and use the names of Create's own Turkish translation.
- Block textures are redrawn at 16x16, the size of Minecraft's own blocks. The 3D models keep their shape and item icons stay 32x32.

### Fixed
- The description of the Hysteresis part said the opposite of what it does: it turns on at the high limit and stays on until the value falls to the low one.

## [2.5.0] - 2026-12-22

### Added
- **Wrench**, the mod's own small programming language for the 8-bit processor: `if level < 20`, `output 0 = 1`, `wait 1 second`, `end`. It has loops, own commands, text output, keys and power readings, and it names the line and the reason when something is wrong.
- The program window colours Wrench, indents by itself and shows the assembly a program becomes. A program can be turned into assembly for good; assembly programs from older versions open as before.
- Ready boards **Tank Program** and **Reaction Game**, a handbook chapter about Wrench, and a line in the screen W scene.

### Changed
- A new processor starts with Wrench, and the Hello World board is written in it.

## [2.4.0] - 2026-12-21

### Changed
- All item icons and block textures are redrawn at 32x32 with colours that follow Create's metals and woods. Layered Aseprite sources are in `design/aseprite`, the drawing scripts in `tools/art`.
- New 3D models for the generator, motor, electromagnet, dynamo, battery, contactor, bulb, socket, wire connector and interface module: round bodies, real glass, blades that swing open.
- The wire terminals of the motor and the electromagnet moved from under the block to where they can be seen and clicked. Hanging wires stay connected.
- The rule screen says when a board needs power instead of refusing it.

### Fixed
- The turning shaft of generators, motors and dynamos was invisible while Create's Flywheel rendering was on.

### Removed
- The Starter Card. Rules and templates stay: the table now prints them on Transfer Paper like any other design. Written Starter Cards in existing worlds become finished circuit boards and keep their circuit.

## [2.3.0] - 2026-12-21

### Changed
- **Power is a real electric circuit now.** Blocks have + and − terminals, wires hang between them, and volts, amps and resistance are worked out for every circuit. The ribbon cable is unchanged.
- The Alternator is now the **Workshop Generator**: speed and magnets set its voltage, and it takes stress for the power that is used (48 SU for each watt). It never stalls the shaft it sits on.
- The Copper Stator Coil is now the **Electromagnet**: it strengthens generators and motors, or pulls dropped items when it stands alone.
- The Battery Bank holds 44 to 52 volts; the Workshop Bulb needs 48 volts and burns out above 80.

### Added
- **Copper Wire**, **Power Cord** (both wires at once) and **Wire Connector**. Shears take wires off; more than 20 A melts them.
- **Electric Motor**: voltage sets the speed, polarity the direction, magnets the strength.
- **Contactor**: switches power by hand, redstone or processor, and opens on a short circuit.
- **Power Socket**: joins wires with FE blocks of this and other mods, in both directions.
- Five W scenes and a handbook chapter about wires and motors.

### Removed
- The Copper Power Cable block. In old worlds it becomes a Wire Connector, in inventories Copper Wire. **Old power networks have to be wired again.**

### Fixed
- The handbook showed too little stress for the Workshop Dynamo.

## [2.2.1] - 2026-12-21

### Added
- W scenes for rules on a Starter Card and for the power network, and an advancement for the first Starter Card.

### Fixed
- The goggles said a rule was off although it was on.
- Goggles showed old values on batteries, cables, bulbs and alternators.
- A Dynamo or another mod's generator could not charge a Battery Bank through cable.
- A cable kept showing the voltage of a source that was gone.
- The editor could crash when a saved design of another board size was opened.

## [2.2.0] - 2026-12-21

### Added
- **Power network**: Workshop Alternator (up to four Copper Stator Coils), Battery Bank (250,000 FE), Copper Power Cable and Workshop Bulb, all readable with the `VOLTAGE` sensor mode.
- Processor instructions `PWRV`, `PWRL`, `PWRO`, `PACT`, `PUTC`, `GETC` and the `power_terminal` example.
- Parts for building a processor: `alu8_pro`, `flag_reg`, `reg_file`, `stack8`, `control_unit`, and the `modular_cpu` example.

## [2.1.0] - 2026-12-21

### Added
- **Rule cards**: up to four sentences per card, turned into a real circuit; eight templates; the Engineer's Table now opens with "Build a rule" and "Draw a circuit".
- **Starter Card**: made with a Press in a Basin, written at the table, can be erased and rewritten. Takes circuits up to `freeCost`.
- Goggles explain why a card does what it does, or what is missing.
- W (Ponder) scenes for the table, boards, printing, etching, spilled acid, assembly, module, rack, screen, keyboard and dynamo.
- Handbook: a catalogue of every part and every ready board at the end, search, and F1 in the editor.

## [2.0.0] - 2026-12-21

Complete rewrite of the mod around a real event-driven digital logic simulator, chip hierarchy, modular world hardware, and an interactive in-game handbook.

### Added
- **Digital Logic Core (`logic/`)**:
  - Event-driven simulation engine (`Sim`, `Netlist`, `Compiler`) with 1/4/8-bit signals, tri-state buses (`tri`, `tri8`), pull-up enables, oscillation containment, and server-wide per-tick time budgeting (`budgetMicros`).
  - Full part library: logic gates (`not`, `and`, `or`, `nand`, `nor`, `xor`, `xnor`, 8-bit variants, `mux`/`mux8`), memory (`latch`, `dff`, `toggle`, `reg8`, `counter8`, 4 KB `rom` & `ram`), math (`add8`, `alu8`, `cmp8`, `dec4`, `threshold`, `hysteresis`), timing (`clock` including fast clocks up to 64 cycles/tick, `delay`, `pulse`), front panel (`switch`, `button`, `dial`, `led`, `hex`, `probe`, `buzzer`), world I/O, and computer peripherals.
  - **Custom Chip Hierarchy**: package any pin-annotated design into a reusable `chip:<ref>` stored once by content hash in `DesignLibrary`, with `CC3:...` text export/import.
  - **8-Bit Processor & Assembler (`Mcu`, `Assembler`)**: 8 registers (`r0`–`r7`), 256 B RAM, 2,048 instructions, 16-entry call stack, `.const` and `.data` directives, and hex ROM loader.
- **World Blocks & Networking (`world/`)**:
  - **Circuit Board** (`circuit_board`) with accurate 6-side relative Redstone digital/analog I/O.
  - **Circuit Rack** (`circuit_rack`) holding 8 soldered cards with a shared 200,000 FE buffer and bus.
  - **Ribbon Cable** (`ribbon_cable`) & 16-channel 8-bit `BusNetwork` (up to 1,024 blocks).
  - **Interface Module** (`interface_module`) with 14 modes (10 sensors, Redstone In/Out, Speed Out/Reverse).
  - **Screen** (`circuit_screen`) supporting up to 8×8 multi-block 32×12 ASCII terminals and 64×64 pixel displays.
  - **Keyboard** (`circuit_keyboard`) for typing directly into networked circuits.
  - **Workshop Dynamo** (`circuit_dynamo`) converting Create rotation into FE (`RPM / 4` FE/t at 12 SU/RPM).
- **Mod Integrations (`compat/`)**:
  - Create Rotation Speed Controller control (`speed_out`), native Redstone Link network (`link_in`, `link_out`, `link_aout`), shaft speed/direction/stress sensors.
  - Universal NeoForge `ItemHandler`, `FluidHandler`, and `EnergyStorage` capabilities.
  - Direct voltage reading from Create: TFMG and Create: Power Grid (`VOLTAGE` sensor mode).
- **31 Built-in Examples (`Examples`, `ExamplesTest`)**:
  - For beginners (`lamp`, `two_keys`, `switch_lock`, `door_timer`, `blinker`), for machines (`tank_keeper`, `stock_alarm`, `farm_timer`, `speed_dial`, `elevator_call`, `factory_brain`), and step by step from NAND gates to a processor (`nand_reg1`, `bit_register`, `register8`, `alu_slice`, `gate_alu`, `decoder3`, `gate_counter`, `gate_cpu`).
- **Interactive Engineer's Handbook (`client/guide/`, `guide_book`)**:
  - Brass-workshop themed responsive book screen (two-page spread on wide windows, single-page on narrow windows) with search, keyboard/scroll navigation, item/step strips, truth & instruction tables, and **live clickable mini-circuits** (`LiveCircuitWidget`).
  - Full English (`en_us`) and Turkish (`tr_tr`) localization across 16 chapters and all 31 examples.
- **Fabrication with Create machines**:
  - Printing (Press) and etching (Mixer) happen in a Basin and carry the design to the result; the printed design is not used up.
  - Etching Acid and Spent Acid are liquids with buckets: 200 mB per board, five boards per bucket.
  - Acid poured into the world burns: one heart a second, spent acid half a heart every two seconds.
  - It also wears down the blocks it touches, spent acid faster: stone to cobblestone, stone bricks to cracked ones, polished stone to rough, grass to dirt. Data packs can add blocks with the `create_circuit:corrosion` data map.
  - `drill`, `fit` and `solder` work by hand and with Deployers (`item/Fabrication`), with refillable Hand Drill (+32 uses) and Soldering Iron (+16 uses) and 3 Component Kit tiers.

### Changed
- The mod is now called **Create: Logicworks**. Its id stays `create_circuit`, so worlds and data packs keep working.
- Recipes that use Create materials are no longer made in a crafting table: Basin with Press or Mixer, and Mechanical Crafters for the Rack, Screen and Keyboard.
- Acid flasks from older versions can be emptied with an Item Drain.
- All item and block textures redrawn; the keyboard has real keys.
- Replaced the legacy analog DC solver and board burn-out mechanic with digital logic simulation and pre-fabrication live testing in the Engineer's Table.
- Upgraded design storage to `Design` v3 (board sizes 32×20, 56×36, 96×64) while preserving legacy item loading.

### Server Config
- Added `needsPower`, `freeCost` (64), `costPerFe` (32), `budgetMicros` (2000), and `gatesOnly` (false).

---

## [1.x] - 2026-10 (Legacy)
- `1.14.0`: 2-layer PCB editor, union-find netlist/DRC, read-only board viewer, ground processing.
- `1.1.0`: Ported from Minecraft 1.20.1 Forge to Minecraft 1.21.1 NeoForge.
- `1.0.0` (prototype, not the release above): Initial 1.20.1 Forge prototype (`legacy/1.20.1-forge`).
