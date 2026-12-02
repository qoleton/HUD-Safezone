package dev.qoleton.safezone;

import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
//#if MC < 1.20
import net.minecraft.client.gui.GuiComponent;
//#endif
//#if MC >= 1.21.9
import net.minecraft.client.input.MouseButtonEvent;
//#endif

import java.util.ArrayList;
import java.util.List;

/**
 * Console-style safe zone editor. Drag the edges of the frame (or use the sliders / presets) until the
 * corner markers sit where you want the HUD to stop.
 */
public class SafeZoneScreen extends Screen {
    private static final int EDGE_GRAB = 6;
    private static final int ACCENT = 0xFFFFC94A;

    private enum Drag { NONE, HORIZONTAL, VERTICAL }

    private final Screen parent;
    private final SafeZoneConfig cfg = SafeZoneConfig.get();
    private final double startH = cfg.horizontal, startV = cfg.vertical;
    private final boolean startHud = cfg.hud, startMenus = cfg.menus;
    private final SafeZoneConfig.MenuBackground startBackground = cfg.menuBackground;
    //#if MC >= 1.20.5
    private Integer startBlur;
    //#endif
    private final List<MarginSlider> sliders = new ArrayList<>();
    private Drag dragging = Drag.NONE;

    public SafeZoneScreen(Screen parent) {
        super(Compat.text("HUD Safezone"));
        this.parent = parent;
    }

    private <T extends AbstractWidget> T add(T widget) {
        //#if MC >= 1.17
        return addRenderableWidget(widget);
        //#else
        return addButton(widget);
        //#endif
    }

    @Override
    protected void init() {
        sliders.clear();
        //#if MC >= 1.20.5
        if (startBlur == null) {
            startBlur = minecraft.options.menuBackgroundBlurriness().get();
        }
        //#endif
        int cx = width / 2;
        int y = height / 2 - 86;
        int full = 224, half = 110, third = 72;

        add(Compat.button(cx - full / 2, y, third, 20, "Full screen",
                "No frame. Everything uses the whole screen.", b -> preset(0)));
        add(Compat.button(cx - third / 2, y, third, 20, "21:9 (3440)",
                "Frame the size of a 3440x1440 ultrawide.", b -> preset(3440.0 / 1440.0)));
        add(Compat.button(cx + full / 2 - third, y, third, 20, "16:9 (2560)",
                "Frame the size of a normal 16:9 screen.", b -> preset(2560.0 / 1440.0)));
        y += 24;

        sliders.add(add(new MarginSlider(cx - full / 2, y, full, 20, true, "How wide the frame is.")));
        y += 24;
        sliders.add(add(new MarginSlider(cx - full / 2, y, full, 20, false, "How tall the frame is.")));
        y += 24;

        add(Compat.button(cx - full / 2, y, half, 20, onOff("HUD", cfg.hud),
                "Keep the in-game HUD (hotbar, chat, minimap...) inside the frame.", b -> {
                    cfg.hud = !cfg.hud;
                    b.setMessage(Compat.text(onOff("HUD", cfg.hud)));
                }));
        add(Compat.button(cx + full / 2 - half, y, half, 20, onOff("Menus", cfg.menus),
                "Keep menus (inventory, EMI/JEI, settings...) inside the frame.", b -> {
                    cfg.menus = !cfg.menus;
                    b.setMessage(Compat.text(onOff("Menus", cfg.menus)));
                }));
        y += 24;

        add(Compat.button(cx - full / 2, y, full, 20, "Menu background: " + cfg.menuBackground.label,
                "The dark background behind menus: whole screen, frame only, or none.", b -> {
                    cfg.menuBackground = cfg.menuBackground.next();
                    b.setMessage(Compat.text("Menu background: " + cfg.menuBackground.label));
                }));
        y += 24;

        //#if MC >= 1.20.5
        // Vanilla's "Menu Background Blurriness" option (Accessibility), surfaced here for convenience.
        AbstractWidget blur = minecraft.options.menuBackgroundBlurriness().createButton(minecraft.options, cx - full / 2, y, full);
        Compat.setTooltip(blur, "How blurry the game looks behind menus. 0 = no blur.");
        add(blur);
        y += 24;
        //#endif

        add(Compat.button(cx - full / 2, y, third, 20, "Cancel", "Close without saving changes.", b -> cancel()));
        add(Compat.button(cx - third / 2, y, third, 20, "Reset", "Remove the frame.", b -> preset(0)));
        add(Compat.button(cx + full / 2 - third, y, third, 20, "Done", "Save and close.", b -> onClose()));
    }

    private static String onOff(String label, boolean on) {
        return label + ": " + (on ? "ON" : "OFF");
    }

    /** aspect 0 = no zone; otherwise fit a frame of that aspect ratio into the current window. */
    private void preset(double aspect) {
        cfg.horizontal = 0;
        cfg.vertical = 0;
        if (aspect > 0) {
            // Use real window pixels, not rounded GUI units, so the frame matches an OBS crop exactly.
            com.mojang.blaze3d.platform.Window window = minecraft.getWindow();
            double screenAspect = (double) window.getWidth() / window.getHeight();
            if (screenAspect > aspect) {
                cfg.horizontal = (1.0 - aspect / screenAspect) / 2.0;
            } else {
                cfg.vertical = (1.0 - screenAspect / aspect) / 2.0;
            }
        }
        cfg.clamp();
        syncSliders();
    }

