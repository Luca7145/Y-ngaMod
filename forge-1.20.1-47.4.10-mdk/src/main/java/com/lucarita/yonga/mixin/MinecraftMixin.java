package com.lucarita.yonga.mixin;

import com.lucarita.yonga.modulos.Modulo;
import com.lucarita.yonga.modulos.criaturas.ModuloCriaturas;
import com.lucarita.yonga.modulos.roles.cara.CaraCliente;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * MÁSCARA RASTREADORA: quien la lleva en la cara ve resaltados (con el contorno de la flecha espectral, también a
 * través de las paredes) a todos los seres vivos a 14 bloques o menos. Solo lo ve él: se decide en su cliente.
 */
@Mixin(Minecraft.class)
public abstract class MinecraftMixin {

    @Shadow
    public LocalPlayer player;

    @Inject(method = "shouldEntityAppearGlowing", at = @At("HEAD"), cancellable = true)
    private void yonga$mascaraRastreadora(Entity entidad, CallbackInfoReturnable<Boolean> cir) {
        if (player == null || entidad == player || !(entidad instanceof LivingEntity)) return;
        if (!Modulo.CRIATURAS.activo() || !Modulo.ROLES.activo()) return;
        if (!CaraCliente.obtener(player.getId()).is(ModuloCriaturas.MASCARA_RASTREADORA.get())) return;
        if (entidad.distanceToSqr(player) <= 14.0 * 14.0) cir.setReturnValue(true);
    }
}
