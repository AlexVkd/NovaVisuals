package me.novavisuals;

import me.novavisuals.Module.Type;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

public final class Modules {
    public static final int HUD = 0, VISUALS = 1, FIGHT = 2, TEAM = 3, CLIENT = 4;
    public static final List<Module> ALL = new ArrayList<>();

    public static String category(int i) {
        return switch (i) {
            case HUD -> "HUD";
            case VISUALS -> Lang.t("Визуалы", "Visuals");
            case FIGHT -> Lang.t("Бой", "Combat");
            case TEAM -> Lang.t("Команда", "Team");
            default -> Lang.t("Клиент", "Client");
        };
    }

    private static Module add(int cat, String id, Type type, boolean on, int key,
                              String ru, String en, String dru, String den) {
        Module m = new Module(cat, id, type, on, key, ru, en, dru, den);
        ALL.add(m);
        return m;
    }

    private static Module toggle(int cat, String id, boolean on, String ru, String en, String dru, String den) {
        return add(cat, id, Type.TOGGLE, on, Keys.NONE, ru, en, dru, den);
    }

    private static Setting color() {
        return Setting.choice("color", "Цвет", "Color", 0, "Тема|Theme", "Фиолетовый|Purple", "Голубой|Cyan",
                "Розовый|Pink", "Зелёный|Green", "Оранжевый|Orange", "Белый|White", "Красный|Red");
    }

    private static Setting volume() {
        return Setting.slider("volume", "Громкость", "Volume", 0.8f, 0.1f, 1.0f, 0.1f);
    }

    private static Setting pitch() {
        return Setting.slider("pitch", "Тон", "Pitch", 1.2f, 0.5f, 2.0f, 0.1f);
    }

    // ---- HUD ----
    public static final Module WATERMARK = toggle(HUD, "watermark", true, "Водяной знак", "Watermark",
            "Название клиента в углу", "Client name in the corner")
            .with(color(), Setting.bool("time", "Показывать время", "Show clock", true));
    public static final Module MODULE_LIST = toggle(HUD, "modulelist", true, "Список функций", "Module list",
            "Включённые функции справа", "Enabled modules on the right").with(color());
    public static final Module INFO = toggle(HUD, "info", true, "Информация", "Info",
            "Координаты, FPS, пинг", "Coordinates, FPS, ping")
            .with(Setting.bool("fps", "FPS", "FPS", true), Setting.bool("ping", "Пинг", "Ping", true),
                    Setting.bool("speed", "Скорость", "Speed", true), Setting.bool("facing", "Направление", "Facing", true));
    public static final Module KEYSTROKES = toggle(HUD, "keystrokes", false, "Клавиши", "Keystrokes",
            "WASD и кнопки мыши с CPS", "WASD and mouse buttons with CPS")
            .with(color(), Setting.bool("cps", "Показывать CPS", "Show CPS", true));
    public static final Module ARMOR = toggle(HUD, "armor", true, "Броня", "Armor",
            "Надетая броня у хотбара", "Worn armor near the hotbar");
    public static final Module POTIONS = toggle(HUD, "potions", true, "Эффекты зелий", "Potion effects",
            "Активные эффекты и таймеры", "Active effects with timers").with(color());
    public static final Module TARGET_HUD = toggle(HUD, "targethud", true, "Инфо о цели", "Target HUD",
            "Здоровье того, кого бьёшь", "Health of whoever you hit")
            .with(color(), Setting.slider("x", "Сдвиг по X", "Offset X", 20, -200, 200, 5),
                    Setting.slider("y", "Сдвиг по Y", "Offset Y", 20, -100, 100, 5));
    public static final Module NOTIFY = toggle(HUD, "notify", true, "Уведомления", "Notifications",
            "Всплывающие сообщения", "Slide-in popups")
            .with(Setting.slider("time", "Время (сек)", "Duration (s)", 2, 1, 5, 0.5f));

