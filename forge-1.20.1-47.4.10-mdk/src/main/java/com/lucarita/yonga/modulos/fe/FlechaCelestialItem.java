package com.lucarita.yonga.modulos.fe;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArrowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * FLECHA CELESTIAL (pluma celestial del Pez del viento + vara de blaze + obsidiana llorosa). Nunca se gasta: con
 * cualquier arco (también el arco lira) es como tener Infinidad, pero solo para esta flecha. La que se dispara no
 * se puede recoger (la flecha sigue en tu inventario). En ballesta, igual (ver CrossbowItemMixin).
 */
public class FlechaCelestialItem extends ArrowItem {

    public FlechaCelestialItem() {
        super(new Properties().stacksTo(1).rarity(Rarity.EPIC).fireResistant());
    }

    @Override
    public boolean isInfinite(ItemStack flecha, ItemStack arco, Player jugador) {
        return true;
    }

    /** La flecha disparada no se puede recoger (y desaparece al rato de clavarse): la tuya sigue en el inventario. */
    @Override
    public net.minecraft.world.entity.projectile.AbstractArrow createArrow(Level nivel, ItemStack flecha,
                                                                          net.minecraft.world.entity.LivingEntity tirador) {
        net.minecraft.world.entity.projectile.Arrow disparada = new net.minecraft.world.entity.projectile.Arrow(nivel, tirador) {
            @Override
            protected boolean tryPickup(Player jugador) {
                return false;
            }

            @Override
            public void tick() {
                super.tick();
                if (!this.level().isClientSide && this.inGround && this.inGroundTime > 60) this.discard();
            }
        };
        disparada.pickup = net.minecraft.world.entity.projectile.AbstractArrow.Pickup.DISALLOWED;
        return disparada;
    }

    @Override
    public boolean isFoil(ItemStack flecha) {
        return true;
    }

    @Override
    public void appendHoverText(ItemStack objeto, @Nullable Level nivel, List<Component> lineas, TooltipFlag flag) {
        lineas.add(Component.translatable("item.yonga.flecha_celestial.desc").withStyle(ChatFormatting.AQUA));
    }
}
