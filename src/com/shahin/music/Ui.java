package com.shahin.music;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.graphics.RadialGradient;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.LayerDrawable;
import android.view.View;
import android.widget.TextView;

public class Ui {
    // Dynamic palette (dark default, matching reference; light mode swaps these)
    public static int BG = 0xFF0A0C11, CARD = 0xFF191C23, CARD2 = 0xFF1D212B,
            BAR = 0xFF171B24, TEXT = 0xFFF2F4F8, MUTED = 0xFF9AA1B1,
            FAINT = 0xFF6E7585, PILL = 0xFF39415A, ACCENT = 0xFFAEC6FF,
            ON_ACCENT = 0xFF10131B, EYEBROW = 0xFFC9A8D8;
    public static boolean LIGHT = false;
    /** v7 colour variants (only four): 4 Liquid Glass Light (default),
     *  5 Liquid Glass Dark, 6 Midnight Violet, 7 Ocean Blue.
     *  TEXT/MUTED sit on dark glass; HEAD/HEAD_MUTED sit on background. */
    public static int MODE = 4;
    public static int HEAD = 0xFF14161C, HEAD_MUTED = 0xFF5B6270;
    public static boolean liquid() { return MODE >= 4; }
    public static final int[] RIM_TINTS = {0xFF3E8BFF, 0xFFFF5F8F, 0xFF2ED573,
            0xFF9B5CFF, 0xFFFF9A3D, 0xFF22C3D6};
    public static int rimTint(int seed) {
        return RIM_TINTS[Math.abs(seed) % RIM_TINTS.length];
    }
    public static int PINK = 0xFFD7F651;
    public static int GLASS = 0x2EFFFFFF, GLASS_STRONG = 0x3DFFFFFF,
            GLASS_BORDER = 0x40FFFFFF, SHADOW = 0xFF000000;
    public static int[] preset() { return PRESETS[presetIndex]; }
    public static int gradA() { return liquid() ? 0xFFFF4D8D : MODE == 3 ? 0xFF7B2CBF : MODE == 0 ? 0xFF0E7A4C : PRESETS[presetIndex][2]; }
    public static int gradB() { return liquid() ? 0xFF4D9FFF : MODE == 3 ? 0xFFD7F651 : MODE == 0 ? 0xFF35C48D : PRESETS[presetIndex][3]; }
    // Presets: name, accentDark, accentLight, gradientA, gradientB, cardTintDark, cardTintLight
    public static final String[] PRESET_NAMES =
            {"Midnight Violet", "Ocean", "Sunset", "Forest", "Rose", "Gold"};
    public static final int[][] PRESETS = {
            {0xFFB7A6FF, 0xFF6D4BD8, 0xFF4B2E83, 0xFF8B5CF6, 0xFF1B1A26, 0xFFF0EBFF},
            {0xFF8FD0FF, 0xFF1477C9, 0xFF0B3D66, 0xFF2196D8, 0xFF161E28, 0xFFE8F4FD},
            {0xFFFFB59A, 0xFFD85D2A, 0xFF7A2E14, 0xFFFF7A45, 0xFF261B17, 0xFFFFF0E8},
            {0xFF9FE8C8, 0xFF12805C, 0xFF0C4A34, 0xFF1FA97A, 0xFF16211C, 0xFFE8F7F0},
            {0xFFF2B8D8, 0xFFC2437F, 0xFF6E2347, 0xFFE85D9E, 0xFF261A21, 0xFFFDEEF5},
            {0xFFFFD98A, 0xFFB07E10, 0xFF6B4E08, 0xFFD9A62E, 0xFF242017, 0xFFFFF6E0},
    };
    public static int presetIndex = 0;
    public static void applyTheme(boolean light, int preset) {
        applyMode(light ? 1 : 2, preset);
    }
    public static void applyMode(int mode, int preset) {
        // Migrate older stored modes to the nearest v7 variant.
        if (mode < 4) mode = (mode == 0 || mode == 1) ? 4 : 5;
        MODE = Math.max(4, Math.min(mode, 7));
        LIGHT = MODE == 4;
        presetIndex = Math.max(0, Math.min(preset, PRESETS.length - 1));
        int[] pr = PRESETS[presetIndex];
        if (MODE == 4) {
            // v6 Liquid Glass: light grey studio background, thick dark
            // glass components with colour-refracting rims.
            BG = 0xFFECEEF3; CARD = 0xFF171922; CARD2 = 0xFF1F222E; BAR = 0xFF171922;
            TEXT = 0xFFFFFFFF; MUTED = 0xFFB9BECB; FAINT = 0xFF8A91A3;
            HEAD = 0xFF14161C; HEAD_MUTED = 0xFF5B6270;
            PILL = 0xFF6D5DF6; ACCENT = 0xFF6D5DF6; ON_ACCENT = 0xFFFFFFFF;
            EYEBROW = 0xFF6D5DF6; PINK = 0xFFFF4D8D;
            GLASS = 0xFF171922; GLASS_STRONG = 0xFF1D2029; GLASS_BORDER = 0x66FFFFFF;
        } else if (MODE == 5) {
            // Liquid Glass Dark: same glass on near-black navy.
            BG = 0xFF07080D; CARD = 0xFF171922; CARD2 = 0xFF1F222E; BAR = 0xFF14161F;
            TEXT = 0xFFFFFFFF; MUTED = 0xFFB9BECB; FAINT = 0xFF8A91A3;
            HEAD = 0xFFFFFFFF; HEAD_MUTED = 0xFFB9BECB;
            PILL = 0xFF6D5DF6; ACCENT = 0xFF8B7CFF; ON_ACCENT = 0xFFFFFFFF;
            EYEBROW = 0xFFB7A6FF; PINK = 0xFFFF6FA5;
            GLASS = 0xFF171922; GLASS_STRONG = 0xFF1D2029; GLASS_BORDER = 0x4DFFFFFF;
        } else if (MODE == 6) {
            // Midnight Violet: deep violet-navy, pink/violet glass accents.
            BG = 0xFF0D0718; CARD = 0xFF1C1230; CARD2 = 0xFF261A40; BAR = 0xFF170E2A;
            TEXT = 0xFFFFFFFF; MUTED = 0xFFC4B8E8; FAINT = 0xFF9387BC;
            HEAD = 0xFFFFFFFF; HEAD_MUTED = 0xFFC4B8E8;
            PILL = 0xFF8B5CF6; ACCENT = 0xFFA78BFA; ON_ACCENT = 0xFFFFFFFF;
            EYEBROW = 0xFFC4B5FD; PINK = 0xFFFF6FA5;
            GLASS = 0xFF1C1230; GLASS_STRONG = 0xFF261A40; GLASS_BORDER = 0x59FFFFFF;
        } else if (MODE == 7) {
            // Ocean Blue: deep sea navy, cyan/blue glass accents.
            BG = 0xFF04121F; CARD = 0xFF0A2236; CARD2 = 0xFF0F2E47; BAR = 0xFF081C2E;
            TEXT = 0xFFFFFFFF; MUTED = 0xFFA9CCE8; FAINT = 0xFF7296B5;
            HEAD = 0xFFFFFFFF; HEAD_MUTED = 0xFFA9CCE8;
            PILL = 0xFF2196D8; ACCENT = 0xFF4DC3FF; ON_ACCENT = 0xFFFFFFFF;
            EYEBROW = 0xFF7DD3FC; PINK = 0xFF38E1FF;
            GLASS = 0xFF0A2236; GLASS_STRONG = 0xFF0F2E47; GLASS_BORDER = 0x59FFFFFF;
        } else if (MODE == 3) {
            // Dark black + lime, cloned from the v5 reference: near-black
            // base, aurora glows (in AmbientBg), lime accent, dark glass.
            BG = 0xFF070708; CARD = 0xFF17171C; CARD2 = 0xFF1F1F26; BAR = 0xE61B1B21;
            TEXT = 0xFFFFFFFF; MUTED = 0xFFA9A9B5; FAINT = 0xFF7A7A87;
            PILL = 0xFF26262F; ACCENT = 0xFFD7F651; ON_ACCENT = 0xFF161C05;
            EYEBROW = 0xFFD7F651; PINK = 0xFFD7F651;
            GLASS = 0x1FFFFFFF; GLASS_STRONG = 0x2EFFFFFF; GLASS_BORDER = 0x2EFFFFFF;
        } else if (MODE == 0) {
            // Mint soft glass, cloned from the v4 reference: pale mint to
            // teal gradient, translucent pale cards, dark green text.
            BG = 0xFFA9E8C8; CARD = 0x66FFFFFF; CARD2 = 0x4DFFFFFF; BAR = 0x73FFFFFF;
            TEXT = 0xFF0D4A2E; MUTED = 0xFF2F6B4C; FAINT = 0xFF5E9378;
            PILL = 0xFF1FA36B; ACCENT = 0xFF149A63; ON_ACCENT = 0xFFFFFFFF;
            EYEBROW = 0xFF0E7A4C; PINK = 0xFF149A63;
            GLASS = 0x59FFFFFF; GLASS_STRONG = 0x8CFFFFFF; GLASS_BORDER = 0xCCFFFFFF;
        } else if (MODE == 1) {
            ACCENT = pr[1]; ON_ACCENT = 0xFFFFFFFF; PINK = 0xFFD81B60;
            BG = 0xFFF4F6FA; CARD = pr[5]; CARD2 = 0xFFECEEF3; BAR = 0xF2FFFFFF;
            TEXT = 0xFF14161C; MUTED = 0xFF5B6270; FAINT = 0xFF8A91A0;
            PILL = 0xFFE1E6F5; EYEBROW = pr[1];
            GLASS = 0xB8FFFFFF; GLASS_STRONG = 0xE6FFFFFF; GLASS_BORDER = 0x59FFFFFF;
        } else {
            ACCENT = pr[0]; ON_ACCENT = 0xFF10131B; PINK = 0xFFF2B8D8;
            BG = 0xFF080A10; CARD = pr[4]; CARD2 = 0xFF1A1E29; BAR = 0xE6141824;
            TEXT = 0xFFF2F4F8; MUTED = 0xFF9AA1B1; FAINT = 0xFF6E7585;
            PILL = 0xFF39415A; EYEBROW = 0xFFC9A8D8;
            GLASS = 0x24FFFFFF; GLASS_STRONG = 0x33FFFFFF; GLASS_BORDER = 0x38FFFFFF;
        }
        if (!liquid()) { HEAD = TEXT; HEAD_MUTED = MUTED; }
    }

