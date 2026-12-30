package com.cem.create_circuit.gametest;

import com.cem.create_circuit.Reg;
import com.cem.create_circuit.logic.Design;
import com.cem.create_circuit.logic.Draft;
import com.cem.create_circuit.logic.Part;
import com.cem.create_circuit.world.BusNetwork;
import com.cem.create_circuit.world.CircuitHostEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.storage.LevelResource;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.locks.LockSupport;

import static com.cem.create_circuit.gametest.WorldTests.board;
import static com.cem.create_circuit.gametest.WorldTests.check;
import static com.cem.create_circuit.gametest.WorldTests.eq;
import static com.cem.create_circuit.gametest.WorldTests.item;

/**
 * A real computer of CC: Tweaked that runs a Lua program beside a board and a rack. Put CC: Tweaked into run/mods, then
 * {@code sh tools/gametest.sh computer}. Not part of the other tests, as they run without that mod.
 */
@GameTestHolder("computer")
@PrefixGameTestTemplate(false)
public final class ComputerTests {
    private static final BlockPos COMPUTER = new BlockPos(4, 2, 4);

    private static final String PROGRAM = """
            local out = {}
            local function say(name, ...)
              local r = table.pack(...)
              for i = 1, r.n do r[i] = tostring(r[i]) end
              out[#out + 1] = name .. "=" .. table.concat(r, ",")
            end
            local function try(name, f, ...)
              local r = table.pack(pcall(f, ...))
              say(name, table.unpack(r, r[1] and 1 or 1, r.n))
            end
            local function find(slots)
              return peripheral.find("circuit_board", function(_, p) return p.getSlots() == slots end)
            end
            local board, rack = find(1), find(8)
            say("found", board ~= nil, rack ~= nil)
            say("design", board.getDesign(), rack.getDesign(1), rack.getDesign(2))
            say("status", board.getStatus(), rack.getStatus(1), rack.getStatus(2))
            say("energy", board.getEnergy() > 0, board.getEnergyCapacity() >= board.getEnergy())
            board.setInput(3, 77)
            sleep(0.5)
            say("input", board.readBus(5))
            board.writeBus(2, 200)
            sleep(0.5)
            say("bus", board.readBus(2), board.readBus(6))
            board.writeBus(2, 0)
            sleep(0.5)
            say("bus off", board.readBus(2), board.readBus(6))
            local id = {}
            for _, p in ipairs(board.getPanel()) do
              id[p.type] = p.id
              say("panel " .. p.type, p.label, p.value)
            end
            board.setPanel(id.switch, 1)
            board.setPanel(id.dial, 123)
            sleep(0.5)
            for _, p in ipairs(board.getPanel()) do say("then " .. p.type, p.value) end
            for _, p in ipairs(rack.getPanel(2)) do if p.type == "button" then rack.setPanel(p.id, 1, 2) end end
            sleep(3)
            say("text", (rack.getText(2)[1]:gsub("%s+$", "")))
            try("bad channel", board.writeBus, 16, 1)
            try("bad value", board.writeBus, 1, 256)
            try("bad slot", rack.getDesign, 9)
            try("empty slot", rack.getPanel, 1)
            try("lamp", board.setPanel, id.led, 1)
            try("no part", board.setPanel, 99, 1)
            local f = fs.open("first.txt", "w") f.write(table.concat(out, "\\n")) f.close()
            -- the card is changed in place now: channel 5 becomes 9
            for _ = 1, 100 do
              board.setInput(3, 55)
              if board.readBus(9) == 55 then break end
              sleep(0.1)
            end
            board.writeBus(4, 11)
            f = fs.open("second.txt", "w") f.write(board.readBus(9) .. " " .. board.readBus(5)) f.close()
            """;

    private ComputerTests() {
    }

