package com.kristally.entity;

import org.joml.Vector3f;

import java.util.List;

/**
 * Все виды кристальных друзей.
 */
public enum CrystalKind {
    LUCHIK("luchik", "Лучик", Role.LIGHT, false, 0xFFD23C, 0xFFF6B4),
    LAZUR("lazur", "Лазур", Role.GUARD, false, 0x3C8CFF, 0xB4DCFF),
    ROZA("roza", "Роза", Role.HEAL, false, 0xFF6EBE, 0xFFD2EB),
    BAGREC("bagrec", "Багрец", Role.EVIL, false, 0xC81E28, 0x3C0005),
    BIG_LUCHIK("big_luchik", "Большой Лучик", Role.LIGHT, true, 0xFFD23C, 0xB48C00),
    BIG_LAZUR("big_lazur", "Большой Лазур", Role.GUARD, true, 0x3C8CFF, 0x0A2864),
    BIG_ROZA("big_roza", "Большая Роза", Role.HEAL, true, 0xFF6EBE, 0x8C1E5A),
    BIG_BAGREC("big_bagrec", "Большой Багрец", Role.EVIL, true, 0xC81E28, 0x000000);

    /** Роль определяет характер и способности. */
    public enum Role {
        LIGHT(List.of("СВЕТ", "ЛЕЧЕНИЕ", "СКОРОСТЬ")),
        GUARD(List.of("ЗАЩИТА", "СКОРОСТЬ")),
        HEAL(List.of("ЛЕЧЕНИЕ", "ЕДА")),
        EVIL(List.of("ПАКОСТЬ", "АТАКА"));

        public final List<String> actions;

        Role(List<String> actions) {
            this.actions = actions;
        }
    }

    public final String id;
    public final String displayName;
    public final Role role;
    public final boolean big;
    public final int color;
    public final int secondaryColor;

    CrystalKind(String id, String displayName, Role role, boolean big, int color, int secondaryColor) {
        this.id = id;
        this.displayName = displayName;
        this.role = role;
        this.big = big;
        this.color = color;
        this.secondaryColor = secondaryColor;
    }

    /** Имя текстуры: у большой версии та же, что у маленькой. */
    public String baseId() {
        return big ? id.substring(4) : id;
    }

    public boolean isEvil() {
        return role == Role.EVIL;
    }

    public float scale() {
        return big ? 2.5f : 1.0f;
    }

    public float width() {
        return big ? 1.6f : 0.7f;
    }

    public float height() {
        return big ? 2.2f : 0.9f;
    }

    public double maxHealth() {
        double base = (role == Role.GUARD || role == Role.EVIL) ? 24 : 20;
        return big ? base * 3 : base;
    }

    public float damage() {
        float base = switch (role) {
            case GUARD -> 4f;
            case EVIL -> 3f;
            default -> 2f;
        };
        return big ? base * 2 : base;
    }

    public Vector3f colorVec() {
        return new Vector3f(((color >> 16) & 0xFF) / 255f, ((color >> 8) & 0xFF) / 255f, (color & 0xFF) / 255f);
    }
}
