package com.lucarita.yonga.modulos.fe.mazmorras;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * El plano de un piso de la mazmorra: una cuadrícula de W x W celdas (cada celda, 5 x 5 bloques de suelo, con
 * paredes de 1 entre ellas). Se hace igual cada vez a partir de su semilla, así cada trozo del mundo (chunk) que
 * genera su parte ve exactamente el mismo laberinto.
 *   1. Laberinto perfecto desde la celda de llegada (búsqueda en profundidad al azar) y unos cuantos atajos.
 *   2. La salida: la celda más lejana de la llegada (allí baja la escalera al piso siguiente). En el último piso,
 *      en lugar de salida, la SALA DEL SELLO (2x2 celdas) lo más lejos posible.
 *   3. Salas de 2x2 celdas para las jaulas de monstruos (una o dos por piso).
 */
public final class Laberinto {

    public static final int N = 1, E = 2, S = 4, O = 8;
    public static final int NADA = 0, SALA_JAULA = 1, SALA_SELLO = 2, BIBLIOTECA = 3, ALMACEN = 4, OSARIO = 5, ARENA = 6,
            PRISION = 7;
    private static final int[] TIPOS_SALA = {SALA_JAULA, SALA_JAULA, BIBLIOTECA, ALMACEN, OSARIO, ARENA, ARENA, PRISION};

    public final int ancho;                 // celdas por lado
    public final int[] puertas;             // aberturas de cada celda (N, E, S, O)
    public final int[] sala;                // a qué sala pertenece cada celda (-1 ninguna)
    public final boolean[] camara;          // celdas abiertas de 5x5 (cámaras pequeñas); el resto son túneles de 3
    public final List<int[]> salas = new ArrayList<>();   // {x, z, tipo} de la esquina de cada sala de 2x2
    public final int llegada, salida;       // celdas (salida = -1 en el último piso)
    public final int[] distancia;

    public Laberinto(long semilla, int ancho, int llegada, boolean ultimo) {
        this.ancho = ancho;
        this.puertas = new int[ancho * ancho];
        this.sala = new int[ancho * ancho];
        java.util.Arrays.fill(sala, -1);
        this.camara = new boolean[ancho * ancho];
        this.llegada = llegada;
        Random r = new Random(semilla);

        // 1. laberinto perfecto
        boolean[] visto = new boolean[ancho * ancho];
        ArrayDeque<Integer> pila = new ArrayDeque<>();
        pila.push(llegada);
        visto[llegada] = true;
        while (!pila.isEmpty()) {
            int c = pila.peek();
            List<int[]> vecinos = new ArrayList<>();
            for (int[] d : direcciones(c)) if (!visto[d[0]]) vecinos.add(d);
            if (vecinos.isEmpty()) {
                pila.pop();
                continue;
            }
            int[] d = vecinos.get(r.nextInt(vecinos.size()));
            abrir(c, d[0], d[1]);
            visto[d[0]] = true;
            pila.push(d[0]);
        }
        // pocos atajos: casi un único camino, con muchos callejones sin salida
        for (int i = 0; i < ancho * ancho / 12; i++) {
            int c = r.nextInt(ancho * ancho);
            List<int[]> ds = direcciones(c);
            int[] d = ds.get(r.nextInt(ds.size()));
            abrir(c, d[0], d[1]);
        }

        // 2. distancias desde la llegada y la salida (o la sala del sello)
        this.distancia = distancias(llegada);
        int lejos = llegada;
        for (int c = 0; c < ancho * ancho; c++) if (distancia[c] > distancia[lejos]) lejos = c;
        if (ultimo) {
            int[] esquina = esquinaSala(lejos, r);
            hacerSala(esquina[0], esquina[1], SALA_SELLO);
            this.salida = -1;
        } else {
            this.salida = lejos;
            // la celda de la escalera solo tiene una puerta (la que lleva hacia la llegada): así el rellano de
            // la escalera de caracol siempre queda delante de la puerta y no se entra directo al hueco
            int quedar = 0;
            for (int[] d : direcciones(lejos)) {
                if ((puertas[lejos] & d[1]) != 0 && distancia[d[0]] == distancia[lejos] - 1) {
                    quedar = d[1];
                    break;
                }
            }
            for (int[] d : direcciones(lejos)) {
                if (d[1] != quedar && (puertas[lejos] & d[1]) != 0) {
                    puertas[lejos] &= ~d[1];
                    puertas[d[0]] &= ~opuesta(d[1]);
                }
            }
        }

        // 3. salas de 2x2 (la primera, siempre de jaulas) y cámaras sueltas de 1 celda
        int cuantas = 2 + (ancho >= 7 ? 1 : 0) + (ancho >= 9 ? 1 : 0);
        for (int intento = 0; intento < 60 && cuantas > 0; intento++) {
            int x = r.nextInt(ancho - 1), z = r.nextInt(ancho - 1);
            if (libre2x2(x, z)) {
                boolean primera = salas.stream().noneMatch(s -> s[2] == SALA_JAULA);
                hacerSala(x, z, primera ? SALA_JAULA : TIPOS_SALA[r.nextInt(TIPOS_SALA.length)]);
                cuantas--;
            }
        }
        for (int c = 0; c < ancho * ancho; c++) {
            if (sala[c] < 0 && c != llegada && c != salida && r.nextFloat() < 0.12F) camara[c] = true;
        }
    }

