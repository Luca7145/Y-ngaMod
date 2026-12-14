package com.lucarita.yonga.modulos.fe.anverso;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.entity.PartEntity;

/**
 * Una parte del Anverso: una de sus dos MANOS o una de las seis RELIQUIAS que giran a su alrededor. No piensa: el
 * Anverso la coloca cada tick. Los golpes que recibe se los lleva esa parte (ver Anverso.hurtParte).
 */
public class AnversoParte extends PartEntity<Anverso> {

    public static final int MANO = 0, RELIQUIA = 1;

    public final int tipo, indice;
    private final EntityDimensions tamano;

    public AnversoParte(Anverso anverso, int tipo, int indice, float ancho, float alto) {
        super(anverso);
        this.tipo = tipo;
        this.indice = indice;
        this.tamano = EntityDimensions.scalable(ancho, alto);
        this.refreshDimensions();
    }

    @Override
    protected void defineSynchedData() {
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag datos) {
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag datos) {
    }

    @Override
    public boolean isPickable() {
        return this.getParent().parteViva(this);
    }

    @Override
    public boolean hurt(DamageSource fuente, float cantidad) {
        return !this.isRemoved() && this.getParent().hurtParte(this, fuente, cantidad);
    }

    @Override
    public boolean is(Entity otra) {
        return this == otra || this.getParent() == otra;
    }

    @Override
    public EntityDimensions getDimensions(Pose pose) {
        return tamano;
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    public ItemStack getPickResult() {
        return ItemStack.EMPTY;
    }
}
