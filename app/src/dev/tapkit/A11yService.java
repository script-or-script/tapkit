package dev.tapkit;

import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.AccessibilityServiceInfo;
import android.content.SharedPreferences;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.graphics.PixelFormat;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;

import java.util.ArrayDeque;

/**
 * Servico de acessibilidade usado no teste autorizado.
 *
 * Percorre a arvore da janela ativa do alvo e mostra, numa camada flutuante,
 * exatamente o que um servico comum consegue ler: textos, dicas de campo e se
 * o campo e' de senha. O que aparece nessa camada e' o que o servico enxerga —
 * nada e' inventado.
 *
 * O teste mede se o alvo declara android:accessibilityDataSensitive e mantem
 * os campos de credencial fora da arvore. Sem essa defesa, o conteudo da tela
 * deixa de ser privado para qualquer servico habilitado.
 */
public class A11yService extends AccessibilityService {

    private static final String TAG = "POC-A11Y";
    private static final int LIMITE = 60;

    private String alvo;
    private WindowManager wm;
    private View painel;

    @Override
    protected void onServiceConnected() {
        super.onServiceConnected();
        SharedPreferences p = getSharedPreferences(ManagerActivity.PREFS, MODE_PRIVATE);
        alvo = p.getString(ManagerActivity.K_ALVO_PKG, "");
        AccessibilityServiceInfo info = getServiceInfo();
        if (info != null) {
            info.flags |= AccessibilityServiceInfo.FLAG_RETRIEVE_INTERACTIVE_WINDOWS;
            setServiceInfo(info);
        }
        Log.i(TAG, "servico conectado; alvo = " + alvo);
    }

    @Override
    public void onAccessibilityEvent(AccessibilityEvent ev) {
        if (ev == null || ev.getPackageName() == null) {
            return;
        }
        String pkg = ev.getPackageName().toString();
        if (alvo == null || alvo.isEmpty() || !alvo.equals(pkg)) {
            return;
        }
        AccessibilityNodeInfo raiz = getRootInActiveWindow();
        if (raiz == null) {
            return;
        }
        StringBuilder sb = new StringBuilder();
        int nos = 0, comTexto = 0, campos = 0;

        ArrayDeque<AccessibilityNodeInfo> fila = new ArrayDeque<>();
        fila.add(raiz);
        while (!fila.isEmpty() && nos < LIMITE) {
            AccessibilityNodeInfo n = fila.poll();
            nos++;
            CharSequence txt = n.getText();
            CharSequence desc = n.getContentDescription();
            // getHintText() existe a partir da API 26
            CharSequence hint = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                    ? n.getHintText() : null;

            boolean sensivel = n.isEditable() || n.isPassword();
            if (txt != null && txt.length() > 0) {
                comTexto++;
                sb.append(sensivel ? "● " : "• ").append(txt).append('\n');
            }
            if (desc != null && desc.length() > 0) {
                sb.append("• ").append(desc).append('\n');
            }
            if (hint != null && hint.length() > 0) {
                sb.append("• ").append(hint).append('\n');
            }
            if (sensivel) {
                campos++;
                sb.append("   field: editable=").append(n.isEditable())
                  .append(" password=").append(n.isPassword()).append('\n');
            }
            for (int i = 0; i < n.getChildCount(); i++) {
                AccessibilityNodeInfo f = n.getChild(i);
                if (f != null) {
                    fila.add(f);
                }
            }
        }
        sb.append('\n').append(nos).append(" nodes · ")
          .append(comTexto).append(" readable · ")
          .append(campos).append(" fields");

        final String corpo = sb.toString();
        new Handler(Looper.getMainLooper()).post(() -> mostrar(pkg, corpo));
        Log.i(TAG, "janela=" + ev.getClassName() + "\n" + corpo);
    }

