package com.kiyamet.sea;

/** 2.4: the sea - sharks, the rare walker shark, and whales. */
public enum SeaKind {
    //      id              title            hp   dmg  speed w     h     hostile zombie
    SHARK       ("shark",        "Shark",          40,  8,   1.3, 2.2f, 1.2f, true,  false),
    ZOMBIE_SHARK("zombie_shark", "Walker Shark",   65,  12,  1.2, 2.2f, 1.2f, true,  true),
    WHALE       ("whale",        "Whale",          220, 0,   0.8, 6.0f, 3.6f, false, false);

    public final String id, title;
    public final double hp, damage, speed;
    public final float width, height;
    public final boolean hostile, zombie;
    /** how big the model is drawn: the whale is huge */
    public float scale() { return this == WHALE ? 2.2f : 1.1f; }

    SeaKind(String id, String title, double hp, double damage, double speed, float w, float h, boolean hostile, boolean zombie) {
        this.id = id; this.title = title; this.hp = hp; this.damage = damage; this.speed = speed; this.width = w; this.height = h; this.hostile = hostile; this.zombie = zombie;
    }
}
