package com.vitor.avisoapps;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * Desenha as duas janelas por cima de qualquer app:
 *  - mostrarJanela: janela futurista azul com a mensagem do Vitor
 *  - mostrarAviso: notificação curtinha no topo (some em 3 s)
 */
public class Overlay {

    private static final Handler H = new Handler(Looper.getMainLooper());
    private static final long DURACAO_AVISO_MS = 3000;

    private static final int CIANO = 0xFF3DD6FF;
    private static final int CIANO_CLARO = 0xFFE6FBFF;

    private static View janelaAtual;
    private static View avisoAtual;
    private static Runnable fecharAviso;

    private static int dp(Context c, float v) {
        return Math.round(v * c.getResources().getDisplayMetrics().density);
    }

    private static WindowManager wm(Context c) {
        return (WindowManager) c.getSystemService(Context.WINDOW_SERVICE);
    }

    // =====================================================
    //  JANELA DA MENSAGEM
    // =====================================================

    public static void mostrarJanela(final Context ctx, String nomeApp, String mensagem) {
        fecharJanela(ctx);

        FrameLayout raiz = new FrameLayout(ctx);
        raiz.setBackgroundColor(0xB0000814);
        raiz.setClickable(true);

        HudCard card = new HudCard(ctx);

        LinearLayout col = new LinearLayout(ctx);
        col.setOrientation(LinearLayout.VERTICAL);

        TextView topo = new TextView(ctx);
        topo.setText("◢  AVISO DO SISTEMA  ◣");
        topo.setTextColor(CIANO);
        topo.setTextSize(12);
        topo.setLetterSpacing(0.15f);
        topo.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        col.addView(topo);

        TextView nome = new TextView(ctx);
        nome.setText(nomeApp.toUpperCase());
        nome.setTextColor(0xFFFFFFFF);
        nome.setTextSize(26);
        nome.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        nome.setShadowLayer(dp(ctx, 8), 0, 0, CIANO);
        LinearLayout.LayoutParams lpNome = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lpNome.topMargin = dp(ctx, 8);
        col.addView(nome, lpNome);

        View div = new View(ctx);
        div.setBackgroundColor(CIANO);
        LinearLayout.LayoutParams lpDiv = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(ctx, 2));
        lpDiv.topMargin = dp(ctx, 12);
        lpDiv.bottomMargin = dp(ctx, 16);
        col.addView(div, lpDiv);

        TextView msg = new TextView(ctx);
        msg.setText(mensagem);
        msg.setTextColor(CIANO_CLARO);
        msg.setTextSize(19);
        msg.setLineSpacing(0, 1.15f);
        col.addView(msg);

        TextView botao = new TextView(ctx);
        botao.setText("ENTENDIDO");
        botao.setTextColor(0xFF04122E);
        botao.setTextSize(15);
        botao.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        botao.setLetterSpacing(0.12f);
        botao.setGravity(Gravity.CENTER);
        GradientDrawable fundoBotao = new GradientDrawable();
        fundoBotao.setColor(CIANO);
        fundoBotao.setCornerRadius(dp(ctx, 8));
        botao.setBackground(fundoBotao);
        botao.setPadding(0, dp(ctx, 12), 0, dp(ctx, 12));
        botao.setOnClickListener(v -> fecharJanela(ctx));
        LinearLayout.LayoutParams lpBotao = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lpBotao.topMargin = dp(ctx, 24);
        col.addView(botao, lpBotao);

        card.addView(col, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        FrameLayout.LayoutParams lpCard = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.CENTER);
        lpCard.leftMargin = dp(ctx, 16);
        lpCard.rightMargin = dp(ctx, 16);
        raiz.addView(card, lpCard);

