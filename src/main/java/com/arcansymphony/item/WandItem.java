package com.arcansymphony.item;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.List;

public class WandItem extends Item {
    /** Largo del modelo en píxeles (se usa para colocarla en la mano al dibujar). */
    public final float lengthPx;
    /** Multiplica la fuerza de los hechizos: 1.0 básica, 1.3 intermedia, 1.7 la más potente. */
    public final float power;

    public WandItem(float lengthPx, float power) {
        super(new Item.Properties().stacksTo(1));
        this.lengthPx = lengthPx;
        this.power = power;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("tooltip.arcansymphony.wand1"));
        lines.add(Component.translatable("tooltip.arcansymphony.wand2"));
        lines.add(Component.translatable("tooltip.arcansymphony.power", String.valueOf(power)));
    }
}
