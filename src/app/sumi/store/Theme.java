package app.sumi.store;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.widget.TextView;

/**
 * Material 3 colour roles, type scale and shape scale. Palettes are generated from a seed
 * colour with tonal steps so the whole app stays coherent in light and dark.
 */
public final class Theme {

    public static final String[] ACCENT_IDS = {"violet", "blue", "green", "orange", "pink", "teal"};
    public static final String[] ACCENT_NAMES = {"紫罗兰", "云蓝", "竹绿", "琥珀", "玫红", "青碧"};
    private static final int[] ACCENT_COLORS = {0xFF6750A4, 0xFF415F91, 0xFF386A20, 0xFF8B5000, 0xFF8E3F63, 0xFF00696D};

    public static boolean expressive = true;
    public static String accentId = "blue";
    public static boolean followSystemDark = true;
    public static boolean forceDark = false;

    private static Theme cached;
    private static long cachedKey = -1;

    public final boolean dark;
    public final int seed;
    public final int primary, onPrimary, primaryContainer, onPrimaryContainer;
    public final int secondary, onSecondary, secondaryContainer, onSecondaryContainer;
    public final int tertiary, onTertiary, tertiaryContainer, onTertiaryContainer;
    public final int surface, onSurface, surfaceVariant, onSurfaceVariant;
    public final int surfaceDim, surfaceBright;
    public final int surfaceContainerLowest, surfaceContainerLow, surfaceContainer,
            surfaceContainerHigh, surfaceContainerHighest;
    public final int outline, outlineVariant;
    public final int error, onError, errorContainer, onErrorContainer;
    public final int inverseSurface, inverseOnSurface, inversePrimary, scrim;

    private Theme(boolean dark, int seed) {
        this.dark = dark;
        this.seed = seed;
        if (!dark) {
            primary = Core.tone(seed, 0.42f);
            onPrimary = 0xFFFFFFFF;
            primaryContainer = Core.tone(seed, 0.90f);
            onPrimaryContainer = Core.tone(seed, 0.24f);
            secondary = Core.mix(Core.tone(seed, 0.40f), 0xFF5C5D72, 0.55f);
            onSecondary = 0xFFFFFFFF;
            secondaryContainer = Core.mix(Core.tone(seed, 0.92f), 0xFFE2DFF9, 0.45f);
            onSecondaryContainer = Core.mix(Core.tone(seed, 0.26f), 0xFF1D1A32, 0.5f);
            tertiary = Core.mix(Core.tone(seed, 0.45f), 0xFF7D5260, 0.6f);
            onTertiary = 0xFFFFFFFF;
            tertiaryContainer = Core.mix(Core.tone(seed, 0.92f), 0xFFFFD8E4, 0.5f);
            onTertiaryContainer = Core.mix(Core.tone(seed, 0.28f), 0xFF5D1137, 0.5f);
            surface = Core.tone(seed, 0.985f);
            onSurface = Core.mix(Core.tone(seed, 0.12f), 0xFF1B1B1F, 0.6f);
            surfaceVariant = Core.tone(seed, 0.88f);
            onSurfaceVariant = Core.mix(Core.tone(seed, 0.30f), 0xFF46464F, 0.65f);
            surfaceDim = Core.tone(seed, 0.87f);
            surfaceBright = Core.tone(seed, 0.99f);
            surfaceContainerLowest = 0xFFFFFFFF;
            surfaceContainerLow = Core.tone(seed, 0.965f);
            surfaceContainer = Core.tone(seed, 0.945f);
            surfaceContainerHigh = Core.tone(seed, 0.915f);
            surfaceContainerHighest = Core.tone(seed, 0.885f);
            outline = Core.mix(Core.tone(seed, 0.52f), 0xFF767680, 0.6f);
            outlineVariant = Core.tone(seed, 0.82f);
            error = 0xFFBA1A1A;
            onError = 0xFFFFFFFF;
            errorContainer = 0xFFFFDAD6;
            onErrorContainer = 0xFF410002;
            inverseSurface = 0xFF303034;
            inverseOnSurface = 0xFFF3EFF4;
            inversePrimary = Core.tone(seed, 0.80f);
            scrim = 0xFF000000;
        } else {
            primary = Core.tone(seed, 0.80f);
            onPrimary = Core.tone(seed, 0.18f);
            primaryContainer = Core.tone(seed, 0.34f);
            onPrimaryContainer = Core.tone(seed, 0.92f);
            secondary = Core.mix(Core.tone(seed, 0.78f), 0xFFC8C5DD, 0.5f);
            onSecondary = Core.mix(Core.tone(seed, 0.18f), 0xFF302D42, 0.5f);
            secondaryContainer = Core.mix(Core.tone(seed, 0.32f), 0xFF44415A, 0.55f);
            onSecondaryContainer = Core.mix(Core.tone(seed, 0.90f), 0xFFE4DFF9, 0.6f);
            tertiary = Core.mix(Core.tone(seed, 0.82f), 0xFFEFB8C8, 0.55f);
            onTertiary = Core.mix(Core.tone(seed, 0.18f), 0xFF492532, 0.5f);
            tertiaryContainer = Core.mix(Core.tone(seed, 0.34f), 0xFF633B48, 0.55f);
            onTertiaryContainer = Core.mix(Core.tone(seed, 0.90f), 0xFFFFD8E4, 0.6f);
            surface = Core.tone(seed, 0.075f);
            onSurface = Core.mix(Core.tone(seed, 0.92f), 0xFFE5E1E6, 0.6f);
            surfaceVariant = Core.tone(seed, 0.22f);
            onSurfaceVariant = Core.tone(seed, 0.78f);
            surfaceDim = Core.tone(seed, 0.06f);
            surfaceBright = Core.tone(seed, 0.26f);
            surfaceContainerLowest = Core.tone(seed, 0.045f);
            surfaceContainerLow = Core.tone(seed, 0.10f);
            surfaceContainer = Core.tone(seed, 0.13f);
            surfaceContainerHigh = Core.tone(seed, 0.17f);
            surfaceContainerHighest = Core.tone(seed, 0.22f);
            outline = Core.tone(seed, 0.58f);
            outlineVariant = Core.tone(seed, 0.32f);
            error = 0xFFFFB4AB;
            onError = 0xFF690005;
            errorContainer = 0xFF93000A;
            onErrorContainer = 0xFFFFDAD6;
            inverseSurface = 0xFFE5E1E6;
            inverseOnSurface = 0xFF303034;
            inversePrimary = Core.tone(seed, 0.44f);
            scrim = 0xFF000000;
        }
    }

