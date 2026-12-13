package com.arcansymphony.spell;

import com.arcansymphony.item.WandItem;
import com.arcansymphony.net.Net;
import com.arcansymphony.symphony.Scheduler;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.List;

public final class SpellCaster {
    private static final int COOLDOWN = 12, DOT_COOLDOWN = 4;
    private static final float DOT_MAX_DEGREES = 3f;

    /** El servidor reconoce el trazo y decide si el hechizo sale entero, débil o falla. */
    public static void cast(ServerPlayer player, Net.Cast msg) {
        if (player.isSpectator()) return;
        if (player.getMainHandItem().getItem() instanceof com.arcansymphony.item.FluteItem) {
            com.arcansymphony.symphony.SymphonyServer.cast(player, msg);
            return;
        }
        if (!(player.getMainHandItem().getItem() instanceof WandItem wand)) return;
        if (player.getCooldowns().isOnCooldown(wand)) return;
        // Un punto: apenas se movió la mirilla. Es el hechizo más rápido de lanzar.
        if (!msg.points().isEmpty() && Gesture.length(msg.points()) < DOT_MAX_DEGREES) {
            player.getCooldowns().addCooldown(wand, DOT_COOLDOWN);
            run(player, Spell.DOT, aimDir(player, msg), wand.power);
            return;
        }
        if (msg.points().size() < 8 || Gesture.length(msg.points()) < 6) return;
        player.getCooldowns().addCooldown(wand, COOLDOWN);

        Spell best = null;
        float bestScore = 0;
        for (Spell s : Spell.values()) {
            if (s == Spell.DOT) continue;
            float score = s.gesture.score(msg.points());
            if (score > bestScore) {
                bestScore = score;
                best = s;
            }
        }
        if (best == null || bestScore < Gesture.WEAK) {
            fizzle(player);
            return;
        }
        boolean full = bestScore >= Gesture.GOOD;
        player.displayClientMessage(Component.translatable(full ? "msg.arcansymphony.cast" : "msg.arcansymphony.weak",
                Component.translatable(best.key())), true);

        Vec3 dir = aimDir(player, msg);
        // Fuerza final = (entero 1.0 / débil 0.4) x potencia de la varita
        run(player, best, dir, (full ? 1f : 0.4f) * wand.power);
    }

    /** Hacia donde apuntaba la mirilla (limitado para que no se pueda falsear mucho). */
    public static Vec3 aimDir(ServerPlayer player, Net.Cast msg) {
        float dy = Mth.wrapDegrees(msg.aimYaw() - player.getYRot());
        float yaw = Math.abs(dy) <= 100 && Float.isFinite(msg.aimYaw()) ? player.getYRot() + dy : player.getYRot();
        float pitch = Float.isFinite(msg.aimPitch()) ? Mth.clamp(msg.aimPitch(), -90, 90) : player.getXRot();
        return Vec3.directionFromRotation(pitch, yaw);
    }

    private static void fizzle(ServerPlayer p) {
        p.serverLevel().sendParticles(ParticleTypes.SMOKE, p.getX(), p.getEyeY() - .2, p.getZ(), 12, .2, .2, .2, .01);
        sound(p, SoundEvents.FIRE_EXTINGUISH, 1.2f);
        p.displayClientMessage(Component.translatable("msg.arcansymphony.fizzle"), true);
    }

    private static void sound(ServerPlayer p, SoundEvent s, float pitch) {
        p.serverLevel().playSound(null, p.getX(), p.getY(), p.getZ(), s, SoundSource.PLAYERS, 1f, pitch);
    }

