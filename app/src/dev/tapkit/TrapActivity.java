package dev.tapkit;

import android.animation.ObjectAnimator;
import android.animation.ValueAnimator;
import android.app.Activity;
import android.content.Intent;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.view.animation.DecelerateInterpolator;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * Retencao de tela (TapTrap).
 *
 * O alvo e' lancado atras de uma cortina escura de tela cheia. A cortina segura
 * a entrada por seis segundos: a janela de origem continua composta e absorve o
 * toque, de modo que um toque dado "na proxima tela" e' entregue a superficie
 * anterior.
 *
 * A cortina e' uma janela de sobreposicao (nao uma view desta activity), porque
 * quando o alvo entra em primeiro plano o kit sai de cena e levaria a view junto.
 */
public class TrapActivity extends Activity {

    private static final String TAG = "POC-TAPT";

    private WindowManager wm;
    private View cortina;
    private Handler h;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);

        String pkg = getSharedPreferences(ManagerActivity.PREFS, MODE_PRIVATE)
                .getString(ManagerActivity.K_ALVO_PKG, "");

        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(dp(40), dp(40), dp(40), dp(40));
        col.setBackgroundColor(Color.parseColor("#0A0E14"));

        TextView t = new TextView(this);
        t.setTextColor(Color.WHITE);
        t.setTextSize(15);
        t.setText("Screen hold\n\nTarget: " + pkg
                + "\n\nThe target launches behind a six-second hold. Tap during it: "
                + "the window underneath is still composed and receives the event.");
        col.addView(t);

        Button bt = new Button(this);
        bt.setText("Launch with hold");
        bt.setOnClickListener(v -> lancar(pkg));
        col.addView(bt);

        Button parar = new Button(this);
        parar.setText("Stop");
        parar.setOnClickListener(v -> terminar());
        col.addView(parar);

        setContentView(col);
        h = new Handler(Looper.getMainLooper());
    }

    private void lancar(String pkg) {
        Intent i = getPackageManager().getLaunchIntentForPackage(pkg);
        if (i == null) {
            Log.w(TAG, "no launcher activity for " + pkg);
            return;
        }
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);

        wm = (WindowManager) getSystemService(WINDOW_SERVICE);

        Cortina c = new Cortina();
        c.setAlpha(0f);

        int tipo = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                : WindowManager.LayoutParams.TYPE_PHONE;

        WindowManager.LayoutParams lp = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.MATCH_PARENT,
                tipo,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                        | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
                        | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
                        | WindowManager.LayoutParams.FLAG_DIM_BEHIND,
                PixelFormat.TRANSLUCENT);
        lp.dimAmount = 0.72f;

        cortina = c;
        try {
            wm.addView(cortina, lp);
        } catch (Exception e) {
            Log.e(TAG, "could not place the hold window: " + e);
            cortina = null;
        }

        Log.i(TAG, "hold transition started over " + pkg);
        startActivity(i);

        if (cortina != null) {
            ObjectAnimator entra = ObjectAnimator.ofFloat(cortina, View.ALPHA, 0f, 1f);
            entra.setDuration(200);
            entra.start();

            ObjectAnimator some = ObjectAnimator.ofFloat(cortina, View.ALPHA, 1f, 0f);
            some.setStartDelay(5200);
            some.setDuration(1200);
            some.setInterpolator(new DecelerateInterpolator(1.4f));
            some.start();
        }

        h.postDelayed(this::terminar, 6600);
    }

    private void terminar() {
        if (cortina != null && wm != null) {
            try {
                wm.removeView(cortina);
            } catch (Exception ignored) {
            }
            cortina = null;
        }
        finish();
    }

    /** Cortina escura com aviso legivel e um contador pulsando. */
    private class Cortina extends View {
        private final Paint fundo = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint titulo = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint corpo = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint anel = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint spinner = new Paint(Paint.ANTI_ALIAS_FLAG);
        private float pulso = 0f;
        private float giro = 0f;

        Cortina() {
            super(TrapActivity.this);

            fundo.setColor(0xF2151A22);

            titulo.setColor(0xFFFFFFFF);
            titulo.setTextSize(dp(21));
            titulo.setTypeface(Typeface.DEFAULT_BOLD);
            titulo.setTextAlign(Paint.Align.CENTER);

            corpo.setColor(0xFFB9C2D0);
            corpo.setTextSize(dp(14));
            corpo.setTextAlign(Paint.Align.CENTER);

            anel.setStyle(Paint.Style.STROKE);
            anel.setStrokeWidth(dp(3));
            anel.setColor(0xFFEA5F2A);

            spinner.setStyle(Paint.Style.STROKE);
            spinner.setStrokeWidth(dp(5));
            spinner.setStrokeCap(Paint.Cap.ROUND);
            spinner.setColor(0xFFEA5F2A);

            ObjectAnimator a = ObjectAnimator.ofFloat(this, "pulso", 0f, 1f);
            a.setDuration(1100);
            a.setRepeatCount(ObjectAnimator.INFINITE);
            a.setRepeatMode(ObjectAnimator.REVERSE);
            a.start();

            ValueAnimator g = ValueAnimator.ofFloat(0f, 360f);
            g.setDuration(1200);
            g.setRepeatCount(ValueAnimator.INFINITE);
            g.addUpdateListener(v -> { giro = (float) v.getAnimatedValue(); invalidate(); });
            g.start();
        }

        public void setPulso(float v) { pulso = v; invalidate(); }
        public float getPulso() { return pulso; }

        @Override
        protected void onDraw(Canvas c) {
            int w = getWidth(), hgt = getHeight();
            float cx = w / 2f, cy = hgt / 2f;

            c.drawRect(0, 0, w, hgt, fundo);

            // spinner girando, acima do titulo
            float r = dp(24);
            c.drawArc(cx - r, cy - dp(190) - r, cx + r, cy - dp(190) + r,
                      giro, 270, false, spinner);

            titulo.setTextSize(dp(22));
            c.drawText("Connecting", cx, cy - dp(118), titulo);

            corpo.setTextSize(dp(14));
            corpo.setColor(0xFFB9C2D0);
            c.drawText("Please wait while we load your session",
                    cx, cy - dp(88), corpo);

            // anel pulsando, bem abaixo do texto
            anel.setAlpha((int) (90 + 150 * pulso));
            float ra = dp(56) + dp(12) * pulso;
            c.drawCircle(cx, cy + dp(30), ra, anel);

            corpo.setTextSize(dp(13));
            corpo.setColor(0xFF8C97A8);
            c.drawText("tap to continue", cx, cy + dp(126), corpo);
        }
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }
}
