package com.auramod.gui;

import com.auramod.AuraMod;
import com.auramod.CompanionManager;
import com.auramod.Config;
import com.auramod.Config.Aura;
import com.auramod.gui.Ui.*;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.CharInput;
import net.minecraft.client.input.KeyInput;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.List;

import static com.auramod.gui.Ui.*;

/** The menu. Sidebar with tabs on the left, scrollable cards on the right. */
public class MenuScreen extends Screen {
	private static final int SIDE_W = 112;

	private enum Tab {
		AURAS("Auras"), COMPANION("Companion"), SETTINGS("Settings");
		final String label;
		Tab(String label) { this.label = label; }
	}

	private static Tab tab = Tab.AURAS;
	private static int selected = 0;

	private final List<W> widgets = new ArrayList<>();
	private W active;
	private boolean rebuild = true;
	private float scroll;
	private float open;
	private long lastNanos = System.nanoTime();

	private int px, py, pw, ph;           // panel
	private int vx, vy, vw, vh;           // scroll viewport

	public MenuScreen() {
		super(Text.literal("Aura Menu"));
	}

	@Override public boolean shouldPause() { return false; }
	@Override public void renderBackground(DrawContext c, int mx, int my, float delta) { /* custom */ }

	@Override
	public void removed() {
		for (W w : widgets) w.blur();
		Config.save();
	}

	private Aura cur() {
		List<Aura> l = Config.I.auras;
		if (l.isEmpty()) return null;
		selected = Math.max(0, Math.min(selected, l.size() - 1));
		return l.get(selected);
	}

	// ------------------------------------------------------------ building tabs

	private void build() {
		for (W w : widgets) w.blur();
		widgets.clear();
		switch (tab) {
			case AURAS -> buildAuras();
			case COMPANION -> buildCompanion();
			case SETTINGS -> buildSettings();
		}
		rebuild = false;
	}

	private void buildAuras() {
		widgets.add(new Chips());
		widgets.add(new ButtonRow(
			new Button("+ New", false, () -> {
				Aura a = new Aura();
				a.name = "Aura " + (Config.I.auras.size() + 1);
				Config.I.auras.add(a);
				selected = Config.I.auras.size() - 1;
				rebuild = true;
			}),
			new Button("Duplicate", false, () -> {
				Aura a = cur();
				if (a != null) { Config.I.auras.add(a.copy()); selected = Config.I.auras.size() - 1; rebuild = true; }
			}),
			new Button("Delete", true, () -> {
				Aura a = cur();
				if (a != null) { Config.I.auras.remove(a); selected = Math.max(0, selected - 1); rebuild = true; }
			})));

		Aura a = cur();
		if (a == null) {
			widgets.add(new Label("No auras yet. Press + New to create one."));
			return;
		}
		widgets.add(new TextInput("Name", 16, false, () -> a.name, s -> { if (!s.isBlank()) a.name = s; }));
		widgets.add(new Toggle("Enabled", () -> a.enabled, v -> a.enabled = v));
		widgets.add(new Cycle<>("Shape", Config.AuraType.values(), t -> t.label, () -> a.type, v -> a.type = v));
		widgets.add(new Cycle<>("Particle", Config.ParticleKind.values(), t -> t.label, () -> a.particle, v -> a.particle = v));
		widgets.add(new Slider("Radius", 0.2f, 4f, "%.2f", false, () -> a.radius, v -> a.radius = v));
		widgets.add(new Slider("Height (x body)", 0f, 2f, "%.2f", false, () -> a.height, v -> a.height = v));
		widgets.add(new Slider("Particles per tick", 1, 40, "%d", true, () -> (float) a.count, v -> a.count = Math.round(v)));
		widgets.add(new Slider("Speed", 0.1f, 4f, "%.2f", false, () -> a.speed, v -> a.speed = v));
		widgets.add(new Slider("Particle size (dust)", 0.3f, 3f, "%.2f", false, () -> a.size, v -> a.size = v));
		widgets.add(new Toggle("Rainbow (dust)", () -> a.rainbow, v -> a.rainbow = v));
		widgets.add(new HueBar(() -> a.hue, v -> { a.hue = v; a.rainbow = false; }));
	}

