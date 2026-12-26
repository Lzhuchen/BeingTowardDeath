package com.zhuchen.beingtowarddeath;

/**
 * 幽冥之主与精英怪物数值配置。
 *
 * <p>标注「已确定」的数值来自设计文档，不得擅自修改；标注「TODO」的数值为设计文档未定义的占位值，
 * 需由开发者确认后再定稿。时间单位均为 tick（20 tick = 1 秒）。
 */
public final class BossConfig {
    private BossConfig() {
    }

    // ---- 已确定 ----

    /** 第一阶段大范围攻击触发阈值（生命值低于此值）。 */
    public static volatile float PHASE1_AOE_HEALTH = 750.0F;
    /** 第一阶段结束生命值；低于等于此值时锁定为该值并进入过渡阶段。 */
    public static volatile float PHASE1_END_HEALTH = 500.0F;
    /** 第二阶段大范围法术触发阈值（生命值低于此值）。 */
    public static volatile float PHASE2_CAST_HEALTH = 100.0F;
    /** 单次受到伤害上限。 */
    public static volatile float DAMAGE_CAP = 100.0F;
    /** 伤害判定最小间隔：每 0.5 秒最多接受一次。 */
    public static volatile int DAMAGE_GATE_TICKS = 10;

    public static volatile int SHIELD_LAYERS = 3;
    /** 开局灰色护盾持续 10 秒，之后切换为非灰色护盾。 */
    public static volatile int SHIELD_OPENING_TICKS = 200;
    /** 非灰色护盾每 20 秒更换一次颜色。 */
    public static volatile int SHIELD_COLOR_TICKS = 400;
    /** 护盾层数归零后的恢复计时：10 秒。 */
    public static volatile int SHIELD_RECOVERY_TICKS = 200;

    /** 神殿环境效果判定间隔：15 秒。 */
    public static volatile int ENVIRONMENT_INTERVAL_TICKS = 300;
    /** 神殿环境效果持续时间：10 秒。 */
    public static volatile int ENVIRONMENT_EFFECT_TICKS = 200;
    /** 安全区域奖励「之触」持续时间：5 分钟。 */
    public static volatile int REWARD_TICKS = 6000;

    /** 第一阶段斩击伤害（随机类型）。 */
    public static volatile int PHASE1_SLASH_DAMAGE = 10;

    public static volatile int AOE_MIN_ZONES = 3;
    public static volatile int AOE_MAX_ZONES = 5;
    /** 安全区为边长 7 的立方体（7×7×7）。 */
    public static volatile int AOE_ZONE_SIZE = 7;
    /** 大范围攻击：从释放到冲击波的等待时间，5 秒。 */
    public static volatile int AOE_WINDUP_TICKS = 100;
    public static volatile int AOE_MIN_HITS = 2;
    public static volatile int AOE_MAX_HITS = 3;
    public static volatile int AOE_MIN_DAMAGE = 30;
    public static volatile int AOE_MAX_DAMAGE = 50;

    public static volatile int SUMMON_WAVES = 5;
    public static volatile int WAVE_MIN_MOBS = 5;
    public static volatile int WAVE_MAX_MOBS = 10;

    public static volatile int PHASE2_SLASH_MIN_DAMAGE = 15;
    public static volatile int PHASE2_SLASH_MAX_DAMAGE = 30;
    public static volatile int MISSILE_MIN_COUNT = 3;
    public static volatile int MISSILE_MAX_COUNT = 5;
    /** 施法前摇（蓄力）：5 秒。 */
    public static volatile int CAST_WINDUP_TICKS = 100;
    public static volatile double CAST_RADIUS = 10.0D;
    public static volatile int CAST_MIN_HITS = 10;
    public static volatile int CAST_MAX_HITS = 15;
    public static volatile float CAST_DAMAGE = 45.0F;

    /** 场地攻击权重：箭矢 3、药水箭 2、药水 1、投掷物 1。 */
    public static volatile int FIELD_WEIGHT_ARROW = 3;
    public static volatile int FIELD_WEIGHT_TIPPED_ARROW = 2;
    public static volatile int FIELD_WEIGHT_POTION = 1;
    public static volatile int FIELD_WEIGHT_PROJECTILE = 1;

    /** 第一阶段大范围攻击：满触发血量时的间隔，60 秒一次。 */
    public static volatile int AOE_INTERVAL_SLOW_TICKS = 1200;
    /** 第一阶段大范围攻击：生命值接近结束阈值时的最快间隔，20 秒一次。 */
    public static volatile int AOE_INTERVAL_FAST_TICKS = 400;

    /** 幽冥之主战斗音乐时长（tick），用于循环播放；音频实际约 249 秒。 */
    public static volatile int YOUMING_THEME_TICKS = 5000;

    // ---- 精英怪物 ----

    /** 简单难度下怪物成为精英的概率。 */
    public static volatile double ELITE_EASY_CHANCE = 0.05D;
    /** 普通难度下怪物成为精英的概率。 */
    public static volatile double ELITE_NORMAL_CHANCE = 0.10D;
    /** 困难难度下怪物成为精英的概率。 */
    public static volatile double ELITE_HARD_CHANCE = 0.15D;
    /** 精英对非免疫伤害的额外减免下限。 */
    public static volatile float ELITE_REDUCTION_MIN = 0.10F;
    /** 精英对非免疫伤害的额外减免上限。 */
    public static volatile float ELITE_REDUCTION_MAX = 0.20F;
    /** 精英追加下一种免疫的基础概率。 */
    public static volatile double ELITE_EXTRA_IMMUNITY_CHANCE = 0.10D;
    /** 每次追加免疫判定后，下一次追加概率的乘数。 */
    public static volatile double ELITE_EXTRA_IMMUNITY_DECAY = 0.10D;
    /** 精英攻击追加伤害占本次伤害的比例；每次攻击只追加一次，伤害类型从免疫类型中随机选取。 */
    public static volatile float ELITE_EXTRA_ATTACK_RATIO = 0.10F;
    /** 精英攻击触发主免疫类型对应特殊攻击的概率。 */
    public static volatile double ELITE_SPECIAL_ATTACK_CHANCE = 0.10D;
    /** 精英死亡时掉落主免疫类型对应结晶的概率，默认 50%。 */
    public static volatile double ELITE_CRYSTAL_DROP_CHANCE = 0.5D;
    /** 弹射物免疫（白色）精英的攻击速度倍率，近战与远程攻击均生效。 */
    public static volatile float ELITE_WHITE_ATTACK_SPEED_MULTIPLIER = 1.5F;

    // ---- 饰品 ----

    /** 衔尾蛇之印：每缺失 1 点生命值增加的伤害比例。 */
    public static volatile double OUROBOROS_MISSING_HEALTH_BONUS = 0.05D;
    /** 衔尾蛇之印：免死触发冷却。 */
    public static volatile int OUROBOROS_COOLDOWN_TICKS = 6000;
    /** 衔尾蛇之印：免死后的无敌帧。 */
    public static volatile int OUROBOROS_INVULNERABLE_TICKS = 100;
    /** 衔尾蛇之印：免死后抗性提升持续时间。 */
    public static volatile int OUROBOROS_RESISTANCE_TICKS = 100;
    /** 衔尾蛇之印：免死后抗性提升等级（0 = 抗性 I）。 */
    public static volatile int OUROBOROS_RESISTANCE_AMPLIFIER = 4;
    /** 衔尾蛇之印：免死触发后保留的生命值。 */
    public static volatile float OUROBOROS_SURVIVE_HEALTH = 1.0F;

