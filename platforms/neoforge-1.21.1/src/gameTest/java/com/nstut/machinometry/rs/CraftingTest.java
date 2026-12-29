package com.nstut.machinometry.rs;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(Dial.MOD)
@PrefixGameTestTemplate(false)
public final class CraftingTest {
    @GameTest(template = "empty", timeoutTicks = 900)
    public static void committedTransfers(GameTestHelper helper) {
        NetworkFixture.committedTransfers(helper);
    }

    @GameTest(template = "empty", timeoutTicks = 250)
    public static void splitAndRejoin(GameTestHelper helper) {
        NetworkFixture.splitAndRejoin(helper);
    }

    @GameTest(template = "empty", timeoutTicks = 600)
    public static void craftAndObserve(GameTestHelper helper) {
        NetworkFixture.craftAndObserve(helper);
    }
}