    private static void run(ServerPlayer p, Spell spell, Vec3 dir, float power) {
        ServerLevel level = p.serverLevel();
        switch (spell) {
            case LIGHT -> {
                sound(p, SoundEvents.AMETHYST_BLOCK_CHIME, 1.2f);
                p.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, (int) (1200 * power)));
                for (LivingEntity e : around(p, 10 + 4 * power)) {
                    e.addEffect(new MobEffectInstance(MobEffects.GLOWING, (int) (200 * power)));
                }
                level.sendParticles(ParticleTypes.END_ROD, p.getX(), p.getY() + 1, p.getZ(), 40, 1, 1, 1, .05);
            }
            case BOLT -> {
                sound(p, SoundEvents.LIGHTNING_BOLT_THUNDER, 1.8f);
                Vec3 end = beam(p, dir, 22 + 6 * power, ParticleTypes.ELECTRIC_SPARK);
                LivingEntity target = lastTarget;
                lastTarget = null;
                if (target != null && target.hurt(p.damageSources().indirectMagic(p, p), 8 * power)) {
                    LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(level);
                    if (bolt != null) {
                        bolt.moveTo(target.position());
                        bolt.setVisualOnly(true); // solo efecto: no prende fuego ni daña al lanzador
                        level.addFreshEntity(bolt);
                    }
                } else {
                    level.sendParticles(ParticleTypes.FLASH, end.x, end.y, end.z, 1, 0, 0, 0, 0);
                }
            }
            case PUSH -> {
                sound(p, SoundEvents.ENDER_DRAGON_FLAP, 1.3f);
                Vec3 flat = new Vec3(dir.x, 0, dir.z).normalize();
                for (LivingEntity e : around(p, 5 + 2 * power)) {
                    Vec3 to = e.position().subtract(p.position()).normalize();
                    if (to.dot(dir) < .35) continue;
                    e.setDeltaMovement(e.getDeltaMovement().add(flat.x * 1.8 * power, .45 * power, flat.z * 1.8 * power));
                    e.hurtMarked = true;
                }
                Vec3 front = p.getEyePosition().add(dir.scale(2));
                level.sendParticles(ParticleTypes.CLOUD, front.x, front.y, front.z, 30, .8, .5, .8, .1);
            }
            case SHIELD -> {
                sound(p, SoundEvents.BEACON_ACTIVATE, 1.5f);
                p.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, (int) (600 * power), (int) (power * 1.2)));
                p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, (int) (200 * power), 0));
                level.sendParticles(ParticleTypes.ENCHANT, p.getX(), p.getY() + 1, p.getZ(), 60, .6, .8, .6, .5);
            }
            case FIRE -> {
                sound(p, SoundEvents.FIRECHARGE_USE, 1.2f);
                Vec3 end = beam(p, dir, 18 + 4 * power, ParticleTypes.FLAME);
                LivingEntity target = lastTarget;
                lastTarget = null;
                if (target != null) {
                    target.hurt(p.damageSources().indirectMagic(p, p), 5 * power);
                    target.setSecondsOnFire((int) (6 * power));
                }
                level.sendParticles(ParticleTypes.LAVA, end.x, end.y, end.z, 6, .2, .2, .2, 0);
            }
            case ASCENT -> {
                sound(p, SoundEvents.FIREWORK_ROCKET_LAUNCH, 1f);
                Vec3 v = p.getDeltaMovement();
                p.setDeltaMovement(v.x, Math.max(v.y, 0.8 * power), v.z);
                p.hurtMarked = true; // envía la nueva velocidad al jugador
                p.fallDistance = 0;
                p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, (int) (120 * power)));
                level.sendParticles(ParticleTypes.CLOUD, p.getX(), p.getY(), p.getZ(), 25, .4, .1, .4, .05);
            }
            case HEAL -> {
                sound(p, SoundEvents.AMETHYST_BLOCK_RESONATE, 1.3f);
                p.heal(6 * power);
                p.addEffect(new MobEffectInstance(MobEffects.REGENERATION, (int) (120 * power), (int) (power * 1.2)));
                level.sendParticles(ParticleTypes.HEART, p.getX(), p.getY() + 1.2, p.getZ(), 8 + (int) (6 * power), .5, .5, .5, 0);
            }
            case DOT -> {
                // Un haz de energía flojito: rápido de lanzar, pero hace poco daño
                sound(p, SoundEvents.AMETHYST_BLOCK_HIT, 1.8f);
                beam(p, dir, 20, ParticleTypes.END_ROD);
                LivingEntity target = lastTarget;
                lastTarget = null;
                if (target != null) target.hurt(p.damageSources().indirectMagic(p, p), 2.5f * power);
            }
            case SLASH -> {
                // Tajo fácil: daña a lo que tienes delante, a corta distancia
                sound(p, SoundEvents.PLAYER_ATTACK_SWEEP, 1.1f);
                for (LivingEntity e : around(p, 4.5)) {
                    Vec3 to = e.position().add(0, e.getBbHeight() / 2, 0).subtract(p.getEyePosition()).normalize();
                    if (to.dot(dir) < .5) continue;
                    e.hurt(p.damageSources().indirectMagic(p, p), 7 * power);
                    e.setDeltaMovement(e.getDeltaMovement().add(dir.x * .5 * power, .2, dir.z * .5 * power));
                    e.hurtMarked = true;
                }
                Vec3 front = p.getEyePosition().add(dir.scale(2.2));
                level.sendParticles(ParticleTypes.SWEEP_ATTACK, front.x, front.y, front.z, 1, 0, 0, 0, 0);
                level.sendParticles(ParticleTypes.CRIT, front.x, front.y, front.z, 14, .8, .4, .8, .2);
            }
            case STAR -> {
                // Difícil: llueven estrellas donde apuntas
                sound(p, SoundEvents.AMETHYST_BLOCK_RESONATE, 0.6f);
                Vec3 c = beam(p, dir, 28, ParticleTypes.END_ROD);
                lastTarget = null;
                for (int i = 0; i < 6; i++) {
                    Scheduler.in(4 + i * 8, () -> {
                        if (p.isRemoved()) return;
                        double a = p.getRandom().nextDouble() * Math.PI * 2, r = p.getRandom().nextDouble() * 3.5;
                        Vec3 at = c.add(Math.cos(a) * r, 0, Math.sin(a) * r);
                        for (int h = 0; h < 12; h++) {
                            level.sendParticles(ParticleTypes.FIREWORK, at.x, at.y + h, at.z, 1, 0.05, 0, 0.05, 0.01);
                        }
                        level.sendParticles(ParticleTypes.EXPLOSION, at.x, at.y + .3, at.z, 1, 0, 0, 0, 0);
                        level.playSound(null, at.x, at.y, at.z, SoundEvents.FIREWORK_ROCKET_BLAST, SoundSource.PLAYERS, 1.6f, 1f);
                        AABB box = new AABB(at, at).inflate(3);
                        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, box, e -> e != p && e.isAlive())) {
                            e.hurt(p.damageSources().indirectMagic(p, p), 7 * power);
                        }
                    });
                }
            }
            case SPIRAL -> {
                // Difícil: un vórtice que arrastra y daña durante unos segundos
                sound(p, SoundEvents.PORTAL_TRIGGER, 1.6f);
                Vec3 c = beam(p, dir, 20, ParticleTypes.PORTAL);
                lastTarget = null;
                for (int i = 0; i < 16; i++) {
                    final int n = i;
                    Scheduler.in(i * 5, () -> {
                        if (p.isRemoved()) return;
                        for (int k = 0; k < 14; k++) {
                            double a = n * .8 + k * Math.PI * 2 / 14, r = 1 + (k % 4) * .9;
                            level.sendParticles(ParticleTypes.PORTAL, c.x + Math.cos(a) * r, c.y + .3 + (k % 3) * .4,
                                    c.z + Math.sin(a) * r, 1, 0, 0, 0, 0);
                        }
                        AABB box = new AABB(c, c).inflate(7);
                        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, box, e -> e != p && e.isAlive())) {
                            Vec3 pull = c.subtract(e.position());
                            if (pull.length() > .6) {
                                e.setDeltaMovement(e.getDeltaMovement().add(pull.normalize().scale(.3)));
                                e.hurtMarked = true;
                            }
                            e.hurt(p.damageSources().indirectMagic(p, p), 1.5f * power);
                        }
                    });
                }
            }
        }
    }

    private static List<LivingEntity> around(ServerPlayer p, double radius) {
        AABB box = p.getBoundingBox().inflate(radius);
        return p.level().getEntitiesOfClass(LivingEntity.class, box, e -> e != p && e.isAlive());
    }

    public static LivingEntity lastTarget;

    /** Dibuja un rayo con partículas hasta el primer bloque o criatura. Devuelve el punto final. */
    public static Vec3 beam(ServerPlayer p, Vec3 dir, double range, ParticleOptions particle) {
        Vec3 from = p.getEyePosition();
        Vec3 to = from.add(dir.scale(range));
        HitResult wall = p.level().clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
        if (wall.getType() != HitResult.Type.MISS) to = wall.getLocation();
        AABB box = p.getBoundingBox().expandTowards(to.subtract(from)).inflate(1);
        EntityHitResult hit = ProjectileUtil.getEntityHitResult(p, from, to, box,
                e -> e instanceof LivingEntity && e.isPickable() && !e.isSpectator(), from.distanceToSqr(to));
        if (hit != null) to = hit.getLocation();
        Entity e = hit == null ? null : hit.getEntity();
        lastTarget = e instanceof LivingEntity living ? living : null;

        Vec3 delta = to.subtract(from);
        int steps = Math.max(1, (int) (delta.length() * 4));
        for (int i = 3; i < steps; i++) {
            Vec3 at = from.add(delta.scale((double) i / steps));
            double j = .12; // pequeño temblor para que parezca un rayo
            p.serverLevel().sendParticles(particle, at.x + (p.getRandom().nextDouble() - .5) * j,
                    at.y - .2 + (p.getRandom().nextDouble() - .5) * j, at.z + (p.getRandom().nextDouble() - .5) * j, 1, 0, 0, 0, 0);
        }
        return to;
    }
}
