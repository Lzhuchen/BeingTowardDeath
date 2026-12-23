package com.zhuchen.beingtowarddeath;

import java.util.List;

import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.network.Filterable;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.component.WrittenBookContent;
import net.minecraft.world.level.Level;

/**
 * 引导书：右键打开一本简要介绍本模组物品与流程的书。
 *
 * <p>页面内容是可翻译组件（{@code book.beingtowarddeath.guide.pageN}），随客户端语言显示
 * 中文或英文；书的正文作为 {@code minecraft:written_book_content} 数据组件注册在物品上，
 * 打开时直接复用原版书本界面，不引入额外的界面代码。
 */
public final class GuideBookItem extends Item {
    /** 页面文本键，按顺序展示。 */
    private static final List<String> PAGE_KEYS = List.of(
            "book.beingtowarddeath.guide.page1",
            "book.beingtowarddeath.guide.page2",
            "book.beingtowarddeath.guide.page3",
            "book.beingtowarddeath.guide.page4",
            "book.beingtowarddeath.guide.page5",
            "book.beingtowarddeath.guide.page6",
            "book.beingtowarddeath.guide.page7",
            "book.beingtowarddeath.guide.page8",
            "book.beingtowarddeath.guide.page9",
            "book.beingtowarddeath.guide.page10");

    public GuideBookItem(Properties properties) {
        super(properties.component(DataComponents.WRITTEN_BOOK_CONTENT, content()));
    }

    private static WrittenBookContent content() {
        List<Filterable<Component>> pages = PAGE_KEYS.stream()
                .map(key -> Filterable.<Component>passThrough(Component.translatable(key)))
                .toList();
        return new WrittenBookContent(
                Filterable.passThrough("向死而生 · Being Toward Death"),
                "zhuchen", 0, pages, true);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        player.openItemGui(player.getItemInHand(hand), hand);
        player.awardStat(net.minecraft.stats.Stats.ITEM_USED.get(this));
        return InteractionResult.SUCCESS;
    }
}