    // ---- Визуалы ----
    public static final Module TARGET_MARK = toggle(VISUALS, "targetring", true, "Маркер цели", "Target marker",
            "Анимированный маркер на цели", "Animated marker on your target")
            .with(color(), Setting.choice("style", "Стиль", "Style", 0, "Кольцо|Ring", "Уголки|Corners", "Спирали|Spirals"),
                    Setting.slider("speed", "Скорость", "Speed", 1, 0.2f, 3, 0.2f),
                    Setting.slider("size", "Размер", "Size", 1, 0.5f, 2, 0.1f));
    public static final Module JUMP_CIRCLE = toggle(VISUALS, "jumpcircle", true, "Круги от прыжка", "Jump circles",
            "Расходящиеся круги", "Expanding circles")
            .with(color(), Setting.slider("size", "Размер", "Size", 1.4f, 0.5f, 3, 0.1f),
                    Setting.slider("time", "Время (сек)", "Duration (s)", 1, 0.4f, 3, 0.2f));
    public static final Module TRAILS = toggle(VISUALS, "trails", false, "Следы", "Trails",
            "Плавная линия за тобой", "Smooth line behind you")
            .with(color(), Setting.slider("length", "Длина (сек)", "Length (s)", 1, 0.2f, 3, 0.2f),
                    Setting.slider("width", "Толщина", "Width", 2, 1, 5, 0.5f));
    public static final Module CHINA_HAT = toggle(VISUALS, "chinahat", false, "Шляпа", "China hat",
            "Видна в виде от 3-го лица", "Visible in third person")
            .with(color(), Setting.slider("size", "Размер", "Size", 0.6f, 0.3f, 1.2f, 0.1f));
    public static final Module CROSSHAIR = toggle(VISUALS, "crosshair", false, "Свой прицел", "Crosshair",
            "Прицел поверх обычного", "Drawn over the vanilla one")
            .with(color(), Setting.choice("style", "Форма", "Shape", 0, "Крест|Cross", "Точка|Dot", "Круг|Circle"),
                    Setting.slider("size", "Размер", "Size", 5, 2, 12, 1),
                    Setting.slider("gap", "Зазор", "Gap", 3, 0, 8, 1),
                    Setting.bool("spin", "Вращение", "Spin", false));
    public static final Module ZOOM = add(VISUALS, "zoom", Type.HOLD, true, GLFW.GLFW_KEY_C, "Зум", "Zoom",
            "Приближение, пока держишь", "Hold the key to zoom")
            .with(Setting.slider("power", "Кратность", "Power", 4, 2, 10, 0.5f),
                    Setting.bool("smooth", "Плавно", "Smooth", true));

    // ---- Бой ----
    public static final Module KILL_EFFECT = toggle(FIGHT, "killeffect", true, "КиллЭффект", "Kill effect",
            "Эффект на месте убитого", "Effect where the target died")
            .with(Setting.choice("style", "Эффект", "Effect", 0, "Тотем|Totem", "Огонь|Flame", "Молния|Lightning",
                            "Сердца|Hearts", "Волна|Shockwave"),
                    color(), Setting.slider("amount", "Количество", "Amount", 1, 0.2f, 2, 0.2f));
    public static final Module KILL_SOUND = toggle(FIGHT, "killsound", true, "КиллСаунд", "Kill sound",
            "Звук убийства", "Plays on a kill")
            .with(Setting.choice("sound", "Звук", "Sound", 0, "Гром|Thunder", "Опыт|XP orb", "Колокол|Bell",
                    "Уровень|Level up"), volume(), pitch());
    public static final Module CRIT_SOUND = toggle(FIGHT, "critsound", true, "КритСаунд", "Crit sound",
            "Звук критического удара", "Plays on a critical hit")
            .with(Setting.choice("sound", "Звук", "Sound", 0, "Аметист|Amethyst", "Дзынь|Chime", "Наковальня|Anvil"),
                    volume(), pitch());
    public static final Module HIT_SOUND = toggle(FIGHT, "hitsound", false, "ХитСаунд", "Hit sound",
            "Звук обычного удара", "Plays on a normal hit")
            .with(Setting.choice("sound", "Звук", "Sound", 0, "Стрела|Arrow", "Щелчок|Click"), volume(), pitch());
    public static final Module HIT_PARTICLES = toggle(FIGHT, "hitparticles", true, "Частицы удара", "Hit particles",
            "Частицы при попадании", "Particles when you hit")
            .with(Setting.choice("style", "Вид", "Type", 0, "Цветные|Colored", "Звёзды|Stars", "Искры|Sparks"),
                    color(), Setting.slider("amount", "Количество", "Amount", 12, 4, 40, 2));
    public static final Module HITMARKER = toggle(FIGHT, "hitmarker", true, "Хитмаркер", "Hitmarker",
            "Крестик при попадании", "Cross flash on hit")
            .with(color(), Setting.slider("size", "Размер", "Size", 6, 3, 14, 1));
    public static final Module COMBO = toggle(FIGHT, "combo", true, "Счётчик комбо", "Combo counter",
            "Удары подряд без урона по тебе", "Hits in a row without taking damage").with(color());
    public static final Module AUTO_SPRINT = toggle(FIGHT, "autosprint", false, "Авто-спринт", "Toggle sprint",
            "Спринт без удержания клавиши", "Sprint without holding the key");