    /** 死亡之眼：攻击被冻结目标的伤害倍率。 */
    public static volatile float EYE_FROZEN_DAMAGE_MULTIPLIER = 2.0F;
    /** 死亡之眼：被冻结目标死亡时的范围伤害（占其最大生命值的比例）。 */
    public static volatile float EYE_SHATTER_DAMAGE_RATIO = 0.5F;
    /** 死亡之眼：被冻结目标死亡时的范围伤害半径。 */
    public static volatile double EYE_SHATTER_RADIUS = 10.0D;
    /** 死亡之眼：攻击被冻结目标时对周围生物的溅射伤害比例。 */
    public static volatile float EYE_SPLASH_DAMAGE_RATIO = 0.5F;
    /** 死亡之眼：溅射范围（以目标为中心的膨胀格数）。 */
    public static volatile double EYE_SPLASH_RADIUS = 2.0D;

    /** 逆殁之环：每次死亡记录提供的减伤。 */
    public static volatile double DEATH_RING_REDUCTION_PER_DEATH = 0.001D;
    /** 逆殁之环：单项/整体减伤上限。 */
    public static volatile double DEATH_RING_REDUCTION_CAP = 0.20D;
    /** 逆殁之环：累计佩戴多少 tick 后无法主动取下（5 分钟）。 */
    public static volatile int DEATH_RING_LOCK_WEAR_TICKS = 6000;
    /** 逆殁之环惩罚判定间隔（30 秒）。 */
    public static volatile int DEATH_RING_PENALTY_INTERVAL_TICKS = 600;
    /** 逆殁之环惩罚效果持续时间；应不小于判定间隔以保持连续。 */
    public static volatile int DEATH_RING_PENALTY_DURATION_TICKS = 620;
    /** 逆殁之环：累计佩戴 10 分钟后持续虚弱。 */
    public static volatile int DEATH_RING_WEAKNESS_WEAR_TICKS = 12000;
    /** 逆殁之环：累计佩戴 15 分钟后持续缓慢。 */
    public static volatile int DEATH_RING_SLOWNESS_WEAR_TICKS = 18000;
    /** 逆殁之环：累计佩戴 20 分钟后持续挖掘疲劳。 */
    public static volatile int DEATH_RING_MINING_FATIGUE_WEAR_TICKS = 24000;
    /** 逆殁之环：累计佩戴 30 分钟后持续凋零。 */
    public static volatile int DEATH_RING_WITHER_WEAR_TICKS = 36000;

    /** 纸玫瑰：佩戴时吸收玩家获得经验的比例（0 表示不吸收）。 */
    public static volatile double PAPER_ROSE_XP_ABSORPTION = 0.5D;
    /** 纸玫瑰：提升附魔等级的基础经验，升到第 n 级需要该值 × n。 */
    public static volatile int PAPER_ROSE_XP_PER_LEVEL = 50;

    /** 白玫瑰：每记录一种亡灵生物提供的对亡灵伤害加成。 */
    public static volatile double WHITE_ROSE_DAMAGE_PER_TYPE = 0.01D;
    /** 白玫瑰 1 级：对亡灵伤害加成。 */
    public static volatile double WHITE_ROSE_LEVEL1_DAMAGE_BONUS = 0.05D;
    /** 白玫瑰 2 级：受到亡灵攻击的伤害减免。 */
    public static volatile double WHITE_ROSE_LEVEL2_DAMAGE_REDUCTION = 0.05D;
    /** 白玫瑰 3 级：击杀亡灵回复的生命值。 */
    public static volatile double WHITE_ROSE_LEVEL3_HEAL = 2.0D;
    /** 白玫瑰 4 级：周围施加缓慢的半径（格）。 */
    public static volatile double WHITE_ROSE_LEVEL4_RADIUS = 5.0D;
    /** 白玫瑰 4 级：周围亡灵缓慢持续时间（tick）。 */
    public static volatile int WHITE_ROSE_LEVEL4_SLOWNESS_TICKS = 40;
    /** 白玫瑰：净化值 = 目标最大生命 / 该值（四舍五入，至少 1）。 */
    public static volatile double WHITE_ROSE_PURIFY_HEALTH_DIVISOR = 15.0D;
    /** 白玫瑰：达到 1 级所需净化值。 */
    public static volatile int WHITE_ROSE_PURIFY_LEVEL1 = 25;
    /** 白玫瑰：达到 2 级所需净化值。 */
    public static volatile int WHITE_ROSE_PURIFY_LEVEL2 = 75;
    /** 白玫瑰：达到 3 级所需净化值。 */
    public static volatile int WHITE_ROSE_PURIFY_LEVEL3 = 150;
    /** 白玫瑰：达到 4 级所需净化值。 */
    public static volatile int WHITE_ROSE_PURIFY_LEVEL4 = 300;
    /** 白玫瑰：达到 5 级所需净化值。 */
    public static volatile int WHITE_ROSE_PURIFY_LEVEL5 = 500;
    /** 白玫瑰：净化值达到该值后，召唤凋零才会强化为凋零•灾厄。 */
    public static volatile int WHITE_ROSE_WITHER_PURIFY = 1000;

    /** 红玫瑰：造成伤害恢复生命值的比例。 */
    public static volatile double RED_ROSE_LIFESTEAL_RATIO = 0.10D;
    /** 红玫瑰：初始鲜血值。 */
    public static volatile int RED_ROSE_INITIAL_BLOOD = 100;
    /** 红玫瑰：每降低 1 点鲜血值所需的 tick 数（默认 200 tick = 10 秒）。 */
    public static volatile int RED_ROSE_DECAY_TICKS = 200;
    /** 红玫瑰：鲜血溢出范围伤害 = 鲜血上限 / 该值，由范围内生物均分。 */
    public static volatile double RED_ROSE_OVERFLOW_DAMAGE_DIVISOR = 10.0D;
    /** 红玫瑰：鲜血值高于 100 时击杀回复的生命值。 */
    public static volatile double RED_ROSE_KILL_HEAL = 2.0D;
    /** 红玫瑰：鲜血值高于 200 时的攻击力加成。 */
    public static volatile double RED_ROSE_ATTACK_BONUS = 0.025D;
    /** 红玫瑰：鲜血值高于 400 时的攻击速度加成。 */
    public static volatile double RED_ROSE_ATTACK_SPEED_BONUS = 0.10D;
    /** 红玫瑰：鲜血值高于 800 时的受伤减免。 */
    public static volatile double RED_ROSE_DAMAGE_REDUCTION = 0.05D;
    /** 红玫瑰：鲜血值低于 0 时每次失去的生命值。 */
    public static volatile double RED_ROSE_LOW_BLOOD_DAMAGE = 2.0D;
    /** 红玫瑰：鲜血值低于 0 时失去生命的间隔（tick）。 */
    public static volatile int RED_ROSE_LOW_BLOOD_INTERVAL_TICKS = 40;
    /** 红玫瑰：击杀该数量生物后鲜血上限提升至 200。 */
    public static volatile int RED_ROSE_CAP2_KILLS = 25;
    /** 红玫瑰：击杀该数量生物后鲜血上限提升至 400。 */
    public static volatile int RED_ROSE_CAP3_KILLS = 75;
    /** 红玫瑰：击杀该数量生物后鲜血上限提升至 600。 */
    public static volatile int RED_ROSE_CAP4_KILLS = 150;
    /** 红玫瑰：击杀该数量生物后鲜血上限提升至 800。 */
    public static volatile int RED_ROSE_CAP5_KILLS = 300;
    /** 红玫瑰：击杀该数量生物后鲜血上限提升至 1000。 */
    public static volatile int RED_ROSE_CAP6_KILLS = 500;
    /** 红玫瑰：累计击杀达到该数量后才能召唤灾厄狂潮。 */
    public static volatile int RED_ROSE_TIDE_KILLS = 1000;

