package com.lucarita.yonga.modulos.fe.anverso;

import com.lucarita.yonga.modulos.fe.ModuloFe;
import com.lucarita.yonga.modulos.fe.mobs.Jefe;
import com.lucarita.yonga.modulos.fe.mobs.MobFe;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.DragonFireball;
import net.minecraft.world.entity.projectile.SmallFireball;
import net.minecraft.world.entity.projectile.WitherSkull;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.entity.PartEntity;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * EL ANVERSO: el jefe final, de fe oscura. Una CARA colosal de piedra negra, agrietada de rojo como el cielo, que sale
 * de la grieta tras la invocación (RitualAnverso). A sus lados flotan dos MANOS gigantes, y detrás gira un halo con
 * las SEIS RELIQUIAS que se tragó el huevo: pluma celestial, corazón de brasas, sello de oro, perla negra, estrella
 * del Wither y aliento de dragón. Pelea con el poder de todos los jefes que has vencido.
 *
 * FASE 1 · LOS ECOS: la cara es intocable mientras quede alguna reliquia (como la dragona con sus cristales). Cada
 *   reliquia ataca con el poder de su jefe (viento, lluvia de fuego, momias del desierto, tentáculos de tinta, calaveras
 *   del Wither, bolas de aliento de dragón). A las reliquias se les puede disparar. Cuantas menos quedan, más rápido
 *   atacan. Las manos golpean el suelo de vez en cuando.
 * FASE 2 · LAS MANOS (sin reliquias, hasta el 40 % de vida): la cara baja y ya se le puede pegar (las flechas
 *   rebotan, como en todos los jefes). Las manos: GOLPE (cae y suelta una onda por el suelo: hay que saltarla),
 *   PALMADA (aplasta lo que haya entre las dos) y AGARRE (te coge, te sube y te lanza; si le pegas a la mano, te
 *   suelta). Las manos se pueden romper; sin ellas, la cara ataca más rápido.
 * FASE 3 · EL CIELO SE CAE (desde el 40 %): todo se oscurece aún más. ABSORCIÓN (te atrae hacia ella), ESQUIRLAS
 *   (caen trozos de cielo que estallan), RAYO de los ojos que barre el suelo e INVOCACIÓN de hadas oscuras y gárgolas,
 *   además de lo que le quede de manos.
 * AL MORIR: se rompe en pedazos, la grieta se cierra y vuelve la luz. Suelta su corona rota, mucha fe y experiencia.
 * No se va nunca (el huevo era la única oportunidad): espera sobre el altar a que vuelvas.
 */
public class Anverso extends Mob implements MobFe, Jefe {

    // ---- Ajustes ----
    public static final double VIDA = 500.0;
    public static final int RELIQUIAS = 6;
    private static final float VIDA_RELIQUIA = 30.0f, VIDA_MANO = 60.0f;
    private static final double ZONA = 64.0;
    private static final double ALTURA_ECOS = 12.0, ALTURA_MANOS = 3.5, ALTURA_CIELO = 5.0;
    private static final double RADIO_HALO = 7.5;
    private static final int TICKS_INTRO = 110, TICKS_RUGIDO = 50, TICKS_MUERTE = 140;
    private static final float DANO_ONDA = 9.0f, DANO_PALMADA = 16.0f, DANO_ABSORCION = 10.0f, DANO_RAYO = 3.0f;

    /** Las reliquias, en orden: los objetos que se dibujan girando. */
    public static final Item[] OBJETOS = new Item[RELIQUIAS];

    // Acciones (las de las manos y las de la cara)
    public static final int INTRO = 0, FLOTAR = 1, GOLPE = 2, PALMADA = 3, AGARRE = 4, ABSORCION = 5, ESQUIRLAS = 6,
            RAYO = 7, INVOCAR = 8, RUGIDO = 9;

