package com.nstut.machinometry.rs;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;

public final class CraftingTest {
    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, timeoutTicks = 900)
    public void committedTransfers(GameTestHelper helper) {
        NetworkFixture.committedTransfers(helper);
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, timeoutTicks = 250)
    public void splitAndRejoin(GameTestHelper helper) {
        NetworkFixture.splitAndRejoin(helper);
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, timeoutTicks = 600)
    public void craftAndObserve(GameTestHelper helper) {
        NetworkFixture.craftAndObserve(helper);
    }
}