    // ---- 灾厄狂潮 ----

    /** 灾厄狂潮总波次。 */
    public static volatile int TIDE_MAX_WAVES = 10;
    /** 每波敌人基础数量倍率（默认 2 倍）。 */
    public static volatile double TIDE_BASE_COUNT_MULTIPLIER = 2.0D;
    /** 每多 1 名参与玩家增加的敌人数量比例。 */
    public static volatile double TIDE_PLAYER_COUNT_BONUS = 0.5D;
    /** 每完成一波，后续波次敌人生命值成长比例。 */
    public static volatile double TIDE_WAVE_HEALTH_GROWTH = 0.08D;
    /** 每完成一波，后续波次敌人攻击伤害成长比例。 */
    public static volatile double TIDE_WAVE_DAMAGE_GROWTH = 0.05D;
    /** 清空一波后到下一波出现的间隔（tick）。 */
    public static volatile int TIDE_WAVE_DELAY_TICKS = 100;
    /** 紧急状态下的波次间隔（tick）。 */
    public static volatile int TIDE_EMERGENCY_WAVE_DELAY_TICKS = 60;
    /** 村庄内村民死亡达到该数量后进入紧急状态。 */
    public static volatile int TIDE_VILLAGER_DEATH_EMERGENCY = 5;
    /** 袭击中心周围编入敌对生物 / 扫描灾厄村民拾取旗帜的半径（格）。 */
    public static volatile double TIDE_DRAFT_RADIUS = 50.0D;
    /** 编入周围敌对生物的扫描间隔（tick）。 */
    public static volatile int TIDE_DRAFT_INTERVAL_TICKS = 20;
    /** 周围额外刷怪间隔（tick）。 */
    public static volatile int TIDE_AMBIENT_SPAWN_INTERVAL_TICKS = 60;
    /** 紧急状态下的额外刷怪间隔（tick）。 */
    public static volatile int TIDE_AMBIENT_EMERGENCY_INTERVAL_TICKS = 30;
    /** 第 1 波基础精英概率。 */
    public static volatile double TIDE_ELITE_BASE_CHANCE = 0.05D;
    /** 每提升一波增加的精英概率。 */
    public static volatile double TIDE_ELITE_WAVE_CHANCE = 0.03D;
    /** 玩家装备强度可提供的精英概率加成上限。 */
    public static volatile double TIDE_ELITE_EQUIPMENT_BONUS = 0.15D;
    /** 袭击队长相对原版的生命提升。 */
    public static volatile double TIDE_CAPTAIN_HEALTH_BONUS = 0.05D;
    /** 袭击队长相对原版的移速提升。 */
    public static volatile double TIDE_CAPTAIN_SPEED_BONUS = 0.05D;
    /** 队长存活时全体袭击成员移速提升。 */
    public static volatile double TIDE_CAPTAIN_AURA_SPEED = 0.02D;
    /** 队长存活时全体袭击成员额外护甲值。 */
    public static volatile double TIDE_CAPTAIN_AURA_ARMOR = 2.0D;
    /** 队长存活时全体袭击成员攻击伤害提升。 */
    public static volatile double TIDE_CAPTAIN_AURA_DAMAGE = 0.05D;
    /** 劫掠兽冲撞冷却（tick，默认 20 秒）。 */
    public static volatile int TIDE_RAVAGER_CHARGE_COOLDOWN_TICKS = 400;
    /** 蜘蛛在玩家脚下放置蜘蛛网的冷却（tick，默认 1 分钟）。 */
    public static volatile int TIDE_SPIDER_WEB_COOLDOWN_TICKS = 1200;
    /** 灾厄统领生命值。 */
    public static volatile double TIDE_WARLORD_HEALTH = 100.0D;
    /** 灾厄统领刷新袭击成员的间隔（tick）。 */
    public static volatile int TIDE_WARLORD_SPAWN_INTERVAL_TICKS = 80;
    /** 三重烟花弩单发烟花伤害。 */
    public static volatile double TIDE_FIREWORK_DAMAGE = 10.0D;
    /** 袭击范围内无玩家持续该 tick 数后判定失败。 */
    public static volatile int TIDE_LOSS_TIMEOUT_TICKS = 1200;
    public static volatile int TIDE_TIMEOUT_TICKS = 48000;
    /** 胜利后免费交易生效的村庄半径（格）。 */
    public static volatile double TIDE_FREE_TRADE_RADIUS = 128.0D;

    // ---- 纯洁之花、染血之花与双生花 ----

    /** 永恒圣裁：持续 20 秒（400 tick）。 */
    public static volatile int HOLY_DURATION_TICKS = 400;
    /** 永恒圣裁：冷却 160 秒（3200 tick）。 */
    public static volatile int HOLY_COOLDOWN_TICKS = 3200;
    /** 永恒圣裁：以玩家为中心的作用半径（格）。 */
    public static volatile double HOLY_RADIUS = 15.0D;
    /** 圣洁：亡灵受到玩家伤害的倍率（2.0 = 翻倍）。 */
    public static volatile double HOLY_UNDEAD_DAMAGE_MULTIPLIER = 2.0D;
    /** 圣洁：非亡灵友方受到的伤害减免。 */
    public static volatile double HOLY_DAMAGE_REDUCTION = 0.20D;
    /** 圣洁：友方每秒持续治疗量。 */
    public static volatile double HOLY_HEAL_PER_SECOND = 1.0D;
    /** 圣洁：友方获得的生命恢复等级（1 = 生命恢复 II，0 = 生命恢复 I）。 */
    public static volatile int HOLY_REGENERATION_AMPLIFIER = 1;
    /** 圣洁：友方清除负面效果与持续治疗的间隔（tick）。 */
    public static volatile int HOLY_CLEANSE_INTERVAL_TICKS = 20;
    /** 永恒圣裁结束时，亡灵均分范围内所有玩家伤害的倍率（5.0 = 500%）。 */
    public static volatile double HOLY_END_DAMAGE_MULTIPLIER = 5.0D;

