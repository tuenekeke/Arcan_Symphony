package com.arcansymphony.item;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.List;

/** El clic derecho se intercepta en el cliente (ClientEvents) para entrar en el modo de apuntar. */
public class WandItem extends Item {
    public WandItem() { super(new Item.Properties().stacksTo(1)); }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("tooltip.arcansymphony.wand1"));
        lines.add(Component.translatable("tooltip.arcansymphony.wand2"));
        lines.add(Component.translatable("tooltip.arcansymphony.wand3"));
    }
}
