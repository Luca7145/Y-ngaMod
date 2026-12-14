package com.lucarita.yonga.modulos.fe.mobs;

import com.lucarita.yonga.modulos.fe.ModuloFe;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.entity.PartEntity;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * TÁLASA, LA MAREA NEGRA: cuarto jefe, de fe oscura (como jefe, ataca a cualquiera). Un ser con forma de pulpo enorme,
 * hecho de agua negra, que vive en el fondo del mar. Se invoca con un ritual bajo el agua (RitualTalasa).
 *
 * LA ZONA DE TÁLASA: una esfera de 32 bloques alrededor del altar. Dentro, quien esté en el agua respira, ve y nada
 * rápido (como con un conducto). Quien salga del agua dentro de la zona (a la superficie, a una barca, a un islote)
 * no se libra: un tentáculo sale a por él y lo vuelve a meter (y si va en barca, se la vuelca). Quien se va de la
 * zona deja de pelear; quien llega se une. Si en 30 s no queda nadie, se hunde y se va (hay que repetir el ritual).
 *
 * LOS TENTÁCULOS: seis, larguísimos. La cabeza NO recibe daño mientras le quede alguno: hay que cortarlos (cada uno
 * tiene su vida). Un tentáculo cortado vuelve a crecer a los 30 s (20 en la fase 2). Con los seis cortados, la cabeza
 * queda EXPUESTA 8 s: es el momento de pegarle. Después le crecen todos de golpe.
 *
 * ATAQUES (de uno en uno, al azar, a quien toque de los que pelean):
 *  - LATIGAZO: echa un tentáculo atrás y lo descarga barriendo por donde estás. Pega fuerte y lanza.
 *  - AGARRE: estira un tentáculo hasta ti; si te pilla, te arrastra hacia su boca (muerde al llegar). Si cortas ese
 *    tentáculo, te suelta.
 *  - REMOLINO: gira con todos los tentáculos alrededor: te atrae hacia ella y los tentáculos golpean al pasar.
 *  - HÉLICE: pliega los tentáculos hacia atrás, los hace girar como una hélice y sale disparada hacia ti en línea
 *    recta, embistiendo todo lo que pilla.
 *  FASE 2 (a media vida), además:
 *  - TINTA: suelta una nube de tinta que ciega a quien esté cerca y se queda un rato flotando.
 *  - CRÍAS: suelta un banco de muerdeolas.
 */
public class Talasa extends Mob implements MobFe, Jefe {

    // ---- Ajustes ----
    public static final double VIDA = 220.0;
    public static final int TENTACULOS = 6, TRAMOS = 7;
    public static final double LARGO = 10.0;                     // largo de cada tentáculo
    public static final double ZONA = 32.0;
    private static final float VIDA_TENTACULO = 24.0f;
    private static final int REBROTE = 600, REBROTE_FASE2 = 400;
    private static final int TICKS_EXPUESTA = 160;
    private static final int TICKS_INTRO = 120;
    private static final int SIN_NADIE = 600;

    private static final float DANO_LATIGAZO = 9.0f, DANO_HELICE = 14.0f, DANO_REMOLINO = 5.0f, DANO_MORDISCO = 10.0f;

    // Acciones
    public static final int INTRO = 0, NADAR = 1, LATIGAZO = 2, AGARRE = 3, REMOLINO = 4, HELICE = 5, TINTA = 6,
            CRIAS = 7, EXPUESTA = 8, RUGIDO = 9;
    private static final int PESO_LATIGAZO = 4, PESO_AGARRE = 3, PESO_REMOLINO = 2, PESO_HELICE = 3, PESO_TINTA = 2, PESO_CRIAS = 1;

