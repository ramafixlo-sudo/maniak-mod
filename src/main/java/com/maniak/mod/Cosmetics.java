package com.maniak.mod;

import java.util.ArrayList;
import java.util.List;

/** Every accessory and clothing piece. The index in ALL is the saved id, so only append. */
public class Cosmetics {
    public static final int HEAD = 0, FACE = 1, BACK = 2, TORSO = 3, LARM = 4, RARM = 5, LLEG = 6, RLEG = 7;
    public static final int SLOTS = 8;
    public static final String[] SLOT_NAMES = {"head", "face", "back", "torso", "larm", "rarm", "lleg", "rleg"};
    public static final String[] STYLES = {"hazmat", "camo", "suit", "neon"};

    public static class Item {
        public final String key, texture;
        public final int slot;
        public final boolean clothing;

        private Item(String key, String texture, int slot, boolean clothing) {
            this.key = key;
            this.texture = texture;
            this.slot = slot;
            this.clothing = clothing;
        }
    }

    public static final List<Item> ALL = new ArrayList<Item>();

    static {
        // ids 0-3 match the creative items horns, mask, backpack, headlamp
        accessory("horns", HEAD);
        accessory("mask", FACE);
        accessory("backpack", BACK);
        accessory("headlamp", HEAD);
        accessory("cap", HEAD);
        accessory("crown", HEAD);
        accessory("glasses", FACE);
        accessory("wings", BACK);
        for (String style : STYLES) {
            for (int slot = TORSO; slot <= RLEG; slot++) {
                ALL.add(new Item(style + "_" + SLOT_NAMES[slot], "clothes_" + style, slot, true));
            }
        }
    }

    private static void accessory(String key, int slot) {
        ALL.add(new Item(key, key, slot, false));
    }
}
