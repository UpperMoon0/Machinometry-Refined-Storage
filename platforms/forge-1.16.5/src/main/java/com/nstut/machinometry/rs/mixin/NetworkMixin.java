package com.nstut.machinometry.rs.mixin;

import com.nstut.machinometry.rs.FlowSource;
import com.nstut.machinometry.rs.NetworkFlow;
import com.refinedmods.refinedstorage.api.storage.IStorage;
import com.refinedmods.refinedstorage.api.util.Action;
import com.refinedmods.refinedstorage.apiimpl.network.Network;
import java.util.function.Predicate;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fluids.FluidStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = Network.class, remap = false)
abstract class NetworkMixin implements FlowSource {
    @Unique private NetworkFlow machinometry$ledger;

    @Override public void machinometry$discardFlow() {
        machinometry$ledger = null;
    }

    @Override public NetworkFlow machinometry$flow() {
        if (machinometry$ledger == null) machinometry$ledger = new NetworkFlow();
        return machinometry$ledger;
    }

    // RS 1.9.18 changes the size parameter for each remaining storage. At RETURN
    // the original offer is gone. Preserve each real invocation and its exact remainder.
    @Redirect(method = {"insertItem", "insertFluid"}, require = 2, allow = 2,
            at = @At(value = "INVOKE", target = "Lcom/refinedmods/refinedstorage/api/storage/IStorage;"
                    + "insert(Ljava/lang/Object;ILcom/refinedmods/refinedstorage/api/util/Action;)Ljava/lang/Object;"))
    private Object machinometry$insert(IStorage<Object> storage, Object stack, int offered, Action action) {
        Object remainder = storage.insert(stack, offered, action);
        if (machinometry$ledger != null && action == Action.PERFORM) {
            if (remainder instanceof ItemStack)
                machinometry$ledger.committed(NetworkFlow.Lane.ITEM_IN, (long) offered - ((ItemStack) remainder).getCount());
            if (remainder instanceof FluidStack)
                machinometry$ledger.committed(NetworkFlow.Lane.FLUID_IN, (long) offered - ((FluidStack) remainder).getAmount());
        }
        return remainder;
    }

    @Inject(method = "extractItem", at = @At("RETURN"))
    private void machinometry$itemOut(ItemStack stack, int amount, int flags, Action action, Predicate<?> filter,
                                       CallbackInfoReturnable<ItemStack> result) {
        if (machinometry$ledger != null && action == Action.PERFORM)
            machinometry$ledger.committed(NetworkFlow.Lane.ITEM_OUT, result.getReturnValue().getCount());
    }

    @Inject(method = "extractFluid", at = @At("RETURN"))
    private void machinometry$fluidOut(FluidStack stack, int amount, int flags, Action action, Predicate<?> filter,
                                        CallbackInfoReturnable<FluidStack> result) {
        if (machinometry$ledger != null && action == Action.PERFORM)
            machinometry$ledger.committed(NetworkFlow.Lane.FLUID_OUT, result.getReturnValue().getAmount());
    }
}
