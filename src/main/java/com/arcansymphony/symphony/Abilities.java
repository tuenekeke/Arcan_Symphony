package com.arcansymphony.symphony;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BoneMealItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Lo que pasa al terminar cada sinfonía. `power` va de 0.6 (justo) a 1.0 (perfecta). */
public final class Abilities {

    public static void run(ServerPlayer p, Song song, float power) {
        switch (song) {
            case STORM -> storm(p, power);
            case DAWN -> dawn(p, power);
            case SKY -> sky(p, power);
            case TITAN -> titan(p, power);
        }
    }

    private static void sound(ServerPlayer p, SoundEvent s, float pitch) {
        p.serverLevel().playSound(null, p.getX(), p.getY(), p.getZ(), s, SoundSource.PLAYERS, 2f, pitch);
    }

    private static List<LivingEntity> around(ServerPlayer p, double radius, boolean players) {
        AABB box = p.getBoundingBox().inflate(radius);
        return p.level().getEntitiesOfClass(LivingEntity.class, box,
                e -> e != p && e.isAlive() && (players || !(e instanceof Player)));
    }

    private static void bolt(ServerLevel level, Vec3 at) {
        LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(level);
        if (bolt != null) {
            bolt.moveTo(at);
            bolt.setVisualOnly(true); // solo efecto: el daño lo aplicamos nosotros, sin incendios
            level.addFreshEntity(bolt);
        }
    }

    // ---- Sinfonía de la tormenta: una tormenta que cae solo sobre los enemigos
    private static void storm(ServerPlayer p, float power) {
        ServerLevel level = p.serverLevel();
        level.setWeatherParameters(0, 3600, true, true);
        sound(p, SoundEvents.LIGHTNING_BOLT_THUNDER, 0.8f);
        for (int i = 0; i < 16; i++) {
            Scheduler.in(i * 5, () -> {
                if (p.isRemoved()) return;
                List<LivingEntity> foes = new ArrayList<>();
                for (LivingEntity e : around(p, 24, false)) if (e instanceof Enemy) foes.add(e);
                Collections.shuffle(foes);
                for (int k = 0; k < Math.min(3, foes.size()); k++) {
                    LivingEntity foe = foes.get(k);
                    bolt(level, foe.position());
                    foe.hurt(p.damageSources().indirectMagic(p, p), 14 * power);
                }
                // rayos de adorno alrededor
                double a = p.getRandom().nextDouble() * Math.PI * 2, r = 8 + p.getRandom().nextDouble() * 10;
                bolt(level, p.position().add(Math.cos(a) * r, 0, Math.sin(a) * r));
            });
        }
    }

    // ---- Sinfonía del amanecer: cura, amanece, despeja y hace crecer los cultivos
    private static void dawn(ServerPlayer p, float power) {
        ServerLevel level = p.serverLevel();
        sound(p, SoundEvents.BEACON_POWER_SELECT, 1.2f);
        sound(p, SoundEvents.AMETHYST_BLOCK_CHIME, 1.5f);
        for (LivingEntity e : around(p, 30, true)) {
            if (e instanceof Player) heal(e, power);
        }
        heal(p, power);
        long t = level.getDayTime(), inDay = t % 24000L;
        if (inDay >= 12000L) level.setDayTime(t - inDay + 24000L);
        level.setWeatherParameters(6000, 0, false, false);
        ItemStack meal = new ItemStack(Items.BONE_MEAL);
        for (int i = 0; i < 80; i++) {
            BlockPos pos = p.blockPosition().offset(p.getRandom().nextInt(17) - 8, p.getRandom().nextInt(5) - 2,
                    p.getRandom().nextInt(17) - 8);
            BoneMealItem.applyBonemeal(meal.copy(), level, pos, p);
        }
        level.sendParticles(ParticleTypes.END_ROD, p.getX(), p.getY() + 1, p.getZ(), 120, 4, 2, 4, .1);
    }

    private static void heal(LivingEntity e, float power) {
        e.heal(20 * power);
        e.addEffect(new MobEffectInstance(MobEffects.REGENERATION, (int) (300 * power), 1));
        e.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 600, 1));
        if (e.level() instanceof ServerLevel sl) {
            sl.sendParticles(ParticleTypes.HEART, e.getX(), e.getY() + 1.2, e.getZ(), 14, .5, .5, .5, 0);
        }
    }

    // ---- Sinfonía del cielo: vuelas, caes despacio y el viento aparta a los enemigos
    private static void sky(ServerPlayer p, float power) {
        ServerLevel level = p.serverLevel();
        sound(p, SoundEvents.FIREWORK_ROCKET_LAUNCH, 0.7f);
        sound(p, SoundEvents.ENDER_DRAGON_FLAP, 0.8f);
        for (LivingEntity e : around(p, 12, true)) if (e instanceof Player) lift(e, power);
        lift(p, power);
        for (LivingEntity e : around(p, 10, false)) {
            Vec3 away = e.position().subtract(p.position()).multiply(1, 0, 1).normalize();
            e.setDeltaMovement(e.getDeltaMovement().add(away.x * 1.6, .5, away.z * 1.6));
            e.hurtMarked = true;
        }
        for (int i = 0; i < 12; i++) {
            final double r = 1 + i * 0.8;
            Scheduler.in(i, () -> ring(level, p.position(), r, ParticleTypes.CLOUD));
        }
    }

    private static void lift(LivingEntity e, float power) {
        e.addEffect(new MobEffectInstance(MobEffects.LEVITATION, 100, 4));
        e.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, (int) (1200 * power)));
        e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 600, 1));
        e.fallDistance = 0;
    }

    // ---- Marcha del titán: onda de choque y fuerza de gigante
    private static void titan(ServerPlayer p, float power) {
        ServerLevel level = p.serverLevel();
        sound(p, SoundEvents.GENERIC_EXPLODE, 0.7f);
        level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, p.getX(), p.getY() + .2, p.getZ(), 1, 0, 0, 0, 0);
        for (LivingEntity e : around(p, 14, false)) {
            Vec3 away = e.position().subtract(p.position()).multiply(1, 0, 1).normalize();
            e.hurt(p.damageSources().indirectMagic(p, p), 16 * power);
            e.setDeltaMovement(e.getDeltaMovement().add(away.x * 1.6, 1.1 * power, away.z * 1.6));
            e.hurtMarked = true;
        }
        p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 600, 1));
        p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 600, 1));
        for (int i = 1; i <= 14; i++) {
            final double r = i;
            Scheduler.in(i, () -> ring(level, p.position(), r, ParticleTypes.CRIT));
        }
    }

    private static void ring(ServerLevel level, Vec3 c, double r, net.minecraft.core.particles.SimpleParticleType type) {
        int n = (int) (12 + r * 6);
        for (int i = 0; i < n; i++) {
            double a = Math.PI * 2 * i / n;
            level.sendParticles(type, c.x + Math.cos(a) * r, c.y + .2, c.z + Math.sin(a) * r, 1, 0, .05, 0, .02);
        }
    }
}
