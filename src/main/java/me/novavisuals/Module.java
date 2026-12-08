package me.novavisuals;

import java.util.ArrayList;
import java.util.List;

/** Один пункт меню: переключатель, действие по клавише, удержание или страница настроек. */
public final class Module {
    public enum Type { TOGGLE, ACTION, HOLD, CONFIG }

    public final String id;
    public final int category;
    public final Type type;
    private final String ru, en, descRu, descEn;
    public final List<Setting> settings = new ArrayList<>();

    public boolean enabled;
    public int key = Keys.NONE;
    boolean wasDown;
    /** анимации меню */
    float toggleAnim, hoverAnim;

    Module(int category, String id, Type type, boolean enabled, int key,
           String ru, String en, String descRu, String descEn) {
        this.category = category;
        this.id = id;
        this.type = type;
        this.enabled = enabled;
        this.key = key;
        this.ru = ru;
        this.en = en;
        this.descRu = descRu;
        this.descEn = descEn;
        this.toggleAnim = enabled ? 1 : 0;
    }

    Module with(Setting... list) {
        settings.addAll(List.of(list));
        return this;
    }

    public String name() { return Lang.t(ru, en); }
    public String desc() { return Lang.t(descRu, descEn); }

    private Setting setting(String settingId) {
        for (Setting s : settings) if (s.id.equals(settingId)) return s;
        throw new IllegalArgumentException(id + "." + settingId);
    }

    public float num(String settingId) { return setting(settingId).value; }
    public int pick(String settingId) { return setting(settingId).index(); }
    public boolean flag(String settingId) { return setting(settingId).on(); }

    /** Цвет функции: настройка "color", где 0 — цвет темы. */
    public int rgb() {
        int i = pick("color");
        return i == 0 ? Config.rgb() : Config.PALETTE[i - 1];
    }
}
