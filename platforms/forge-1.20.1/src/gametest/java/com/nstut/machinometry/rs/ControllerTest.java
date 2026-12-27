package com.nstut.machinometry.rs;

import com.nstut.machinometry.api.ProbeBlockEntity;
import com.refinedmods.refinedstorage.blockentity.ControllerBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(Dial.MOD)
@PrefixGameTestTemplate(false)
public final class ControllerTest {
    @GameTest(template = "bench", timeoutTicks = 100)
    public static void reserveAndDisconnect(GameTestHelper helper) {
        BlockPos gauge = new BlockPos(1, 1, 1);
        BlockPos machine = gauge.south();
        helper.setBlock(machine, BuiltInRegistries.BLOCK.get(new ResourceLocation("refinedstorage:controller")));
        helper.setBlock(gauge, BuiltInRegistries.BLOCK.get(new ResourceLocation(Dial.MOD, "energy_reserve")));
        var probe = (ProbeBlockEntity) helper.getBlockEntity(gauge);
        var controller = (ControllerBlockEntity) helper.getBlockEntity(machine);
        helper.runAfterDelay(5, () -> {
            var storage = controller.getNetwork().getEnergyStorage();
            helper.assertTrue(storage.receiveEnergy(5000, false) > 0, "Controller rejected power");
        });
        helper.runAfterDelay(25, () -> {
            var storage = controller.getNetwork().getEnergyStorage();
            helper.assertTrue(probe.reading().available() && probe.reading().value().signum() > 0, "Missing reserve");
            helper.assertTrue(probe.reading().capacity().intValueExact() == storage.getMaxEnergyStored(), "Capacity");
            helper.setBlock(machine, Blocks.AIR);
        });
        helper.runAfterDelay(42, () -> {
            helper.assertTrue(!probe.reading().available(), "Stale reading after controller removal");
            helper.succeed();
        });
    }
}
