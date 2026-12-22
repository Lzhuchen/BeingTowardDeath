package com.zhuchen.beingtowarddeath;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.FloatArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.context.ParsedCommandNode;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.DynamicCommandExceptionType;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.ResourceArgument;
import net.minecraft.commands.arguments.coordinates.Vec3Argument;
import net.minecraft.commands.synchronization.SuggestionProviders;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

/**
 * 精英怪物生成指令。
 *
 * <pre>
 * /beingtowarddeath elite &lt;entity&gt;
 * /beingtowarddeath elite &lt;entity&gt; [reduction &lt;value&gt;] [at &lt;pos&gt;] [immunity &lt;list&gt;]
 * /beingtowarddeath elite &lt;entity&gt; [at &lt;pos&gt;] [reduction &lt;value&gt;] [immunity &lt;list&gt;]
 * </pre>
 *
 * <p>{@code <list>} 支持逗号或空格分隔的多种类型，例如 {@code immunity orange,black}。
 * 由于免疫列表必须位于末尾，减伤需写在它前面：{@code reduction 0.15 immunity black}。
 * 类型既可使用护盾枚举名（如 {@code orange}、{@code dark_blue}），也可使用代表性
 * 伤害类型 ID（如 {@code explosion}、{@code drown}）。省略 {@code immunity} 时随机抽取免疫类型。
 */
public final class EliteCommand {
    private static final SimpleCommandExceptionType ERROR_FAILED = new SimpleCommandExceptionType(
            Component.translatable("commands.summon.failed"));
    private static final SimpleCommandExceptionType ERROR_FAILED_PEACEFUL = new SimpleCommandExceptionType(
            Component.translatable("commands.summon.failed.peaceful"));
    private static final SimpleCommandExceptionType ERROR_DUPLICATE_UUID = new SimpleCommandExceptionType(
            Component.translatable("commands.summon.failed.uuid"));
    private static final SimpleCommandExceptionType INVALID_POSITION = new SimpleCommandExceptionType(
            Component.translatable("commands.summon.invalidPosition"));
    private static final DynamicCommandExceptionType ERROR_NOT_MONSTER = new DynamicCommandExceptionType(
            value -> Component.translatable("commands.beingtowarddeath.elite.not_monster", value));
    private static final DynamicCommandExceptionType ERROR_NOT_ELIGIBLE = new DynamicCommandExceptionType(
            value -> Component.translatable("commands.beingtowarddeath.elite.not_eligible", value));
    private static final DynamicCommandExceptionType ERROR_UNKNOWN_IMMUNITY = new DynamicCommandExceptionType(
            value -> Component.translatable("commands.beingtowarddeath.elite.unknown_immunity", value));

    private EliteCommand() {
    }

    public static void register(RegisterCommandsEvent event) {
        CommandDispatcher<CommandSourceStack> dispatcher = event.getDispatcher();
        CommandBuildContext context = event.getBuildContext();
        dispatcher.register(Commands.literal("beingtowarddeath")
                .requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                .then(elite(context)));
    }

    private static LiteralArgumentBuilder<CommandSourceStack> elite(CommandBuildContext context) {
        var entity = Commands.argument("entity", ResourceArgument.resource(context, Registries.ENTITY_TYPE));
        entity.suggests(SuggestionProviders.cast(SuggestionProviders.SUMMONABLE_ENTITIES));
        entity.executes(EliteCommand::spawnFromContext);
        entity.then(reductionTop());
        entity.then(atTop());
        entity.then(immunityNode());
        return Commands.literal("elite").then(entity);
    }

    /** {@code reduction <value> [at <pos>] [immunity <list>]}。 */
    private static LiteralArgumentBuilder<CommandSourceStack> reductionTop() {
        var reduction = Commands.argument("reduction", FloatArgumentType.floatArg(0.0F, 1.0F));
        reduction.executes(EliteCommand::spawnFromContext);
        reduction.then(atUnderReduction());
        reduction.then(immunityNode());
        return Commands.literal("reduction").then(reduction);
    }

    /** {@code at <pos> [reduction <value>] [immunity <list>]}。 */
    private static LiteralArgumentBuilder<CommandSourceStack> atTop() {
        var pos = Commands.argument("pos", Vec3Argument.vec3());
        pos.executes(EliteCommand::spawnFromContext);
        pos.then(reductionUnderAt());
        pos.then(immunityNode());
        return Commands.literal("at").then(pos);
    }

    /** 已指定坐标后：{@code at <pos> [immunity <list>]}。 */
    private static LiteralArgumentBuilder<CommandSourceStack> atUnderReduction() {
        var pos = Commands.argument("pos", Vec3Argument.vec3());
        pos.executes(EliteCommand::spawnFromContext);
        pos.then(immunityNode());
        return Commands.literal("at").then(pos);
    }

    /** 已指定坐标后：{@code reduction <value> [immunity <list>]}。 */
    private static LiteralArgumentBuilder<CommandSourceStack> reductionUnderAt() {
        var reduction = Commands.argument("reduction", FloatArgumentType.floatArg(0.0F, 1.0F));
        reduction.executes(EliteCommand::spawnFromContext);
        reduction.then(immunityNode());
        return Commands.literal("reduction").then(reduction);
    }

    /** {@code immunity <list>}；必须位于子命令末尾，因此使用 greedyString。 */
    private static LiteralArgumentBuilder<CommandSourceStack> immunityNode() {
        return Commands.literal("immunity")
                .then(Commands.argument("immunity", StringArgumentType.greedyString())
                        .suggests(EliteCommand::suggestImmunities)
                        .executes(EliteCommand::spawnFromContext));
    }