    private static final EntityDataAccessor<Integer> ACCION = SynchedEntityData.defineId(Anverso.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> FASE = SynchedEntityData.defineId(Anverso.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> VIVAS = SynchedEntityData.defineId(Anverso.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> ROTAS = SynchedEntityData.defineId(Anverso.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Vector3f> MANO_I = SynchedEntityData.defineId(Anverso.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<Vector3f> MANO_D = SynchedEntityData.defineId(Anverso.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<Integer> AGARRADO = SynchedEntityData.defineId(Anverso.class, EntityDataSerializers.INT);

    private final AnversoParte[] partes = new AnversoParte[2 + RELIQUIAS];
    private final float[] vidaReliquia = new float[RELIQUIAS];
    private final int[] esperaReliquia = new int[RELIQUIAS];
    private final float[] vidaMano = new float[2];
    private final Vec3[] mano = new Vec3[2];            // dónde está cada mano (en el servidor; el cliente usa los datos)
    private final Vec3[] manoAntes = new Vec3[2], manoAhora = new Vec3[2];   // (cliente) para suavizar
    private final Map<UUID, Integer> golpeados = new HashMap<>();
    private final List<Erupcion> erupciones = new ArrayList<>();

    private record Erupcion(Vec3 donde, long cuando) {}

    private BlockPos altar = BlockPos.ZERO;
    private int ticksAccion, espera = 60, manoActiva, esperaGolpe = 140;
    private float danoEnAgarre, multiplicadorPartes = 1.0f;
    private Vec3 objetivoMano = Vec3.ZERO;               // a dónde va la mano activa (golpe) o el punto de la palmada
    private Vec3 rayoDesde = Vec3.ZERO, rayoHasta = Vec3.ZERO;
    private double anguloDeriva;
    public int inicioAccionCliente;

    private final ServerBossEvent barra = new ServerBossEvent(Component.translatable("entity.yonga.anverso"),
            BossEvent.BossBarColor.RED, BossEvent.BossBarOverlay.NOTCHED_10);

    public Anverso(EntityType<? extends Anverso> tipo, Level nivel) {
        super(tipo, nivel);
        partes[0] = new AnversoParte(this, AnversoParte.MANO, 0, 2.6f, 1.4f);
        partes[1] = new AnversoParte(this, AnversoParte.MANO, 1, 2.6f, 1.4f);
        for (int i = 0; i < RELIQUIAS; i++) {
            partes[2 + i] = new AnversoParte(this, AnversoParte.RELIQUIA, i, 1.6f, 1.6f);
            vidaReliquia[i] = VIDA_RELIQUIA;
            esperaReliquia[i] = 60 + i * 25;
        }
        vidaMano[0] = vidaMano[1] = VIDA_MANO;
        this.setId(this.getId());
        this.setNoGravity(true);
        this.noPhysics = true;
        this.xpReward = 2000;
        this.setPersistenceRequired();
    }

    public static void cargarObjetos() {
        OBJETOS[0] = ModuloFe.PLUMA_CELESTIAL.get();
        OBJETOS[1] = ModuloFe.CORAZON_BRASAS.get();
        OBJETOS[2] = ModuloFe.SELLO_ORO.get();
        OBJETOS[3] = ModuloFe.PERLA_NEGRA.get();
        OBJETOS[4] = Items.NETHER_STAR;
        OBJETOS[5] = Items.DRAGON_BREATH;
    }

    @Override
    public void setId(int id) {
        super.setId(id);
        if (partes == null) return;
        for (int i = 0; i < partes.length; i++) {
            if (partes[i] != null) partes[i].setId(id + i + 1);
        }
    }

    public static AttributeSupplier.Builder atributos() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, VIDA)
                .add(Attributes.ARMOR, 10.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0)
                .add(Attributes.FOLLOW_RANGE, ZONA);
    }

    @Override
    public boolean esOscuro() {
        return true;
    }

    @Override
    public boolean esSuperior() {
        return true;
    }

    @Override
    public boolean atacaA(LivingEntity objetivo) {
        return objetivo instanceof Player p && !p.isCreative() && !p.isSpectator();
    }

    // =====================================================================================================
    // DATOS
    // =====================================================================================================

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(ACCION, INTRO);
        this.entityData.define(FASE, 1);
        this.entityData.define(VIVAS, (1 << RELIQUIAS) - 1);
        this.entityData.define(ROTAS, 0);
        this.entityData.define(MANO_I, new Vector3f());
        this.entityData.define(MANO_D, new Vector3f());
        this.entityData.define(AGARRADO, -1);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> dato) {
        super.onSyncedDataUpdated(dato);
        if (ACCION.equals(dato)) this.inicioAccionCliente = this.tickCount;
    }

    public int accion() {
        return this.entityData.get(ACCION);
    }

    public int fase() {
        return this.entityData.get(FASE);
    }

    public boolean reliquiaViva(int i) {
        return (this.entityData.get(VIVAS) & (1 << i)) != 0;
    }

    public boolean manoRota(int i) {
        return (this.entityData.get(ROTAS) & (1 << i)) != 0;
    }

    private int reliquiasVivas() {
        return Integer.bitCount(this.entityData.get(VIVAS));
    }

    public int ticksAccion() {
        return this.level().isClientSide ? this.tickCount - inicioAccionCliente : ticksAccion;
    }

    public boolean parteViva(AnversoParte p) {
        if (accion() == INTRO || this.isDeadOrDying()) return false;
        return p.tipo == AnversoParte.MANO ? !manoRota(p.indice) : reliquiaViva(p.indice);
    }

    public BlockPos altar() {
        return altar;
    }

    @Override
    public boolean isMultipartEntity() {
        return true;
    }

    @Override
    public PartEntity<?>[] getParts() {
        return partes;
    }

    /** Lo llama RitualAnverso al estallar el huevo: baja de la grieta del cielo. */
    public void invocar(BlockPos altar) {
        this.altar = altar;
        this.setPos(altar.getX() + 0.5, altar.getY() + 40, altar.getZ() + 0.5);
        empezar(INTRO);
        this.setInvulnerable(true);
    }

    private void empezar(int accion) {
        this.entityData.set(ACCION, accion);
        this.ticksAccion = 0;
        this.golpeados.clear();
    }

    // =====================================================================================================
    // DÓNDE ESTÁ CADA COSA (en el servidor y en el cliente)
    // =====================================================================================================

    public Vec3 centroCara() {
        return this.position().add(0, this.getBbHeight() * 0.5, 0);
    }

    public Vec3 ojos() {
        return this.position().add(0, this.getBbHeight() * 0.62, 0).add(frente().scale(2.6));
    }

    public Vec3 frente() {
        double a = Math.toRadians(this.getYRot());
        return new Vec3(-Math.sin(a), 0, Math.cos(a));
    }

    private Vec3 lado() {
        Vec3 f = frente();
        return new Vec3(-f.z, 0, f.x);
    }

    /** Dónde descansa cada mano: a los lados de la cara, algo por debajo y adelantada. */
    public Vec3 reposoMano(int i) {
        double s = i == 0 ? -1 : 1;
        return centroCara().add(lado().scale(s * 5.0)).add(frente().scale(1.5))
                .add(0, -2.0 + Math.sin((this.tickCount + i * 20) * 0.08) * 0.4, 0);
    }

    /** La posición de una reliquia: giran en un halo detrás de la cabeza (con el reloj del mundo, igual en todos). */
    public Vec3 posReliquia(int i, float parcial) {
        double t = (this.level().getGameTime() + parcial) * 0.025 + i * Math.PI * 2 / RELIQUIAS;
        Vec3 base = this.getPosition(parcial).add(0, this.getBbHeight() * 0.55, 0).add(frente().scale(-1.8));
        Vec3 l = lado();
        return base.add(l.scale(Math.cos(t) * RADIO_HALO)).add(0, Math.sin(t) * RADIO_HALO * 0.8, 0);
    }

    /** (cliente) la posición de una mano, suavizada. */
    public Vec3 posMano(int i, float parcial) {
        if (manoAhora[i] == null) {
            Vector3f v = this.entityData.get(i == 0 ? MANO_I : MANO_D);
            return new Vec3(v.x(), v.y(), v.z());
        }
        return manoAntes[i].lerp(manoAhora[i], parcial);
    }

    @Nullable
    public Entity agarrado() {
        int id = this.entityData.get(AGARRADO);
        return id < 0 ? null : this.level().getEntity(id);
    }

    private void colocarPartes() {
        for (int i = 0; i < 2; i++) {
            Vec3 p;
            if (this.level().isClientSide) {
                Vector3f v = this.entityData.get(i == 0 ? MANO_I : MANO_D);
                p = new Vec3(v.x(), v.y(), v.z());
            } else {
                if (mano[i] == null) mano[i] = reposoMano(i);
                p = mano[i];
            }
            mover(partes[i], p);
        }
        for (int i = 0; i < RELIQUIAS; i++) {
            mover(partes[2 + i], posReliquia(i, 0));
        }
    }

    private static void mover(AnversoParte parte, Vec3 p) {
        parte.xo = parte.getX();
        parte.yo = parte.getY();
        parte.zo = parte.getZ();
        parte.xOld = parte.getX();
        parte.yOld = parte.getY();
        parte.zOld = parte.getZ();
        parte.setPos(p.x, p.y - parte.getBbHeight() * 0.5, p.z);
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return this.getBoundingBox().inflate(14.0);
    }

    @Override
    public void tick() {
        if (this.level().isClientSide) {
            for (int i = 0; i < 2; i++) {
                Vector3f v = this.entityData.get(i == 0 ? MANO_I : MANO_D);
                Vec3 ahora = new Vec3(v.x(), v.y(), v.z());
                manoAntes[i] = manoAhora[i] == null ? ahora : manoAhora[i];
                manoAhora[i] = ahora;
            }
        }
        super.tick();
        colocarPartes();
    }

    // =====================================================================================================
    // CEREBRO
    // =====================================================================================================

    private List<Player> luchadores() {
        return Jefe.jugadores(this, ZONA);
    }

    private double altura() {
        return switch (fase()) {
            case 1 -> ALTURA_ECOS;
            case 2 -> ALTURA_MANOS;
            default -> ALTURA_CIELO;
        };
    }

    /** La altura del suelo sobre el altar (nunca por debajo del terreno: si no, se metería bajo tierra). */
    private double suelo() {
        int terreno = this.level().getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, altar.getX(), altar.getZ());
        return Math.max(altar.getY(), terreno);
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (!(this.level() instanceof ServerLevel nivel)) return;
        if (altar.equals(BlockPos.ZERO)) {
            // sin altar (huevo generador o comando): el "altar" es el suelo que tiene debajo
            int y = nivel.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, this.getBlockX(), this.getBlockZ());
            altar = new BlockPos(this.getBlockX(), Math.min(y, this.getBlockY()), this.getBlockZ());
        }
        ticksAccion++;
        barra.setProgress(this.getHealth() / this.getMaxHealth());
        golpeados.replaceAll((u, n) -> n - 1);
        golpeados.values().removeIf(n -> n <= 0);
        erupciones(nivel);

        if (accion() == INTRO) {
            intro(nivel);
            moverManos();
            return;
        }
        List<Player> luchan = luchadores();
        if (this.tickCount % 100 == 0) Jefe.escalarVida(this, ZONA);
        flotar(luchan);
        if (luchan.isEmpty()) {                       // nadie: espera sobre el altar
            if (accion() != FLOTAR) soltar();
            if (accion() != FLOTAR && accion() != RUGIDO) empezar(FLOTAR);
            moverManos();
            return;
        }
        if (this.getTarget() == null || !this.getTarget().isAlive() || this.getTarget().distanceToSqr(this) > ZONA * ZONA
                || this.tickCount % 120 == 0) {
            Jefe.objetivoAlAzar(this, ZONA);
        }
        LivingEntity objetivo = this.getTarget();
        if (objetivo != null) mirarA(objetivo.position());

        // cambio de fase
        if (fase() == 2 && this.getHealth() < this.getMaxHealth() * 0.4f && accion() != RUGIDO) {
            this.entityData.set(FASE, 3);
            barra.setColor(BossEvent.BossBarColor.PURPLE);
            soltar();
            empezar(RUGIDO);
        }
        if (fase() == 1) reliquias(nivel, luchan);

        switch (accion()) {
            case RUGIDO -> rugido(nivel);
            case GOLPE -> golpe(nivel);
            case PALMADA -> palmada(nivel);
            case AGARRE -> agarre(nivel);
            case ABSORCION -> absorcion(nivel, luchan);
            case ESQUIRLAS -> esquirlas(nivel, luchan);
            case RAYO -> rayo(nivel);
            case INVOCAR -> invocarAyuda(nivel, luchan);
            default -> elegir(nivel, objetivo);
        }
        moverManos();
    }

    private void mirarA(Vec3 p) {
        double dx = p.x - this.getX(), dz = p.z - this.getZ();
        float giro = (float) (Mth.atan2(dz, dx) * (180.0 / Math.PI)) - 90.0f;
        this.setYRot(Mth.rotLerp(0.12f, this.getYRot(), giro));
        this.yBodyRot = this.getYRot();
        this.yHeadRot = this.getYRot();
    }

    /** Se mece sobre el altar, despacio, en un círculo pequeño. */
    private void flotar(List<Player> luchan) {
        anguloDeriva += 0.006;
        double radio = fase() == 1 ? 3.0 : 6.0;
        double y = suelo() + altura() + Math.sin(this.tickCount * 0.05) * 0.5;
        if (accion() == RAYO) y += 2.0;
        Vec3 deseado = new Vec3(altar.getX() + 0.5 + Math.cos(anguloDeriva) * radio, y, altar.getZ() + 0.5 + Math.sin(anguloDeriva) * radio);
        Vec3 ahora = this.position();
        Vec3 paso = deseado.subtract(ahora);
        double max = 0.25;
        if (paso.length() > max) paso = paso.normalize().scale(max);
        this.setPos(ahora.add(paso));
    }

    private void intro(ServerLevel nivel) {
        double y0 = suelo() + 40, y1 = suelo() + ALTURA_ECOS;
        double t = Math.min(1.0, ticksAccion / (double) (TICKS_INTRO - 10));
        double y = Mth.lerp(1 - (1 - t) * (1 - t), y0, y1);
        this.setPos(altar.getX() + 0.5, y, altar.getZ() + 0.5);
        Vec3 c = centroCara();
        nivel.sendParticles(ParticleTypes.SQUID_INK, c.x, c.y, c.z, 12, 2.5, 3, 2.5, 0.02);
        nivel.sendParticles(rojo(2.0f), c.x, c.y, c.z, 8, 2.5, 3, 2.5, 0.0);
        if (ticksAccion == 1) {
            this.playSound(SoundEvents.WITHER_SPAWN, 16.0f, 0.4f);
            titulo(nivel);
        }
        if (ticksAccion == 60) this.playSound(SoundEvents.ENDER_DRAGON_GROWL, 16.0f, 0.3f);
        if (ticksAccion >= TICKS_INTRO) {
            multiplicadorPartes = Jefe.multiplicador(Jefe.jugadoresCerca(this, ZONA));
            for (int i = 0; i < RELIQUIAS; i++) vidaReliquia[i] = VIDA_RELIQUIA * multiplicadorPartes;
            vidaMano[0] = vidaMano[1] = VIDA_MANO * multiplicadorPartes;
            Jefe.escalarVida(this, ZONA);
            this.setHealth(this.getMaxHealth());
            this.setInvulnerable(false);
            empezar(FLOTAR);
        }
    }

    private void titulo(ServerLevel nivel) {
        for (ServerPlayer jugador : nivel.getPlayers(j -> j.distanceToSqr(Vec3.atCenterOf(altar)) < 128 * 128)) {
            jugador.connection.send(new ClientboundSetTitlesAnimationPacket(10, 80, 30));
            jugador.connection.send(new ClientboundSetTitleTextPacket(Component.translatable("yonga.anverso.titulo")));
            jugador.connection.send(new ClientboundSetSubtitleTextPacket(Component.translatable("yonga.anverso.subtitulo")));
        }
    }

    private static DustParticleOptions rojo(float tam) {
        return new DustParticleOptions(new Vector3f(1.0f, 0.12f, 0.18f), tam);
    }

    /** Entre fases: ruge, el suelo tiembla (onda) y es intocable un momento. */
    private void rugido(ServerLevel nivel) {
        if (ticksAccion == 1) {
            this.playSound(SoundEvents.WITHER_SPAWN, 12.0f, 0.5f);
            this.playSound(SoundEvents.WARDEN_ROAR, 10.0f, 0.5f);
        }
        Vec3 c = centroCara();
        nivel.sendParticles(ParticleTypes.SQUID_INK, c.x, c.y, c.z, 20, 3, 3, 3, 0.1);
        if (ticksAccion == 20) onda(nivel, new Vec3(altar.getX() + 0.5, suelo() + 0.1, altar.getZ() + 0.5), 0);
        if (ticksAccion >= TICKS_RUGIDO) {
            empezar(FLOTAR);
            espera = 30;
        }
    }

    private void elegir(ServerLevel nivel, @Nullable LivingEntity objetivo) {
        if (objetivo == null) return;
        boolean manos = !manoRota(0) || !manoRota(1);
        if (fase() == 1) {
            // en los ecos, las manos solo golpean el suelo de vez en cuando
            if (manos && --esperaGolpe <= 0) {
                esperaGolpe = 160 + this.random.nextInt(80);
                empezarGolpe(objetivo);
            }
            return;
        }
        if (--espera > 0) return;
        boolean sinManos = !manos;
        List<Integer> opciones = new ArrayList<>();
        if (manos) {
            opciones.add(GOLPE);
            opciones.add(GOLPE);
            if (!manoRota(0) && !manoRota(1)) opciones.add(PALMADA);
            opciones.add(AGARRE);
        }
        if (fase() == 3) {
            opciones.add(ABSORCION);
            opciones.add(ESQUIRLAS);
            opciones.add(ESQUIRLAS);
            opciones.add(RAYO);
            opciones.add(RAYO);
            opciones.add(INVOCAR);
        } else if (sinManos) {
            opciones.add(ESQUIRLAS);
            opciones.add(RAYO);
        }
        if (opciones.isEmpty()) return;
        int elegida = opciones.get(this.random.nextInt(opciones.size()));
        espera = (sinManos ? 25 : 45) + this.random.nextInt(25);
        switch (elegida) {
            case GOLPE -> empezarGolpe(objetivo);
            case PALMADA -> {
                objetivoMano = objetivo.position().add(0, 1.2, 0);
                empezar(PALMADA);
            }
            case AGARRE -> {
                manoActiva = manoLibre();
                empezar(AGARRE);
            }
            case RAYO -> {
                Vec3 o = objetivo.position();
                Vec3 l = lado();
                rayoDesde = o.add(l.scale(-12));
                rayoHasta = o.add(l.scale(12));
                if (this.random.nextBoolean()) {
                    Vec3 tmp = rayoDesde;
                    rayoDesde = rayoHasta;
                    rayoHasta = tmp;
                }
                empezar(RAYO);
            }
            default -> empezar(elegida);
        }
    }

    private int manoLibre() {
        if (manoRota(0)) return 1;
        if (manoRota(1)) return 0;
        return this.random.nextInt(2);
    }

    private void empezarGolpe(LivingEntity objetivo) {
        manoActiva = manoLibre();
        objetivoMano = objetivo.position();
        empezar(GOLPE);
    }

    // =====================================================================================================
    // LAS MANOS
    // =====================================================================================================

    /** Lleva cada mano hacia donde le toca y publica su posición para el cliente. */
    private void moverManos() {
        for (int i = 0; i < 2; i++) {
            if (mano[i] == null) mano[i] = reposoMano(i);
            Vec3 destino = destinoMano(i);
            double rapidez = velocidadMano(i);
            Vec3 paso = destino.subtract(mano[i]);
            if (paso.length() > rapidez) paso = paso.normalize().scale(rapidez);
            mano[i] = mano[i].add(paso);
            this.entityData.set(i == 0 ? MANO_I : MANO_D, new Vector3f((float) mano[i].x, (float) mano[i].y, (float) mano[i].z));
        }
    }

    private double velocidadMano(int i) {
        int t = ticksAccion;
        return switch (accion()) {
            case GOLPE -> i == manoActiva ? (t < 26 ? 1.2 : 2.8) : 0.6;
            case PALMADA -> t < 24 ? 1.2 : 2.4;
            case AGARRE -> i == manoActiva ? 1.4 : 0.6;
            default -> 0.6;
        };
    }

    private Vec3 destinoMano(int i) {
        if (manoRota(i)) return reposoMano(i).add(0, -40, 0);          // rota: cae y se pierde
        int t = ticksAccion;
        switch (accion()) {
            case GOLPE -> {
                if (i != manoActiva) break;
                if (t < 26) return objetivoMano.add(0, 8, 0);          // sube sobre el objetivo…
                return new Vec3(objetivoMano.x, suelo(objetivoMano) + 0.7, objetivoMano.z);   // …y cae
            }
            case PALMADA -> {
                Vec3 l = lado();
                double s = i == 0 ? -1 : 1;
                if (t < 24) return objetivoMano.add(l.scale(s * 6.5));
                return objetivoMano.add(l.scale(s * 0.9));
            }
            case AGARRE -> {
                if (i != manoActiva) break;
                Entity presa = agarrado();
                if (presa != null) {
                    // la sube hacia el cielo, delante de la cara
                    return centroCara().add(frente().scale(6)).add(lado().scale(i == 0 ? -2 : 2)).add(0, 5, 0);
                }
                LivingEntity o = this.getTarget();
                if (o != null && t < 40) return o.position().add(0, 1.0, 0);
            }
            default -> { }
        }
        return reposoMano(i);
    }

    private double suelo(Vec3 p) {
        int y = this.level().getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Mth.floor(p.x), Mth.floor(p.z));
        return Math.min(y, p.y + 1);
    }

