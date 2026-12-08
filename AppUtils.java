package com.vitor.avisoapps;

import android.content.Context;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;

import java.text.Collator;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/**
 * Funções de apoio: listar apps instalados e descobrir nomes.
 */
public class AppUtils {

    /** Um app da lista. */
    public static class AppInfo {
        public final String pacote;
        public final String nome;

        public AppInfo(String pacote, String nome) {
            this.pacote = pacote;
            this.nome = nome;
        }
    }

    /** Lista os apps que aparecem na gaveta (que você abre pelo ícone), em ordem alfabética. */
    public static List<AppInfo> listarApps(Context context) {
        PackageManager pm = context.getPackageManager();
        Intent intent = new Intent(Intent.ACTION_MAIN, null);
        intent.addCategory(Intent.CATEGORY_LAUNCHER);

        List<ResolveInfo> resolvidos = pm.queryIntentActivities(intent, 0);
        List<AppInfo> apps = new ArrayList<>();
        List<String> vistos = new ArrayList<>();

        for (ResolveInfo ri : resolvidos) {
            String pacote = ri.activityInfo.packageName;
            if (pacote.equals(context.getPackageName())) continue; // ignora o próprio app
            if (vistos.contains(pacote)) continue;
            vistos.add(pacote);
            String nome = ri.loadLabel(pm).toString();
            apps.add(new AppInfo(pacote, nome));
        }

        final Collator collator = Collator.getInstance(new Locale("pt", "BR"));
        Collections.sort(apps, (a, b) -> collator.compare(a.nome, b.nome));
        return apps;
    }

    /** Nome bonito do app a partir do pacote. */
    public static String getNome(Context context, String pacote) {
        PackageManager pm = context.getPackageManager();
        try {
            ApplicationInfo info = pm.getApplicationInfo(pacote, 0);
            return pm.getApplicationLabel(info).toString();
        } catch (PackageManager.NameNotFoundException e) {
            return pacote;
        }
    }

    /** True se for app do sistema (que NÃO foi instalado por você). */
    public static boolean isAppDoSistema(Context context, String pacote) {
        try {
            ApplicationInfo info = context.getPackageManager().getApplicationInfo(pacote, 0);
            boolean sistema = (info.flags & ApplicationInfo.FLAG_SYSTEM) != 0;
            boolean atualizado = (info.flags & ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) != 0;
            // Apps de sistema atualizados (ex.: YouTube, Chrome) contam como "normais"
            return sistema && !atualizado;
        } catch (PackageManager.NameNotFoundException e) {
            return true;
        }
    }
}
