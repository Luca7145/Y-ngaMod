package com.lucarita.yonga.modulos.fe.mobs;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.entity.PartEntity;

/**
 * Un tramo de un tentáculo de Tálasa. No piensa ni se mueve solo: Tálasa lo coloca cada tick a lo largo de su
 * tentáculo. Los golpes que recibe se los lleva ese tentáculo (no la cabeza). Un tentáculo cortado no se puede golpear.
 */
public class TalasaParte extends PartEntity<Talasa> {

    public final int tentaculo, tramo;
    private final EntityDimensions tamano;

    public TalasaParte(Talasa talasa, int tentaculo, int tramo, float ancho) {
        super(talasa);
        this.tentaculo = tentaculo;
        this.tramo = tramo;
        this.tamano = EntityDimensions.scalable(ancho, ancho);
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
        return !this.getParent().cortado(tentaculo);
    }

    @Override
    public boolean hurt(DamageSource fuente, float cantidad) {
        return !this.isRemoved() && this.getParent().hurtTentaculo(this, fuente, cantidad);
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
        return this.getParent().getPickResult();
    }
}