    private void golpe(ServerLevel nivel) {
        int t = ticksAccion;
        Vec3 m = mano[manoActiva];
        if (t < 26) {
            nivel.sendParticles(ParticleTypes.SQUID_INK, m.x, m.y - 0.5, m.z, 3, 0.8, 0.2, 0.8, 0.0);
        }
        if (t == 26) this.playSound(SoundEvents.WARDEN_ATTACK_IMPACT, 6.0f, 0.5f);
        // al tocar el suelo: la onda
        if (t >= 27 && t < 40 && m.y <= suelo(objetivoMano) + 1.0 && !golpeados.containsKey(UUID_ONDA)) {
            golpeados.put(UUID_ONDA, 200);
            onda(nivel, new Vec3(m.x, suelo(objetivoMano) + 0.1, m.z), 0);
            this.playSound(SoundEvents.GENERIC_EXPLODE, 4.0f, 0.5f);
            // quien esté justo debajo se lleva el manotazo
            for (Player p : luchadores()) {
                if (p.distanceToSqr(m) < 2.5 * 2.5) p.hurt(this.damageSources().mobAttack(this), DANO_PALMADA);
            }
        }
        if (t >= 60) empezar(FLOTAR);
    }

    private static final UUID UUID_ONDA = new UUID(0L, 1L);

