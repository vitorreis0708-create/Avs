package com.vitor.avisoapps;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/**
 * Guarda tudo que o Vitor configura: mensagem por app,
 * intervalos de tempo e se o app está ligado.
 */
public class Config {

    private static final String PREFS = "aviso_apps_prefs";
    private static final String KEY_MENSAGENS = "mensagens";   // JSON: { "pacote": "mensagem" }
    private static final String KEY_INTERVALOS = "intervalos"; // JSON: [20, 30, 40]
    private static final String KEY_ATIVO = "ativo";

    private final SharedPreferences prefs;

    public Config(Context context) {
        this.prefs = context.getApplicationContext()
                .getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    // ---------- Liga / desliga ----------

    public boolean isAtivo() {
        return prefs.getBoolean(KEY_ATIVO, true);
    }

    public void setAtivo(boolean ativo) {
        prefs.edit().putBoolean(KEY_ATIVO, ativo).apply();
    }

    // ---------- Mensagens por app ----------

    private JSONObject lerMensagens() {
        try {
            return new JSONObject(prefs.getString(KEY_MENSAGENS, "{}"));
        } catch (JSONException e) {
            return new JSONObject();
        }
    }

    /** Retorna a mensagem do app, ou null se não tiver nenhuma. */
    public String getMensagem(String pacote) {
        JSONObject obj = lerMensagens();
        String msg = obj.optString(pacote, "");
        return msg.trim().isEmpty() ? null : msg;
    }

    /** Salva a mensagem. Se vier vazia, remove. */
    public void setMensagem(String pacote, String mensagem) {
        JSONObject obj = lerMensagens();
        try {
            if (mensagem == null || mensagem.trim().isEmpty()) {
                obj.remove(pacote);
            } else {
                obj.put(pacote, mensagem.trim());
            }
        } catch (JSONException ignored) { }
        prefs.edit().putString(KEY_MENSAGENS, obj.toString()).apply();
    }

    public boolean temMensagem(String pacote) {
        return getMensagem(pacote) != null;
    }

    // ---------- Intervalos de tempo (minutos) ----------

    /** Padrão: 20, 30 e 40 minutos. */
    public List<Integer> getIntervalos() {
        List<Integer> lista = new ArrayList<>();
        try {
            JSONArray arr = new JSONArray(prefs.getString(KEY_INTERVALOS, "[20,30,40]"));
            for (int i = 0; i < arr.length(); i++) {
                int min = arr.getInt(i);
                if (min > 0) lista.add(min);
            }
        } catch (JSONException e) {
            lista.add(20);
            lista.add(30);
            lista.add(40);
        }
        if (lista.isEmpty()) {
            lista.add(20);
            lista.add(30);
            lista.add(40);
        }
        java.util.Collections.sort(lista);
        return lista;
    }

    public void setIntervalos(List<Integer> minutos) {
        JSONArray arr = new JSONArray();
        for (int m : minutos) {
            if (m > 0) arr.put(m);
        }
        prefs.edit().putString(KEY_INTERVALOS, arr.toString()).apply();
    }
}
