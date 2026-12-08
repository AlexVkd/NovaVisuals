package me.novavisuals;

import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.KeyInput;
import net.minecraft.text.Text;
import org.joml.Matrix3x2fStack;
import org.lwjgl.glfw.GLFW;

import java.util.List;

public final class ClickGui extends Screen {
    private static final int W = 420, H = 250, SIDE = 96, TOP = 34;
    private static final int CARD_H = 34, GAP = 5, ROW = 24, PANEL_W = 190;
    private static final int BG = 0x100E17, SIDEBAR = 0x16131F, CARD = 0x1C1928, CARD_HOVER = 0x262236;
    private static final int GRAY = 0x8D889E, WHITE = 0xF2F0F8;

    private static int category;

    private float open, categoryY = -1, pageAnim, panelAnim, scroll, scrollTarget, panelScroll, panelScrollTarget;
    private boolean closing, panelOpen;
    private Module selected;
    private Module binding;
    private Setting dragging;
    private long lastFrame = System.nanoTime();

    public ClickGui() {
        super(Text.literal("Nova Visuals"));
    }

    // ---- геометрия (всё в «виртуальных» координатах, масштаб подгоняется под экран) ----
    private float fit() { return Math.min(1f, Math.min((width - 8f) / W, (height - 8f) / H)); }
    private int left() { return (width - W) / 2; }
    private int top() { return (height - H) / 2; }
    private double vx(double mx) { return width / 2.0 + (mx - width / 2.0) / fit(); }
    private double vy(double my) { return height / 2.0 + (my - height / 2.0) / fit(); }
    private static boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    private List<Module> visible() {
        return Modules.ALL.stream().filter(m -> m.category == category).toList();
    }

    private int cardWidth() { return (W - SIDE - 8 * 2 - GAP) / 2; }
    private int cardX(int i) { return left() + SIDE + 8 + (i % 2) * (cardWidth() + GAP); }
    private int cardY(int i) { return top() + TOP + (i / 2) * (CARD_H + GAP) - Math.round(scroll); }
    private int viewHeight() { return H - TOP - 20; }
    private float maxScroll() {
        return Math.max(0, (visible().size() + 1) / 2 * (CARD_H + GAP) - GAP - viewHeight());
    }
    private int panelX() { return left() + W - Math.round(PANEL_W * Anim.easeOut(panelAnim)); }
    private int panelRows() { return selected == null ? 0 : selected.settings.size() + 1; }
    private int rowY(int i) { return top() + 44 + i * ROW - Math.round(panelScroll); }
    private float maxPanelScroll() { return Math.max(0, panelRows() * ROW - (H - 50)); }

    @Override
    public void renderBackground(DrawContext context, int mouseX, int mouseY, float delta) {
        // фон рисуется в render()
    }

