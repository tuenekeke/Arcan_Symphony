package com.arcansymphony.client;

import net.minecraft.client.Minecraft;

public final class ClientHooks {
    public static void openGrimoire() { Minecraft.getInstance().setScreen(new GrimoireScreen()); }
    public static void openSongbook() { Minecraft.getInstance().setScreen(new SongbookScreen()); }
    public static void openFlute(int song, long seed) { Minecraft.getInstance().setScreen(new SymphonyScreen(song, seed)); }
}
