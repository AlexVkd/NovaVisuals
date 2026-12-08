package me.novavisuals;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.decoration.ArmorStandEntity;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.particle.DustParticleEffect;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

public final class Effects {
    private record Hit(LivingEntity entity, long tick) {}

    private static final Map<Integer, Hit> recent = new HashMap<>();
    private static final ArrayDeque<Long> leftClicks = new ArrayDeque<>();
    private static final ArrayDeque<Long> rightClicks = new ArrayDeque<>();
    public static LivingEntity target;
    private static long targetUntil;
    public static long hitTime;
    public static boolean hitCrit;
    public static int combo;
    private static long comboUntil;
    private static long ticks;
    private static boolean wasOnGround = true;
    private static boolean wasDead;
    private static boolean wasLeft, wasRight;
    private static int lastHurt;

    public static void reset() {
        recent.clear();
        target = null;
        combo = 0;
        hitTime = 0;
        wasDead = false;
    }

    public static void onAttack(MinecraftClient mc, Entity entity) {
        if (!(entity instanceof LivingEntity living) || entity instanceof ArmorStandEntity || !living.isAlive()) return;
        ClientPlayerEntity p = mc.player;
        recent.put(living.getId(), new Hit(living, ticks));
        target = living;
        targetUntil = ticks + 100;
        combo++;
        comboUntil = ticks + 60;

        // те же условия, по которым игра считает удар критическим
        boolean crit = p.getAttackCooldownProgress(0.5f) > 0.9f && p.fallDistance > 0 && !p.isOnGround()
                && !p.isClimbing() && !p.isTouchingWater() && !p.hasStatusEffect(StatusEffects.BLINDNESS)
                && !p.hasVehicle() && !p.isSprinting();
        hitTime = System.currentTimeMillis();
        hitCrit = crit;

        if (crit && Modules.CRIT_SOUND.enabled) {
            String id = switch (Modules.CRIT_SOUND.pick("sound")) {
                case 1 -> "block.note_block.bell";
                case 2 -> "block.anvil.land";
                default -> "block.amethyst_block.chime";
            };
            play(mc, id, Modules.CRIT_SOUND.num("pitch"), Modules.CRIT_SOUND.num("volume"));
        } else if (Modules.HIT_SOUND.enabled) {
            play(mc, Modules.HIT_SOUND.pick("sound") == 1 ? "block.note_block.hat" : "entity.arrow.hit_player",
                    Modules.HIT_SOUND.num("pitch"), Modules.HIT_SOUND.num("volume"));
        }

        if (Modules.HIT_PARTICLES.enabled) {
            Module m = Modules.HIT_PARTICLES;
            ParticleEffect effect = switch (m.pick("style")) {
                case 1 -> ParticleTypes.END_ROD;
                case 2 -> ParticleTypes.ELECTRIC_SPARK;
                default -> new DustParticleEffect(m.rgb(), 1.0f);
            };
            int count = Math.round(m.num("amount")) * (crit ? 2 : 1);
            for (int i = 0; i < count; i++) {
                spawn(mc, effect,
                        living.getX() + rand(0.5), living.getY() + living.getHeight() * Math.random(),
                        living.getZ() + rand(0.5), rand(0.1), rand(0.1), rand(0.1));
            }
        }
    }

    public static int cps(boolean left) {
        ArrayDeque<Long> q = left ? leftClicks : rightClicks;
        long now = System.currentTimeMillis();
        while (!q.isEmpty() && now - q.peekFirst() > 1000) q.removeFirst();
        return q.size();
    }

    /** считается по кадрам, чтобы не терять быстрые клики */
    static void trackClicks(boolean left, boolean right) {
        if (left && !wasLeft) leftClicks.add(System.currentTimeMillis());
        if (right && !wasRight) rightClicks.add(System.currentTimeMillis());
        wasLeft = left;
        wasRight = right;
        cps(true);
        cps(false);
    }