    /** Una onda que se abre por el suelo: pega a quien esté en el suelo cuando pasa (hay que saltarla). */
    private final List<double[]> ondas = new ArrayList<>();     // x, y, z, radio

    private void onda(ServerLevel nivel, Vec3 centro, int nada) {
        ondas.add(new double[]{centro.x, centro.y, centro.z, 0.5});
    }

    private void avanzarOndas(ServerLevel nivel) {
        Iterator<double[]> it = ondas.iterator();
        while (it.hasNext()) {
            double[] o = it.next();
            o[3] += 0.8;
            int puntos = (int) (o[3] * 5);
            for (int k = 0; k < puntos; k++) {
                double a = k * Math.PI * 2 / puntos;
                double x = o[0] + Math.cos(a) * o[3], z = o[2] + Math.sin(a) * o[3];
                nivel.sendParticles(ParticleTypes.SQUID_INK, x, o[1] + 0.2, z, 1, 0.05, 0.05, 0.05, 0.0);
                if (k % 3 == 0) nivel.sendParticles(rojo(1.4f), x, o[1] + 0.3, z, 1, 0, 0, 0, 0);
            }
            for (Player p : luchadores()) {
                double d = Math.sqrt(p.distanceToSqr(o[0], p.getY(), o[2]));
                if (Math.abs(d - o[3]) < 0.9 && p.onGround() && Math.abs(p.getY() - o[1]) < 2.5
                        && !golpeados.containsKey(p.getUUID())) {
                    golpeados.put(p.getUUID(), 10);
                    p.hurt(this.damageSources().mobAttack(this), DANO_ONDA);
                    Vec3 fuera = p.position().subtract(o[0], p.getY(), o[2]).normalize().scale(0.8);
                    p.setDeltaMovement(p.getDeltaMovement().add(fuera.x, 0.7, fuera.z));
                    p.hurtMarked = true;
                }
            }
            if (o[3] > 16) it.remove();
        }
    }

