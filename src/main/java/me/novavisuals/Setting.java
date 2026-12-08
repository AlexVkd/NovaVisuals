package me.novavisuals;

/** Настройка функции. Значение хранится числом: так проще сохранять. */
public final class Setting {
    public enum Kind { BOOL, SLIDER, CHOICE }

    public final String id;
    public final Kind kind;
    private final String ru, en;
    public final float min, max, step;
    private final String[][] options;
    public float value;
    /** положение переключателя для анимации */
    float anim;

    private Setting(String id, Kind kind, String ru, String en, float def, float min, float max, float step,
                    String[][] options) {
        this.id = id;
        this.kind = kind;
        this.ru = ru;
        this.en = en;
        this.value = def;
        this.min = min;
        this.max = max;
        this.step = step;
        this.options = options;
        this.anim = def;
    }

    public static Setting bool(String id, String ru, String en, boolean def) {
        return new Setting(id, Kind.BOOL, ru, en, def ? 1 : 0, 0, 1, 1, null);
    }

    public static Setting slider(String id, String ru, String en, float def, float min, float max, float step) {
        return new Setting(id, Kind.SLIDER, ru, en, def, min, max, step, null);
    }

    /** варианты в виде "Русский|English" */
    public static Setting choice(String id, String ru, String en, int def, String... options) {
        String[][] split = new String[options.length][];
        for (int i = 0; i < options.length; i++) {
            String[] p = options[i].split("\\|", 2);
            split[i] = new String[]{p[0], p.length > 1 ? p[1] : p[0]};
        }
        return new Setting(id, Kind.CHOICE, ru, en, def, 0, options.length - 1, 1, split);
    }

    public String name() { return Lang.t(ru, en); }
    public boolean on() { return value > 0.5f; }
    public int index() { return Math.max(0, Math.min((int) max, Math.round(value))); }

    public void set(float v) {
        if (Float.isNaN(v)) return;
        float snapped = min + Math.round((v - min) / step) * step;
        value = Math.max(min, Math.min(max, snapped));
    }

    public void cycle(int direction) {
        int n = (int) max + 1;
        value = Math.floorMod(index() + direction, n);
    }

    public String display() {
        if (kind == Kind.CHOICE) return Lang.t(options[index()][0], options[index()][1]);
        if (kind == Kind.BOOL) return on() ? Lang.t("Да", "On") : Lang.t("Нет", "Off");
        return step >= 1 ? String.valueOf(Math.round(value)) : String.format(java.util.Locale.ROOT, "%.1f", value);
    }
}