	private void buildCompanion() {
		Config.Companion c = Config.I.companion;
		widgets.add(new Toggle("Companion enabled", () -> c.enabled, v -> c.enabled = v));
		widgets.add(new TextInput("Username", 16, true, () -> c.username, s -> {
			if (CompanionManager.validName(s)) c.username = s;
		}));
		widgets.add(new Label("Press Enter after typing a name. The skin downloads automatically."));
		widgets.add(new Slider("Size", 0.1f, 4f, "%.2f", false, () -> c.scale, v -> c.scale = v));
		widgets.add(new Cycle<>("Pose / shape", Config.PoseKind.values(), t -> t.label, () -> c.pose, v -> c.pose = v));
		widgets.add(new Cycle<>("Follow mode", Config.FollowMode.values(), t -> t.label, () -> c.mode, v -> c.mode = v));
		widgets.add(new Slider("Side offset", -5f, 5f, "%.2f", false, () -> c.sideOffset, v -> c.sideOffset = v));
		widgets.add(new Slider("Forward / back offset", -5f, 5f, "%.2f", false, () -> c.forwardOffset, v -> c.forwardOffset = v));
		widgets.add(new Slider("Height offset", -2f, 5f, "%.2f", false, () -> c.heightOffset, v -> c.heightOffset = v));
		widgets.add(new Slider("Orbit distance", 0.5f, 8f, "%.2f", false, () -> c.orbitDistance, v -> c.orbitDistance = v));
		widgets.add(new Slider("Orbit speed", 0.1f, 5f, "%.2f", false, () -> c.orbitSpeed, v -> c.orbitSpeed = v));
		widgets.add(new Slider("Follow smoothing", 0.02f, 1f, "%.2f", false, () -> c.smoothing, v -> c.smoothing = v));
		widgets.add(new Cycle<>("Facing", Config.Facing.values(), t -> t.label, () -> c.facing, v -> c.facing = v));
		widgets.add(new Slider("Spin speed", 1f, 40f, "%.1f", false, () -> c.spinSpeed, v -> c.spinSpeed = v));
		widgets.add(new Slider("Hover bob", 0f, 1f, "%.2f", false, () -> c.bob, v -> c.bob = v));
		widgets.add(new Toggle("Show name tag", () -> c.showName, v -> c.showName = v));
	}

	private void buildSettings() {
		widgets.add(new Swatches());
		widgets.add(new Toggle("Hide auras in first person", () -> Config.I.hideInFirstPerson, v -> Config.I.hideInFirstPerson = v));
		widgets.add(new Label("Change the menu key in Options > Controls > Aura Mod."));
		widgets.add(new Label("Everything here is client side. Other players never see it."));
		widgets.add(new Button("Turn off all auras", false, () -> Config.I.auras.forEach(a -> a.enabled = false)));
		widgets.add(new Button("Reset everything", true, () -> {
			Config.I = new Config();
			Config.I.auras.add(new Aura());
			selected = 0;
		}));
	}

	// ------------------------------------------------------------ aura chips

	private class Chips extends W {
		private int[][] boxes = new int[0][];
		@Override public int h() { return layout() + 4; }

		private int layout() {
			List<Aura> l = Config.I.auras;
			boxes = new int[l.size()][];
			int cx = 0, cy = 0, rowH = 22;
			for (int i = 0; i < l.size(); i++) {
				int cw = tr().getWidth(l.get(i).name) + 32;
				if (cx + cw > w && cx > 0) { cx = 0; cy += rowH + 4; }
				boxes[i] = new int[]{cx, cy, cw, rowH};
				cx += cw + 4;
			}
			return l.isEmpty() ? 0 : cy + rowH;
		}

		@Override public void render(DrawContext c, int mx, int my) {
			layout();
			List<Aura> l = Config.I.auras;
			for (int i = 0; i < l.size(); i++) {
				int[] b = boxes[i];
				int bx = x + b[0], by = y + b[1];
				boolean sel = i == selected;
				rrect(c, bx, by, b[2], b[3], 6, sel ? mix(CARD, accent(), 0.28f) : (in(mx, my, bx, by, b[2], b[3]) ? CARD_HI : CARD));
				rrect(c, bx + 8, by + 8, 7, 7, 3, l.get(i).enabled ? accent() : TRACK);
				text(c, l.get(i).name, bx + 22, by + 7, sel ? TEXT : DIM);
			}
		}

		@Override public boolean click(double mx, double my, int btn) {
			List<Aura> l = Config.I.auras;
			for (int i = 0; i < l.size() && i < boxes.length; i++) {
				int[] b = boxes[i];
				if (in(mx, my, x + b[0], y + b[1], b[2], b[3])) {
					if (btn == 1 || in(mx, my, x + b[0], y + b[1], 18, b[3])) l.get(i).enabled = !l.get(i).enabled;
					else { selected = i; rebuild = true; }
					return true;
				}
			}
			return false;
		}
	}

	// ------------------------------------------------------------ rendering