    public static int dp(Context c, float v) {
        return Math.round(v * c.getResources().getDisplayMetrics().density);
    }
    public static GradientDrawable round(int color, float radiusDp, Context c) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color); g.setCornerRadius(dp(c, radiusDp));
        return g;
    }
    public static GradientDrawable roundStroke(int color, int stroke, float radiusDp, Context c) {
        GradientDrawable g = round(color, radiusDp, c);
        g.setStroke(dp(c, 1), stroke); return g;
    }

    /** TRUE Liquid Glass 3D material (v6 reference): thick glossy glass
     *  capsule/card — dark glass core, thick transparent colour-refracting
     *  rim, white specular streak on the top edge, inner sheen, coloured
     *  refraction band along the bottom, soft coloured under-glow shadow.
     *  Pressed state deepens the glow and lightens the core. */
    public static class LiquidGlass extends Drawable {
        private final float radiusPx, density;
        private final int tint, coreTop, coreBottom;
        private final boolean oval, frameOnly;
        private boolean pressed = false;
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        public LiquidGlass(Context c, float radiusDp, int tint, int coreTop,
                           int coreBottom, boolean oval, boolean frameOnly) {
            this.density = c.getResources().getDisplayMetrics().density;
            this.radiusPx = radiusDp * density;
            this.tint = tint; this.coreTop = coreTop; this.coreBottom = coreBottom;
            this.oval = oval; this.frameOnly = frameOnly;
        }
        @Override public boolean isStateful() { return true; }
        @Override protected boolean onStateChange(int[] state) {
            boolean p = false;
            for (int st : state) if (st == android.R.attr.state_pressed) p = true;
            if (p != pressed) { pressed = p; invalidateSelf(); return true; }
            return false;
        }
        static int lighten(int color, float f) {
            return Color.rgb(
                    Math.min(255, (int) (Color.red(color) + (255 - Color.red(color)) * f)),
                    Math.min(255, (int) (Color.green(color) + (255 - Color.green(color)) * f)),
                    Math.min(255, (int) (Color.blue(color) + (255 - Color.blue(color)) * f)));
        }
        static int darken(int color, float f) {
            return Color.rgb((int) (Color.red(color) * (1 - f)),
                    (int) (Color.green(color) * (1 - f)),
                    (int) (Color.blue(color) * (1 - f)));
        }
        @Override public void draw(Canvas cv) {
            android.graphics.Rect b = getBounds();
            float glow = 7f * density;
            RectF outer = new RectF(b.left + glow * 0.55f, b.top + glow * 0.30f,
                    b.right - glow * 0.55f, b.bottom - glow * 0.95f);
            if (outer.width() <= 4 || outer.height() <= 4) return;
            float r = oval ? Math.min(outer.width(), outer.height()) / 2f
                    : Math.min(radiusPx, Math.min(outer.width(), outer.height()) / 2f);
            Path outerPath = new Path();
            outerPath.addRoundRect(outer, r, r, Path.Direction.CW);
            // coloured under-glow shadow cast below the glass
            paint.setStyle(Paint.Style.FILL);
            paint.setShader(null);
            paint.setColor(withAlpha(tint, pressed ? 78 : 52));
            paint.setShadowLayer(11f * density, 0, 6f * density,
                    withAlpha(tint, pressed ? 130 : 96));
            cv.drawPath(outerPath, paint);
            paint.clearShadowLayer();
            // dark glass core
            float rim = Math.max(2.8f * density, Math.min(6f * density, outer.height() * 0.09f));
            RectF core = new RectF(outer.left + rim * 0.55f, outer.top + rim * 0.55f,
                    outer.right - rim * 0.55f, outer.bottom - rim * 0.55f);
            float cr = Math.max(0, r - rim * 0.55f);
            Path corePath = new Path();
            corePath.addRoundRect(core, cr, cr, Path.Direction.CW);
            if (!frameOnly) {
                int top = pressed ? lighten(coreTop, 0.16f) : coreTop;
                int bottom = pressed ? lighten(coreBottom, 0.10f) : coreBottom;
                paint.setShader(new LinearGradient(core.left, core.top, core.right, core.bottom,
                        new int[]{top, darken(top, 0.25f), bottom},
                        new float[]{0f, 0.45f, 1f}, Shader.TileMode.CLAMP));
                cv.drawPath(corePath, paint);
                paint.setShader(null);
                cv.save();
                cv.clipPath(corePath);
                // coloured refraction pooling along the bottom inner edge
                float bandH = core.height() * 0.34f;
                paint.setShader(new LinearGradient(0, core.bottom - bandH, 0, core.bottom,
                        withAlpha(tint, 0), withAlpha(tint, pressed ? 118 : 88),
                        Shader.TileMode.CLAMP));
                cv.drawRect(core.left, core.bottom - bandH, core.right, core.bottom, paint);
                // side refraction hints
                paint.setShader(new LinearGradient(core.left, 0, core.left + core.width() * 0.30f, 0,
                        withAlpha(lighten(tint, 0.35f), 36), withAlpha(tint, 0),
                        Shader.TileMode.CLAMP));
                cv.drawRect(core.left, core.top, core.left + core.width() * 0.30f, core.bottom, paint);
                paint.setShader(new LinearGradient(core.right, 0, core.right - core.width() * 0.30f, 0,
                        withAlpha(lighten(tint, 0.20f), 30), withAlpha(tint, 0),
                        Shader.TileMode.CLAMP));
                cv.drawRect(core.right - core.width() * 0.30f, core.top, core.right, core.bottom, paint);
                // inner top sheen
                float sheenH = core.height() * 0.40f;
                paint.setShader(new LinearGradient(0, core.top, 0, core.top + sheenH,
                        withAlpha(0xFFFFFFFF, pressed ? 44 : 28), withAlpha(0xFFFFFFFF, 0),
                        Shader.TileMode.CLAMP));
                cv.drawRect(core.left, core.top, core.right, core.top + sheenH, paint);
                paint.setShader(null);
                cv.restore();
            }
            // thick colour-refracting rim
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(rim);
            RectF rimRect = new RectF(outer.left + rim / 2f, outer.top + rim / 2f,
                    outer.right - rim / 2f, outer.bottom - rim / 2f);
            float rr = Math.max(0, r - rim / 2f);
            paint.setShader(new LinearGradient(rimRect.left, rimRect.top, rimRect.right, rimRect.bottom,
                    new int[]{withAlpha(0xFFFFFFFF, 175), withAlpha(lighten(tint, 0.45f), 165),
                            withAlpha(tint, 185), withAlpha(darken(tint, 0.30f), 170),
                            withAlpha(lighten(tint, 0.30f), 150)},
                    new float[]{0f, 0.28f, 0.55f, 0.82f, 1f}, Shader.TileMode.CLAMP));
            cv.drawRoundRect(rimRect, rr, rr, paint);
            paint.setShader(null);
            // hairline inner edge
            paint.setStrokeWidth(Math.max(1f, density * 0.8f));
            paint.setColor(withAlpha(0xFFFFFFFF, 70));
            RectF inner = new RectF(core.left + rim * 0.35f, core.top + rim * 0.35f,
                    core.right - rim * 0.35f, core.bottom - rim * 0.35f);
            cv.drawRoundRect(inner, Math.max(0, cr - rim * 0.35f),
                    Math.max(0, cr - rim * 0.35f), paint);
            // white specular streak along the top edge
            paint.setStyle(Paint.Style.FILL);
            float sx = outer.left + outer.width() * 0.18f;
            float sw = outer.width() * 0.52f;
            float sy = outer.top + rim * 0.30f;
            float sh = Math.max(1.6f * density, outer.height() * 0.030f);
            paint.setShader(new LinearGradient(sx, 0, sx + sw, 0,
                    new int[]{withAlpha(0xFFFFFFFF, 0), withAlpha(0xFFFFFFFF, pressed ? 205 : 165),
                            withAlpha(0xFFFFFFFF, 0)},
                    new float[]{0f, 0.45f, 1f}, Shader.TileMode.CLAMP));
            cv.drawRoundRect(new RectF(sx, sy, sx + sw, sy + sh), sh / 2f, sh / 2f, paint);
            paint.setShader(null);
        }
        @Override public void setAlpha(int alpha) { paint.setAlpha(alpha); }
        @Override public void setColorFilter(android.graphics.ColorFilter cf) {
            paint.setColorFilter(cf);
        }
        @Override public int getOpacity() { return android.graphics.PixelFormat.TRANSLUCENT; }
    }
    /** Dark liquid-glass surface with a chosen rim tint. */
    public static Drawable liquidGlass(Context c, float radiusDp, int tint) {
        return new LiquidGlass(c, radiusDp, tint, 0xFF171922, 0xFF05060A, false, false);
    }
    public static Drawable liquidGlassOval(Context c, int tint) {
        return new LiquidGlass(c, 999, tint, 0xFF171922, 0xFF05060A, true, false);
    }
    /** Coloured liquid glass (selected chips, accent buttons). */
    public static Drawable liquidGlassColor(Context c, float radiusDp, int color, boolean oval) {
        // Dark glass core; colour lives in rim/refraction, not a solid fill.
        return new LiquidGlass(c, radiusDp, color,
                LiquidGlass.darken(color, 0.58f),
                LiquidGlass.darken(color, 0.82f), oval, false);
    }
    /** Rim + specular + glow only, transparent core (over artwork). */
    public static Drawable glassFrame(Context c, float radiusDp, int tint) {
        return new LiquidGlass(c, radiusDp, tint, 0, 0, false, true);
    }
    /** Liquid-glass surface: translucent gradient fill, bright top edge,
     *  hairline border. Layered over the ambient background it reads as
     *  frosted glass with 3D depth. */
    public static Drawable glass(Context c, float radiusDp) {
        return glass(c, radiusDp, false);
    }
    public static Drawable glass(Context c, float radiusDp, boolean strong) {
        if (liquid()) return liquidGlass(c, radiusDp,
                strong ? 0xFF9B5CFF : 0xFF3E8BFF);
        int top = strong ? GLASS_STRONG : GLASS;
        int bottom = withAlpha(MODE == 0 ? 0xFF7FD8AE : ACCENT, MODE == 0 ? 72 : LIGHT ? 26 : 20);
        GradientDrawable fill = new GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{top, withAlpha(0xFFFFFFFF, MODE == 0 ? 56 : LIGHT ? 90 : 10), bottom});
        fill.setCornerRadius(dp(c, radiusDp));
        fill.setStroke(Math.max(1, dp(c, 1)), GLASS_BORDER);
        GradientDrawable sheen = new GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{withAlpha(0xFFFFFFFF, MODE == 0 ? 150 : LIGHT ? 120 : 46),
                          withAlpha(0xFFFFFFFF, 0)});
        sheen.setCornerRadius(dp(c, radiusDp));
        LayerDrawable layers = new LayerDrawable(new Drawable[]{fill, sheen});
        layers.setLayerInset(1, dp(c, 1), dp(c, 1), dp(c, 1), dp(c, 14));
        return layers;
    }
    /** Glass chip tinted with a colour (circles, icon boxes). */
    public static Drawable glassTint(Context c, float radiusDp, int tint, boolean oval) {
        if (liquid()) return liquidGlassColor(c, radiusDp, tint, oval);
        GradientDrawable g = new GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                new int[]{withAlpha(tint, LIGHT ? 210 : 235), withAlpha(tint, LIGHT ? 165 : 190)});
        if (oval) g.setShape(GradientDrawable.OVAL);
        else g.setCornerRadius(dp(c, radiusDp));
        g.setStroke(Math.max(1, dp(c, 1)), withAlpha(0xFFFFFFFF, MODE == 0 ? 170 : LIGHT ? 90 : 56));
        return g;
    }
    /** Accent gradient pill/button with glass edge. */
    public static Drawable accentGlass(Context c, float radiusDp) {
        if (liquid()) return new LiquidGlass(c, radiusDp, 0xFFFF4D8D,
                0xFF2A1B4E, 0xFF0D0820, false, false);
        GradientDrawable g = new GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                new int[]{gradB(), ACCENT});
        g.setCornerRadius(dp(c, radiusDp));
        g.setStroke(Math.max(1, dp(c, 1)), withAlpha(0xFFFFFFFF, 80));
        return g;
    }
    public static void elevate(View v, float dpElevation) {
        v.setElevation(dp(v.getContext(), dpElevation));
        v.setOutlineProvider(android.view.ViewOutlineProvider.BACKGROUND);
        v.setClipToOutline(false);
    }
    public static TextView text(Context c, String s, float sp, int color, boolean bold) {
        TextView t = new TextView(c);
        t.setText(s); t.setTextSize(sp); t.setTextColor(color);
        t.setTypeface(Typeface.create("sans", bold ? Typeface.BOLD : Typeface.NORMAL));
        t.setIncludeFontPadding(false);
        return t;
    }
    public static int withAlpha(int color, int alpha) {
        return Color.argb(alpha, Color.red(color), Color.green(color), Color.blue(color));
    }

    /** Large gradient mix card art: clock / rings / vinyl / orbit variants. */
    public static class MixArt extends View {
        public int c1, c2, accent, variant;
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        public MixArt(Context c, int c1, int c2, int accent, int variant) {
            super(c); this.c1 = c1; this.c2 = c2; this.accent = accent; this.variant = variant;
        }
        @Override protected void onDraw(Canvas cv) {
            float w = getWidth(), h = getHeight();
            float r = Ui.dp(getContext(), 26);
            Path clip = new Path();
            clip.addRoundRect(new RectF(0, 0, w, h), r, r, Path.Direction.CW);
            cv.clipPath(clip);
            paint.setStyle(Paint.Style.FILL);
            paint.setShader(new LinearGradient(0, 0, w, h, c1, c2, Shader.TileMode.CLAMP));
            cv.drawRect(0, 0, w, h, paint);
            paint.setShader(null);
            float cx = w * 0.78f, cy = h * 0.36f;
            if (variant == 0) { // clock moon
                paint.setColor(withAlpha(accent, 235));
                cv.drawCircle(cx, cy, w * 0.30f, paint);
                paint.setColor(withAlpha(0xFF000000, 60));
                for (int i = 0; i < 8; i++) {
                    double a = i * Math.PI / 4;
                    cv.drawCircle(cx + (float) Math.cos(a) * w * 0.24f,
                            cy + (float) Math.sin(a) * w * 0.24f, 3.2f, paint);
                }
                paint.setColor(0xFF2A2A30); paint.setStyle(Paint.Style.STROKE);
                paint.setStrokeWidth(4f); paint.setStrokeCap(Paint.Cap.ROUND);
                cv.drawLine(cx, cy, cx - w * 0.20f, cy + 4, paint);
                cv.drawLine(cx, cy, cx + 3, cy - w * 0.17f, paint);
                paint.setStyle(Paint.Style.FILL);
                cv.drawCircle(cx, cy, 5f, paint);
            } else if (variant == 1) { // rings + orb
                paint.setStyle(Paint.Style.STROKE); paint.setStrokeWidth(2f);
                for (int i = 1; i <= 4; i++) {
                    paint.setColor(withAlpha(accent, 70));
                    cv.drawCircle(cx, cy, w * 0.16f * i, paint);
                }
                paint.setStyle(Paint.Style.FILL);
                paint.setShader(new android.graphics.RadialGradient(cx - 14, cy - 14, w * 0.22f,
                        0xFFFFFFFF, accent, Shader.TileMode.CLAMP));
                cv.drawCircle(cx, cy, w * 0.20f, paint);
                paint.setShader(null);
            } else if (variant == 2) { // vinyl
                paint.setColor(withAlpha(accent, 220));
                cv.drawCircle(cx, cy, w * 0.34f, paint);
                paint.setStyle(Paint.Style.STROKE); paint.setStrokeWidth(1.6f);
                for (int i = 1; i <= 5; i++) {
                    paint.setColor(withAlpha(0xFF000000, 45));
                    cv.drawCircle(cx, cy, w * 0.34f - i * w * 0.045f, paint);
                }
                paint.setStyle(Paint.Style.FILL); paint.setColor(0xFF14161C);
                cv.drawCircle(cx, cy, w * 0.11f, paint);
                paint.setColor(0xFFFFFFFF);
                cv.drawCircle(cx, cy, 4f, paint);
            } else { // orbit scribble
                paint.setStyle(Paint.Style.STROKE); paint.setStrokeWidth(3.4f);
                paint.setColor(withAlpha(accent, 230));
                paint.setShadowLayer(14f, 0, 0, accent);
                for (int i = 0; i < 3; i++) {
                    cv.save(); cv.translate(cx, cy); cv.rotate(i * 55f);
                    cv.drawOval(new RectF(-w * 0.34f, -w * 0.15f, w * 0.34f, w * 0.15f), paint);
                    cv.restore();
                }
                paint.clearShadowLayer();
                paint.setStyle(Paint.Style.FILL);
                cv.drawCircle(cx, cy, 5f, paint);
            }
        }
    }

    /** Placeholder disc art when a song/album has no embedded artwork. */
    public static class DiscArt extends View {
        public boolean artist;
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        public DiscArt(Context c, boolean artist) { super(c); this.artist = artist; }
        @Override protected void onDraw(Canvas cv) {
            float w = getWidth(), h = getHeight(), cx = w / 2f, cy = h / 2f;
            paint.setStyle(Paint.Style.FILL);
            paint.setShader(new LinearGradient(0, 0, w, h,
                    liquid() ? 0xFF4B2E83 : MODE == 3 ? 0xFF3A1C5C : MODE == 0 ? 0xFF8FE3BC : withAlpha(CARD2, LIGHT ? 235 : 215),
                    liquid() ? 0xFF14102E : MODE == 3 ? 0xFF17101F : MODE == 0 ? 0xFF4FC98F : withAlpha(CARD2, LIGHT ? 235 : 215),
                    Shader.TileMode.CLAMP));
            if (artist) cv.drawCircle(cx, cy, Math.min(w, h) / 2f, paint);
            else {
                float r = Ui.dp(getContext(), 18);
                cv.drawRoundRect(new RectF(0, 0, w, h), r, r, paint);
            }
            paint.setShader(null);
            float u = Math.min(w, h) / 24f;
            if (artist) {
                paint.setColor(LIGHT ? 0xFFB9BFCB : 0xFF4A4F5C);
                cv.drawCircle(cx - 2*u, cy - 3*u, 4*u, paint);
                Path p = new Path();
                p.moveTo(cx - 9*u, cy + 8*u);
                p.arcTo(new RectF(cx - 9*u, cy - 1*u, cx + 5*u, cy + 13*u), 180, 180);
                p.close(); cv.drawPath(p, paint);
                cv.drawRect(cx + 6*u, cy - 2*u, cx + 8*u, cy + 5*u, paint);
                cv.drawOval(new RectF(cx + 1*u, cy + 3*u, cx + 7*u, cy + 8*u), paint);
            } else {
                paint.setColor(MODE == 0 || liquid() ? 0xF2FFFFFF : LIGHT ? 0xFFC9CEDA : 0xFF8B93A8);
                cv.drawRect(cx + 2*u, cy - 8*u, cx + 4.2f*u, cy + 3.4f*u, paint);
                Path np2 = new Path();
                np2.moveTo(cx + 2*u, cy - 8*u); np2.lineTo(cx + 8.6f*u, cy - 6.2f*u);
                np2.lineTo(cx + 8.6f*u, cy - 3.2f*u); np2.lineTo(cx + 2*u, cy - 5*u); np2.close();
                cv.drawPath(np2, paint);
                cv.drawOval(new RectF(cx - 5.6f*u, cy + 1.4f*u, cx + 3*u, cy + 7.4f*u), paint);
            }
        }
    }

    /** Ambient gradient background: deep base, soft theme-colour glows,
     *  diagonal glass sheen. Sits behind every screen. */
    public static class AmbientBg extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        public AmbientBg(Context c) { super(c); }
        @Override protected void onDraw(Canvas cv) {
            float w = getWidth(), h = getHeight();
            paint.setStyle(Paint.Style.FILL);
            if (MODE == 4) {
                // Light grey studio backdrop, soft radial light, vignette.
                paint.setShader(new RadialGradient(w * 0.5f, h * 0.34f,
                        Math.max(w, h) * 0.95f,
                        new int[]{0xFFF7F8FA, 0xFFECEEF3, 0xFFD9DDE6},
                        new float[]{0f, 0.55f, 1f}, Shader.TileMode.CLAMP));
                cv.drawRect(0, 0, w, h, paint);
                blob(cv, w * 0.05f, h * 1.02f, w * 0.80f, 0xFFFFB3D1, 52);
                blob(cv, w * 1.02f, h * 0.96f, w * 0.80f, 0xFFA8CCFF, 52);
                blob(cv, w * 0.95f, h * -0.04f, w * 0.65f, 0xFFD6C8FF, 44);
            } else if (MODE == 5) {
                paint.setShader(new LinearGradient(0, 0, w * 0.25f, h,
                        new int[]{0xFF0D0E1A, 0xFF07080D, 0xFF0B0714},
                        new float[]{0f, 0.5f, 1f}, Shader.TileMode.CLAMP));
                cv.drawRect(0, 0, w, h, paint);
                blob(cv, w * 0.15f, h * -0.05f, w * 0.75f, 0xFF8B3DFF, 105);
                blob(cv, w * 0.85f, h * 0.02f, w * 0.60f, 0xFFFF4D8D, 72);
                blob(cv, w * 0.10f, h * 1.05f, w * 0.85f, 0xFF2B4BD8, 88);
                blob(cv, w * 0.95f, h * 1.02f, w * 0.70f, 0xFF6D5DF6, 76);
            } else if (MODE == 6) {
                paint.setShader(new LinearGradient(0, 0, w * 0.25f, h,
                        new int[]{0xFF1B0F38, 0xFF0D0718, 0xFF160A2A},
                        new float[]{0f, 0.5f, 1f}, Shader.TileMode.CLAMP));
                cv.drawRect(0, 0, w, h, paint);
                blob(cv, w * 0.12f, h * -0.05f, w * 0.80f, 0xFF8B3DFF, 130);
                blob(cv, w * 0.90f, h * 0.04f, w * 0.60f, 0xFFFF4D8D, 84);
                blob(cv, w * 0.08f, h * 1.05f, w * 0.85f, 0xFF5B2BD8, 104);
                blob(cv, w * 0.98f, h * 1.00f, w * 0.68f, 0xFFB83DFF, 80);
            } else if (MODE == 7) {
                paint.setShader(new LinearGradient(0, 0, w * 0.25f, h,
                        new int[]{0xFF082A45, 0xFF04121F, 0xFF06203A},
                        new float[]{0f, 0.5f, 1f}, Shader.TileMode.CLAMP));
                cv.drawRect(0, 0, w, h, paint);
                blob(cv, w * 0.12f, h * -0.05f, w * 0.80f, 0xFF2196D8, 124);
                blob(cv, w * 0.90f, h * 0.04f, w * 0.60f, 0xFF38E1FF, 76);
                blob(cv, w * 0.08f, h * 1.05f, w * 0.85f, 0xFF0B4D8F, 108);
                blob(cv, w * 0.98f, h * 1.00f, w * 0.68f, 0xFF4D9FFF, 84);
            } else if (MODE == 3) {
                // v5 reference: near-black, pink/purple aurora at top,
                // warm orange-pink glow at bottom.
                paint.setShader(new LinearGradient(0, 0, w * 0.25f, h,
                        new int[]{0xFF0B0B10, 0xFF070708, 0xFF0A0709},
                        new float[]{0f, 0.45f, 1f}, Shader.TileMode.CLAMP));
                cv.drawRect(0, 0, w, h, paint);
                blob(cv, w * 0.18f, h * -0.06f, w * 0.78f, 0xFFFF5FB8, 150);
                blob(cv, w * 0.62f, h * -0.10f, w * 0.72f, 0xFF8B3DFF, 135);
                blob(cv, w * 1.05f, h * 0.10f, w * 0.55f, 0xFF4A2BD8, 90);
                blob(cv, w * 0.02f, h * 1.04f, w * 0.85f, 0xFFB83DFF, 105);
                blob(cv, w * 0.72f, h * 1.08f, w * 0.90f, 0xFFFF9A5C, 115);
                blob(cv, w * 1.08f, h * 0.88f, w * 0.60f, 0xFFFFD76B, 70);
            } else if (MODE == 0) {
                // Reference background: pale mint top, soft green middle,
                // deeper teal at the edges, gentle white/green glows.
                paint.setShader(new LinearGradient(0, 0, w * 0.30f, h,
                        new int[]{0xFFD8F6E4, 0xFFAEEBCB, 0xFF8FE0BC, 0xFF7AD6B4},
                        new float[]{0f, 0.38f, 0.72f, 1f}, Shader.TileMode.CLAMP));
                cv.drawRect(0, 0, w, h, paint);
                blob(cv, w * 1.05f, h * -0.04f, w * 0.95f, 0xFF5FD3A5, 110);
                blob(cv, w * -0.12f, h * 0.30f, w * 0.85f, 0xFFFFFFFF, 96);
                blob(cv, w * 1.08f, h * 0.66f, w * 0.85f, 0xFF3EC98F, 92);
                blob(cv, w * 0.05f, h * 1.06f, w * 0.95f, 0xFF2FBF83, 110);
                blob(cv, w * 0.55f, h * 0.45f, w * 0.70f, 0xFFFFFFFF, 52);
            } else {
                paint.setShader(new LinearGradient(0, 0, w * 0.4f, h,
                        LIGHT ? 0xFFF7F8FC : 0xFF0A0C14,
                        LIGHT ? 0xFFEDF0F7 : 0xFF07090F, Shader.TileMode.CLAMP));
                cv.drawRect(0, 0, w, h, paint);
                blob(cv, w * 0.08f, h * 0.02f, w * 0.85f, gradA(), LIGHT ? 52 : 88);
                blob(cv, w * 1.02f, h * 0.42f, w * 0.80f, gradB(), LIGHT ? 40 : 62);
                blob(cv, w * 0.12f, h * 1.02f, w * 0.90f, ACCENT, LIGHT ? 34 : 52);
            }
            paint.setShader(new LinearGradient(0, 0, w, h * 0.55f,
                    withAlpha(0xFFFFFFFF, MODE == 4 ? 40 : MODE == 3 || MODE == 5 ? 22 : MODE == 0 ? 54 : LIGHT ? 60 : 16),
                    withAlpha(0xFFFFFFFF, 0), Shader.TileMode.CLAMP));
            cv.drawRect(0, 0, w, h * 0.55f, paint);
            paint.setShader(null);
        }
        private void blob(Canvas cv, float cx, float cy, float r, int color, int alpha) {
            paint.setShader(new RadialGradient(cx, cy, r,
                    withAlpha(color, alpha), withAlpha(color, 0), Shader.TileMode.CLAMP));
            cv.drawCircle(cx, cy, r, paint);
            paint.setShader(null);
        }
    }

    /** Proper vinyl disc: grooves, light arc, gradient centre label.
     *  Album art (if any) is layered on top by the caller, clipped circle. */
    public static class VinylDisc extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        public VinylDisc(Context c) { super(c); }
        @Override protected void onDraw(Canvas cv) {
            float w = getWidth(), h = getHeight(), cx = w/2f, cy = h/2f;
            float R = Math.min(w, h) / 2f;
            paint.setStyle(Paint.Style.FILL);
            // soft shadow
            paint.setColor(withAlpha(0xFF000000, LIGHT ? 46 : 110));
            cv.drawCircle(cx, cy + R*0.035f, R*0.985f, paint);
            // vinyl body with sheen
            paint.setShader(new LinearGradient(cx-R, cy-R, cx+R, cy+R,
                    LIGHT ? 0xFF2A2E3A : 0xFF1C2029, 0xFF0B0D13, Shader.TileMode.CLAMP));
            cv.drawCircle(cx, cy, R*0.985f, paint);
            paint.setShader(null);
            // grooves
            paint.setStyle(Paint.Style.STROKE);
            for (int i = 0; i < 7; i++) {
                float r = R * (0.90f - i * 0.055f);
                paint.setStrokeWidth(Math.max(1f, R * 0.006f));
                paint.setColor(withAlpha(0xFFD6DEEE, i % 2 == 0 ? 34 : 20));
                cv.drawCircle(cx, cy, r, paint);
            }
            // glass light arcs
            paint.setStrokeWidth(R * 0.045f);
            paint.setStrokeCap(Paint.Cap.ROUND);
            paint.setColor(withAlpha(0xFFFFFFFF, 40));
            cv.drawArc(new RectF(cx-R*0.80f, cy-R*0.80f, cx+R*0.80f, cy+R*0.80f),
                    168, 74, false, paint);
            paint.setColor(withAlpha(0xFFFFFFFF, 22));
            cv.drawArc(new RectF(cx-R*0.80f, cy-R*0.80f, cx+R*0.80f, cy+R*0.80f),
                    352, 62, false, paint);
            // gradient rim
            paint.setStrokeWidth(R * 0.018f);
            paint.setShader(new LinearGradient(cx-R, cy-R, cx+R, cy+R,
                    gradA(), gradB(), Shader.TileMode.CLAMP));
            cv.drawCircle(cx, cy, R*0.972f, paint);
            paint.setShader(null);
            // centre label
            paint.setStyle(Paint.Style.FILL);
            paint.setShader(new LinearGradient(cx-R*0.4f, cy-R*0.4f, cx+R*0.4f, cy+R*0.4f,
                    gradB(), gradA(), Shader.TileMode.CLAMP));
            cv.drawCircle(cx, cy, R*0.40f, paint);
            paint.setShader(new RadialGradient(cx-R*0.14f, cy-R*0.18f, R*0.42f,
                    withAlpha(0xFFFFFFFF, 84), withAlpha(0xFFFFFFFF, 0), Shader.TileMode.CLAMP));
            cv.drawCircle(cx, cy, R*0.40f, paint);
            paint.setShader(null);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(Math.max(1f, R*0.008f));
            paint.setColor(withAlpha(0xFFFFFFFF, 80));
            cv.drawCircle(cx, cy, R*0.40f, paint);
            paint.setStyle(Paint.Style.FILL);
        }
    }

    /** Animated equalizer bars shown while music plays. */
    public static class EqBars extends View {
        public boolean playing = false;
        private float phase = 0f;
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        public EqBars(Context c) { super(c); }
        public void tick() { if (playing) { phase += 0.55f; invalidate(); } }
        @Override protected void onDraw(Canvas cv) {
            float w = getWidth(), h = getHeight();
            int bars = 5;
            float bw = w / (bars * 2 - 1);
            paint.setColor(ACCENT); paint.setStyle(Paint.Style.FILL);
            for (int i = 0; i < bars; i++) {
                float level = playing
                        ? 0.25f + 0.75f * Math.abs((float) Math.sin(phase + i * 1.15f))
                        : 0.22f;
                float bh = h * level;
                float x = i * bw * 2;
                cv.drawRoundRect(new RectF(x, h - bh, x + bw, h), bw / 2, bw / 2, paint);
            }
        }
    }

    /** Waveform seek bar (v4 reference): drawn bars, played part darker
     *  green, drag/tap to seek. */
    public static class Waveform extends View {
        public interface OnSeek { void onSeek(int ms); }
        public OnSeek listener;
        public int duration = 1, progress = 0;
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        public Waveform(Context c) { super(c); setClickable(true); }
        public void setProgress(int pos, int dur) {
            progress = pos; duration = Math.max(1, dur); invalidate();
        }
        @Override public boolean onTouchEvent(android.view.MotionEvent e) {
            if (e.getAction() == android.view.MotionEvent.ACTION_DOWN
                    || e.getAction() == android.view.MotionEvent.ACTION_MOVE
                    || e.getAction() == android.view.MotionEvent.ACTION_UP) {
                float frac = Math.max(0f, Math.min(1f, e.getX() / Math.max(1, getWidth())));
                progress = (int) (frac * duration);
                invalidate();
                if (e.getAction() == android.view.MotionEvent.ACTION_UP && listener != null)
                    listener.onSeek(progress);
                return true;
            }
            return super.onTouchEvent(e);
        }
        @Override protected void onDraw(Canvas cv) {
            float w = getWidth(), h = getHeight(), cy = h / 2f;
            int bars = 56;
            float step = w / bars, bw = Math.max(2.4f, step * 0.52f);
            float frac = Math.max(0f, Math.min(1f, (float) progress / duration));
            paint.setStyle(Paint.Style.FILL);
            for (int i = 0; i < bars; i++) {
                double a = Math.sin(i * 0.55) * 0.45 + Math.sin(i * 0.21 + 1.3) * 0.35
                        + Math.sin(i * 1.7) * 0.20;
                float level = 0.16f + 0.80f * (float) Math.abs(a);
                float bh = h * level;
                float x = i * step + (step - bw) / 2f;
                boolean played = (i + 0.5f) / bars <= frac;
                paint.setColor(played ? (liquid() ? 0xFF6D5DF6 : ACCENT)
                        : withAlpha(MODE == 4 ? 0xFF14161C : MODE >= 2 ? 0xFFFFFFFF : 0xFF0E7A4C,
                                MODE == 4 ? 56 : 64));
                cv.drawRoundRect(new RectF(x, cy - bh / 2f, x + bw, cy + bh / 2f),
                        bw / 2f, bw / 2f, paint);
            }
        }
    }
}