        WindowManager.LayoutParams lp = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT);

        try {
            wm(ctx).addView(raiz, lp);
            janelaAtual = raiz;

            // Animação de entrada
            card.setAlpha(0f);
            card.setScaleY(0.6f);
            card.setScaleX(0.96f);
            card.animate().alpha(1f).scaleY(1f).scaleX(1f).setDuration(250).start();
        } catch (Exception e) {
            janelaAtual = null;
        }
    }

    private static void fecharJanela(Context ctx) {
        if (janelaAtual != null) {
            try {
                wm(ctx).removeView(janelaAtual);
            } catch (Exception ignored) { }
            janelaAtual = null;
        }
    }

    // =====================================================
    //  AVISO CURTINHO NO TOPO
    // =====================================================

    public static void mostrarAviso(final Context ctx, String texto) {
        removerAviso(ctx);

        TextView tv = new TextView(ctx);
        tv.setText(texto);
        tv.setTextColor(CIANO_CLARO);
        tv.setTextSize(15);
        tv.setGravity(Gravity.CENTER);
        tv.setPadding(dp(ctx, 18), dp(ctx, 12), dp(ctx, 18), dp(ctx, 12));

        GradientDrawable fundo = new GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{0xF2123A8C, 0xF2040C26});
        fundo.setCornerRadius(dp(ctx, 12));
        fundo.setStroke(dp(ctx, 2), CIANO);
        tv.setBackground(fundo);

        WindowManager.LayoutParams lp = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                        | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
                        | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT);
        lp.gravity = Gravity.TOP | Gravity.CENTER_HORIZONTAL;
        lp.y = dp(ctx, 48);
        lp.horizontalMargin = 0.04f;

        try {
            wm(ctx).addView(tv, lp);
            avisoAtual = tv;

            tv.setAlpha(0f);
            tv.setTranslationY(-dp(ctx, 40));
            tv.animate().alpha(1f).translationY(0).setDuration(250).start();

            fecharAviso = () -> {
                final View v = avisoAtual;
                if (v == null) return;
                v.animate().alpha(0f).setDuration(250)
                        .withEndAction(() -> removerAviso(ctx)).start();
            };
            H.postDelayed(fecharAviso, DURACAO_AVISO_MS);
        } catch (Exception e) {
            avisoAtual = null;
        }
    }

    private static void removerAviso(Context ctx) {
        if (fecharAviso != null) {
            H.removeCallbacks(fecharAviso);
            fecharAviso = null;
        }
        if (avisoAtual != null) {
            try {
                wm(ctx).removeView(avisoAtual);
            } catch (Exception ignored) { }
            avisoAtual = null;
        }
    }

    // =====================================================
    //  CARTÃO DESENHADO: fundo azul, linhas de scan, cantos neon
    // =====================================================

    static class HudCard extends FrameLayout {
        private final Paint fundo = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint borda = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint canto = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint linha = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final float d;

        HudCard(Context c) {
            super(c);
            d = c.getResources().getDisplayMetrics().density;
            setWillNotDraw(false);
            setLayerType(LAYER_TYPE_SOFTWARE, null);
            int p = Math.round(26 * d);
            setPadding(p, p, p, p);

            borda.setStyle(Paint.Style.STROKE);
            borda.setStrokeWidth(2 * d);
            borda.setColor(CIANO);
            borda.setShadowLayer(10 * d, 0, 0, CIANO);

            canto.setStyle(Paint.Style.STROKE);
            canto.setStrokeWidth(5 * d);
            canto.setColor(CIANO_CLARO);
            canto.setStrokeCap(Paint.Cap.SQUARE);

            linha.setColor(0x183DD6FF);
            linha.setStrokeWidth(1 * d);
        }

        @Override
        protected void onDraw(Canvas c) {
            float m = 8 * d;
            float w = getWidth();
            float h = getHeight();
            float raio = 14 * d;
            RectF r = new RectF(m, m, w - m, h - m);

            fundo.setShader(new LinearGradient(0, 0, 0, h,
                    0xF2123A8C, 0xF2040C26, Shader.TileMode.CLAMP));
            c.drawRoundRect(r, raio, raio, fundo);

            // Linhas de scan, recortadas dentro do cartão
            c.save();
            Path clip = new Path();
            clip.addRoundRect(r, raio, raio, Path.Direction.CW);
            c.clipPath(clip);
            for (float y = m; y < h - m; y += 6 * d) {
                c.drawLine(m, y, w - m, y, linha);
            }
            c.restore();

            c.drawRoundRect(r, raio, raio, borda);

            // Cantos neon
            float L = 30 * d;
            float o = 2 * d;
            c.drawLine(m - o, m + L, m - o, m - o, canto);
            c.drawLine(m - o, m - o, m + L, m - o, canto);
            c.drawLine(w - m + o, m + L, w - m + o, m - o, canto);
            c.drawLine(w - m + o, m - o, w - m - L, m - o, canto);
            c.drawLine(m - o, h - m - L, m - o, h - m + o, canto);
            c.drawLine(m - o, h - m + o, m + L, h - m + o, canto);
            c.drawLine(w - m + o, h - m - L, w - m + o, h - m + o, canto);
            c.drawLine(w - m + o, h - m + o, w - m - L, h - m + o, canto);
        }
    }
}
