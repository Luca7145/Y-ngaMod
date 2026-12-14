package com.lucarita.yonga.mixin;

import com.lucarita.yonga.modulos.fe.Sellos;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Al colocar un bloque SELLADO (sello de oro), queda a nombre de quien lo pone. Ver Sellos. */
@Mixin(BlockItem.class)
public abstract class BlockItemMixin {

    @Inject(method = "updateCustomBlockEntityTag(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/level/block/state/BlockState;)Z",
            at = @At("HEAD"))
    private void yonga$sellar(BlockPos posicion, Level nivel, Player jugador, ItemStack objeto, BlockState estado,
                              CallbackInfoReturnable<Boolean> cir) {
        if (jugador != null && nivel instanceof ServerLevel servidor && Sellos.sellado(objeto)) {
            Sellos.sellar(servidor, posicion, jugador);
        }
    }
}