    /** 染血之花：初始与最大鲜血值。 */
    public static volatile int BLOOD_FLOWER_INITIAL_BLOOD = 1000;
    /** 染血之花：每次恢复的鲜血值。 */
    public static volatile double BLOOD_FLOWER_REGEN_AMOUNT = 1.0D;
    /** 染血之花：每恢复 1 点鲜血值的间隔（tick，默认 100 tick = 5 秒）。 */
    public static volatile int BLOOD_FLOWER_REGEN_INTERVAL_TICKS = 100;
    /** 血色终宴：基础持续时间（tick，默认 300 tick = 15 秒）。 */
    public static volatile int BLOOD_FLOWER_FEAST_DURATION_TICKS = 300;
    /** 血色终宴：冷却时间（tick，默认 3200 tick = 160 秒）。 */
    public static volatile int BLOOD_FLOWER_FEAST_COOLDOWN_TICKS = 3200;
    /** 血色终宴：每秒消耗的鲜血值。 */
    public static volatile double BLOOD_FLOWER_FEAST_BLOOD_DRAIN_PER_SECOND = 20.0D;
    /** 血色终宴：攻击伤害加成（0.5 = +50%）。 */
    public static volatile double BLOOD_FLOWER_FEAST_ATTACK_BONUS = 0.50D;
    /** 血色终宴：攻击速度加成（0.3 = +30%）。 */
    public static volatile double BLOOD_FLOWER_FEAST_ATTACK_SPEED_BONUS = 0.30D;
    /** 血色终宴：生命偷取倍率（2.0 = 两倍）。 */
    public static volatile double BLOOD_FLOWER_FEAST_LIFESTEAL_MULTIPLIER = 2.0D;
    /** 血色终宴：每次击杀恢复的最大生命比例（0.05 = 5%）。 */
    public static volatile double BLOOD_FLOWER_FEAST_KILL_HEAL_RATIO = 0.05D;
    /** 血色终宴：每次击杀延长的持续时间（tick，默认 20 tick = 1 秒）。 */
    public static volatile int BLOOD_FLOWER_FEAST_KILL_EXTENSION_TICKS = 20;
    /** 血色终宴：击杀延长上限（tick，默认 200 tick = 10 秒）。 */
    public static volatile int BLOOD_FLOWER_FEAST_MAX_EXTENSION_TICKS = 200;
    /** 血色终宴结束引爆：以玩家攻击力为基准的倍率（8.0 = 800%）。 */
    public static volatile double BLOOD_FLOWER_FEAST_DETONATION_ATTACK_RATIO = 8.0D;
    /** 血色终宴结束引爆 / 血痕死亡爆炸的作用半径（格）。 */
    public static volatile double BLOOD_FLOWER_FEAST_DETONATION_RADIUS = 5.0D;
    /** 血色终宴：每次击杀提升的引爆伤害比例（0.10 = 10%）。 */
    public static volatile double BLOOD_FLOWER_FEAST_KILL_DAMAGE_BONUS = 0.10D;
    /** 血色终宴：击杀提升引爆伤害的上限（2.0 = 200%）。 */
    public static volatile double BLOOD_FLOWER_FEAST_MAX_KILL_DAMAGE_BONUS = 2.0D;

    /** 血痕：持续时间（tick，默认 100 tick = 5 秒）。 */
    public static volatile int BLOOD_MARK_DURATION_TICKS = 100;
    /** 血痕：每秒持续伤害。 */
    public static volatile double BLOOD_MARK_DAMAGE_PER_SECOND = 2.0D;
    /** 血痕：携带者死亡时爆发伤害占其最大生命的比例（0.15 = 15%）。 */
    public static volatile double BLOOD_MARK_DEATH_DAMAGE_RATIO = 0.15D;
    /** 血痕：携带者死亡时爆发的作用半径（格）。 */
    public static volatile double BLOOD_MARK_DEATH_RADIUS = 5.0D;

    /** 双生花：每隔多久获得一次圣洁（tick，默认 200 tick = 10 秒）。 */
    public static volatile int TWIN_FLOWER_HOLY_INTERVAL_TICKS = 200;
    /** 双生花：圣洁的持续时间（tick，默认 220 tick = 11 秒，保证连续覆盖）。 */
    public static volatile int TWIN_FLOWER_HOLY_DURATION_TICKS = 220;
    /** 双生花：攻击时施加血痕的概率（0.20 = 20%）。 */
    public static volatile double TWIN_FLOWER_MARK_CHANCE = 0.20D;

    // ---- 纯洁之剑与染血之镰 ----

    /** 纯洁之剑：对亡灵生物的额外伤害（0.5 = +50%）。 */
    public static volatile double PURE_SWORD_UNDEAD_BONUS = 0.50D;
    /** 纯洁之剑：永恒圣裁期间对亡灵生物的额外伤害（1.0 = +100%）。 */
    public static volatile double PURE_SWORD_JUDGMENT_UNDEAD_BONUS = 1.0D;
    /** 纯洁之剑：击杀亡灵生物恢复的生命值。 */
    public static volatile double PURE_SWORD_KILL_HEAL = 2.0D;
    /** 纯洁之剑：命中亡灵时施加的圣洁持续时间（tick）。 */
    public static volatile int PURE_SWORD_HOLY_DURATION_TICKS = 200;
    /** 纯洁之剑：净化冲击消耗的净化值。 */
    public static volatile int PURE_SWORD_SHOCK_PURIFY_COST = 100;
    /** 纯洁之剑：净化冲击的半径（格）。 */
    public static volatile double PURE_SWORD_SHOCK_RADIUS = 8.0D;
    /** 纯洁之剑：净化冲击对亡灵的伤害倍率（3.0 = 此次攻击的 300%）。 */
    public static volatile double PURE_SWORD_SHOCK_DAMAGE_RATIO = 3.0D;
    /** 纯洁之剑：净化冲击对亡灵施加的缓慢持续时间（tick）。 */
    public static volatile int PURE_SWORD_SHOCK_SLOWNESS_TICKS = 100;
    /** 纯洁之剑：净化冲击对亡灵施加的缓慢等级（1 = 缓慢 II）。 */
    public static volatile int PURE_SWORD_SHOCK_SLOWNESS_AMPLIFIER = 1;
    /** 纯洁之剑：右键修复每点耐久消耗的净化值。 */
    public static volatile int PURE_SWORD_REPAIR_PURIFY_PER_DURABILITY = 1;