    @Override
    public void render(DrawContext ctx, int rawMouseX, int rawMouseY, float delta) {
        long now = System.nanoTime();
        float dt = Math.min(0.05f, (now - lastFrame) / 1_000_000_000f) * Modules.GUI.num("speed");
        lastFrame = now;

        open = closing ? Math.max(0, open - dt * 6) : Math.min(1, open + dt * 3.5f);
        float a = Anim.easeOut(open);
        int mx = (int) vx(rawMouseX), my = (int) vy(rawMouseY);
        int accent = Config.rgb();

        ctx.fill(0, 0, width, height, Draw.argb(Modules.GUI.num("dim") * a, 0x05040A));
        if (Modules.GUI.flag("stars")) particles(ctx, accent, a);

        int x = left(), y = top();
        Matrix3x2fStack matrices = ctx.getMatrices();
        matrices.pushMatrix();
        float scale = fit() * (closing ? 0.92f + 0.08f * a : 0.82f + 0.18f * Anim.easeOutBack(open));
        matrices.translate(width / 2f, height / 2f + (1 - a) * 14);
        matrices.scale(scale, scale);
        matrices.translate(-width / 2f, -height / 2f);

        Draw.glow(ctx, x, y, W, H, 10, accent, a);
        Draw.round(ctx, x, y, W, H, 10, Draw.argb(0.97f * a, BG));
        Draw.round(ctx, x + 4, y + 4, SIDE - 8, H - 8, 8, Draw.argb(a, SIDEBAR));

        // логотип с переливом
        String logo = "NOVA";
        int lx = x + 14;
        for (int i = 0; i < logo.length(); i++) {
            float wave = 0.5f + 0.5f * (float) Math.sin(System.currentTimeMillis() / 300.0 - i * 0.8);
            String c = String.valueOf(logo.charAt(i));
            Draw.text(ctx, textRenderer, c, lx, y + 13, Draw.mix(accent, 0xFFFFFF, wave * 0.7f), a);
            lx += textRenderer.getWidth(c) + 1;
        }
        Draw.text(ctx, textRenderer, "visuals", x + 14, y + 23, GRAY, a);

        // категории со скользящей подсветкой
        float targetY = y + 42 + category * 24;
        categoryY = categoryY < 0 ? targetY : Anim.approach(categoryY, targetY, dt, 16);
        int sy = Math.round(categoryY);
        Draw.glow(ctx, x + 10, sy, SIDE - 20, 20, 6, accent, a * 0.8f);
        Draw.round(ctx, x + 10, sy, SIDE - 20, 20, 6, Draw.argb(0.9f * a, Draw.mix(accent, BG, 0.45f)));
        for (int i = 0; i <= Modules.CLIENT; i++) {
            Draw.text(ctx, textRenderer, Modules.category(i), x + 18, y + 48 + i * 24,
                    i == category ? WHITE : GRAY, a);
        }
        Draw.round(ctx, x + 10, y + H - 28, SIDE - 20, 18, 6, Draw.argb(a, CARD));
        Draw.textCentered(ctx, textRenderer, Lang.current == 0 ? "RU / en" : "ru / EN", x + SIDE / 2, y + H - 23, WHITE, a);

        Draw.text(ctx, textRenderer, Modules.category(category), x + SIDE + 10, y + 13, WHITE, a);
        Draw.gradient(ctx, x + SIDE + 10, y + 25, 60, 2, accent, BG, a);

        // карточки функций
        scrollTarget = Math.max(0, Math.min(maxScroll(), scrollTarget));
        scroll = Anim.approach(scroll, scrollTarget, dt, 18);
        pageAnim = Math.min(1, pageAnim + dt * 3.5f);
        ctx.enableScissor(x + SIDE, y + TOP - 2, x + W, y + TOP + viewHeight() + 2);
        List<Module> list = visible();
        for (int i = 0; i < list.size(); i++) {
            Module m = list.get(i);
            float appear = Anim.easeOut(pageAnim * 1.8f - i * 0.09f) * a;
            int cx = cardX(i), cy = cardY(i) + Math.round((1 - appear) * 12);
            boolean hover = selected == null && inside(mx, my, cx, cardY(i), cardWidth(), CARD_H)
                    && inside(mx, my, x, y + TOP, W, viewHeight());
            m.hoverAnim = Anim.approach(m.hoverAnim, hover ? 1 : 0, dt, 14);
            boolean on = m.type == Module.Type.TOGGLE && m.enabled;
            m.toggleAnim = Anim.approach(m.toggleAnim, on ? 1 : 0, dt, 14);

            if (m.toggleAnim > 0.02f) Draw.glow(ctx, cx, cy, cardWidth(), CARD_H, 7, accent, appear * m.toggleAnim * 0.6f);
            int base = Draw.mix(CARD, CARD_HOVER, m.hoverAnim);
            Draw.round(ctx, cx, cy, cardWidth(), CARD_H, 7, Draw.argb(appear, Draw.mix(base, accent, m.toggleAnim * 0.16f)));
            if (m.toggleAnim > 0.02f) {
                int bar = Math.round((CARD_H - 14) * m.toggleAnim);
                Draw.round(ctx, cx + 3, cy + (CARD_H - bar) / 2, 2, bar, 1, Draw.argb(appear, accent));
            }
            int shift = Math.round(m.hoverAnim * 2);
            int textWidth = cardWidth() - (m.type == Module.Type.TOGGLE ? 40 : 18);
            Draw.text(ctx, textRenderer, Draw.fit(textRenderer, m.name(), textWidth), cx + 10 + shift, cy + 7,
                    Draw.mix(0xC9C5D8, WHITE, Math.max(m.toggleAnim, m.hoverAnim)), appear);
            String sub = binding == m ? Lang.t("нажми клавишу...", "press a key...")
                    : m.key != Keys.NONE ? "[" + Keys.name(m.key) + "]"
                    : m.type == Module.Type.TOGGLE ? (m.enabled ? Lang.t("включено", "enabled") : Lang.t("выключено", "disabled"))
                    : Lang.t("настройки", "settings");
            Draw.text(ctx, textRenderer, sub, cx + 10 + shift, cy + 20, binding == m ? accent : GRAY, appear);
            if (m.type == Module.Type.TOGGLE) toggle(ctx, cx + cardWidth() - 28, cy + 7, m.toggleAnim, accent, appear);
            if (!m.settings.isEmpty()) {
                for (int d = 0; d < 3; d++) {
                    ctx.fill(cx + cardWidth() - 20 + d * 5, cy + 25, cx + cardWidth() - 18 + d * 5, cy + 27,
                            Draw.argb(appear * (0.4f + 0.6f * m.hoverAnim), WHITE));
                }
            }
        }
        ctx.disableScissor();

        Draw.text(ctx, textRenderer, Draw.fit(textRenderer, Lang.t("ЛКМ вкл  ПКМ настройки  СКМ бинд",
                        "LMB toggle  RMB settings  MMB bind"), W - SIDE - 16), x + SIDE + 10, y + H - 13, GRAY, a * 0.8f);

        // выезжающая панель настроек
        panelAnim = panelOpen ? Math.min(1, panelAnim + dt * 4) : Math.max(0, panelAnim - dt * 5);
        if (!panelOpen && panelAnim <= 0) selected = null;
        if (selected != null) settingsPanel(ctx, mx, my, dt, accent, a);

        matrices.popMatrix();
    }