    private static boolean has(CommandContext<CommandSourceStack> context, String name) {
        for (ParsedCommandNode<CommandSourceStack> node : context.getNodes()) {
            if (name.equals(node.getNode().getName())) {
                return true;
            }
        }
        return false;
    }

    private static int spawnFromContext(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        CommandSourceStack source = context.getSource();
        Vec3 pos = has(context, "pos")
                ? Vec3Argument.getVec3(context, "pos")
                : source.getPosition();
        Float reduction = has(context, "reduction")
                ? FloatArgumentType.getFloat(context, "reduction")
                : null;
        EliteMonster.Data forced = null;
        if (has(context, "immunity")) {
            List<ShieldType> immunities = parseImmunities(StringArgumentType.getString(context, "immunity"));
            forced = EliteMonster.data(immunities,
                    reduction != null ? reduction
                            : EliteMonster.randomReduction(source.getLevel().getRandom()));
        } else if (reduction != null) {
            EliteMonster.Data rolled = EliteMonster.randomData(source.getLevel().getRandom());
            forced = EliteMonster.data(rolled.immunities(), reduction);
        }
        return spawn(source, entity(context), pos, forced);
    }

    private static Holder.Reference<EntityType<?>> entity(CommandContext<CommandSourceStack> context)
            throws CommandSyntaxException {
        return ResourceArgument.getSummonableEntityType(context, "entity");
    }

    private static int spawn(CommandSourceStack source, Holder.Reference<EntityType<?>> type, Vec3 pos,
            EliteMonster.Data forced) throws CommandSyntaxException {
        BlockPos blockPos = BlockPos.containing(pos);
        if (!Level.isInSpawnableBounds(blockPos)) {
            throw INVALID_POSITION.create();
        }
        if (source.getLevel().getDifficulty() == Difficulty.PEACEFUL && !type.value().isAllowedInPeaceful()) {
            throw ERROR_FAILED_PEACEFUL.create();
        }
        CompoundTag entityTag = new CompoundTag();
        entityTag.putString("id", type.key().identifier().toString());
        ServerLevel level = source.getLevel();
        Entity entity = EntityType.loadEntityRecursive(entityTag, level, EntitySpawnReason.COMMAND, e -> {
            e.snapTo(pos.x, pos.y, pos.z, e.getYRot(), e.getXRot());
            return e;
        });
        if (entity == null) {
            throw ERROR_FAILED.create();
        }
        if (!(entity instanceof Monster mob)) {
            throw ERROR_NOT_MONSTER.create(type.key().identifier().toString());
        }
        if (mob instanceof YouMingBossEntity) {
            throw ERROR_NOT_ELIGIBLE.create(type.key().identifier().toString());
        }
        mob.finalizeSpawn(level, level.getCurrentDifficultyAt(mob.blockPosition()),
                EntitySpawnReason.COMMAND, null);
        EliteMonster.apply(mob, forced != null ? forced : EliteMonster.randomData(mob.getRandom()));
        if (!level.tryAddFreshEntityWithPassengers(entity)) {
            throw ERROR_DUPLICATE_UUID.create();
        }
        source.sendSuccess(() -> Component.translatable(
                "commands.beingtowarddeath.elite.success", entity.getDisplayName()), true);
        return 1;
    }

    private static List<ShieldType> parseImmunities(String raw) throws CommandSyntaxException {
        List<ShieldType> result = new ArrayList<>();
        for (String part : raw.split("[,\\s]+")) {
            String key = part.trim().toLowerCase(Locale.ROOT);
            if (key.isEmpty()) {
                continue;
            }
            ShieldType type = parseImmunity(key);
            if (type == null) {
                throw ERROR_UNKNOWN_IMMUNITY.create(part);
            }
            if (!result.contains(type)) {
                result.add(type);
            }
        }
        if (result.isEmpty()) {
            throw ERROR_UNKNOWN_IMMUNITY.create(raw);
        }
        return result;
    }

    private static ShieldType parseImmunity(String key) {
        for (ShieldType type : ShieldType.COLORED) {
            if (type.name().toLowerCase(Locale.ROOT).equals(key)
                    || type.primaryKey().identifier().getPath().equals(key)
                    || type.primaryKey().identifier().toString().equals(key)) {
                return type;
            }
        }
        return null;
    }

    private static CompletableFuture<Suggestions> suggestImmunities(
            CommandContext<CommandSourceStack> context, SuggestionsBuilder builder) {
        String remaining = builder.getRemainingLowerCase();
        int comma = remaining.lastIndexOf(',');
        int space = remaining.lastIndexOf(' ');
        int cut = Math.max(comma, space);
        String prefix = cut >= 0 ? remaining.substring(0, cut + 1) : "";
        String token = remaining.substring(cut + 1);
        Set<String> suggestions = new LinkedHashSet<>();
        for (ShieldType type : ShieldType.COLORED) {
            String enumName = type.name().toLowerCase(Locale.ROOT);
            String key = type.primaryKey().identifier().getPath();
            if (enumName.startsWith(token)) {
                suggestions.add(prefix + enumName);
            }
            if (key.startsWith(token)) {
                suggestions.add(prefix + key);
            }
        }
        for (String suggestion : suggestions) {
            builder.suggest(suggestion);
        }
        return builder.buildFuture();
    }
}
