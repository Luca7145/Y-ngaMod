package com.lucarita.yonga.mixin;

import com.lucarita.yonga.modulos.fe.FlechaCelestialItem;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** La FLECHA CELESTIAL tampoco se gasta al cargar la ballesta: se carga una copia y la tuya se queda donde estaba. */
@Mixin(CrossbowItem.class)
public abstract class CrossbowItemMixin {

    @Shadow
    private static void addChargedProjectile(ItemStack ballesta, ItemStack proyectil) {
        throw new AssertionError();
    }

    @Inject(method = "loadProjectile", at = @At("HEAD"), cancellable = true)
    private static void yonga$flechaEterna(LivingEntity tirador, ItemStack ballesta, ItemStack municion, boolean extra,
                                           boolean creativo, CallbackInfoReturnable<Boolean> cir) {
        if (municion.getItem() instanceof FlechaCelestialItem) {
            addChargedProjectile(ballesta, municion.copyWithCount(1));
            cir.setReturnValue(true);
        }
    }
}
