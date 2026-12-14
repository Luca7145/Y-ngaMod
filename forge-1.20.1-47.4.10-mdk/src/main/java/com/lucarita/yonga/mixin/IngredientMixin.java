package com.lucarita.yonga.mixin;

import com.lucarita.yonga.modulos.fe.ModuloFe;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.ints.IntList;
import net.minecraft.world.entity.player.StackedContents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * La HEBRA DE BARBA DE GNOMO vale como hilo en cualquier receta (del mod, de vanilla o de otros mods): donde una
 * receta acepte hilo, acepta también la hebra. Dos sitios: test (mesas, hornos, recetas con forma...) y los
 * "stacking ids" (las recetas sin forma y el libro de recetas cuentan con ellos en vez de con test).
 */
@Mixin(Ingredient.class)
public abstract class IngredientMixin {

    @Unique private IntList yonga$ids;

    @Unique
    private static boolean yonga$hayHebra() {
        return ModuloFe.HEBRA_BARBA.isPresent();
    }

    @Unique
    private boolean yonga$pideHilo() {
        for (ItemStack s : ((Ingredient) (Object) this).getItems()) {
            if (s.is(Items.STRING)) return true;
        }
        return false;
    }

    @Inject(method = "test(Lnet/minecraft/world/item/ItemStack;)Z", at = @At("HEAD"), cancellable = true)
    private void yonga$hebraEsHilo(ItemStack objeto, CallbackInfoReturnable<Boolean> cir) {
        if (objeto != null && yonga$hayHebra() && objeto.is(ModuloFe.HEBRA_BARBA.get()) && yonga$pideHilo()) {
            cir.setReturnValue(true);
        }
    }

    @Inject(method = "getStackingIds", at = @At("RETURN"), cancellable = true)
    private void yonga$idsConHebra(CallbackInfoReturnable<IntList> cir) {
        if (!yonga$hayHebra()) return;
        if (this.yonga$ids == null) {
            IntList originales = cir.getReturnValue();
            int hilo = StackedContents.getStackingIndex(new ItemStack(Items.STRING));
            int hebra = StackedContents.getStackingIndex(new ItemStack(ModuloFe.HEBRA_BARBA.get()));
            if (originales.contains(hilo) && !originales.contains(hebra)) {
                IntArrayList nuevos = new IntArrayList(originales);
                nuevos.add(hebra);
                nuevos.sort(null);
                this.yonga$ids = nuevos;
            } else {
                this.yonga$ids = originales;
            }
        }
        cir.setReturnValue(this.yonga$ids);
    }
}
