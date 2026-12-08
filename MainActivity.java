package com.vitor.avisoapps;

import android.content.Intent;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.provider.Settings;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AbsListView;
import android.widget.BaseAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Tela principal: status da permissão, liga/desliga, intervalos
 * de tempo e a lista de apps para o Vitor escrever as mensagens.
 */
public class MainActivity extends AppCompatActivity {

    private static final int FUNDO = 0xFF04122E;
    private static final int CARTAO = 0xFF0B2352;
    private static final int CIANO = 0xFF3DD6FF;
    private static final int CIANO_CLARO = 0xFFE6FBFF;
    private static final int CINZA = 0xFF8FA6C9;

    private Config config;
    private final List<AppUtils.AppInfo> todos = new ArrayList<>();
    private final List<AppUtils.AppInfo> filtrados = new ArrayList<>();
    private BaseAdapter adapter;

    private TextView status;
    private Button btnPermissao;
    private EditText campoIntervalos;
    private String busca = "";

    private int dp(float v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        config = new Config(this);

        LinearLayout raiz = new LinearLayout(this);
        raiz.setOrientation(LinearLayout.VERTICAL);
        raiz.setBackgroundColor(FUNDO);
        raiz.setPadding(dp(16), dp(36), dp(16), 0);

        // ---------- Título ----------
        TextView titulo = new TextView(this);
        titulo.setText("◢ AVISO APPS ◣");
        titulo.setTextColor(CIANO);
        titulo.setTextSize(22);
        titulo.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        titulo.setShadowLayer(dp(8), 0, 0, CIANO);
        raiz.addView(titulo);

        // ---------- Status da permissão ----------
        status = new TextView(this);
        status.setTextSize(14);
        status.setPadding(0, dp(10), 0, dp(6));
        raiz.addView(status);

        btnPermissao = botao("ATIVAR PERMISSÃO DE ACESSIBILIDADE");
        btnPermissao.setOnClickListener(v ->
                startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));
        raiz.addView(btnPermissao, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        // ---------- Liga / desliga ----------
        Switch sw = new Switch(this);
        sw.setText("Avisos ligados");
        sw.setTextColor(CIANO_CLARO);
        sw.setTextSize(16);
        sw.setChecked(config.isAtivo());
        sw.setPadding(0, dp(12), 0, dp(4));
        sw.setOnCheckedChangeListener((b, ligado) -> config.setAtivo(ligado));
        raiz.addView(sw);

        // ---------- Intervalos ----------
        TextView rotuloInt = new TextView(this);
        rotuloInt.setText("Avisar após quantos minutos seguidos (separe por vírgula):");
        rotuloInt.setTextColor(CINZA);
        rotuloInt.setTextSize(13);
        rotuloInt.setPadding(0, dp(10), 0, dp(4));
        raiz.addView(rotuloInt);

        LinearLayout linhaInt = new LinearLayout(this);
        linhaInt.setOrientation(LinearLayout.HORIZONTAL);
        linhaInt.setGravity(Gravity.CENTER_VERTICAL);

        campoIntervalos = campo();
        campoIntervalos.setInputType(InputType.TYPE_CLASS_TEXT);
        campoIntervalos.setSingleLine(true);
        campoIntervalos.setText(textoIntervalos());
        linhaInt.addView(campoIntervalos, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        Button salvarInt = botao("SALVAR");
        salvarInt.setOnClickListener(v -> salvarIntervalos());
        LinearLayout.LayoutParams lpSalvar = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lpSalvar.leftMargin = dp(8);
        linhaInt.addView(salvarInt, lpSalvar);
        raiz.addView(linhaInt);

        // ---------- Busca ----------
        TextView rotuloApps = new TextView(this);
        rotuloApps.setText("Toque num app para escrever a mensagem dele:");
        rotuloApps.setTextColor(CINZA);
        rotuloApps.setTextSize(13);
        rotuloApps.setPadding(0, dp(16), 0, dp(4));
        raiz.addView(rotuloApps);

        EditText campoBusca = campo();
        campoBusca.setHint("Buscar app...");
        campoBusca.setSingleLine(true);
        campoBusca.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) { }
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) { }
            @Override public void afterTextChanged(Editable s) {
                busca = s.toString().trim().toLowerCase(Locale.getDefault());
                filtrar();
            }
        });
        raiz.addView(campoBusca);

        // ---------- Lista de apps ----------
        ListView lista = new ListView(this);
        lista.setDividerHeight(0);
        lista.setPadding(0, dp(8), 0, dp(16));
        lista.setClipToPadding(false);
        adapter = new BaseAdapter() {
            @Override public int getCount() { return filtrados.size(); }
            @Override public Object getItem(int i) { return filtrados.get(i); }
            @Override public long getItemId(int i) { return i; }
            @Override public View getView(int i, View convert, ViewGroup parent) {
                return criarLinha(filtrados.get(i));
            }
        };
        lista.setAdapter(adapter);
        lista.setOnItemClickListener((p, v, pos, id) -> editarMensagem(filtrados.get(pos)));
        raiz.addView(lista, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        setContentView(raiz);

        todos.addAll(AppUtils.listarApps(this));
        filtrar();
    }

    @Override
    protected void onResume() {
        super.onResume();
        atualizarStatus();
        if (adapter != null) adapter.notifyDataSetChanged();
    }

    // =====================================================
    //  Status da permissão
    // =====================================================

    private boolean acessibilidadeLigada() {
        String ativos = Settings.Secure.getString(getContentResolver(),
                Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES);
        return ativos != null
                && ativos.contains(getPackageName())
                && ativos.contains("AppWatcherService");
    }

    private void atualizarStatus() {
        if (acessibilidadeLigada()) {
            status.setText("● Permissão ativa. O app está vigiando seus apps.");
            status.setTextColor(0xFF5CFFB0);
            btnPermissao.setVisibility(View.GONE);
        } else {
            status.setText("● Permissão desligada. Sem ela, nenhum aviso aparece.");
            status.setTextColor(0xFFFF8A8A);
            btnPermissao.setVisibility(View.VISIBLE);
        }
    }

    // =====================================================
    //  Intervalos
    // =====================================================

    private String textoIntervalos() {
        StringBuilder sb = new StringBuilder();
        for (int m : config.getIntervalos()) {
            if (sb.length() > 0) sb.append(", ");
            sb.append(m);
        }
        return sb.toString();
    }

    private void salvarIntervalos() {
        List<Integer> minutos = new ArrayList<>();
        for (String parte : campoIntervalos.getText().toString().split("[^0-9]+")) {
            if (parte.isEmpty()) continue;
            try {
                int m = Integer.parseInt(parte);
                if (m > 0 && m <= 1440 && !minutos.contains(m)) minutos.add(m);
            } catch (NumberFormatException ignored) { }
        }
        if (minutos.isEmpty()) {
            Toast.makeText(this, "Digite pelo menos um número, ex.: 20, 30, 40",
                    Toast.LENGTH_SHORT).show();
            return;
        }
        config.setIntervalos(minutos);
        campoIntervalos.setText(textoIntervalos());
        Toast.makeText(this, "Intervalos salvos", Toast.LENGTH_SHORT).show();
    }

    // =====================================================
    //  Lista e edição de mensagens
    // =====================================================

    private void filtrar() {
        filtrados.clear();
        for (AppUtils.AppInfo a : todos) {
            if (busca.isEmpty() || a.nome.toLowerCase(Locale.getDefault()).contains(busca)) {
                filtrados.add(a);
            }
        }
        adapter.notifyDataSetChanged();
    }

    private View criarLinha(AppUtils.AppInfo app) {
        LinearLayout linha = new LinearLayout(this);
        linha.setOrientation(LinearLayout.VERTICAL);
        linha.setPadding(dp(14), dp(12), dp(14), dp(12));

        GradientDrawable fundo = new GradientDrawable();
        fundo.setColor(CARTAO);
        fundo.setCornerRadius(dp(10));
        linha.setBackground(fundo);

        String msg = config.getMensagem(app.pacote);

        TextView nome = new TextView(this);
        nome.setText((msg != null ? "● " : "") + app.nome);
        nome.setTextColor(msg != null ? CIANO : 0xFFFFFFFF);
        nome.setTextSize(16);
        nome.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        linha.addView(nome);

        TextView sub = new TextView(this);
        sub.setText(msg != null ? msg : "Sem mensagem");
        sub.setTextColor(CINZA);
        sub.setTextSize(13);
        sub.setMaxLines(2);
        sub.setEllipsize(android.text.TextUtils.TruncateAt.END);
        linha.addView(sub);

        // Envolve a linha num espaçador para dar margem entre os cartões
        FrameLayout caixa = new FrameLayout(this);
        caixa.setLayoutParams(new AbsListView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        caixa.setPadding(0, dp(4), 0, dp(4));
        caixa.addView(linha, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        return caixa;
    }

    private void editarMensagem(final AppUtils.AppInfo app) {
        final EditText campo = new EditText(this);
        campo.setInputType(InputType.TYPE_CLASS_TEXT
                | InputType.TYPE_TEXT_FLAG_MULTI_LINE
                | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        campo.setMinLines(3);
        campo.setGravity(Gravity.TOP | Gravity.START);
        campo.setHint("Ex.: Hoje só 10 minutos de shorts!");
        String atual = config.getMensagem(app.pacote);
        if (atual != null) {
            campo.setText(atual);
            campo.setSelection(atual.length());
        }

        LinearLayout caixa = new LinearLayout(this);
        caixa.setPadding(dp(20), dp(8), dp(20), 0);
        caixa.addView(campo, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        new AlertDialog.Builder(this)
                .setTitle(app.nome)
                .setView(caixa)
                .setPositiveButton("Salvar", (d, w) -> {
                    config.setMensagem(app.pacote, campo.getText().toString());
                    adapter.notifyDataSetChanged();
                })
                .setNeutralButton("Apagar", (d, w) -> {
                    config.setMensagem(app.pacote, null);
                    adapter.notifyDataSetChanged();
                })
                .setNegativeButton("Cancelar", null)
                .show();
    }

    // =====================================================
    //  Peças de visual
    // =====================================================

    private Button botao(String texto) {
        Button b = new Button(this);
        b.setText(texto);
        b.setTextColor(0xFF04122E);
        b.setTextSize(13);
        b.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        GradientDrawable g = new GradientDrawable();
        g.setColor(CIANO);
        g.setCornerRadius(dp(8));
        b.setBackground(g);
        return b;
    }

    private EditText campo() {
        EditText e = new EditText(this);
        e.setTextColor(CIANO_CLARO);
        e.setHintTextColor(CINZA);
        e.setTextSize(15);
        e.setPadding(dp(12), dp(10), dp(12), dp(10));
        GradientDrawable g = new GradientDrawable();
        g.setColor(CARTAO);
        g.setCornerRadius(dp(8));
        g.setStroke(dp(1), CIANO);
        e.setBackground(g);
        return e;
    }
}