    /** 染血之镰：额外攻击距离（格）。 */
    public static volatile double BLOOD_SCYTHE_REACH_BONUS = 1.0D;
    /** 染血之镰：击杀回复目标最大生命的比例（0.02 = 2%）。 */
    public static volatile double BLOOD_SCYTHE_KILL_HEAL_RATIO = 0.02D;
    /** 染血之镰：溢出回复转化的临时生命上限。 */
    public static volatile double BLOOD_SCYTHE_ABSORPTION_CAP = 5.0D;
    /** 染血之镰：杀戮层数上限。 */
    public static volatile int BLOOD_SCYTHE_KILL_STACK_MAX = 20;
    /** 染血之镰：杀戮层数持续时间（tick，默认 200 = 10 秒）。 */
    public static volatile int BLOOD_SCYTHE_KILL_STACK_DURATION_TICKS = 200;
    /** 染血之镰：每层杀戮的伤害加成（0.01 = +1%）。 */
    public static volatile double BLOOD_SCYTHE_KILL_STACK_DAMAGE = 0.01D;
    /** 染血之镰：每层杀戮的攻击速度加成（0.005 = +0.5%）。 */
    public static volatile double BLOOD_SCYTHE_KILL_STACK_ATTACK_SPEED = 0.005D;
    /** 染血之镰：与染血之花联动消耗的鲜血值。 */
    public static volatile int BLOOD_SCYTHE_SYNERGY_BLOOD_COST = 100;
    /** 染血之镰：联动增益持续时间（tick，默认 160 = 8 秒）。 */
    public static volatile int BLOOD_SCYTHE_SYNERGY_DURATION_TICKS = 160;
    /** 染血之镰：联动增益的伤害加成（0.3 = +30%）。 */
    public static volatile double BLOOD_SCYTHE_SYNERGY_DAMAGE = 0.30D;
    /** 染血之镰：联动增益的攻击速度加成（0.2 = +20%）。 */
    public static volatile double BLOOD_SCYTHE_SYNERGY_ATTACK_SPEED = 0.20D;
    /** 染血之镰：联动增益的生命偷取倍率。 */
    public static volatile double BLOOD_SCYTHE_SYNERGY_LIFESTEAL_MULTIPLIER = 2.0D;
    /** 染血之镰：血色终宴期间攻击距离的倍率（1.5 = 基础的 1.5 倍）。 */
    public static volatile double BLOOD_SCYTHE_FEAST_REACH_MULTIPLIER = 1.5D;
    /** 染血之镰：血色终宴期间的额外伤害（1.0 = +100%）。 */
    public static volatile double BLOOD_SCYTHE_FEAST_DAMAGE_BONUS = 1.0D;
    /** 染血之镰：血色终宴横扫的半宽（格）。 */
    public static volatile double BLOOD_SCYTHE_FEAST_SWEEP_HALF_WIDTH = 1.5D;
    /** 染血之镰：右键修复每点耐久消耗的鲜血值。 */
    public static volatile double BLOOD_SCYTHE_REPAIR_BLOOD_PER_DURABILITY = 1.0D;

    // ---- TODO：设计文档未定义，以下为占位值 ----

    /** 第一阶段斩击触发与命中范围。 */
    public static volatile double PHASE1_SLASH_RANGE = 5.0D;
    /** 第二阶段「靠近」Boss 的判定距离。 */
    public static volatile double SLASH_RANGE = 3.0D;
    /** TODO：斩击击退强度（文档要求「大幅击退」，具体数值未定）。 */
    public static volatile double SLASH_KNOCKBACK = 2.0D;
    /** TODO：斩击冷却。 */
    public static volatile int SLASH_COOLDOWN_TICKS = 60;
    /** 场地攻击起始速率：每 2 秒 3 个。 */
    public static volatile double FIELD_START_PER_SECOND = 1.5D;
    /** 场地攻击最大速率：每秒 10 个。 */
    public static volatile double FIELD_END_PER_SECOND = 10.0D;
    /** 从起始速率线性爬升到最大速率的 tick 数：180 秒。 */
    public static volatile int FIELD_RAMP_TICKS = 3600;
    /** TODO：第二阶段行动之间的冷却。 */
    public static volatile int ACTION_COOLDOWN_TICKS = 60;
    /** TODO：飞弹发射间隔。 */
    public static volatile int MISSILE_INTERVAL_TICKS = 6;
    /** TODO：大范围法术每次伤害之间的间隔。 */
    public static volatile int CAST_HIT_INTERVAL_TICKS = 10;
    /** TODO：大范围法术冷却。 */
    public static volatile int CAST_COOLDOWN_TICKS = 600;
    /** TODO：被攻击时瞬移闪避的概率。 */
    public static volatile double DODGE_CHANCE = 0.2D;
    /** TODO：瞬移闪避的距离范围（格）。 */
    public static volatile double DODGE_MIN_DISTANCE = 8.0D;
    public static volatile double DODGE_MAX_DISTANCE = 12.0D;
    /** TODO：瞬移靠近玩家的概率（行动选择时）。 */
    public static volatile double APPROACH_TELEPORT_CHANCE = 0.2D;
    /** TODO：瞬移靠近后距离玩家的格数。 */
    public static volatile double APPROACH_DISTANCE = 2.5D;
    /** TODO：过渡阶段召唤怪物的落点范围（距离召唤者的格数）。 */
    public static volatile double WAVE_MIN_DISTANCE = 6.0D;
    public static volatile double WAVE_MAX_DISTANCE = 12.0D;
    /** 过渡阶段召唤生物的索敌范围：覆盖整个 50×100 大平台。 */
    public static volatile double WAVE_FOLLOW_RANGE = 200.0D;

    // ---- 古槐树 ----

    /** 古槐树最低高度（格）。 */
    public static volatile int HUAI_TREE_HEIGHT_MIN = 14;
    /** 古槐树最高高度（格）。 */
    public static volatile int HUAI_TREE_HEIGHT_MAX = 20;
    /** 古槐树树冠目标半径下限（格）。 */
    public static volatile double HUAI_TREE_CANOPY_RADIUS_MIN = 7.5D;
    /** 古槐树树冠目标半径上限（格）。 */
    public static volatile double HUAI_TREE_CANOPY_RADIUS_MAX = 10.5D;
    /** 古槐树树干底部半径下限（格，直径 = 2 × 半径）。 */
    public static volatile double HUAI_TREE_TRUNK_RADIUS_MIN = 1.5D;
    /** 古槐树树干底部半径上限（格，直径 = 2 × 半径）。 */
    public static volatile double HUAI_TREE_TRUNK_RADIUS_MAX = 2.5D;
    /** 每棵古槐树的主枝数量下限。 */
    public static volatile int HUAI_TREE_BRANCH_COUNT_MIN = 6;
    /** 每棵古槐树的主枝数量上限。 */
    public static volatile int HUAI_TREE_BRANCH_COUNT_MAX = 10;
    /** 每棵古槐树的外露根系数量下限。 */
    public static volatile int HUAI_TREE_ROOT_COUNT_MIN = 6;
    /** 每棵古槐树的外露根系数量上限。 */
    public static volatile int HUAI_TREE_ROOT_COUNT_MAX = 10;
    /** 每片树叶下方生成槐花的概率。 */
    public static volatile double HUAI_TREE_FLOWER_CHANCE = 0.08D;

    // ---- 幽冥河滩（nether_riverbank） ----

