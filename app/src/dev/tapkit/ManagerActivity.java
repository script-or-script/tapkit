package dev.tapkit;

import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Gerenciador do kit de teste de superficie de interface.
 *
 * Le os pacotes instalados no aparelho e mostra os que tem activity de
 * lancamento. A escolha e' guardada em preferencias e consumida por
 * OverlayActivity, A11yService e TrapActivity em runtime.
 *
 * O unico vetor que nao aceita alvo em runtime e' o taskAffinity do
 * StrandHogg: ele e' atributo de manifesto, fixado no build. Por isso o
 * gerenciador mostra o comando de build para aquele alvo, em vez de fingir
 * que consegue trocar a afinidade com o app instalado.
 */
public class ManagerActivity extends Activity {

    static final String PREFS = "pockit";
    static final String K_ALVO_PKG = "alvo_pkg";
    static final String K_ALVO_LABEL = "alvo_label";

    private LinearLayout lista;
    private EditText filtro;
    private TextView selecionado;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);

        LinearLayout raiz = new LinearLayout(this);
        raiz.setOrientation(LinearLayout.VERTICAL);
        raiz.setBackgroundColor(Color.parseColor("#0B1220"));
        int pad = dp(16);
        raiz.setPadding(pad, pad, pad, pad);

        TextView titulo = new TextView(this);
        titulo.setText("TAP KIT");
        titulo.setTextColor(Color.WHITE);
        titulo.setTextSize(24);
        raiz.addView(titulo);

        TextView sub = new TextView(this);
        sub.setText("Escolha o aplicativo alvo. A escolha vale para os testes de "
                + "sobreposicao, acessibilidade e retencao de tela.");
        sub.setTextColor(Color.parseColor("#9AA7B8"));
        sub.setTextSize(12);
        sub.setPadding(0, dp(4), 0, dp(12));
        raiz.addView(sub);

        selecionado = new TextView(this);
        selecionado.setTextColor(Color.parseColor("#7ED6A5"));
        selecionado.setTextSize(13);
        selecionado.setPadding(0, 0, 0, dp(10));
        raiz.addView(selecionado);

        filtro = new EditText(this);
        filtro.setHint("filtrar por nome ou pacote");
        filtro.setTextColor(Color.WHITE);
        filtro.setHintTextColor(Color.parseColor("#67748A"));
        filtro.setSingleLine(true);
        raiz.addView(filtro);

        ScrollView sc = new ScrollView(this);
        lista = new LinearLayout(this);
        lista.setOrientation(LinearLayout.VERTICAL);
        lista.setPadding(0, dp(8), 0, dp(8));
        sc.addView(lista);
        raiz.addView(sc, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        raiz.addView(botao("Sobreposicao (tapjacking)", () -> abrir(OverlayActivity.class)));
        raiz.addView(botao("Retencao de tela (TapTrap)", () -> abrir(TrapActivity.class)));
        raiz.addView(botao("Instrucoes de acessibilidade", this::mostrarA11y));
        raiz.addView(botao("Comando de StrandHogg para este alvo", this::mostrarStrand));

        setContentView(raiz);

        filtro.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int a, int b2, int c) {}
            public void onTextChanged(CharSequence s, int a, int b2, int c) { recarregar(); }
            public void afterTextChanged(Editable s) {}
        });

        mostrarSelecionado();
        recarregar();
    }

    @Override
    protected void onResume() {
        super.onResume();
        mostrarSelecionado();
    }

    private Button botao(String texto, Runnable acao) {
        Button bt = new Button(this);
        bt.setText(texto);
        bt.setOnClickListener(v -> acao.run());
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(6);
        bt.setLayoutParams(lp);
        return bt;
    }

    private void abrir(Class<?> c) {
        String pkg = prefs().getString(K_ALVO_PKG, "");
        if (pkg == null || pkg.isEmpty()) {
            aviso("Escolha um alvo primeiro.");
            return;
        }
        startActivity(new Intent(this, c));
    }

    private void mostrarSelecionado() {
        String pkg = prefs().getString(K_ALVO_PKG, "");
        String lbl = prefs().getString(K_ALVO_LABEL, "");
        if (pkg == null || pkg.isEmpty()) {
            selecionado.setText("Alvo: (nenhum)");
        } else {
            selecionado.setText("Alvo: " + lbl + "\n" + pkg);
        }
    }

    private void recarregar() {
        lista.removeAllViews();
        String q = filtro.getText().toString().trim().toLowerCase();
        PackageManager pm = getPackageManager();

        List<ApplicationInfo> apps = pm.getInstalledApplications(PackageManager.GET_META_DATA);
        List<ApplicationInfo> comLauncher = new ArrayList<>();
        for (ApplicationInfo ai : apps) {
            if (pm.getLaunchIntentForPackage(ai.packageName) != null) {
                comLauncher.add(ai);
            }
        }
        Collections.sort(comLauncher, (a, b) -> String.CASE_INSENSITIVE_ORDER.compare(
                a.loadLabel(pm).toString(), b.loadLabel(pm).toString()));

        String escolhido = prefs().getString(K_ALVO_PKG, "");

        for (ApplicationInfo ai : comLauncher) {
            String nome = ai.loadLabel(pm).toString();
            String pkg = ai.packageName;
            if (!q.isEmpty()
                    && !nome.toLowerCase().contains(q)
                    && !pkg.toLowerCase().contains(q)) {
                continue;
            }
            TextView t = new TextView(this);
            t.setText((pkg.equals(escolhido) ? "✓  " : "     ") + nome + "\n     " + pkg);
            t.setTextColor(pkg.equals(escolhido) ? Color.parseColor("#7ED6A5") : Color.WHITE);
            t.setTextSize(13);
            t.setPadding(dp(10), dp(10), dp(10), dp(10));
            t.setBackgroundColor(pkg.equals(escolhido)
                    ? Color.parseColor("#16304A") : Color.parseColor("#111C2E"));
            t.setOnClickListener(v -> {
                prefs().edit()
                        .putString(K_ALVO_PKG, pkg)
                        .putString(K_ALVO_LABEL, nome)
                        .apply();
                mostrarSelecionado();
                recarregar();
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.bottomMargin = dp(4);
            lista.addView(t, lp);
        }

        if (lista.getChildCount() == 0) {
            TextView vazio = new TextView(this);
            vazio.setText("Nenhum aplicativo com activity de lancamento corresponde ao filtro.");
            vazio.setTextColor(Color.parseColor("#9AA7B8"));
            vazio.setTextSize(12);
            lista.addView(vazio);
        }
    }

    private void mostrarA11y() {
        String pkg = prefs().getString(K_ALVO_PKG, "");
        StringBuilder sb = new StringBuilder();
        sb.append("O servico de acessibilidade le a arvore da tela do alvo.\n\n");
        sb.append("1. Ajustes > Acessibilidade > TAP KIT > ativar.\n");
        sb.append("2. Abra o aplicativo alvo.\n");
        sb.append("3. O que for lido aparece no registro:\n\n");
        sb.append("   adb logcat -s POC-A11Y\n\n");
        sb.append("Alvo configurado: ").append(pkg);
        aviso(sb.toString());
    }

    private void mostrarStrand() {
        String pkg = prefs().getString(K_ALVO_PKG, "");
        if (pkg == null || pkg.isEmpty()) {
            aviso("Escolha um alvo primeiro.");
            return;
        }
        String cmd = "./build.ps1 -Target " + pkg + " -Variant hijack\n"
                + "adb install -r -d out\\pockit-hijack.apk\n"
                + "adb shell am start -n dev.tapkit/.HijackActivity";
        aviso("A afinidade de tarefa e' atributo de manifesto: nao muda no app "
                + "instalado. Compile o APK com o alvo escolhido:\n\n" + cmd);
    }

    private void aviso(String s) {
        new android.app.AlertDialog.Builder(this)
                .setTitle("TAP KIT")
                .setMessage(s)
                .setPositiveButton("OK", null)
                .show();
    }

    private SharedPreferences prefs() {
        return getSharedPreferences(PREFS, MODE_PRIVATE);
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }
}