    private void cancel() {
        cfg.horizontal = startH;
        cfg.vertical = startV;
        cfg.hud = startHud;
        cfg.menus = startMenus;
        cfg.menuBackground = startBackground;
        //#if MC >= 1.20.5
        minecraft.options.menuBackgroundBlurriness().set(startBlur);
        //#endif
        Compat.setScreen(minecraft, parent);
    }

    @Override
    public void onClose() {
        SafeZoneConfig.save();
        minecraft.options.save();
        Compat.setScreen(minecraft, parent);
    }

    private SafeZoneState.Rect zone() {
        return SafeZoneState.compute(width, height, cfg.horizontal, cfg.vertical);
    }

    private void syncSliders() {
        for (MarginSlider s : sliders) {
            s.sync();
        }
    }

    // ------------------------------------------------------------- drawing

    //#if MC >= 26.1
    @Override
    public void extractBackground(GfxCtx g, int mouseX, int mouseY, float partialTick) {
        super.extractBackground(g, mouseX, mouseY, partialTick);
        drawFrame(g, mouseX, mouseY);
    }
    //#elif MC >= 1.20.2
    @Override
    public void renderBackground(GfxCtx g, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(g, mouseX, mouseY, partialTick);
        drawFrame(g, mouseX, mouseY);
    }
    //#else
    @Override
    public void render(GfxCtx g, int mouseX, int mouseY, float partialTick) {
        renderBackground(g);
        drawFrame(g, mouseX, mouseY);
        super.render(g, mouseX, mouseY, partialTick);
    }
    //#endif

    private void rect(GfxCtx g, int x0, int y0, int x1, int y1, int color) {
        //#if MC >= 1.20
        g.fill(x0, y0, x1, y1, color);
        //#else
        GuiComponent.fill(g, x0, y0, x1, y1, color);
        //#endif
    }

    private void centered(GfxCtx g, String s, int x, int y, int color) {
        //#if MC >= 26.1
        g.centeredText(font, s, x, y, color);
        //#elif MC >= 1.20
        g.drawCenteredString(font, s, x, y, color);
        //#else
        GuiComponent.drawCenteredString(g, font, s, x, y, color);
        //#endif
    }

    private void drawFrame(GfxCtx g, int mouseX, int mouseY) {
        SafeZoneState.Rect r = zone();
        int x0 = r.x, y0 = r.y, x1 = r.x + r.w, y1 = r.y + r.h;

        // Shade everything outside the zone.
        int shade = 0xB0000000;
        rect(g, 0, 0, width, y0, shade);
        rect(g, 0, y1, width, height, shade);
        rect(g, 0, y0, x0, y1, shade);
        rect(g, x1, y0, width, y1, shade);

        // Thin frame + highlighted edge when hovered/dragged.
        boolean hotH = dragging == Drag.HORIZONTAL || (dragging == Drag.NONE && nearVerticalEdge(mouseX, mouseY, r));
        boolean hotV = dragging == Drag.VERTICAL || (dragging == Drag.NONE && nearHorizontalEdge(mouseX, mouseY, r));
        int line = 0x80FFFFFF;
        rect(g, x0, y0, x1, y0 + 1, hotV ? ACCENT : line);
        rect(g, x0, y1 - 1, x1, y1, hotV ? ACCENT : line);
        rect(g, x0, y0, x0 + 1, y1, hotH ? ACCENT : line);
        rect(g, x1 - 1, y0, x1, y1, hotH ? ACCENT : line);

        // Console-style corner brackets.
        int len = 18, t = 3;
        corner(g, x0, y0, len, t, 1, 1);
        corner(g, x1, y0, len, t, -1, 1);
        corner(g, x0, y1, len, t, 1, -1);
        corner(g, x1, y1, len, t, -1, -1);

        // Mock HUD so you can see where things will land.
        mock(g, x1 - 70, y0 + 6, x1 - 6, y0 + 70, "Minimap");
        mock(g, x0 + 6, y0 + 6, x0 + 70, y0 + 22, "Effects");
        mock(g, x0 + 6, y1 - 64, x0 + 150, y1 - 26, "Chat");
        int hx = x0 + r.w / 2;
        mock(g, hx - 91, y1 - 22, hx + 91, y1, "Hotbar");
        mock(g, x1 - 90, y1 - 120, x1 - 6, y1 - 30, "EMI / JEI");

        // Info text.
        int top = height / 2 - 124;
        centered(g, "HUD SAFEZONE", width / 2, top, ACCENT);
        centered(g, "Drag the frame edges or pick a preset. Hover a button for help.", width / 2, top + 12, 0xFFDDDDDD);
        com.mojang.blaze3d.platform.Window window = minecraft.getWindow();
        double pxW = r.w * window.getGuiScale();
        double pxH = r.h * window.getGuiScale();
        String info = String.format("Frame: %d x %d px  (%.2f:9)    Window: %d x %d px",
                Math.round(pxW), Math.round(pxH), 9.0 * pxW / pxH, window.getWidth(), window.getHeight());
        centered(g, info, width / 2, top + 24, 0xFFAAAAAA);
    }

