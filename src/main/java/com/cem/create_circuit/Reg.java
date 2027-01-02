package com.cem.create_circuit;

import com.cem.create_circuit.item.PrintItem;
import com.cem.create_circuit.world.Print;
import com.cem.create_circuit.world.PrintEntity;
import com.cem.create_circuit.world.PrinterBlock;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.block.Blocks;
import com.cem.create_circuit.item.CableScissorsItem;
import com.simibubi.create.content.processing.sequenced.SequencedAssemblyItem;
import com.simibubi.create.AllBlockEntityTypes;
import com.simibubi.create.content.decoration.slidingDoor.SlidingDoorBlock;
import net.neoforged.neoforge.event.BlockEntityTypeAddBlocksEvent;
import com.cem.create_circuit.item.CircuitBlockItem;
import com.cem.create_circuit.item.CircuitItem;
import com.cem.create_circuit.item.GuideBookItem;
import com.cem.create_circuit.item.MultimeterItem;
import com.cem.create_circuit.item.RemoteItem;
import com.cem.create_circuit.item.RefillableItem;
import com.cem.create_circuit.item.WireItem;
import com.cem.create_circuit.logic.Examples;
import com.cem.create_circuit.world.AlternatorBlock;
import com.cem.create_circuit.world.RotorPartBlock;
import com.cem.create_circuit.world.RingGeneratorBlock;
import com.cem.create_circuit.world.GeneratorHousingBlock;
import com.cem.create_circuit.world.RectifierBlock;
import com.cem.create_circuit.world.BatteryBankBlock;
import com.cem.create_circuit.world.BoardBlock;
import com.cem.create_circuit.world.BoardEntity;
import com.cem.create_circuit.world.CableBlock;
import com.cem.create_circuit.world.CapacitorBlock;
import com.cem.create_circuit.world.DiodeBlock;
import com.cem.create_circuit.world.CircuitRef;
import com.cem.create_circuit.world.ConnectorBlock;
import com.cem.create_circuit.world.ContactorBlock;
import com.cem.create_circuit.world.FuseBoxBlock;
import com.cem.create_circuit.world.DynamoBlock;
import com.cem.create_circuit.world.ElectricBulbBlock;
import com.cem.create_circuit.world.ElectricDeployerBlock;
import com.cem.create_circuit.world.ElectricGrinderBlock;
import com.cem.create_circuit.world.ElectricHeaterBlock;
import com.cem.create_circuit.world.ElectricMixerBlock;
import com.cem.create_circuit.world.ElectricMotorBlock;
import com.cem.create_circuit.world.ElectricSawBlock;
import com.cem.create_circuit.world.HydraulicPressBlock;
import com.cem.create_circuit.world.DashboardGaugeBlock;
import com.cem.create_circuit.world.GaugePanelBlock;
import com.cem.create_circuit.world.MeterBlock;
import com.cem.create_circuit.world.SpeakerBlock;
import com.cem.create_circuit.world.ElectromagnetBlock;
import com.cem.create_circuit.world.InsulatorBlock;
import com.cem.create_circuit.world.KeyboardBlock;
import com.cem.create_circuit.world.ModuleBlock;
import com.cem.create_circuit.world.PowerSocketBlock;
import com.cem.create_circuit.world.RackBlock;
import com.cem.create_circuit.world.ResistorBlock;
import com.cem.create_circuit.world.RheostatBlock;
import com.cem.create_circuit.world.ScreenBlock;
import com.cem.create_circuit.world.SwitchBlock;
import com.cem.create_circuit.world.TableBlock;
import com.cem.create_circuit.world.TransformerBlock;
import com.cem.create_circuit.world.WireKind;
import com.mojang.serialization.Codec;
import com.simibubi.create.content.processing.AssemblyOperatorBlockItem;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.DoubleHighBlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.fluids.FluidType;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

import java.util.List;
import java.util.stream.Stream;
import java.util.function.Function;
import java.util.function.Supplier;