    public static void tick(MinecraftClient mc) {
        ticks++;
        ClientPlayerEntity p = mc.player;

        Iterator<Hit> it = recent.values().iterator();
        while (it.hasNext()) {
            Hit hit = it.next();
            LivingEntity e = hit.entity();
            if (e.getEntityWorld() != mc.world || ticks - hit.tick() > 100) {
                it.remove();
            } else if (e.isDead()) {
                kill(mc, e);
                it.remove();
            }
        }
        if (target != null && (ticks > targetUntil || !target.isAlive() || target.getEntityWorld() != mc.world)) {
            target = null;
        }

        if (p.hurtTime > lastHurt) combo = 0;
        lastHurt = p.hurtTime;
        if (ticks > comboUntil) combo = 0;

        boolean dead = p.isDead();
        if (dead && !wasDead && Modules.DEATH_MARK.enabled) Team.deathMarker(mc);
        wasDead = dead;

        boolean onGround = p.isOnGround();
        if (Modules.JUMP_CIRCLE.enabled && wasOnGround && !onGround && p.getVelocity().y > 0) {
            Module m = Modules.JUMP_CIRCLE;
            WorldFx.ring(new Vec3d(p.getX(), Math.floor(p.getY() * 16) / 16 + 0.03, p.getZ()),
                    m.num("size"), m.num("time"), m.rgb());
        }
        wasOnGround = onGround;

        WorldFx.tick(mc);
    }

    private static void kill(MinecraftClient mc, LivingEntity e) {
        if (Modules.KILL_SOUND.enabled) {
            String id = switch (Modules.KILL_SOUND.pick("sound")) {
                case 1 -> "entity.experience_orb.pickup";
                case 2 -> "block.note_block.bell";
                case 3 -> "entity.player.levelup";
                default -> "entity.lightning_bolt.thunder";
            };
            play(mc, id, Modules.KILL_SOUND.num("pitch"), Modules.KILL_SOUND.num("volume"));
        }
        Notify.push(Lang.t("Убит: ", "Killed: ") + e.getName().getString(), Config.rgb());
        if (!Modules.KILL_EFFECT.enabled) return;
        Module m = Modules.KILL_EFFECT;
        float amount = m.num("amount");
        double x = e.getX(), y = e.getY(), z = e.getZ();
        switch (m.pick("style")) {
            case 1 -> {
                for (int i = 0; i < 80 * amount; i++) {
                    spawn(mc, ParticleTypes.FLAME, x, y + 1, z, rand(0.25), rand(0.25), rand(0.25));
                }
            }
            case 2 -> {
                // «молния» из частиц: настоящая сущность не создаётся
                double ox = 0, oz = 0;
                for (double h = 0; h < 12; h += 0.2 / amount) {
                    ox += rand(0.15);
                    oz += rand(0.15);
                    spawn(mc, ParticleTypes.END_ROD, x + ox, y + h, z + oz, 0, 0, 0);
                }
                WorldFx.ring(new Vec3d(x, y + 0.05, z), 2f, 0.8f, m.rgb());
            }
            case 3 -> {
                for (int i = 0; i < 20 * amount; i++) {
                    spawn(mc, ParticleTypes.HEART, x + rand(1), y + 1 + rand(1), z + rand(1), 0, 0.1, 0);
                }
            }
            case 4 -> {
                for (int i = 0; i < 4; i++) {
                    WorldFx.ring(new Vec3d(x, y + 0.1 + i * 0.5, z), 3.5f - i * 0.5f, 0.9f + i * 0.2f, m.rgb());
                }
            }
            default -> {
                for (int i = 0; i < 90 * amount; i++) {
                    spawn(mc, ParticleTypes.TOTEM_OF_UNDYING, x, y + 1, z, rand(0.6), rand(0.6), rand(0.6));
                }
            }
        }
    }

    private static void spawn(MinecraftClient mc, ParticleEffect effect, double x, double y, double z,
                              double vx, double vy, double vz) {
        mc.world.addParticleClient(effect, x, y, z, vx, vy, vz);
    }

    private static double rand(double spread) {
        return (Math.random() - 0.5) * 2 * spread;
    }

    public static void play(MinecraftClient mc, String id, float pitch, float volume) {
        mc.getSoundManager().play(PositionedSoundInstance.ui(SoundEvent.of(Identifier.ofVanilla(id)), pitch, volume));
    }
}