    private void corner(GfxCtx g, int x, int y, int len, int t, int dx, int dy) {
        rect(g, Math.min(x, x + dx * len), Math.min(y, y + dy * t), Math.max(x, x + dx * len), Math.max(y, y + dy * t), ACCENT);
        rect(g, Math.min(x, x + dx * t), Math.min(y, y + dy * len), Math.max(x, x + dx * t), Math.max(y, y + dy * len), ACCENT);
    }

    private void mock(GfxCtx g, int x0, int y0, int x1, int y1, String label) {
        int edge = 0x80FFFFFF;
        rect(g, x0, y0, x1, y1, 0x40FFFFFF);
        rect(g, x0, y0, x1, y0 + 1, edge);
        rect(g, x0, y1 - 1, x1, y1, edge);
        rect(g, x0, y0 + 1, x0 + 1, y1 - 1, edge);
        rect(g, x1 - 1, y0 + 1, x1, y1 - 1, edge);
        centered(g, label, (x0 + x1) / 2, (y0 + y1) / 2 - 4, 0xFFEEEEEE);
    }

    // --------------------------------------------------------- edge drag

    private static boolean nearVerticalEdge(double mx, double my, SafeZoneState.Rect r) {
        boolean inY = my >= r.y && my <= r.y + r.h;
        return inY && (Math.abs(mx - r.x) <= EDGE_GRAB || Math.abs(mx - (r.x + r.w)) <= EDGE_GRAB);
    }

    private static boolean nearHorizontalEdge(double mx, double my, SafeZoneState.Rect r) {
        boolean inX = mx >= r.x && mx <= r.x + r.w;
        return inX && (Math.abs(my - r.y) <= EDGE_GRAB || Math.abs(my - (r.y + r.h)) <= EDGE_GRAB);
    }

    private boolean startDrag(double mx, double my, int button) {
        if (button == 0) {
            SafeZoneState.Rect r = zone();
            if (nearVerticalEdge(mx, my, r)) {
                dragging = Drag.HORIZONTAL;
                return true;
            }
            if (nearHorizontalEdge(mx, my, r)) {
                dragging = Drag.VERTICAL;
                return true;
            }
        }
        return false;
    }

    private boolean drag(double mx, double my) {
        if (dragging == Drag.HORIZONTAL) {
            cfg.horizontal = Math.min(mx, width - mx) / width;
        } else if (dragging == Drag.VERTICAL) {
            cfg.vertical = Math.min(my, height - my) / height;
        } else {
            return false;
        }
        cfg.clamp();
        syncSliders();
        return true;
    }

    private boolean stopDrag() {
        if (dragging != Drag.NONE) {
            dragging = Drag.NONE;
            return true;
        }
        return false;
    }

    //#if MC >= 1.21.9
    @Override
    public boolean mouseClicked(MouseButtonEvent e, boolean doubleClick) {
        return super.mouseClicked(e, doubleClick) || startDrag(e.x(), e.y(), e.button());
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent e, double dx, double dy) {
        return drag(e.x(), e.y()) || super.mouseDragged(e, dx, dy);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent e) {
        return stopDrag() || super.mouseReleased(e);
    }
    //#else
    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        return super.mouseClicked(mx, my, button) || startDrag(mx, my, button);
    }

    @Override
    public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
        return drag(mx, my) || super.mouseDragged(mx, my, button, dx, dy);
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        return stopDrag() || super.mouseReleased(mx, my, button);
    }
    //#endif

    // ------------------------------------------------------------ slider

    /** Shows the visible size in % (100% = no margin). */
    private class MarginSlider extends AbstractSliderButton {
        private final boolean horizontal;

        MarginSlider(int x, int y, int w, int h, boolean horizontal, String tooltip) {
            super(x, y, w, h, Compat.text(""), 0);
            this.horizontal = horizontal;
            Compat.setTooltip(this, tooltip);
            sync();
        }

        private double max() {
            return horizontal ? SafeZoneConfig.MAX_H : SafeZoneConfig.MAX_V;
        }

        void sync() {
            double margin = horizontal ? cfg.horizontal : cfg.vertical;
            this.value = 1.0 - margin / max();
            updateMessage();
        }

        @Override
        protected void updateMessage() {
            double margin = (1.0 - value) * max();
            int pct = (int) Math.round((1.0 - 2 * margin) * 100);
            setMessage(Compat.text((horizontal ? "Width: " : "Height: ") + pct + "%"));
        }

        @Override
        protected void applyValue() {
            double margin = (1.0 - value) * max();
            if (horizontal) {
                cfg.horizontal = margin;
            } else {
                cfg.vertical = margin;
            }
            cfg.clamp();
        }
    }
}