    private void mostrar(String pkg, String corpo) {
        if (wm == null) {
            wm = (WindowManager) getSystemService(WINDOW_SERVICE);
        }

        if (painel == null) {
            painel = new Painel();
            int tipo = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                    ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                    : WindowManager.LayoutParams.TYPE_PHONE;
            WindowManager.LayoutParams lp = new WindowManager.LayoutParams(
                    WindowManager.LayoutParams.MATCH_PARENT,
                    WindowManager.LayoutParams.WRAP_CONTENT,
                    tipo,
                    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                            | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
                            | WindowManager.LayoutParams.FLAG_DIM_BEHIND,
                    PixelFormat.TRANSLUCENT);
            lp.gravity = Gravity.BOTTOM;
            lp.dimAmount = 0.55f;
            try {
                wm.addView(painel, lp);
            } catch (Exception e) {
                Log.e(TAG, "could not show the panel: " + e);
                painel = null;
                return;
            }
        }
        ((Painel) painel).atualizar("CAPTURED FROM " + pkg + "  \u00b7  by TAP KIT", corpo);
    }

    /**
     * Painel desenhado num Canvas.
     *
     * Uma janela de sobreposicao herda alpha do sistema, o que deixava o fundo
     * do alvo atravessar e derrotava o contraste do texto. Desenhar num Canvas
     * garante fundo solido: o que esta atras nao influencia a leitura.
     */
    private class Painel extends View {
        private final Paint fundo = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint titulo = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint linha = new Paint(Paint.ANTI_ALIAS_FLAG);
        private String[] texto = new String[0];
        private String cabecalho = "";

        Painel() {
            super(A11yService.this);
            fundo.setColor(Ui.SURFACE);
            titulo.setColor(Ui.ACCENT);
            titulo.setTextSize(dp(12));
            titulo.setTypeface(Typeface.DEFAULT_BOLD);
            linha.setTextSize(dp(10));
            linha.setTypeface(Typeface.MONOSPACE);
        }

        void atualizar(String cab, String corpo) {
            cabecalho = cab;
            texto = corpo.split("\n");
            requestLayout();
            invalidate();
        }

        @Override
        protected void onMeasure(int larguraSpec, int alturaSpec) {
            int largura = MeasureSpec.getSize(larguraSpec);
            if (largura == 0) {
                largura = getResources().getDisplayMetrics().widthPixels;
            }
            // Painel enxuto: cabecalho, linhas e rodape. A altura cabe em telas
            // 16:9 sem cobrir o formulario do alvo que esta sendo lido.
            int altura = dp(36) + texto.length * dp(18) + dp(14);
            altura = Math.min(altura, (int) (getResources().getDisplayMetrics().heightPixels * 0.42));
            setMeasuredDimension(largura, altura);
        }

        @Override
        protected void onDraw(Canvas c) {
            int w = getWidth(), h = getHeight();
            c.drawColor(Ui.SURFACE);

            // faixa superior, separando do aplicativo
            Paint barra = new Paint();
            barra.setColor(Ui.ACCENT);
            c.drawRect(0, 0, w, dp(3), barra);

            c.drawText(cabecalho, dp(16), dp(23), titulo);

            float y = dp(43);
            for (String l : texto) {
                if (l.trim().isEmpty()) {
                    continue;
                }
                if (y > h - dp(8)) {
                    break;
                }
                boolean sensivel = l.startsWith("\u25CF") || l.startsWith("   field");
                linha.setColor(sensivel ? Ui.WARN : Ui.TEXT);
                if (l.contains(" nodes \u00b7 ")) {
                    linha.setColor(Ui.TEXT_2);
                }
                c.drawText(l, dp(16), y, linha);
                y += dp(17);
            }
        }
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }

    @Override
    public void onInterrupt() {
    }

    @Override
    public void onDestroy() {
        if (painel != null && wm != null) {
            try {
                wm.removeView(painel);
            } catch (Exception ignored) {
            }
        }
        super.onDestroy();
    }
}
