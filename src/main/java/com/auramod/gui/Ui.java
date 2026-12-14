package com.auramod.gui;

import com.auramod.AuraManager;
import com.auramod.Config;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;

import java.util.Locale;
import java.util.function.Consumer;
import java.util.function.Supplier;

/** Drawing helpers and the small widget set used by the menu (dark, rounded, accent coloured). */
public final class Ui {
	public static final int PANEL = 0xF2101114, SIDEBAR = 0xFF15161A, CARD = 0xFF1D1E23, CARD_HI = 0xFF272830;
	public static final int TEXT = 0xFFECECF1, DIM = 0xFF8B8D98, TRACK = 0xFF30313A, WHITE = 0xFFFFFFFF;

	private Ui() {}

	public static TextRenderer tr() { return MinecraftClient.getInstance().textRenderer; }
	public static int accent() { return Config.I.accent; }

	public static int mix(int a, int b, float t) {
		t = Math.max(0, Math.min(1, t));
		int ar = a >> 16 & 255, ag = a >> 8 & 255, ab = a & 255;
		int br = b >> 16 & 255, bg = b >> 8 & 255, bb = b & 255;
		return 0xFF000000 | ((int) (ar + (br - ar) * t) << 16) | ((int) (ag + (bg - ag) * t) << 8) | (int) (ab + (bb - ab) * t);
	}

	public static int alpha(int argb, float a) {
		int al = (int) ((argb >>> 24) * Math.max(0, Math.min(1, a)));
		return (al << 24) | (argb & 0xFFFFFF);
	}

	public static boolean in(double mx, double my, int x, int y, int w, int h) {
		return mx >= x && mx < x + w && my >= y && my < y + h;
	}

	public static void text(DrawContext c, String s, int x, int y, int col) {
		c.drawText(tr(), s, x, y, col, false);
	}

	public static void rrect(DrawContext c, int x, int y, int w, int h, int r, int col) {
		r = Math.min(r, Math.min(w, h) / 2);
		if (r <= 0) { c.fill(x, y, x + w, y + h, col); return; }
		c.fill(x, y + r, x + w, y + h - r, col);
		for (int i = 0; i < r; i++) {
			double dy = r - i - 0.5;
			int inset = r - (int) Math.round(Math.sqrt(r * r - dy * dy));
			c.fill(x + inset, y + i, x + w - inset, y + i + 1, col);
			c.fill(x + inset, y + h - 1 - i, x + w - inset, y + h - i, col);
		}
	}

	// ------------------------------------------------------------------ widgets

	public abstract static class W {
		public int x, y, w;
		public int h() { return 32; }
		public boolean visible() { return true; }
		public abstract void render(DrawContext c, int mx, int my);
		public boolean click(double mx, double my, int btn) { return false; }
		public void drag(double mx, double my) {}
		public void release() {}
		public boolean key(int key) { return false; }
		public boolean typed(String s) { return false; }
		public void blur() {}
	}

	public static class Label extends W {
		private final String text;
		public Label(String text) { this.text = text; }
		@Override public int h() { return 18; }
		@Override public void render(DrawContext c, int mx, int my) { text(c, text, x + 2, y + 4, DIM); }
	}

	public static class Toggle extends W {
		private final String label;
		private final Supplier<Boolean> get;
		private final Consumer<Boolean> set;
		private float anim = -1;
		public Toggle(String label, Supplier<Boolean> get, Consumer<Boolean> set) {
			this.label = label; this.get = get; this.set = set;
		}
		@Override public void render(DrawContext c, int mx, int my) {
			boolean on = get.get();
			if (anim < 0) anim = on ? 1 : 0;
			anim += ((on ? 1 : 0) - anim) * 0.3f;
			rrect(c, x, y, w, 28, 6, in(mx, my, x, y, w, 28) ? CARD_HI : CARD);
			text(c, label, x + 10, y + 10, TEXT);
			int px = x + w - 38, py = y + 7;
			rrect(c, px, py, 28, 14, 7, mix(TRACK, accent(), anim));
			rrect(c, px + 2 + (int) (14 * anim), py + 2, 10, 10, 5, WHITE);
		}
		@Override public boolean click(double mx, double my, int btn) {
			if (btn == 0 && in(mx, my, x, y, w, 28)) { set.accept(!get.get()); return true; }
			return false;
		}
	}

