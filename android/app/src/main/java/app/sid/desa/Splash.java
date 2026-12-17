package app.sid.desa;

import android.animation.Animator;
import android.animation.ObjectAnimator;
import android.animation.PropertyValuesHolder;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.LinearInterpolator;
import android.view.animation.OvershootInterpolator;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

/**
 * Layar pembuka (launcher): logo muncul membal, cincin riak, busur berputar, melayang dan berdenyut,
 * lalu memudar membesar saat aplikasi siap. Dibuat lewat kode agar tanpa dependensi tambahan.
 */
final class Splash {
    private final FrameLayout root;
    private final List<Animator> anims = new ArrayList<Animator>();
    private final float density;
    private boolean closed;

    Splash(Context c, String title, int themeColor, int logoRes) {
        density = c.getResources().getDisplayMetrics().density;

        root = new FrameLayout(c);
        root.setClickable(true);                       // cegah sentuhan menembus ke halaman di belakang
        root.setBackground(new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[]{mix(themeColor, Color.WHITE, 0.18f), themeColor, mix(themeColor, Color.BLACK, 0.38f)}));

        LinearLayout col = new LinearLayout(c);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setGravity(Gravity.CENTER);
        root.addView(col, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        // ----- panggung logo -----
        FrameLayout stage = new FrameLayout(c);
        col.addView(stage, new LinearLayout.LayoutParams(dp(240), dp(240)));

        for (int i = 0; i < 3; i++) {                  // cincin riak
            View ring = new View(c);
            GradientDrawable g = new GradientDrawable();
            g.setShape(GradientDrawable.OVAL);
            g.setColor(Color.TRANSPARENT);
            g.setStroke(dp(2), Color.WHITE);
            ring.setBackground(g);
            ring.setAlpha(0f);
            stage.addView(ring, new FrameLayout.LayoutParams(dp(136), dp(136), Gravity.CENTER));
            ObjectAnimator a = ObjectAnimator.ofPropertyValuesHolder(ring,
                    PropertyValuesHolder.ofFloat(View.SCALE_X, 1f, 2.15f),
                    PropertyValuesHolder.ofFloat(View.SCALE_Y, 1f, 2.15f),
                    PropertyValuesHolder.ofFloat(View.ALPHA, 0.55f, 0f));
            a.setDuration(2600);
            a.setStartDelay(i * 850L);
            a.setInterpolator(new DecelerateInterpolator());
            a.setRepeatCount(ObjectAnimator.INFINITE);
            run(a);
        }

        Arc arc = new Arc(c, dp(3));                   // busur berputar
        stage.addView(arc, new FrameLayout.LayoutParams(dp(176), dp(176), Gravity.CENTER));
        ObjectAnimator spin = ObjectAnimator.ofFloat(arc, View.ROTATION, 0f, 360f);
        spin.setDuration(1600);
        spin.setInterpolator(new LinearInterpolator());
        spin.setRepeatCount(ObjectAnimator.INFINITE);
        run(spin);

        FrameLayout card = new FrameLayout(c);         // kartu logo bulat
        GradientDrawable cg = new GradientDrawable();
        cg.setShape(GradientDrawable.OVAL);
        cg.setColor(Color.WHITE);
        card.setBackground(cg);
        card.setElevation(dp(14));
        ImageView logo = new ImageView(c);
        logo.setImageResource(logoRes);
        logo.setScaleType(ImageView.ScaleType.FIT_CENTER);
        logo.setPadding(dp(18), dp(18), dp(18), dp(18));
        card.addView(logo, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        stage.addView(card, new FrameLayout.LayoutParams(dp(136), dp(136), Gravity.CENTER));

        card.setAlpha(0f);
        ObjectAnimator pop = ObjectAnimator.ofPropertyValuesHolder(card,
                PropertyValuesHolder.ofFloat(View.SCALE_X, 0.25f, 1f),
                PropertyValuesHolder.ofFloat(View.SCALE_Y, 0.25f, 1f),
                PropertyValuesHolder.ofFloat(View.ALPHA, 0f, 1f),
                PropertyValuesHolder.ofFloat(View.ROTATION, -16f, 0f));
        pop.setDuration(950);
        pop.setInterpolator(new OvershootInterpolator(1.6f));
        run(pop);

        ObjectAnimator pulse = ObjectAnimator.ofPropertyValuesHolder(card,   // berdenyut halus
                PropertyValuesHolder.ofFloat(View.SCALE_X, 1f, 1.06f),
                PropertyValuesHolder.ofFloat(View.SCALE_Y, 1f, 1.06f));
        pulse.setDuration(1200);
        pulse.setStartDelay(950);
        pulse.setInterpolator(new AccelerateDecelerateInterpolator());
        pulse.setRepeatCount(ObjectAnimator.INFINITE);
        pulse.setRepeatMode(ObjectAnimator.REVERSE);
        run(pulse);

        ObjectAnimator bob = ObjectAnimator.ofFloat(card, View.TRANSLATION_Y, 0f, -dp(8));   // melayang
        bob.setDuration(1700);
        bob.setStartDelay(950);
        bob.setInterpolator(new AccelerateDecelerateInterpolator());
        bob.setRepeatCount(ObjectAnimator.INFINITE);
        bob.setRepeatMode(ObjectAnimator.REVERSE);
        run(bob);

        // ----- teks & bilah proses -----
        TextView t = new TextView(c);
        t.setText(title);
        t.setTextColor(Color.WHITE);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, 21);
        t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setLetterSpacing(0.06f);
        t.setGravity(Gravity.CENTER);
        t.setPadding(dp(24), dp(14), dp(24), 0);
        t.setShadowLayer(dp(6), 0, dp(2), 0x40000000);
        col.addView(t, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        rise(t, 500);

        TextView s = new TextView(c);
        s.setText("Memuat data\u2026");
        s.setTextColor(0xE6FFFFFF);
        s.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        s.setGravity(Gravity.CENTER);
        s.setPadding(dp(24), dp(6), dp(24), 0);
        col.addView(s, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        rise(s, 750);

        FrameLayout bar = new FrameLayout(c);
        GradientDrawable bg = new GradientDrawable();
        bg.setShape(GradientDrawable.RECTANGLE);
        bg.setCornerRadius(dp(4));
        bg.setColor(0x47FFFFFF);
        bar.setBackground(bg);
        bar.setClipToOutline(true);
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(dp(150), dp(4));
        blp.topMargin = dp(26);
        col.addView(bar, blp);
        View fill = new View(c);
        GradientDrawable fg = new GradientDrawable();
        fg.setShape(GradientDrawable.RECTANGLE);
        fg.setCornerRadius(dp(4));
        fg.setColor(Color.WHITE);
        fill.setBackground(fg);
        bar.addView(fill, new FrameLayout.LayoutParams(dp(60), ViewGroup.LayoutParams.MATCH_PARENT));
        ObjectAnimator slide = ObjectAnimator.ofFloat(fill, View.TRANSLATION_X, -dp(60), dp(150));
        slide.setDuration(1300);
        slide.setInterpolator(new AccelerateDecelerateInterpolator());
        slide.setRepeatCount(ObjectAnimator.INFINITE);
        run(slide);
    }

    View view() {
        return root;
    }

    /** Menutup layar pembuka: memudar sambil membesar, lalu dilepas dari tampilan. */
    void hide() {
        if (closed) return;
        closed = true;
        for (Animator a : anims) a.cancel();
        root.animate().alpha(0f).scaleX(1.08f).scaleY(1.08f).setDuration(480).withEndAction(new Runnable() {
            @Override
            public void run() {
                if (root.getParent() instanceof ViewGroup) ((ViewGroup) root.getParent()).removeView(root);
            }
        }).start();
    }

    // ---------- bantu ----------
    private void run(Animator a) {
        anims.add(a);
        a.start();
    }

    private void rise(View v, long delay) {
        v.setAlpha(0f);
        v.setTranslationY(dp(16));
        ObjectAnimator a = ObjectAnimator.ofPropertyValuesHolder(v,
                PropertyValuesHolder.ofFloat(View.ALPHA, 0f, 1f),
                PropertyValuesHolder.ofFloat(View.TRANSLATION_Y, dp(16), 0f));
        a.setDuration(750);
        a.setStartDelay(delay);
        a.setInterpolator(new DecelerateInterpolator());
        run(a);
    }

    private int dp(int v) {
        return Math.round(v * density);
    }

    private static int mix(int a, int b, float t) {
        int r = Math.round(Color.red(a) * (1 - t) + Color.red(b) * t);
        int g = Math.round(Color.green(a) * (1 - t) + Color.green(b) * t);
        int bl = Math.round(Color.blue(a) * (1 - t) + Color.blue(b) * t);
        return Color.rgb(r, g, bl);
    }

    /** Dua busur putih yang berputar mengelilingi logo. */
    private static final class Arc extends View {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF r = new RectF();

        Arc(Context c, float stroke) {
            super(c);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(stroke);
            p.setStrokeCap(Paint.Cap.ROUND);
            p.setColor(Color.WHITE);
        }

        @Override
        protected void onDraw(Canvas cv) {
            float s = p.getStrokeWidth() / 2f;
            r.set(s, s, getWidth() - s, getHeight() - s);
            cv.drawArc(r, 0f, 100f, false, p);
            cv.drawArc(r, 180f, 100f, false, p);
        }
    }
}
