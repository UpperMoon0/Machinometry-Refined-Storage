package com.nstut.machinometry.rs.mixin;

import com.nstut.machinometry.rs.FlowSource;
import com.nstut.machinometry.rs.NetworkFlow;
import com.refinedmods.refinedstorage.api.core.Action;
import com.refinedmods.refinedstorage.api.resource.ResourceKey;
import com.refinedmods.refinedstorage.api.storage.Actor;
import com.refinedmods.refinedstorage.api.storage.root.RootStorageImpl;
import com.refinedmods.refinedstorage.common.support.resource.FluidResource;
import com.refinedmods.refinedstorage.common.support.resource.ItemResource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** RS 2.0.13 and 3.5.0 report the accepted quantity, including network listener interception. */
@Mixin(value = RootStorageImpl.class, remap = false)
abstract class NetworkMixin implements FlowSource {
    @Unique private NetworkFlow machinometry$ledger;

    @Override public void machinometry$discardFlow() {
        machinometry$ledger = null;
    }

    @Override public NetworkFlow machinometry$flow() {
        if (machinometry$ledger == null) machinometry$ledger = new NetworkFlow();
        return machinometry$ledger;
    }

    @Inject(method = "insert", at = @At("RETURN"))
    private void machinometry$insert(ResourceKey resource, long amount, Action action, Actor actor,
                                      CallbackInfoReturnable<Long> result) {
        if (machinometry$ledger == null || action != Action.EXECUTE) return;
        if (resource instanceof ItemResource) machinometry$ledger.committed(NetworkFlow.Lane.ITEM_IN, result.getReturnValueJ());
        if (resource instanceof FluidResource) machinometry$ledger.committed(NetworkFlow.Lane.FLUID_IN, result.getReturnValueJ());
    }

    @Inject(method = "extract", at = @At("RETURN"))
    private void machinometry$extract(ResourceKey resource, long amount, Action action, Actor actor,
                                       CallbackInfoReturnable<Long> result) {
        if (machinometry$ledger == null || action != Action.EXECUTE) return;
        if (resource instanceof ItemResource) machinometry$ledger.committed(NetworkFlow.Lane.ITEM_OUT, result.getReturnValueJ());
        if (resource instanceof FluidResource) machinometry$ledger.committed(NetworkFlow.Lane.FLUID_OUT, result.getReturnValueJ());
    }
}