    private void palmada(ServerLevel nivel) {
        int t = ticksAccion;
        if (t == 24) this.playSound(SoundEvents.WARDEN_SONIC_CHARGE, 5.0f, 0.6f);
        if (t >= 24 && t < 34 && mano[0].distanceTo(mano[1]) < 3.0 && !golpeados.containsKey(UUID_ONDA)) {
            golpeados.put(UUID_ONDA, 200);
            Vec3 c = mano[0].add(mano[1]).scale(0.5);
            this.playSound(SoundEvents.ANVIL_LAND, 6.0f, 0.4f);
            this.playSound(SoundEvents.GENERIC_EXPLODE, 4.0f, 0.6f);
            nivel.sendParticles(ParticleTypes.EXPLOSION, c.x, c.y, c.z, 3, 0.5, 0.5, 0.5, 0);
            for (Player p : luchadores()) {
                if (p.distanceToSqr(c) < 3.2 * 3.2) p.hurt(this.damageSources().mobAttack(this), DANO_PALMADA);
            }
        }
        if (t >= 55) empezar(FLOTAR);
    }

    private void agarre(ServerLevel nivel) {
        int t = ticksAccion;
        Entity presa = agarrado();
        Vec3 m = mano[manoActiva];
        if (presa == null) {
            LivingEntity o = this.getTarget();
            if (t < 40 && o != null && o.distanceToSqr(m) < 2.6 * 2.6) {
                this.entityData.set(AGARRADO, o.getId());
                danoEnAgarre = 0;
                ticksAccion = 40;
                this.playSound(SoundEvents.WARDEN_ATTACK_IMPACT, 4.0f, 0.8f);
            } else if (t >= 50) {
                empezar(FLOTAR);
            }
            return;
        }
        // la lleva en la mano
        presa.teleportTo(m.x, m.y - 1.0, m.z);
        presa.setDeltaMovement(Vec3.ZERO);
        presa.resetFallDistance();
        presa.hurtMarked = true;
        if (t % 10 == 0 && presa instanceof LivingEntity viva) viva.hurt(this.damageSources().mobAttack(this), 2.0f);
        if (t >= 100) {
            // ¡fuera! la lanza lejos del altar
            Vec3 fuera = presa.position().subtract(Vec3.atCenterOf(altar));
            fuera = new Vec3(fuera.x, 0, fuera.z);
            fuera = fuera.lengthSqr() < 0.01 ? frente() : fuera.normalize();
            soltar();
            presa.setDeltaMovement(fuera.scale(2.4).add(0, 0.6, 0));
            presa.hurtMarked = true;
            this.playSound(SoundEvents.PLAYER_ATTACK_KNOCKBACK, 4.0f, 0.5f);
            empezar(FLOTAR);
        }
    }

    private void soltar() {
        this.entityData.set(AGARRADO, -1);
    }

    // =====================================================================================================
    // LA CARA (fase 3)
    // =====================================================================================================

