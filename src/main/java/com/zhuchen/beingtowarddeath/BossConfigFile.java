package com.zhuchen.beingtowarddeath;

import java.util.ArrayList;
import java.util.List;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.ModLoadingContext;
import net.neoforged.fml.event.config.ModConfigEvent;
import net.neoforged.neoforge.common.ModConfigSpec;

/** 幽冥之主与精英怪物可配置数值。所有默认值保持设计文档与当前实现不变。 */
public final class BossConfigFile {
    private static final List<Runnable> APPLY = new ArrayList<>();
    public static final ModConfigSpec SPEC = create();

    private BossConfigFile() {
    }

    public static void register(ModLoadingContext context) {
        context.getActiveContainer().registerConfig(ModConfig.Type.COMMON, SPEC);
    }

    private static ModConfigSpec create() {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();
        {
            final ModConfigSpec.ConfigValue<Double> phase1_aoe_health_value = builder.defineInRange("phase1_aoe_health", (double) BossConfig.PHASE1_AOE_HEALTH, 0.0D, 100000.0D);
            APPLY.add(() -> BossConfig.PHASE1_AOE_HEALTH = phase1_aoe_health_value.get().floatValue());
        }
        {
            final ModConfigSpec.ConfigValue<Double> phase1_end_health_value = builder.defineInRange("phase1_end_health", (double) BossConfig.PHASE1_END_HEALTH, 0.0D, 100000.0D);
            APPLY.add(() -> BossConfig.PHASE1_END_HEALTH = phase1_end_health_value.get().floatValue());
        }
        {
            final ModConfigSpec.ConfigValue<Double> phase2_cast_health_value = builder.defineInRange("phase2_cast_health", (double) BossConfig.PHASE2_CAST_HEALTH, 0.0D, 100000.0D);
            APPLY.add(() -> BossConfig.PHASE2_CAST_HEALTH = phase2_cast_health_value.get().floatValue());
        }
        {
            final ModConfigSpec.ConfigValue<Double> damage_cap_value = builder.defineInRange("damage_cap", (double) BossConfig.DAMAGE_CAP, 0.0D, 100000.0D);
            APPLY.add(() -> BossConfig.DAMAGE_CAP = damage_cap_value.get().floatValue());
        }
        {
            final ModConfigSpec.ConfigValue<Integer> damage_gate_ticks_value = builder.defineInRange("damage_gate_ticks", BossConfig.DAMAGE_GATE_TICKS, 0, 72000);
            APPLY.add(() -> BossConfig.DAMAGE_GATE_TICKS = damage_gate_ticks_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Integer> shield_layers_value = builder.defineInRange("shield_layers", BossConfig.SHIELD_LAYERS, 0, 1000);
            APPLY.add(() -> BossConfig.SHIELD_LAYERS = shield_layers_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Integer> shield_opening_ticks_value = builder.defineInRange("shield_opening_ticks", BossConfig.SHIELD_OPENING_TICKS, 0, 72000);
            APPLY.add(() -> BossConfig.SHIELD_OPENING_TICKS = shield_opening_ticks_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Integer> shield_color_ticks_value = builder.defineInRange("shield_color_ticks", BossConfig.SHIELD_COLOR_TICKS, 1, 72000);
            APPLY.add(() -> BossConfig.SHIELD_COLOR_TICKS = shield_color_ticks_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Integer> shield_recovery_ticks_value = builder.defineInRange("shield_recovery_ticks", BossConfig.SHIELD_RECOVERY_TICKS, 0, 72000);
            APPLY.add(() -> BossConfig.SHIELD_RECOVERY_TICKS = shield_recovery_ticks_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Integer> environment_interval_ticks_value = builder.defineInRange("environment_interval_ticks", BossConfig.ENVIRONMENT_INTERVAL_TICKS, 1, 72000);
            APPLY.add(() -> BossConfig.ENVIRONMENT_INTERVAL_TICKS = environment_interval_ticks_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Integer> environment_effect_ticks_value = builder.defineInRange("environment_effect_ticks", BossConfig.ENVIRONMENT_EFFECT_TICKS, 1, 72000);
            APPLY.add(() -> BossConfig.ENVIRONMENT_EFFECT_TICKS = environment_effect_ticks_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Integer> reward_ticks_value = builder.defineInRange("reward_ticks", BossConfig.REWARD_TICKS, 0, 72000);
            APPLY.add(() -> BossConfig.REWARD_TICKS = reward_ticks_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Integer> phase1_slash_damage_value = builder.defineInRange("phase1_slash_damage", BossConfig.PHASE1_SLASH_DAMAGE, 0, 10000);
            APPLY.add(() -> BossConfig.PHASE1_SLASH_DAMAGE = phase1_slash_damage_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Integer> aoe_min_zones_value = builder.defineInRange("aoe_min_zones", BossConfig.AOE_MIN_ZONES, 1, 256);
            APPLY.add(() -> BossConfig.AOE_MIN_ZONES = aoe_min_zones_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Integer> aoe_max_zones_value = builder.defineInRange("aoe_max_zones", BossConfig.AOE_MAX_ZONES, 1, 256);
            APPLY.add(() -> BossConfig.AOE_MAX_ZONES = aoe_max_zones_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Integer> aoe_zone_size_value = builder.defineInRange("aoe_zone_size", BossConfig.AOE_ZONE_SIZE, 1, 64);
            APPLY.add(() -> BossConfig.AOE_ZONE_SIZE = aoe_zone_size_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Integer> aoe_windup_ticks_value = builder.defineInRange("aoe_windup_ticks", BossConfig.AOE_WINDUP_TICKS, 0, 72000);
            APPLY.add(() -> BossConfig.AOE_WINDUP_TICKS = aoe_windup_ticks_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Integer> aoe_min_hits_value = builder.defineInRange("aoe_min_hits", BossConfig.AOE_MIN_HITS, 1, 256);
            APPLY.add(() -> BossConfig.AOE_MIN_HITS = aoe_min_hits_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Integer> aoe_max_hits_value = builder.defineInRange("aoe_max_hits", BossConfig.AOE_MAX_HITS, 1, 256);
            APPLY.add(() -> BossConfig.AOE_MAX_HITS = aoe_max_hits_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Integer> aoe_min_damage_value = builder.defineInRange("aoe_min_damage", BossConfig.AOE_MIN_DAMAGE, 0, 10000);
            APPLY.add(() -> BossConfig.AOE_MIN_DAMAGE = aoe_min_damage_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Integer> aoe_max_damage_value = builder.defineInRange("aoe_max_damage", BossConfig.AOE_MAX_DAMAGE, 0, 10000);
            APPLY.add(() -> BossConfig.AOE_MAX_DAMAGE = aoe_max_damage_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Integer> summon_waves_value = builder.defineInRange("summon_waves", BossConfig.SUMMON_WAVES, 1, 256);
            APPLY.add(() -> BossConfig.SUMMON_WAVES = summon_waves_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Integer> wave_min_mobs_value = builder.defineInRange("wave_min_mobs", BossConfig.WAVE_MIN_MOBS, 1, 256);
            APPLY.add(() -> BossConfig.WAVE_MIN_MOBS = wave_min_mobs_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Integer> wave_max_mobs_value = builder.defineInRange("wave_max_mobs", BossConfig.WAVE_MAX_MOBS, 1, 256);
            APPLY.add(() -> BossConfig.WAVE_MAX_MOBS = wave_max_mobs_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Integer> phase2_slash_min_damage_value = builder.defineInRange("phase2_slash_min_damage", BossConfig.PHASE2_SLASH_MIN_DAMAGE, 0, 10000);
            APPLY.add(() -> BossConfig.PHASE2_SLASH_MIN_DAMAGE = phase2_slash_min_damage_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Integer> phase2_slash_max_damage_value = builder.defineInRange("phase2_slash_max_damage", BossConfig.PHASE2_SLASH_MAX_DAMAGE, 0, 10000);
            APPLY.add(() -> BossConfig.PHASE2_SLASH_MAX_DAMAGE = phase2_slash_max_damage_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Integer> missile_min_count_value = builder.defineInRange("missile_min_count", BossConfig.MISSILE_MIN_COUNT, 1, 256);
            APPLY.add(() -> BossConfig.MISSILE_MIN_COUNT = missile_min_count_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Integer> missile_max_count_value = builder.defineInRange("missile_max_count", BossConfig.MISSILE_MAX_COUNT, 1, 256);
            APPLY.add(() -> BossConfig.MISSILE_MAX_COUNT = missile_max_count_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Integer> cast_windup_ticks_value = builder.defineInRange("cast_windup_ticks", BossConfig.CAST_WINDUP_TICKS, 0, 72000);
            APPLY.add(() -> BossConfig.CAST_WINDUP_TICKS = cast_windup_ticks_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Double> cast_radius_value = builder.defineInRange("cast_radius", (double) BossConfig.CAST_RADIUS, 0.0D, 256.0D);
            APPLY.add(() -> BossConfig.CAST_RADIUS = cast_radius_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Integer> cast_min_hits_value = builder.defineInRange("cast_min_hits", BossConfig.CAST_MIN_HITS, 1, 256);
            APPLY.add(() -> BossConfig.CAST_MIN_HITS = cast_min_hits_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Integer> cast_max_hits_value = builder.defineInRange("cast_max_hits", BossConfig.CAST_MAX_HITS, 1, 256);
            APPLY.add(() -> BossConfig.CAST_MAX_HITS = cast_max_hits_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Double> cast_damage_value = builder.defineInRange("cast_damage", (double) BossConfig.CAST_DAMAGE, 0.0D, 100000.0D);
            APPLY.add(() -> BossConfig.CAST_DAMAGE = cast_damage_value.get().floatValue());
        }
        {
            final ModConfigSpec.ConfigValue<Integer> field_weight_arrow_value = builder.defineInRange("field_weight_arrow", BossConfig.FIELD_WEIGHT_ARROW, 0, 10000);
            APPLY.add(() -> BossConfig.FIELD_WEIGHT_ARROW = field_weight_arrow_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Integer> field_weight_tipped_arrow_value = builder.defineInRange("field_weight_tipped_arrow", BossConfig.FIELD_WEIGHT_TIPPED_ARROW, 0, 10000);
            APPLY.add(() -> BossConfig.FIELD_WEIGHT_TIPPED_ARROW = field_weight_tipped_arrow_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Integer> field_weight_potion_value = builder.defineInRange("field_weight_potion", BossConfig.FIELD_WEIGHT_POTION, 0, 10000);
            APPLY.add(() -> BossConfig.FIELD_WEIGHT_POTION = field_weight_potion_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Integer> field_weight_projectile_value = builder.defineInRange("field_weight_projectile", BossConfig.FIELD_WEIGHT_PROJECTILE, 0, 10000);
            APPLY.add(() -> BossConfig.FIELD_WEIGHT_PROJECTILE = field_weight_projectile_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Integer> aoe_interval_slow_ticks_value = builder.defineInRange("aoe_interval_slow_ticks", BossConfig.AOE_INTERVAL_SLOW_TICKS, 1, 72000);
            APPLY.add(() -> BossConfig.AOE_INTERVAL_SLOW_TICKS = aoe_interval_slow_ticks_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Integer> aoe_interval_fast_ticks_value = builder.defineInRange("aoe_interval_fast_ticks", BossConfig.AOE_INTERVAL_FAST_TICKS, 1, 72000);
            APPLY.add(() -> BossConfig.AOE_INTERVAL_FAST_TICKS = aoe_interval_fast_ticks_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Integer> youming_theme_ticks_value = builder.defineInRange("youming_theme_ticks", BossConfig.YOUMING_THEME_TICKS, 1, 72000);
            APPLY.add(() -> BossConfig.YOUMING_THEME_TICKS = youming_theme_ticks_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Double> phase1_slash_range_value = builder.defineInRange("phase1_slash_range", (double) BossConfig.PHASE1_SLASH_RANGE, 0.0D, 256.0D);
            APPLY.add(() -> BossConfig.PHASE1_SLASH_RANGE = phase1_slash_range_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Double> slash_range_value = builder.defineInRange("slash_range", (double) BossConfig.SLASH_RANGE, 0.0D, 256.0D);
            APPLY.add(() -> BossConfig.SLASH_RANGE = slash_range_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Double> slash_knockback_value = builder.defineInRange("slash_knockback", (double) BossConfig.SLASH_KNOCKBACK, 0.0D, 1000.0D);
            APPLY.add(() -> BossConfig.SLASH_KNOCKBACK = slash_knockback_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Integer> slash_cooldown_ticks_value = builder.defineInRange("slash_cooldown_ticks", BossConfig.SLASH_COOLDOWN_TICKS, 0, 72000);
            APPLY.add(() -> BossConfig.SLASH_COOLDOWN_TICKS = slash_cooldown_ticks_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Double> field_start_per_second_value = builder.defineInRange("field_start_per_second", (double) BossConfig.FIELD_START_PER_SECOND, 0.0D, 10000.0D);
            APPLY.add(() -> BossConfig.FIELD_START_PER_SECOND = field_start_per_second_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Double> field_end_per_second_value = builder.defineInRange("field_end_per_second", (double) BossConfig.FIELD_END_PER_SECOND, 0.0D, 10000.0D);
            APPLY.add(() -> BossConfig.FIELD_END_PER_SECOND = field_end_per_second_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Integer> field_ramp_ticks_value = builder.defineInRange("field_ramp_ticks", BossConfig.FIELD_RAMP_TICKS, 1, 72000);
            APPLY.add(() -> BossConfig.FIELD_RAMP_TICKS = field_ramp_ticks_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Integer> action_cooldown_ticks_value = builder.defineInRange("action_cooldown_ticks", BossConfig.ACTION_COOLDOWN_TICKS, 0, 72000);
            APPLY.add(() -> BossConfig.ACTION_COOLDOWN_TICKS = action_cooldown_ticks_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Integer> missile_interval_ticks_value = builder.defineInRange("missile_interval_ticks", BossConfig.MISSILE_INTERVAL_TICKS, 0, 72000);
            APPLY.add(() -> BossConfig.MISSILE_INTERVAL_TICKS = missile_interval_ticks_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Integer> cast_hit_interval_ticks_value = builder.defineInRange("cast_hit_interval_ticks", BossConfig.CAST_HIT_INTERVAL_TICKS, 0, 72000);
            APPLY.add(() -> BossConfig.CAST_HIT_INTERVAL_TICKS = cast_hit_interval_ticks_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Integer> cast_cooldown_ticks_value = builder.defineInRange("cast_cooldown_ticks", BossConfig.CAST_COOLDOWN_TICKS, 0, 72000);
            APPLY.add(() -> BossConfig.CAST_COOLDOWN_TICKS = cast_cooldown_ticks_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Double> dodge_chance_value = builder.defineInRange("dodge_chance", (double) BossConfig.DODGE_CHANCE, 0.0D, 1.0D);
            APPLY.add(() -> BossConfig.DODGE_CHANCE = dodge_chance_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Double> dodge_min_distance_value = builder.defineInRange("dodge_min_distance", (double) BossConfig.DODGE_MIN_DISTANCE, 0.0D, 256.0D);
            APPLY.add(() -> BossConfig.DODGE_MIN_DISTANCE = dodge_min_distance_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Double> dodge_max_distance_value = builder.defineInRange("dodge_max_distance", (double) BossConfig.DODGE_MAX_DISTANCE, 0.0D, 256.0D);
            APPLY.add(() -> BossConfig.DODGE_MAX_DISTANCE = dodge_max_distance_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Double> approach_teleport_chance_value = builder.defineInRange("approach_teleport_chance", (double) BossConfig.APPROACH_TELEPORT_CHANCE, 0.0D, 1.0D);
            APPLY.add(() -> BossConfig.APPROACH_TELEPORT_CHANCE = approach_teleport_chance_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Double> approach_distance_value = builder.defineInRange("approach_distance", (double) BossConfig.APPROACH_DISTANCE, 0.0D, 256.0D);
            APPLY.add(() -> BossConfig.APPROACH_DISTANCE = approach_distance_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Double> wave_min_distance_value = builder.defineInRange("wave_min_distance", (double) BossConfig.WAVE_MIN_DISTANCE, 0.0D, 256.0D);
            APPLY.add(() -> BossConfig.WAVE_MIN_DISTANCE = wave_min_distance_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Double> wave_max_distance_value = builder.defineInRange("wave_max_distance", (double) BossConfig.WAVE_MAX_DISTANCE, 0.0D, 256.0D);
            APPLY.add(() -> BossConfig.WAVE_MAX_DISTANCE = wave_max_distance_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Double> wave_follow_range_value = builder.defineInRange("wave_follow_range", BossConfig.WAVE_FOLLOW_RANGE, 0.0D, 2048.0D);
            APPLY.add(() -> BossConfig.WAVE_FOLLOW_RANGE = wave_follow_range_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Double> elite_easy_chance_value = builder.defineInRange("elite_easy_chance", BossConfig.ELITE_EASY_CHANCE, 0.0D, 1.0D);
            APPLY.add(() -> BossConfig.ELITE_EASY_CHANCE = elite_easy_chance_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Double> elite_normal_chance_value = builder.defineInRange("elite_normal_chance", BossConfig.ELITE_NORMAL_CHANCE, 0.0D, 1.0D);
            APPLY.add(() -> BossConfig.ELITE_NORMAL_CHANCE = elite_normal_chance_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Double> elite_hard_chance_value = builder.defineInRange("elite_hard_chance", BossConfig.ELITE_HARD_CHANCE, 0.0D, 1.0D);
            APPLY.add(() -> BossConfig.ELITE_HARD_CHANCE = elite_hard_chance_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Double> elite_reduction_min_value = builder.defineInRange("elite_reduction_min", (double) BossConfig.ELITE_REDUCTION_MIN, 0.0D, 1.0D);
            APPLY.add(() -> BossConfig.ELITE_REDUCTION_MIN = elite_reduction_min_value.get().floatValue());
        }
        {
            final ModConfigSpec.ConfigValue<Double> elite_reduction_max_value = builder.defineInRange("elite_reduction_max", (double) BossConfig.ELITE_REDUCTION_MAX, 0.0D, 1.0D);
            APPLY.add(() -> BossConfig.ELITE_REDUCTION_MAX = elite_reduction_max_value.get().floatValue());
        }
        {
            final ModConfigSpec.ConfigValue<Double> elite_extra_immunity_chance_value = builder.defineInRange("elite_extra_immunity_chance", BossConfig.ELITE_EXTRA_IMMUNITY_CHANCE, 0.0D, 1.0D);
            APPLY.add(() -> BossConfig.ELITE_EXTRA_IMMUNITY_CHANCE = elite_extra_immunity_chance_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Double> elite_extra_immunity_decay_value = builder.defineInRange("elite_extra_immunity_decay", BossConfig.ELITE_EXTRA_IMMUNITY_DECAY, 0.0D, 1.0D);
            APPLY.add(() -> BossConfig.ELITE_EXTRA_IMMUNITY_DECAY = elite_extra_immunity_decay_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Double> elite_extra_attack_ratio_value = builder.defineInRange("elite_extra_attack_ratio", (double) BossConfig.ELITE_EXTRA_ATTACK_RATIO, 0.0D, 10.0D);
            APPLY.add(() -> BossConfig.ELITE_EXTRA_ATTACK_RATIO = elite_extra_attack_ratio_value.get().floatValue());
        }
        {
            final ModConfigSpec.ConfigValue<Double> elite_special_attack_chance_value = builder.defineInRange("elite_special_attack_chance", BossConfig.ELITE_SPECIAL_ATTACK_CHANCE, 0.0D, 1.0D);
            APPLY.add(() -> BossConfig.ELITE_SPECIAL_ATTACK_CHANCE = elite_special_attack_chance_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Double> elite_crystal_drop_chance_value = builder.defineInRange("elite_crystal_drop_chance", BossConfig.ELITE_CRYSTAL_DROP_CHANCE, 0.0D, 1.0D);
            APPLY.add(() -> BossConfig.ELITE_CRYSTAL_DROP_CHANCE = elite_crystal_drop_chance_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Double> elite_white_attack_speed_multiplier_value = builder.defineInRange("elite_white_attack_speed_multiplier", (double) BossConfig.ELITE_WHITE_ATTACK_SPEED_MULTIPLIER, 0.1D, 10.0D);
            APPLY.add(() -> BossConfig.ELITE_WHITE_ATTACK_SPEED_MULTIPLIER = elite_white_attack_speed_multiplier_value.get().floatValue());
        }
        {
            final ModConfigSpec.ConfigValue<Double> ouroboros_missing_health_bonus_value = builder.defineInRange("ouroboros_missing_health_bonus", (double) BossConfig.OUROBOROS_MISSING_HEALTH_BONUS, 0.0D, 100.0D);
            APPLY.add(() -> BossConfig.OUROBOROS_MISSING_HEALTH_BONUS = ouroboros_missing_health_bonus_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Integer> ouroboros_cooldown_ticks_value = builder.defineInRange("ouroboros_cooldown_ticks", BossConfig.OUROBOROS_COOLDOWN_TICKS, 0, 72000);
            APPLY.add(() -> BossConfig.OUROBOROS_COOLDOWN_TICKS = ouroboros_cooldown_ticks_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Integer> ouroboros_invulnerable_ticks_value = builder.defineInRange("ouroboros_invulnerable_ticks", BossConfig.OUROBOROS_INVULNERABLE_TICKS, 0, 72000);
            APPLY.add(() -> BossConfig.OUROBOROS_INVULNERABLE_TICKS = ouroboros_invulnerable_ticks_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Integer> ouroboros_resistance_ticks_value = builder.defineInRange("ouroboros_resistance_ticks", BossConfig.OUROBOROS_RESISTANCE_TICKS, 0, 72000);
            APPLY.add(() -> BossConfig.OUROBOROS_RESISTANCE_TICKS = ouroboros_resistance_ticks_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Integer> ouroboros_resistance_amplifier_value = builder.defineInRange("ouroboros_resistance_amplifier", BossConfig.OUROBOROS_RESISTANCE_AMPLIFIER, 0, 255);
            APPLY.add(() -> BossConfig.OUROBOROS_RESISTANCE_AMPLIFIER = ouroboros_resistance_amplifier_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Double> ouroboros_survive_health_value = builder.defineInRange("ouroboros_survive_health", (double) BossConfig.OUROBOROS_SURVIVE_HEALTH, 0.0D, 100000.0D);
            APPLY.add(() -> BossConfig.OUROBOROS_SURVIVE_HEALTH = ouroboros_survive_health_value.get().floatValue());
        }
        {
            final ModConfigSpec.ConfigValue<Double> eye_frozen_damage_multiplier_value = builder.defineInRange("eye_frozen_damage_multiplier", (double) BossConfig.EYE_FROZEN_DAMAGE_MULTIPLIER, 0.0D, 1000.0D);
            APPLY.add(() -> BossConfig.EYE_FROZEN_DAMAGE_MULTIPLIER = eye_frozen_damage_multiplier_value.get().floatValue());
        }
        {
            final ModConfigSpec.ConfigValue<Double> eye_shatter_damage_ratio_value = builder.defineInRange("eye_shatter_damage_ratio", (double) BossConfig.EYE_SHATTER_DAMAGE_RATIO, 0.0D, 100.0D);
            APPLY.add(() -> BossConfig.EYE_SHATTER_DAMAGE_RATIO = eye_shatter_damage_ratio_value.get().floatValue());
        }
        {
            final ModConfigSpec.ConfigValue<Double> eye_shatter_radius_value = builder.defineInRange("eye_shatter_radius", (double) BossConfig.EYE_SHATTER_RADIUS, 0.0D, 256.0D);
            APPLY.add(() -> BossConfig.EYE_SHATTER_RADIUS = eye_shatter_radius_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Double> eye_splash_damage_ratio_value = builder.defineInRange("eye_splash_damage_ratio", (double) BossConfig.EYE_SPLASH_DAMAGE_RATIO, 0.0D, 100.0D);
            APPLY.add(() -> BossConfig.EYE_SPLASH_DAMAGE_RATIO = eye_splash_damage_ratio_value.get().floatValue());
        }
        {
            final ModConfigSpec.ConfigValue<Double> eye_splash_radius_value = builder.defineInRange("eye_splash_radius", (double) BossConfig.EYE_SPLASH_RADIUS, 0.0D, 256.0D);
            APPLY.add(() -> BossConfig.EYE_SPLASH_RADIUS = eye_splash_radius_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Double> death_ring_reduction_per_death_value = builder.defineInRange("death_ring_reduction_per_death", (double) BossConfig.DEATH_RING_REDUCTION_PER_DEATH, 0.0D, 1.0D);
            APPLY.add(() -> BossConfig.DEATH_RING_REDUCTION_PER_DEATH = death_ring_reduction_per_death_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Double> death_ring_reduction_cap_value = builder.defineInRange("death_ring_reduction_cap", (double) BossConfig.DEATH_RING_REDUCTION_CAP, 0.0D, 1.0D);
            APPLY.add(() -> BossConfig.DEATH_RING_REDUCTION_CAP = death_ring_reduction_cap_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Integer> death_ring_lock_wear_ticks_value = builder.defineInRange("death_ring_lock_wear_ticks", BossConfig.DEATH_RING_LOCK_WEAR_TICKS, 0, 72000);
            APPLY.add(() -> BossConfig.DEATH_RING_LOCK_WEAR_TICKS = death_ring_lock_wear_ticks_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Integer> death_ring_penalty_interval_ticks_value = builder.defineInRange("death_ring_penalty_interval_ticks", BossConfig.DEATH_RING_PENALTY_INTERVAL_TICKS, 1, 72000);
            APPLY.add(() -> BossConfig.DEATH_RING_PENALTY_INTERVAL_TICKS = death_ring_penalty_interval_ticks_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Integer> death_ring_penalty_duration_ticks_value = builder.defineInRange("death_ring_penalty_duration_ticks", BossConfig.DEATH_RING_PENALTY_DURATION_TICKS, 1, 72000);
            APPLY.add(() -> BossConfig.DEATH_RING_PENALTY_DURATION_TICKS = death_ring_penalty_duration_ticks_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Integer> death_ring_weakness_wear_ticks_value = builder.defineInRange("death_ring_weakness_wear_ticks", BossConfig.DEATH_RING_WEAKNESS_WEAR_TICKS, 0, 72000);
            APPLY.add(() -> BossConfig.DEATH_RING_WEAKNESS_WEAR_TICKS = death_ring_weakness_wear_ticks_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Integer> death_ring_slowness_wear_ticks_value = builder.defineInRange("death_ring_slowness_wear_ticks", BossConfig.DEATH_RING_SLOWNESS_WEAR_TICKS, 0, 72000);
            APPLY.add(() -> BossConfig.DEATH_RING_SLOWNESS_WEAR_TICKS = death_ring_slowness_wear_ticks_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Integer> death_ring_mining_fatigue_wear_ticks_value = builder.defineInRange("death_ring_mining_fatigue_wear_ticks", BossConfig.DEATH_RING_MINING_FATIGUE_WEAR_TICKS, 0, 72000);
            APPLY.add(() -> BossConfig.DEATH_RING_MINING_FATIGUE_WEAR_TICKS = death_ring_mining_fatigue_wear_ticks_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Integer> death_ring_wither_wear_ticks_value = builder.defineInRange("death_ring_wither_wear_ticks", BossConfig.DEATH_RING_WITHER_WEAR_TICKS, 0, 72000);
            APPLY.add(() -> BossConfig.DEATH_RING_WITHER_WEAR_TICKS = death_ring_wither_wear_ticks_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Double> paper_rose_xp_absorption_value = builder.defineInRange("paper_rose_xp_absorption", BossConfig.PAPER_ROSE_XP_ABSORPTION, 0.0D, 1.0D);
            APPLY.add(() -> BossConfig.PAPER_ROSE_XP_ABSORPTION = paper_rose_xp_absorption_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Integer> paper_rose_xp_per_level_value = builder.defineInRange("paper_rose_xp_per_level", BossConfig.PAPER_ROSE_XP_PER_LEVEL, 1, 100000);
            APPLY.add(() -> BossConfig.PAPER_ROSE_XP_PER_LEVEL = paper_rose_xp_per_level_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Double> white_rose_damage_per_type_value = builder.defineInRange("white_rose_damage_per_type", (double) BossConfig.WHITE_ROSE_DAMAGE_PER_TYPE, 0.0D, 1.0D);
            APPLY.add(() -> BossConfig.WHITE_ROSE_DAMAGE_PER_TYPE = white_rose_damage_per_type_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Double> white_rose_level1_damage_bonus_value = builder.defineInRange("white_rose_level1_damage_bonus", (double) BossConfig.WHITE_ROSE_LEVEL1_DAMAGE_BONUS, 0.0D, 10.0D);
            APPLY.add(() -> BossConfig.WHITE_ROSE_LEVEL1_DAMAGE_BONUS = white_rose_level1_damage_bonus_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Double> white_rose_level2_damage_reduction_value = builder.defineInRange("white_rose_level2_damage_reduction", (double) BossConfig.WHITE_ROSE_LEVEL2_DAMAGE_REDUCTION, 0.0D, 1.0D);
            APPLY.add(() -> BossConfig.WHITE_ROSE_LEVEL2_DAMAGE_REDUCTION = white_rose_level2_damage_reduction_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Double> white_rose_level3_heal_value = builder.defineInRange("white_rose_level3_heal", (double) BossConfig.WHITE_ROSE_LEVEL3_HEAL, 0.0D, 1000.0D);
            APPLY.add(() -> BossConfig.WHITE_ROSE_LEVEL3_HEAL = white_rose_level3_heal_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Double> white_rose_level4_radius_value = builder.defineInRange("white_rose_level4_radius", (double) BossConfig.WHITE_ROSE_LEVEL4_RADIUS, 0.0D, 256.0D);
            APPLY.add(() -> BossConfig.WHITE_ROSE_LEVEL4_RADIUS = white_rose_level4_radius_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Integer> white_rose_level4_slowness_ticks_value = builder.defineInRange("white_rose_level4_slowness_ticks", BossConfig.WHITE_ROSE_LEVEL4_SLOWNESS_TICKS, 0, 72000);
            APPLY.add(() -> BossConfig.WHITE_ROSE_LEVEL4_SLOWNESS_TICKS = white_rose_level4_slowness_ticks_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Double> white_rose_purify_health_divisor_value = builder.defineInRange("white_rose_purify_health_divisor", (double) BossConfig.WHITE_ROSE_PURIFY_HEALTH_DIVISOR, 0.01D, 10000.0D);
            APPLY.add(() -> BossConfig.WHITE_ROSE_PURIFY_HEALTH_DIVISOR = white_rose_purify_health_divisor_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Integer> white_rose_purify_level1_value = builder.defineInRange("white_rose_purify_level1", BossConfig.WHITE_ROSE_PURIFY_LEVEL1, 0, 100000);
            APPLY.add(() -> BossConfig.WHITE_ROSE_PURIFY_LEVEL1 = white_rose_purify_level1_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Integer> white_rose_purify_level2_value = builder.defineInRange("white_rose_purify_level2", BossConfig.WHITE_ROSE_PURIFY_LEVEL2, 0, 100000);
            APPLY.add(() -> BossConfig.WHITE_ROSE_PURIFY_LEVEL2 = white_rose_purify_level2_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Integer> white_rose_purify_level3_value = builder.defineInRange("white_rose_purify_level3", BossConfig.WHITE_ROSE_PURIFY_LEVEL3, 0, 100000);
            APPLY.add(() -> BossConfig.WHITE_ROSE_PURIFY_LEVEL3 = white_rose_purify_level3_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Integer> white_rose_purify_level4_value = builder.defineInRange("white_rose_purify_level4", BossConfig.WHITE_ROSE_PURIFY_LEVEL4, 0, 100000);
            APPLY.add(() -> BossConfig.WHITE_ROSE_PURIFY_LEVEL4 = white_rose_purify_level4_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Integer> white_rose_purify_level5_value = builder.defineInRange("white_rose_purify_level5", BossConfig.WHITE_ROSE_PURIFY_LEVEL5, 0, 100000);
            APPLY.add(() -> BossConfig.WHITE_ROSE_PURIFY_LEVEL5 = white_rose_purify_level5_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Integer> white_rose_wither_purify_value = builder.defineInRange("white_rose_wither_purify", BossConfig.WHITE_ROSE_WITHER_PURIFY, 0, 1000000);
            APPLY.add(() -> BossConfig.WHITE_ROSE_WITHER_PURIFY = white_rose_wither_purify_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Double> red_rose_lifesteal_ratio_value = builder.defineInRange("red_rose_lifesteal_ratio", (double) BossConfig.RED_ROSE_LIFESTEAL_RATIO, 0.0D, 10.0D);
            APPLY.add(() -> BossConfig.RED_ROSE_LIFESTEAL_RATIO = red_rose_lifesteal_ratio_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Integer> red_rose_initial_blood_value = builder.defineInRange("red_rose_initial_blood", BossConfig.RED_ROSE_INITIAL_BLOOD, 0, 100000);
            APPLY.add(() -> BossConfig.RED_ROSE_INITIAL_BLOOD = red_rose_initial_blood_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Integer> red_rose_decay_ticks_value = builder.defineInRange("red_rose_decay_ticks", BossConfig.RED_ROSE_DECAY_TICKS, 1, 72000);
            APPLY.add(() -> BossConfig.RED_ROSE_DECAY_TICKS = red_rose_decay_ticks_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Double> red_rose_overflow_damage_divisor_value = builder.defineInRange("red_rose_overflow_damage_divisor", (double) BossConfig.RED_ROSE_OVERFLOW_DAMAGE_DIVISOR, 0.01D, 1000.0D);
            APPLY.add(() -> BossConfig.RED_ROSE_OVERFLOW_DAMAGE_DIVISOR = red_rose_overflow_damage_divisor_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Double> red_rose_kill_heal_value = builder.defineInRange("red_rose_kill_heal", (double) BossConfig.RED_ROSE_KILL_HEAL, 0.0D, 1000.0D);
            APPLY.add(() -> BossConfig.RED_ROSE_KILL_HEAL = red_rose_kill_heal_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Double> red_rose_attack_bonus_value = builder.defineInRange("red_rose_attack_bonus", (double) BossConfig.RED_ROSE_ATTACK_BONUS, 0.0D, 10.0D);
            APPLY.add(() -> BossConfig.RED_ROSE_ATTACK_BONUS = red_rose_attack_bonus_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Double> red_rose_attack_speed_bonus_value = builder.defineInRange("red_rose_attack_speed_bonus", (double) BossConfig.RED_ROSE_ATTACK_SPEED_BONUS, 0.0D, 10.0D);
            APPLY.add(() -> BossConfig.RED_ROSE_ATTACK_SPEED_BONUS = red_rose_attack_speed_bonus_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Double> red_rose_damage_reduction_value = builder.defineInRange("red_rose_damage_reduction", (double) BossConfig.RED_ROSE_DAMAGE_REDUCTION, 0.0D, 1.0D);
            APPLY.add(() -> BossConfig.RED_ROSE_DAMAGE_REDUCTION = red_rose_damage_reduction_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Double> red_rose_low_blood_damage_value = builder.defineInRange("red_rose_low_blood_damage", (double) BossConfig.RED_ROSE_LOW_BLOOD_DAMAGE, 0.0D, 1000.0D);
            APPLY.add(() -> BossConfig.RED_ROSE_LOW_BLOOD_DAMAGE = red_rose_low_blood_damage_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Integer> red_rose_low_blood_interval_ticks_value = builder.defineInRange("red_rose_low_blood_interval_ticks", BossConfig.RED_ROSE_LOW_BLOOD_INTERVAL_TICKS, 1, 72000);
            APPLY.add(() -> BossConfig.RED_ROSE_LOW_BLOOD_INTERVAL_TICKS = red_rose_low_blood_interval_ticks_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Integer> red_rose_cap2_kills_value = builder.defineInRange("red_rose_cap2_kills", BossConfig.RED_ROSE_CAP2_KILLS, 0, 1000000);
            APPLY.add(() -> BossConfig.RED_ROSE_CAP2_KILLS = red_rose_cap2_kills_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Integer> red_rose_cap3_kills_value = builder.defineInRange("red_rose_cap3_kills", BossConfig.RED_ROSE_CAP3_KILLS, 0, 1000000);
            APPLY.add(() -> BossConfig.RED_ROSE_CAP3_KILLS = red_rose_cap3_kills_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Integer> red_rose_cap4_kills_value = builder.defineInRange("red_rose_cap4_kills", BossConfig.RED_ROSE_CAP4_KILLS, 0, 1000000);
            APPLY.add(() -> BossConfig.RED_ROSE_CAP4_KILLS = red_rose_cap4_kills_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Integer> red_rose_cap5_kills_value = builder.defineInRange("red_rose_cap5_kills", BossConfig.RED_ROSE_CAP5_KILLS, 0, 1000000);
            APPLY.add(() -> BossConfig.RED_ROSE_CAP5_KILLS = red_rose_cap5_kills_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Integer> red_rose_cap6_kills_value = builder.defineInRange("red_rose_cap6_kills", BossConfig.RED_ROSE_CAP6_KILLS, 0, 1000000);
            APPLY.add(() -> BossConfig.RED_ROSE_CAP6_KILLS = red_rose_cap6_kills_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Integer> red_rose_tide_kills_value = builder.defineInRange("red_rose_tide_kills", BossConfig.RED_ROSE_TIDE_KILLS, 0, 1000000);
            APPLY.add(() -> BossConfig.RED_ROSE_TIDE_KILLS = red_rose_tide_kills_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Integer> tide_max_waves_value = builder.defineInRange("tide_max_waves", BossConfig.TIDE_MAX_WAVES, 1, 100);
            APPLY.add(() -> BossConfig.TIDE_MAX_WAVES = tide_max_waves_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Double> tide_base_count_multiplier_value = builder.defineInRange("tide_base_count_multiplier", (double) BossConfig.TIDE_BASE_COUNT_MULTIPLIER, 0.1D, 20.0D);
            APPLY.add(() -> BossConfig.TIDE_BASE_COUNT_MULTIPLIER = tide_base_count_multiplier_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Double> tide_player_count_bonus_value = builder.defineInRange("tide_player_count_bonus", (double) BossConfig.TIDE_PLAYER_COUNT_BONUS, 0.0D, 10.0D);
            APPLY.add(() -> BossConfig.TIDE_PLAYER_COUNT_BONUS = tide_player_count_bonus_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Double> tide_wave_health_growth_value = builder.defineInRange("tide_wave_health_growth", (double) BossConfig.TIDE_WAVE_HEALTH_GROWTH, 0.0D, 10.0D);
            APPLY.add(() -> BossConfig.TIDE_WAVE_HEALTH_GROWTH = tide_wave_health_growth_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Double> tide_wave_damage_growth_value = builder.defineInRange("tide_wave_damage_growth", (double) BossConfig.TIDE_WAVE_DAMAGE_GROWTH, 0.0D, 10.0D);
            APPLY.add(() -> BossConfig.TIDE_WAVE_DAMAGE_GROWTH = tide_wave_damage_growth_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Integer> tide_wave_delay_ticks_value = builder.defineInRange("tide_wave_delay_ticks", BossConfig.TIDE_WAVE_DELAY_TICKS, 0, 72000);
            APPLY.add(() -> BossConfig.TIDE_WAVE_DELAY_TICKS = tide_wave_delay_ticks_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Integer> tide_emergency_wave_delay_ticks_value = builder.defineInRange("tide_emergency_wave_delay_ticks", BossConfig.TIDE_EMERGENCY_WAVE_DELAY_TICKS, 0, 72000);
            APPLY.add(() -> BossConfig.TIDE_EMERGENCY_WAVE_DELAY_TICKS = tide_emergency_wave_delay_ticks_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Integer> tide_villager_death_emergency_value = builder.defineInRange("tide_villager_death_emergency", BossConfig.TIDE_VILLAGER_DEATH_EMERGENCY, 1, 10000);
            APPLY.add(() -> BossConfig.TIDE_VILLAGER_DEATH_EMERGENCY = tide_villager_death_emergency_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Double> tide_draft_radius_value = builder.defineInRange("tide_draft_radius", (double) BossConfig.TIDE_DRAFT_RADIUS, 1.0D, 256.0D);
            APPLY.add(() -> BossConfig.TIDE_DRAFT_RADIUS = tide_draft_radius_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Integer> tide_draft_interval_ticks_value = builder.defineInRange("tide_draft_interval_ticks", BossConfig.TIDE_DRAFT_INTERVAL_TICKS, 1, 72000);
            APPLY.add(() -> BossConfig.TIDE_DRAFT_INTERVAL_TICKS = tide_draft_interval_ticks_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Integer> tide_ambient_spawn_interval_ticks_value = builder.defineInRange("tide_ambient_spawn_interval_ticks", BossConfig.TIDE_AMBIENT_SPAWN_INTERVAL_TICKS, 1, 72000);
            APPLY.add(() -> BossConfig.TIDE_AMBIENT_SPAWN_INTERVAL_TICKS = tide_ambient_spawn_interval_ticks_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Integer> tide_ambient_emergency_interval_ticks_value = builder.defineInRange("tide_ambient_emergency_interval_ticks", BossConfig.TIDE_AMBIENT_EMERGENCY_INTERVAL_TICKS, 1, 72000);
            APPLY.add(() -> BossConfig.TIDE_AMBIENT_EMERGENCY_INTERVAL_TICKS = tide_ambient_emergency_interval_ticks_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Double> tide_elite_base_chance_value = builder.defineInRange("tide_elite_base_chance", (double) BossConfig.TIDE_ELITE_BASE_CHANCE, 0.0D, 1.0D);
            APPLY.add(() -> BossConfig.TIDE_ELITE_BASE_CHANCE = tide_elite_base_chance_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Double> tide_elite_wave_chance_value = builder.defineInRange("tide_elite_wave_chance", (double) BossConfig.TIDE_ELITE_WAVE_CHANCE, 0.0D, 1.0D);
            APPLY.add(() -> BossConfig.TIDE_ELITE_WAVE_CHANCE = tide_elite_wave_chance_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Double> tide_elite_equipment_bonus_value = builder.defineInRange("tide_elite_equipment_bonus", (double) BossConfig.TIDE_ELITE_EQUIPMENT_BONUS, 0.0D, 1.0D);
            APPLY.add(() -> BossConfig.TIDE_ELITE_EQUIPMENT_BONUS = tide_elite_equipment_bonus_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Double> tide_captain_health_bonus_value = builder.defineInRange("tide_captain_health_bonus", (double) BossConfig.TIDE_CAPTAIN_HEALTH_BONUS, 0.0D, 10.0D);
            APPLY.add(() -> BossConfig.TIDE_CAPTAIN_HEALTH_BONUS = tide_captain_health_bonus_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Double> tide_captain_speed_bonus_value = builder.defineInRange("tide_captain_speed_bonus", (double) BossConfig.TIDE_CAPTAIN_SPEED_BONUS, 0.0D, 10.0D);
            APPLY.add(() -> BossConfig.TIDE_CAPTAIN_SPEED_BONUS = tide_captain_speed_bonus_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Double> tide_captain_aura_speed_value = builder.defineInRange("tide_captain_aura_speed", (double) BossConfig.TIDE_CAPTAIN_AURA_SPEED, 0.0D, 10.0D);
            APPLY.add(() -> BossConfig.TIDE_CAPTAIN_AURA_SPEED = tide_captain_aura_speed_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Double> tide_captain_aura_armor_value = builder.defineInRange("tide_captain_aura_armor", (double) BossConfig.TIDE_CAPTAIN_AURA_ARMOR, 0.0D, 100.0D);
            APPLY.add(() -> BossConfig.TIDE_CAPTAIN_AURA_ARMOR = tide_captain_aura_armor_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Double> tide_captain_aura_damage_value = builder.defineInRange("tide_captain_aura_damage", (double) BossConfig.TIDE_CAPTAIN_AURA_DAMAGE, 0.0D, 10.0D);
            APPLY.add(() -> BossConfig.TIDE_CAPTAIN_AURA_DAMAGE = tide_captain_aura_damage_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Integer> tide_ravager_charge_cooldown_ticks_value = builder.defineInRange("tide_ravager_charge_cooldown_ticks", BossConfig.TIDE_RAVAGER_CHARGE_COOLDOWN_TICKS, 0, 72000);
            APPLY.add(() -> BossConfig.TIDE_RAVAGER_CHARGE_COOLDOWN_TICKS = tide_ravager_charge_cooldown_ticks_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Integer> tide_spider_web_cooldown_ticks_value = builder.defineInRange("tide_spider_web_cooldown_ticks", BossConfig.TIDE_SPIDER_WEB_COOLDOWN_TICKS, 0, 72000);
            APPLY.add(() -> BossConfig.TIDE_SPIDER_WEB_COOLDOWN_TICKS = tide_spider_web_cooldown_ticks_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Double> tide_warlord_health_value = builder.defineInRange("tide_warlord_health", (double) BossConfig.TIDE_WARLORD_HEALTH, 1.0D, 100000.0D);
            APPLY.add(() -> BossConfig.TIDE_WARLORD_HEALTH = tide_warlord_health_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Integer> tide_warlord_spawn_interval_ticks_value = builder.defineInRange("tide_warlord_spawn_interval_ticks", BossConfig.TIDE_WARLORD_SPAWN_INTERVAL_TICKS, 1, 72000);
            APPLY.add(() -> BossConfig.TIDE_WARLORD_SPAWN_INTERVAL_TICKS = tide_warlord_spawn_interval_ticks_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Double> tide_firework_damage_value = builder.defineInRange("tide_firework_damage", (double) BossConfig.TIDE_FIREWORK_DAMAGE, 0.0D, 1000.0D);
            APPLY.add(() -> BossConfig.TIDE_FIREWORK_DAMAGE = tide_firework_damage_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Integer> tide_loss_timeout_ticks_value = builder.defineInRange("tide_loss_timeout_ticks", BossConfig.TIDE_LOSS_TIMEOUT_TICKS, 20, 720000);
            APPLY.add(() -> BossConfig.TIDE_LOSS_TIMEOUT_TICKS = tide_loss_timeout_ticks_value.get());
            final ModConfigSpec.ConfigValue<Integer> tide_timeout_ticks_value = builder.defineInRange("tide_timeout_ticks", BossConfig.TIDE_TIMEOUT_TICKS, 20, 720000);
            APPLY.add(() -> BossConfig.TIDE_TIMEOUT_TICKS = tide_timeout_ticks_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Double> tide_free_trade_radius_value = builder.defineInRange("tide_free_trade_radius", (double) BossConfig.TIDE_FREE_TRADE_RADIUS, 1.0D, 1024.0D);
            APPLY.add(() -> BossConfig.TIDE_FREE_TRADE_RADIUS = tide_free_trade_radius_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Integer> holy_duration_ticks_value = builder.defineInRange("holy_duration_ticks", BossConfig.HOLY_DURATION_TICKS, 1, 72000);
            APPLY.add(() -> BossConfig.HOLY_DURATION_TICKS = holy_duration_ticks_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Integer> holy_cooldown_ticks_value = builder.defineInRange("holy_cooldown_ticks", BossConfig.HOLY_COOLDOWN_TICKS, 0, 720000);
            APPLY.add(() -> BossConfig.HOLY_COOLDOWN_TICKS = holy_cooldown_ticks_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Double> holy_radius_value = builder.defineInRange("holy_radius", (double) BossConfig.HOLY_RADIUS, 1.0D, 256.0D);
            APPLY.add(() -> BossConfig.HOLY_RADIUS = holy_radius_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Double> holy_undead_damage_multiplier_value = builder.defineInRange("holy_undead_damage_multiplier", (double) BossConfig.HOLY_UNDEAD_DAMAGE_MULTIPLIER, 0.0D, 100.0D);
            APPLY.add(() -> BossConfig.HOLY_UNDEAD_DAMAGE_MULTIPLIER = holy_undead_damage_multiplier_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Double> holy_damage_reduction_value = builder.defineInRange("holy_damage_reduction", (double) BossConfig.HOLY_DAMAGE_REDUCTION, 0.0D, 1.0D);
            APPLY.add(() -> BossConfig.HOLY_DAMAGE_REDUCTION = holy_damage_reduction_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Double> holy_heal_per_second_value = builder.defineInRange("holy_heal_per_second", (double) BossConfig.HOLY_HEAL_PER_SECOND, 0.0D, 1000.0D);
            APPLY.add(() -> BossConfig.HOLY_HEAL_PER_SECOND = holy_heal_per_second_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Integer> holy_regeneration_amplifier_value = builder.defineInRange("holy_regeneration_amplifier", BossConfig.HOLY_REGENERATION_AMPLIFIER, 0, 10);
            APPLY.add(() -> BossConfig.HOLY_REGENERATION_AMPLIFIER = holy_regeneration_amplifier_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Integer> holy_cleanse_interval_ticks_value = builder.defineInRange("holy_cleanse_interval_ticks", BossConfig.HOLY_CLEANSE_INTERVAL_TICKS, 1, 200);
            APPLY.add(() -> BossConfig.HOLY_CLEANSE_INTERVAL_TICKS = holy_cleanse_interval_ticks_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Double> holy_end_damage_multiplier_value = builder.defineInRange("holy_end_damage_multiplier", (double) BossConfig.HOLY_END_DAMAGE_MULTIPLIER, 0.0D, 1000.0D);
            APPLY.add(() -> BossConfig.HOLY_END_DAMAGE_MULTIPLIER = holy_end_damage_multiplier_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Integer> blood_flower_initial_blood_value = builder.defineInRange("blood_flower_initial_blood", BossConfig.BLOOD_FLOWER_INITIAL_BLOOD, 1, 1000000);
            APPLY.add(() -> BossConfig.BLOOD_FLOWER_INITIAL_BLOOD = blood_flower_initial_blood_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Double> blood_flower_regen_amount_value = builder.defineInRange("blood_flower_regen_amount", (double) BossConfig.BLOOD_FLOWER_REGEN_AMOUNT, 0.0D, 100000.0D);
            APPLY.add(() -> BossConfig.BLOOD_FLOWER_REGEN_AMOUNT = blood_flower_regen_amount_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Integer> blood_flower_regen_interval_ticks_value = builder.defineInRange("blood_flower_regen_interval_ticks", BossConfig.BLOOD_FLOWER_REGEN_INTERVAL_TICKS, 1, 72000);
            APPLY.add(() -> BossConfig.BLOOD_FLOWER_REGEN_INTERVAL_TICKS = blood_flower_regen_interval_ticks_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Integer> blood_flower_feast_duration_ticks_value = builder.defineInRange("blood_flower_feast_duration_ticks", BossConfig.BLOOD_FLOWER_FEAST_DURATION_TICKS, 1, 72000);
            APPLY.add(() -> BossConfig.BLOOD_FLOWER_FEAST_DURATION_TICKS = blood_flower_feast_duration_ticks_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Integer> blood_flower_feast_cooldown_ticks_value = builder.defineInRange("blood_flower_feast_cooldown_ticks", BossConfig.BLOOD_FLOWER_FEAST_COOLDOWN_TICKS, 0, 720000);
            APPLY.add(() -> BossConfig.BLOOD_FLOWER_FEAST_COOLDOWN_TICKS = blood_flower_feast_cooldown_ticks_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Double> blood_flower_feast_blood_drain_per_second_value = builder.defineInRange("blood_flower_feast_blood_drain_per_second", (double) BossConfig.BLOOD_FLOWER_FEAST_BLOOD_DRAIN_PER_SECOND, 0.0D, 100000.0D);
            APPLY.add(() -> BossConfig.BLOOD_FLOWER_FEAST_BLOOD_DRAIN_PER_SECOND = blood_flower_feast_blood_drain_per_second_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Double> blood_flower_feast_attack_bonus_value = builder.defineInRange("blood_flower_feast_attack_bonus", (double) BossConfig.BLOOD_FLOWER_FEAST_ATTACK_BONUS, 0.0D, 100.0D);
            APPLY.add(() -> BossConfig.BLOOD_FLOWER_FEAST_ATTACK_BONUS = blood_flower_feast_attack_bonus_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Double> blood_flower_feast_attack_speed_bonus_value = builder.defineInRange("blood_flower_feast_attack_speed_bonus", (double) BossConfig.BLOOD_FLOWER_FEAST_ATTACK_SPEED_BONUS, 0.0D, 100.0D);
            APPLY.add(() -> BossConfig.BLOOD_FLOWER_FEAST_ATTACK_SPEED_BONUS = blood_flower_feast_attack_speed_bonus_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Double> blood_flower_feast_lifesteal_multiplier_value = builder.defineInRange("blood_flower_feast_lifesteal_multiplier", (double) BossConfig.BLOOD_FLOWER_FEAST_LIFESTEAL_MULTIPLIER, 0.0D, 100.0D);
            APPLY.add(() -> BossConfig.BLOOD_FLOWER_FEAST_LIFESTEAL_MULTIPLIER = blood_flower_feast_lifesteal_multiplier_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Double> blood_flower_feast_kill_heal_ratio_value = builder.defineInRange("blood_flower_feast_kill_heal_ratio", (double) BossConfig.BLOOD_FLOWER_FEAST_KILL_HEAL_RATIO, 0.0D, 10.0D);
            APPLY.add(() -> BossConfig.BLOOD_FLOWER_FEAST_KILL_HEAL_RATIO = blood_flower_feast_kill_heal_ratio_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Integer> blood_flower_feast_kill_extension_ticks_value = builder.defineInRange("blood_flower_feast_kill_extension_ticks", BossConfig.BLOOD_FLOWER_FEAST_KILL_EXTENSION_TICKS, 0, 72000);
            APPLY.add(() -> BossConfig.BLOOD_FLOWER_FEAST_KILL_EXTENSION_TICKS = blood_flower_feast_kill_extension_ticks_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Integer> blood_flower_feast_max_extension_ticks_value = builder.defineInRange("blood_flower_feast_max_extension_ticks", BossConfig.BLOOD_FLOWER_FEAST_MAX_EXTENSION_TICKS, 0, 72000);
            APPLY.add(() -> BossConfig.BLOOD_FLOWER_FEAST_MAX_EXTENSION_TICKS = blood_flower_feast_max_extension_ticks_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Double> blood_flower_feast_detonation_attack_ratio_value = builder.defineInRange("blood_flower_feast_detonation_attack_ratio", (double) BossConfig.BLOOD_FLOWER_FEAST_DETONATION_ATTACK_RATIO, 0.0D, 1000.0D);
            APPLY.add(() -> BossConfig.BLOOD_FLOWER_FEAST_DETONATION_ATTACK_RATIO = blood_flower_feast_detonation_attack_ratio_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Double> blood_flower_feast_detonation_radius_value = builder.defineInRange("blood_flower_feast_detonation_radius", (double) BossConfig.BLOOD_FLOWER_FEAST_DETONATION_RADIUS, 0.0D, 256.0D);
            APPLY.add(() -> BossConfig.BLOOD_FLOWER_FEAST_DETONATION_RADIUS = blood_flower_feast_detonation_radius_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Double> blood_flower_feast_kill_damage_bonus_value = builder.defineInRange("blood_flower_feast_kill_damage_bonus", (double) BossConfig.BLOOD_FLOWER_FEAST_KILL_DAMAGE_BONUS, 0.0D, 100.0D);
            APPLY.add(() -> BossConfig.BLOOD_FLOWER_FEAST_KILL_DAMAGE_BONUS = blood_flower_feast_kill_damage_bonus_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Double> blood_flower_feast_max_kill_damage_bonus_value = builder.defineInRange("blood_flower_feast_max_kill_damage_bonus", (double) BossConfig.BLOOD_FLOWER_FEAST_MAX_KILL_DAMAGE_BONUS, 0.0D, 100.0D);
            APPLY.add(() -> BossConfig.BLOOD_FLOWER_FEAST_MAX_KILL_DAMAGE_BONUS = blood_flower_feast_max_kill_damage_bonus_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Integer> blood_mark_duration_ticks_value = builder.defineInRange("blood_mark_duration_ticks", BossConfig.BLOOD_MARK_DURATION_TICKS, 1, 72000);
            APPLY.add(() -> BossConfig.BLOOD_MARK_DURATION_TICKS = blood_mark_duration_ticks_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Double> blood_mark_damage_per_second_value = builder.defineInRange("blood_mark_damage_per_second", (double) BossConfig.BLOOD_MARK_DAMAGE_PER_SECOND, 0.0D, 100000.0D);
            APPLY.add(() -> BossConfig.BLOOD_MARK_DAMAGE_PER_SECOND = blood_mark_damage_per_second_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Double> blood_mark_death_damage_ratio_value = builder.defineInRange("blood_mark_death_damage_ratio", (double) BossConfig.BLOOD_MARK_DEATH_DAMAGE_RATIO, 0.0D, 100.0D);
            APPLY.add(() -> BossConfig.BLOOD_MARK_DEATH_DAMAGE_RATIO = blood_mark_death_damage_ratio_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Double> blood_mark_death_radius_value = builder.defineInRange("blood_mark_death_radius", (double) BossConfig.BLOOD_MARK_DEATH_RADIUS, 0.0D, 256.0D);
            APPLY.add(() -> BossConfig.BLOOD_MARK_DEATH_RADIUS = blood_mark_death_radius_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Integer> twin_flower_holy_interval_ticks_value = builder.defineInRange("twin_flower_holy_interval_ticks", BossConfig.TWIN_FLOWER_HOLY_INTERVAL_TICKS, 1, 72000);
            APPLY.add(() -> BossConfig.TWIN_FLOWER_HOLY_INTERVAL_TICKS = twin_flower_holy_interval_ticks_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Integer> twin_flower_holy_duration_ticks_value = builder.defineInRange("twin_flower_holy_duration_ticks", BossConfig.TWIN_FLOWER_HOLY_DURATION_TICKS, 1, 72000);
            APPLY.add(() -> BossConfig.TWIN_FLOWER_HOLY_DURATION_TICKS = twin_flower_holy_duration_ticks_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Double> twin_flower_mark_chance_value = builder.defineInRange("twin_flower_mark_chance", (double) BossConfig.TWIN_FLOWER_MARK_CHANCE, 0.0D, 1.0D);
            APPLY.add(() -> BossConfig.TWIN_FLOWER_MARK_CHANCE = twin_flower_mark_chance_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Double> pure_sword_undead_bonus_value = builder.defineInRange("pure_sword_undead_bonus", (double) BossConfig.PURE_SWORD_UNDEAD_BONUS, 0.0D, 100.0D);
            APPLY.add(() -> BossConfig.PURE_SWORD_UNDEAD_BONUS = pure_sword_undead_bonus_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Double> pure_sword_judgment_undead_bonus_value = builder.defineInRange("pure_sword_judgment_undead_bonus", (double) BossConfig.PURE_SWORD_JUDGMENT_UNDEAD_BONUS, 0.0D, 100.0D);
            APPLY.add(() -> BossConfig.PURE_SWORD_JUDGMENT_UNDEAD_BONUS = pure_sword_judgment_undead_bonus_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Double> pure_sword_kill_heal_value = builder.defineInRange("pure_sword_kill_heal", (double) BossConfig.PURE_SWORD_KILL_HEAL, 0.0D, 1000.0D);
            APPLY.add(() -> BossConfig.PURE_SWORD_KILL_HEAL = pure_sword_kill_heal_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Integer> pure_sword_holy_duration_ticks_value = builder.defineInRange("pure_sword_holy_duration_ticks", BossConfig.PURE_SWORD_HOLY_DURATION_TICKS, 1, 72000);
            APPLY.add(() -> BossConfig.PURE_SWORD_HOLY_DURATION_TICKS = pure_sword_holy_duration_ticks_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Integer> pure_sword_shock_purify_cost_value = builder.defineInRange("pure_sword_shock_purify_cost", BossConfig.PURE_SWORD_SHOCK_PURIFY_COST, 0, 1000000);
            APPLY.add(() -> BossConfig.PURE_SWORD_SHOCK_PURIFY_COST = pure_sword_shock_purify_cost_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Double> pure_sword_shock_radius_value = builder.defineInRange("pure_sword_shock_radius", (double) BossConfig.PURE_SWORD_SHOCK_RADIUS, 0.0D, 256.0D);
            APPLY.add(() -> BossConfig.PURE_SWORD_SHOCK_RADIUS = pure_sword_shock_radius_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Double> pure_sword_shock_damage_ratio_value = builder.defineInRange("pure_sword_shock_damage_ratio", (double) BossConfig.PURE_SWORD_SHOCK_DAMAGE_RATIO, 0.0D, 1000.0D);
            APPLY.add(() -> BossConfig.PURE_SWORD_SHOCK_DAMAGE_RATIO = pure_sword_shock_damage_ratio_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Integer> pure_sword_shock_slowness_ticks_value = builder.defineInRange("pure_sword_shock_slowness_ticks", BossConfig.PURE_SWORD_SHOCK_SLOWNESS_TICKS, 0, 72000);
            APPLY.add(() -> BossConfig.PURE_SWORD_SHOCK_SLOWNESS_TICKS = pure_sword_shock_slowness_ticks_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Integer> pure_sword_shock_slowness_amplifier_value = builder.defineInRange("pure_sword_shock_slowness_amplifier", BossConfig.PURE_SWORD_SHOCK_SLOWNESS_AMPLIFIER, 0, 10);
            APPLY.add(() -> BossConfig.PURE_SWORD_SHOCK_SLOWNESS_AMPLIFIER = pure_sword_shock_slowness_amplifier_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Integer> pure_sword_repair_purify_per_durability_value = builder.defineInRange("pure_sword_repair_purify_per_durability", BossConfig.PURE_SWORD_REPAIR_PURIFY_PER_DURABILITY, 1, 1000000);
            APPLY.add(() -> BossConfig.PURE_SWORD_REPAIR_PURIFY_PER_DURABILITY = pure_sword_repair_purify_per_durability_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Double> blood_scythe_reach_bonus_value = builder.defineInRange("blood_scythe_reach_bonus", (double) BossConfig.BLOOD_SCYTHE_REACH_BONUS, 0.0D, 10.0D);
            APPLY.add(() -> BossConfig.BLOOD_SCYTHE_REACH_BONUS = blood_scythe_reach_bonus_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Double> blood_scythe_kill_heal_ratio_value = builder.defineInRange("blood_scythe_kill_heal_ratio", (double) BossConfig.BLOOD_SCYTHE_KILL_HEAL_RATIO, 0.0D, 1.0D);
            APPLY.add(() -> BossConfig.BLOOD_SCYTHE_KILL_HEAL_RATIO = blood_scythe_kill_heal_ratio_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Double> blood_scythe_absorption_cap_value = builder.defineInRange("blood_scythe_absorption_cap", (double) BossConfig.BLOOD_SCYTHE_ABSORPTION_CAP, 0.0D, 100.0D);
            APPLY.add(() -> BossConfig.BLOOD_SCYTHE_ABSORPTION_CAP = blood_scythe_absorption_cap_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Integer> blood_scythe_kill_stack_max_value = builder.defineInRange("blood_scythe_kill_stack_max", BossConfig.BLOOD_SCYTHE_KILL_STACK_MAX, 1, 100);
            APPLY.add(() -> BossConfig.BLOOD_SCYTHE_KILL_STACK_MAX = blood_scythe_kill_stack_max_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Integer> blood_scythe_kill_stack_duration_ticks_value = builder.defineInRange("blood_scythe_kill_stack_duration_ticks", BossConfig.BLOOD_SCYTHE_KILL_STACK_DURATION_TICKS, 1, 72000);
            APPLY.add(() -> BossConfig.BLOOD_SCYTHE_KILL_STACK_DURATION_TICKS = blood_scythe_kill_stack_duration_ticks_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Double> blood_scythe_kill_stack_damage_value = builder.defineInRange("blood_scythe_kill_stack_damage", (double) BossConfig.BLOOD_SCYTHE_KILL_STACK_DAMAGE, 0.0D, 10.0D);
            APPLY.add(() -> BossConfig.BLOOD_SCYTHE_KILL_STACK_DAMAGE = blood_scythe_kill_stack_damage_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Double> blood_scythe_kill_stack_attack_speed_value = builder.defineInRange("blood_scythe_kill_stack_attack_speed", (double) BossConfig.BLOOD_SCYTHE_KILL_STACK_ATTACK_SPEED, 0.0D, 10.0D);
            APPLY.add(() -> BossConfig.BLOOD_SCYTHE_KILL_STACK_ATTACK_SPEED = blood_scythe_kill_stack_attack_speed_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Integer> blood_scythe_synergy_blood_cost_value = builder.defineInRange("blood_scythe_synergy_blood_cost", BossConfig.BLOOD_SCYTHE_SYNERGY_BLOOD_COST, 0, 1000000);
            APPLY.add(() -> BossConfig.BLOOD_SCYTHE_SYNERGY_BLOOD_COST = blood_scythe_synergy_blood_cost_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Integer> blood_scythe_synergy_duration_ticks_value = builder.defineInRange("blood_scythe_synergy_duration_ticks", BossConfig.BLOOD_SCYTHE_SYNERGY_DURATION_TICKS, 1, 72000);
            APPLY.add(() -> BossConfig.BLOOD_SCYTHE_SYNERGY_DURATION_TICKS = blood_scythe_synergy_duration_ticks_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Double> blood_scythe_synergy_damage_value = builder.defineInRange("blood_scythe_synergy_damage", (double) BossConfig.BLOOD_SCYTHE_SYNERGY_DAMAGE, 0.0D, 100.0D);
            APPLY.add(() -> BossConfig.BLOOD_SCYTHE_SYNERGY_DAMAGE = blood_scythe_synergy_damage_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Double> blood_scythe_synergy_attack_speed_value = builder.defineInRange("blood_scythe_synergy_attack_speed", (double) BossConfig.BLOOD_SCYTHE_SYNERGY_ATTACK_SPEED, 0.0D, 100.0D);
            APPLY.add(() -> BossConfig.BLOOD_SCYTHE_SYNERGY_ATTACK_SPEED = blood_scythe_synergy_attack_speed_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Double> blood_scythe_synergy_lifesteal_multiplier_value = builder.defineInRange("blood_scythe_synergy_lifesteal_multiplier", (double) BossConfig.BLOOD_SCYTHE_SYNERGY_LIFESTEAL_MULTIPLIER, 0.0D, 100.0D);
            APPLY.add(() -> BossConfig.BLOOD_SCYTHE_SYNERGY_LIFESTEAL_MULTIPLIER = blood_scythe_synergy_lifesteal_multiplier_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Double> blood_scythe_feast_reach_multiplier_value = builder.defineInRange("blood_scythe_feast_reach_multiplier", (double) BossConfig.BLOOD_SCYTHE_FEAST_REACH_MULTIPLIER, 1.0D, 10.0D);
            APPLY.add(() -> BossConfig.BLOOD_SCYTHE_FEAST_REACH_MULTIPLIER = blood_scythe_feast_reach_multiplier_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Double> blood_scythe_feast_damage_bonus_value = builder.defineInRange("blood_scythe_feast_damage_bonus", (double) BossConfig.BLOOD_SCYTHE_FEAST_DAMAGE_BONUS, 0.0D, 100.0D);
            APPLY.add(() -> BossConfig.BLOOD_SCYTHE_FEAST_DAMAGE_BONUS = blood_scythe_feast_damage_bonus_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Double> blood_scythe_feast_sweep_half_width_value = builder.defineInRange("blood_scythe_feast_sweep_half_width", (double) BossConfig.BLOOD_SCYTHE_FEAST_SWEEP_HALF_WIDTH, 0.0D, 64.0D);
            APPLY.add(() -> BossConfig.BLOOD_SCYTHE_FEAST_SWEEP_HALF_WIDTH = blood_scythe_feast_sweep_half_width_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Double> blood_scythe_repair_blood_per_durability_value = builder.defineInRange("blood_scythe_repair_blood_per_durability", (double) BossConfig.BLOOD_SCYTHE_REPAIR_BLOOD_PER_DURABILITY, 0.01D, 1000000.0D);
            APPLY.add(() -> BossConfig.BLOOD_SCYTHE_REPAIR_BLOOD_PER_DURABILITY = blood_scythe_repair_blood_per_durability_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Integer> huai_tree_height_min_value = builder.defineInRange("huai_tree_height_min", BossConfig.HUAI_TREE_HEIGHT_MIN, 4, 256);
            APPLY.add(() -> BossConfig.HUAI_TREE_HEIGHT_MIN = huai_tree_height_min_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Integer> huai_tree_height_max_value = builder.defineInRange("huai_tree_height_max", BossConfig.HUAI_TREE_HEIGHT_MAX, 4, 256);
            APPLY.add(() -> BossConfig.HUAI_TREE_HEIGHT_MAX = huai_tree_height_max_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Double> huai_tree_canopy_radius_min_value = builder.defineInRange("huai_tree_canopy_radius_min", BossConfig.HUAI_TREE_CANOPY_RADIUS_MIN, 2.0D, 64.0D);
            APPLY.add(() -> BossConfig.HUAI_TREE_CANOPY_RADIUS_MIN = huai_tree_canopy_radius_min_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Double> huai_tree_canopy_radius_max_value = builder.defineInRange("huai_tree_canopy_radius_max", BossConfig.HUAI_TREE_CANOPY_RADIUS_MAX, 2.0D, 64.0D);
            APPLY.add(() -> BossConfig.HUAI_TREE_CANOPY_RADIUS_MAX = huai_tree_canopy_radius_max_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Double> huai_tree_trunk_radius_min_value = builder.defineInRange("huai_tree_trunk_radius_min", BossConfig.HUAI_TREE_TRUNK_RADIUS_MIN, 0.5D, 16.0D);
            APPLY.add(() -> BossConfig.HUAI_TREE_TRUNK_RADIUS_MIN = huai_tree_trunk_radius_min_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Double> huai_tree_trunk_radius_max_value = builder.defineInRange("huai_tree_trunk_radius_max", BossConfig.HUAI_TREE_TRUNK_RADIUS_MAX, 0.5D, 16.0D);
            APPLY.add(() -> BossConfig.HUAI_TREE_TRUNK_RADIUS_MAX = huai_tree_trunk_radius_max_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Integer> huai_tree_branch_count_min_value = builder.defineInRange("huai_tree_branch_count_min", BossConfig.HUAI_TREE_BRANCH_COUNT_MIN, 1, 64);
            APPLY.add(() -> BossConfig.HUAI_TREE_BRANCH_COUNT_MIN = huai_tree_branch_count_min_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Integer> huai_tree_branch_count_max_value = builder.defineInRange("huai_tree_branch_count_max", BossConfig.HUAI_TREE_BRANCH_COUNT_MAX, 1, 64);
            APPLY.add(() -> BossConfig.HUAI_TREE_BRANCH_COUNT_MAX = huai_tree_branch_count_max_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Integer> huai_tree_root_count_min_value = builder.defineInRange("huai_tree_root_count_min", BossConfig.HUAI_TREE_ROOT_COUNT_MIN, 0, 64);
            APPLY.add(() -> BossConfig.HUAI_TREE_ROOT_COUNT_MIN = huai_tree_root_count_min_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Integer> huai_tree_root_count_max_value = builder.defineInRange("huai_tree_root_count_max", BossConfig.HUAI_TREE_ROOT_COUNT_MAX, 0, 64);
            APPLY.add(() -> BossConfig.HUAI_TREE_ROOT_COUNT_MAX = huai_tree_root_count_max_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Double> huai_tree_flower_chance_value = builder.defineInRange("huai_tree_flower_chance", BossConfig.HUAI_TREE_FLOWER_CHANCE, 0.0D, 1.0D);
            APPLY.add(() -> BossConfig.HUAI_TREE_FLOWER_CHANCE = huai_tree_flower_chance_value.get());
        }
        {
            final ModConfigSpec.BooleanValue nether_riverbank_enabled_value = builder.define("nether_riverbank_enabled", BossConfig.NETHER_RIVERBANK_ENABLED);
            APPLY.add(() -> BossConfig.NETHER_RIVERBANK_ENABLED = nether_riverbank_enabled_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Double> nether_riverbank_temperature_min_value = builder.defineInRange("nether_riverbank_temperature_min", BossConfig.NETHER_RIVERBANK_TEMPERATURE_MIN, -1.0D, 1.0D);
            APPLY.add(() -> BossConfig.NETHER_RIVERBANK_TEMPERATURE_MIN = nether_riverbank_temperature_min_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Double> nether_riverbank_temperature_max_value = builder.defineInRange("nether_riverbank_temperature_max", BossConfig.NETHER_RIVERBANK_TEMPERATURE_MAX, -1.0D, 1.0D);
            APPLY.add(() -> BossConfig.NETHER_RIVERBANK_TEMPERATURE_MAX = nether_riverbank_temperature_max_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Double> nether_riverbank_erosion_min_value = builder.defineInRange("nether_riverbank_erosion_min", BossConfig.NETHER_RIVERBANK_EROSION_MIN, -1.0D, 1.0D);
            APPLY.add(() -> BossConfig.NETHER_RIVERBANK_EROSION_MIN = nether_riverbank_erosion_min_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Double> nether_riverbank_erosion_max_value = builder.defineInRange("nether_riverbank_erosion_max", BossConfig.NETHER_RIVERBANK_EROSION_MAX, -1.0D, 1.0D);
            APPLY.add(() -> BossConfig.NETHER_RIVERBANK_EROSION_MAX = nether_riverbank_erosion_max_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Double> nether_riverbank_continentalness_min_value = builder.defineInRange("nether_riverbank_continentalness_min", BossConfig.NETHER_RIVERBANK_CONTINENTALNESS_MIN, -2.0D, 2.0D);
            APPLY.add(() -> BossConfig.NETHER_RIVERBANK_CONTINENTALNESS_MIN = nether_riverbank_continentalness_min_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Double> nether_riverbank_continentalness_max_value = builder.defineInRange("nether_riverbank_continentalness_max", BossConfig.NETHER_RIVERBANK_CONTINENTALNESS_MAX, -2.0D, 2.0D);
            APPLY.add(() -> BossConfig.NETHER_RIVERBANK_CONTINENTALNESS_MAX = nether_riverbank_continentalness_max_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Double> nether_riverbank_climate_feather_value = builder.defineInRange("nether_riverbank_climate_feather", BossConfig.NETHER_RIVERBANK_CLIMATE_FEATHER, 0.005D, 0.5D);
            APPLY.add(() -> BossConfig.NETHER_RIVERBANK_CLIMATE_FEATHER = nether_riverbank_climate_feather_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Integer> nether_riverbank_edge_blend_value = builder.defineInRange("nether_riverbank_edge_blend", BossConfig.NETHER_RIVERBANK_EDGE_BLEND, 1, 128);
            APPLY.add(() -> BossConfig.NETHER_RIVERBANK_EDGE_BLEND = nether_riverbank_edge_blend_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Integer> nether_riverbank_river_half_width_min_value = builder.defineInRange("nether_riverbank_river_half_width_min", BossConfig.NETHER_RIVERBANK_RIVER_HALF_WIDTH_MIN, 2, 128);
            APPLY.add(() -> BossConfig.NETHER_RIVERBANK_RIVER_HALF_WIDTH_MIN = nether_riverbank_river_half_width_min_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Integer> nether_riverbank_river_half_width_max_value = builder.defineInRange("nether_riverbank_river_half_width_max", BossConfig.NETHER_RIVERBANK_RIVER_HALF_WIDTH_MAX, 2, 128);
            APPLY.add(() -> BossConfig.NETHER_RIVERBANK_RIVER_HALF_WIDTH_MAX = nether_riverbank_river_half_width_max_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Integer> nether_riverbank_bank_width_min_value = builder.defineInRange("nether_riverbank_bank_width_min", BossConfig.NETHER_RIVERBANK_BANK_WIDTH_MIN, 8, 256);
            APPLY.add(() -> BossConfig.NETHER_RIVERBANK_BANK_WIDTH_MIN = nether_riverbank_bank_width_min_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Integer> nether_riverbank_bank_width_max_value = builder.defineInRange("nether_riverbank_bank_width_max", BossConfig.NETHER_RIVERBANK_BANK_WIDTH_MAX, 8, 256);
            APPLY.add(() -> BossConfig.NETHER_RIVERBANK_BANK_WIDTH_MAX = nether_riverbank_bank_width_max_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Integer> nether_riverbank_river_soul_sand_width_value = builder.defineInRange("nether_riverbank_river_soul_sand_width", BossConfig.NETHER_RIVERBANK_RIVER_SOUL_SAND_WIDTH, 0, 64);
            APPLY.add(() -> BossConfig.NETHER_RIVERBANK_RIVER_SOUL_SAND_WIDTH = nether_riverbank_river_soul_sand_width_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Integer> nether_riverbank_river_depth_min_value = builder.defineInRange("nether_riverbank_river_depth_min", BossConfig.NETHER_RIVERBANK_RIVER_DEPTH_MIN, 1, 64);
            APPLY.add(() -> BossConfig.NETHER_RIVERBANK_RIVER_DEPTH_MIN = nether_riverbank_river_depth_min_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Integer> nether_riverbank_river_depth_max_value = builder.defineInRange("nether_riverbank_river_depth_max", BossConfig.NETHER_RIVERBANK_RIVER_DEPTH_MAX, 1, 64);
            APPLY.add(() -> BossConfig.NETHER_RIVERBANK_RIVER_DEPTH_MAX = nether_riverbank_river_depth_max_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Integer> nether_riverbank_water_level_value = builder.defineInRange("nether_riverbank_water_level", BossConfig.NETHER_RIVERBANK_WATER_LEVEL, -64, 320);
            APPLY.add(() -> BossConfig.NETHER_RIVERBANK_WATER_LEVEL = nether_riverbank_water_level_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Integer> nether_riverbank_surface_min_y_value = builder.defineInRange("nether_riverbank_surface_min_y", BossConfig.NETHER_RIVERBANK_SURFACE_MIN_Y, -64, 320);
            APPLY.add(() -> BossConfig.NETHER_RIVERBANK_SURFACE_MIN_Y = nether_riverbank_surface_min_y_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Integer> nether_riverbank_surface_max_y_value = builder.defineInRange("nether_riverbank_surface_max_y", BossConfig.NETHER_RIVERBANK_SURFACE_MAX_Y, -64, 320);
            APPLY.add(() -> BossConfig.NETHER_RIVERBANK_SURFACE_MAX_Y = nether_riverbank_surface_max_y_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Integer> nether_riverbank_surface_layer_thickness_value = builder.defineInRange("nether_riverbank_surface_layer_thickness", BossConfig.NETHER_RIVERBANK_SURFACE_LAYER_THICKNESS, 1, 32);
            APPLY.add(() -> BossConfig.NETHER_RIVERBANK_SURFACE_LAYER_THICKNESS = nether_riverbank_surface_layer_thickness_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Integer> nether_riverbank_surface_soul_sand_patch_cell_value = builder.defineInRange("nether_riverbank_surface_soul_sand_patch_cell", BossConfig.NETHER_RIVERBANK_SURFACE_SOUL_SAND_PATCH_CELL, 8, 64);
            APPLY.add(() -> BossConfig.NETHER_RIVERBANK_SURFACE_SOUL_SAND_PATCH_CELL = nether_riverbank_surface_soul_sand_patch_cell_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Double> nether_riverbank_surface_soul_sand_patch_chance_value = builder.defineInRange("nether_riverbank_surface_soul_sand_patch_chance", BossConfig.NETHER_RIVERBANK_SURFACE_SOUL_SAND_PATCH_CHANCE, 0.0D, 1.0D);
            APPLY.add(() -> BossConfig.NETHER_RIVERBANK_SURFACE_SOUL_SAND_PATCH_CHANCE = nether_riverbank_surface_soul_sand_patch_chance_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Integer> nether_riverbank_surface_soul_sand_patch_radius_value = builder.defineInRange("nether_riverbank_surface_soul_sand_patch_radius", BossConfig.NETHER_RIVERBANK_SURFACE_SOUL_SAND_PATCH_RADIUS, 1, 8);
            APPLY.add(() -> BossConfig.NETHER_RIVERBANK_SURFACE_SOUL_SAND_PATCH_RADIUS = nether_riverbank_surface_soul_sand_patch_radius_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Integer> nether_riverbank_basalt_layer_min_value = builder.defineInRange("nether_riverbank_basalt_layer_min", BossConfig.NETHER_RIVERBANK_BASALT_LAYER_MIN, 0, 64);
            APPLY.add(() -> BossConfig.NETHER_RIVERBANK_BASALT_LAYER_MIN = nether_riverbank_basalt_layer_min_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Integer> nether_riverbank_basalt_layer_max_value = builder.defineInRange("nether_riverbank_basalt_layer_max", BossConfig.NETHER_RIVERBANK_BASALT_LAYER_MAX, 0, 64);
            APPLY.add(() -> BossConfig.NETHER_RIVERBANK_BASALT_LAYER_MAX = nether_riverbank_basalt_layer_max_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Integer> nether_riverbank_tombstone_cell_value = builder.defineInRange("nether_riverbank_tombstone_cell", BossConfig.NETHER_RIVERBANK_TOMBSTONE_CELL, 64, 8192);
            APPLY.add(() -> BossConfig.NETHER_RIVERBANK_TOMBSTONE_CELL = nether_riverbank_tombstone_cell_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Double> nether_riverbank_tombstone_chance_value = builder.defineInRange("nether_riverbank_tombstone_chance", BossConfig.NETHER_RIVERBANK_TOMBSTONE_CHANCE, 0.0D, 1.0D);
            APPLY.add(() -> BossConfig.NETHER_RIVERBANK_TOMBSTONE_CHANCE = nether_riverbank_tombstone_chance_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Integer> nether_riverbank_subsurface_depth_value = builder.defineInRange("nether_riverbank_subsurface_depth", BossConfig.NETHER_RIVERBANK_SUBSURFACE_DEPTH, 0, 256);
            APPLY.add(() -> BossConfig.NETHER_RIVERBANK_SUBSURFACE_DEPTH = nether_riverbank_subsurface_depth_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Double> nether_riverbank_river_scale_value = builder.defineInRange("nether_riverbank_river_scale", BossConfig.NETHER_RIVERBANK_RIVER_SCALE, 0.25D, 4.0D);
            APPLY.add(() -> BossConfig.NETHER_RIVERBANK_RIVER_SCALE = nether_riverbank_river_scale_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Double> nether_riverbank_pond_chance_value = builder.defineInRange("nether_riverbank_pond_chance", BossConfig.NETHER_RIVERBANK_POND_CHANCE, 0.0D, 1.0D);
            APPLY.add(() -> BossConfig.NETHER_RIVERBANK_POND_CHANCE = nether_riverbank_pond_chance_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Integer> nether_riverbank_pond_radius_min_value = builder.defineInRange("nether_riverbank_pond_radius_min", BossConfig.NETHER_RIVERBANK_POND_RADIUS_MIN, 1, 7);
            APPLY.add(() -> BossConfig.NETHER_RIVERBANK_POND_RADIUS_MIN = nether_riverbank_pond_radius_min_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Integer> nether_riverbank_pond_radius_max_value = builder.defineInRange("nether_riverbank_pond_radius_max", BossConfig.NETHER_RIVERBANK_POND_RADIUS_MAX, 1, 7);
            APPLY.add(() -> BossConfig.NETHER_RIVERBANK_POND_RADIUS_MAX = nether_riverbank_pond_radius_max_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Integer> nether_riverbank_pond_depth_min_value = builder.defineInRange("nether_riverbank_pond_depth_min", BossConfig.NETHER_RIVERBANK_POND_DEPTH_MIN, 1, 32);
            APPLY.add(() -> BossConfig.NETHER_RIVERBANK_POND_DEPTH_MIN = nether_riverbank_pond_depth_min_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Integer> nether_riverbank_pond_depth_max_value = builder.defineInRange("nether_riverbank_pond_depth_max", BossConfig.NETHER_RIVERBANK_POND_DEPTH_MAX, 1, 32);
            APPLY.add(() -> BossConfig.NETHER_RIVERBANK_POND_DEPTH_MAX = nether_riverbank_pond_depth_max_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Integer> nether_riverbank_pond_edge_width_value = builder.defineInRange("nether_riverbank_pond_edge_width", BossConfig.NETHER_RIVERBANK_POND_EDGE_WIDTH, 1, 4);
            APPLY.add(() -> BossConfig.NETHER_RIVERBANK_POND_EDGE_WIDTH = nether_riverbank_pond_edge_width_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Integer> nether_riverbank_pond_max_slope_value = builder.defineInRange("nether_riverbank_pond_max_slope", BossConfig.NETHER_RIVERBANK_POND_MAX_SLOPE, 0, 64);
            APPLY.add(() -> BossConfig.NETHER_RIVERBANK_POND_MAX_SLOPE = nether_riverbank_pond_max_slope_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Double> youming_energy_max_value = builder.defineInRange("youming_energy_max", BossConfig.YOUMING_ENERGY_MAX, 1.0D, 1000.0D);
            APPLY.add(() -> BossConfig.YOUMING_ENERGY_MAX = youming_energy_max_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Double> youming_energy_gain_per_damage_dealt_value = builder.defineInRange("youming_energy_gain_per_damage_dealt", BossConfig.YOUMING_ENERGY_GAIN_PER_DAMAGE_DEALT, 0.0D, 100.0D);
            APPLY.add(() -> BossConfig.YOUMING_ENERGY_GAIN_PER_DAMAGE_DEALT = youming_energy_gain_per_damage_dealt_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Double> youming_energy_gain_dealt_cap_value = builder.defineInRange("youming_energy_gain_dealt_cap", BossConfig.YOUMING_ENERGY_GAIN_DEALT_CAP, 0.0D, 1000.0D);
            APPLY.add(() -> BossConfig.YOUMING_ENERGY_GAIN_DEALT_CAP = youming_energy_gain_dealt_cap_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Double> youming_energy_gain_per_damage_taken_value = builder.defineInRange("youming_energy_gain_per_damage_taken", BossConfig.YOUMING_ENERGY_GAIN_PER_DAMAGE_TAKEN, 0.0D, 100.0D);
            APPLY.add(() -> BossConfig.YOUMING_ENERGY_GAIN_PER_DAMAGE_TAKEN = youming_energy_gain_per_damage_taken_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Double> youming_energy_gain_taken_cap_value = builder.defineInRange("youming_energy_gain_taken_cap", BossConfig.YOUMING_ENERGY_GAIN_TAKEN_CAP, 0.0D, 1000.0D);
            APPLY.add(() -> BossConfig.YOUMING_ENERGY_GAIN_TAKEN_CAP = youming_energy_gain_taken_cap_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Double> youming_helmet_sense_radius_value = builder.defineInRange("youming_helmet_sense_radius", BossConfig.YOUMING_HELMET_SENSE_RADIUS, 0.0D, 64.0D);
            APPLY.add(() -> BossConfig.YOUMING_HELMET_SENSE_RADIUS = youming_helmet_sense_radius_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Integer> youming_helmet_sense_interval_ticks_value = builder.defineInRange("youming_helmet_sense_interval_ticks", BossConfig.YOUMING_HELMET_SENSE_INTERVAL_TICKS, 1, 200);
            APPLY.add(() -> BossConfig.YOUMING_HELMET_SENSE_INTERVAL_TICKS = youming_helmet_sense_interval_ticks_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Integer> youming_helmet_sense_max_targets_value = builder.defineInRange("youming_helmet_sense_max_targets", BossConfig.YOUMING_HELMET_SENSE_MAX_TARGETS, 1, 128);
            APPLY.add(() -> BossConfig.YOUMING_HELMET_SENSE_MAX_TARGETS = youming_helmet_sense_max_targets_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Double> youming_barrier_max_energy_value = builder.defineInRange("youming_barrier_max_energy", BossConfig.YOUMING_BARRIER_MAX_ENERGY, 1.0D, 1000.0D);
            APPLY.add(() -> BossConfig.YOUMING_BARRIER_MAX_ENERGY = youming_barrier_max_energy_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Double> youming_barrier_gain_multiplier_value = builder.defineInRange("youming_barrier_gain_multiplier", BossConfig.YOUMING_BARRIER_GAIN_MULTIPLIER, 0.0D, 100.0D);
            APPLY.add(() -> BossConfig.YOUMING_BARRIER_GAIN_MULTIPLIER = youming_barrier_gain_multiplier_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Double> youming_barrier_gain_per_hit_cap_value = builder.defineInRange("youming_barrier_gain_per_hit_cap", BossConfig.YOUMING_BARRIER_GAIN_PER_HIT_CAP, 0.0D, 1000.0D);
            APPLY.add(() -> BossConfig.YOUMING_BARRIER_GAIN_PER_HIT_CAP = youming_barrier_gain_per_hit_cap_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Double> youming_barrier_gain_per_second_cap_value = builder.defineInRange("youming_barrier_gain_per_second_cap", BossConfig.YOUMING_BARRIER_GAIN_PER_SECOND_CAP, 0.0D, 1000.0D);
            APPLY.add(() -> BossConfig.YOUMING_BARRIER_GAIN_PER_SECOND_CAP = youming_barrier_gain_per_second_cap_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Integer> youming_barrier_combat_timeout_ticks_value = builder.defineInRange("youming_barrier_combat_timeout_ticks", BossConfig.YOUMING_BARRIER_COMBAT_TIMEOUT_TICKS, 0, 72000);
            APPLY.add(() -> BossConfig.YOUMING_BARRIER_COMBAT_TIMEOUT_TICKS = youming_barrier_combat_timeout_ticks_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Double> youming_barrier_decay_per_second_value = builder.defineInRange("youming_barrier_decay_per_second", BossConfig.YOUMING_BARRIER_DECAY_PER_SECOND, 0.0D, 1000.0D);
            APPLY.add(() -> BossConfig.YOUMING_BARRIER_DECAY_PER_SECOND = youming_barrier_decay_per_second_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Double> youming_barrier_absorb_amount_value = builder.defineInRange("youming_barrier_absorb_amount", BossConfig.YOUMING_BARRIER_ABSORB_AMOUNT, 0.0D, 1000.0D);
            APPLY.add(() -> BossConfig.YOUMING_BARRIER_ABSORB_AMOUNT = youming_barrier_absorb_amount_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Integer> youming_barrier_absorb_ticks_value = builder.defineInRange("youming_barrier_absorb_ticks", BossConfig.YOUMING_BARRIER_ABSORB_TICKS, 1, 72000);
            APPLY.add(() -> BossConfig.YOUMING_BARRIER_ABSORB_TICKS = youming_barrier_absorb_ticks_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Integer> youming_barrier_cooldown_ticks_value = builder.defineInRange("youming_barrier_cooldown_ticks", BossConfig.YOUMING_BARRIER_COOLDOWN_TICKS, 0, 72000);
            APPLY.add(() -> BossConfig.YOUMING_BARRIER_COOLDOWN_TICKS = youming_barrier_cooldown_ticks_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Integer> youming_shadow_sprint_ticks_value = builder.defineInRange("youming_shadow_sprint_ticks", BossConfig.YOUMING_SHADOW_SPRINT_TICKS, 1, 72000);
            APPLY.add(() -> BossConfig.YOUMING_SHADOW_SPRINT_TICKS = youming_shadow_sprint_ticks_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Integer> youming_shadow_max_stacks_value = builder.defineInRange("youming_shadow_max_stacks", BossConfig.YOUMING_SHADOW_MAX_STACKS, 1, 3);
            APPLY.add(() -> BossConfig.YOUMING_SHADOW_MAX_STACKS = youming_shadow_max_stacks_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Integer> youming_shadow_duration_ticks_value = builder.defineInRange("youming_shadow_duration_ticks", BossConfig.YOUMING_SHADOW_DURATION_TICKS, 1, 72000);
            APPLY.add(() -> BossConfig.YOUMING_SHADOW_DURATION_TICKS = youming_shadow_duration_ticks_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Double> youming_shadow_damage_reduction_value = builder.defineInRange("youming_shadow_damage_reduction", BossConfig.YOUMING_SHADOW_DAMAGE_REDUCTION, 0.0D, 0.95D);
            APPLY.add(() -> BossConfig.YOUMING_SHADOW_DAMAGE_REDUCTION = youming_shadow_damage_reduction_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Double> youming_shadow_min_horizontal_move_value = builder.defineInRange("youming_shadow_min_horizontal_move", BossConfig.YOUMING_SHADOW_MIN_HORIZONTAL_MOVE, 0.0D, 1.0D);
            APPLY.add(() -> BossConfig.YOUMING_SHADOW_MIN_HORIZONTAL_MOVE = youming_shadow_min_horizontal_move_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Integer> youming_boots_hover_ticks_value = builder.defineInRange("youming_boots_hover_ticks", BossConfig.YOUMING_BOOTS_HOVER_TICKS, 1, 1200);
            APPLY.add(() -> BossConfig.YOUMING_BOOTS_HOVER_TICKS = youming_boots_hover_ticks_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Integer> youming_boots_hover_cooldown_ticks_value = builder.defineInRange("youming_boots_hover_cooldown_ticks", BossConfig.YOUMING_BOOTS_HOVER_COOLDOWN_TICKS, 0, 72000);
            APPLY.add(() -> BossConfig.YOUMING_BOOTS_HOVER_COOLDOWN_TICKS = youming_boots_hover_cooldown_ticks_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Integer> youming_boots_slow_fall_ticks_value = builder.defineInRange("youming_boots_slow_fall_ticks", BossConfig.YOUMING_BOOTS_SLOW_FALL_TICKS, 1, 72000);
            APPLY.add(() -> BossConfig.YOUMING_BOOTS_SLOW_FALL_TICKS = youming_boots_slow_fall_ticks_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Double> youming_life_death_radius_value = builder.defineInRange("youming_life_death_radius", BossConfig.YOUMING_LIFE_DEATH_RADIUS, 0.0D, 32.0D);
            APPLY.add(() -> BossConfig.YOUMING_LIFE_DEATH_RADIUS = youming_life_death_radius_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Double> youming_life_death_hostile_damage_value = builder.defineInRange("youming_life_death_hostile_damage", BossConfig.YOUMING_LIFE_DEATH_HOSTILE_DAMAGE, 0.0D, 1000.0D);
            APPLY.add(() -> BossConfig.YOUMING_LIFE_DEATH_HOSTILE_DAMAGE = youming_life_death_hostile_damage_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Double> youming_life_death_special_damage_value = builder.defineInRange("youming_life_death_special_damage", BossConfig.YOUMING_LIFE_DEATH_SPECIAL_DAMAGE, 0.0D, 1000.0D);
            APPLY.add(() -> BossConfig.YOUMING_LIFE_DEATH_SPECIAL_DAMAGE = youming_life_death_special_damage_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Integer> youming_life_death_reduction_ticks_value = builder.defineInRange("youming_life_death_reduction_ticks", BossConfig.YOUMING_LIFE_DEATH_REDUCTION_TICKS, 1, 72000);
            APPLY.add(() -> BossConfig.YOUMING_LIFE_DEATH_REDUCTION_TICKS = youming_life_death_reduction_ticks_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Double> youming_life_death_damage_reduction_value = builder.defineInRange("youming_life_death_damage_reduction", BossConfig.YOUMING_LIFE_DEATH_DAMAGE_REDUCTION, 0.0D, 0.95D);
            APPLY.add(() -> BossConfig.YOUMING_LIFE_DEATH_DAMAGE_REDUCTION = youming_life_death_damage_reduction_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Integer> youming_life_death_cooldown_ticks_value = builder.defineInRange("youming_life_death_cooldown_ticks", BossConfig.YOUMING_LIFE_DEATH_COOLDOWN_TICKS, 0, 72000);
            APPLY.add(() -> BossConfig.YOUMING_LIFE_DEATH_COOLDOWN_TICKS = youming_life_death_cooldown_ticks_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Double> youming_descent_cost_value = builder.defineInRange("youming_descent_cost", BossConfig.YOUMING_DESCENT_COST, 0.0D, 1000.0D);
            APPLY.add(() -> BossConfig.YOUMING_DESCENT_COST = youming_descent_cost_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Double> youming_descent_radius_value = builder.defineInRange("youming_descent_radius", BossConfig.YOUMING_DESCENT_RADIUS, 0.0D, 64.0D);
            APPLY.add(() -> BossConfig.YOUMING_DESCENT_RADIUS = youming_descent_radius_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Integer> youming_descent_duration_ticks_value = builder.defineInRange("youming_descent_duration_ticks", BossConfig.YOUMING_DESCENT_DURATION_TICKS, 1, 72000);
            APPLY.add(() -> BossConfig.YOUMING_DESCENT_DURATION_TICKS = youming_descent_duration_ticks_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Integer> youming_descent_cooldown_ticks_value = builder.defineInRange("youming_descent_cooldown_ticks", BossConfig.YOUMING_DESCENT_COOLDOWN_TICKS, 0, 72000);
            APPLY.add(() -> BossConfig.YOUMING_DESCENT_COOLDOWN_TICKS = youming_descent_cooldown_ticks_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Double> youming_descent_enemy_slow_value = builder.defineInRange("youming_descent_enemy_slow", BossConfig.YOUMING_DESCENT_ENEMY_SLOW, 0.0D, 0.90D);
            APPLY.add(() -> BossConfig.YOUMING_DESCENT_ENEMY_SLOW = youming_descent_enemy_slow_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Double> youming_descent_damage_bonus_value = builder.defineInRange("youming_descent_damage_bonus", BossConfig.YOUMING_DESCENT_DAMAGE_BONUS, 0.0D, 10.0D);
            APPLY.add(() -> BossConfig.YOUMING_DESCENT_DAMAGE_BONUS = youming_descent_damage_bonus_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Double> youming_descent_damage_reduction_value = builder.defineInRange("youming_descent_damage_reduction", BossConfig.YOUMING_DESCENT_DAMAGE_REDUCTION, 0.0D, 0.95D);
            APPLY.add(() -> BossConfig.YOUMING_DESCENT_DAMAGE_REDUCTION = youming_descent_damage_reduction_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Double> youming_descent_extra_damage_value = builder.defineInRange("youming_descent_extra_damage", BossConfig.YOUMING_DESCENT_EXTRA_DAMAGE, 0.0D, 1000.0D);
            APPLY.add(() -> BossConfig.YOUMING_DESCENT_EXTRA_DAMAGE = youming_descent_extra_damage_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Integer> youming_greatsword_mark_max_stacks_value = builder.defineInRange("youming_greatsword_mark_max_stacks", BossConfig.YOUMING_GREATSWORD_MARK_MAX_STACKS, 1, 20);
            APPLY.add(() -> BossConfig.YOUMING_GREATSWORD_MARK_MAX_STACKS = youming_greatsword_mark_max_stacks_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Integer> youming_greatsword_mark_duration_ticks_value = builder.defineInRange("youming_greatsword_mark_duration_ticks", BossConfig.YOUMING_GREATSWORD_MARK_DURATION_TICKS, 1, 72000);
            APPLY.add(() -> BossConfig.YOUMING_GREATSWORD_MARK_DURATION_TICKS = youming_greatsword_mark_duration_ticks_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Double> youming_greatsword_slash_damage_value = builder.defineInRange("youming_greatsword_slash_damage", BossConfig.YOUMING_GREATSWORD_SLASH_DAMAGE, 0.0D, 1000.0D);
            APPLY.add(() -> BossConfig.YOUMING_GREATSWORD_SLASH_DAMAGE = youming_greatsword_slash_damage_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Integer> youming_greatsword_skill_cooldown_ticks_value = builder.defineInRange("youming_greatsword_skill_cooldown_ticks", BossConfig.YOUMING_GREATSWORD_SKILL_COOLDOWN_TICKS, 0, 72000);
            APPLY.add(() -> BossConfig.YOUMING_GREATSWORD_SKILL_COOLDOWN_TICKS = youming_greatsword_skill_cooldown_ticks_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Double> youming_greatsword_skill_damage_value = builder.defineInRange("youming_greatsword_skill_damage", BossConfig.YOUMING_GREATSWORD_SKILL_DAMAGE, 0.0D, 1000.0D);
            APPLY.add(() -> BossConfig.YOUMING_GREATSWORD_SKILL_DAMAGE = youming_greatsword_skill_damage_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Double> youming_greatsword_skill_range_value = builder.defineInRange("youming_greatsword_skill_range", BossConfig.YOUMING_GREATSWORD_SKILL_RANGE, 0.0D, 32.0D);
            APPLY.add(() -> BossConfig.YOUMING_GREATSWORD_SKILL_RANGE = youming_greatsword_skill_range_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Double> youming_scythe_cleave_radius_value = builder.defineInRange("youming_scythe_cleave_radius", BossConfig.YOUMING_SCYTHE_CLEAVE_RADIUS, 0.0D, 32.0D);
            APPLY.add(() -> BossConfig.YOUMING_SCYTHE_CLEAVE_RADIUS = youming_scythe_cleave_radius_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Double> youming_scythe_cleave_ratio_value = builder.defineInRange("youming_scythe_cleave_ratio", BossConfig.YOUMING_SCYTHE_CLEAVE_RATIO, 0.0D, 5.0D);
            APPLY.add(() -> BossConfig.YOUMING_SCYTHE_CLEAVE_RATIO = youming_scythe_cleave_ratio_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Integer> youming_scythe_cleave_max_targets_value = builder.defineInRange("youming_scythe_cleave_max_targets", BossConfig.YOUMING_SCYTHE_CLEAVE_MAX_TARGETS, 0, 32);
            APPLY.add(() -> BossConfig.YOUMING_SCYTHE_CLEAVE_MAX_TARGETS = youming_scythe_cleave_max_targets_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Double> youming_scythe_lifesteal_hostile_value = builder.defineInRange("youming_scythe_lifesteal_hostile", BossConfig.YOUMING_SCYTHE_LIFESTEAL_HOSTILE, 0.0D, 1.0D);
            APPLY.add(() -> BossConfig.YOUMING_SCYTHE_LIFESTEAL_HOSTILE = youming_scythe_lifesteal_hostile_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Double> youming_scythe_lifesteal_special_value = builder.defineInRange("youming_scythe_lifesteal_special", BossConfig.YOUMING_SCYTHE_LIFESTEAL_SPECIAL, 0.0D, 1.0D);
            APPLY.add(() -> BossConfig.YOUMING_SCYTHE_LIFESTEAL_SPECIAL = youming_scythe_lifesteal_special_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Double> youming_scythe_lifesteal_cap_per_swing_value = builder.defineInRange("youming_scythe_lifesteal_cap_per_swing", BossConfig.YOUMING_SCYTHE_LIFESTEAL_CAP_PER_SWING, 0.0D, 100.0D);
            APPLY.add(() -> BossConfig.YOUMING_SCYTHE_LIFESTEAL_CAP_PER_SWING = youming_scythe_lifesteal_cap_per_swing_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Integer> youming_scythe_skill_cooldown_ticks_value = builder.defineInRange("youming_scythe_skill_cooldown_ticks", BossConfig.YOUMING_SCYTHE_SKILL_COOLDOWN_TICKS, 0, 72000);
            APPLY.add(() -> BossConfig.YOUMING_SCYTHE_SKILL_COOLDOWN_TICKS = youming_scythe_skill_cooldown_ticks_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Double> youming_scythe_skill_damage_value = builder.defineInRange("youming_scythe_skill_damage", BossConfig.YOUMING_SCYTHE_SKILL_DAMAGE, 0.0D, 1000.0D);
            APPLY.add(() -> BossConfig.YOUMING_SCYTHE_SKILL_DAMAGE = youming_scythe_skill_damage_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Double> youming_scythe_skill_radius_value = builder.defineInRange("youming_scythe_skill_radius", BossConfig.YOUMING_SCYTHE_SKILL_RADIUS, 0.0D, 32.0D);
            APPLY.add(() -> BossConfig.YOUMING_SCYTHE_SKILL_RADIUS = youming_scythe_skill_radius_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Double> youming_axe_shield_bonus_damage_value = builder.defineInRange("youming_axe_shield_bonus_damage", BossConfig.YOUMING_AXE_SHIELD_BONUS_DAMAGE, 0.0D, 1000.0D);
            APPLY.add(() -> BossConfig.YOUMING_AXE_SHIELD_BONUS_DAMAGE = youming_axe_shield_bonus_damage_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Integer> youming_axe_sunder_max_stacks_value = builder.defineInRange("youming_axe_sunder_max_stacks", BossConfig.YOUMING_AXE_SUNDER_MAX_STACKS, 0, 20);
            APPLY.add(() -> BossConfig.YOUMING_AXE_SUNDER_MAX_STACKS = youming_axe_sunder_max_stacks_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Integer> youming_axe_sunder_duration_ticks_value = builder.defineInRange("youming_axe_sunder_duration_ticks", BossConfig.YOUMING_AXE_SUNDER_DURATION_TICKS, 1, 72000);
            APPLY.add(() -> BossConfig.YOUMING_AXE_SUNDER_DURATION_TICKS = youming_axe_sunder_duration_ticks_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Double> youming_axe_sunder_damage_per_stack_value = builder.defineInRange("youming_axe_sunder_damage_per_stack", BossConfig.YOUMING_AXE_SUNDER_DAMAGE_PER_STACK, 0.0D, 1.0D);
            APPLY.add(() -> BossConfig.YOUMING_AXE_SUNDER_DAMAGE_PER_STACK = youming_axe_sunder_damage_per_stack_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Double> youming_axe_armor_pen_threshold_value = builder.defineInRange("youming_axe_armor_pen_threshold", BossConfig.YOUMING_AXE_ARMOR_PEN_THRESHOLD, 0.0D, 100.0D);
            APPLY.add(() -> BossConfig.YOUMING_AXE_ARMOR_PEN_THRESHOLD = youming_axe_armor_pen_threshold_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Double> youming_axe_armor_pen_ratio_value = builder.defineInRange("youming_axe_armor_pen_ratio", BossConfig.YOUMING_AXE_ARMOR_PEN_RATIO, 0.0D, 5.0D);
            APPLY.add(() -> BossConfig.YOUMING_AXE_ARMOR_PEN_RATIO = youming_axe_armor_pen_ratio_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Double> youming_axe_armor_pen_cap_value = builder.defineInRange("youming_axe_armor_pen_cap", BossConfig.YOUMING_AXE_ARMOR_PEN_CAP, 0.0D, 1000.0D);
            APPLY.add(() -> BossConfig.YOUMING_AXE_ARMOR_PEN_CAP = youming_axe_armor_pen_cap_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Integer> youming_axe_skill_cooldown_ticks_value = builder.defineInRange("youming_axe_skill_cooldown_ticks", BossConfig.YOUMING_AXE_SKILL_COOLDOWN_TICKS, 0, 72000);
            APPLY.add(() -> BossConfig.YOUMING_AXE_SKILL_COOLDOWN_TICKS = youming_axe_skill_cooldown_ticks_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Double> youming_axe_skill_damage_value = builder.defineInRange("youming_axe_skill_damage", BossConfig.YOUMING_AXE_SKILL_DAMAGE, 0.0D, 1000.0D);
            APPLY.add(() -> BossConfig.YOUMING_AXE_SKILL_DAMAGE = youming_axe_skill_damage_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Double> youming_axe_skill_shield_bonus_value = builder.defineInRange("youming_axe_skill_shield_bonus", BossConfig.YOUMING_AXE_SKILL_SHIELD_BONUS, 0.0D, 1000.0D);
            APPLY.add(() -> BossConfig.YOUMING_AXE_SKILL_SHIELD_BONUS = youming_axe_skill_shield_bonus_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Double> youming_axe_skill_range_value = builder.defineInRange("youming_axe_skill_range", BossConfig.YOUMING_AXE_SKILL_RANGE, 0.0D, 32.0D);
            APPLY.add(() -> BossConfig.YOUMING_AXE_SKILL_RANGE = youming_axe_skill_range_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Integer> youming_bow_mark_max_stacks_value = builder.defineInRange("youming_bow_mark_max_stacks", BossConfig.YOUMING_BOW_MARK_MAX_STACKS, 1, 20);
            APPLY.add(() -> BossConfig.YOUMING_BOW_MARK_MAX_STACKS = youming_bow_mark_max_stacks_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Integer> youming_bow_mark_duration_ticks_value = builder.defineInRange("youming_bow_mark_duration_ticks", BossConfig.YOUMING_BOW_MARK_DURATION_TICKS, 1, 72000);
            APPLY.add(() -> BossConfig.YOUMING_BOW_MARK_DURATION_TICKS = youming_bow_mark_duration_ticks_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Double> youming_bow_mark_damage_per_stack_value = builder.defineInRange("youming_bow_mark_damage_per_stack", BossConfig.YOUMING_BOW_MARK_DAMAGE_PER_STACK, 0.0D, 1.0D);
            APPLY.add(() -> BossConfig.YOUMING_BOW_MARK_DAMAGE_PER_STACK = youming_bow_mark_damage_per_stack_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Double> youming_bow_mark_extra_cap_value = builder.defineInRange("youming_bow_mark_extra_cap", BossConfig.YOUMING_BOW_MARK_EXTRA_CAP, 0.0D, 1000.0D);
            APPLY.add(() -> BossConfig.YOUMING_BOW_MARK_EXTRA_CAP = youming_bow_mark_extra_cap_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Double> youming_bow_tracking_range_value = builder.defineInRange("youming_bow_tracking_range", BossConfig.YOUMING_BOW_TRACKING_RANGE, 0.0D, 128.0D);
            APPLY.add(() -> BossConfig.YOUMING_BOW_TRACKING_RANGE = youming_bow_tracking_range_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Integer> youming_bow_tracking_ticks_value = builder.defineInRange("youming_bow_tracking_ticks", BossConfig.YOUMING_BOW_TRACKING_TICKS, 1, 72000);
            APPLY.add(() -> BossConfig.YOUMING_BOW_TRACKING_TICKS = youming_bow_tracking_ticks_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Double> youming_bow_tracking_speed_value = builder.defineInRange("youming_bow_tracking_speed", BossConfig.YOUMING_BOW_TRACKING_SPEED, 0.1D, 10.0D);
            APPLY.add(() -> BossConfig.YOUMING_BOW_TRACKING_SPEED = youming_bow_tracking_speed_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Double> youming_bow_tracking_turn_value = builder.defineInRange("youming_bow_tracking_turn", BossConfig.YOUMING_BOW_TRACKING_TURN, 0.01D, 1.0D);
            APPLY.add(() -> BossConfig.YOUMING_BOW_TRACKING_TURN = youming_bow_tracking_turn_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Integer> youming_bow_skill_cooldown_ticks_value = builder.defineInRange("youming_bow_skill_cooldown_ticks", BossConfig.YOUMING_BOW_SKILL_COOLDOWN_TICKS, 0, 72000);
            APPLY.add(() -> BossConfig.YOUMING_BOW_SKILL_COOLDOWN_TICKS = youming_bow_skill_cooldown_ticks_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Double> explosion_shockwave_radius_value = builder.defineInRange("explosion_shockwave_radius", BossConfig.EXPLOSION_SHOCKWAVE_RADIUS, 0.0D, 32.0D);
            APPLY.add(() -> BossConfig.EXPLOSION_SHOCKWAVE_RADIUS = explosion_shockwave_radius_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Double> explosion_resonance_shockwave_radius_value = builder.defineInRange("explosion_resonance_shockwave_radius", BossConfig.EXPLOSION_RESONANCE_SHOCKWAVE_RADIUS, 0.0D, 32.0D);
            APPLY.add(() -> BossConfig.EXPLOSION_RESONANCE_SHOCKWAVE_RADIUS = explosion_resonance_shockwave_radius_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Double> explosion_shockwave_damage_ratio_value = builder.defineInRange("explosion_shockwave_damage_ratio", BossConfig.EXPLOSION_SHOCKWAVE_DAMAGE_RATIO, 0.0D, 10.0D);
            APPLY.add(() -> BossConfig.EXPLOSION_SHOCKWAVE_DAMAGE_RATIO = explosion_shockwave_damage_ratio_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Double> explosion_resonance_shockwave_damage_bonus_value = builder.defineInRange("explosion_resonance_shockwave_damage_bonus", BossConfig.EXPLOSION_RESONANCE_SHOCKWAVE_DAMAGE_BONUS, 0.0D, 10.0D);
            APPLY.add(() -> BossConfig.EXPLOSION_RESONANCE_SHOCKWAVE_DAMAGE_BONUS = explosion_resonance_shockwave_damage_bonus_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Integer> explosion_meteor_cooldown_ticks_value = builder.defineInRange("explosion_meteor_cooldown_ticks", BossConfig.EXPLOSION_METEOR_COOLDOWN_TICKS, 0, 72000);
            APPLY.add(() -> BossConfig.EXPLOSION_METEOR_COOLDOWN_TICKS = explosion_meteor_cooldown_ticks_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Double> explosion_meteor_energy_cost_value = builder.defineInRange("explosion_meteor_energy_cost", BossConfig.EXPLOSION_METEOR_ENERGY_COST, 0.0D, 1000.0D);
            APPLY.add(() -> BossConfig.EXPLOSION_METEOR_ENERGY_COST = explosion_meteor_energy_cost_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Double> explosion_meteor_damage_multiplier_value = builder.defineInRange("explosion_meteor_damage_multiplier", BossConfig.EXPLOSION_METEOR_DAMAGE_MULTIPLIER, 0.0D, 100.0D);
            APPLY.add(() -> BossConfig.EXPLOSION_METEOR_DAMAGE_MULTIPLIER = explosion_meteor_damage_multiplier_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Double> explosion_meteor_max_distance_value = builder.defineInRange("explosion_meteor_max_distance", BossConfig.EXPLOSION_METEOR_MAX_DISTANCE, 1.0D, 128.0D);
            APPLY.add(() -> BossConfig.EXPLOSION_METEOR_MAX_DISTANCE = explosion_meteor_max_distance_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Double> explosion_meteor_radius_value = builder.defineInRange("explosion_meteor_radius", BossConfig.EXPLOSION_METEOR_RADIUS, 0.0D, 32.0D);
            APPLY.add(() -> BossConfig.EXPLOSION_METEOR_RADIUS = explosion_meteor_radius_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Double> explosion_meteor_knockback_value = builder.defineInRange("explosion_meteor_knockback", BossConfig.EXPLOSION_METEOR_KNOCKBACK, 0.0D, 10.0D);
            APPLY.add(() -> BossConfig.EXPLOSION_METEOR_KNOCKBACK = explosion_meteor_knockback_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Double> explosion_core_damage_bonus_value = builder.defineInRange("explosion_core_damage_bonus", BossConfig.EXPLOSION_CORE_DAMAGE_BONUS, 0.0D, 10.0D);
            APPLY.add(() -> BossConfig.EXPLOSION_CORE_DAMAGE_BONUS = explosion_core_damage_bonus_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Double> explosion_core_damage_reduction_value = builder.defineInRange("explosion_core_damage_reduction", BossConfig.EXPLOSION_CORE_DAMAGE_REDUCTION, 0.0D, 1.0D);
            APPLY.add(() -> BossConfig.EXPLOSION_CORE_DAMAGE_REDUCTION = explosion_core_damage_reduction_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Double> explosion_core_retaliate_chance_value = builder.defineInRange("explosion_core_retaliate_chance", BossConfig.EXPLOSION_CORE_RETALIATE_CHANCE, 0.0D, 1.0D);
            APPLY.add(() -> BossConfig.EXPLOSION_CORE_RETALIATE_CHANCE = explosion_core_retaliate_chance_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Double> explosion_resonance_retaliate_chance_value = builder.defineInRange("explosion_resonance_retaliate_chance", BossConfig.EXPLOSION_RESONANCE_RETALIATE_CHANCE, 0.0D, 1.0D);
            APPLY.add(() -> BossConfig.EXPLOSION_RESONANCE_RETALIATE_CHANCE = explosion_resonance_retaliate_chance_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Integer> explosion_core_retaliate_cooldown_ticks_value = builder.defineInRange("explosion_core_retaliate_cooldown_ticks", BossConfig.EXPLOSION_CORE_RETALIATE_COOLDOWN_TICKS, 0, 72000);
            APPLY.add(() -> BossConfig.EXPLOSION_CORE_RETALIATE_COOLDOWN_TICKS = explosion_core_retaliate_cooldown_ticks_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Double> explosion_core_retaliate_radius_value = builder.defineInRange("explosion_core_retaliate_radius", BossConfig.EXPLOSION_CORE_RETALIATE_RADIUS, 0.0D, 32.0D);
            APPLY.add(() -> BossConfig.EXPLOSION_CORE_RETALIATE_RADIUS = explosion_core_retaliate_radius_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Double> explosion_core_retaliate_damage_value = builder.defineInRange("explosion_core_retaliate_damage", BossConfig.EXPLOSION_CORE_RETALIATE_DAMAGE, 0.0D, 100.0D);
            APPLY.add(() -> BossConfig.EXPLOSION_CORE_RETALIATE_DAMAGE = explosion_core_retaliate_damage_value.get());
        }
        {
            final ModConfigSpec.ConfigValue<Double> explosion_core_retaliate_knockback_value = builder.defineInRange("explosion_core_retaliate_knockback", BossConfig.EXPLOSION_CORE_RETALIATE_KNOCKBACK, 0.0D, 10.0D);
            APPLY.add(() -> BossConfig.EXPLOSION_CORE_RETALIATE_KNOCKBACK = explosion_core_retaliate_knockback_value.get());
        }
        return builder.build();
    }

    private static void apply() {
        for (Runnable apply : APPLY) {
            apply.run();
        }
        sanitizePairs();
    }

    /**
     * 跨字段校正：{@code defineInRange} 只能约束单个字段，无法保证成对字段的大小关系。
     * 若玩家把最小值配得比最大值大，{@code RandomSource.nextInt(bound)} 会收到非正上界并抛异常；
     * 四个场地投掷物权重全为 0 时同样会导致 {@code nextInt(0)}。这里统一兜底。
     */
    private static void sanitizePairs() {
        BossConfig.AOE_MAX_ZONES = Math.max(BossConfig.AOE_MIN_ZONES, BossConfig.AOE_MAX_ZONES);
        BossConfig.AOE_MAX_HITS = Math.max(BossConfig.AOE_MIN_HITS, BossConfig.AOE_MAX_HITS);
        BossConfig.AOE_MAX_DAMAGE = Math.max(BossConfig.AOE_MIN_DAMAGE, BossConfig.AOE_MAX_DAMAGE);
        BossConfig.WAVE_MAX_MOBS = Math.max(BossConfig.WAVE_MIN_MOBS, BossConfig.WAVE_MAX_MOBS);
        BossConfig.PHASE2_SLASH_MAX_DAMAGE =
                Math.max(BossConfig.PHASE2_SLASH_MIN_DAMAGE, BossConfig.PHASE2_SLASH_MAX_DAMAGE);
        BossConfig.MISSILE_MAX_COUNT = Math.max(BossConfig.MISSILE_MIN_COUNT, BossConfig.MISSILE_MAX_COUNT);
        BossConfig.CAST_MAX_HITS = Math.max(BossConfig.CAST_MIN_HITS, BossConfig.CAST_MAX_HITS);
        BossConfig.WAVE_MAX_DISTANCE = Math.max(BossConfig.WAVE_MIN_DISTANCE, BossConfig.WAVE_MAX_DISTANCE);
        BossConfig.DODGE_MAX_DISTANCE = Math.max(BossConfig.DODGE_MIN_DISTANCE, BossConfig.DODGE_MAX_DISTANCE);
        BossConfig.ELITE_REDUCTION_MAX = Math.max(BossConfig.ELITE_REDUCTION_MIN, BossConfig.ELITE_REDUCTION_MAX);
        BossConfig.AOE_INTERVAL_FAST_TICKS = Math.min(BossConfig.AOE_INTERVAL_SLOW_TICKS, BossConfig.AOE_INTERVAL_FAST_TICKS);
        BossConfig.DEATH_RING_PENALTY_DURATION_TICKS =
                Math.max(BossConfig.DEATH_RING_PENALTY_INTERVAL_TICKS, BossConfig.DEATH_RING_PENALTY_DURATION_TICKS);
        BossConfig.WHITE_ROSE_PURIFY_LEVEL2 = Math.max(BossConfig.WHITE_ROSE_PURIFY_LEVEL1, BossConfig.WHITE_ROSE_PURIFY_LEVEL2);
        BossConfig.WHITE_ROSE_PURIFY_LEVEL3 = Math.max(BossConfig.WHITE_ROSE_PURIFY_LEVEL2, BossConfig.WHITE_ROSE_PURIFY_LEVEL3);
        BossConfig.WHITE_ROSE_PURIFY_LEVEL4 = Math.max(BossConfig.WHITE_ROSE_PURIFY_LEVEL3, BossConfig.WHITE_ROSE_PURIFY_LEVEL4);
        BossConfig.WHITE_ROSE_PURIFY_LEVEL5 = Math.max(BossConfig.WHITE_ROSE_PURIFY_LEVEL4, BossConfig.WHITE_ROSE_PURIFY_LEVEL5);
        BossConfig.WHITE_ROSE_WITHER_PURIFY =
                Math.max(BossConfig.WHITE_ROSE_PURIFY_LEVEL5, BossConfig.WHITE_ROSE_WITHER_PURIFY);
        BossConfig.RED_ROSE_CAP3_KILLS = Math.max(BossConfig.RED_ROSE_CAP2_KILLS, BossConfig.RED_ROSE_CAP3_KILLS);
        BossConfig.RED_ROSE_CAP4_KILLS = Math.max(BossConfig.RED_ROSE_CAP3_KILLS, BossConfig.RED_ROSE_CAP4_KILLS);
        BossConfig.RED_ROSE_CAP5_KILLS = Math.max(BossConfig.RED_ROSE_CAP4_KILLS, BossConfig.RED_ROSE_CAP5_KILLS);
        BossConfig.RED_ROSE_CAP6_KILLS = Math.max(BossConfig.RED_ROSE_CAP5_KILLS, BossConfig.RED_ROSE_CAP6_KILLS);
        BossConfig.RED_ROSE_TIDE_KILLS = Math.max(BossConfig.RED_ROSE_CAP6_KILLS, BossConfig.RED_ROSE_TIDE_KILLS);
        BossConfig.TWIN_FLOWER_HOLY_DURATION_TICKS =
                Math.max(BossConfig.TWIN_FLOWER_HOLY_INTERVAL_TICKS, BossConfig.TWIN_FLOWER_HOLY_DURATION_TICKS);
        BossConfig.BLOOD_FLOWER_FEAST_MAX_KILL_DAMAGE_BONUS =
                Math.max(0.0D, BossConfig.BLOOD_FLOWER_FEAST_MAX_KILL_DAMAGE_BONUS);
        BossConfig.HUAI_TREE_HEIGHT_MAX = Math.max(BossConfig.HUAI_TREE_HEIGHT_MIN, BossConfig.HUAI_TREE_HEIGHT_MAX);
        BossConfig.HUAI_TREE_CANOPY_RADIUS_MAX =
                Math.max(BossConfig.HUAI_TREE_CANOPY_RADIUS_MIN, BossConfig.HUAI_TREE_CANOPY_RADIUS_MAX);
        BossConfig.HUAI_TREE_TRUNK_RADIUS_MAX =
                Math.max(BossConfig.HUAI_TREE_TRUNK_RADIUS_MIN, BossConfig.HUAI_TREE_TRUNK_RADIUS_MAX);
        BossConfig.HUAI_TREE_BRANCH_COUNT_MAX =
                Math.max(BossConfig.HUAI_TREE_BRANCH_COUNT_MIN, BossConfig.HUAI_TREE_BRANCH_COUNT_MAX);
        BossConfig.HUAI_TREE_ROOT_COUNT_MAX =
                Math.max(BossConfig.HUAI_TREE_ROOT_COUNT_MIN, BossConfig.HUAI_TREE_ROOT_COUNT_MAX);
        BossConfig.NETHER_RIVERBANK_TEMPERATURE_MAX =
                Math.max(BossConfig.NETHER_RIVERBANK_TEMPERATURE_MIN, BossConfig.NETHER_RIVERBANK_TEMPERATURE_MAX);
        BossConfig.NETHER_RIVERBANK_EROSION_MAX =
                Math.max(BossConfig.NETHER_RIVERBANK_EROSION_MIN, BossConfig.NETHER_RIVERBANK_EROSION_MAX);
        BossConfig.NETHER_RIVERBANK_CONTINENTALNESS_MAX =
                Math.max(BossConfig.NETHER_RIVERBANK_CONTINENTALNESS_MIN, BossConfig.NETHER_RIVERBANK_CONTINENTALNESS_MAX);
        BossConfig.NETHER_RIVERBANK_CLIMATE_FEATHER =
                Math.clamp(BossConfig.NETHER_RIVERBANK_CLIMATE_FEATHER, 0.005D, 0.5D);
        BossConfig.NETHER_RIVERBANK_RIVER_HALF_WIDTH_MAX =
                Math.max(BossConfig.NETHER_RIVERBANK_RIVER_HALF_WIDTH_MIN, BossConfig.NETHER_RIVERBANK_RIVER_HALF_WIDTH_MAX);
        BossConfig.NETHER_RIVERBANK_BANK_WIDTH_MAX =
                Math.max(BossConfig.NETHER_RIVERBANK_BANK_WIDTH_MIN, BossConfig.NETHER_RIVERBANK_BANK_WIDTH_MAX);
        BossConfig.NETHER_RIVERBANK_RIVER_DEPTH_MAX =
                Math.max(BossConfig.NETHER_RIVERBANK_RIVER_DEPTH_MIN, BossConfig.NETHER_RIVERBANK_RIVER_DEPTH_MAX);
        BossConfig.NETHER_RIVERBANK_SURFACE_MAX_Y =
                Math.max(BossConfig.NETHER_RIVERBANK_SURFACE_MIN_Y, BossConfig.NETHER_RIVERBANK_SURFACE_MAX_Y);
        BossConfig.NETHER_RIVERBANK_BASALT_LAYER_MAX =
                Math.max(BossConfig.NETHER_RIVERBANK_BASALT_LAYER_MIN, BossConfig.NETHER_RIVERBANK_BASALT_LAYER_MAX);
        BossConfig.NETHER_RIVERBANK_WATER_LEVEL =
                Math.min(BossConfig.NETHER_RIVERBANK_WATER_LEVEL, BossConfig.NETHER_RIVERBANK_SURFACE_MAX_Y - 2);
        BossConfig.NETHER_RIVERBANK_POND_RADIUS_MAX =
                Math.max(BossConfig.NETHER_RIVERBANK_POND_RADIUS_MIN, BossConfig.NETHER_RIVERBANK_POND_RADIUS_MAX);
        BossConfig.NETHER_RIVERBANK_POND_DEPTH_MAX =
                Math.max(BossConfig.NETHER_RIVERBANK_POND_DEPTH_MIN, BossConfig.NETHER_RIVERBANK_POND_DEPTH_MAX);
        BossConfig.YOUMING_BARRIER_GAIN_PER_SECOND_CAP = Math.max(BossConfig.YOUMING_BARRIER_GAIN_PER_HIT_CAP,
                Math.min(BossConfig.YOUMING_BARRIER_GAIN_PER_SECOND_CAP, 1000.0D));
        BossConfig.YOUMING_ENERGY_MAX = Math.max(1.0D, BossConfig.YOUMING_ENERGY_MAX);
        BossConfig.YOUMING_BARRIER_MAX_ENERGY = Math.max(1.0D, BossConfig.YOUMING_BARRIER_MAX_ENERGY);
        BossConfig.EXPLOSION_RESONANCE_SHOCKWAVE_RADIUS = Math.max(BossConfig.EXPLOSION_SHOCKWAVE_RADIUS,
                BossConfig.EXPLOSION_RESONANCE_SHOCKWAVE_RADIUS);
        BossConfig.EXPLOSION_RESONANCE_RETALIATE_CHANCE = Math.max(BossConfig.EXPLOSION_CORE_RETALIATE_CHANCE,
                BossConfig.EXPLOSION_RESONANCE_RETALIATE_CHANCE);
        if (BossConfig.FIELD_WEIGHT_ARROW + BossConfig.FIELD_WEIGHT_TIPPED_ARROW
                + BossConfig.FIELD_WEIGHT_POTION + BossConfig.FIELD_WEIGHT_PROJECTILE <= 0) {
            // 全部为 0 时恢复默认权重，避免场地投掷物随机 nextInt(0) 崩溃。
            BossConfig.FIELD_WEIGHT_ARROW = 3;
            BossConfig.FIELD_WEIGHT_TIPPED_ARROW = 2;
            BossConfig.FIELD_WEIGHT_POTION = 1;
            BossConfig.FIELD_WEIGHT_PROJECTILE = 1;
        }
    }

    public static void onLoading(ModConfigEvent.Loading event) {
        if (event.getConfig().getSpec() == SPEC) { apply(); }
    }

    public static void onReloading(ModConfigEvent.Reloading event) {
        if (event.getConfig().getSpec() == SPEC) { apply(); }
    }
}