    /** 是否启用幽冥河滩群系选择与地形改造。 */
    public static volatile boolean NETHER_RIVERBANK_ENABLED = true;
    /** 群系气候筛选：温度区间（未量化坐标，温带）。 */
    public static volatile double NETHER_RIVERBANK_TEMPERATURE_MIN = -0.15D;
    public static volatile double NETHER_RIVERBANK_TEMPERATURE_MAX = 0.20D;
    /** 群系气候筛选：侵蚀度区间（较高值为平坦低地）。 */
    public static volatile double NETHER_RIVERBANK_EROSION_MIN = 0.05D;
    public static volatile double NETHER_RIVERBANK_EROSION_MAX = 0.55D;
    /** 群系气候筛选：大陆性区间（较高值为更深的内陆，默认 0.45～1.0 以保持稀有）。 */
    public static volatile double NETHER_RIVERBANK_CONTINENTALNESS_MIN = 0.45D;
    public static volatile double NETHER_RIVERBANK_CONTINENTALNESS_MAX = 1.0D;
    /** 群系气候边界羽化宽度（气候参数单位）；越靠近气候区间边缘，地形越平滑过渡回原版地貌。 */
    public static volatile double NETHER_RIVERBANK_CLIMATE_FEATHER = 0.03D;
    /** 河岸外侧向原版地形过渡的宽度（格），同时也是群系选择的外扩余量。 */
    public static volatile int NETHER_RIVERBANK_EDGE_BLEND = 20;
    /** 河流半宽（格）区间，沿河缓慢随机变化。 */
    public static volatile int NETHER_RIVERBANK_RIVER_HALF_WIDTH_MIN = 12;
    public static volatile int NETHER_RIVERBANK_RIVER_HALF_WIDTH_MAX = 20;
    /** 河流两侧河岸扩展宽度（格）区间，沿河缓慢随机变化。 */
    public static volatile int NETHER_RIVERBANK_BANK_WIDTH_MIN = 50;
    public static volatile int NETHER_RIVERBANK_BANK_WIDTH_MAX = 100;
    /** 紧邻河流、保留灵魂沙表土的河岸窄带宽度（格，从河岸内缘向陆地量取）。 */
    public static volatile int NETHER_RIVERBANK_RIVER_SOUL_SAND_WIDTH = 6;
    /** 河心最大水深（格）区间，沿河缓慢随机变化。 */
    public static volatile int NETHER_RIVERBANK_RIVER_DEPTH_MIN = 4;
    public static volatile int NETHER_RIVERBANK_RIVER_DEPTH_MAX = 10;
    /** 弱水最顶层水方块所在 Y（河流与水潭共用）；水面上表面 Y+1，默认 62 对应水面 Y=63，与原版海平面平齐。 */
    public static volatile int NETHER_RIVERBANK_WATER_LEVEL = 62;
    /** 陆地地表高度目标区间（Y）。 */
    public static volatile int NETHER_RIVERBANK_SURFACE_MIN_Y = 60;
    public static volatile int NETHER_RIVERBANK_SURFACE_MAX_Y = 80;
    /** 地表层总厚度（表土方块 + 下方灵魂土）。 */
    public static volatile int NETHER_RIVERBANK_SURFACE_LAYER_THICKNESS = 5;
    /** 地表小范围灵魂沙斑块的网格边长（格，每个网格最多一个斑块）。 */
    public static volatile int NETHER_RIVERBANK_SURFACE_SOUL_SAND_PATCH_CELL = 16;
    /** 每个网格生成灵魂沙斑块的概率。 */
    public static volatile double NETHER_RIVERBANK_SURFACE_SOUL_SAND_PATCH_CHANCE = 0.35D;
    /** 灵魂沙斑块的最大半径（格）。 */
    public static volatile int NETHER_RIVERBANK_SURFACE_SOUL_SAND_PATCH_RADIUS = 4;
    /** 地表层以下替换为玄武岩的岩石层数区间（格）。 */
    public static volatile int NETHER_RIVERBANK_BASALT_LAYER_MIN = 5;
    public static volatile int NETHER_RIVERBANK_BASALT_LAYER_MAX = 8;
    /** 墓碑网格边长（格）：每个网格最多生成 1 个墓碑，约等于群系沿河的一段。 */
    public static volatile int NETHER_RIVERBANK_TOMBSTONE_CELL = 1024;
    /** 每个墓碑网格生成墓碑的概率。 */
    public static volatile double NETHER_RIVERBANK_TOMBSTONE_CHANCE = 1.0D;
    /** 地表层以下继续转换为灵魂土的自然地下深度（格，不替换洞穴与矿石）。 */
    public static volatile int NETHER_RIVERBANK_SUBSURFACE_DEPTH = 32;
    /** 河流与地表噪声尺度倍率（越大河道越密集、越蜿蜒）。 */
    public static volatile double NETHER_RIVERBANK_RIVER_SCALE = 1.0D;
    /** 每个区块生成独立水潭的概率。 */
    public static volatile double NETHER_RIVERBANK_POND_CHANCE = 0.10D;
    /** 水潭半径（格）区间。 */
    public static volatile int NETHER_RIVERBANK_POND_RADIUS_MIN = 3;
    public static volatile int NETHER_RIVERBANK_POND_RADIUS_MAX = 5;
    /** 水潭深度（格）区间。 */
    public static volatile int NETHER_RIVERBANK_POND_DEPTH_MIN = 2;
    public static volatile int NETHER_RIVERBANK_POND_DEPTH_MAX = 5;
    /** 水潭边缘灵魂沙环的宽度（格）。 */
    public static volatile int NETHER_RIVERBANK_POND_EDGE_WIDTH = 2;
    /** 水潭生成前允许的地形高差上限（格）。 */
    public static volatile int NETHER_RIVERBANK_POND_MAX_SLOPE = 3;
    // ---- 幽冥系列（1.0.203 重设计） ----
    /** 幽冥值上限（默认 100）。 */
    public static volatile double YOUMING_ENERGY_MAX = 100.0D;
    /** 使用幽冥武器造成 1 点实际生命伤害获得的幽冥值。 */
    public static volatile double YOUMING_ENERGY_GAIN_PER_DAMAGE_DEALT = 0.5D;
    /** 单次攻击获得幽冥值的上限。 */
    public static volatile double YOUMING_ENERGY_GAIN_DEALT_CAP = 5.0D;
    /** 穿戴幽冥盔甲受到 1 点实际生命伤害获得的幽冥值。 */
    public static volatile double YOUMING_ENERGY_GAIN_PER_DAMAGE_TAKEN = 0.5D;
    /** 单次受伤获得幽冥值的上限。 */
    public static volatile double YOUMING_ENERGY_GAIN_TAKEN_CAP = 3.0D;
    /** 幽冥头盔「幽冥洞察」感知半径（格）。 */
    public static volatile double YOUMING_HELMET_SENSE_RADIUS = 16.0D;
    /** 幽冥头盔感知刷新间隔（tick）。 */
    public static volatile int YOUMING_HELMET_SENSE_INTERVAL_TICKS = 5;
    /** 幽冥头盔感知最多显示的目标数。 */
    public static volatile int YOUMING_HELMET_SENSE_MAX_TARGETS = 32;
    /** 幽冥壁垒能量上限。 */
    public static volatile double YOUMING_BARRIER_MAX_ENERGY = 100.0D;
    /** 幽冥壁垒每 1 点实际生命伤害积累的能量。 */
    public static volatile double YOUMING_BARRIER_GAIN_MULTIPLIER = 3.0D;
    /** 幽冥壁垒单次受伤最多积累的能量。 */
    public static volatile double YOUMING_BARRIER_GAIN_PER_HIT_CAP = 15.0D;
    /** 幽冥壁垒每秒最多积累的能量。 */
    public static volatile double YOUMING_BARRIER_GAIN_PER_SECOND_CAP = 15.0D;
    /** 幽冥壁垒脱战判定时间（10 秒）。 */
    public static volatile int YOUMING_BARRIER_COMBAT_TIMEOUT_TICKS = 200;
    /** 幽冥壁垒脱战后每秒减少的能量。 */
    public static volatile double YOUMING_BARRIER_DECAY_PER_SECOND = 5.0D;
    /** 幽冥壁垒触发后最多吸收的伤害。 */
    public static volatile double YOUMING_BARRIER_ABSORB_AMOUNT = 8.0D;
    /** 幽冥壁垒触发后的吸收持续时间（2 秒）。 */
    public static volatile int YOUMING_BARRIER_ABSORB_TICKS = 40;
    /** 幽冥壁垒触发冷却（30 秒）。 */
    public static volatile int YOUMING_BARRIER_COOLDOWN_TICKS = 600;
    /** 幽影步伐获得一层所需的连续奔跑时间（3 秒）。 */
    public static volatile int YOUMING_SHADOW_SPRINT_TICKS = 60;
    /** 幽影步伐最大层数（1–3）。 */
    public static volatile int YOUMING_SHADOW_MAX_STACKS = 3;
    /** 每层幽影的持续时间（8 秒）。 */
    public static volatile int YOUMING_SHADOW_DURATION_TICKS = 160;
    /** 受击消耗一层幽影后的减伤比例。 */
    public static volatile double YOUMING_SHADOW_DAMAGE_REDUCTION = 0.15D;
    /** 判定为有效奔跑所需的最小水平位移（格/tick）。 */
    public static volatile double YOUMING_SHADOW_MIN_HORIZONTAL_MOVE = 0.08D;
    /** 踏空滞空持续时间（2 秒）。 */
    public static volatile int YOUMING_BOOTS_HOVER_TICKS = 40;
    /** 踏空冷却时间（12 秒）。 */
    public static volatile int YOUMING_BOOTS_HOVER_COOLDOWN_TICKS = 240;
    /** 踏空被动缓降效果持续时间（3 秒）。 */
    public static volatile int YOUMING_BOOTS_SLOW_FALL_TICKS = 60;
    /** 生死轮转冲击波半径（格）。 */
    public static volatile double YOUMING_LIFE_DEATH_RADIUS = 5.0D;
    /** 生死轮转对普通敌对生物的魔法伤害。 */
    public static volatile double YOUMING_LIFE_DEATH_HOSTILE_DAMAGE = 8.0D;
    /** 生死轮转对玩家与 Boss 的魔法伤害。 */
    public static volatile double YOUMING_LIFE_DEATH_SPECIAL_DAMAGE = 4.0D;
    /** 生死轮转触发后减伤持续时间（3 秒）。 */
    public static volatile int YOUMING_LIFE_DEATH_REDUCTION_TICKS = 60;
    /** 生死轮转触发后的减伤比例。 */
    public static volatile double YOUMING_LIFE_DEATH_DAMAGE_REDUCTION = 0.5D;
    /** 生死轮转冷却时间（180 秒）。 */
    public static volatile int YOUMING_LIFE_DEATH_COOLDOWN_TICKS = 3600;
    /** 幽冥降临消耗的幽冥值。 */
    public static volatile double YOUMING_DESCENT_COST = 50.0D;
    /** 幽冥降临光环半径（格）。 */
    public static volatile double YOUMING_DESCENT_RADIUS = 8.0D;
    /** 幽冥降临持续时间（8 秒）。 */
    public static volatile int YOUMING_DESCENT_DURATION_TICKS = 160;
    /** 幽冥降临冷却时间（60 秒）。 */
    public static volatile int YOUMING_DESCENT_COOLDOWN_TICKS = 1200;
    /** 幽冥降临对范围内普通敌对的移速降低比例。 */
    public static volatile double YOUMING_DESCENT_ENEMY_SLOW = 0.30D;
    /** 幽冥降临期间玩家造成伤害提升比例。 */
    public static volatile double YOUMING_DESCENT_DAMAGE_BONUS = 0.15D;
    /** 幽冥降临期间玩家受到伤害降低比例。 */
    public static volatile double YOUMING_DESCENT_DAMAGE_REDUCTION = 0.15D;
    /** 幽冥降临期间玩家每次攻击附加的幽冥（魔法）伤害。 */
    public static volatile double YOUMING_DESCENT_EXTRA_DAMAGE = 2.0D;
    /** 幽冥巨剑印记最大层数。 */
    public static volatile int YOUMING_GREATSWORD_MARK_MAX_STACKS = 4;
    /** 幽冥巨剑印记持续时间（6 秒）。 */
    public static volatile int YOUMING_GREATSWORD_MARK_DURATION_TICKS = 120;
    /** 幽冥巨剑满层印记触发的幽冥斩击伤害。 */
    public static volatile double YOUMING_GREATSWORD_SLASH_DAMAGE = 10.0D;
    /** 幽冥巨剑主动技能冷却（10 秒）。 */
    public static volatile int YOUMING_GREATSWORD_SKILL_COOLDOWN_TICKS = 200;
    /** 幽冥巨剑主动技能重斩伤害。 */
    public static volatile double YOUMING_GREATSWORD_SKILL_DAMAGE = 16.0D;
    /** 幽冥巨剑主动技能选取范围（格）。 */
    public static volatile double YOUMING_GREATSWORD_SKILL_RANGE = 3.5D;
    /** 幽冥长镰横扫范围半径（格）。 */
    public static volatile double YOUMING_SCYTHE_CLEAVE_RADIUS = 2.5D;
    /** 幽冥长镰横扫伤害占主目标实际伤害的比例。 */
    public static volatile double YOUMING_SCYTHE_CLEAVE_RATIO = 0.4D;
    /** 幽冥长镰单次横扫最多波及的目标数。 */
    public static volatile int YOUMING_SCYTHE_CLEAVE_MAX_TARGETS = 4;
    /** 幽冥长镰对普通敌对生物的实际伤害吸血比例。 */
    public static volatile double YOUMING_SCYTHE_LIFESTEAL_HOSTILE = 0.20D;
    /** 幽冥长镰对玩家与 Boss 的实际伤害吸血比例。 */
    public static volatile double YOUMING_SCYTHE_LIFESTEAL_SPECIAL = 0.05D;
    /** 幽冥长镰单次攻击（同 tick）吸血上限。 */
    public static volatile double YOUMING_SCYTHE_LIFESTEAL_CAP_PER_SWING = 4.0D;
    /** 幽冥长镰主动技能「幽冥收割」冷却（15 秒）。 */
    public static volatile int YOUMING_SCYTHE_SKILL_COOLDOWN_TICKS = 300;
    /** 幽冥长镰主动技能范围伤害。 */
    public static volatile double YOUMING_SCYTHE_SKILL_DAMAGE = 12.0D;
    /** 幽冥长镰主动技能范围半径（格）。 */
    public static volatile double YOUMING_SCYTHE_SKILL_RADIUS = 5.0D;
    /** 幽冥战斧对护盾/伤害吸收目标的额外破盾伤害。 */
    public static volatile double YOUMING_AXE_SHIELD_BONUS_DAMAGE = 4.0D;
    /** 幽冥战斧破甲层数上限。 */
    public static volatile int YOUMING_AXE_SUNDER_MAX_STACKS = 5;
    /** 幽冥战斧破甲持续时间（8 秒）。 */
    public static volatile int YOUMING_AXE_SUNDER_DURATION_TICKS = 160;
    /** 幽冥战斧每层破甲使目标额外承受的实际伤害比例。 */
    public static volatile double YOUMING_AXE_SUNDER_DAMAGE_PER_STACK = 0.03D;
    /** 触发有限护甲穿透所需的目标护甲值。 */
    public static volatile double YOUMING_AXE_ARMOR_PEN_THRESHOLD = 10.0D;
    /** 幽冥战斧有限护甲穿透伤害占实际伤害的比例。 */
    public static volatile double YOUMING_AXE_ARMOR_PEN_RATIO = 0.15D;
    /** 幽冥战斧单次有限护甲穿透伤害上限。 */
    public static volatile double YOUMING_AXE_ARMOR_PEN_CAP = 3.0D;
    /** 幽冥战斧主动技能「破盾重击」冷却（12 秒）。 */
    public static volatile int YOUMING_AXE_SKILL_COOLDOWN_TICKS = 240;
    /** 幽冥战斧主动技能基础伤害。 */
    public static volatile double YOUMING_AXE_SKILL_DAMAGE = 14.0D;
    /** 幽冥战斧主动技能对护盾目标的额外伤害。 */
    public static volatile double YOUMING_AXE_SKILL_SHIELD_BONUS = 8.0D;
    /** 幽冥战斧主动技能选取范围（格）。 */
    public static volatile double YOUMING_AXE_SKILL_RANGE = 4.0D;
    /** 幽冥长弓标记最大层数。 */
    public static volatile int YOUMING_BOW_MARK_MAX_STACKS = 5;
    /** 幽冥长弓标记持续时间（10 秒）。 */
    public static volatile int YOUMING_BOW_MARK_DURATION_TICKS = 200;
    /** 幽冥长弓每层标记使后续攻击额外造成实际伤害的比例。 */
    public static volatile double YOUMING_BOW_MARK_DAMAGE_PER_STACK = 0.03D;
    /** 幽冥长弓标记单次额外伤害上限。 */
    public static volatile double YOUMING_BOW_MARK_EXTRA_CAP = 4.0D;
    /** 幽冥追猎箭锁定标记目标的最大距离（格）。 */
    public static volatile double YOUMING_BOW_TRACKING_RANGE = 32.0D;
    /** 幽冥追猎箭最长追踪时间（4 秒）。 */
    public static volatile int YOUMING_BOW_TRACKING_TICKS = 80;
    /** 幽冥追猎箭追踪飞行速度。 */
    public static volatile double YOUMING_BOW_TRACKING_SPEED = 2.4D;
    /** 幽冥追猎箭每 tick 转向比例（有限追踪）。 */
    public static volatile double YOUMING_BOW_TRACKING_TURN = 0.25D;
    /** 幽冥长弓主动技能「幽冥追猎箭」冷却（10 秒）。 */
    public static volatile int YOUMING_BOW_SKILL_COOLDOWN_TICKS = 200;