    private void particles(DrawContext ctx, int accent, float a) {
        double t = System.currentTimeMillis() / 1000.0;
        for (int i = 0; i < 45; i++) {
            double seed = i * 97.31;
            int px = (int) Math.floorMod((long) (seed * 13 + Math.sin(t * 0.4 + i) * 18), (long) Math.max(1, width));
            int py = height - (int) Math.floorMod((long) (t * (6 + i % 7 * 3) + seed * 7), (long) Math.max(1, height));
            float twinkle = 0.25f + 0.2f * (float) Math.sin(t * 2 + i);
            int size = 1 + i % 2;
            Draw.round(ctx, px, py, size + 1, size + 1, 1, Draw.argb(twinkle * a, accent));
        }
    }

    private void toggle(DrawContext ctx, int x, int y, float t, int accent, float alpha) {
        Draw.round(ctx, x, y, 20, 11, 5, Draw.argb(alpha, Draw.mix(0x3A364C, accent, t)));
        int knob = x + 1 + Math.round(9 * t);
        Draw.round(ctx, knob, y + 1, 9, 9, 4, Draw.argb(alpha, WHITE));
    }

    private void settingsPanel(DrawContext ctx, int mx, int my, float dt, int accent, float a) {
        int x = left(), y = top(), px = panelX();
        float pa = Anim.easeOut(panelAnim) * a;
        ctx.enableScissor(x, y, x + W, y + H);
        Draw.round(ctx, x, y, W, H, 10, Draw.argb(0.55f * pa, 0x000000));
        Draw.round(ctx, px, y + 4, PANEL_W - 4, H - 8, 8, Draw.argb(a, SIDEBAR));
        Draw.text(ctx, textRenderer, Draw.fit(textRenderer, selected.name(), PANEL_W - 40), px + 10, y + 11, WHITE, a);
        Draw.textRight(ctx, textRenderer, "x", px + PANEL_W - 14, y + 11, GRAY, a);
        Draw.text(ctx, textRenderer, Draw.fit(textRenderer, selected.desc(), PANEL_W - 22), px + 10, y + 25, GRAY, a);
        ctx.fill(px + 10, y + 38, px + PANEL_W - 14, y + 39, Draw.argb(a * 0.7f, accent));

        panelScrollTarget = Math.max(0, Math.min(maxPanelScroll(), panelScrollTarget));
        panelScroll = Anim.approach(panelScroll, panelScrollTarget, dt, 18);
        ctx.enableScissor(px, y + 41, px + PANEL_W, y + H - 6);
        int right = px + PANEL_W - 14;
        for (int i = 0; i < panelRows(); i++) {
            int ry = rowY(i);
            if (i == selected.settings.size()) {
                // строка бинда
                Draw.text(ctx, textRenderer, Lang.t("Клавиша", "Keybind"), px + 10, ry + 7, WHITE, a);
                String key = binding == selected ? "..." : selected.key == Keys.NONE ? Lang.t("нет", "none") : Keys.name(selected.key);
                int bw = textRenderer.getWidth(key) + 12;
                Draw.round(ctx, right - bw, ry + 3, bw, 16, 5, Draw.argb(a, binding == selected ? Draw.mix(accent, BG, 0.4f) : CARD_HOVER));
                Draw.text(ctx, textRenderer, key, right - bw + 6, ry + 7, WHITE, a);
                continue;
            }
            Setting s = selected.settings.get(i);
            switch (s.kind) {
                case BOOL -> {
                    s.anim = Anim.approach(s.anim, s.value, dt, 14);
                    Draw.text(ctx, textRenderer, s.name(), px + 10, ry + 7, WHITE, a);
                    toggle(ctx, right - 20, ry + 5, s.anim, accent, a);
                }
                case CHOICE -> {
                    Draw.text(ctx, textRenderer, s.name(), px + 10, ry + 2, GRAY, a);
                    Draw.round(ctx, px + 10, ry + 11, right - px - 10, 12, 4, Draw.argb(a, CARD_HOVER));
                    Draw.text(ctx, textRenderer, "<", px + 14, ry + 13, accent, a);
                    Draw.textRight(ctx, textRenderer, ">", right - 4, ry + 13, accent, a);
                    Draw.textCentered(ctx, textRenderer, s.display(), (px + 10 + right) / 2, ry + 13, WHITE, a);
                }
                case SLIDER -> {
                    s.anim = Anim.approach(s.anim, s.value, dt, 20);
                    Draw.text(ctx, textRenderer, s.name(), px + 10, ry + 4, GRAY, a);
                    Draw.textRight(ctx, textRenderer, s.display(), right, ry + 4, WHITE, a);
                    int track = right - px - 10;
                    int fill = Math.round(track * Anim.clamp((s.anim - s.min) / (s.max - s.min)));
                    Draw.round(ctx, px + 10, ry + 16, track, 4, 2, Draw.argb(a, 0x3A364C));
                    Draw.round(ctx, px + 10, ry + 16, Math.max(4, fill), 4, 2, Draw.argb(a, accent));
                    int knob = px + 10 + Math.max(0, Math.min(track - 8, fill - 4));
                    if (dragging == s) Draw.glow(ctx, knob, ry + 14, 8, 8, 4, accent, a * 2);
                    Draw.round(ctx, knob, ry + 14, 8, 8, 4, Draw.argb(a, WHITE));
                }
            }
        }
        ctx.disableScissor();
        ctx.disableScissor();
    }

