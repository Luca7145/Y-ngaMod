package com.lucarita.yonga.modulos.criaturas.bobodo;

import com.lucarita.yonga.modulos.criaturas.ModuloCriaturas;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;

/** El pum-piñón lanzado: explota al chocar con lo que sea. Hace daño, pero no rompe bloques. */
public class PinonBomba extends ThrowableItemProjectile {

    private static final float FUERZA = 1.2F;     // explosión pequeña

    public PinonBomba(EntityType<? extends PinonBomba> tipo, Level nivel) {
        super(tipo, nivel);
    }

    public PinonBomba(Level nivel, LivingEntity quien) {
        super(ModuloCriaturas.PINON_BOMBA.get(), quien, nivel);
    }

    @Override
    protected Item getDefaultItem() {
        return ModuloCriaturas.PUM_PINON_COCINADO.get();
    }

    @Override
    protected void onHit(HitResult resultado) {
        super.onHit(resultado);
        if (!level().isClientSide) {
            level().explode(this, getX(), getY(), getZ(), FUERZA, false, Level.ExplosionInteraction.NONE);
            discard();
        }
    }
}
