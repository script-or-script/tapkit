package dev.tapkit;

import android.accessibilityservice.AccessibilityService;
import android.content.SharedPreferences;
import android.os.Build;
import android.util.Log;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;

import java.util.ArrayDeque;

/**
 * Servico de acessibilidade usado no teste autorizado.
 *
 * Quando a janela em foco e' a do alvo escolhido, percorre a arvore e registra
 * o texto visivel, o tipo de cada campo e se o conteudo sensivel esta exposto.
 * A saida vai para o log com a etiqueta POC-A11Y, para leitura por
 * `adb logcat -s POC-A11Y`.
 *
 * O que o teste mede: se o alvo declara android:accessibilityDataSensitive e
 * trata os campos de credencial como dados fora da arvore. Sem essa defesa, um
 * servico comum le o que a tela mostra.
 */
public class A11yService extends AccessibilityService {

    private static final String TAG = "POC-A11Y";
    private static final int LIMITE = 80;

    private String alvo;

    @Override
    protected void onServiceConnected() {
        super.onServiceConnected();
        SharedPreferences p = getSharedPreferences(ManagerActivity.PREFS, MODE_PRIVATE);
        alvo = p.getString(ManagerActivity.K_ALVO_PKG, "");
        Log.i(TAG, "servico conectado; alvo = " + alvo);
    }

    @Override
    public void onAccessibilityEvent(AccessibilityEvent ev) {
        if (ev == null || ev.getPackageName() == null) {
            return;
        }
        if (alvo == null || alvo.isEmpty() || !alvo.equals(ev.getPackageName().toString())) {
            return;
        }
        AccessibilityNodeInfo raiz = getRootInActiveWindow();
        if (raiz == null) {
            return;
        }

        StringBuilder sb = new StringBuilder();
        sb.append("janela=").append(ev.getClassName())
          .append(" tipo=").append(ev.getEventType()).append('\n');

        ArrayDeque<AccessibilityNodeInfo> fila = new ArrayDeque<>();
        fila.add(raiz);
        int nos = 0, comTexto = 0, campos = 0;
        while (!fila.isEmpty() && nos < LIMITE) {
            AccessibilityNodeInfo n = fila.poll();
            nos++;
            CharSequence txt = n.getText();
            CharSequence desc = n.getContentDescription();
            // getHintText() existe a partir da API 26
            CharSequence hint = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                    ? n.getHintText() : null;
            if (txt != null && txt.length() > 0) {
                comTexto++;
                sb.append("  texto: ").append(txt).append('\n');
            }
            if (desc != null && desc.length() > 0) {
                sb.append("  descricao: ").append(desc).append('\n');
            }
            if (hint != null && hint.length() > 0) {
                sb.append("  hint: ").append(hint).append('\n');
            }
            if (n.isEditable() || n.isPassword()) {
                campos++;
                sb.append("  campo editavel=").append(n.isEditable())
                  .append(" senha=").append(n.isPassword())
                  .append(" classe=").append(n.getClassName()).append('\n');
            }
            for (int i = 0; i < n.getChildCount(); i++) {
                AccessibilityNodeInfo f = n.getChild(i);
                if (f != null) {
                    fila.add(f);
                }
            }
        }
        sb.append("resumo: nos=").append(nos)
          .append(" comTexto=").append(comTexto)
          .append(" campos=").append(campos);
        Log.i(TAG, sb.toString());
    }

    @Override
    public void onInterrupt() {
    }
}