    /** ¿La celda es abierta (5x5 de 4 de alto) en lugar de túnel? */
    public boolean abierta(int c) {
        return sala[c] >= 0 || camara[c] || c == llegada || c == salida;
    }

    public int x(int celda) {
        return celda % ancho;
    }

    public int z(int celda) {
        return celda / ancho;
    }

    public int celda(int x, int z) {
        return z * ancho + x;
    }

    /** Vecinos dentro de la cuadrícula: {celda, dirección desde c}. */
    private List<int[]> direcciones(int c) {
        List<int[]> l = new ArrayList<>();
        int x = x(c), z = z(c);
        if (z > 0) l.add(new int[]{celda(x, z - 1), N});
        if (x < ancho - 1) l.add(new int[]{celda(x + 1, z), E});
        if (z < ancho - 1) l.add(new int[]{celda(x, z + 1), S});
        if (x > 0) l.add(new int[]{celda(x - 1, z), O});
        return l;
    }

    private static int opuesta(int d) {
        return d == N ? S : d == S ? N : d == E ? O : E;
    }

    private void abrir(int a, int b, int d) {
        puertas[a] |= d;
        puertas[b] |= opuesta(d);
    }

    private int[] distancias(int desde) {
        int[] dist = new int[ancho * ancho];
        java.util.Arrays.fill(dist, -1);
        ArrayDeque<Integer> cola = new ArrayDeque<>();
        cola.add(desde);
        dist[desde] = 0;
        while (!cola.isEmpty()) {
            int c = cola.poll();
            for (int[] d : direcciones(c)) {
                if ((puertas[c] & d[1]) != 0 && dist[d[0]] < 0) {
                    dist[d[0]] = dist[c] + 1;
                    cola.add(d[0]);
                }
            }
        }
        return dist;
    }

    /** Una sala de 2x2 que contenga la celda c, sin tocar la llegada. */
    private int[] esquinaSala(int c, Random r) {
        List<int[]> opciones = new ArrayList<>();
        for (int dx = -1; dx <= 0; dx++) {
            for (int dz = -1; dz <= 0; dz++) {
                int x = x(c) + dx, z = z(c) + dz;
                if (x >= 0 && z >= 0 && x < ancho - 1 && z < ancho - 1 && !contiene(x, z, llegada)) opciones.add(new int[]{x, z});
            }
        }
        if (opciones.isEmpty()) {           // (no debería pasar) cualquier rincón lejos de la llegada
            int x = x(llegada) < ancho / 2 ? ancho - 2 : 0, z = z(llegada) < ancho / 2 ? ancho - 2 : 0;
            return new int[]{x, z};
        }
        Collections.shuffle(opciones, r);
        return opciones.get(0);
    }

    private boolean contiene(int x, int z, int c) {
        return x(c) >= x && x(c) <= x + 1 && z(c) >= z && z(c) <= z + 1;
    }

    private boolean libre2x2(int x, int z) {
        for (int dx = 0; dx <= 1; dx++) {
            for (int dz = 0; dz <= 1; dz++) {
                int c = celda(x + dx, z + dz);
                if (sala[c] >= 0 || c == llegada || c == salida) return false;
            }
        }
        return true;
    }

    private void hacerSala(int x, int z, int tipo) {
        int id = salas.size();
        salas.add(new int[]{x, z, tipo});
        int a = celda(x, z), b = celda(x + 1, z), c = celda(x, z + 1), d = celda(x + 1, z + 1);
        abrir(a, b, E);
        abrir(c, d, E);
        abrir(a, c, S);
        abrir(b, d, S);
        sala[a] = sala[b] = sala[c] = sala[d] = id;
    }

    /** La única puerta de la celda de salida (N, E, S u O). */
    public int puertaSalida() {
        return salida < 0 ? N : puertas[salida];
    }

    public int aberturas(int c) {
        return Integer.bitCount(puertas[c]);
    }
}
