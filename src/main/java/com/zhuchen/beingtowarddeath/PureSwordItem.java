package com.zhuchen.beingtowarddeath;

import net.minecraft.world.item.Item;

/**
 * 纯洁之剑：近战武器。对亡灵额外造成伤害、施加圣洁并在击杀时回复生命，
 * 与纯洁之花联动释放净化冲击；佩戴纯洁之花时自动消耗净化值修复耐久。
 * 具体逻辑见 {@link FlowerWeapons}。
 */
public class PureSwordItem extends Item {
    public PureSwordItem(Item.Properties properties) {
        super(properties);
    }
}