    // ------------------------------------------------------------------
    // 爆裂结晶套装（爆裂重锤 / 爆裂核心 / 共鸣「爆裂共振」）
    // ------------------------------------------------------------------

    /** 爆裂重锤被动「冲击扩散」基础半径（格）。 */
    public static volatile double EXPLOSION_SHOCKWAVE_RADIUS = 3.0D;
    /** 共鸣「爆裂共振」生效时的冲击扩散半径（格）。 */
    public static volatile double EXPLOSION_RESONANCE_SHOCKWAVE_RADIUS = 4.0D;
    /** 冲击扩散伤害占武器基础伤害（11 点）的比例（40%）。 */
    public static volatile double EXPLOSION_SHOCKWAVE_DAMAGE_RATIO = 0.40D;
    /** 共鸣「爆裂共振」对冲击扩散伤害的额外加成（+10%）。 */
    public static volatile double EXPLOSION_RESONANCE_SHOCKWAVE_DAMAGE_BONUS = 0.10D;
    /** 爆裂重锤主动「陨爆」冷却（15 秒）。 */
    public static volatile int EXPLOSION_METEOR_COOLDOWN_TICKS = 300;
    /** 爆裂重锤主动「陨爆」消耗的幽冥值。 */
    public static volatile double EXPLOSION_METEOR_ENERGY_COST = 20.0D;
    /** 爆裂重锤主动「陨爆」伤害倍率（武器基础伤害的 180%）。 */
    public static volatile double EXPLOSION_METEOR_DAMAGE_MULTIPLIER = 1.80D;
    /** 爆裂重锤主动「陨爆」最大瞄准距离（格）。 */
    public static volatile double EXPLOSION_METEOR_MAX_DISTANCE = 24.0D;
    /** 爆裂重锤主动「陨爆」爆炸半径（格）。 */
    public static volatile double EXPLOSION_METEOR_RADIUS = 3.5D;
    /** 爆裂重锤主动「陨爆」对非 Boss 目标的击退强度。 */
    public static volatile double EXPLOSION_METEOR_KNOCKBACK = 0.4D;
    /** 爆裂核心佩戴者造成的爆炸类型伤害加成（+10%）。 */
    public static volatile double EXPLOSION_CORE_DAMAGE_BONUS = 0.10D;
    /** 爆裂核心佩戴者受到的爆炸类型伤害减免（-25%）。 */
    public static volatile double EXPLOSION_CORE_DAMAGE_REDUCTION = 0.25D;
    /** 爆裂核心被动「爆裂反震」触发概率（10%）。 */
    public static volatile double EXPLOSION_CORE_RETALIATE_CHANCE = 0.10D;
    /** 共鸣「爆裂共振」生效时的爆裂反震概率（15%）。 */
    public static volatile double EXPLOSION_RESONANCE_RETALIATE_CHANCE = 0.15D;
    /** 爆裂核心被动「爆裂反震」冷却（8 秒）。 */
    public static volatile int EXPLOSION_CORE_RETALIATE_COOLDOWN_TICKS = 160;
    /** 爆裂核心被动「爆裂反震」冲击波半径（格）。 */
    public static volatile double EXPLOSION_CORE_RETALIATE_RADIUS = 3.5D;
    /** 爆裂核心被动「爆裂反震」伤害（爆裂类型，核心增伤前的基础值）。 */
    public static volatile double EXPLOSION_CORE_RETALIATE_DAMAGE = 4.0D;
    /** 爆裂核心被动「爆裂反震」对非 Boss 目标的轻微击退强度。 */
    public static volatile double EXPLOSION_CORE_RETALIATE_KNOCKBACK = 0.4D;
}