	@Override
	public void render(DrawContext c, int mx, int my, float delta) {
		long now = System.nanoTime();
		float dt = (now - lastNanos) / 1e9f;
		lastNanos = now;
		open = Math.min(1f, open + dt * 6f);
		float ease = 1f - (1f - open) * (1f - open) * (1f - open);

		if (rebuild) build();

		c.fill(0, 0, width, height, ((int) (0x66 * ease) << 24));

		pw = Math.min(540, width - 16);
		ph = Math.min(340, height - 16);
		px = (width - pw) / 2;
		py = (height - ph) / 2 + (int) ((1f - ease) * 14);

		rrect(c, px, py, pw, ph, 10, PANEL);
		rrect(c, px, py, SIDE_W, ph, 10, SIDEBAR);
		c.fill(px + SIDE_W - 10, py, px + SIDE_W, py + ph, SIDEBAR);

		// logo
		text(c, "AURA", px + 16, py + 14, accent());
		text(c, "client", px + 16 + tr().getWidth("AURA ") , py + 14, DIM);

		// tabs
		int ty = py + 40;
		for (Tab t : Tab.values()) {
			boolean sel = t == tab;
			boolean hover = in(mx, my, px + 8, ty, SIDE_W - 16, 24);
			if (sel || hover) rrect(c, px + 8, ty, SIDE_W - 16, 24, 6, sel ? mix(SIDEBAR, accent(), 0.22f) : CARD);
			if (sel) rrect(c, px + 8, ty + 6, 3, 12, 1, accent());
			text(c, t.label, px + 20, ty + 8, sel ? TEXT : DIM);
			ty += 28;
		}
		text(c, "Esc to close", px + 16, py + ph - 18, DIM);

		// content
		vx = px + SIDE_W + 12;
		vw = pw - SIDE_W - 24;
		vy = py + 38;
		vh = ph - 38 - 10;
		text(c, tab.label, vx + 2, py + 16, TEXT);
		c.fill(vx, py + 30, vx + vw, py + 31, TRACK);

		int total = 0;
		for (W w : widgets) {
			if (!w.visible()) continue;
			w.x = vx;
			w.w = vw - 8;
			total += w.h();
		}
		float maxScroll = Math.max(0, total - vh);
		scroll = Math.max(0, Math.min(scroll, maxScroll));

		c.enableScissor(vx, vy, vx + vw, vy + vh);
		int yy = vy - (int) scroll;
		for (W w : widgets) {
			if (!w.visible()) continue;
			w.y = yy;
			yy += w.h();
			if (w.y + w.h() < vy || w.y > vy + vh) continue;
			boolean inView = in(mx, my, vx, vy, vw, vh);
			w.render(c, inView ? mx : -9999, inView ? my : -9999);
		}
		c.disableScissor();

		if (maxScroll > 0) {
			int bh = Math.max(20, (int) (vh * (vh / (float) total)));
			int by = vy + (int) ((vh - bh) * (scroll / maxScroll));
			rrect(c, vx + vw - 4, by, 3, bh, 1, TRACK);
		}
	}

	// ------------------------------------------------------------ input

	@Override
	public boolean mouseClicked(Click click, boolean doubled) {
		double mx = click.x(), my = click.y();
		int btn = click.button();

		if (btn == 0) {
			int ty = py + 40;
			for (Tab t : Tab.values()) {
				if (in(mx, my, px + 8, ty, SIDE_W - 16, 24)) {
					if (t != tab) { tab = t; scroll = 0; rebuild = true; }
					return true;
				}
				ty += 28;
			}
		}
		for (W w : widgets) w.blur();
		if (in(mx, my, vx, vy, vw, vh)) {
			for (int i = widgets.size() - 1; i >= 0; i--) {
				W w = widgets.get(i);
				if (w.visible() && w.click(mx, my, btn)) {
					active = w;
					return true;
				}
			}
		}
		return super.mouseClicked(click, doubled);
	}

	@Override
	public boolean mouseDragged(Click click, double dx, double dy) {
		if (active != null) { active.drag(click.x(), click.y()); return true; }
		return super.mouseDragged(click, dx, dy);
	}

	@Override
	public boolean mouseReleased(Click click) {
		if (active != null) { active.release(); active = null; return true; }
		return super.mouseReleased(click);
	}

	@Override
	public boolean mouseScrolled(double mx, double my, double h, double v) {
		scroll -= (float) (v * 18);
		return true;
	}

	@Override
	public boolean keyPressed(KeyInput input) {
		int key = input.key();
		for (W w : widgets) if (w.key(key)) return true;
		if (AuraMod.openMenuKey != null && AuraMod.openMenuKey.matchesKey(input)) {
			close();
			return true;
		}
		return super.keyPressed(input);
	}

	@Override
	public boolean charTyped(CharInput input) {
		String s = input.asString();
		for (W w : widgets) if (w.typed(s)) return true;
		return super.charTyped(input);
	}
}
