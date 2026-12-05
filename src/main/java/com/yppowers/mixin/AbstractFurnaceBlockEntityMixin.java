package com.yppowers.mixin;

import com.yppowers.item.ItemMarkerUtil;
import net.minecraft.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.item.FuelRegistry;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AbstractFurnaceBlockEntity.class)
public abstract class AbstractFurnaceBlockEntityMixin {
    @Inject(method = "getFuelTime", at = @At("HEAD"), cancellable = true)
    private void yppowers$infiniteEmberFuel(FuelRegistry fuelRegistry, ItemStack fuel, CallbackInfoReturnable<Integer> cir) {
        if (ItemMarkerUtil.hasFlag(fuel, "YPInfiniteFuel")) {
            AbstractFurnaceBlockEntity self = (AbstractFurnaceBlockEntity) (Object) this;
            if (self.getWorld() instanceof net.minecraft.server.world.ServerWorld sw
                    && com.yppowers.power.firegod.FireGodPower.isOrphanedFurnaceEmber(sw, fuel)) {
                fuel.setCount(0);
                self.markDirty();
                cir.setReturnValue(0);
                return;
            }
            cir.setReturnValue((int) Short.MAX_VALUE);
        }
    }

    @Redirect(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/item/ItemStack;decrement(I)V"))
    private static void yppowers$preserveInfiniteFuel(ItemStack stack, int amount) {
        if (!ItemMarkerUtil.hasFlag(stack, "YPInfiniteFuel")) {
            stack.decrement(amount);
        }
    }
}
