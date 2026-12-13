package com.arcansymphony;

import com.arcansymphony.item.FluteItem;
import com.arcansymphony.item.GrimoireItem;
import com.arcansymphony.item.SongbookItem;
import com.arcansymphony.item.WandItem;
import com.arcansymphony.net.Net;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

@Mod(ArcanSymphony.ID)
public class ArcanSymphony {
    public static final String ID = "arcansymphony";

    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, ID);
    private static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, ID);

    public static final RegistryObject<Item> WAND = ITEMS.register("wand", () -> new WandItem(22, 1.0f));
    public static final RegistryObject<Item> WAND_ASH = ITEMS.register("wand_ash", () -> new WandItem(23, 1.3f));
    public static final RegistryObject<Item> WAND_EBONY = ITEMS.register("wand_ebony", () -> new WandItem(18, 1.3f));
    public static final RegistryObject<Item> WAND_BONE = ITEMS.register("wand_bone", () -> new WandItem(23, 1.7f));
    public static final RegistryObject<Item> WAND_TWIST = ITEMS.register("wand_twist", () -> new WandItem(23, 1.7f));
    public static final RegistryObject<Item> GRIMOIRE = ITEMS.register("grimoire", GrimoireItem::new);
    public static final RegistryObject<Item> IVORY_FLUTE = ITEMS.register("ivory_flute", FluteItem::new);
    public static final RegistryObject<Item> SONGBOOK = ITEMS.register("songbook", SongbookItem::new);

    public static final RegistryObject<CreativeModeTab> TAB = TABS.register("main", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.arcansymphony"))
            .icon(() -> new ItemStack(WAND.get()))
            .displayItems((params, out) -> {
                out.accept(WAND.get());
                out.accept(WAND_ASH.get());
                out.accept(WAND_EBONY.get());
                out.accept(WAND_BONE.get());
                out.accept(WAND_TWIST.get());
                out.accept(GRIMOIRE.get());
                out.accept(IVORY_FLUTE.get());
                out.accept(SONGBOOK.get());
            })
            .build());

    public ArcanSymphony() {
        IEventBus bus = FMLJavaModLoadingContext.get().getModEventBus();
        ITEMS.register(bus);
        TABS.register(bus);
        Net.register();
    }
}
