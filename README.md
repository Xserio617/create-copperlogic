<p align="center">
  <img src="docs/images/title.png" alt="Create: Copperlogic" width="760">
</p>

<p align="center">
  <b>Design a circuit board, make it with Create machines, let it run your factory.</b><br>
  Minecraft 1.21.1 · NeoForge · Create 6
</p>

<p align="center">
  <a href="https://www.curseforge.com/minecraft/mc-mods/create-copperlogic">CurseForge</a> ·
  <a href="../../releases/latest">Download</a> ·
  <a href="CHANGELOG.md">Changelog</a> ·
  <a href="README.tr.md">Türkçe</a>
</p>

![Boards, a rack, a screen, a keyboard and the Engineer's Table](docs/images/computer.jpg)

Copperlogic adds real circuit boards to Create. You draw one at the Engineer's Table, where it runs while you draw. Then you press, etch, drill, fit and solder it, and hang it on a wall. The first board can be a single sentence. The last one can be an 8-bit computer you built from gates.

## Install

1. Install [NeoForge](https://neoforged.net/) `21.1.x` for Minecraft `1.21.1`.
2. Put [Create](https://modrinth.com/mod/create) `6.0.9` or newer into your `mods` folder.
3. Add the `create_circuit` jar from [CurseForge](https://www.curseforge.com/minecraft/mc-mods/create-copperlogic) or the [latest release](../../releases/latest).

A server and its players need the same version.

## Your first board

1. Craft an **Engineer's Table** and an **Engineer's Handbook**.
2. Open the table and join two redstone inputs, an AND gate and a redstone output. Trying it costs nothing.
3. Click **Print** with Transfer Paper in your inventory.
4. Make the board with Create, as shown below.
5. Hang it between two levers. It works at once, and small boards need no energy.

![Two inputs, an AND gate and an output in the circuit editor](docs/images/editor.jpg)

Hold **W** over an item for a short scene, or press **F1** over a part in the editor to open its page in the handbook.

## From drawing to board

| Step | What you need |
|---|---|
| **Press** | Copper Clad Plate and the printed design in a Basin under a Mechanical Press. You keep the design. |
| **Etch** | The plate and 200 mB Etching Acid in a Basin under a Mechanical Mixer |
| **Drill** | Hand Drill or Drill Bit |
| **Fit** | The Component Kit the design asks for |
| **Solder** | Soldering Iron or Solder |

The last three steps work by hand or with Deployers, so the whole line can be automated. Take care with the acid: spilled, it hurts players and eats into blocks.

## Pick your level

Everything runs on the same boards. Start where you like and go deeper when you are curious.

### Say it in a sentence

<img src="docs/images/rule_card.jpg" alt="A rule card with several rules" width="560">

A **rule card** is made by clicking words together. Behind it is a real circuit, and one click shows it.

### Draw it

91 parts are there to combine: gates, memory, timers, arithmetic, sensors, wireless links, displays, a keyboard and a processor. Any drawing with pins can become a chip of your own. 41 ready boards can be opened, changed and taken apart, and one of them plays Pong.

![Chips with legs, copper traces and lamps on a board](docs/images/chips.jpg)

### Work with volts

Batteries, resistors, capacitors, diodes, LEDs and transistors share the copper with the gates. An LED without a resistor burns out, as it should.

### Write it

The processor part runs **Wrench**, a small language made for this mod. You can step through a program line by line and see the assembly it turns into.

Commands you use often can go into a library of your own and come back with `import`. `rpm bolt author/name` fetches libraries of other players from [copperlogic-bolts](https://github.com/Xserio617/copperlogic-bolts) on GitHub. That happens only when you write the command, and `libraryDownloads` in the client settings turns it off.

```text
forever
  level = input 0
  if level < 20
    output 0 = 1    # pump on
  end
  if level > 90
    output 0 = 0    # pump off
  end
  wait 1 second
end
```

### Build the processor yourself

Registers, an ALU and a program counter are enough for a computer of your own. One of the ready boards is an 8-bit computer that prints the Fibonacci numbers.

## Electricity

![Generators, transformer, batteries and a bulb joined by wires](docs/images/generators.jpg)

- **Wires** hang between + and − terminals. Voltage, current and resistance are worked out for the whole network.
- **Generators** in three sizes give AC. Batteries and motors need DC, so a **Rectifier** goes in between.
- **Resistors, diodes, capacitors and a rheostat** shape the current. A computer can move the slider of the rheostat.
- **Transformers** are wound turn by turn, and **Fuse Boxes** cut the power at the limits you set.
- **Batteries** grow together like Fluid Tanks.
- **Electric machines** work without a shaft. The Electric Mixer, Saw and Grinder are 3 times as fast as Create's machines and the Hydraulic Press presses 10 items at once, for a lot of power. The **Electric Heater** heats a Basin without a blaze.
- **Voltmeter**, **Ampermeter** and the hand-held **Multimeter** show what is going on.
- **Gauge** shows speed, fluid, items or a value from far away with a needle, **Speaker** plays notes sent by a board, and the **One-Button Remote** sends one Redstone Link frequency. The flat **Gauge Panel** has four needles and fits on a wall or a tank.

Bare wires hurt; Dried Kelp insulates them. Too much voltage melts wires and can blow up machines, unless the server turns that off.

| ![Meters, a switch, a contactor, a fuse box and a resistor in front of transformers and batteries](docs/images/electric.jpg) | ![Grinder, heater, mixer, press, deployer and saw on wires](docs/images/machines.jpg) |
|---|---|

## On the move

Boards and racks keep working on trains, and on airships, cars and planes of Create: Aeronautics. A program can steer to a place with `go x, y, z`; a plane you still take off and land yourself. Boards on the same Ribbon Cable can send each other messages and programs.

## Blocks to build with

![Platings, panels, bricks, doors and workshop wood](docs/images/blocks.jpg)

Platings, panels, tiles, two doors and workshop wood for every kind of tree. Saw the planks of any tree into workshop wood; sheets of metal, a Stonecutter or Saw and a few brass nuggets make the rest.

## Learn by building

| ![The topics of the handbook](docs/images/handbook.jpg) | ![A page of the handbook with a moving picture](docs/images/handbook_page.jpg) |
|---|---|

The circuit editor teaches itself: 146 small live lessons go from the first lamp through every part to the language Wrench. The ? button opens them.

The handbook has 22 chapters with circuits you can click, in English and Turkish. Every part has a small practice circuit of its own. Engineer's Goggles tell you why a rule is on or off.

## Works with

Only Create is required.

| Mod | What happens |
|---|---|
| **Create** | Redstone Links, Display Links, Speed Controllers, stress and speed, Deployers, goggles |
| **Mods with FE, items or fluids** | Sensors read their blocks, and the Power Socket joins wires with FE |
| **TFMG, Power Grid** | The voltage sensor reads their networks |
| **CC: Tweaked** | Boards and racks are peripherals |

Addon authors can read [INTEGRATION.md](INTEGRATION.md) (Turkish).

## Server settings

| Setting | Default | Meaning |
|---|---|---|
| `needsPower` | `true` | Large circuits need FE |
| `freeCost` | `64` | Highest part cost that runs without energy |
| `costPerFe` | `32` | Part cost for each 1 FE/t |
| `budgetMicros` | `2000` | Time all circuits together may take per tick, in µs |
| `libraryMegabytes` | `64` | Room for all printed designs and chips of the world, in MB |
| `gatesOnly` | `false` | Turns off ready-made memory, arithmetic and processors |
| `overvoltage` | `EXPLOSION` | What too much voltage may do: `NONE`, `FIRE` or `EXPLOSION` |
| `bareWiresHurt` | `true` | Touching a bare live wire hurts |

## Why I made it, and how

I made this mod first of all **to teach myself and to pass my classes**. Logic gates, memory, processors and electric circuits are easier for me to learn by building and breaking them in a game I like. If it helps you too, all the better.

**It was made with AI, and I say so openly.** Most of the code and texts, including most of this page, and all machine sounds come from Claude (Anthropic). I redrew some of the item icons and models myself; the logo, most block and window textures and most of the art added in 1.0.2 come from the AI-assisted versions. Gemini (Google) worked on two early versions, and a few old commits are signed by CommandCodeBot. The idea and the decisions are mine, and so is trying it in the game and sending back what I did not like.

Automated tests cover the code, but mistakes may remain. If something is broken or explained wrongly, please [open an issue](../../issues). Check it against your own course material before you rely on it.

## Build it yourself

You need Java 21.

```bash
./gradlew build          # makes the jar in build/libs and runs the unit tests
sh tools/gametest.sh     # runs the tests in a real server world
```

If Gradle does not find your JDK, change `org.gradle.java.installations.paths` in `gradle.properties`.

## License

[MIT](LICENSE). Create belongs to its own authors; this is an unofficial addon.
