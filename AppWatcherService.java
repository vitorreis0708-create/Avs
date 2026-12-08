package com.vitor.avisoapps;

import android.accessibilityservice.AccessibilityService;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.os.Handler;
import android.os.Looper;
import android.os.PowerManager;
import android.os.SystemClock;
import android.view.accessibility.AccessibilityEvent;
import android.view.inputmethod.InputMethodInfo;
import android.view.inputmethod.InputMethodManager;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Detecta qual app está na tela, mostra a mensagem do Vitor quando
 * o app abre e avisa quando o tempo seguido passa dos intervalos.
 */
public class AppWatcherService extends AccessibilityService {

    private static final long CHECAGEM_MS = 15_000;      // confere o tempo a cada 15 s
    private static final long TOLERANCIA_MS = 60_000;    // sair e voltar em até 1 min não zera o tempo
    private static final long SESSAO_MINIMA_MS = 10_000; // sessões menores que isso não contam
    private static final long FOLGA_SEM_MSG_MS = 8_000;  // voltar em até 8 s não repete a mensagem

    // true  = apps COM mensagem sua também recebem o aviso de tempo
    // false = só apps SEM mensagem recebem
    private static final boolean AVISAR_TEMPO_EM_APPS_COM_MENSAGEM = true;

    private Config config;
    private Handler handler;

    private final Set<String> launchers = new HashSet<>();
    private final Set<String> ignorados = new HashSet<>();

    // Sessão atual
    private String appAtual = null;
    private long inicioMs = 0;
    private int proximoIntervalo = 0;

    // Última sessão que terminou (para o caso de sair e voltar rápido)
    private String anteriorPkg = null;
    private long anteriorInicioMs = 0;
    private int anteriorIdx = 0;
    private long anteriorSaiuMs = 0;

    private final Runnable checador = new Runnable() {
        @Override
        public void run() {
            verificarTempo();
            handler.postDelayed(this, CHECAGEM_MS);
        }
    };

    @Override
    protected void onServiceConnected() {
        super.onServiceConnected();
        config = new Config(this);
        handler = new Handler(Looper.getMainLooper());
        carregarListas();
        handler.removeCallbacks(checador);
        handler.postDelayed(checador, CHECAGEM_MS);
    }

    /** Descobre quem é a tela inicial, o teclado e a barra do sistema (para ignorar). */
    private void carregarListas() {
        launchers.clear();
        ignorados.clear();

        Intent home = new Intent(Intent.ACTION_MAIN);
        home.addCategory(Intent.CATEGORY_HOME);
        PackageManager pm = getPackageManager();
        List<ResolveInfo> homes = pm.queryIntentActivities(home, 0);
        for (ResolveInfo ri : homes) {
            launchers.add(ri.activityInfo.packageName);
        }

        InputMethodManager imm = (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
        if (imm != null) {
            for (InputMethodInfo info : imm.getEnabledInputMethodList()) {
                ignorados.add(info.getPackageName());
            }
        }

        ignorados.add("com.android.systemui");
    }

    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) {
        if (event == null || event.getEventType() != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return;

        CharSequence cs = event.getPackageName();
        if (cs == null) return;
        String pkg = cs.toString();

        if (ignorados.contains(pkg)) return;

        // Voltou para a tela inicial ou abriu o próprio Aviso Apps: encerra a sessão
        if (launchers.contains(pkg) || pkg.equals(getPackageName())) {
            sairDoApp();
            return;
        }

        if (pkg.equals(appAtual)) return;
        iniciarSessao(pkg);
    }

    private void iniciarSessao(String pkg) {
        sairDoApp();
        if (!config.isAtivo()) return;

        long agora = SystemClock.elapsedRealtime();
        long folga = agora - anteriorSaiuMs;
        boolean restaurar = pkg.equals(anteriorPkg) && folga < TOLERANCIA_MS;

        if (restaurar) {
            inicioMs = anteriorInicioMs;
            proximoIntervalo = anteriorIdx;
        } else {
            inicioMs = agora;
            proximoIntervalo = 0;
        }
        appAtual = pkg;

        boolean mostrarMsg = !(restaurar && folga < FOLGA_SEM_MSG_MS);
        String msg = config.getMensagem(pkg);
        if (mostrarMsg && msg != null) {
            Overlay.mostrarJanela(this, AppUtils.getNome(this, pkg), msg);
        }
    }

    /** Fecha a sessão atual e guarda os dados caso o Vitor volte logo em seguida. */
    private void sairDoApp() {
        if (appAtual == null) return;
        long agora = SystemClock.elapsedRealtime();
        if (agora - inicioMs >= SESSAO_MINIMA_MS) {
            anteriorPkg = appAtual;
            anteriorInicioMs = inicioMs;
            anteriorIdx = proximoIntervalo;
            anteriorSaiuMs = agora;
        }
        appAtual = null;
    }

    private void verificarTempo() {
        if (appAtual == null || !config.isAtivo()) return;

        // Tela apagada: encerra a sessão
        PowerManager pm = (PowerManager) getSystemService(POWER_SERVICE);
        if (pm != null && !pm.isInteractive()) {
            sairDoApp();
            return;
        }

        // Apps do sistema (telefone, configurações...) não recebem aviso de tempo
        if (AppUtils.isAppDoSistema(this, appAtual)) return;
        if (!AVISAR_TEMPO_EM_APPS_COM_MENSAGEM && config.temMensagem(appAtual)) return;

        long minutos = (SystemClock.elapsedRealtime() - inicioMs) / 60_000;
        List<Integer> intervalos = config.getIntervalos();

        int alvo = -1;
        while (proximoIntervalo < intervalos.size() && minutos >= intervalos.get(proximoIntervalo)) {
            alvo = proximoIntervalo;
            proximoIntervalo++;
        }

        if (alvo >= 0) {
            String nome = AppUtils.getNome(this, appAtual);
            Overlay.mostrarAviso(this, montarTexto(alvo, intervalos.get(alvo), nome));
        }
    }

    /** Textos do aviso de tempo, em tom de mãe cuidadosa. */
    private String montarTexto(int indice, int minutos, String nome) {
        if (indice == 0) {
            return "Já faz " + minutos + " min no " + nome + ". Que tal uma pausinha?";
        } else if (indice == 1) {
            return minutos + " minutos no " + nome + "... cuidado com o tempo!";
        } else {
            return minutos + " minutos seguidos no " + nome + ". Chega por agora, vai descansar!";
        }
    }

    @Override
    public void onInterrupt() { }

    @Override
    public void onDestroy() {
        if (handler != null) handler.removeCallbacks(checador);
        super.onDestroy();
    }
}
