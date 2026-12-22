package com.zhuchen.beingtowarddeath;

import net.minecraft.world.item.Item;

/**
 * 染血之镰：近战武器。攻击施加血痕、击杀回复生命并累积「杀戮」层数，
 * 与染血之花联动进入强化状态；佩戴染血之花时自动消耗鲜血值回复耐久。
 * 具体逻辑见 {@link FlowerWeapons}。
 */
public class BloodScytheItem extends Item {
    public BloodScytheItem(Item.Properties properties) {
        super(properties);
    }
}