    private static Design design(int channel) {
        Draft d = new Draft("Lab", 1, com.cem.create_circuit.logic.Examples.SOURCE);
        Part in = d.add("data_in", 3, 3).param(3), out = d.add("bus_out", 24, 3).param(channel);
        d.wire(in, "Y", out, "A");
        Part bus = d.add("bus_in", 3, 10).param(2), copy = d.add("bus_out", 24, 10).param(6);
        d.wire(bus, "Y", copy, "A");
        Part lever = d.add("switch", 3, 17).label("main"), led = d.add("led", 24, 17);
        d.wire(lever, "Y", led, "A");
        d.add("dial", 3, 24);
        return d.design;
    }

    private static String file(Path dir, String name) {
        try {
            return Files.exists(dir.resolve(name)) ? Files.readString(dir.resolve(name)) : "";
        } catch (IOException e) {
            return ""; // still being written
        }
    }

    @GameTest(template = "empty", timeoutTicks = 600)
    public static void aComputerUsesBoardAndRack(GameTestHelper t) throws IOException {
        check(t, ModList.get().isLoaded("computercraft"), "CC: Tweaked is not in run/mods");
        CircuitHostEntity board = board(t, COMPUTER.west(), Direction.NORTH, design(5));
        t.setBlock(COMPUTER.east(), Reg.RACK.get());
        CircuitHostEntity rack = t.getBlockEntity(COMPUTER.east());
        rack.setCard(1, Reg.example("hello"));
        for (CircuitHostEntity h : List.of(board, rack)) {
            h.energy().receiveEnergy(20_000, false);
        }
        Path dir = t.getLevel().getServer().getWorldPath(new LevelResource("computercraft/computer/7001"));
        Files.createDirectories(dir);
        Files.writeString(dir.resolve("startup.lua"), PROGRAM);
        t.setBlock(COMPUTER, BuiltInRegistries.BLOCK.get(ResourceLocation.parse("computercraft:computer_advanced")));
        BlockEntity computer = t.getBlockEntity(COMPUTER);
        CompoundTag tag = computer.saveWithoutMetadata(t.getLevel().registryAccess());
        tag.putInt("ComputerId", 7001);
        tag.putBoolean("On", true);
        computer.loadWithComponents(tag, t.getLevel().registryAccess());
        t.onEachTick(() -> {
            LockSupport.parkNanos(40_000_000); // the test server runs as fast as it can, but Lua has a thread and a clock of its own
            for (CircuitHostEntity h : List.of(board, rack)) {
                h.energy().receiveEnergy(20_000, false);
            }
        });
        t.startSequence().thenWaitUntil(() -> check(t, !file(dir, "first.txt").isEmpty(), "the program did not finish"))
                .thenExecute(() -> {
                    eq(t, String.join("\n", "found=true,true", "design=Lab,nil,Hello", "status=ok,empty,ok", "energy=true,true",
                            "input=77", "bus=200,200", "bus off=0,0", "panel switch=main,0", "panel led=,0", "panel dial=,0",
                            "then switch=1", "then led=1", "then dial=123", "text=HELLO, ENGINEER!",
                            "bad channel=false,channel must be 0-15", "bad value=false,value must be 0-255",
                            "bad slot=false,slot must be 1-8", "empty slot=false,No running board in this slot",
                            "lamp=false,This part cannot be operated", "no part=false,This part cannot be operated"),
                            file(dir, "first.txt"), "what the program saw");
                    board.setCard(0, item(t, design(9)));
                })
                .thenWaitUntil(() -> check(t, !file(dir, "second.txt").isEmpty(), "the program did not finish after the change"))
                .thenExecute(() -> eq(t, "55 0", file(dir, "second.txt"), "after the card was changed"))
                .thenExecuteAfter(5, () -> {
                    eq(t, 11, BusNetwork.at(t.getLevel(), board.getBlockPos()).read(t.getLevel(), 4), "held by the computer");
                    t.destroyBlock(COMPUTER);
                })
                .thenExecuteAfter(10, () -> eq(t, 0, BusNetwork.at(t.getLevel(), board.getBlockPos()).read(t.getLevel(), 4), "after the computer is gone"))
                .thenSucceed();
    }
}