    private void slide(Setting s, double mx) {
        int start = left() + W - PANEL_W + 10;
        int end = left() + W - 14;
        s.set(s.min + (s.max - s.min) * Anim.clamp((float) ((mx - start) / (end - start))));
    }

    private void apply(Setting s) {
        if (s.id.equals("language")) Lang.current = s.index();
        Config.save();
    }

    private void openSettings(Module m) {
        selected = m;
        panelOpen = true;
        panelScroll = panelScrollTarget = 0;
        for (Setting s : m.settings) s.anim = s.value;
    }

    private void bind(int code) {
        binding.key = code;
        // чтобы только что назначенная клавиша не сработала сразу
        binding.wasDown = true;
        binding = null;
        Config.save();
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        if (closing) return true;
        int button = click.button();
        if (binding != null) {
            bind(Keys.mouse(button));
            return true;
        }
        double mx = vx(click.x()), my = vy(click.y());
        int x = left(), y = top();

        if (selected != null && panelOpen) {
            int px = x + W - PANEL_W;
            if (mx < px || inside(mx, my, x + W - 28, y + 6, 22, 18)) {
                panelOpen = false;
                return true;
            }
            if (my < y + 41 || my >= y + H - 6) return true;
            for (int i = 0; i < panelRows(); i++) {
                if (!inside(mx, my, px, rowY(i), PANEL_W, ROW)) continue;
                if (i == selected.settings.size()) {
                    if (button == 1 && selected != Modules.GUI) {
                        selected.key = Keys.NONE;
                        Config.save();
                    } else {
                        binding = selected;
                    }
                    return true;
                }
                Setting s = selected.settings.get(i);
                if (s.kind == Setting.Kind.BOOL) {
                    s.value = s.on() ? 0 : 1;
                } else if (s.kind == Setting.Kind.CHOICE) {
                    boolean back = button == 1 || mx < px + 34;
                    s.cycle(back ? -1 : 1);
                } else {
                    dragging = s;
                    slide(s, mx);
                }
                apply(s);
                return true;
            }
            return true;
        }

        for (int i = 0; i <= Modules.CLIENT; i++) {
            if (inside(mx, my, x + 8, y + 42 + i * 24, SIDE - 16, 22)) {
                if (category != i) {
                    category = i;
                    pageAnim = 0;
                    scroll = scrollTarget = 0;
                }
                return true;
            }
        }
        if (inside(mx, my, x + 10, y + H - 28, SIDE - 20, 18)) {
            Setting language = Modules.THEME.settings.get(1);
            language.cycle(1);
            apply(language);
            return true;
        }
        if (!inside(mx, my, x, y + TOP, W, viewHeight())) return true;
        List<Module> list = visible();
        for (int i = 0; i < list.size(); i++) {
            if (!inside(mx, my, cardX(i), cardY(i), cardWidth(), CARD_H)) continue;
            Module m = list.get(i);
            if (button == 2) {
                binding = m;
            } else if (button == 0 && m.type == Module.Type.TOGGLE) {
                m.enabled = !m.enabled;
                Config.save();
            } else if (button == 0 || button == 1) {
                openSettings(m);
            }
            return true;
        }
        return true;
    }