    private void absorcion(ServerLevel nivel, List<Player> luchan) {
        int t = ticksAccion;
        Vec3 c = centroCara();
        if (t == 1) this.playSound(SoundEvents.WARDEN_SONIC_CHARGE, 8.0f, 0.4f);
        for (Player p : luchan) {
            Vec3 hacia = c.subtract(p.position());
            double d = hacia.length();
            if (d < 36 && d > 0.5) {
                p.setDeltaMovement(p.getDeltaMovement().add(hacia.normalize().scale(0.11)));
                p.hurtMarked = true;
                if (t == 2) p.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 100, 0, false, false));
            }
            if (t == 70 && d < 5) p.hurt(this.damageSources().mobAttack(this), DANO_ABSORCION);
        }
        for (int k = 0; k < 8; k++) {
            double a = this.random.nextDouble() * Math.PI * 2, r = 6 + this.random.nextDouble() * 10;
            Vec3 desde = c.add(Math.cos(a) * r, (this.random.nextDouble() - 0.5) * 8, Math.sin(a) * r);
            Vec3 v = c.subtract(desde).scale(0.09);
            nivel.sendParticles(ParticleTypes.REVERSE_PORTAL, desde.x, desde.y, desde.z, 0, v.x, v.y, v.z, 1.0);
        }
        if (t >= 80) empezar(FLOTAR);
    }

    private void esquirlas(ServerLevel nivel, List<Player> luchan) {
        int t = ticksAccion;
        if (t == 1) this.playSound(SoundEvents.GLASS_BREAK, 10.0f, 0.3f);
        if (t % 20 == 5 && t < 70) {
            for (Player p : luchan) {
                for (int k = 0; k < 3; k++) {
                    double x = p.getX() + (this.random.nextDouble() - 0.5) * 10, z = p.getZ() + (this.random.nextDouble() - 0.5) * 10;
                    EsquirlaCielo e = new EsquirlaCielo(nivel, this, x, p.getY() + 22 + this.random.nextDouble() * 6, z);
                    e.setDeltaMovement((this.random.nextDouble() - 0.5) * 0.1, -0.4, (this.random.nextDouble() - 0.5) * 0.1);
                    nivel.addFreshEntity(e);
                }
            }
        }
        if (t >= 80) empezar(FLOTAR);
    }

    private void rayo(ServerLevel nivel) {
        int t = ticksAccion;
        if (t == 1) this.playSound(SoundEvents.BEACON_ACTIVATE, 10.0f, 0.4f);
        if (t < 15) {                                     // carga: los ojos se encienden
            Vec3 o = ojos();
            nivel.sendParticles(rojo(2.5f), o.x, o.y, o.z, 6, 0.8, 0.3, 0.4, 0);
            return;
        }
        double p = Math.min(1.0, (t - 15) / 55.0);
        Vec3 punto = rayoDesde.lerp(rayoHasta, p);
        punto = new Vec3(punto.x, suelo(punto) + 0.1, punto.z);
        Vec3 o = ojos();
        Vec3 dir = punto.subtract(o);
        double largo = dir.length();
        int pasos = (int) (largo * 2);
        for (int k = 0; k <= pasos; k++) {
            Vec3 q = o.add(dir.scale(k / (double) pasos));
            nivel.sendParticles(rojo(2.2f), q.x, q.y, q.z, 1, 0.05, 0.05, 0.05, 0);
            if (k % 4 == 0) nivel.sendParticles(ParticleTypes.SQUID_INK, q.x, q.y, q.z, 1, 0.05, 0.05, 0.05, 0);
        }
        nivel.sendParticles(ParticleTypes.LAVA, punto.x, punto.y, punto.z, 2, 0.4, 0.1, 0.4, 0);
        if (t % 4 == 0) {
            for (Player j : luchadores()) {
                if (distanciaASegmento(j.position().add(0, 0.9, 0), o, punto) < 1.4) {
                    j.hurt(this.damageSources().indirectMagic(this, this), DANO_RAYO);
                    j.addEffect(new MobEffectInstance(MobEffects.WITHER, 40, 1));
                }
            }
        }
        if (t >= 75) empezar(FLOTAR);
    }

    private static double distanciaASegmento(Vec3 p, Vec3 a, Vec3 b) {
        Vec3 ab = b.subtract(a);
        double t = Mth.clamp(p.subtract(a).dot(ab) / ab.lengthSqr(), 0, 1);
        return p.distanceTo(a.add(ab.scale(t)));
    }

    private void invocarAyuda(ServerLevel nivel, List<Player> luchan) {
        if (ticksAccion == 1) {
            this.playSound(SoundEvents.EVOKER_PREPARE_SUMMON, 8.0f, 0.5f);
            int cerca = nivel.getEntitiesOfClass(Mob.class, this.getBoundingBox().inflate(40),
                    m -> m instanceof com.lucarita.yonga.modulos.fe.mobs.Hada || m instanceof com.lucarita.yonga.modulos.fe.mobs.Gargola).size();
            if (cerca < 6 && !luchan.isEmpty()) {
                for (int k = 0; k < 3; k++) {
                    Player p = luchan.get(this.random.nextInt(luchan.size()));
                    Mob ayuda = k == 2 ? ModuloFe.GARGOLA.get().create(nivel) : ModuloFe.HADA_OSCURA.get().create(nivel);
                    if (ayuda == null) continue;
                    Vec3 donde = p.position().add((this.random.nextDouble() - 0.5) * 8, 4, (this.random.nextDouble() - 0.5) * 8);
                    ayuda.moveTo(donde.x, donde.y, donde.z, this.random.nextFloat() * 360, 0);
                    ayuda.setTarget(p);
                    nivel.addFreshEntity(ayuda);
                    nivel.sendParticles(ParticleTypes.SQUID_INK, donde.x, donde.y, donde.z, 30, 0.5, 0.8, 0.5, 0.05);
                }
            }
        }
        if (ticksAccion >= 30) empezar(FLOTAR);
    }

    // =====================================================================================================
    // LAS RELIQUIAS (fase 1): cada una ataca con el poder de su jefe
    // =====================================================================================================

    private void reliquias(ServerLevel nivel, List<Player> luchan) {
        int vivas = reliquiasVivas();
        for (int i = 0; i < RELIQUIAS; i++) {
            if (!reliquiaViva(i)) continue;
            Vec3 r = posReliquia(i, 0);
            if (this.tickCount % 3 == 0) {
                nivel.sendParticles(i == 1 ? ParticleTypes.FLAME : i == 3 ? ParticleTypes.SQUID_INK
                        : i == 4 ? ParticleTypes.SOUL : i == 5 ? ParticleTypes.DRAGON_BREATH : ParticleTypes.END_ROD,
                        r.x, r.y, r.z, 1, 0.3, 0.3, 0.3, 0.01);
            }
            if (--esperaReliquia[i] > 0) continue;
            esperaReliquia[i] = (int) ((110 + this.random.nextInt(60)) * (0.45 + 0.55 * vivas / (double) RELIQUIAS));
            if (luchan.isEmpty()) continue;
            Player p = luchan.get(this.random.nextInt(luchan.size()));
            switch (i) {
                case 0 -> viento(nivel, r, p);
                case 1 -> lluviaFuego(nivel, p);
                case 2 -> momias(nivel, p);
                case 3 -> erupciones.add(new Erupcion(p.position(), nivel.getGameTime() + 25));
                case 4 -> calavera(nivel, r, p);
                default -> aliento(nivel, r, p);
            }
        }
    }

    /** Pluma celestial: una ráfaga de viento que te empuja lejos. */
    private void viento(ServerLevel nivel, Vec3 desde, Player p) {
        Vec3 dir = p.position().subtract(desde).normalize();
        for (int k = 0; k < 20; k++) {
            Vec3 q = desde.add(dir.scale(k * 1.2));
            nivel.sendParticles(ParticleTypes.CLOUD, q.x, q.y, q.z, 2, 0.3, 0.3, 0.3, 0.02);
        }
        p.setDeltaMovement(p.getDeltaMovement().add(dir.x * 2.0, 0.55, dir.z * 2.0));
        p.hurtMarked = true;
        nivel.playSound(null, p.blockPosition(), SoundEvents.PHANTOM_FLAP, net.minecraft.sounds.SoundSource.HOSTILE, 3.0f, 0.5f);
    }

    /** Corazón de brasas: llueve fuego alrededor. */
    private void lluviaFuego(ServerLevel nivel, Player p) {
        for (int k = 0; k < 7; k++) {
            double x = p.getX() + (this.random.nextDouble() - 0.5) * 9, z = p.getZ() + (this.random.nextDouble() - 0.5) * 9;
            SmallFireball bola = new SmallFireball(nivel, this, 0, -1, 0);
            bola.setPos(x, p.getY() + 18 + this.random.nextDouble() * 4, z);
            nivel.addFreshEntity(bola);
        }
        nivel.playSound(null, p.blockPosition(), SoundEvents.BLAZE_SHOOT, net.minecraft.sounds.SoundSource.HOSTILE, 3.0f, 0.6f);
    }

    /** Sello de oro: salen de la arena dos momias del desierto. */
    private void momias(ServerLevel nivel, Player p) {
        int hay = nivel.getEntitiesOfClass(net.minecraft.world.entity.monster.Husk.class, this.getBoundingBox().inflate(48)).size();
        if (hay >= 6) return;
        for (int k = 0; k < 2; k++) {
            var momia = EntityType.HUSK.create(nivel);
            if (momia == null) continue;
            double x = p.getX() + (this.random.nextDouble() - 0.5) * 8, z = p.getZ() + (this.random.nextDouble() - 0.5) * 8;
            double y = nivel.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Mth.floor(x), Mth.floor(z));
            momia.moveTo(x, y, z, this.random.nextFloat() * 360, 0);
            momia.setTarget(p);
            nivel.addFreshEntity(momia);
            nivel.sendParticles(new net.minecraft.core.particles.BlockParticleOption(ParticleTypes.BLOCK,
                    net.minecraft.world.level.block.Blocks.SAND.defaultBlockState()), x, y + 0.5, z, 40, 0.4, 0.6, 0.4, 0.1);
        }
    }

    /** Perla negra: un tentáculo de tinta brota del suelo donde estabas (aviso de un segundo). */
    private void erupciones(ServerLevel nivel) {
        long ahora = nivel.getGameTime();
        Iterator<Erupcion> it = erupciones.iterator();
        while (it.hasNext()) {
            Erupcion e = it.next();
            Vec3 d = e.donde();
            if (ahora < e.cuando()) {
                nivel.sendParticles(ParticleTypes.SQUID_INK, d.x, d.y + 0.1, d.z, 4, 0.7, 0.05, 0.7, 0.0);
                continue;
            }
            for (int k = 0; k < 14; k++) {
                nivel.sendParticles(ParticleTypes.SQUID_INK, d.x, d.y + k * 0.4, d.z, 6, 0.3, 0.1, 0.3, 0.02);
            }
            nivel.playSound(null, d.x, d.y, d.z, SoundEvents.ELDER_GUARDIAN_HURT, net.minecraft.sounds.SoundSource.HOSTILE, 3.0f, 0.5f);
            for (Player p : luchadores()) {
                if (p.distanceToSqr(d) < 2.2 * 2.2) {
                    p.hurt(this.damageSources().mobAttack(this), 7.0f);
                    p.setDeltaMovement(p.getDeltaMovement().add(0, 1.2, 0));
                    p.hurtMarked = true;
                    p.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 60, 0));
                }
            }
            it.remove();
        }
        if (!ondas.isEmpty()) avanzarOndas(nivel);
    }

    /** Estrella del Wither: calaveras del Wither (alguna azul). */
    private void calavera(ServerLevel nivel, Vec3 desde, Player p) {
        Vec3 dir = p.position().add(0, 1, 0).subtract(desde);
        WitherSkull calavera = new WitherSkull(nivel, this, dir.x, dir.y, dir.z);
        calavera.setPos(desde.x, desde.y, desde.z);
        if (this.random.nextFloat() < 0.15f) calavera.setDangerous(true);
        nivel.addFreshEntity(calavera);
        nivel.playSound(null, BlockPos.containing(desde), SoundEvents.WITHER_SHOOT, net.minecraft.sounds.SoundSource.HOSTILE, 3.0f, 0.8f);
    }

    /** Aliento de dragón: una bola de la dragona que deja su nube al estallar. */
    private void aliento(ServerLevel nivel, Vec3 desde, Player p) {
        Vec3 dir = p.position().subtract(desde);
        DragonFireball bola = new DragonFireball(nivel, this, dir.x, dir.y, dir.z);
        bola.setPos(desde.x, desde.y, desde.z);
        nivel.addFreshEntity(bola);
        nivel.playSound(null, BlockPos.containing(desde), SoundEvents.ENDER_DRAGON_SHOOT, net.minecraft.sounds.SoundSource.HOSTILE, 3.0f, 0.8f);
    }

    // =====================================================================================================
    // DAÑO
    // =====================================================================================================

    public boolean hurtParte(AnversoParte parte, DamageSource fuente, float cantidad) {
        if (!parteViva(parte) || fuente.getEntity() == this || fuente.getEntity() instanceof Anverso) return false;
        if (fuente.is(DamageTypeTags.IS_FALL) || fuente.is(DamageTypeTags.IS_FIRE) || fuente.is(DamageTypeTags.IS_EXPLOSION)) return false;
        if (!(this.level() instanceof ServerLevel nivel)) return true;
        Vec3 p = parte.position().add(0, parte.getBbHeight() * 0.5, 0);
        if (parte.tipo == AnversoParte.RELIQUIA) {
            // a las reliquias SÍ se les puede disparar
            int i = parte.indice;
            vidaReliquia[i] -= cantidad;
            nivel.sendParticles(ParticleTypes.CRIT, p.x, p.y, p.z, 10, 0.4, 0.4, 0.4, 0.2);
            this.playSound(SoundEvents.AMETHYST_BLOCK_HIT, 3.0f, 0.6f);
            if (vidaReliquia[i] <= 0) {
                this.entityData.set(VIVAS, this.entityData.get(VIVAS) & ~(1 << i));
                nivel.sendParticles(ParticleTypes.EXPLOSION, p.x, p.y, p.z, 2, 0.3, 0.3, 0.3, 0);
                nivel.sendParticles(ParticleTypes.END_ROD, p.x, p.y, p.z, 40, 0.2, 0.2, 0.2, 0.3);
                this.playSound(SoundEvents.AMETHYST_BLOCK_BREAK, 6.0f, 0.5f);
                this.playSound(SoundEvents.WITHER_HURT, 4.0f, 0.5f);
                if (reliquiasVivas() == 0) {
                    // sin reliquias: baja y ya se le puede pegar
                    this.entityData.set(FASE, 2);
                    barra.setColor(BossEvent.BossBarColor.PINK);
                    soltar();
                    empezar(RUGIDO);
                }
            }
            return true;
        }
        if (Jefe.esFlecha(fuente)) return false;                   // las manos son piedra: la flecha rebota
        int i = parte.indice;
        vidaMano[i] -= cantidad;
        nivel.sendParticles(rojo(1.5f), p.x, p.y, p.z, 10, 0.8, 0.4, 0.8, 0);
        this.playSound(SoundEvents.STONE_HIT, 3.0f, 0.5f);
        if (accion() == AGARRE && manoActiva == i && agarrado() != null) {
            danoEnAgarre += cantidad;
            if (danoEnAgarre >= 10.0f) {                            // le has pegado lo bastante: te suelta
                soltar();
                empezar(FLOTAR);
            }
        }
        if (vidaMano[i] <= 0) {
            this.entityData.set(ROTAS, this.entityData.get(ROTAS) | (1 << i));
            if (manoActiva == i) {
                soltar();
                empezar(FLOTAR);
            }
            nivel.sendParticles(new net.minecraft.core.particles.BlockParticleOption(ParticleTypes.BLOCK,
                    net.minecraft.world.level.block.Blocks.BLACKSTONE.defaultBlockState()), p.x, p.y, p.z, 120, 1.2, 0.6, 1.2, 0.2);
            this.playSound(SoundEvents.GENERIC_EXPLODE, 5.0f, 0.5f);
            this.playSound(SoundEvents.WITHER_HURT, 6.0f, 0.4f);
        }
        return true;
    }

    @Override
    public boolean hurt(DamageSource fuente, float cantidad) {
        if (fuente.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return super.hurt(fuente, cantidad);
        if (fuente.getEntity() == this || fuente.getEntity() instanceof Anverso) return false;
        if (fuente.is(DamageTypeTags.IS_FALL) || fuente.is(DamageTypeTags.IS_FIRE) || fuente.is(DamageTypeTags.IS_DROWNING)
                || fuente.is(DamageTypeTags.IS_EXPLOSION)) return false;
        if (Jefe.esFlecha(fuente)) return false;
        if (accion() == INTRO || accion() == RUGIDO || fase() == 1) {
            if (!this.level().isClientSide && fuente.getEntity() instanceof Player) this.playSound(SoundEvents.SHIELD_BLOCK, 2.0f, 0.4f);
            return false;
        }
        return super.hurt(fuente, cantidad);
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void pushEntities() {
    }

    @Override
    public boolean removeWhenFarAway(double distancia) {
        return false;
    }

    @Override
    public boolean canChangeDimensions() {
        return false;
    }

    @Override
    public boolean canBeAffected(MobEffectInstance efecto) {
        return false;
    }

    @Override
    public boolean causeFallDamage(float distancia, float multiplicador, DamageSource fuente) {
        return false;
    }

    // =====================================================================================================
    // MUERTE: se rompe en pedazos y la grieta se cierra
    // =====================================================================================================

    @Override
    protected void tickDeath() {
        ++this.deathTime;
        soltar();
        if (this.level() instanceof ServerLevel nivel) {
            moverManos();
            Vec3 c = centroCara();
            nivel.sendParticles(ParticleTypes.SQUID_INK, c.x, c.y, c.z, 20, 2.5, 3, 2.5, 0.05);
            nivel.sendParticles(rojo(2.0f), c.x, c.y, c.z, 10, 2.5, 3, 2.5, 0);
            if (this.deathTime == 1) {
                this.playSound(SoundEvents.WITHER_DEATH, 16.0f, 0.4f);
            }
            if (this.deathTime % 10 == 0) {
                double x = c.x + (this.random.nextDouble() - 0.5) * 5, y = c.y + (this.random.nextDouble() - 0.5) * 6,
                        z = c.z + (this.random.nextDouble() - 0.5) * 5;
                nivel.sendParticles(ParticleTypes.EXPLOSION, x, y, z, 1, 0, 0, 0, 0);
                nivel.sendParticles(new net.minecraft.core.particles.BlockParticleOption(ParticleTypes.BLOCK,
                        net.minecraft.world.level.block.Blocks.BLACKSTONE.defaultBlockState()), x, y, z, 60, 1, 1, 1, 0.2);
                this.playSound(SoundEvents.GENERIC_EXPLODE, 4.0f, 0.4f + this.random.nextFloat() * 0.2f);
            }
            if (this.deathTime == 100) this.playSound(SoundEvents.ENDER_DRAGON_DEATH, 16.0f, 0.6f);
            if (this.deathTime >= TICKS_MUERTE && !this.isRemoved()) {
                nivel.sendParticles(ParticleTypes.EXPLOSION_EMITTER, c.x, c.y, c.z, 4, 2, 2, 2, 0);
                nivel.sendParticles(ParticleTypes.END_ROD, c.x, c.y, c.z, 300, 3, 3, 3, 0.4);
                this.playSound(SoundEvents.GENERIC_EXPLODE, 16.0f, 0.5f);
                nivel.setWeatherParameters(6000, 0, false, false);       // vuelve la luz
                this.dropExperience();
                this.remove(RemovalReason.KILLED);
            }
        }
    }

    @Override
    public boolean isAlwaysExperienceDropper() {
        return true;
    }

    @Override
    public void startSeenByPlayer(ServerPlayer jugador) {
        super.startSeenByPlayer(jugador);
        barra.addPlayer(jugador);
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer jugador) {
        super.stopSeenByPlayer(jugador);
        barra.removePlayer(jugador);
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource fuente) {
        return SoundEvents.WITHER_HURT;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.WARDEN_HEARTBEAT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return null;
    }

    @Override
    protected float getSoundVolume() {
        return 8.0f;
    }

    @Override
    public float getVoicePitch() {
        return 0.4f;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag datos) {
        super.addAdditionalSaveData(datos);
        datos.putLong("Altar", altar.asLong());
        datos.putInt("Fase", fase());
        datos.putInt("Vivas", this.entityData.get(VIVAS));
        datos.putInt("Rotas", this.entityData.get(ROTAS));
        datos.putFloat("Multiplicador", multiplicadorPartes);
        for (int i = 0; i < RELIQUIAS; i++) datos.putFloat("VidaReliquia" + i, vidaReliquia[i]);
        datos.putFloat("VidaManoI", vidaMano[0]);
        datos.putFloat("VidaManoD", vidaMano[1]);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag datos) {
        super.readAdditionalSaveData(datos);
        altar = BlockPos.of(datos.getLong("Altar"));
        this.entityData.set(FASE, Math.max(1, datos.getInt("Fase")));
        if (datos.contains("Vivas")) this.entityData.set(VIVAS, datos.getInt("Vivas"));
        this.entityData.set(ROTAS, datos.getInt("Rotas"));
        multiplicadorPartes = datos.contains("Multiplicador") ? datos.getFloat("Multiplicador") : 1.0f;
        for (int i = 0; i < RELIQUIAS; i++) {
            if (datos.contains("VidaReliquia" + i)) vidaReliquia[i] = datos.getFloat("VidaReliquia" + i);
        }
        if (datos.contains("VidaManoI")) vidaMano[0] = datos.getFloat("VidaManoI");
        if (datos.contains("VidaManoD")) vidaMano[1] = datos.getFloat("VidaManoD");
        // cargado de un guardado: ya no hay intro
        this.setInvulnerable(false);
        if (fase() == 1 && this.entityData.get(VIVAS) == 0) this.entityData.set(FASE, 2);
        empezar(FLOTAR);
    }
}