    private static final EntityDataAccessor<Integer> ACCION = SynchedEntityData.defineId(Talasa.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> CORTADOS = SynchedEntityData.defineId(Talasa.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> TENTACULO = SynchedEntityData.defineId(Talasa.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> OBJETIVO = SynchedEntityData.defineId(Talasa.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> AGARRADO = SynchedEntityData.defineId(Talasa.class, EntityDataSerializers.INT);

    private final TalasaParte[] partes = new TalasaParte[TENTACULOS * TRAMOS];
    private final Vec3[] puntas = new Vec3[TENTACULOS];           // dónde está ahora la punta de cada tentáculo
    private final float[] vidaTentaculo = new float[TENTACULOS];
    private final int[] rebrote = new int[TENTACULOS];
    private final Map<UUID, Integer> golpeados = new HashMap<>(); // a quién ya ha golpeado en esta acción (tick)

    private BlockPos altar = BlockPos.ZERO;
    private double superficie = Double.NaN;
    private int ticksAccion, fase = 1, sinNadie, duracionNado;
    private double anguloNado;
    private Vec3 embestida = Vec3.ZERO;
    private AABB cajaVisible;
    public int inicioAccionCliente;

    private final ServerBossEvent barra = new ServerBossEvent(Component.translatable("entity.yonga.talasa"),
            BossEvent.BossBarColor.BLUE, BossEvent.BossBarOverlay.NOTCHED_10);

    public Talasa(EntityType<? extends Talasa> tipo, Level nivel) {
        super(tipo, nivel);
        for (int t = 0; t < TENTACULOS; t++) {
            for (int k = 0; k < TRAMOS; k++) {
                float ancho = (float) Mth.lerp(k / (double) (TRAMOS - 1), 1.3, 0.55);
                partes[t * TRAMOS + k] = new TalasaParte(this, t, k, ancho);
            }
            vidaTentaculo[t] = VIDA_TENTACULO;
        }
        this.setId(this.getId());
        this.setNoGravity(true);
        this.noPhysics = true;
        this.xpReward = 700;
        this.setPersistenceRequired();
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
                .add(Attributes.ARMOR, 6.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0)
                .add(Attributes.FOLLOW_RANGE, 64.0);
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
        return objetivo instanceof Player p && !p.isCreative() && !p.isSpectator() && enZona(p);
    }

    public int accion() {
        return this.entityData.get(ACCION);
    }

    public boolean cortado(int tentaculo) {
        return (this.entityData.get(CORTADOS) & (1 << tentaculo)) != 0;
    }

    public TalasaParte[] partes() {
        return partes;
    }

    public int tentaculoActivo() {
        return this.entityData.get(TENTACULO);
    }

    /** Ticks desde que empezó la acción actual (en el servidor, el contador; en el cliente, desde que la recibió). */
    public int ticksAccion() {
        return this.level().isClientSide ? this.tickCount - inicioAccionCliente : ticksAccion;
    }

    public void invocar(BlockPos altar) {
        this.altar = altar;
        empezar(INTRO);
        this.setHealth(1.0f);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(ACCION, NADAR);
        this.entityData.define(CORTADOS, 0);
        this.entityData.define(TENTACULO, 0);
        this.entityData.define(OBJETIVO, -1);
        this.entityData.define(AGARRADO, -1);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> dato) {
        super.onSyncedDataUpdated(dato);
        if (ACCION.equals(dato)) this.inicioAccionCliente = this.tickCount;
    }

    @Override
    public boolean isMultipartEntity() {
        return true;
    }

    @Override
    public PartEntity<?>[] getParts() {
        return partes;
    }

    // =====================================================================================================
    // LOS TENTÁCULOS (se calculan igual en el servidor y en el cliente)
    // =====================================================================================================

    public Vec3 centro() {
        return this.position().add(0, this.getBbHeight() * 0.5, 0);
    }

    /** Hacia dónde mira (y hacia dónde embiste). */
    public Vec3 frente() {
        return Vec3.directionFromRotation(this.getXRot(), this.getYRot());
    }

    private Vec3 haciaFuera(int t) {
        double a = Math.toRadians(this.getYRot()) + t * (Math.PI * 2 / TENTACULOS);
        return new Vec3(-Math.sin(a), 0, Math.cos(a));
    }

    public Vec3 raiz(int t) {
        return centro().add(haciaFuera(t).scale(1.2)).add(0, -1.1, 0);
    }

    @org.jetbrains.annotations.Nullable
    private Entity entidad(EntityDataAccessor<Integer> dato) {
        int id = this.entityData.get(dato);
        return id < 0 ? null : this.level().getEntity(id);
    }

    /** Dónde quiere tener ahora la punta del tentáculo t, según lo que esté haciendo. */
    private Vec3 puntaDeseada(int t) {
        float edad = this.tickCount;
        int accion = accion(), k = ticksAccion();
        Vec3 c = centro(), fuera = haciaFuera(t);
        Vec3 reposo = raiz(t).add(fuera.scale(LARGO * 0.65)).add(0, -LARGO * 0.35, 0)
                .add(0, Mth.sin(edad * 0.05f + t) * 1.5, 0).add(fuera.yRot(1.57f).scale(Mth.cos(edad * 0.04f + t * 2) * 1.2));
        Entity objetivo = entidad(OBJETIVO);
        switch (accion) {
            case LATIGAZO -> {
                if (t != tentaculoActivo() || objetivo == null) return reposo;
                Vec3 o = objetivo.position().add(0, objetivo.getBbHeight() * 0.5, 0);
                Vec3 atras = raiz(t).add(o.subtract(c).normalize().scale(-4)).add(0, 6, 0);
                if (k < 14) return atras;
                if (k < 24) {
                    float p = (k - 14) / 10f;
                    Vec3 lado = o.subtract(c).normalize().yRot(1.57f).scale(5);
                    return o.add(lado.scale(1 - 2 * p)).add(o.subtract(c).normalize().scale(1.5));
                }
                return reposo;
            }
            case AGARRE -> {
                if (t != tentaculoActivo()) return reposo;
                Entity agarrado = entidad(AGARRADO);
                if (agarrado != null) {
                    float p = Math.min(1f, (k - 16) / 50f);
                    Vec3 boca = c.add(0, -1.6, 0).add(frente().scale(1.5));
                    Vec3 desde = raiz(t).add(agarrado.position().subtract(raiz(t)).normalize().scale(LARGO));
                    return desde.lerp(boca, p);
                }
                if (objetivo == null) return reposo;
                Vec3 o = objetivo.position().add(0, objetivo.getBbHeight() * 0.5, 0);
                Vec3 lejos = raiz(t).add(o.subtract(raiz(t)).normalize().scale(Math.min(LARGO * 1.3, o.distanceTo(raiz(t)))));
                return k < 16 ? reposo.lerp(lejos, k / 16f) : (k < 28 ? lejos : reposo);
            }
            case REMOLINO -> {
                double a = t * (Math.PI * 2 / TENTACULOS) + k * 0.28;
                return c.add(Math.cos(a) * LARGO * 0.95, -1 + Mth.sin(k * 0.3f + t) * 1.2, Math.sin(a) * LARGO * 0.95);
            }
            case HELICE -> {
                Vec3 d = frente();
                Vec3 ladoA = d.cross(new Vec3(0, 1, 0));
                if (ladoA.lengthSqr() < 1.0E-3) ladoA = new Vec3(1, 0, 0);
                ladoA = ladoA.normalize();
                Vec3 ladoB = d.cross(ladoA).normalize();
                double giro = k < 20 ? k * 0.15 : 3.0 + (k - 20) * 0.9;     // cada vez más rápido
                double a = t * (Math.PI * 2 / TENTACULOS) + giro;
                double radio = k < 20 ? 3.5 : 2.4;
                return c.subtract(d.scale(LARGO * 0.75)).add(ladoA.scale(Math.cos(a) * radio)).add(ladoB.scale(Math.sin(a) * radio));
            }
            case EXPUESTA -> {
                return raiz(t).add(0, -1, 0);
            }
            case TINTA, RUGIDO -> {
                // se encoge: los tentáculos se recogen hacia el cuerpo y tiemblan
                return raiz(t).add(fuera.scale(LARGO * 0.4)).add(0, -2 + Mth.sin(edad * 0.9f + t) * 0.6, 0);
            }
            default -> {
                return reposo;
            }
        }
    }

    /** Coloca los tramos de cada tentáculo sobre una curva de la raíz a la punta, con un ondular suave. */
    private void colocarTentaculos() {
        float edad = this.tickCount;
        AABB caja = this.getBoundingBox();
        boolean rapido = accion() == HELICE || accion() == REMOLINO || (accion() == LATIGAZO && ticksAccion() >= 14 && ticksAccion() < 24);
        for (int t = 0; t < TENTACULOS; t++) {
            Vec3 deseada = puntaDeseada(t);
            puntas[t] = puntas[t] == null ? deseada : puntas[t].lerp(deseada, rapido ? 0.6 : 0.18);
            Vec3 r = raiz(t), p = puntas[t];
            Vec3 control = r.add(p.subtract(r).scale(0.4)).add(haciaFuera(t).scale(2.0)).add(0, 1.0, 0);
            Vec3 perp = p.subtract(r).cross(new Vec3(0, 1, 0));
            perp = perp.lengthSqr() < 1.0E-4 ? Vec3.ZERO : perp.normalize();
            boolean fuera = cortado(t);
            for (int k = 0; k < TRAMOS; k++) {
                TalasaParte parte = partes[t * TRAMOS + k];
                double s = (k + 1) / (double) TRAMOS;
                Vec3 punto;
                if (fuera) {
                    punto = r;                                    // cortado: todo recogido en el muñón
                } else {
                    punto = r.scale((1 - s) * (1 - s)).add(control.scale(2 * (1 - s) * s)).add(p.scale(s * s))
                            .add(perp.scale(Mth.sin(edad * 0.15f + (float) s * 4f + t) * 0.45 * s));
                }
                parte.xo = parte.getX();
                parte.yo = parte.getY();
                parte.zo = parte.getZ();
                parte.xOld = parte.getX();
                parte.yOld = parte.getY();
                parte.zOld = parte.getZ();
                parte.setPos(punto.x, punto.y - parte.getBbHeight() * 0.5, punto.z);
                caja = caja.minmax(parte.getBoundingBox());
            }
        }
        cajaVisible = caja.inflate(2.0);
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return cajaVisible != null ? cajaVisible : this.getBoundingBox().inflate(14.0);
    }

    @Override
    public void tick() {
        super.tick();
        colocarTentaculos();
    }

    // =====================================================================================================
    // CEREBRO
    // =====================================================================================================

    private boolean enZona(Entity e) {
        return !altar.equals(BlockPos.ZERO) && e.distanceToSqr(Vec3.atCenterOf(altar)) < ZONA * ZONA;
    }

    private List<Player> luchadores() {
        return this.level().getEntitiesOfClass(Player.class, new AABB(altar).inflate(ZONA),
                p -> p.isAlive() && !p.isCreative() && !p.isSpectator() && enZona(p));
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        ticksAccion++;
        if (!(this.level() instanceof ServerLevel nivel)) return;
        if (altar.equals(BlockPos.ZERO)) altar = this.blockPosition().below(4);
        if (Double.isNaN(superficie)) superficie = buscarSuperficie();
        barra.setProgress(this.getHealth() / this.getMaxHealth());
        golpeados.replaceAll((u, n) -> n - 1);
        golpeados.values().removeIf(n -> n <= 0);

        List<Player> luchan = luchadores();
        zona(nivel, luchan);
        if (accion() == INTRO) {
            intro(nivel);
            return;
        }
        // Sin nadie en la zona: se hunde y se va
        if (luchan.isEmpty()) {
            if (++sinNadie > SIN_NADIE) {
                nivel.sendParticles(ParticleTypes.SQUID_INK, getX(), getY() + 1, getZ(), 200, 3, 2, 3, 0.05);
                this.playSound(SoundEvents.ELDER_GUARDIAN_AMBIENT, 6.0f, 0.5f);
                this.discard();
            }
        } else {
            sinNadie = 0;
        }
        if (this.tickCount % 100 == 0) Jefe.escalarVida(this, ZONA);
        if (fase == 1 && this.getHealth() < this.getMaxHealth() * 0.5f) {
            fase = 2;
            barra.setColor(BossEvent.BossBarColor.PURPLE);
            empezar(RUGIDO);
        }
        rebrotar();

        Player objetivo = this.getTarget() instanceof Player p && luchan.contains(p) ? p : null;
        if (objetivo == null && !luchan.isEmpty()) {
            objetivo = luchan.get(this.random.nextInt(luchan.size()));
            this.setTarget(objetivo);
        }
        // ¿Alguien fuera del agua dentro de la zona? Va a por él (le saca el agarre)
        if (accion() == NADAR) {
            for (Player p : luchan) {
                if (fueraDelAgua(p) && ticksAccion > 20) {
                    int t = tentaculoLibre(p.position());
                    if (t >= 0) {
                        this.setTarget(p);
                        objetivo = p;
                        if (p.getVehicle() instanceof Boat barca) volcar(nivel, p, barca);
                        empezarAgarre(t, p);
                    }
                    break;
                }
            }
        }

        switch (accion()) {
            case NADAR -> nadar(objetivo);
            case LATIGAZO -> latigazo(nivel);
            case AGARRE -> agarre(nivel, objetivo);
            case REMOLINO -> remolino(nivel, luchan);
            case HELICE -> helice(nivel, objetivo);
            case TINTA -> tinta(nivel, luchan);
            case CRIAS -> crias(nivel);
            case EXPUESTA -> expuesta(nivel);
            case RUGIDO -> rugido(nivel);
            default -> empezarNado();
        }
        mantenerEnElAgua();
        orientar(objetivo);
    }

    /** La zona: a los que están dentro y en el agua, aliento, vista y nado (como un conducto). */
    private void zona(ServerLevel nivel, List<Player> luchan) {
        if (this.tickCount % 20 != 0) return;
        for (Player p : luchan) {
            if (!p.isInWater()) continue;
            p.addEffect(new MobEffectInstance(MobEffects.WATER_BREATHING, 60, 0, true, false, true));
            p.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 260, 0, true, false, true));
            p.addEffect(new MobEffectInstance(MobEffects.DOLPHINS_GRACE, 60, 0, true, false, true));
        }
        // la zona se ve: burbujas oscuras subiendo del altar
        nivel.sendParticles(ParticleTypes.BUBBLE_COLUMN_UP, altar.getX() + 0.5, altar.getY() + 1, altar.getZ() + 0.5, 6, 1.5, 0.2, 1.5, 0.05);
    }

    private boolean fueraDelAgua(Player p) {
        return !p.isInWater() && !p.isUnderWater();
    }

    private double buscarSuperficie() {
        BlockPos p = altar.above();
        while (p.getY() < this.level().getMaxBuildHeight() && this.level().getFluidState(p).is(FluidTags.WATER)) p = p.above();
        return p.getY();
    }

    /** Que no salga del agua ni se meta en el fondo ni se vaya de la zona. */
    private void mantenerEnElAgua() {
        Vec3 c = Vec3.atBottomCenterOf(altar);
        double fondo = this.level().getHeight(Heightmap.Types.OCEAN_FLOOR, Mth.floor(getX()), Mth.floor(getZ()));
        double y = Mth.clamp(getY(), fondo + 2.0, superficie - 4.0);
        Vec3 h = new Vec3(getX() - c.x, 0, getZ() - c.z);
        double maxH = ZONA - 6;
        Vec3 pos = new Vec3(getX(), y, getZ());
        if (h.length() > maxH) pos = new Vec3(c.x + h.normalize().x * maxH, y, c.z + h.normalize().z * maxH);
        if (pos.distanceToSqr(position()) > 1.0E-4) this.setPos(pos.x, pos.y, pos.z);
    }

    private void empezar(int accion) {
        this.entityData.set(ACCION, accion);
        this.ticksAccion = 0;
        golpeados.clear();
    }

    private void empezarNado() {
        empezar(NADAR);
        this.entityData.set(OBJETIVO, -1);
        this.entityData.set(AGARRADO, -1);
        Jefe.objetivoAlAzar(this, ZONA);
        duracionNado = 50 + this.random.nextInt(60);
    }

    // ---------- INTRO: sube de las profundidades ----------

    private void intro(ServerLevel nivel) {
        this.setInvulnerable(true);
        float p = ticksAccion / (float) TICKS_INTRO;
        this.setHealth(Math.max(1.0f, this.getMaxHealth() * Math.min(1.0f, p * 1.15f)));
        Vec3 base = Vec3.atBottomCenterOf(altar);
        if (ticksAccion == 1) {
            nivel.playSound(null, altar, SoundEvents.ELDER_GUARDIAN_CURSE, SoundSource.HOSTILE, 8.0f, 0.5f);
            titulo(nivel);
        }
        nivel.sendParticles(ParticleTypes.SQUID_INK, base.x, base.y + 2, base.z, 10, 3, 1, 3, 0.02);
        nivel.sendParticles(ParticleTypes.BUBBLE, base.x, base.y + 1, base.z, 20, 4, 1, 4, 0.1);
        if (ticksAccion == 60) nivel.playSound(null, altar, SoundEvents.ELDER_GUARDIAN_AMBIENT, SoundSource.HOSTILE, 10.0f, 0.4f);
        this.setPos(base.x, base.y - 6 + p * 12, base.z);
        this.setYRot(this.getYRot() + 3f);
        if (ticksAccion >= TICKS_INTRO) {
            this.setInvulnerable(false);
            this.setHealth(this.getMaxHealth());
            empezarNado();
        }
    }

    private void titulo(ServerLevel nivel) {
        for (ServerPlayer jugador : nivel.getPlayers(j -> j.distanceToSqr(Vec3.atCenterOf(altar)) < 64 * 64)) {
            jugador.connection.send(new ClientboundSetTitlesAnimationPacket(10, 70, 20));
            jugador.connection.send(new ClientboundSetTitleTextPacket(Component.translatable("yonga.talasa.titulo")));
            jugador.connection.send(new ClientboundSetSubtitleTextPacket(Component.translatable("yonga.talasa.subtitulo")));
        }
    }

    // ---------- NADAR ALREDEDOR Y ELEGIR ATAQUE ----------

    private void nadar(Player objetivo) {
        anguloNado += 0.02;
        Vec3 c = objetivo != null ? objetivo.position() : Vec3.atBottomCenterOf(altar);
        Vec3 punto = c.add(Math.cos(anguloNado) * 9, 2.5, Math.sin(anguloNado) * 9);
        moverHacia(punto, 0.35, 0.08);
        if (ticksAccion >= duracionNado && objetivo != null) elegirAtaque(objetivo);
    }

    private void elegirAtaque(Player objetivo) {
        int vivos = 0;
        for (int t = 0; t < TENTACULOS; t++) if (!cortado(t)) vivos++;
        int total = PESO_HELICE + (vivos > 0 ? PESO_LATIGAZO + PESO_AGARRE : 0) + (vivos >= 3 ? PESO_REMOLINO : 0)
                + (fase == 2 ? PESO_TINTA + PESO_CRIAS : 0);
        int r = this.random.nextInt(total);
        this.entityData.set(OBJETIVO, objetivo.getId());
        if ((r -= PESO_HELICE) < 0) {
            empezar(HELICE);
            embestida = Vec3.ZERO;
            return;
        }
        if (vivos > 0) {
            if ((r -= PESO_LATIGAZO) < 0) {
                this.entityData.set(TENTACULO, tentaculoLibre(objetivo.position()));
                empezar(LATIGAZO);
                this.playSound(SoundEvents.ELDER_GUARDIAN_AMBIENT_LAND, 3.0f, 0.6f);
                return;
            }
            if ((r -= PESO_AGARRE) < 0) {
                empezarAgarre(tentaculoLibre(objetivo.position()), objetivo);
                return;
            }
        }
        if (vivos >= 3 && (r -= PESO_REMOLINO) < 0) {
            empezar(REMOLINO);
            this.playSound(SoundEvents.CONDUIT_ACTIVATE, 4.0f, 0.5f);
            return;
        }
        if (fase == 2 && (r -= PESO_TINTA) < 0) {
            empezar(TINTA);
            return;
        }
        empezar(CRIAS);
    }

    /** El tentáculo vivo que mejor apunta hacia ese sitio (o -1 si no queda ninguno). */
    private int tentaculoLibre(Vec3 hacia) {
        int mejor = -1;
        double distancia = Double.MAX_VALUE;
        for (int t = 0; t < TENTACULOS; t++) {
            if (cortado(t)) continue;
            double d = raiz(t).add(haciaFuera(t).scale(3)).distanceToSqr(hacia);
            if (d < distancia) {
                distancia = d;
                mejor = t;
            }
        }
        return mejor;
    }

    // ---------- LATIGAZO ----------

    private void latigazo(ServerLevel nivel) {
        int t = tentaculoActivo();
        if (t < 0 || cortado(t)) {
            empezarNado();
            return;
        }
        if (ticksAccion == 14) this.playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 4.0f, 0.5f);
        if (ticksAccion >= 15 && ticksAccion <= 25) {
            golpearConTentaculo(nivel, t, DANO_LATIGAZO, 1.6);
        }
        if (ticksAccion >= 40) empezarNado();
    }

    /** Los jugadores que toquen el tentáculo t reciben el golpe (una vez por acción). */
    private void golpearConTentaculo(ServerLevel nivel, int t, float dano, double empuje) {
        for (int k = 1; k < TRAMOS; k++) {
            TalasaParte parte = partes[t * TRAMOS + k];
            for (Player p : nivel.getEntitiesOfClass(Player.class, parte.getBoundingBox().inflate(0.6),
                    p -> p.isAlive() && !p.isCreative() && !p.isSpectator() && !golpeados.containsKey(p.getUUID()))) {
                golpeados.put(p.getUUID(), 20);
                if (p.hurt(this.damageSources().mobAttack(this), dano)) {
                    Vec3 lejos = p.position().subtract(centro()).normalize().scale(empuje);
                    p.setDeltaMovement(p.getDeltaMovement().add(lejos.x, 0.3 + lejos.y * 0.3, lejos.z));
                    empujar(p);
                }
            }
        }
    }

    // ---------- AGARRE ----------

    private void empezarAgarre(int t, Player objetivo) {
        if (t < 0) return;
        this.entityData.set(TENTACULO, t);
        this.entityData.set(OBJETIVO, objetivo.getId());
        this.entityData.set(AGARRADO, -1);
        empezar(AGARRE);
        this.playSound(SoundEvents.GUARDIAN_ATTACK, 3.0f, 0.5f);
    }

    private void agarre(ServerLevel nivel, Player objetivo) {
        int t = tentaculoActivo();
        Entity agarrado = entidad(AGARRADO);
        if (t < 0 || cortado(t)) {               // le han cortado el tentáculo: suelta
            this.entityData.set(AGARRADO, -1);
            empezarNado();
            return;
        }
        if (agarrado == null) {
            // Acercarse si está lejos
            if (objetivo != null && objetivo.distanceTo(this) > LARGO * 1.2) moverHacia(objetivo.position(), 0.5, 0.15);
            if (ticksAccion == 16 && objetivo != null && puntas[t] != null && puntas[t].distanceTo(objetivo.position().add(0, 1, 0)) < 3.0) {
                this.entityData.set(AGARRADO, objetivo.getId());
                this.playSound(SoundEvents.SLIME_SQUISH, 3.0f, 0.5f);
                if (objetivo.getVehicle() != null) objetivo.stopRiding();
            }
            if (ticksAccion > 30) empezarNado();
            return;
        }
        if (!(agarrado instanceof LivingEntity vivo) || !vivo.isAlive()) {
            empezarNado();
            return;
        }
        // Lo lleva pegado a la punta hacia su boca
        Vec3 punta = puntas[t];
        Vec3 hacia = punta.subtract(vivo.position().add(0, vivo.getBbHeight() * 0.5, 0));
        vivo.setDeltaMovement(hacia.scale(0.45));
        vivo.fallDistance = 0;
        empujar(vivo);
        if (ticksAccion % 10 == 0) vivo.hurt(this.damageSources().mobAttack(this), 1.0f);
        if (ticksAccion >= 66) {
            vivo.hurt(this.damageSources().mobAttack(this), DANO_MORDISCO);
            this.playSound(SoundEvents.EVOKER_FANGS_ATTACK, 4.0f, 0.5f);
            Vec3 lejos = vivo.position().subtract(centro()).normalize().scale(1.4);
            vivo.setDeltaMovement(lejos.x, 0.4, lejos.z);
            empujar(vivo);
            this.entityData.set(AGARRADO, -1);
            empezarNado();
        }
    }

    /** Si estás en una barca dentro de la zona, te la vuelca (la barca se rompe y te caes al agua). */
    private void volcar(ServerLevel nivel, Player p, Boat barca) {
        p.stopRiding();
        nivel.sendParticles(ParticleTypes.SPLASH, barca.getX(), barca.getY() + 0.5, barca.getZ(), 60, 1, 0.3, 1, 0.2);
        nivel.playSound(null, barca.blockPosition(), SoundEvents.PLAYER_SPLASH_HIGH_SPEED, SoundSource.HOSTILE, 2.0f, 0.7f);
        barca.spawnAtLocation(barca.getDropItem());
        barca.discard();
        p.setDeltaMovement(0, -0.6, 0);
        empujar(p);
    }

    // ---------- REMOLINO ----------

    private void remolino(ServerLevel nivel, List<Player> luchan) {
        this.setDeltaMovement(this.getDeltaMovement().scale(0.8));
        Vec3 c = centro();
        for (Player p : luchan) {
            Vec3 hacia = c.subtract(p.position());
            if (hacia.length() < 16 && hacia.length() > 2) {
                p.setDeltaMovement(p.getDeltaMovement().add(hacia.normalize().scale(0.07)));
                empujar(p);
            }
        }
        nivel.sendParticles(ParticleTypes.BUBBLE, c.x, c.y, c.z, 10, 5, 1, 5, 0.3);
        if (ticksAccion % 12 == 0) this.playSound(SoundEvents.BUBBLE_COLUMN_WHIRLPOOL_INSIDE, 4.0f, 0.6f);
        for (int t = 0; t < TENTACULOS; t++) {
            if (!cortado(t)) golpearConTentaculo(nivel, t, DANO_REMOLINO, 1.0);
        }
        if (ticksAccion >= 90) empezarNado();
    }

    // ---------- HÉLICE: embestida en línea recta ----------

    private void helice(ServerLevel nivel, Player objetivo) {
        if (ticksAccion < 20) {
            // se prepara: se para, apunta y los tentáculos se pliegan y empiezan a girar
            this.setDeltaMovement(this.getDeltaMovement().scale(0.7));
            if (objetivo != null) embestida = objetivo.position().add(0, 1, 0).subtract(centro()).normalize();
            if (ticksAccion == 1) this.playSound(SoundEvents.ELDER_GUARDIAN_CURSE, 3.0f, 1.4f);
            return;
        }
        if (ticksAccion == 20) this.playSound(SoundEvents.TRIDENT_RIPTIDE_3, 5.0f, 0.5f);
        if (ticksAccion < 56) {
            this.setDeltaMovement(embestida.scale(1.15));
            Vec3 c = centro();
            nivel.sendParticles(ParticleTypes.BUBBLE, c.x, c.y, c.z, 12, 1.5, 1.5, 1.5, 0.2);
            for (Player p : nivel.getEntitiesOfClass(Player.class, this.getBoundingBox().inflate(1.5),
                    p -> p.isAlive() && !p.isCreative() && !p.isSpectator() && !golpeados.containsKey(p.getUUID()))) {
                golpeados.put(p.getUUID(), 40);
                if (p.hurt(this.damageSources().mobAttack(this), DANO_HELICE)) {
                    p.setDeltaMovement(embestida.scale(2.2).add(0, 0.5, 0));
                    empujar(p);
                    this.playSound(SoundEvents.ZOMBIE_ATTACK_IRON_DOOR, 3.0f, 0.5f);
                }
            }
            // si choca con el borde de la zona, para
            if (!enZona(this)) ticksAccion = 56;
            return;
        }
        this.setDeltaMovement(this.getDeltaMovement().scale(0.8));
        if (ticksAccion >= 72) empezarNado();
    }

    // ---------- FASE 2: TINTA Y CRÍAS ----------

    private void tinta(ServerLevel nivel, List<Player> luchan) {
        this.setDeltaMovement(this.getDeltaMovement().scale(0.8));
        if (ticksAccion == 10) {
            Vec3 c = centro();
            this.playSound(SoundEvents.GLOW_SQUID_SQUIRT, 5.0f, 0.4f);
            nivel.sendParticles(ParticleTypes.SQUID_INK, c.x, c.y, c.z, 400, 4, 3, 4, 0.1);
            AreaEffectCloud nube = new AreaEffectCloud(nivel, c.x, c.y - 1, c.z);
            nube.setOwner(this);
            nube.setRadius(7.0f);
            nube.setRadiusPerTick(-0.01f);
            nube.setDuration(200);
            nube.setParticle(ParticleTypes.SQUID_INK);
            nube.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 80, 0));
            nivel.addFreshEntity(nube);
            for (Player p : luchan) {
                if (p.distanceTo(this) < 10) p.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 120, 0));
            }
        }
        if (ticksAccion >= 30) empezarNado();
    }

    private void crias(ServerLevel nivel) {
        if (ticksAccion == 10) {
            int ya = nivel.getEntitiesOfClass(Muerdeolas.class, new AABB(altar).inflate(ZONA)).size();
            for (int i = 0; i < 4 && ya + i < 10; i++) {
                Muerdeolas pez = ModuloFe.MUERDEOLAS.get().create(nivel);
                if (pez == null) continue;
                Vec3 c = centro().add(this.random.nextDouble() * 4 - 2, -1, this.random.nextDouble() * 4 - 2);
                pez.moveTo(c.x, c.y, c.z, this.random.nextFloat() * 360, 0);
                pez.setTarget(this.getTarget());
                nivel.addFreshEntity(pez);
            }
            nivel.sendParticles(ParticleTypes.SQUID_INK, getX(), getY(), getZ(), 60, 2, 1, 2, 0.05);
            this.playSound(SoundEvents.ELDER_GUARDIAN_AMBIENT, 3.0f, 1.2f);
        }
        if (ticksAccion >= 30) empezarNado();
    }

    // ---------- CORTAR, REBROTAR Y QUEDAR EXPUESTA ----------

    public boolean hurtTentaculo(TalasaParte parte, DamageSource fuente, float cantidad) {
        int t = parte.tentaculo;
        if (this.level().isClientSide || cortado(t) || accion() == INTRO) return false;
        if (Jefe.esFlecha(fuente) || fuente.getEntity() == this) return false;
        vidaTentaculo[t] -= cantidad;
        this.playSound(SoundEvents.SLIME_HURT, 2.0f, 0.5f);
        if (this.level() instanceof ServerLevel nivel) {
            nivel.sendParticles(ParticleTypes.SQUID_INK, parte.getX(), parte.getY() + 0.5, parte.getZ(), 8, 0.3, 0.3, 0.3, 0.05);
        }
        if (vidaTentaculo[t] <= 0) cortar(t);
        return true;
    }

    private void cortar(int t) {
        this.entityData.set(CORTADOS, this.entityData.get(CORTADOS) | (1 << t));
        rebrote[t] = fase == 2 ? REBROTE_FASE2 : REBROTE;
        this.playSound(SoundEvents.ELDER_GUARDIAN_HURT, 5.0f, 0.6f);
        if (this.level() instanceof ServerLevel nivel) {
            Vec3 r = raiz(t);
            nivel.sendParticles(ParticleTypes.SQUID_INK, r.x, r.y, r.z, 60, 0.8, 0.8, 0.8, 0.1);
        }
        if (tentaculoActivo() == t && (accion() == AGARRE || accion() == LATIGAZO)) {
            this.entityData.set(AGARRADO, -1);
            empezarNado();
        }
        if (this.entityData.get(CORTADOS) == (1 << TENTACULOS) - 1) {
            empezar(EXPUESTA);                        // ¡sin tentáculos! la cabeza queda al descubierto
            this.playSound(SoundEvents.ELDER_GUARDIAN_DEATH, 4.0f, 1.4f);
        }
    }

    private void rebrotar() {
        if (accion() == EXPUESTA) return;
        for (int t = 0; t < TENTACULOS; t++) {
            if (cortado(t) && --rebrote[t] <= 0) crecer(t);
        }
    }

    private void crecer(int t) {
        this.entityData.set(CORTADOS, this.entityData.get(CORTADOS) & ~(1 << t));
        vidaTentaculo[t] = VIDA_TENTACULO * Jefe.multiplicador(luchadores().size());
        puntas[t] = raiz(t);
    }

    private void expuesta(ServerLevel nivel) {
        this.setDeltaMovement(this.getDeltaMovement().scale(0.7).add(0, -0.01, 0));
        Vec3 c = centro();
        if (ticksAccion % 10 == 0) nivel.sendParticles(ParticleTypes.BUBBLE, c.x, c.y + 1.5, c.z, 8, 1, 0.3, 1, 0.05);
        if (ticksAccion >= TICKS_EXPUESTA) {
            for (int t = 0; t < TENTACULOS; t++) crecer(t);
            empezar(RUGIDO);
        }
    }

    private void rugido(ServerLevel nivel) {
        this.setDeltaMovement(this.getDeltaMovement().scale(0.7));
        if (ticksAccion == 1) {
            this.playSound(SoundEvents.ELDER_GUARDIAN_CURSE, 6.0f, 0.4f);
            Vec3 c = centro();
            nivel.sendParticles(ParticleTypes.SQUID_INK, c.x, c.y, c.z, 120, 3, 2, 3, 0.1);
        }
        if (ticksAccion >= 30) empezarNado();
    }

    // ---------- MOVIMIENTO ----------

    private void moverHacia(Vec3 punto, double velocidadMax, double aceleracion) {
        Vec3 hacia = punto.subtract(this.position());
        Vec3 deseada = hacia.lengthSqr() < 1.0E-4 ? Vec3.ZERO : hacia.normalize().scale(Math.min(velocidadMax, hacia.length() * 0.2));
        Vec3 v = this.getDeltaMovement();
        this.setDeltaMovement(v.add(deseada.subtract(v).scale(aceleracion)));
    }

    private void orientar(Player objetivo) {
        Vec3 mira;
        if (accion() == HELICE && embestida.lengthSqr() > 0) mira = embestida;
        else if (objetivo != null) mira = objetivo.position().add(0, 1, 0).subtract(centro());
        else mira = this.getDeltaMovement();
        if (mira.lengthSqr() < 0.003) return;
        float giro = (float) (Mth.atan2(mira.z, mira.x) * Mth.RAD_TO_DEG) - 90.0f;
        float cabeceo = (float) (-Mth.atan2(mira.y, mira.horizontalDistance()) * Mth.RAD_TO_DEG);
        float rapidez = accion() == REMOLINO ? 0.02f : 0.12f;
        this.setYRot(Mth.rotLerp(rapidez, this.getYRot(), giro));
        this.setXRot(Mth.lerp(0.1f, this.getXRot(), Mth.clamp(cabeceo, -45.0f, 45.0f)));
        this.setYBodyRot(this.getYRot());
        this.setYHeadRot(this.getYRot());
    }

    private static void empujar(Entity e) {
        e.hurtMarked = true;
        if (e instanceof ServerPlayer jugador) jugador.connection.send(new ClientboundSetEntityMotionPacket(jugador));
    }

    @Override
    public void travel(Vec3 entrada) {
        if (this.isEffectiveAi()) this.move(MoverType.SELF, this.getDeltaMovement());
        this.calculateEntityAnimation(false);
    }

    // ---------- DAÑO EN LA CABEZA: solo expuesta ----------

    @Override
    public boolean hurt(DamageSource fuente, float cantidad) {
        if (fuente.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return super.hurt(fuente, cantidad);
        if (accion() == INTRO || Jefe.esFlecha(fuente) || fuente.getEntity() == this) return false;
        if (fuente.is(DamageTypeTags.IS_DROWNING) || fuente.is(DamageTypeTags.IS_FALL) || fuente.is(DamageTypeTags.IS_FIRE)) return false;
        if (accion() != EXPUESTA) {
            // mientras tenga tentáculos, la cabeza es intocable: el golpe resbala
            if (!this.level().isClientSide && fuente.getEntity() instanceof Player) {
                this.playSound(SoundEvents.SHIELD_BLOCK, 1.5f, 0.6f);
            }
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
    public boolean canBreatheUnderwater() {
        return true;
    }

    // ---------- MUERTE: se deshace en tinta y se hunde ----------

    @Override
    protected void tickDeath() {
        ++this.deathTime;
        this.setDeltaMovement(0.0, -0.05, 0.0);
        this.move(MoverType.SELF, this.getDeltaMovement());
        colocarTentaculos();
        if (this.level() instanceof ServerLevel nivel) {
            if (this.deathTime == 1) this.playSound(SoundEvents.ELDER_GUARDIAN_DEATH, 10.0f, 0.5f);
            Vec3 c = centro();
            nivel.sendParticles(ParticleTypes.SQUID_INK, c.x, c.y, c.z, 30, 2, 2, 2, 0.05);
            if (this.deathTime % 8 == 0) {
                TalasaParte p = partes[this.random.nextInt(partes.length)];
                nivel.sendParticles(ParticleTypes.SQUID_INK, p.getX(), p.getY(), p.getZ(), 30, 0.5, 0.5, 0.5, 0.1);
            }
            if (this.deathTime >= 100 && !this.isRemoved()) {
                nivel.sendParticles(ParticleTypes.BUBBLE_COLUMN_UP, c.x, c.y, c.z, 200, 3, 3, 3, 0.2);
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
    protected net.minecraft.sounds.SoundEvent getHurtSound(DamageSource fuente) {
        return SoundEvents.ELDER_GUARDIAN_HURT;
    }

    @Override
    protected net.minecraft.sounds.SoundEvent getDeathSound() {
        return null;
    }

    @Override
    protected float getSoundVolume() {
        return 5.0f;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag datos) {
        super.addAdditionalSaveData(datos);
        datos.putLong("Altar", altar.asLong());
        datos.putInt("Fase", fase);
        datos.putInt("Cortados", this.entityData.get(CORTADOS));
        if (!Double.isNaN(superficie)) datos.putDouble("Superficie", superficie);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag datos) {
        super.readAdditionalSaveData(datos);
        altar = BlockPos.of(datos.getLong("Altar"));
        fase = Math.max(1, datos.getInt("Fase"));
        this.entityData.set(CORTADOS, datos.getInt("Cortados"));
        for (int t = 0; t < TENTACULOS; t++) rebrote[t] = REBROTE;
        if (datos.contains("Superficie")) superficie = datos.getDouble("Superficie");
    }
}
