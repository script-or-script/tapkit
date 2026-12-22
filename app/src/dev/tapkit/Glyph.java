package dev.tapkit;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.view.View;

/**
 * Icones do kit: vetoriais desenhados no Canvas, sem assets nem AndroidX.
 * Cada glifo e' um traco de uma cor so' (por padrao o laranja do acento), em
 * caixa 24x24 escalada para o View.
 */
public class Glyph extends View {

    public static final int BACK = 0;
    public static final int LAYER = 1;   // overlay / tapjacking
    public static final int HOLD = 2;    // cortina de transicao
    public static final int EYE = 3;     // acessibilidade (le a tela)
    public static final int TASK = 4;    // task hijack / cartao de tarefa
    public static final int TARGET = 5;  // alvo escolhido
    public static final int KEY = 6;     // campo de senha / credencial
    public static final int BOLT = 7;

    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final int kind;

    public Glyph(Context c, int kind, int color) {
        super(c);
        this.kind = kind;
        p.setColor(color);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeJoin(Paint.Join.ROUND);
        setLayerType(LAYER_TYPE_SOFTWARE, null);
    }

    @Override
    protected void onDraw(Canvas c) {
        float w = getWidth(), h = getHeight();
        float s = Math.min(w, h) / 24f;
        c.save();
        c.translate((w - 24f * s) / 2f, (h - 24f * s) / 2f);
        c.scale(s, s);
        p.setStrokeWidth(2.1f);
        switch (kind) {
            case BACK:
                c.drawLine(14.5f, 6f, 8.5f, 12f, p);
                c.drawLine(8.5f, 12f, 14.5f, 18f, p);
                break;
            case LAYER:
                layer(c);
                break;
            case HOLD:
                hold(c);
                break;
            case EYE:
                eye(c);
                break;
            case TASK:
                task(c);
                break;
            case TARGET:
                target(c);
                break;
            case KEY:
                key(c);
                break;
            case BOLT:
                bolt(c);
                break;
            default:
                break;
        }
        c.restore();
    }

    /** Duas camadas: a de baixo e a que cobre (com o anel de toque). */
    private void layer(Canvas c) {
        c.drawRoundRect(new RectF(3f, 6.5f, 17f, 17.5f), 2.5f, 2.5f, p);
        c.drawRoundRect(new RectF(7f, 3.5f, 21f, 14.5f), 2.5f, 2.5f, p);
        c.drawCircle(16f, 10.5f, 2f, p);
        c.drawLine(16f, 10.5f, 16f, 13.8f, p);
    }

    /** Cortina de transicao: retangulo cheio com o tempo (ampulheta). */
    private void hold(Canvas c) {
        c.drawRoundRect(new RectF(3.5f, 3.5f, 20.5f, 20.5f), 3f, 3f, p);
        Path a = new Path();
        a.moveTo(8f, 8f);
        a.lineTo(16f, 8f);
        a.lineTo(12f, 12f);
        a.close();
        c.drawPath(a, p);
        Path b = new Path();
        b.moveTo(8f, 16f);
        b.lineTo(16f, 16f);
        b.lineTo(12f, 12f);
        b.close();
        c.drawPath(b, p);
    }

    /** Olho: a arvore de acessibilidade enxergando a tela. */
    private void eye(Canvas c) {
        Path o = new Path();
        o.moveTo(2.5f, 12f);
        o.quadTo(12f, 3.5f, 21.5f, 12f);
        o.quadTo(12f, 20.5f, 2.5f, 12f);
        o.close();
        c.drawPath(o, p);
        c.drawCircle(12f, 12f, 3.2f, p);
        c.drawCircle(12f, 12f, 0.9f, fill());
    }

    /** Cartao de tarefa (Recentes): janela atras do cartao. */
    private void task(Canvas c) {
        c.drawRoundRect(new RectF(5.5f, 3.5f, 20.5f, 16.5f), 2.5f, 2.5f, p);
        c.drawRoundRect(new RectF(2.5f, 8f, 15.5f, 20.5f), 2.5f, 2.5f, p);
        c.drawLine(6.5f, 12.5f, 11.5f, 12.5f, p);
        c.drawLine(6.5f, 16f, 10f, 16f, p);
    }

    /** Alvo: mira com ponto central. */
    private void target(Canvas c) {
        c.drawCircle(12f, 12f, 8.5f, p);
        c.drawCircle(12f, 12f, 4.2f, p);
        c.drawCircle(12f, 12f, 1.1f, fill());
        c.drawLine(12f, 1.8f, 12f, 5f, p);
        c.drawLine(12f, 19f, 12f, 22.2f, p);
        c.drawLine(1.8f, 12f, 5f, 12f, p);
        c.drawLine(19f, 12f, 22.2f, 12f, p);
    }

    /** Chave: o campo de senha que o servico le. */
    private void key(Canvas c) {
        c.drawCircle(7.8f, 15.2f, 3.8f, p);
        c.drawLine(10.6f, 12.4f, 19.5f, 3.5f, p);
        c.drawLine(16.6f, 6.4f, 19f, 8.8f, p);
        c.drawLine(14.2f, 8.8f, 15.8f, 10.4f, p);
    }

    private void bolt(Canvas c) {
        Path b = new Path();
        b.moveTo(13.5f, 3f);
        b.lineTo(5.5f, 13.5f);
        b.lineTo(11.5f, 13.5f);
        b.lineTo(10.5f, 21f);
        b.lineTo(18.5f, 10.5f);
        b.lineTo(12.5f, 10.5f);
        b.close();
        c.drawPath(b, p);
    }

    private Paint fill() {
        Paint f = new Paint(p);
        f.setStyle(Paint.Style.FILL);
        return f;
    }
}
