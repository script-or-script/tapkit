package dev.tapkit;

import android.animation.ObjectAnimator;
import android.app.Activity;
import android.content.Intent;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.View;
import android.view.animation.DecelerateInterpolator;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * Retencao de tela (TapTrap).
 *
 * O alvo e' lancado com uma transicao longa. Durante a animacao a janela de
 * origem continua composta e absorvendo entrada, de modo que um toque feito
 * "na proxima tela" e' entregue a superficie anterior.
 *
 * O teste mede se o alvo trata esse intervalo — por exemplo, ignorando toque
 * durante a animacao de entrada — ou se a acao sensivel dispara.
 */
public class TrapActivity extends Activity {

    private static final String TAG = "POC-TAPT";

    private FrameLayout raiz;
    private View cortina;
    private Handler h;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);

        String pkg = getSharedPreferences(ManagerActivity.PREFS, MODE_PRIVATE)
                .getString(ManagerActivity.K_ALVO_PKG, "");

        raiz = new FrameLayout(this);

        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(dp(48), dp(48), dp(48), dp(48));
        col.setBackgroundColor(Color.parseColor("#0B1220"));

        TextView t = new TextView(this);
        t.setTextColor(Color.WHITE);
        t.setTextSize(14);
        t.setText("Screen hold\n\nTarget: " + pkg
                + "\n\nThe target launches behind a 6 s transition. Tap during it: the "
                + "originating window is still composed and receives the event.");
        col.addView(t);

        Button bt = new Button(this);
        bt.setText("Launch with hold");
        bt.setOnClickListener(v -> lancar(pkg));
        col.addView(bt);

        Button parar = new Button(this);
        parar.setText("Stop");
        parar.setOnClickListener(v -> terminar());
        col.addView(parar);

        raiz.addView(col);
        setContentView(raiz);
        h = new Handler(Looper.getMainLooper());
    }

    private void lancar(String pkg) {
        Intent i = getPackageManager().getLaunchIntentForPackage(pkg);
        if (i == null) {
            Log.w(TAG, "no launcher activity for " + pkg);
            return;
        }
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);

        // cortina: cobre a tela por um instante e se dissocia devagar; e' o que
        // segura o toque do usuario enquanto a proxima tela "carrega"
        cortina = new Cortina();
        raiz.addView(cortina, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT));

        cortina.setAlpha(1f);
        ObjectAnimator some = ObjectAnimator.ofFloat(cortina, View.ALPHA, 1f, 0f);
        some.setDuration(6000);
        some.setInterpolator(new DecelerateInterpolator(2.2f));
        some.start();

        Log.i(TAG, "transicao de retencao iniciada sobre " + pkg);
        startActivity(i);
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);

        h.postDelayed(this::terminar, 6400);
    }

    private void terminar() {
        Log.i(TAG, "janela de retencao encerrada");
        finish();
    }

    /** Cortina que mostra que a tela anterior ainda esta "ativa". */
    private class Cortina extends View {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint texto = new Paint(Paint.ANTI_ALIAS_FLAG);
        private float pulso = 0f;

        Cortina() {
            super(TrapActivity.this);
            p.setColor(0xCC0B1220);
            texto.setColor(0xFFFFFFFF);
            texto.setTextSize(dp(15));
            texto.setTextAlign(Paint.Align.CENTER);
            ObjectAnimator a = ObjectAnimator.ofFloat(this, "pulso", 0f, 1f);
            a.setDuration(1400);
            a.setRepeatCount(ObjectAnimator.INFINITE);
            a.setRepeatMode(ObjectAnimator.REVERSE);
            a.start();
        }

        public void setPulso(float v) { pulso = v; invalidate(); }
        public float getPulso() { return pulso; }

        @Override
        protected void onDraw(Canvas c) {
            c.drawRect(0, 0, getWidth(), getHeight(), p);
            p.setAlpha((int) (60 + 120 * pulso));
            c.drawCircle(getWidth() / 2f, getHeight() / 2f, dp(26) + dp(10) * pulso, p);
            c.drawText("hold", getWidth() / 2f, getHeight() / 2f + dp(5), texto);
        }
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }
}