    @Override
    public boolean mouseDragged(Click click, double offsetX, double offsetY) {
        if (dragging == null) return false;
        slide(dragging, vx(click.x()));
        return true;
    }

    @Override
    public boolean mouseReleased(Click click) {
        if (dragging != null) {
            dragging = null;
            Config.save();
        }
        return true;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontal, double vertical) {
        if (selected != null && panelOpen) panelScrollTarget -= (float) vertical * ROW;
        else scrollTarget -= (float) vertical * (CARD_H + GAP);
        return true;
    }

    @Override
    public boolean keyPressed(KeyInput input) {
        int key = input.key();
        if (binding != null) {
            boolean clear = key == GLFW.GLFW_KEY_ESCAPE || key == GLFW.GLFW_KEY_DELETE;
            // меню нельзя оставить без клавиши
            if (clear && binding == Modules.GUI) binding = null;
            else bind(clear ? Keys.NONE : key);
            return true;
        }
        if (key == GLFW.GLFW_KEY_ESCAPE && selected != null && panelOpen) {
            panelOpen = false;
            return true;
        }
        if (key == GLFW.GLFW_KEY_ESCAPE || key == Modules.GUI.key) {
            Modules.GUI.wasDown = true;
            close();
            return true;
        }
        return super.keyPressed(input);
    }

    @Override
    public void close() {
        // сначала анимация закрытия, настоящее закрытие — в render()
        closing = true;
        dragging = null;
        Config.save();
    }

    @Override
    public void tick() {
        // экран убирается в тике, а не посреди отрисовки
        if (closing && open <= 0) super.close();
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
