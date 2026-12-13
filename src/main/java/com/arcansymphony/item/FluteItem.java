package com.arcansymphony.item;

import com.arcansymphony.symphony.SymphonyServer;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.List;

/** Flauta de marfil: el primer instrumento de la magia sinfónica. Clic derecho para tocar. */
public class FluteItem extends Item {
    public FluteItem() { super(new Item.Properties().stacksTo(1)); }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player instanceof ServerPlayer sp) {
            if (sp.getCooldowns().isOnCooldown(this)) {
                sp.displayClientMessage(Component.translatable("msg.arcansymphony.flute_rest"), true);
                return InteractionResultHolder.fail(stack);
            }
            SymphonyServer.start(sp);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("tooltip.arcansymphony.flute1"));
        lines.add(Component.translatable("tooltip.arcansymphony.flute2"));
        lines.add(Component.translatable("tooltip.arcansymphony.flute3"));
        lines.add(Component.translatable("tooltip.arcansymphony.flute4"));
    }
}
