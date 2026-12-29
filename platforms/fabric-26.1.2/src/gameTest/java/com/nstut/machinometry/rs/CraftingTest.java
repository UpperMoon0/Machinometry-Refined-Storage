package com.nstut.machinometry.rs;

import net.minecraft.gametest.framework.GameTestHelper;
import net.fabricmc.fabric.api.gametest.v1.GameTest;

public final class CraftingTest {
    @GameTest(maxTicks = 900)
    public void committedTransfers(GameTestHelper helper) {
        NetworkFixture.committedTransfers(helper);
    }

    @GameTest(maxTicks = 250)
    public void splitAndRejoin(GameTestHelper helper) {
        NetworkFixture.splitAndRejoin(helper);
    }

    @GameTest(maxTicks = 600)
    public void craftAndObserve(GameTestHelper helper) {
        NetworkFixture.craftAndObserve(helper);
    }
}
