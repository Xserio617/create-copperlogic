package com.cem.create_circuit;

import com.cem.create_circuit.compat.Compat;
import com.simibubi.create.api.behaviour.interaction.MovingInteractionBehaviour;
import com.simibubi.create.api.behaviour.movement.MovementBehaviour;
import com.cem.create_circuit.world.MovingBoards;
import com.simibubi.create.content.contraptions.behaviour.DoorMovingInteraction;
import com.simibubi.create.content.decoration.slidingDoor.SlidingDoorMovementBehaviour;
import com.cem.create_circuit.item.HandWork;
import com.cem.create_circuit.item.CableScissorsItem;
import com.cem.create_circuit.item.WireCover;
import com.cem.create_circuit.logic.Cartridge;
import com.cem.create_circuit.net.Net;
import com.cem.create_circuit.world.Aim;
import com.cem.create_circuit.world.AlternatorBlock;
import com.cem.create_circuit.world.BatteryBankBlock;
import com.cem.create_circuit.world.BusNetwork;
import com.cem.create_circuit.world.DynamoBlock;
import com.cem.create_circuit.world.PowerGrids;
import com.cem.create_circuit.world.RingGeneratorBlock;
import com.mojang.logging.LogUtils;
import com.simibubi.create.api.contraption.BlockMovementChecks;
import com.simibubi.create.api.stress.BlockStressValues;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.datamaps.RegisterDataMapTypesEvent;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.event.AddReloadListenerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.level.ChunkEvent;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import org.slf4j.Logger;

@Mod(CreateCircuit.MOD_ID)
public final class CreateCircuit {

    public static final String MOD_ID = "create_circuit";
    public static final Logger LOGGER = LogUtils.getLogger();

    public CreateCircuit(IEventBus bus, ModContainer container) {
        Reg.register(bus);
        container.registerConfig(ModConfig.Type.SERVER, Config.SPEC);
        bus.addListener(Net::register);
        bus.addListener(CreateCircuit::capabilities);
        bus.addListener(CreateCircuit::setup);
        bus.addListener((RegisterDataMapTypesEvent e) -> e.register(AcidBlock.CORROSION));

        Cartridge.shelf(FMLPaths.CONFIGDIR.get().resolve(MOD_ID).resolve("cartridges"));
        NeoForge.EVENT_BUS.addListener((AddReloadListenerEvent e) -> e.addListener((ResourceManagerReloadListener) m -> Cartridge.reload()));
        NeoForge.EVENT_BUS.addListener(ModCommands::register);
        NeoForge.EVENT_BUS.addListener(HandWork::onItem);
        NeoForge.EVENT_BUS.addListener(HandWork::onBlock);
        NeoForge.EVENT_BUS.addListener(CableScissorsItem::onUse);
        NeoForge.EVENT_BUS.addListener(WireCover::onBlock);
        NeoForge.EVENT_BUS.addListener(WireCover::onAir);
        NeoForge.EVENT_BUS.addListener((LevelTickEvent.Post event) -> {
            if (event.getLevel() instanceof ServerLevel level) {
                PowerGrids.tick(level);
            }
        });
        NeoForge.EVENT_BUS.addListener(Aim::onWrench);
        NeoForge.EVENT_BUS.addListener(CreateCircuit::unload);
        NeoForge.EVENT_BUS.addListener((ChunkEvent.Load event) -> {
            if (event.getLevel() instanceof ServerLevel level) {
                BusNetwork.chunkLoaded(level, event.getChunk().getPos());
            }
        });
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent event) -> {
            if (event.getEntity() instanceof ServerPlayer player) {
                Net.left(player);
            }
        });
        Compat.init(bus);
    }

    private static void setup(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            BlockMovementChecks.registerAttachedCheck((state, level, pos, side) ->
                    BatteryBankBlock.oneBattery(level, pos, side) ? BlockMovementChecks.CheckResult.SUCCESS : BlockMovementChecks.CheckResult.PASS);
            MovementBehaviour.REGISTRY.register(Reg.BOARD.get(), new MovingBoards());
            MovementBehaviour.REGISTRY.register(Reg.RACK.get(), new MovingBoards());
            for (var door : Reg.DOORS) {
                MovementBehaviour.REGISTRY.register(door.get(), new SlidingDoorMovementBehaviour());
                MovingInteractionBehaviour.REGISTRY.register(door.get(), new DoorMovingInteraction());
            }
            BlockStressValues.IMPACTS.register(Reg.DYNAMO.get(), () -> DynamoBlock.IMPACT);
            BlockStressValues.IMPACTS.register(Reg.ALTERNATOR.get(), () -> AlternatorBlock.IMPACT);
            BlockStressValues.IMPACTS.register(Reg.INDUSTRIAL_GENERATOR.get(), () -> RingGeneratorBlock.INDUSTRIAL.winding().idle());
            BlockStressValues.IMPACTS.register(Reg.UTILITY_GENERATOR.get(), () -> RingGeneratorBlock.UTILITY.winding().idle());
        });
    }

    private static void unload(LevelEvent.Unload event) {
        if (event.getLevel() instanceof ServerLevel level) {
            BusNetwork.forget(level);
            PowerGrids.forget(level);
        }
    }

    private static void capabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.EnergyStorage.BLOCK, Reg.BOARD_ENTITY.get(), (be, side) -> be.energy());
        event.registerBlockEntity(Capabilities.EnergyStorage.BLOCK, Reg.RACK_ENTITY.get(), (be, side) -> be.energy());
        event.registerBlockEntity(Capabilities.EnergyStorage.BLOCK, Reg.DYNAMO_ENTITY.get(), (be, side) -> be.energy());
        event.registerBlockEntity(Capabilities.EnergyStorage.BLOCK, Reg.BATTERY_ENTITY.get(), (be, side) -> be.energy());
        event.registerBlockEntity(Capabilities.EnergyStorage.BLOCK, Reg.INDUSTRIAL_BATTERY_ENTITY.get(), (be, side) -> be.energy());
        event.registerBlockEntity(Capabilities.EnergyStorage.BLOCK, Reg.CREATIVE_BATTERY_ENTITY.get(), (be, side) -> be.energy());
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, Reg.ELECTRIC_SAW_ENTITY.get(), (be, side) -> side == Direction.DOWN ? null : be.inventory);
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, Reg.ELECTRIC_GRINDER_ENTITY.get(), (be, side) -> be.capability);
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, Reg.ELECTRIC_DEPLOYER_ENTITY.get(), (be, side) -> be.items());
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, Reg.PRINTER_ENTITY.get(), (be, side) -> be.items());
        event.registerBlockEntity(Capabilities.EnergyStorage.BLOCK, Reg.SOCKET_ENTITY.get(), (be, side) -> be.energy(side));
    }
}