	public static class Slider extends W {
		private final String label, fmt;
		private final float min, max;
		private final Supplier<Float> get;
		private final Consumer<Float> set;
		private final boolean integer;
		private boolean dragging;
		public Slider(String label, float min, float max, String fmt, boolean integer,
					  Supplier<Float> get, Consumer<Float> set) {
			this.label = label; this.min = min; this.max = max; this.fmt = fmt;
			this.integer = integer; this.get = get; this.set = set;
		}
		@Override public void render(DrawContext c, int mx, int my) {
			rrect(c, x, y, w, 28, 6, (dragging || in(mx, my, x, y, w, 28)) ? CARD_HI : CARD);
			text(c, label, x + 10, y + 5, TEXT);
			float v = get.get();
			String s = integer ? String.valueOf(Math.round(v)) : String.format(Locale.ROOT, fmt, v);
			text(c, s, x + w - 10 - tr().getWidth(s), y + 5, DIM);
			int bx = x + 10, bw = w - 20, by = y + 19;
			rrect(c, bx, by, bw, 4, 2, TRACK);
			float t = (v - min) / (max - min);
			int fw = Math.max(4, (int) (bw * Math.max(0, Math.min(1, t))));
			rrect(c, bx, by, fw, 4, 2, accent());
			rrect(c, bx + fw - 4, by - 2, 8, 8, 4, WHITE);
		}
		@Override public boolean click(double mx, double my, int btn) {
			if (btn == 0 && in(mx, my, x, y, w, 28)) { dragging = true; apply(mx); return true; }
			return false;
		}
		@Override public void drag(double mx, double my) { if (dragging) apply(mx); }
		@Override public void release() { dragging = false; }
		private void apply(double mx) {
			float t = (float) Math.max(0, Math.min(1, (mx - (x + 10)) / (w - 20)));
			float v = min + (max - min) * t;
			if (integer) v = Math.round(v);
			set.accept(v);
		}
	}

	public static class Cycle<T> extends W {
		private final String label;
		private final T[] values;
		private final Supplier<T> get;
		private final Consumer<T> set;
		private final java.util.function.Function<T, String> name;
		public Cycle(String label, T[] values, java.util.function.Function<T, String> name,
					 Supplier<T> get, Consumer<T> set) {
			this.label = label; this.values = values; this.name = name; this.get = get; this.set = set;
		}
		@Override public void render(DrawContext c, int mx, int my) {
			rrect(c, x, y, w, 28, 6, in(mx, my, x, y, w, 28) ? CARD_HI : CARD);
			text(c, label, x + 10, y + 10, TEXT);
			String s = name.apply(get.get());
			int bw = tr().getWidth(s) + 24;
			rrect(c, x + w - bw - 8, y + 5, bw, 18, 5, TRACK);
			text(c, s, x + w - bw - 8 + 12, y + 10, accent());
		}
		@Override public boolean click(double mx, double my, int btn) {
			if (!in(mx, my, x, y, w, 28) || (btn != 0 && btn != 1)) return false;
			int i = 0;
			for (int k = 0; k < values.length; k++) if (values[k] == get.get()) i = k;
			i = (i + (btn == 0 ? 1 : values.length - 1)) % values.length;
			set.accept(values[i]);
			return true;
		}
	}

	public static class Button extends W {
		private final String label;
		private final Runnable action;
		private final boolean danger;
		public Button(String label, boolean danger, Runnable action) {
			this.label = label; this.danger = danger; this.action = action;
		}
		@Override public void render(DrawContext c, int mx, int my) {
			boolean hover = in(mx, my, x, y, w, 24);
			int base = danger ? 0xFF3A1E22 : CARD;
			rrect(c, x, y, w, 24, 6, hover ? (danger ? 0xFF50262B : CARD_HI) : base);
			int col = danger ? 0xFFFF7A85 : accent();
			text(c, label, x + (w - tr().getWidth(label)) / 2, y + 8, col);
		}
		@Override public int h() { return 28; }
		@Override public boolean click(double mx, double my, int btn) {
			if (btn == 0 && in(mx, my, x, y, w, 24)) { action.run(); return true; }
			return false;
		}
	}

	/** Two or three buttons next to each other. */
	public static class ButtonRow extends W {
		private final Button[] buttons;
		public ButtonRow(Button... buttons) { this.buttons = buttons; }
		@Override public int h() { return 28; }
		private void layout() {
			int gap = 6;
			int bw = (w - gap * (buttons.length - 1)) / buttons.length;
			for (int i = 0; i < buttons.length; i++) {
				buttons[i].x = x + i * (bw + gap);
				buttons[i].y = y;
				buttons[i].w = bw;
			}
		}
		@Override public void render(DrawContext c, int mx, int my) {
			layout();
			for (Button b : buttons) b.render(c, mx, my);
		}
		@Override public boolean click(double mx, double my, int btn) {
			layout();
			for (Button b : buttons) if (b.click(mx, my, btn)) return true;
			return false;
		}
	}

