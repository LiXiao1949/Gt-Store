package app.sumi.store;

import android.animation.ArgbEvaluator;
import android.animation.ValueAnimator;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.DecelerateInterpolator;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/** Custom Material 3 widgets: chips, switches, progress, sheets, bars, snackbars. */
public final class Widgets {

    private Widgets() {
    }

    // --------------------------------------------------------------- chip ---
    public static final class Chip extends FrameLayout {
        private final TextView label;
        private boolean selected;
        private final int accent;

        public Chip(Context c, String text, boolean selected, final Core.Act onClick) {
            super(c);
            Theme t = Theme.get(c);
            accent = t.primary;
            this.selected = selected;
            label = new TextView(c);
            label.setText(text);
            Theme.apply(label, Theme.T.labelLarge, selected ? t.onSecondaryContainer : t.onSurfaceVariant);
            label.setTypeface(Core.medium());
            label.setGravity(Gravity.CENTER);
            addView(label);
            setPadding(Core.dpi(c, 16), 0, Core.dpi(c, 16), 0);
            applyBackground();
            setClickable(true);
            setFocusable(true);
            Core.pressable(this, 0.95f);
            setOnClickListener(new OnClickListener() {
                @Override
                public void onClick(View v) {
                    if (onClick != null) onClick.run();
                }
            });
        }

