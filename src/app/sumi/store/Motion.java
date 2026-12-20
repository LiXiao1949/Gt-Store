package app.sumi.store;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.TimeInterpolator;
import android.animation.ValueAnimator;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.PathInterpolator;

/**
 * Motion specs. Everything positional uses a damped spring so movement settles the way
 * Material 3 Expressive does; opacity/colour use shorter eased curves.
 */
public final class Motion {

    private Motion() {
    }

    /** Damped harmonic oscillator mapped to [0,1]. */
    public static TimeInterpolator spring(final float damping) {
        return new TimeInterpolator() {
            @Override
            public float getInterpolation(float t) {
                if (t <= 0f) return 0f;
                if (t >= 1f) return 1f;
                float zeta = Math.max(0.12f, Math.min(1f, damping));
                float omega = 13f;
                float wd = omega * (float) Math.sqrt(Math.max(0.0001f, 1 - zeta * zeta));
                float e = (float) Math.exp(-zeta * omega * t);
                return 1 - e * (float) (Math.cos(wd * t) + (zeta * omega / wd) * Math.sin(wd * t));
            }
        };
    }

    public static TimeInterpolator standardSpatial() {
        return spring(0.82f);
    }

    public static TimeInterpolator expressiveSpatial() {
        return Theme.expressive ? spring(0.62f) : spring(0.82f);
    }

    public static TimeInterpolator fastSpatial() {
        return spring(0.95f);
    }

    public static TimeInterpolator effects() {
        return new PathInterpolator(0.2f, 0f, 0f, 1f);
    }

    public static TimeInterpolator emphasized() {
        return new PathInterpolator(0.05f, 0.7f, 0.1f, 1f);
    }

    public static TimeInterpolator decelerate() {
        return new PathInterpolator(0.05f, 0.7f, 0.1f, 1f);
    }

    public static int spatialDuration() {
        return Theme.expressive ? 460 : 380;
    }

    public static int effectsDuration() {
        return 220;
    }

    // ------------------------------------------------------------ resetting ---
    /** Clears every transform the navigation layer may have left behind. */
    public static void reset(View v) {
        v.animate().cancel();
        v.setAlpha(1f);
        v.setTranslationX(0f);
        v.setTranslationY(0f);
        v.setScaleX(1f);
        v.setScaleY(1f);
        v.setVisibility(View.VISIBLE);
        v.setRotation(0f);
    }

    // ------------------------------------------------------- shared axis X ----
    public static void sharedAxisInX(final View in, int dir) {
        float w = Core.dp(in.getContext(), 44) * (dir >= 0 ? 1 : -1);
        in.setAlpha(0f);
        in.setTranslationX(w);
        in.setScaleX(0.98f);
        in.setScaleY(0.98f);
        in.animate().alpha(1f).translationX(0f).scaleX(1f).scaleY(1f)
                .setDuration(spatialDuration())
                .setInterpolator(expressiveSpatial()).start();
    }

    public static void sharedAxisOutX(final View out, int dir, final Runnable done) {
        out.animate().cancel();
        float w = Core.dp(out.getContext(), 34) * (dir >= 0 ? -1 : 1);
        out.animate().alpha(0f).translationX(w).scaleX(0.985f).scaleY(0.985f)
                .setDuration(spatialDuration() - 60)
                .setInterpolator(emphasized())
                .withEndAction(new Runnable() {
                    @Override
                    public void run() {
                        if (done != null) done.run();
                    }
                }).start();
    }

    // -------------------------------------------------------- fade through ---
    /** Material 3 fade-through: scale in and fade, no lateral movement. */
    public static void fadeThroughIn(final View in) {
        in.setAlpha(0f);
        in.setScaleX(0.96f);
        in.setScaleY(0.96f);
        in.setTranslationY(Core.dp(in.getContext(), 10));
        in.animate().alpha(1f).scaleX(1f).scaleY(1f).translationY(0f)
                .setDuration(spatialDuration() - 40)
                .setInterpolator(expressiveSpatial()).start();
    }

    public static void fadeThroughOut(final View out, final Runnable done) {
        out.animate().cancel();
        out.animate().alpha(0f).scaleX(1.03f).scaleY(1.03f)
                .setDuration(effectsDuration())
                .setInterpolator(effects())
                .withEndAction(new Runnable() {
                    @Override
                    public void run() {
                        if (done != null) done.run();
                    }
                }).start();
    }

    // ------------------------------------------------------------- legacy ----
    public static void to(View v, String prop, float target, int duration, TimeInterpolator ip) {
        switch (prop) {
            case "alpha":
                v.animate().alpha(target).setDuration(duration).setInterpolator(ip).start();
                break;
            case "translationY":
                v.animate().translationY(target).setDuration(duration).setInterpolator(ip).start();
                break;
            case "translationX":
                v.animate().translationX(target).setDuration(duration).setInterpolator(ip).start();
                break;
            case "scaleX":
                v.animate().scaleX(target).setDuration(duration).setInterpolator(ip).start();
                break;
            case "scaleY":
                v.animate().scaleY(target).setDuration(duration).setInterpolator(ip).start();
                break;
        }
    }