public final class Reg {

    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(CreateCircuit.MOD_ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(CreateCircuit.MOD_ID);
    private static final DeferredRegister<BlockEntityType<?>> ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, CreateCircuit.MOD_ID);
    private static final DeferredRegister<EntityType<?>> MOBILE =
            DeferredRegister.create(Registries.ENTITY_TYPE, CreateCircuit.MOD_ID);
    private static final DeferredRegister<DataComponentType<?>> COMPONENTS =
            DeferredRegister.create(Registries.DATA_COMPONENT_TYPE, CreateCircuit.MOD_ID);
    private static final DeferredRegister<FluidType> FLUID_TYPES =
            DeferredRegister.create(NeoForgeRegistries.Keys.FLUID_TYPES, CreateCircuit.MOD_ID);
    private static final DeferredRegister<Fluid> FLUIDS = DeferredRegister.create(Registries.FLUID, CreateCircuit.MOD_ID);
    private static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(Registries.SOUND_EVENT, CreateCircuit.MOD_ID);
    private static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, CreateCircuit.MOD_ID);

    public static final DeferredHolder<SoundEvent, SoundEvent> SOUND_MOTOR = sound("electric_motor"), SOUND_GENERATOR = sound("generator"),
            SOUND_LARGE_GENERATOR = sound("large_generator"), SOUND_SAW = sound("electric_saw"), SOUND_GEARBOX = sound("gearbox"),
            SOUND_PUMP = sound("hydraulic_pump"), SOUND_PRESS = sound("press_hit"), SOUND_ARM = sound("pneumatic_arm");

    // ##components
    public static final Supplier<DataComponentType<CircuitRef>> CIRCUIT = COMPONENTS.register("circuit",
            () -> DataComponentType.<CircuitRef>builder().persistent(CircuitRef.CODEC)
                    .networkSynchronized(CircuitRef.STREAM_CODEC).build());

    public static final Supplier<DataComponentType<Print>> PRINTED = COMPONENTS.register("print",
            () -> DataComponentType.<Print>builder().persistent(Print.CODEC)
                    .networkSynchronized(Print.STREAM_CODEC).build());
    public static final Supplier<DataComponentType<Boolean>> FITTED = flag("fitted");
    public static final Supplier<DataComponentType<Boolean>> SOLDERED = flag("pcb_soldered");

    public static final Supplier<DataComponentType<String>> FREQUENCY = COMPONENTS.register("frequency",
            () -> DataComponentType.<String>builder().persistent(Codec.STRING).networkSynchronized(ByteBufCodecs.STRING_UTF8).build());

    public static final Supplier<DataComponentType<Boolean>> LATCH = flag("latch"), SENDING = flag("sending");

    public static final Supplier<DataComponentType<CompoundTag>> LEGACY_DESIGN = COMPONENTS.register("pcb_design",
            () -> DataComponentType.<CompoundTag>builder().persistent(CompoundTag.CODEC)
                    .networkSynchronized(ByteBufCodecs.COMPOUND_TAG).build());

    public static final Supplier<DataComponentType<Long>> LEGACY_ENERGY = COMPONENTS.register("pcb_energy",
            () -> DataComponentType.<Long>builder().persistent(Codec.LONG)
                    .networkSynchronized(ByteBufCodecs.VAR_LONG).build());

    public static final Supplier<DataComponentType<List<TableBlock.Kept>>> DRAWINGS = COMPONENTS.register("drawings",
            () -> DataComponentType.<List<TableBlock.Kept>>builder().persistent(TableBlock.Kept.CODEC.listOf())
                    .networkSynchronized(TableBlock.Kept.STREAM_CODEC.apply(ByteBufCodecs.list())).build());

    public static final Supplier<DataComponentType<MultimeterItem.Mode>> METER_MODE = COMPONENTS.register("meter_mode",
            () -> DataComponentType.<MultimeterItem.Mode>builder().persistent(MultimeterItem.Mode.CODEC)
                    .networkSynchronized(ByteBufCodecs.VAR_INT.map(MultimeterItem.Mode::of, MultimeterItem.Mode::ordinal)).build());

    public static final Supplier<DataComponentType<String>> METER_SCREEN = COMPONENTS.register("meter_screen",
            () -> DataComponentType.<String>builder().persistent(Codec.STRING)
                    .networkSynchronized(ByteBufCodecs.STRING_UTF8).build());

    public static final Supplier<DataComponentType<Float>> METER_NEEDLE = COMPONENTS.register("meter_needle",
            () -> DataComponentType.<Float>builder().persistent(Codec.FLOAT).networkSynchronized(ByteBufCodecs.FLOAT).build());

    public static final Supplier<DataComponentType<WireItem.Start>> WIRE_START = COMPONENTS.register("wire_start",
            () -> DataComponentType.<WireItem.Start>builder().persistent(WireItem.Start.CODEC)
                    .networkSynchronized(WireItem.Start.STREAM_CODEC).build());

    public static final TagKey<Item> COPPER_NUGGETS = ItemTags.create(ResourceLocation.fromNamespaceAndPath("c", "nuggets/copper"));

    // ##blocks
    public static final DeferredBlock<BoardBlock> BOARD = block("circuit_board", BoardBlock::new,
            machine(MapColor.COLOR_GREEN).strength(1.5f, 6).noLootTable());
    public static final DeferredBlock<TableBlock> TABLE = block("engineers_table", TableBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(2, 6).sound(SoundType.WOOD).noOcclusion());

    public static final DeferredBlock<TableBlock> CREATIVE_TABLE = block("creative_engineers_table", TableBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PURPLE).strength(2, 6).sound(SoundType.WOOD).noOcclusion());
    public static final DeferredBlock<RackBlock> RACK = block("circuit_rack", RackBlock::new, machine(MapColor.STONE));
    public static final DeferredBlock<CableBlock> CABLE = block("ribbon_cable", CableBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GRAY).strength(0.4f).sound(SoundType.WOOL).noOcclusion());
    public static final DeferredBlock<ScreenBlock> SCREEN = block("circuit_screen", ScreenBlock::new, machine(MapColor.COLOR_BLACK));

    public static final DeferredBlock<ScreenBlock> TONE_SCREEN = block("tone_screen", ScreenBlock::new, machine(MapColor.COLOR_BLACK));
    public static final DeferredBlock<KeyboardBlock> KEYBOARD = block("circuit_keyboard", KeyboardBlock::new, machine(MapColor.STONE));
    public static final DeferredBlock<ModuleBlock> MODULE = block("interface_module", ModuleBlock::new, machine(MapColor.STONE));
    public static final DeferredBlock<DynamoBlock> DYNAMO = block("circuit_dynamo", DynamoBlock::new, machine(MapColor.STONE));
    public static final DeferredBlock<AlternatorBlock> ALTERNATOR = block("alternator", AlternatorBlock::new, machine(MapColor.COLOR_ORANGE));
    public static final DeferredBlock<ElectricMotorBlock> MOTOR = block("electric_motor", ElectricMotorBlock::new, machine(MapColor.COLOR_ORANGE));
    public static final DeferredBlock<ElectromagnetBlock> COPPER_COIL = block("copper_coil", ElectromagnetBlock::new, machine(MapColor.COLOR_ORANGE));
    public static final DeferredBlock<RingGeneratorBlock> INDUSTRIAL_GENERATOR = block("industrial_generator",
            p -> new RingGeneratorBlock(p, RingGeneratorBlock.INDUSTRIAL), machine(MapColor.COLOR_ORANGE).pushReaction(PushReaction.BLOCK));
    public static final DeferredBlock<RingGeneratorBlock> UTILITY_GENERATOR = block("utility_generator",
            p -> new RingGeneratorBlock(p, RingGeneratorBlock.UTILITY), machine(MapColor.COLOR_ORANGE).strength(5, 12).pushReaction(PushReaction.BLOCK));
    public static final DeferredBlock<RotorPartBlock> ROTOR_PART = block("utility_generator_part", RotorPartBlock::new,
            machine(MapColor.COLOR_ORANGE).strength(5, 12).pushReaction(PushReaction.BLOCK).noLootTable());
    public static final DeferredBlock<GeneratorHousingBlock> HOUSING = block("generator_housing", GeneratorHousingBlock::new,
            machine(MapColor.COLOR_GRAY).pushReaction(PushReaction.BLOCK));
    public static final DeferredBlock<RectifierBlock> RECTIFIER = block("voltage_converter", RectifierBlock::new, machine(MapColor.COLOR_GRAY));
    public static final DeferredBlock<BatteryBankBlock> BATTERY_BANK = block("battery_bank",
            p -> new BatteryBankBlock(p, BatteryBankBlock.WORKSHOP), machine(MapColor.COLOR_GRAY));
    public static final DeferredBlock<BatteryBankBlock> INDUSTRIAL_BATTERY = block("industrial_battery",
            p -> new BatteryBankBlock(p, BatteryBankBlock.INDUSTRIAL), machine(MapColor.COLOR_GRAY).strength(4, 8));
    public static final DeferredBlock<BatteryBankBlock> CREATIVE_BATTERY = block("creative_battery",
            p -> new BatteryBankBlock(p, BatteryBankBlock.CREATIVE), machine(MapColor.COLOR_PURPLE));

    // ##blocks-to-build-with
    public static final DeferredBlock<Block> WORKSHOP_PLANKS = BLOCKS.registerSimpleBlock("workshop_planks", wood());
    public static final DeferredBlock<StairBlock> WORKSHOP_STAIRS = block("workshop_stairs", p -> new StairBlock(WORKSHOP_PLANKS.get().defaultBlockState(), p), wood());
    public static final DeferredBlock<SlabBlock> WORKSHOP_SLAB = block("workshop_slab", SlabBlock::new, wood());
    public static final DeferredBlock<Block> WORKSHOP_PARQUET = BLOCKS.registerSimpleBlock("workshop_parquet", wood());
    public static final DeferredBlock<Block> WORKSHOP_PANEL = BLOCKS.registerSimpleBlock("workshop_panel", wood());
    public static final DeferredBlock<RotatedPillarBlock> WORKSHOP_BEAM = block("workshop_beam", RotatedPillarBlock::new, wood());
    public static final DeferredBlock<Block> MACHINE_PLATING = BLOCKS.registerSimpleBlock("machine_plating", plating(MapColor.STONE));
    public static final DeferredBlock<Block> DARK_PLATING = BLOCKS.registerSimpleBlock("dark_plating", plating(MapColor.COLOR_BLACK));
    public static final DeferredBlock<Block> HAZARD_PLATING = BLOCKS.registerSimpleBlock("hazard_plating", plating(MapColor.COLOR_YELLOW));
    public static final DeferredBlock<Block> STEEL_PLATING = BLOCKS.registerSimpleBlock("steel_plating", plating(MapColor.COLOR_GRAY));
    public static final DeferredBlock<Block> CORRUGATED_PLATING = BLOCKS.registerSimpleBlock("corrugated_plating", plating(MapColor.STONE));
    public static final DeferredBlock<Block> BANDED_PLATING = BLOCKS.registerSimpleBlock("banded_plating", plating(MapColor.STONE));
    public static final DeferredBlock<Block> VENT_PANEL = BLOCKS.registerSimpleBlock("vent_panel", plating(MapColor.GOLD));
    public static final DeferredBlock<Block> WORKSHOP_PLASTER = BLOCKS.registerSimpleBlock("workshop_plaster",
            BlockBehaviour.Properties.of().mapColor(MapColor.SAND).strength(1.5f, 6).sound(SoundType.CALCITE).requiresCorrectToolForDrops());
    public static final DeferredBlock<Block> COPPER_PLATING = BLOCKS.registerSimpleBlock("copper_plating", plating(MapColor.COLOR_ORANGE));
    public static final DeferredBlock<Block> BRASS_PLATING = BLOCKS.registerSimpleBlock("brass_plating", plating(MapColor.GOLD));
    public static final DeferredBlock<Block> TREAD_PLATING = BLOCKS.registerSimpleBlock("tread_plating", plating(MapColor.STONE));
    public static final DeferredBlock<Block> CONCRETE_PANEL = BLOCKS.registerSimpleBlock("concrete_panel", masonry(MapColor.STONE));
    public static final DeferredBlock<Block> WORKSHOP_BRICKS = BLOCKS.registerSimpleBlock("workshop_bricks", masonry(MapColor.TERRACOTTA_RED));
    public static final DeferredBlock<Block> PIPE_PANEL = BLOCKS.registerSimpleBlock("pipe_panel", plating(MapColor.COLOR_ORANGE));
    public static final DeferredBlock<Block> CABLE_PANEL = BLOCKS.registerSimpleBlock("cable_panel", plating(MapColor.COLOR_BLACK));
    public static final DeferredBlock<Block> INDICATOR_PANEL = BLOCKS.registerSimpleBlock("indicator_panel", plating(MapColor.COLOR_BLACK));
    public static final DeferredBlock<Block> TIMBERED_PLASTER = BLOCKS.registerSimpleBlock("timbered_plaster", masonry(MapColor.SAND));
    public static final DeferredBlock<Block> WORKSHOP_TILES = BLOCKS.registerSimpleBlock("workshop_tiles", masonry(MapColor.COLOR_GRAY));

    public static final DeferredBlock<SlidingDoorBlock> STEEL_FOLDING_DOOR = block("steel_folding_door", p -> SlidingDoorBlock.metal(p, true), plating(MapColor.COLOR_GRAY).noOcclusion());
    public static final DeferredBlock<SlidingDoorBlock> WORKSHOP_SLIDING_DOOR = block("workshop_sliding_door", p -> SlidingDoorBlock.metal(p, false), plating(MapColor.COLOR_GRAY).noOcclusion());

    public static final List<DeferredBlock<? extends Block>> TIMBER = Stream.of(
            timber("jungle", Blocks.JUNGLE_PLANKS),
            timber("oak", Blocks.OAK_PLANKS),
            timber("birch", Blocks.BIRCH_PLANKS),
            timber("acacia", Blocks.ACACIA_PLANKS),
            timber("dark_oak", Blocks.DARK_OAK_PLANKS),
            timber("mangrove", Blocks.MANGROVE_PLANKS),
            timber("cherry", Blocks.CHERRY_PLANKS),
            timber("bamboo", Blocks.BAMBOO_PLANKS),
            timber("crimson", Blocks.CRIMSON_PLANKS),
            timber("warped", Blocks.WARPED_PLANKS))
            .<DeferredBlock<? extends Block>>flatMap(List::stream).toList();

    public static final List<DeferredBlock<Block>> SHAPED = List.of(MACHINE_PLATING, DARK_PLATING, HAZARD_PLATING, STEEL_PLATING, CORRUGATED_PLATING, WORKSHOP_PLASTER,
            COPPER_PLATING, BRASS_PLATING, TREAD_PLATING, CONCRETE_PANEL, WORKSHOP_BRICKS, WORKSHOP_TILES);
    public static final List<DeferredBlock<StairBlock>> STAIRS = SHAPED.stream().map(b -> BLOCKS.register(b.getId().getPath() + "_stairs",
            () -> new StairBlock(b.get().defaultBlockState(), BlockBehaviour.Properties.ofFullCopy(b.get())))).toList();
    public static final List<DeferredBlock<SlabBlock>> SLABS = SHAPED.stream().map(b -> BLOCKS.register(b.getId().getPath() + "_slab",
            () -> new SlabBlock(BlockBehaviour.Properties.ofFullCopy(b.get())))).toList();
    public static final List<DeferredBlock<? extends Block>> BUILDING = Stream.<List<? extends DeferredBlock<? extends Block>>>of(List.of(WORKSHOP_PLANKS, WORKSHOP_STAIRS, WORKSHOP_SLAB, WORKSHOP_PARQUET,
            WORKSHOP_PANEL, WORKSHOP_BEAM), TIMBER, List.of(MACHINE_PLATING, DARK_PLATING, HAZARD_PLATING,
            STEEL_PLATING, CORRUGATED_PLATING, BANDED_PLATING, VENT_PANEL, WORKSHOP_PLASTER,
            COPPER_PLATING, BRASS_PLATING, TREAD_PLATING, CONCRETE_PANEL, WORKSHOP_BRICKS, PIPE_PANEL, CABLE_PANEL, INDICATOR_PANEL, TIMBERED_PLASTER, WORKSHOP_TILES), STAIRS, SLABS).<DeferredBlock<? extends Block>>flatMap(List::stream).toList();
    public static final List<DeferredBlock<SlidingDoorBlock>> DOORS = List.of(STEEL_FOLDING_DOOR, WORKSHOP_SLIDING_DOOR);
    public static final DeferredBlock<MeterBlock> VOLTMETER = block("voltmeter", p -> new MeterBlock(p, false), machine(MapColor.STONE));
    public static final DeferredBlock<MeterBlock> AMMETER = block("ammeter", p -> new MeterBlock(p, true), machine(MapColor.STONE));
    public static final DeferredBlock<DashboardGaugeBlock> DASHBOARD_GAUGE = block("dashboard_gauge", DashboardGaugeBlock::new, machine(MapColor.COLOR_CYAN));
    public static final DeferredBlock<GaugePanelBlock> GAUGE_PANEL = block("gauge_panel", GaugePanelBlock::new, machine(MapColor.GOLD));
    public static final DeferredBlock<PrinterBlock> PRINTER = block("printer", PrinterBlock::new, machine(MapColor.COLOR_GRAY).noOcclusion());
    public static final DeferredBlock<SpeakerBlock> SPEAKER = block("speaker", SpeakerBlock::new, wood().noOcclusion());
    public static final DeferredBlock<ElectricMixerBlock> ELECTRIC_MIXER = block("electric_mixer", ElectricMixerBlock::new, machine(MapColor.COLOR_ORANGE));
    public static final DeferredBlock<ElectricSawBlock> ELECTRIC_SAW = block("electric_saw", ElectricSawBlock::new, machine(MapColor.COLOR_ORANGE));
    public static final DeferredBlock<ElectricDeployerBlock> ELECTRIC_DEPLOYER = block("electric_deployer", ElectricDeployerBlock::new, machine(MapColor.COLOR_ORANGE));
    public static final DeferredBlock<HydraulicPressBlock> HYDRAULIC_PRESS = block("hydraulic_press", HydraulicPressBlock::new, machine(MapColor.COLOR_GRAY));
    public static final DeferredBlock<ElectricGrinderBlock> ELECTRIC_GRINDER = block("electric_grinder", ElectricGrinderBlock::new, machine(MapColor.COLOR_GRAY));
    public static final DeferredBlock<ElectricHeaterBlock> ELECTRIC_HEATER = block("electric_heater", ElectricHeaterBlock::new, machine(MapColor.COLOR_GRAY));
    public static final DeferredBlock<ConnectorBlock> CONNECTOR = block("wire_connector", ConnectorBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_ORANGE).strength(0.6f).sound(SoundType.COPPER).noOcclusion());
    public static final DeferredBlock<PowerSocketBlock> SOCKET = block("power_socket", PowerSocketBlock::new, machine(MapColor.STONE));
    public static final DeferredBlock<ContactorBlock> CONTACTOR = block("contactor", ContactorBlock::new, machine(MapColor.STONE));
    public static final DeferredBlock<FuseBoxBlock> FUSE_BOX = block("fuse_box", FuseBoxBlock::new, machine(MapColor.COLOR_GRAY));
    public static final DeferredBlock<SwitchBlock> SWITCH = block("power_switch", SwitchBlock::new, machine(MapColor.STONE));
    public static final DeferredBlock<ResistorBlock> RESISTOR = block("resistor", ResistorBlock::new, machine(MapColor.SAND));
    public static final DeferredBlock<RheostatBlock> RHEOSTAT = block("rheostat", RheostatBlock::new, machine(MapColor.SAND));
    public static final DeferredBlock<DiodeBlock> DIODE = block("diode", p -> new DiodeBlock(p, false), machine(MapColor.SAND));
    public static final DeferredBlock<DiodeBlock> ZENER_DIODE = block("zener_diode", p -> new DiodeBlock(p, true), machine(MapColor.SAND));
    public static final DeferredBlock<CapacitorBlock> CAPACITOR = block("capacitor", CapacitorBlock::new, machine(MapColor.SAND));
    public static final DeferredBlock<TransformerBlock> TRANSFORMER = block("transformer", TransformerBlock::new, machine(MapColor.COLOR_GRAY));
    public static final DeferredBlock<InsulatorBlock> INSULATOR = block("high_voltage_insulator", InsulatorBlock::new, machine(MapColor.SAND));
    public static final DeferredBlock<ElectricBulbBlock> ELECTRIC_BULB = bulb("electric_bulb", ElectricBulbBlock.WORKSHOP);
    public static final DeferredBlock<ElectricBulbBlock> ROUND_BULB = bulb("round_bulb", ElectricBulbBlock.ROUND);
    public static final DeferredBlock<ElectricBulbBlock> TWISTER_BULB = bulb("twister_bulb", ElectricBulbBlock.TWISTER);

    public static final Liquid ETCHING_ACID = Liquid.acid("etching_acid", MapColor.COLOR_LIGHT_GREEN, 2, 20, 80, FLUID_TYPES, FLUIDS, BLOCKS, ITEMS);
    public static final Liquid SPENT_ACID = Liquid.acid("spent_acid", MapColor.TERRACOTTA_GREEN, 1, 40, 30, FLUID_TYPES, FLUIDS, BLOCKS, ITEMS);

    public static final Liquid MOLTEN_ROSIN = Liquid.syrup("molten_rosin", MapColor.COLOR_ORANGE, FLUID_TYPES, FLUIDS, BLOCKS, ITEMS);

    // ##block-entities
    public static final Supplier<BlockEntityType<BoardEntity>> BOARD_ENTITY = entity("circuit_board", BoardEntity::new, BOARD);
    public static final Supplier<BlockEntityType<TableBlock.Entity>> TABLE_ENTITY = entity("engineers_table", TableBlock.Entity::new, TABLE, CREATIVE_TABLE);
    public static final Supplier<BlockEntityType<RackBlock.Entity>> RACK_ENTITY = entity("circuit_rack", RackBlock.Entity::new, RACK);
    public static final Supplier<BlockEntityType<ScreenBlock.Entity>> SCREEN_ENTITY = entity("circuit_screen", ScreenBlock.Entity::new, SCREEN, TONE_SCREEN);
    public static final Supplier<BlockEntityType<ModuleBlock.Entity>> MODULE_ENTITY = entity("interface_module", ModuleBlock.Entity::new, MODULE);
    public static final Supplier<BlockEntityType<DynamoBlock.Entity>> DYNAMO_ENTITY = entity("circuit_dynamo", DynamoBlock.Entity::new, DYNAMO);
    public static final Supplier<BlockEntityType<AlternatorBlock.Entity>> ALTERNATOR_ENTITY = entity("alternator", AlternatorBlock.Entity::new, ALTERNATOR);
    public static final Supplier<BlockEntityType<RingGeneratorBlock.Entity>> RING_GENERATOR_ENTITY = ENTITIES.register("ring_generator",
            () -> BlockEntityType.Builder.of(RingGeneratorBlock.Entity::new, INDUSTRIAL_GENERATOR.get(), UTILITY_GENERATOR.get()).build(null));
    public static final Supplier<BlockEntityType<GeneratorHousingBlock.Entity>> HOUSING_ENTITY = entity("generator_housing", GeneratorHousingBlock.Entity::new, HOUSING);
    public static final Supplier<BlockEntityType<RectifierBlock.Entity>> RECTIFIER_ENTITY = entity("voltage_converter", RectifierBlock.Entity::new, RECTIFIER);
    public static final Supplier<BlockEntityType<BatteryBankBlock.Entity>> BATTERY_ENTITY = entity("battery_bank", BatteryBankBlock.Entity::new, BATTERY_BANK);
    public static final Supplier<BlockEntityType<BatteryBankBlock.Entity>> INDUSTRIAL_BATTERY_ENTITY = entity("industrial_battery", BatteryBankBlock.Entity::new, INDUSTRIAL_BATTERY);
    public static final Supplier<BlockEntityType<BatteryBankBlock.Entity>> CREATIVE_BATTERY_ENTITY = entity("creative_battery", BatteryBankBlock.Entity::new, CREATIVE_BATTERY);
    public static final Supplier<BlockEntityType<MeterBlock.Entity>> METER_ENTITY = ENTITIES.register("meter",
            () -> BlockEntityType.Builder.of(MeterBlock.Entity::new, VOLTMETER.get(), AMMETER.get()).build(null));
    public static final Supplier<BlockEntityType<DashboardGaugeBlock.Entity>> DASHBOARD_GAUGE_ENTITY = entity("dashboard_gauge", DashboardGaugeBlock.Entity::new, DASHBOARD_GAUGE);
    public static final Supplier<BlockEntityType<GaugePanelBlock.Entity>> GAUGE_PANEL_ENTITY = entity("gauge_panel", GaugePanelBlock.Entity::new, GAUGE_PANEL);
    public static final Supplier<BlockEntityType<PrinterBlock.Entity>> PRINTER_ENTITY = entity("printer", PrinterBlock.Entity::new, PRINTER);
    public static final Supplier<EntityType<PrintEntity>> PRINT_ENTITY = MOBILE.register("print",
            () -> EntityType.Builder.<PrintEntity>of(PrintEntity::new, MobCategory.MISC)
                    .sized(0.5f, 0.5f).clientTrackingRange(10).updateInterval(Integer.MAX_VALUE).build("print"));
    public static final Supplier<BlockEntityType<SpeakerBlock.Entity>> SPEAKER_ENTITY = entity("speaker", SpeakerBlock.Entity::new, SPEAKER);
    public static final Supplier<BlockEntityType<ElectricMixerBlock.Entity>> ELECTRIC_MIXER_ENTITY = entity("electric_mixer", ElectricMixerBlock.Entity::new, ELECTRIC_MIXER);
    public static final Supplier<BlockEntityType<ElectricSawBlock.Entity>> ELECTRIC_SAW_ENTITY = entity("electric_saw", ElectricSawBlock.Entity::new, ELECTRIC_SAW);
    public static final Supplier<BlockEntityType<ElectricDeployerBlock.Entity>> ELECTRIC_DEPLOYER_ENTITY = entity("electric_deployer", ElectricDeployerBlock.Entity::new, ELECTRIC_DEPLOYER);
    public static final Supplier<BlockEntityType<HydraulicPressBlock.Entity>> HYDRAULIC_PRESS_ENTITY = entity("hydraulic_press", HydraulicPressBlock.Entity::new, HYDRAULIC_PRESS);
    public static final Supplier<BlockEntityType<ElectricGrinderBlock.Entity>> ELECTRIC_GRINDER_ENTITY = entity("electric_grinder", ElectricGrinderBlock.Entity::new, ELECTRIC_GRINDER);
    public static final Supplier<BlockEntityType<ElectricHeaterBlock.Entity>> ELECTRIC_HEATER_ENTITY = entity("electric_heater", ElectricHeaterBlock.Entity::new, ELECTRIC_HEATER);
    public static final Supplier<BlockEntityType<ElectromagnetBlock.Entity>> COPPER_COIL_ENTITY = entity("copper_coil", ElectromagnetBlock.Entity::new, COPPER_COIL);
    public static final Supplier<BlockEntityType<ElectricMotorBlock.Entity>> MOTOR_ENTITY = entity("electric_motor", ElectricMotorBlock.Entity::new, MOTOR);
    public static final Supplier<BlockEntityType<ConnectorBlock.Entity>> CONNECTOR_ENTITY = entity("wire_connector", ConnectorBlock.Entity::new, CONNECTOR);
    public static final Supplier<BlockEntityType<PowerSocketBlock.Entity>> SOCKET_ENTITY = entity("power_socket", PowerSocketBlock.Entity::new, SOCKET);
    public static final Supplier<BlockEntityType<ContactorBlock.Entity>> CONTACTOR_ENTITY = entity("contactor", ContactorBlock.Entity::new, CONTACTOR);
    public static final Supplier<BlockEntityType<FuseBoxBlock.Entity>> FUSE_BOX_ENTITY = entity("fuse_box", FuseBoxBlock.Entity::new, FUSE_BOX);
    public static final Supplier<BlockEntityType<SwitchBlock.Entity>> SWITCH_ENTITY = entity("power_switch",
            (pos, state) -> new SwitchBlock.Entity(Reg.SWITCH_ENTITY.get(), pos, state), SWITCH);
    public static final Supplier<BlockEntityType<ResistorBlock.Entity>> RESISTOR_ENTITY = entity("resistor", ResistorBlock.Entity::new, RESISTOR);
    public static final Supplier<BlockEntityType<RheostatBlock.Entity>> RHEOSTAT_ENTITY = entity("rheostat", RheostatBlock.Entity::new, RHEOSTAT);
    public static final Supplier<BlockEntityType<DiodeBlock.Entity>> DIODE_ENTITY = ENTITIES.register("diode",
            () -> BlockEntityType.Builder.of(DiodeBlock.Entity::new, DIODE.get(), ZENER_DIODE.get()).build(null));
    public static final Supplier<BlockEntityType<CapacitorBlock.Entity>> CAPACITOR_ENTITY = entity("capacitor", CapacitorBlock.Entity::new, CAPACITOR);
    public static final Supplier<BlockEntityType<TransformerBlock.Entity>> TRANSFORMER_ENTITY = entity("transformer", TransformerBlock.Entity::new, TRANSFORMER);
    public static final Supplier<BlockEntityType<InsulatorBlock.Entity>> INSULATOR_ENTITY = entity("high_voltage_insulator", InsulatorBlock.Entity::new, INSULATOR);
    public static final Supplier<BlockEntityType<ElectricBulbBlock.Entity>> BULB_ENTITY = entity("electric_bulb", ElectricBulbBlock.Entity::new, ELECTRIC_BULB, ROUND_BULB, TWISTER_BULB);

    public static final DeferredItem<BlockItem> TABLE_ITEM = ITEMS.registerSimpleBlockItem(TABLE);
    public static final DeferredItem<BlockItem> CREATIVE_TABLE_ITEM = ITEMS.registerSimpleBlockItem(CREATIVE_TABLE, new Item.Properties().rarity(Rarity.EPIC));
    public static final DeferredItem<BlockItem> RACK_ITEM = ITEMS.registerSimpleBlockItem(RACK);
    public static final DeferredItem<BlockItem> CABLE_ITEM = ITEMS.registerSimpleBlockItem(CABLE);
    public static final DeferredItem<BlockItem> SCREEN_ITEM = ITEMS.registerSimpleBlockItem(SCREEN);
    public static final DeferredItem<BlockItem> TONE_SCREEN_ITEM = ITEMS.registerSimpleBlockItem(TONE_SCREEN);
    public static final DeferredItem<BlockItem> KEYBOARD_ITEM = ITEMS.registerSimpleBlockItem(KEYBOARD);
    public static final DeferredItem<BlockItem> MODULE_ITEM = ITEMS.registerSimpleBlockItem(MODULE);
    public static final DeferredItem<BlockItem> DYNAMO_ITEM = ITEMS.registerSimpleBlockItem(DYNAMO);
    public static final DeferredItem<BlockItem> ALTERNATOR_ITEM = ITEMS.registerSimpleBlockItem(ALTERNATOR);
    public static final DeferredItem<BlockItem> COPPER_COIL_ITEM = ITEMS.registerSimpleBlockItem(COPPER_COIL);
    public static final DeferredItem<BlockItem> INDUSTRIAL_GENERATOR_ITEM = ITEMS.registerSimpleBlockItem(INDUSTRIAL_GENERATOR);
    public static final DeferredItem<RotorPartBlock.Placer> UTILITY_GENERATOR_ITEM = ITEMS.registerItem("utility_generator",
            p -> new RotorPartBlock.Placer(UTILITY_GENERATOR.get(), p));
    public static final DeferredItem<BlockItem> HOUSING_ITEM = ITEMS.registerSimpleBlockItem(HOUSING);
    public static final DeferredItem<BlockItem> RECTIFIER_ITEM = ITEMS.registerSimpleBlockItem(RECTIFIER);
    public static final DeferredItem<BlockItem> BATTERY_ITEM = ITEMS.registerSimpleBlockItem(BATTERY_BANK);
    public static final DeferredItem<BlockItem> INDUSTRIAL_BATTERY_ITEM = ITEMS.registerSimpleBlockItem(INDUSTRIAL_BATTERY);
    public static final DeferredItem<BlockItem> CREATIVE_BATTERY_ITEM = ITEMS.registerSimpleBlockItem(CREATIVE_BATTERY, new Item.Properties().rarity(Rarity.EPIC));

    static {
        BUILDING.forEach(ITEMS::registerSimpleBlockItem);
        DOORS.forEach(d -> ITEMS.registerItem(d.getId().getPath(), p -> new DoubleHighBlockItem(d.get(), p)));
    }

    public static final DeferredItem<BlockItem> VOLTMETER_ITEM = ITEMS.registerSimpleBlockItem(VOLTMETER);
    public static final DeferredItem<BlockItem> AMMETER_ITEM = ITEMS.registerSimpleBlockItem(AMMETER);
    public static final DeferredItem<BlockItem> DASHBOARD_GAUGE_ITEM = ITEMS.registerSimpleBlockItem(DASHBOARD_GAUGE);
    public static final DeferredItem<BlockItem> GAUGE_PANEL_ITEM = ITEMS.registerSimpleBlockItem(GAUGE_PANEL);
    public static final DeferredItem<BlockItem> PRINTER_ITEM = ITEMS.registerSimpleBlockItem(PRINTER);
    public static final DeferredItem<PrintItem> PRINT = ITEMS.registerItem("print", PrintItem::new, new Item.Properties().stacksTo(16));
    public static final DeferredItem<BlockItem> SPEAKER_ITEM = ITEMS.registerSimpleBlockItem(SPEAKER);
    public static final DeferredItem<RemoteItem> REMOTE = ITEMS.registerItem("remote", p -> new RemoteItem(p.stacksTo(1)));
    public static final DeferredItem<BlockItem> ELECTRIC_MIXER_ITEM = operator(ELECTRIC_MIXER);
    public static final DeferredItem<BlockItem> ELECTRIC_SAW_ITEM = ITEMS.registerSimpleBlockItem(ELECTRIC_SAW);
    public static final DeferredItem<BlockItem> ELECTRIC_DEPLOYER_ITEM = operator(ELECTRIC_DEPLOYER);
    public static final DeferredItem<BlockItem> HYDRAULIC_PRESS_ITEM = operator(HYDRAULIC_PRESS);
    public static final DeferredItem<BlockItem> ELECTRIC_GRINDER_ITEM = ITEMS.registerSimpleBlockItem(ELECTRIC_GRINDER);
    public static final DeferredItem<BlockItem> ELECTRIC_HEATER_ITEM = ITEMS.registerSimpleBlockItem(ELECTRIC_HEATER);
    public static final DeferredItem<BlockItem> MOTOR_ITEM = ITEMS.registerSimpleBlockItem(MOTOR);
    public static final DeferredItem<BlockItem> CONNECTOR_ITEM = ITEMS.registerSimpleBlockItem(CONNECTOR);
    public static final DeferredItem<BlockItem> SOCKET_ITEM = ITEMS.registerSimpleBlockItem(SOCKET);
    public static final DeferredItem<BlockItem> CONTACTOR_ITEM = ITEMS.registerSimpleBlockItem(CONTACTOR);
    public static final DeferredItem<BlockItem> FUSE_BOX_ITEM = ITEMS.registerSimpleBlockItem(FUSE_BOX);
    public static final DeferredItem<WireItem> COPPER_WIRE = ITEMS.registerItem("copper_wire", p -> new WireItem(p, WireKind.COPPER));
    public static final DeferredItem<WireItem> POWER_CORD = ITEMS.registerItem("power_cord", p -> new WireItem(p, WireKind.CORD));
    public static final DeferredItem<WireItem> HIGH_VOLTAGE_LINE = ITEMS.registerItem("high_voltage_line", p -> new WireItem(p, WireKind.HIGH_VOLTAGE));
    public static final DeferredItem<BlockItem> INSULATOR_ITEM = ITEMS.registerSimpleBlockItem(INSULATOR);
    public static final DeferredItem<BlockItem> TRANSFORMER_ITEM = ITEMS.registerSimpleBlockItem(TRANSFORMER);
    public static final DeferredItem<BlockItem> SWITCH_ITEM = ITEMS.registerSimpleBlockItem(SWITCH);
    public static final DeferredItem<BlockItem> RESISTOR_ITEM = ITEMS.registerSimpleBlockItem(RESISTOR);
    public static final DeferredItem<BlockItem> RHEOSTAT_ITEM = ITEMS.registerSimpleBlockItem(RHEOSTAT);
    public static final DeferredItem<BlockItem> DIODE_ITEM = ITEMS.registerSimpleBlockItem(DIODE);
    public static final DeferredItem<BlockItem> ZENER_DIODE_ITEM = ITEMS.registerSimpleBlockItem(ZENER_DIODE);
    public static final DeferredItem<BlockItem> CAPACITOR_ITEM = ITEMS.registerSimpleBlockItem(CAPACITOR);
    public static final DeferredItem<MultimeterItem> MULTIMETER = ITEMS.registerItem("multimeter", p -> new MultimeterItem(p.stacksTo(1)));
    public static final DeferredItem<BlockItem> ROUND_BULB_ITEM = ITEMS.registerSimpleBlockItem(ROUND_BULB);
    public static final DeferredItem<BlockItem> BULB_ITEM = ITEMS.registerSimpleBlockItem(ELECTRIC_BULB);
    public static final DeferredItem<BlockItem> TWISTER_BULB_ITEM = ITEMS.registerSimpleBlockItem(TWISTER_BULB);

    public static final DeferredItem<Item> TRANSFER_PAPER = simple("transfer_paper");
    public static final DeferredItem<CircuitItem> PCB_DESIGN = ITEMS.registerItem("pcb_design", CircuitItem::new);
    public static final DeferredItem<Item> COPPER_CLAD_PLATE = simple("copper_clad_plate");
    public static final DeferredItem<CircuitItem> PATTERNED_PLATE = ITEMS.registerItem("patterned_plate", CircuitItem::new);

    public static final DeferredItem<Item> OLD_ACID = simple("acid_solution");
    public static final DeferredItem<Item> OLD_SPENT_ACID = simple("spent_acid");
    public static final DeferredItem<CircuitItem> BLANK_PCB = ITEMS.registerItem("blank_pcb", CircuitItem::new);
    public static final DeferredItem<Item> DRILL_BIT = simple("drill_bit");
    public static final DeferredItem<RefillableItem> HAND_DRILL = ITEMS.registerItem("hand_drill",
            p -> new RefillableItem(p.durability(64), DRILL_BIT, 32));

    public static final DeferredItem<CircuitBlockItem> DRILLED_PCB = ITEMS.registerItem("drilled_pcb",
            p -> new CircuitBlockItem(BOARD.get(), p));
    public static final DeferredItem<Item> PARTS_BASIC = simple("parts_basic");
    public static final DeferredItem<Item> PARTS_LOGIC = simple("parts_logic");
    public static final DeferredItem<Item> PARTS_ADVANCED = simple("parts_advanced");
    public static final DeferredItem<Item> SOLDER = simple("solder");
    public static final DeferredItem<RefillableItem> SOLDERING_IRON = ITEMS.registerItem("soldering_iron",
            p -> new RefillableItem(p.durability(64), SOLDER, 16));

    public static final DeferredItem<Item> IRON_TOOL = ITEMS.registerItem("iron_tool", p -> new Item(p.durability(128)));
    public static final DeferredItem<CableScissorsItem> CABLE_SCISSORS = ITEMS.registerItem("cable_scissors",
            p -> new CableScissorsItem(p.durability(512)));
    public static final DeferredItem<Item> ROSIN_FLUX = simple("rosin_flux");
    public static final DeferredItem<Item> SALT_CRYSTAL = simple("salt_crystal");
    public static final DeferredItem<Item> NEUTRALIZER = simple("neutralizer");

    public static final DeferredItem<Item> SILICA_POWDER = simple("silica_powder"), SILICON = simple("silicon"), SILICON_WAFER = simple("silicon_wafer"),
            MICROCHIP = simple("microchip"), BAKELITE = simple("bakelite"), STEEL_INGOT = simple("steel_ingot"), STEEL_PLATE = simple("steel_plate"),
            ENAMELED_WIRE = simple("enameled_wire"), LAMINATED_CORE = simple("laminated_core"), WINDING = simple("winding"), CARBON_BRUSH = simple("carbon_brush"),
            PHOSPHOR_POWDER = simple("phosphor_powder"), PICTURE_TUBE = simple("picture_tube");

    public static final DeferredItem<SequencedAssemblyItem> INCOMPLETE_MICROCHIP = ITEMS.registerItem("incomplete_microchip", SequencedAssemblyItem::new),
            INCOMPLETE_PICTURE_TUBE = ITEMS.registerItem("incomplete_picture_tube", SequencedAssemblyItem::new);
    public static final List<DeferredItem<Item>> MATERIALS = List.of(SILICA_POWDER, SILICON, SILICON_WAFER, MICROCHIP, BAKELITE, STEEL_INGOT, STEEL_PLATE,
            ENAMELED_WIRE, LAMINATED_CORE, WINDING, CARBON_BRUSH, PHOSPHOR_POWDER, PICTURE_TUBE);
    public static final DeferredItem<GuideBookItem> GUIDE_BOOK = ITEMS.registerItem("guide_book",
            p -> new GuideBookItem(p.stacksTo(1)));

    public static final Supplier<CreativeModeTab> TAB = TABS.register("main", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.create_circuit"))
            .icon(() -> example("blinker"))
            .displayItems((params, out) -> {
                for (DeferredItem<?> i : List.<DeferredItem<?>>of(GUIDE_BOOK, TABLE_ITEM, CREATIVE_TABLE_ITEM, RACK_ITEM, CABLE_ITEM, SCREEN_ITEM, TONE_SCREEN_ITEM,
                        KEYBOARD_ITEM, MODULE_ITEM, DASHBOARD_GAUGE_ITEM, GAUGE_PANEL_ITEM, SPEAKER_ITEM, PRINTER_ITEM, REMOTE, DYNAMO_ITEM, ALTERNATOR_ITEM, INDUSTRIAL_GENERATOR_ITEM, UTILITY_GENERATOR_ITEM, HOUSING_ITEM, RECTIFIER_ITEM,
                        TRANSFORMER_ITEM, MOTOR_ITEM, COPPER_COIL_ITEM, COPPER_WIRE, POWER_CORD, HIGH_VOLTAGE_LINE, INSULATOR_ITEM, CABLE_SCISSORS, MULTIMETER,
                        CONNECTOR_ITEM, SOCKET_ITEM, SWITCH_ITEM, CONTACTOR_ITEM, FUSE_BOX_ITEM, RESISTOR_ITEM, RHEOSTAT_ITEM, DIODE_ITEM, ZENER_DIODE_ITEM, CAPACITOR_ITEM, VOLTMETER_ITEM, AMMETER_ITEM,
                        BATTERY_ITEM, INDUSTRIAL_BATTERY_ITEM, CREATIVE_BATTERY_ITEM, ROUND_BULB_ITEM, BULB_ITEM, TWISTER_BULB_ITEM, ELECTRIC_MIXER_ITEM, ELECTRIC_SAW_ITEM, ELECTRIC_DEPLOYER_ITEM, HYDRAULIC_PRESS_ITEM, ELECTRIC_GRINDER_ITEM, ELECTRIC_HEATER_ITEM,
                        TRANSFER_PAPER, COPPER_CLAD_PLATE, ETCHING_ACID.bucket, SPENT_ACID.bucket,
                        DRILL_BIT, HAND_DRILL, PARTS_BASIC, PARTS_LOGIC, PARTS_ADVANCED, SOLDER, SOLDERING_IRON, IRON_TOOL,
                        ROSIN_FLUX, MOLTEN_ROSIN.bucket, SALT_CRYSTAL, NEUTRALIZER)) {
                    out.accept(i.get());
                }
                MATERIALS.forEach(out::accept);
                BUILDING.forEach(out::accept);
                DOORS.forEach(out::accept);
                for (String id : Examples.ids()) {
                    out.accept(example(id));
                }
            }).build());

    private Reg() {
    }

    public static ItemStack example(String id) {
        return finished(CircuitRef.of(Examples.PREFIX + id, Examples.get(id), Examples.SOURCE));
    }

    public static ItemStack finished(CircuitRef ref) {
        ItemStack stack = new ItemStack(DRILLED_PCB.get());
        stack.set(CIRCUIT.get(), ref);
        stack.set(FITTED.get(), true);
        stack.set(SOLDERED.get(), true);
        return stack;
    }

    private static BlockBehaviour.Properties machine(MapColor color) {
        return BlockBehaviour.Properties.of().mapColor(color).strength(2.5f, 6).sound(SoundType.NETHERITE_BLOCK).noOcclusion();
    }

    private static BlockBehaviour.Properties wood() {
        return BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(2, 6).sound(SoundType.WOOD);
    }

    private static List<DeferredBlock<? extends Block>> timber(String tree, Block like) {
        Supplier<BlockBehaviour.Properties> p = () -> wood().mapColor(like.defaultMapColor()).sound(like.defaultBlockState().getSoundType());
        String id = tree + "_workshop_";
        DeferredBlock<Block> planks = BLOCKS.register(id + "planks", () -> new Block(p.get()));
        return List.of(planks, BLOCKS.register(id + "stairs", () -> new StairBlock(planks.get().defaultBlockState(), p.get())),
                BLOCKS.register(id + "slab", () -> new SlabBlock(p.get())), BLOCKS.register(id + "parquet", () -> new Block(p.get())),
                BLOCKS.register(id + "panel", () -> new Block(p.get())), BLOCKS.register(id + "beam", () -> new RotatedPillarBlock(p.get())));
    }

    private static DeferredBlock<ElectricBulbBlock> bulb(String id, ElectricBulbBlock.Kind kind) {
        return block(id, p -> new ElectricBulbBlock(p, kind), BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_YELLOW).strength(0.8f).sound(SoundType.GLASS).noOcclusion());
    }

    private static BlockBehaviour.Properties masonry(MapColor color) {
        return BlockBehaviour.Properties.of().mapColor(color).strength(1.5f, 6).sound(SoundType.STONE).requiresCorrectToolForDrops();
    }

    private static BlockBehaviour.Properties plating(MapColor color) {
        return BlockBehaviour.Properties.of().mapColor(color).strength(3, 6).sound(SoundType.NETHERITE_BLOCK).requiresCorrectToolForDrops();
    }

    private static <B extends Block> DeferredBlock<B> block(String id, Function<BlockBehaviour.Properties, B> make,
                                                            BlockBehaviour.Properties properties) {
        return BLOCKS.registerBlock(id, make, properties);
    }

    @SafeVarargs
    private static <E extends BlockEntity> Supplier<BlockEntityType<E>> entity(
            String id, BlockEntityType.BlockEntitySupplier<E> make, Supplier<? extends Block>... blocks) {
        return ENTITIES.register(id, () -> BlockEntityType.Builder.of(make, Stream.of(blocks).map(Supplier::get).toArray(Block[]::new)).build(null));
    }

    private static Supplier<DataComponentType<Boolean>> flag(String id) {
        return COMPONENTS.register(id, () -> DataComponentType.<Boolean>builder().persistent(Codec.BOOL)
                .networkSynchronized(ByteBufCodecs.BOOL).build());
    }

    private static DeferredItem<Item> simple(String id) {
        return ITEMS.registerSimpleItem(id);
    }

    private static DeferredHolder<SoundEvent, SoundEvent> sound(String id) {
        return SOUNDS.register("machine." + id, SoundEvent::createVariableRangeEvent);
    }

    private static DeferredItem<BlockItem> operator(DeferredBlock<?> block) {
        return ITEMS.registerItem(block.getId().getPath(), p -> new AssemblyOperatorBlockItem(block.get(), p));
    }

    static void register(IEventBus bus) {

        ResourceLocation cable = ResourceLocation.fromNamespaceAndPath(CreateCircuit.MOD_ID, "power_cable");
        BLOCKS.addAlias(cable, CONNECTOR.getId());
        ENTITIES.addAlias(cable, CONNECTOR.getId());
        ITEMS.addAlias(cable, COPPER_WIRE.getId());

        ITEMS.addAlias(ResourceLocation.fromNamespaceAndPath(CreateCircuit.MOD_ID, "starter_card"), DRILLED_PCB.getId());
        for (DeferredRegister<?> r : List.<DeferredRegister<?>>of(COMPONENTS, FLUID_TYPES, FLUIDS, BLOCKS, ENTITIES, MOBILE, ITEMS, SOUNDS, TABS)) {
            r.register(bus);
        }
        bus.addListener((BlockEntityTypeAddBlocksEvent e) -> DOORS.forEach(d -> e.modify(AllBlockEntityTypes.SLIDING_DOOR.get(), d.get())));
    }
}
