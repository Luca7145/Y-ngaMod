package com.lucarita.yonga.modulos.fe;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ThrownEnderpearl;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * PERLA DEL ABISMO (perla negra de Tálasa + perlas de Ender + obsidiana llorosa). Se lanza como una perla de Ender,
 * pero NO SE GASTA (8 s de espera entre lanzamientos), no hace daño al llegar y no saca endermites.
 */
public class PerlaAbismoItem extends Item {

    private static final int ESPERA = 160;

    public PerlaAbismoItem() {
        super(new Properties().stacksTo(1).rarity(Rarity.EPIC).fireResistant());
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level nivel, Player jugador, InteractionHand mano) {
        ItemStack perla = jugador.getItemInHand(mano);
        nivel.playSound(null, jugador.getX(), jugador.getY(), jugador.getZ(), SoundEvents.ENDER_PEARL_THROW, SoundSource.NEUTRAL,
                0.5f, 0.4f / (nivel.getRandom().nextFloat() * 0.4f + 0.8f));
        jugador.getCooldowns().addCooldown(this, ESPERA);
        if (!nivel.isClientSide) {
            Lanzada lanzada = new Lanzada(nivel, jugador);
            lanzada.setItem(perla.copyWithCount(1));
            lanzada.shootFromRotation(jugador, jugador.getXRot(), jugador.getYRot(), 0.0f, 1.5f, 1.0f);
            nivel.addFreshEntity(lanzada);
        }
        jugador.awardStat(Stats.ITEM_USED.get(this));
        return InteractionResultHolder.sidedSuccess(perla, nivel.isClientSide());
    }

    @Override
    public boolean isFoil(ItemStack perla) {
        return true;
    }

    @Override
    public void appendHoverText(ItemStack objeto, @Nullable Level nivel, List<Component> lineas, TooltipFlag flag) {
        lineas.add(Component.translatable("item.yonga.perla_abismo.desc").withStyle(ChatFormatting.DARK_PURPLE));
    }

    /** La perla en vuelo: al chocar te lleva allí, sin daño y sin endermites (se ve como la perla negra). */
    public static class Lanzada extends ThrownEnderpearl {

        public Lanzada(Level nivel, LivingEntity tirador) {
            super(nivel, tirador);
        }

        @Override
        protected void onHit(HitResult golpe) {
            if (this.level().isClientSide || this.isRemoved()) return;
            Entity dueno = this.getOwner();
            if (dueno instanceof ServerPlayer jugador) {
                if (jugador.connection.isAcceptingMessages() && jugador.level() == this.level() && !jugador.isSleeping()) {
                    if (jugador.isPassenger()) {
                        jugador.dismountTo(this.getX(), this.getY(), this.getZ());
                    } else {
                        jugador.teleportTo(this.getX(), this.getY(), this.getZ());
                    }
                    jugador.resetFallDistance();
                }
            } else if (dueno != null) {
                dueno.teleportTo(this.getX(), this.getY(), this.getZ());
                dueno.resetFallDistance();
            }
            this.level().playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 0.8f, 0.6f);
            this.discard();
        }
    }
}