        public void setSelected(boolean sel) {
            if (this.selected == sel) return;
            Theme t = Theme.get(getContext());
            final int fromBg = this.selected ? t.secondaryContainer : Color.TRANSPARENT;
            final int fromFg = this.selected ? t.onSecondaryContainer : t.onSurfaceVariant;
            final int toBg = sel ? t.secondaryContainer : Color.TRANSPARENT;
            final int toFg = sel ? t.onSecondaryContainer : t.onSurfaceVariant;
            this.selected = sel;
            label.setTextColor(toFg);
            ValueAnimator a = ValueAnimator.ofFloat(0f, 1f);
            a.setDuration(240);
            a.setInterpolator(Motion.effects());
            a.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
                @Override
                public void onAnimationUpdate(ValueAnimator anim) {
                    float f = (Float) anim.getAnimatedValue();
                    Theme th = Theme.get(getContext());
                    GradientDrawable d = Core.roundRect(Core.mix(fromBg, toBg, f), 10, getContext());
                    d.setStroke(Math.max(1, Core.dpi(getContext(), 1)),
                            Core.alpha(th.outline, 0.7f * (1f - f)));
                    GradientDrawable mask = new GradientDrawable();
                    mask.setColor(0xFFFFFFFF);
                    mask.setCornerRadius(Core.dp(getContext(), 10));
                    setBackground(new RippleDrawable(
                            ColorStateList.valueOf(Core.alpha(th.onSurface, 0.1f)), d, mask));
                }
            });
            a.start();
        }

        private void applyBackground() {
            Theme t = Theme.get(getContext());
            int bg = selected ? t.secondaryContainer : Color.TRANSPARENT;
            GradientDrawable d = Core.roundRect(bg, 10, getContext());
            if (!selected) d.setStroke(Math.max(1, Core.dpi(getContext(), 1)), Core.alpha(t.outline, 0.7f));
            GradientDrawable mask = new GradientDrawable();
            mask.setColor(0xFFFFFFFF);
            mask.setCornerRadius(Core.dp(getContext(), 10));
            setBackground(new RippleDrawable(ColorStateList.valueOf(Core.alpha(t.onSurface, 0.1f)), d, mask));
        }
    }

    // ------------------------------------------------------------- switch ---
    public static final class SwitchView extends View {
        private boolean checked;
        private float pos;
        private float trackT;
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private Core.Call<Boolean> listener;

        public SwitchView(Context c, boolean checked) {
            super(c);
            this.checked = checked;
            pos = checked ? 1f : 0f;
            trackT = checked ? 1f : 0f;
            setClickable(true);
            setFocusable(true);
            setOnClickListener(new OnClickListener() {
                @Override
                public void onClick(View v) {
                    toggle();
                }
            });
        }

        public void setOnChange(Core.Call<Boolean> l) {
            listener = l;
        }

        public boolean isOn() {
            return checked;
        }

        public void setChecked(boolean on, boolean animate) {
            if (checked == on) return;
            checked = on;
            if (!animate) {
                pos = on ? 1f : 0f;
                trackT = pos;
                invalidate();
                return;
            }
            ValueAnimator a = ValueAnimator.ofFloat(pos, on ? 1f : 0f);
            a.setDuration(Motion.expressiveSpatial() instanceof android.view.animation.Interpolator ? 340 : 340);
            a.setInterpolator(Motion.spring(0.55f));
            a.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
                @Override
                public void onAnimationUpdate(ValueAnimator anim) {
                    pos = (Float) anim.getAnimatedValue();
                    invalidate();
                }
            });
            a.start();
            ValueAnimator t = ValueAnimator.ofFloat(trackT, on ? 1f : 0f);
            t.setDuration(200);
            t.setInterpolator(Motion.effects());
            t.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
                @Override
                public void onAnimationUpdate(ValueAnimator anim) {
                    trackT = (Float) anim.getAnimatedValue();
                    invalidate();
                }
            });
            t.start();
            if (listener != null) listener.on(on);
        }

        public void toggle() {
            setChecked(!checked, true);
        }

        @Override
        protected void onMeasure(int w, int h) {
            setMeasuredDimension(Core.dpi(getContext(), 52), Core.dpi(getContext(), 32));
        }

        @Override
        protected void onDraw(Canvas cv) {
            Theme t = Theme.get(getContext());
            float w = getWidth(), h = getHeight();
            float r = h / 2f;
            int trackOff = t.surfaceContainerHighest;
            int trackOn = t.primary;
            int trackColor = Core.mix(trackOff, trackOn, trackT);
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(trackColor);
            cv.drawRoundRect(new RectF(0, 0, w, h), r, r, paint);
            if (trackT < 0.5f) {
                paint.setStyle(Paint.Style.STROKE);
                paint.setStrokeWidth(Math.max(2f, Core.dp(getContext(), 1.6f)));
                paint.setColor(t.outline);
                float inset = paint.getStrokeWidth() / 2f;
                cv.drawRoundRect(new RectF(inset, inset, w - inset, h - inset), r, r, paint);
                paint.setStyle(Paint.Style.FILL);
            }
            float thumbR = h / 2f - Core.dp(getContext(), 3.4f);
            float travel = w - h;
            float cx = h / 2f + travel * pos;
            float cy = h / 2f;
            // thumb
            if (pos > 0.05f) {
                paint.setColor(Core.alpha(t.primary, 0.18f * pos));
                cv.drawCircle(cx, cy, thumbR + Core.dp(getContext(), 1.5f), paint);
            }
            paint.setColor(pos > 0.5f ? t.onPrimary : t.outline);
            cv.drawCircle(cx, cy, thumbR, paint);
            if (pos > 0.5f) {
                // check glyph
                paint.setColor(t.primary);
                paint.setStyle(Paint.Style.STROKE);
                paint.setStrokeWidth(Core.dp(getContext(), 1.8f));
                paint.setStrokeCap(Paint.Cap.ROUND);
                float s = thumbR * 0.62f;
                android.graphics.Path p = new android.graphics.Path();
                p.moveTo(cx - s * 0.9f, cy);
                p.lineTo(cx - s * 0.15f, cy + s * 0.7f);
                p.lineTo(cx + s, cy - s * 0.7f);
                cv.drawPath(p, paint);
                paint.setStyle(Paint.Style.FILL);
            }
        }
    }

    // ----------------------------------------------------------- progress ---
    public static final class CircularProgress extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private float angle;
        private float sweep = 90f;
        private final ValueAnimator spin;
        private boolean determinate;
        private float progress;

        public CircularProgress(Context c, int color, float sizeDp, float strokeDp) {
            super(c);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(Core.dp(c, strokeDp));
            paint.setStrokeCap(Paint.Cap.ROUND);
            paint.setColor(color);
            setLayoutParams(M3.lp(Core.dpi(c, sizeDp), Core.dpi(c, sizeDp)));
            spin = ValueAnimator.ofFloat(0f, 360f);
            spin.setDuration(1200);
            spin.setRepeatCount(ValueAnimator.INFINITE);
            spin.setInterpolator(new DecelerateInterpolator(1.6f));
            spin.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
                @Override
                public void onAnimationUpdate(ValueAnimator anim) {
                    angle = (Float) anim.getAnimatedValue();
                    sweep = 70f + 130f * (float) Math.abs(Math.sin(Math.toRadians(angle * 1.4f)));
                    invalidate();
                }
            });
        }

        public void setColor(int color) {
            paint.setColor(color);
            invalidate();
        }

        public void setDeterminate(float p) {
            determinate = true;
            progress = p;
            if (spin.isRunning()) spin.cancel();
            invalidate();
        }

        @Override
        protected void onAttachedToWindow() {
            super.onAttachedToWindow();
            if (!determinate && !spin.isRunning()) spin.start();
        }

        @Override
        protected void onDetachedFromWindow() {
            spin.cancel();
            super.onDetachedFromWindow();
        }

        @Override
        protected void onDraw(Canvas cv) {
            float pad = paint.getStrokeWidth();
            RectF r = new RectF(pad, pad, getWidth() - pad, getHeight() - pad);
            if (determinate) {
                paint.setAlpha(50);
                cv.drawOval(r, paint);
                paint.setAlpha(255);
                cv.drawArc(r, -90, 360 * progress, false, paint);
            } else {
                cv.drawArc(r, angle, sweep, false, paint);
            }
        }
    }

    public static final class LinearProgress extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private float phase;
        private final ValueAnimator anim;
        private boolean determinate;
        private float progress;
        private int trackColor;
        private int barColor;

        public LinearProgress(Context c, int color, int track) {
            super(c);
            barColor = color;
            trackColor = track;
            paint.setStyle(Paint.Style.FILL);
            setLayoutParams(M3.lp(ViewGroup.LayoutParams.MATCH_PARENT, Core.dpi(c, 4)));
            anim = ValueAnimator.ofFloat(0f, 1f);
            anim.setDuration(1500);
            anim.setRepeatCount(ValueAnimator.INFINITE);
            anim.setInterpolator(new android.view.animation.LinearInterpolator());
            anim.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
                @Override
                public void onAnimationUpdate(ValueAnimator a) {
                    phase = (Float) a.getAnimatedValue();
                    invalidate();
                }
            });
        }

        public void setProgress(float p) {
            determinate = true;
            progress = Math.max(0f, Math.min(1f, p));
            if (anim.isRunning()) anim.cancel();
            invalidate();
        }

        public void setColors(int bar, int track) {
            barColor = bar;
            trackColor = track;
            invalidate();
        }

        @Override
        protected void onAttachedToWindow() {
            super.onAttachedToWindow();
            if (!determinate && !anim.isRunning()) anim.start();
        }

        @Override
        protected void onDetachedFromWindow() {
            anim.cancel();
            super.onDetachedFromWindow();
        }

        @Override
        protected void onDraw(Canvas cv) {
            float h = getHeight(), w = getWidth(), r = h / 2f;
            paint.setColor(trackColor);
            cv.drawRoundRect(new RectF(0, 0, w, h), r, r, paint);
            paint.setColor(barColor);
            if (determinate) {
                cv.drawRoundRect(new RectF(0, 0, Math.max(h, w * progress), h), r, r, paint);
            } else {
                float bw = w * 0.36f;
                float x = -bw + (w + bw) * phase;
                cv.drawRoundRect(new RectF(Math.max(0, x), 0, Math.min(w, x + bw), h), r, r, paint);
            }
        }
    }

    // ----------------------------------------------------------- skeleton ---
    public static final class Skeleton extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private float phase;
        private final ValueAnimator anim;

        public Skeleton(Context c, float wDp, float hDp, float radiusDp) {
            super(c);
            setLayoutParams(M3.lp(Core.dpi(c, wDp), Core.dpi(c, hDp)));
            setTag(radiusDp);
            anim = ValueAnimator.ofFloat(0f, 1f);
            anim.setDuration(1350);
            anim.setRepeatCount(ValueAnimator.INFINITE);
            anim.setInterpolator(new android.view.animation.LinearInterpolator());
            anim.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
                @Override
                public void onAnimationUpdate(ValueAnimator a) {
                    phase = (Float) a.getAnimatedValue();
                    invalidate();
                }
            });
        }

        public void start() {
            if (!anim.isRunning()) anim.start();
        }

        @Override
        protected void onAttachedToWindow() {
            super.onAttachedToWindow();
            start();
        }

        @Override
        protected void onDetachedFromWindow() {
            anim.cancel();
            super.onDetachedFromWindow();
        }

        @Override
        protected void onDraw(Canvas cv) {
            Theme t = Theme.get(getContext());
            float r = Core.dp(getContext(), (Float) getTag());
            int base = t.surfaceContainerHigh;
            int hi = Core.mix(base, t.surfaceContainerLowest, 0.75f);
            paint.setShader(new LinearGradient(phase * getWidth() * 2 - getWidth(), 0,
                    phase * getWidth() * 2, getHeight(),
                    new int[]{base, hi, base}, new float[]{0f, 0.5f, 1f}, Shader.TileMode.CLAMP));
            cv.drawRoundRect(new RectF(0, 0, getWidth(), getHeight()), r, r, paint);
        }

        public static Skeleton line(Context c, float widthDp, float heightDp) {
            return new Skeleton(c, widthDp, heightDp, heightDp / 2);
        }
    }

    // -------------------------------------------------------------- navbar --
    public static final class NavBar extends FrameLayout {
        private final String[] icons;
        private final String[] labels;
        private final FrameLayout[] items;
        private final TextView[] labelViews;
        private final Icons.IconView[] iconViews;
        private final View[] pills;
        private int selected;

        public NavBar(Context c, String[] icons, String[] labels, int selected, final Core.Call<Integer> onPick) {
            super(c);
            this.icons = icons;
            this.labels = labels;
            this.selected = selected;
            Theme t = Theme.get(c);
            setBackgroundColor(t.surfaceContainer);
            LinearLayout row = M3.row(c);
            row.setLayoutParams(new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT));
            items = new FrameLayout[icons.length];
            labelViews = new TextView[icons.length];
            iconViews = new Icons.IconView[icons.length];
            pills = new View[icons.length];
            for (int i = 0; i < icons.length; i++) {
                final int index = i;
                FrameLayout item = new FrameLayout(c);
                LinearLayout col = M3.column(c);
                col.setGravity(Gravity.CENTER_HORIZONTAL);
                FrameLayout iconBox = new FrameLayout(c);
                iconBox.setLayoutParams(M3.lp(Core.dpi(c, 56), Core.dpi(c, 30)));
                View pill = new View(c);
                pill.setBackground(Core.roundRect(t.primaryContainer, 15, c));
                pill.setLayoutParams(new FrameLayout.LayoutParams(Core.dpi(c, 56), Core.dpi(c, 30)));
                pill.setAlpha(i == selected ? 1f : 0f);
                pill.setScaleX(i == selected ? 1f : 0.6f);
                pills[i] = pill;
                iconBox.addView(pill);
                Icons.IconView iv = new Icons.IconView(c, icons[i],
                        i == selected ? t.onPrimaryContainer : t.onSurfaceVariant, 22);
                iv.setLayoutParams(new FrameLayout.LayoutParams(Core.dpi(c, 24), Core.dpi(c, 24), Gravity.CENTER));
                iconViews[i] = iv;
                iconBox.addView(iv);
                TextView tv = M3.text(c, labels[i], Theme.T.labelMedium,
                        i == selected ? t.onSurface : t.onSurfaceVariant);
                tv.setTypeface(i == selected ? Core.medium() : Core.font("sans-serif"));
                labelViews[i] = tv;
                LinearLayout.LayoutParams l1 = M3.lp(Core.dpi(c, 56), Core.dpi(c, 30));
                col.addView(iconBox, l1);
                LinearLayout.LayoutParams l2 = M3.lp(ViewGroup.LayoutParams.WRAP_CONTENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT);
                l2.topMargin = Core.dpi(c, 2);
                col.addView(tv, l2);
                FrameLayout.LayoutParams fp = new FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                fp.gravity = Gravity.CENTER;
                item.addView(col, fp);
                item.setTag(i);
                item.setOnClickListener(new OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        if (index == NavBar.this.selected) return;
                        select(index);
                        onPick.on(index);
                    }
                });
                items[i] = item;
                row.addView(item, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            }
            addView(row);
            setPadding(0, Core.dpi(c, 10), 0, Core.dpi(c, 6));
        }

        public int selected() {
            return selected;
        }

        public void select(int index) {
            Theme t = Theme.get(getContext());
            selected = index;
            for (int i = 0; i < items.length; i++) {
                final View pill = pills[i];
                final Icons.IconView iv = iconViews[i];
                final TextView tv = labelViews[i];
                if (i == index) {
                    pill.setVisibility(View.VISIBLE);
                    pill.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(340)
                            .setInterpolator(Motion.expressiveSpatial()).start();
                    iv.setIconColor(t.onPrimaryContainer);
                    tv.setTextColor(t.onSurface);
                    tv.setTypeface(Core.medium());
                } else {
                    pill.animate().alpha(0f).scaleX(0.6f).scaleY(0.9f).setDuration(220)
                            .setInterpolator(Motion.effects()).start();
                    iv.setIconColor(t.onSurfaceVariant);
                    tv.setTextColor(t.onSurfaceVariant);
                    tv.setTypeface(Core.font("sans-serif"));
                }
            }
        }
    }

    // ---------------------------------------------------------------- tabs --
    public static final class TabStrip extends FrameLayout {
        private final TextView[] tabs;
        private final View indicator;
        private int selected;
        private final float padDp = 16;

        public TabStrip(Context c, String[] titles, int selected, final Core.Call<Integer> onPick) {
            super(c);
            Theme t = Theme.get(c);
            this.selected = selected;
            tabs = new TextView[titles.length];
            LinearLayout row = M3.row(c);
            row.setClipToPadding(false);
            for (int i = 0; i < titles.length; i++) {
                final int idx = i;
                TextView tv = new TextView(c);
                tv.setText(titles[i]);
                Theme.apply(tv, Theme.T.labelLarge, i == selected ? t.primary : t.onSurfaceVariant);
                tv.setTypeface(Core.medium());
                tv.setGravity(Gravity.CENTER);
                tv.setPadding(Core.dpi(c, 4), Core.dpi(c, 14), Core.dpi(c, 4), Core.dpi(c, 12));
                tv.setOnClickListener(new OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        select(idx, onPick);
                    }
                });
                tabs[i] = tv;
                row.addView(tv, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            }
            addView(row, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT));
            indicator = new View(c);
            indicator.setBackground(Core.roundRect(t.primary, 2, c));
            FrameLayout.LayoutParams ip = new FrameLayout.LayoutParams(1, Core.dpi(c, 3));
            ip.gravity = Gravity.BOTTOM | Gravity.START;
            addView(indicator, ip);
            post(new Runnable() {
                @Override
                public void run() {
                    moveIndicator(selected, false);
                }
            });
        }

        public void select(int index, Core.Call<Integer> onPick) {
            if (index == selected) return;
            selected = index;
            Theme t = Theme.get(getContext());
            for (int i = 0; i < tabs.length; i++) {
                tabs[i].setTextColor(i == index ? t.primary : t.onSurfaceVariant);
            }
            moveIndicator(index, true);
            if (onPick != null) onPick.on(index);
        }

        public int selected() {
            return selected;
        }

        private void moveIndicator(int index, boolean animate) {
            if (tabs.length == 0) return;
            View tab = tabs[index];
            float targetX = tab.getLeft();
            float targetW = tab.getWidth();
            if (!animate) {
                FrameLayout.LayoutParams p = (FrameLayout.LayoutParams) indicator.getLayoutParams();
                p.width = (int) targetW;
                p.leftMargin = (int) targetX;
                indicator.setLayoutParams(p);
                invalidate();
                return;
            }
            final int startX = indicator.getLeft();
            final int startW = indicator.getWidth();
            ValueAnimator a = ValueAnimator.ofFloat(0f, 1f);
            a.setDuration(380);
            a.setInterpolator(Motion.expressiveSpatial());
            a.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
                @Override
                public void onAnimationUpdate(ValueAnimator anim) {
                    float f = (Float) anim.getAnimatedValue();
                    FrameLayout.LayoutParams p = (FrameLayout.LayoutParams) indicator.getLayoutParams();
                    p.leftMargin = Math.round(startX + (targetX - startX) * f);
                    p.width = Math.round(startW + (targetW - startW) * f);
                    indicator.setLayoutParams(p);
                }
            });
            a.start();
        }
    }

    // ------------------------------------------------------------ snackbar ---
    public static final class Snackbar {
        private static View current;

        public static void show(ViewGroup host, String message, String actionLabel, final Core.Act action) {
            if (host == null) return;
            final Context c = host.getContext();
            Theme t = Theme.get(c);
            if (current != null && current.getParent() instanceof ViewGroup) {
                ((ViewGroup) current.getParent()).removeView(current);
            }
            LinearLayout bar = M3.row(c);
            bar.setBackground(Core.roundRect(t.inverseSurface, Theme.rS(), c));
            bar.setPadding(Core.dpi(c, 16), Core.dpi(c, 14), Core.dpi(c, 8), Core.dpi(c, 14));
            TextView msg = M3.text(c, message, Theme.T.bodyMedium, t.inverseOnSurface);
            msg.setLineSpacing(0, 1.2f);
            bar.addView(msg, M3.weight(1));
            if (actionLabel != null) {
                TextView act = new TextView(c);
                act.setText(actionLabel);
                Theme.apply(act, Theme.T.labelLarge, t.inversePrimary);
                act.setTypeface(Core.medium());
                act.setPadding(Core.dpi(c, 12), Core.dpi(c, 6), Core.dpi(c, 12), Core.dpi(c, 6));
                act.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        if (action != null) action.run();
                        dismiss();
                    }
                });
                bar.addView(act);
            }
            FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.gravity = Gravity.BOTTOM;
            lp.leftMargin = Core.dpi(c, 12);
            lp.rightMargin = Core.dpi(c, 12);
            lp.bottomMargin = Core.dpi(c, 88);
            bar.setLayoutParams(lp);
            host.addView(bar);
            bar.setTranslationY(Core.dp(c, 90));
            bar.setAlpha(0f);
            bar.animate().translationY(0f).alpha(1f).setDuration(360)
                    .setInterpolator(Motion.expressiveSpatial()).start();
            current = bar;
            bar.postDelayed(new Runnable() {
                @Override
                public void run() {
                    dismiss();
                }
            }, 4200);
        }

        public static void dismiss() {
            final View v = current;
            if (v == null) return;
            current = null;
            v.animate().translationY(Core.dp(v.getContext(), 90)).alpha(0f)
                    .setDuration(240).setInterpolator(Motion.effects())
                    .withEndAction(new Runnable() {
                        @Override
                        public void run() {
                            if (v.getParent() instanceof ViewGroup) {
                                ((ViewGroup) v.getParent()).removeView(v);
                            }
                        }
                    }).start();
        }
    }

    // --------------------------------------------------------------- sheet ---
    public static final class Sheet {
        public static Sheet top;
        private final FrameLayout overlay;
        private final LinearLayout card;
        private final View scrim;
        private ScrollView scroller;
        public final LinearLayout content;
        private final Context ctx;
        private boolean open;
        private Core.Act onDismiss;

        private Sheet(Context c) {
            ctx = c;
            Theme t = Theme.get(c);
            overlay = new FrameLayout(c);
            overlay.setLayoutParams(new ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
            scrim = new View(c);
            scrim.setBackgroundColor(Core.alpha(0xFF000000, 0.45f));
            scrim.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    dismiss();
                }
            });
            overlay.addView(scrim, new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
            card = M3.column(c);
            GradientDrawable d = Core.roundRectCorners(t.surfaceContainerLow, c,
                    Theme.rXL(), Theme.rXL(), 0, 0);
            card.setBackground(d);
            card.setPadding(0, Core.dpi(c, 8), 0, Core.dpi(c, 12) + Core.navBarHeight(c));
            content = M3.column(c);
            content.setPadding(Core.dpi(c, 8), Core.dpi(c, 4), Core.dpi(c, 8), Core.dpi(c, 8));
            FrameLayout.LayoutParams cp = new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            cp.gravity = Gravity.BOTTOM;
            overlay.addView(card, cp);
        }

        public static Sheet create(Context c) {
            return new Sheet(c);
        }

        public Sheet header(String title, String sub) {
            Theme t = Theme.get(ctx);
            View handle = new View(ctx);
            handle.setBackground(Core.roundRect(Core.alpha(t.onSurfaceVariant, 0.4f), 3, ctx));
            LinearLayout.LayoutParams hp = M3.lp(Core.dpi(ctx, 32), Core.dpi(ctx, 4));
            hp.gravity = Gravity.CENTER_HORIZONTAL;
            card.addView(handle, hp);
            TextView tv = M3.text(ctx, title, Theme.T.titleLarge, t.onSurface);
            tv.setTypeface(Core.medium());
            LinearLayout.LayoutParams tp = M3.lp(ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT);
            tp.setMargins(Core.dpi(ctx, 24), Core.dpi(ctx, 14), Core.dpi(ctx, 24), 0);
            card.addView(tv, tp);
            if (sub != null) {
                TextView st = M3.text(ctx, sub, Theme.T.bodyMedium, t.onSurfaceVariant);
                st.setLineSpacing(0, 1.2f);
                LinearLayout.LayoutParams sp = M3.lp(ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT);
                sp.setMargins(Core.dpi(ctx, 24), Core.dpi(ctx, 4), Core.dpi(ctx, 24), 0);
                card.addView(st, sp);
            }
            return this;
        }

        public Sheet body(View v) {
            if (v != null) content.addView(v);
            if (scroller == null) {
                scroller = new ScrollView(ctx);
                scroller.setVerticalScrollBarEnabled(false);
                scroller.setClipToPadding(false);
                scroller.addView(content, new FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
                card.addView(scroller, M3.lp(ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT));
            }
            return this;
        }

        public Sheet setOnDismiss(Core.Act a) {
            onDismiss = a;
            return this;
        }

        public Sheet show(ViewGroup host) {
            if (open) return this;
            open = true;
            top = this;
            if (scroller == null) body(null);
            host.addView(overlay);

            int width = Math.max(Core.dpi(ctx, 240), Core.screenWidth(ctx));
            int screenH = ctx.getResources().getDisplayMetrics().heightPixels;
            int maxH = (int) (screenH * 0.84f);
            int exactly = View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY);
            card.measure(exactly, View.MeasureSpec.makeMeasureSpec(maxH, View.MeasureSpec.AT_MOST));
            int contentH = card.getMeasuredHeight();
            int scrollerH = scroller == null ? 0 : scroller.getMeasuredHeight();
            int chrome = Math.max(0, contentH - scrollerH);
            int targetH = Math.min(contentH, maxH);
            if (contentH > maxH && scroller != null) {
                ViewGroup.LayoutParams lp = scroller.getLayoutParams();
                lp.height = Math.max(Core.dpi(ctx, 160), maxH - chrome);
                scroller.setLayoutParams(lp);
                targetH = maxH;
            }
            card.getLayoutParams().height = targetH;
            card.requestLayout();
            card.setTranslationY(targetH + Core.dp(ctx, 30));
            card.animate().translationY(0f).setDuration(460)
                    .setInterpolator(Motion.expressiveSpatial()).start();
            scrim.setAlpha(0f);
            scrim.animate().alpha(1f).setDuration(220).start();
            return this;
        }

        public void dismiss() {
            if (!open) return;
            open = false;
            if (top == this) top = null;
            card.animate().translationY(card.getHeight() + Core.dp(ctx, 30)).setDuration(260)
                    .setInterpolator(Motion.effects()).start();
            scrim.animate().alpha(0f).setDuration(200).start();
            final FrameLayout o = overlay;
            Core.postDelayed(new Runnable() {
                @Override
                public void run() {
                    if (o.getParent() instanceof ViewGroup) ((ViewGroup) o.getParent()).removeView(o);
                    if (onDismiss != null) onDismiss.run();
                }
            }, 240);
        }

        public boolean isOpen() {
            return open;
        }
    }

    // ---------------------------------------------------------------- topbar -
    public static final class TopBar extends FrameLayout {
        public final TextView title;
        public final TextView subtitle;
        private final LinearLayout actions;
        public final View back;

        public TopBar(Context c, String text, String sub, boolean withBack) {
            super(c);
            Theme t = Theme.get(c);
            setBackgroundColor(Color.TRANSPARENT);
            setPadding(Core.dpi(c, 6), Core.dpi(c, 4), Core.dpi(c, 6), Core.dpi(c, 4));
            LinearLayout row = M3.row(c);
            row.setLayoutParams(new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT));
            if (withBack) {
                back = M3.iconButton(c, "back", t.onSurface);
                back.setOnClickListener(new OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        if (v.getContext() instanceof MainActivity) {
                            ((MainActivity) v.getContext()).goBack();
                        }
                    }
                });
                row.addView(back);
            } else {
                back = null;
                row.addView(M3.hspace(c, 10));
            }
            LinearLayout col = M3.column(c);
            col.setGravity(Gravity.CENTER_VERTICAL);
            title = M3.text(c, text, Theme.T.titleLarge, t.onSurface);
            title.setTypeface(Core.medium());
            M3.line(title);
            subtitle = M3.text(c, sub == null ? "" : sub, Theme.T.bodySmall, t.onSurfaceVariant);
            M3.line(subtitle);
            if (sub == null) subtitle.setVisibility(GONE);
            col.addView(title);
            col.addView(subtitle);
            LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(0,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            cp.leftMargin = Core.dpi(c, 8);
            row.addView(col, cp);
            actions = M3.row(c);
            row.addView(actions);
            addView(row);
        }

        public void addAction(View v) {
            actions.addView(v);
        }

        public void setTitle(String s) {
            title.setText(s);
        }

        public void setSubtitle(String s) {
            if (s == null || s.isEmpty()) {
                subtitle.setVisibility(GONE);
            } else {
                subtitle.setVisibility(VISIBLE);
                subtitle.setText(s);
            }
        }
    }

    // ------------------------------------------------------------ searchbar --
    public static final class SearchBarView extends FrameLayout {
        public final EditText input;
        private final View clear;

        public SearchBarView(Context c, String hint) {
            super(c);
            Theme t = Theme.get(c);
            setBackground(Core.roundRect(t.surfaceContainerHigh, Theme.rFull(), c));
            setPadding(Core.dpi(c, 6), 0, Core.dpi(c, 6), 0);
            Icons.IconView iv = new Icons.IconView(c, "search", t.onSurfaceVariant, 21);
            FrameLayout.LayoutParams ip = new FrameLayout.LayoutParams(Core.dpi(c, 21), Core.dpi(c, 21),
                    Gravity.START | Gravity.CENTER_VERTICAL);
            ip.leftMargin = Core.dpi(c, 12);
            addView(iv, ip);
            input = new EditText(c);
            input.setBackground(null);
            input.setHint(hint);
            input.setSingleLine(true);
            input.setTextSize(16);
            input.setHintTextColor(t.onSurfaceVariant);
            input.setTextColor(t.onSurface);
            input.setInputType(InputType.TYPE_CLASS_TEXT);
            input.setPadding(Core.dpi(c, 10), 0, Core.dpi(c, 6), 0);
            input.setTypeface(Core.font("sans-serif"));
            FrameLayout.LayoutParams ep = new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, Core.dpi(c, 52));
            ep.leftMargin = Core.dpi(c, 40);
            ep.rightMargin = Core.dpi(c, 40);
            addView(input, ep);
            final Icons.IconView clearIcon = new Icons.IconView(c, "close", t.onSurfaceVariant, 19);
            clear = clearIcon;
            clear.setVisibility(GONE);
            FrameLayout.LayoutParams cp = new FrameLayout.LayoutParams(Core.dpi(c, 36), Core.dpi(c, 36),
                    Gravity.END | Gravity.CENTER_VERTICAL);
            cp.rightMargin = Core.dpi(c, 6);
            clear.setBackground(new RippleDrawable(ColorStateList.valueOf(Core.alpha(t.onSurface, 0.1f)),
                    null, M3.circleMask(c)));
            clear.setOnClickListener(new OnClickListener() {
                @Override
                public void onClick(View v) {
                    input.setText("");
                }
            });
            addView(clear, cp);
            input.addTextChangedListener(new TextWatcher() {
                @Override
                public void beforeTextChanged(CharSequence s, int a, int b, int c) {
                }

                @Override
                public void onTextChanged(CharSequence s, int a, int b, int c) {
                    clear.setVisibility(s.length() > 0 ? VISIBLE : GONE);
                }

                @Override
                public void afterTextChanged(Editable s) {
                }
            });
        }

        public void focusInput() {
            input.requestFocus();
            input.postDelayed(new Runnable() {
                @Override
                public void run() {
                    android.view.inputmethod.InputMethodManager imm =
                            (android.view.inputmethod.InputMethodManager)
                                    getContext().getSystemService(Context.INPUT_METHOD_SERVICE);
                    if (imm != null) imm.showSoftInput(input, 0);
                }
            }, 120);
        }
    }

    // ------------------------------------------------------------ segmented --
    public static final class Segmented extends FrameLayout {
        private final TextView[] segs;
        private int selected;
        private final View indicator;
        private final int count;

        public Segmented(Context c, String[] options, int selected, final Core.Call<Integer> onPick) {
            super(c);
            Theme t = Theme.get(c);
            this.selected = selected;
            this.count = options.length;
            setBackground(Core.roundRect(t.surfaceContainerHighest, Theme.rFull(), c));
            setPadding(Core.dpi(c, 4), Core.dpi(c, 4), Core.dpi(c, 4), Core.dpi(c, 4));
            LinearLayout row = M3.row(c);
            ind = t.primaryContainer;
            indicator = new View(c);
            indicator.setBackground(Core.roundRect(t.primaryContainer, Theme.rFull(), c));
            FrameLayout.LayoutParams ip = new FrameLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT);
            addView(indicator, ip);
            segs = new TextView[options.length];
            for (int i = 0; i < options.length; i++) {
                final int idx = i;
                TextView tv = new TextView(c);
                tv.setText(options[i]);
                Theme.apply(tv, Theme.T.labelMedium, i == selected ? t.onPrimaryContainer : t.onSurfaceVariant);
                tv.setTypeface(Core.medium());
                tv.setGravity(Gravity.CENTER);
                tv.setPadding(0, Core.dpi(c, 8), 0, Core.dpi(c, 8));
                tv.setOnClickListener(new OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        Segmented.this.select(idx, onPick);
                    }
                });
                segs[i] = tv;
                row.addView(tv, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            }
            addView(row, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT));
            post(new Runnable() {
                @Override
                public void run() {
                    place(false);
                }
            });
        }

        private int ind;

        public void select(int index, Core.Call<Integer> onPick) {
            if (index == selected) return;
            selected = index;
            Theme t = Theme.get(getContext());
            for (int i = 0; i < segs.length; i++) {
                segs[i].setTextColor(i == index ? t.onPrimaryContainer : t.onSurfaceVariant);
            }
            place(true);
            if (onPick != null) onPick.on(index);
            Motion.bounce(segs[index]);
        }

        private void place(boolean animate) {
            if (getWidth() == 0 || count == 0) return;
            float inner = getWidth() - Core.dp(getContext(), 8);
            float w = inner / count;
            float x = Core.dp(getContext(), 4) + w * selected;
            FrameLayout.LayoutParams p = (FrameLayout.LayoutParams) indicator.getLayoutParams();
            if (!animate) {
                p.leftMargin = Math.round(x);
                p.width = Math.round(w);
                p.topMargin = Core.dpi(getContext(), 4);
                p.height = getHeight() - Core.dpi(getContext(), 8);
                indicator.setLayoutParams(p);
                return;
            }
            final int sx = indicator.getLeft();
            final int sw = indicator.getWidth();
            ValueAnimator a = ValueAnimator.ofFloat(0f, 1f);
            a.setDuration(360);
            a.setInterpolator(Motion.expressiveSpatial());
            a.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
                @Override
                public void onAnimationUpdate(ValueAnimator anim) {
                    float f = (Float) anim.getAnimatedValue();
                    FrameLayout.LayoutParams pp = (FrameLayout.LayoutParams) indicator.getLayoutParams();
                    pp.leftMargin = Math.round(sx + (x - sx) * f);
                    pp.width = Math.round(sw + (w - sw) * f);
                    pp.topMargin = Core.dpi(getContext(), 4);
                    pp.height = getHeight() - Core.dpi(getContext(), 8);
                    indicator.setLayoutParams(pp);
                }
            });
            a.start();
        }
    }
}