    // ---- Команда ----
    public static final Module MARKERS = toggle(TEAM, "markers", true, "Метки", "Markers",
            "Свои метки и метки друзей", "Yours and your friends' pings")
            .with(color(), Setting.slider("time", "Время жизни (сек)", "Lifetime (s)", 60, 10, 300, 10),
                    Setting.bool("sound", "Звук метки", "Ping sound", true),
                    Setting.slider("scale", "Размер", "Size", 1, 0.7f, 2, 0.1f));
    public static final Module DEATH_MARK = toggle(TEAM, "deathmark", true, "Метка смерти", "Death marker",
            "Где ты умер (видишь только ты)", "Where you died (only you see it)");
    public static final Module PING = add(TEAM, "ping", Type.ACTION, true, GLFW.GLFW_KEY_V,
            "Поставить метку", "Place ping", "Нажми клавишу, глядя на блок", "Press while looking at a block");
    public static final Module DANGER = add(TEAM, "danger", Type.ACTION, true, GLFW.GLFW_KEY_B,
            "Метка опасности", "Danger ping", "Красная метка для команды", "Red ping for your team");
    public static final Module ADD_FRIEND = add(TEAM, "addfriend", Type.ACTION, true, GLFW.GLFW_KEY_N,
            "Друг по прицелу", "Add looked-at", "Заявка игроку под прицелом", "Friend request to who you aim at");

    // ---- Клиент ----
    public static final Module GUI = add(CLIENT, "gui", Type.ACTION, true, GLFW.GLFW_KEY_RIGHT_SHIFT,
            "Меню", "Menu", "Клавиша открытия и вид меню", "Menu key and appearance")
            .with(Setting.slider("speed", "Скорость анимаций", "Animation speed", 1, 0.5f, 2, 0.1f),
                    Setting.slider("dim", "Затемнение фона", "Background dim", 0.6f, 0, 0.9f, 0.1f),
                    Setting.bool("stars", "Частицы на фоне", "Background particles", true));
    public static final Module THEME = add(CLIENT, "theme", Type.CONFIG, true, Keys.NONE,
            "Тема и язык", "Theme & language", "Цвет и язык клиента", "Client color and language")
            .with(Setting.choice("accent", "Цвет темы", "Accent color", 0, "Фиолетовый|Purple", "Голубой|Cyan",
                            "Розовый|Pink", "Зелёный|Green", "Оранжевый|Orange", "Белый|White", "Красный|Red",
                            "Радуга|Rainbow"),
                    Setting.choice("language", "Язык / Language", "Language / Язык", 0, "Русский|Русский",
                            "English|English"));
}
