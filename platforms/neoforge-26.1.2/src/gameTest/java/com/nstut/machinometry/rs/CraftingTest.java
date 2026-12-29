package com.nstut.machinometry.rs;

import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.FunctionGameTestInstance;
import net.minecraft.gametest.framework.TestData;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.registries.RegisterEvent;

@EventBusSubscriber(modid = Dial.MOD)
public final class CraftingTest {
    private static final Identifier FLOW = Identifier.fromNamespaceAndPath(Dial.MOD, "committed_transfers");
    private static final Identifier SPLIT = Identifier.fromNamespaceAndPath(Dial.MOD, "split_and_rejoin");
    private static final Identifier CRAFTING = Identifier.fromNamespaceAndPath(Dial.MOD, "craft_and_observe");

    @SubscribeEvent
    public static void functions(RegisterEvent event) {
        event.register(Registries.TEST_FUNCTION, FLOW, () -> NetworkFixture::committedTransfers);
        event.register(Registries.TEST_FUNCTION, SPLIT, () -> NetworkFixture::splitAndRejoin);
        event.register(Registries.TEST_FUNCTION, CRAFTING, () -> NetworkFixture::craftAndObserve);
    }

    @SubscribeEvent
    public static void tests(RegisterGameTestsEvent event) {
        var environment = event.registerEnvironment(Identifier.fromNamespaceAndPath(Dial.MOD, "workshop"));
        var empty = Identifier.fromNamespaceAndPath(Dial.MOD, "empty");
        event.registerTest(FLOW, new FunctionGameTestInstance(ResourceKey.create(Registries.TEST_FUNCTION, FLOW),
                new TestData<>(environment, empty, 900, 0, true)));
        event.registerTest(SPLIT, new FunctionGameTestInstance(ResourceKey.create(Registries.TEST_FUNCTION, SPLIT),
                new TestData<>(environment, empty, 250, 0, true)));
        event.registerTest(CRAFTING, new FunctionGameTestInstance(ResourceKey.create(Registries.TEST_FUNCTION, CRAFTING),
                new TestData<>(environment, empty, 600, 0, true)));
    }
}
