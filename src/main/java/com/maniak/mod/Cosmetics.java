package com.maniak.mod;

import java.util.ArrayList;
import java.util.List;

/** Every accessory and clothing piece. The index in ALL is the saved id, so only append. */
public class Cosmetics {
    public static final int HEAD = 0, FACE = 1, BACK = 2, TORSO = 3, LARM = 4, RARM = 5, LLEG = 6, RLEG = 7;
    public static final int SLOTS = 8;
    public static final String[] SLOT_NAMES = {"head", "face", "back", "torso", "larm", "rarm", "lleg", "rleg"};
    public static final String[] STYLES = {"hazmat", "camo", "suit", "neon",
            "police", "medic", "firefighter", "prison", "ninja", "astronaut", "knight", "hoodie", "pirate", "sport"};
    private static final int OLD_STYLES = 4;
    private static final String[] NEW_HEADS = {"tophat", "halo", "catears", "bunnyears", "helmet",
            "headphones", "santa", "witch", "antlers", "chef"};

    /** Ownership is a bit per id, spread over two longs. */
    public static boolean has(long[] owned, int id) {
        return (owned[id >> 6] & (1L << (id & 63))) != 0;
    }

    public static void give(long[] owned, int id) {
        owned[id >> 6] |= 1L << (id & 63);
    }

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
        // saved ids depend on this order: old styles, then the new hats, then the new styles
        for (int i = 0; i < OLD_STYLES; i++) style(STYLES[i]);
        for (String head : NEW_HEADS) accessory(head, HEAD);
        for (int i = OLD_STYLES; i < STYLES.length; i++) style(STYLES[i]);
    }

    /** New styles have their own texture area for torso, arms and legs. */
    public static boolean detailed(Item item) {
        for (int i = 0; i < OLD_STYLES; i++) if (item.key.startsWith(STYLES[i])) return false;
        return item.clothing;
    }

    private static void style(String style) {
        for (int slot = TORSO; slot <= RLEG; slot++) {
            ALL.add(new Item(style + "_" + SLOT_NAMES[slot], "clothes_" + style, slot, true));
        }
    }

    private static void accessory(String key, int slot) {
        ALL.add(new Item(key, key, slot, false));
    }
}
