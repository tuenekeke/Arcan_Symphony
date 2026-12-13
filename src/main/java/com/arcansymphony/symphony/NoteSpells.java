package com.arcansymphony.symphony;

import com.arcansymphony.spell.SpellCaster;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Efectos pequeños de las notas dibujadas con la flauta. Nada que ver con la potencia de una sinfonía. */
public final class NoteSpells {

    public static void run(ServerPlayer p, NoteSpell spell, Vec3 dir, float power) {
        ServerLevel level = p.serverLevel();
        switch (spell) {
            case QUARTER -> { // negra: golpe grave a corta distancia
                sound(p, SoundEvents.NOTE_BLOCK_BASS.value(), 0.6f);
                for (LivingEntity e : near(p, 4)) {
                    Vec3 away = e.position().subtract(p.position()).multiply(1, 0, 1).normalize();
                    e.hurt(p.damageSources().indirectMagic(p, p), 4 * power);
                    e.setDeltaMovement(e.getDeltaMovement().add(away.x * .8 * power, .3, away.z * .8 * power));
                    e.hurtMarked = true;
                }
                level.sendParticles(ParticleTypes.NOTE, p.getX(), p.getY() + 1, p.getZ(), 16, 1.5, .5, 1.5, 1);
            }
            case EIGHTH -> { // corchea: un dardo de sonido
                sound(p, SoundEvents.NOTE_BLOCK_FLUTE.value(), 1.6f);
                SpellCaster.beam(p, dir, 16, ParticleTypes.NOTE);
                LivingEntity target = SpellCaster.lastTarget;
                SpellCaster.lastTarget = null;
                if (target != null) target.hurt(p.damageSources().indirectMagic(p, p), 4 * power);
            }
            case BEAM -> { // dúo: un respiro
                sound(p, SoundEvents.NOTE_BLOCK_CHIME.value(), 1.4f);
                p.heal(4 * power);
                p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, (int) (160 * power), 0));
                level.sendParticles(ParticleTypes.NOTE, p.getX(), p.getY() + 1.5, p.getZ(), 10, .4, .4, .4, 1);
            }
            case WHOLE -> { // redonda: calma a los monstruos cercanos un momento
                sound(p, SoundEvents.NOTE_BLOCK_HARP.value(), 0.7f);
                for (LivingEntity e : near(p, 7)) {
                    if (!(e instanceof Enemy)) continue;
                    e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, (int) (80 * power), 1));
                    e.addEffect(new MobEffectInstance(MobEffects.GLOWING, (int) (120 * power)));
                }
                level.sendParticles(ParticleTypes.NOTE, p.getX(), p.getY() + 1, p.getZ(), 24, 3, .5, 3, 1);
            }
        }
    }

    private static void sound(ServerPlayer p, SoundEvent s, float pitch) {
        p.serverLevel().playSound(null, p.getX(), p.getY(), p.getZ(), s, SoundSource.PLAYERS, 1.5f, pitch);
    }

    private static java.util.List<LivingEntity> near(ServerPlayer p, double radius) {
        AABB box = p.getBoundingBox().inflate(radius);
        return p.level().getEntitiesOfClass(LivingEntity.class, box,
                e -> e != p && e.isAlive() && !(e instanceof Player));
    }
}