    public static int accentColor(int index) {
        return ACCENT_COLORS[Math.max(0, Math.min(ACCENT_COLORS.length - 1, index))];
    }

    public static int accentIndex() {
        for (int i = 0; i < ACCENT_IDS.length; i++) {
            if (ACCENT_IDS[i].equals(accentId)) return i;
        }
        return 0;
    }

    public static void load() {
        Context c = SumiApp.get();
        if (c == null) return;
        android.content.SharedPreferences p = Core.prefs(c);
        accentId = p.getString("accent", "blue");
        expressive = p.getBoolean("expressive", true);
        followSystemDark = p.getBoolean("follow_system_dark", true);
        forceDark = p.getBoolean("force_dark", false);
        cached = null;
    }

    public static Theme get(Context c) {
        boolean dark = followSystemDark ? Core.isDark(c) : forceDark;
        int seed = accentColor(accentIndex());
        long key = (dark ? 1 : 0) * 31L + seed;
        if (cached != null && cachedKey == key) return cached;
        cached = new Theme(dark, seed);
        cachedKey = key;
        return cached;
    }

    public static int statusBarColor(Context c) {
        Theme t = get(c);
        return t.surface;
    }

    // ------------------------------------------------------------ shapes ----
    public static float rXs() {
        return expressive ? 10 : 8;
    }

    public static float rS() {
        return expressive ? 14 : 12;
    }

    public static float rM() {
        return expressive ? 18 : 16;
    }

    public static float rL() {
        return expressive ? 24 : 20;
    }

    public static float rXL() {
        return expressive ? 32 : 28;
    }

    public static float rFull() {
        return 999;
    }

    // -------------------------------------------------------------- type ----
    public enum T {
        displaySmall(36, 1, -0.4f),
        headlineLarge(30, 1, -0.2f),
        headlineMedium(26, 1, -0.2f),
        headlineSmall(22, 0, -0.1f),
        titleLarge(21, 0, 0f),
        titleMedium(16, 0, 0.1f),
        titleSmall(14, 0, 0.1f),
        bodyLarge(16, 0, 0.2f),
        bodyMedium(14, 0, 0.2f),
        bodySmall(12, 0, 0.3f),
        labelLarge(14, 0, 0.1f),
        labelMedium(12, 0, 0.4f),
        labelSmall(11, 0, 0.5f);

        public final float size;
        public final int weight;
        public final float tracking;

        T(float size, int weight, float tracking) {
            this.size = size;
            this.weight = weight;
            this.tracking = tracking;
        }
    }

    public static void apply(TextView tv, T style, int color) {
        tv.setTextSize(style.size);
        tv.setTypeface(style.weight == 0 ? Core.medium() : Core.font("sans-serif"));
        tv.setLetterSpacing(style.tracking / 100f);
        tv.setTextColor(color);
        tv.setIncludeFontPadding(false);
    }

    public static TextView text(Context c, CharSequence s, T style, int color) {
        TextView tv = new TextView(c);
        tv.setText(s);
        apply(tv, style, color);
        return tv;
    }

    public static int onColor(int bg) {
        return Core.isLight(bg) ? 0xFF1B1B1F : 0xFFFFFFFF;
    }
}