    /** Fade + rise, the standard "new content" entrance. */
    public static void enter(View v) {
        enter(v, 0);
    }

    public static void enter(View v, int delay) {
        v.setAlpha(0f);
        v.setTranslationY(Core.dp(v.getContext(), 14));
        v.animate().alpha(1f).translationY(0f)
                .setStartDelay(delay)
                .setDuration(spatialDuration())
                .setInterpolator(expressiveSpatial())
                .start();
    }

    public static void enterList(ViewGroup parent) {
        for (int i = 0; i < parent.getChildCount(); i++) {
            View child = parent.getChildAt(i);
            child.setAlpha(0f);
            child.setTranslationY(Core.dp(child.getContext(), 18));
            child.animate().alpha(1f).translationY(0f)
                    .setStartDelay(Math.min(280, i * 34))
                    .setDuration(spatialDuration())
                    .setInterpolator(expressiveSpatial())
                    .start();
        }
    }

    public static void fadeIn(View v, long delay) {
        v.setAlpha(0f);
        v.animate().alpha(1f).setStartDelay(delay).setDuration(220)
                .setInterpolator(effects()).start();
    }

    /** Bottom sheet slide-up with a spring and the scrim fade. */
    public static void sheetUp(final View sheet, final View scrim) {
        sheet.setVisibility(View.VISIBLE);
        sheet.post(new Runnable() {
            @Override
            public void run() {
                sheet.setTranslationY(sheet.getHeight() + Core.dp(sheet.getContext(), 40));
                sheet.animate().translationY(0f)
                        .setDuration(spatialDuration() + 60)
                        .setInterpolator(expressiveSpatial()).start();
            }
        });
        if (scrim != null) {
            scrim.setAlpha(0f);
            scrim.animate().alpha(1f).setDuration(220).setInterpolator(effects()).start();
        }
    }

    public static void pulse(final View v) {
        ValueAnimator a = ValueAnimator.ofFloat(0.96f, 1.04f, 1f);
        a.setDuration(520);
        a.setInterpolator(effects());
        a.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
            @Override
            public void onAnimationUpdate(ValueAnimator animation) {
                float f = (Float) animation.getAnimatedValue();
                v.setScaleX(f);
                v.setScaleY(f);
            }
        });
        a.start();
    }

    public static ValueAnimator anim(float from, float to, long duration, TimeInterpolator ip,
                                     final Core.Call<Float> cb) {
        ValueAnimator a = ValueAnimator.ofFloat(from, to);
        a.setDuration(duration);
        a.setInterpolator(ip);
        a.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
            @Override
            public void onAnimationUpdate(ValueAnimator animation) {
                cb.on((Float) animation.getAnimatedValue());
            }
        });
        a.start();
        return a;
    }

    public static void afterAnim(View v, long delay, final Runnable r) {
        v.postDelayed(r, delay);
    }

    public static void hide(final View v) {
        v.animate().alpha(0f).setDuration(160).setInterpolator(effects())
                .withEndAction(new Runnable() {
                    @Override
                    public void run() {
                        v.setVisibility(View.GONE);
                    }
                }).start();
    }

    public static void show(final View v) {
        v.setVisibility(View.VISIBLE);
        v.setAlpha(0f);
        v.animate().alpha(1f).setDuration(220).setInterpolator(effects()).start();
    }

    public static void rippleIn(final View v) {
        v.setScaleX(0.6f);
        v.setScaleY(0.6f);
        v.setAlpha(0f);
        v.animate().scaleX(1f).scaleY(1f).alpha(1f)
                .setDuration(360).setInterpolator(spring(0.55f)).start();
    }

    public static void stagger(final View[] views, int step) {
        for (int i = 0; i < views.length; i++) {
            final View v = views[i];
            v.setAlpha(0f);
            v.setTranslationY(Core.dp(v.getContext(), 16));
            v.animate().alpha(1f).translationY(0f)
                    .setStartDelay((long) i * step)
                    .setDuration(spatialDuration())
                    .setInterpolator(expressiveSpatial()).start();
        }
    }

    public static void bounce(final View v) {
        v.animate().scaleX(1.08f).scaleY(1.08f).setDuration(120)
                .setInterpolator(effects())
                .withEndAction(new Runnable() {
                    @Override
                    public void run() {
                        v.animate().scaleX(1f).scaleY(1f).setDuration(320)
                                .setInterpolator(spring(0.4f)).start();
                    }
                }).start();
    }

    public static void onEnd(Animator a, final Runnable r) {
        a.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator animation) {
                r.run();
            }
        });
    }
}
