package com.lucarita.yonga.modulos.fe;

import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;

/**
 * La pieza única de cada jefe (como la estrella del Nether del Wither): pluma celestial (Pez del viento), corazón de
 * brasas (Zor), sello de oro (Rey de arenisca) y perla negra (Tálasa). Brilla, no se quema, y en el suelo no la
 * rompen las explosiones. Para qué sirven: más adelante.
 */
public class ObjetoJefe extends Item {

    public ObjetoJefe() {
        super(new Properties().rarity(Rarity.EPIC).fireResistant());
    }

    @Override
    public boolean isFoil(ItemStack objeto) {
        return true;
    }

    @Override
    public boolean canBeHurtBy(DamageSource fuente) {
        return !fuente.is(net.minecraft.tags.DamageTypeTags.IS_EXPLOSION) && super.canBeHurtBy(fuente);
    }
}
