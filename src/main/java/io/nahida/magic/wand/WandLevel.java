package io.nahida.magic.wand;

public enum WandLevel {
    WOOD(1, "木法杖", 1),
    IRON(2, "铁法杖", 3),
    GOLD(3, "金法杖", 5),
    DIAMOND(4, "钻石法杖", 8),
    NETHERITE(5, "下界合金法杖", 12);

    public final int level;
    public final String display;
    public final int maxSpells;

    WandLevel(int level, String display, int maxSpells) {
        this.level = level;
        this.display = display;
        this.maxSpells = maxSpells;
    }

    public static WandLevel byName(String n) {
        for (WandLevel w : values()) {
            if (w.name().equalsIgnoreCase(n)) return w;
        }
        return WOOD;
    }
}
