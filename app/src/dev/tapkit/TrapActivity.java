package dev.tapkit;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * Retencao de tela (TapTrap).
 *
 * A activity do alvo e' lancada com uma transicao de animacao longa. Durante a
 * animacao a janela de origem permanece composta na tela e absorve os toques
 * seguintes, de modo que um toque feito "na tela seguinte" e' entregue a
 * superficie anterior. O Teste e' se o alvo trata o caso com protecao de
 * transicao (por exemplo, nao aceitando toque durante a animacao de entrada)
 * ou se a acao sensivel e' disparada.
 *
 * O numero de segundos vem do recurso hold.xml e pode ser conferido no log.
 */
public class TrapActivity extends Activity {

    private static final String TAG = "POC-TAPT";

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);

        String pkg = getSharedPreferences(ManagerActivity.PREFS, MODE_PRIVATE)
                .getString(ManagerActivity.K_ALVO_PKG, "");

        LinearLayout raiz = new LinearLayout(this);
        raiz.setOrientation(LinearLayout.VERTICAL);
        raiz.setPadding(48, 48, 48, 48);

        TextView t = new TextView(this);
        t.setTextSize(14);
        t.setText("Retencao de tela\n\nAlvo: " + pkg
                + "\n\nO alvo sera lancado com animacao de retencao. Toque na area "
                + "durante a transicao para observar a entrega do evento.");
        raiz.addView(t);

        Button bt = new Button(this);
        bt.setText("Lancar com retencao");
        bt.setOnClickListener(v -> lancar(pkg));
        raiz.addView(bt);

        setContentView(raiz);
    }

    private void lancar(String pkg) {
        Intent i = getPackageManager().getLaunchIntentForPackage(pkg);
        if (i == null) {
            Log.w(TAG, "sem activity de lancamento para " + pkg);
            return;
        }
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        try {
            startActivity(i);
            overridePendingTransition(R.anim.hold, android.R.anim.fade_out);
            Log.i(TAG, "transicao de retencao aplicada sobre " + pkg);
        } catch (Exception e) {
            Log.e(TAG, "falha: " + e.getMessage());
            return;
        }
        new Handler(Looper.getMainLooper()).postDelayed(() -> {
            Log.i(TAG, "janela de retencao encerrada");
            finish();
        }, 6200);
    }
}
