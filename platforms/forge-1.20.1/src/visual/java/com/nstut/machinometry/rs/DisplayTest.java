package com.nstut.machinometry.rs;

import com.nstut.machinometry.api.ProbeBlockEntity;
import com.refinedmods.refinedstorage.blockentity.ControllerBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Opt-in integrated client fixture, excluded from normal builds. */
@Mod.EventBusSubscriber(modid = Dial.MOD, value = Dist.CLIENT)
public final class DisplayTest {
    static boolean started, placed, captured;
    static int frames;
    static final BlockPos CENTER = new BlockPos(0, 70, 0);

    @SubscribeEvent
    public static void onTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        if (!started && mc.screen instanceof TitleScreen) {
            started = true;
            mc.createWorldOpenFlows().createFreshLevel("probe-" + System.currentTimeMillis(),
                    new LevelSettings("Gauge inspection", GameType.CREATIVE, false, Difficulty.PEACEFUL,
                            true, new GameRules(), WorldDataConfiguration.DEFAULT),
                    new WorldOptions(42L, false, false),
                    registries -> registries.registryOrThrow(Registries.WORLD_PRESET)
                            .getHolderOrThrow(WorldPresets.FLAT).value().createWorldDimensions());
            return;
        }
        var server = mc.getSingleplayerServer();
        if (!started || server == null || mc.player == null || mc.level == null || mc.screen != null) return;
        if (!placed) {
            placed = true;
            mc.options.hideGui = true;
            var id = mc.player.getUUID();
            server.execute(() -> {
                var level = server.overworld();
                level.setDayTime(6000);
                for (int x = -6; x <= 6; ++x) {
                    for (int z = -6; z <= 2; ++z) level.setBlockAndUpdate(CENTER.offset(x, -2, z), Blocks.SMOOTH_STONE.defaultBlockState());
                    for (int y = -1; y <= 3; ++y) level.setBlockAndUpdate(CENTER.offset(x, y, 2), Blocks.DEEPSLATE_TILES.defaultBlockState());
                }
                var player = server.getPlayerList().getPlayer(id);
                player.teleportTo(level, 0.5, 69, -2.35, 0, 6);
                for (int x = -2; x <= 2; x += 2) {
                    var face = CENTER.offset(x, 0, 0);
                    var machine = face.south();
                    level.setBlockAndUpdate(machine, BuiltInRegistries.BLOCK.get(new ResourceLocation("refinedstorage:controller")).defaultBlockState());
                    var controller = (ControllerBlockEntity) level.getBlockEntity(machine);
                    var storage = controller.getNetwork().getEnergyStorage();
                    storage.receiveEnergy((int) (storage.getMaxEnergyStored() * (0.55 + x * 0.2)), false);
                    level.setBlockAndUpdate(face, BuiltInRegistries.BLOCK.get(new ResourceLocation(Dial.MOD, "energy_reserve")).defaultBlockState());
                }
            });
        }
        if (captured || !(mc.level.getBlockEntity(CENTER) instanceof ProbeBlockEntity probe)
                || !probe.reading().available() || ++frames < 80) return;
        captured = true;
        Screenshot.grab(mc.gameDirectory, "reserve.png", mc.getMainRenderTarget(), message -> {
            System.out.println("RS_DIAL_CAPTURE " + message.getString());
            mc.execute(mc::stop);
        });
    }
}
