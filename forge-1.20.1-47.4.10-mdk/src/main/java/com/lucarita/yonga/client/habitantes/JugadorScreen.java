package com.lucarita.yonga.client.habitantes;

import com.lucarita.yonga.modulos.habitantes.familia.EntreJugadores;
import com.lucarita.yonga.modulos.habitantes.red.HabitantesRed;
import com.lucarita.yonga.modulos.habitantes.red.InteraccionJugadorPacket;
import com.lucarita.yonga.modulos.habitantes.red.MenuJugadorPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * El menú con otro jugador (tecla de hablar mirándole): regalar lo que llevas en la mano, pedir salir, pasar la
 * noche, adoptar (casados) o romper. Las peticiones le llegan al otro al chat, con [Aceptar] [Rechazar].
 */
public class JugadorScreen extends Screen {

    private static final int ANCHO = 150, ALTO = 20, PASO = 24;

    private final MenuJugadorPacket datos;

    private JugadorScreen(MenuJugadorPacket datos) {
        super(Component.literal(datos.nombre()));
        this.datos = datos;
    }

    public static void abrir(MenuJugadorPacket datos) {
        Minecraft.getInstance().setScreen(new JugadorScreen(datos));
    }

    private void enviar(int tipo) {
        HabitantesRed.CANAL.sendToServer(new InteraccionJugadorPacket(this.datos.idOtro(), tipo));
        this.onClose();
    }

    private Button boton(String clave, Runnable accion) {
        return Button.builder(Component.translatable(clave), b -> accion.run()).bounds(0, 0, ANCHO, ALTO).build();
    }

    @Override
    protected void init() {
        List<Button> botones = new ArrayList<>();
        Button regalar = boton("yonga.jugadores.boton.regalar", () -> enviar(EntreJugadores.REGALAR));
        regalar.setTooltip(Tooltip.create(Component.translatable("yonga.jugadores.boton.regalar.ayuda")));
        botones.add(regalar);
        if (this.datos.romance()) {
            if (this.datos.estado() == 0) {
                botones.add(boton("yonga.jugadores.boton.salir", () -> enviar(EntreJugadores.SALIR)));
            }
            botones.add(boton("yonga.jugadores.boton.noche", () -> enviar(EntreJugadores.NOCHE)));
            if (this.datos.estado() == 2) {
                botones.add(boton("yonga.jugadores.boton.adoptar", () -> enviar(EntreJugadores.ADOPTAR)));
            }
        }
        if (this.datos.estado() > 0) {
            botones.add(boton(this.datos.estado() == 2 ? "yonga.jugadores.boton.divorcio" : "yonga.jugadores.boton.romper", () -> {
                if (this.minecraft == null) return;
                this.minecraft.setScreen(new ConfirmScreen(si -> {
                    if (si) enviar(EntreJugadores.ROMPER);
                    else this.minecraft.setScreen(this);
                }, Component.translatable("yonga.habla.romper.titulo"), Component.translatable("yonga.habla.romper.seguro")));
            }));
        }
        botones.add(boton("yonga.habla.adios", this::onClose));
        int x = (this.width - ANCHO) / 2;
        int y = (this.height - botones.size() * PASO) / 2 + 10;
        for (Button b : botones) {
            b.setPosition(x, y);
            y += PASO;
            this.addRenderableWidget(b);
        }
    }

    @Override
    public void render(GuiGraphics g, int ratonX, int ratonY, float parcial) {
        this.renderBackground(g);
        int y = this.children().isEmpty() ? this.height / 2 : ((Button) this.children().get(0)).getY() - 30;
        g.drawCenteredString(this.font, this.title, this.width / 2, y, 0xFFFFFF);
        String relacion = switch (this.datos.estado()) {
            case 1 -> "yonga.jugadores.estado.novios";
            case 2 -> "yonga.jugadores.estado.casados";
            default -> null;
        };
        if (relacion != null) g.drawCenteredString(this.font, Component.translatable(relacion), this.width / 2, y + 12, 0xFF88CC);
        super.render(g, ratonX, ratonY, parcial);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