	public static class HueBar extends W {
		private final Supplier<Float> get;
		private final Consumer<Float> set;
		private boolean dragging;
		public HueBar(Supplier<Float> get, Consumer<Float> set) { this.get = get; this.set = set; }
		@Override public int h() { return 36; }
		@Override public void render(DrawContext c, int mx, int my) {
			rrect(c, x, y, w, 32, 6, CARD);
			text(c, "Color", x + 10, y + 5, TEXT);
			int bx = x + 10, bw = w - 20, by = y + 19;
			for (int i = 0; i < bw; i += 2) {
				c.fill(bx + i, by, bx + Math.min(i + 2, bw), by + 8, 0xFF000000 | AuraManager.hsv((float) i / bw, 0.9f, 1f));
			}
			int hx = bx + (int) (bw * (get.get() - Math.floor(get.get())));
			rrect(c, hx - 3, by - 2, 6, 12, 3, WHITE);
			rrect(c, x + w - 30, y + 4, 20, 12, 4, 0xFF000000 | AuraManager.hsv(get.get(), 0.9f, 1f));
		}
		@Override public boolean click(double mx, double my, int btn) {
			if (btn == 0 && in(mx, my, x, y, w, 32)) { dragging = true; apply(mx); return true; }
			return false;
		}
		@Override public void drag(double mx, double my) { if (dragging) apply(mx); }
		@Override public void release() { dragging = false; }
		private void apply(double mx) {
			set.accept((float) Math.max(0, Math.min(0.999, (mx - (x + 10)) / (w - 20))));
		}
	}

	/** Row of accent colour swatches. */
	public static class Swatches extends W {
		private static final int[] COLORS = {0xFFFFA64D, 0xFFFF5C7A, 0xFFB46CFF, 0xFF4D9DFF, 0xFF3DDC97, 0xFFF2D14B, 0xFFFFFFFF};
		@Override public int h() { return 36; }
		@Override public void render(DrawContext c, int mx, int my) {
			rrect(c, x, y, w, 32, 6, CARD);
			text(c, "Menu accent color", x + 10, y + 5, TEXT);
			for (int i = 0; i < COLORS.length; i++) {
				int sx = x + w - 10 - (COLORS.length - i) * 20 + 4;
				boolean sel = Config.I.accent == COLORS[i];
				if (sel) rrect(c, sx - 2, y + 15, 16, 16, 8, WHITE);
				rrect(c, sx, y + 17, 12, 12, 6, COLORS[i]);
			}
		}
		@Override public boolean click(double mx, double my, int btn) {
			if (btn != 0 || !in(mx, my, x, y, w, 32)) return false;
			for (int i = 0; i < COLORS.length; i++) {
				int sx = x + w - 10 - (COLORS.length - i) * 20 + 4;
				if (in(mx, my, sx - 3, y + 14, 18, 18)) { Config.I.accent = COLORS[i]; return true; }
			}
			return false;
		}
	}

	public static class TextInput extends W {
		private final String label;
		private final Supplier<String> get;
		private final Consumer<String> commit;
		private final int max;
		private final boolean usernameOnly;
		private boolean focused;
		private String buf = "";
		public TextInput(String label, int max, boolean usernameOnly, Supplier<String> get, Consumer<String> commit) {
			this.label = label; this.max = max; this.usernameOnly = usernameOnly; this.get = get; this.commit = commit;
		}
		@Override public void render(DrawContext c, int mx, int my) {
			rrect(c, x, y, w, 28, 6, CARD);
			text(c, label, x + 10, y + 10, TEXT);
			int bw = Math.min(150, w / 2);
			int bx = x + w - bw - 8;
			rrect(c, bx, y + 4, bw, 20, 5, focused ? alpha(accent(), 1f) : TRACK);
			rrect(c, bx + 1, y + 5, bw - 2, 18, 4, 0xFF14151A);
			String s = focused ? buf : get.get();
			String shown = s;
			while (tr().getWidth(shown) > bw - 14 && shown.length() > 1) shown = shown.substring(1);
			text(c, shown, bx + 6, y + 10, TEXT);
			if (focused && (System.currentTimeMillis() / 500) % 2 == 0) {
				int cx = bx + 6 + tr().getWidth(shown);
				c.fill(cx, y + 8, cx + 1, y + 20, accent());
			}
		}
		@Override public boolean click(double mx, double my, int btn) {
			if (btn == 0 && in(mx, my, x, y, w, 28)) {
				if (!focused) { focused = true; buf = get.get(); }
				return true;
			}
			return false;
		}
		@Override public boolean key(int key) {
			if (!focused) return false;
			if (key == 259 && !buf.isEmpty()) buf = buf.substring(0, buf.length() - 1);   // backspace
			else if (key == 257 || key == 335 || key == 256) blur();                      // enter / esc
			return true;
		}
		@Override public boolean typed(String s) {
			if (!focused) return false;
			for (char ch : s.toCharArray()) {
				boolean ok = usernameOnly ? (Character.isLetterOrDigit(ch) && ch < 128) || ch == '_' : ch >= 32 && ch < 127;
				if (ok && buf.length() < max) buf += ch;
			}
			return true;
		}
		@Override public void blur() {
			if (focused) {
				focused = false;
				commit.accept(buf);
			}
		}
	}
}
