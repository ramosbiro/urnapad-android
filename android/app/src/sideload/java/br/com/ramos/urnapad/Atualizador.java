package br.com.ramos.urnapad;

import android.app.Activity;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageInstaller;
import android.net.Uri;
import android.os.Build;
import android.provider.Settings;
import android.util.Log;

import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.security.MessageDigest;

/**
 * Atualização automática da versão baixada do site: lê o versao.json do repositório público, baixa o APK, confere o
 * SHA-256 e instala. Do Android 12 em diante o sistema deixa um app atualizar a si mesmo sem perguntar; antes disso,
 * abre a confirmação. O Android ainda confere a assinatura: nada assinado por outra chave entra no lugar do Urnapad.
 */
final class Atualizador {
    static final boolean TEM = true;
    private static final String TAG = "Urnapad";
    private static final String REPO = "https://github.com/ramosbiro/urnapad/";
    // a API vem primeiro porque algumas redes bloqueiam o endereço "raw"
    private static final String[] FONTES = {
            "https://api.github.com/repos/ramosbiro/urnapad/contents/versao.json",
            "https://raw.githubusercontent.com/ramosbiro/urnapad/main/versao.json"};
    private static final boolean SILENCIOSA = Build.VERSION.SDK_INT >= 31;

    static volatile String fase = "", versao = "";
    static volatile int progresso = 0;
    /** Compartilhar, imprimir ou escolher arquivo tira o app da frente, mas a pessoa vai voltar: não é hora de instalar. */
    static volatile boolean segurar = false;
    private static volatile boolean ocupado = false;
    private static volatile long ultimaBusca = 0;
    private static File arquivo;

    private Atualizador() { }

    private static void por(String f) { fase = f; }

    private static File pasta(Context c) {
        File p = new File(c.getCacheDir(), "atualizacao");
        p.mkdirs();
        return p;
    }

    static boolean ligada(Context c) { return c.getSharedPreferences("urnapad", Context.MODE_PRIVATE).getBoolean("atualizar", true); }

    static void ligar(Context c, boolean v) { c.getSharedPreferences("urnapad", Context.MODE_PRIVATE).edit().putBoolean("atualizar", v).apply(); }

    private static boolean podeInstalar(Context c) { return Build.VERSION.SDK_INT < 26 || c.getPackageManager().canRequestPackageInstalls(); }

    private static HttpURLConnection abrir(String u) throws Exception {
        HttpURLConnection h = (HttpURLConnection) new URL(u).openConnection();
        h.setConnectTimeout(8000);
        h.setReadTimeout(20000);
        h.setRequestProperty("Accept", "application/vnd.github.raw+json");
        h.setRequestProperty("User-Agent", "Urnapad");
        return h;
    }

    private static String ler(String u) {
        try {
            HttpURLConnection h = abrir(u);
            if (h.getResponseCode() != 200) return null;
            try (InputStream e = h.getInputStream()) {
                ByteArrayOutputStream o = new ByteArrayOutputStream();
                byte[] b = new byte[8192];
                int n;
                while ((n = e.read(b)) > 0 && o.size() < 100_000) o.write(b, 0, n);
                return o.toString("UTF-8");
            }
        } catch (Exception e) {
            return null;
        }
    }

    static void procurar(Activity a, boolean manual) {
        final Context c = a.getApplicationContext();
        if (ocupado || fase.equals("instalando") || (!manual && !ligada(c))) return;
        if (fase.equals("pronta") || fase.equals("permitir")) { if (manual) instalar(a); return; }
        if (!manual && System.currentTimeMillis() - ultimaBusca < 3 * 3600_000L) return;
        ocupado = true;
        ultimaBusca = System.currentTimeMillis();
        if (manual) por("procurando");
        new Thread(() -> {
            try {
                String texto = null;
                for (String f : FONTES) if ((texto = ler(f)) != null) break;
                if (texto == null) { ultimaBusca = 0; por(manual ? "sem_conexao" : ""); return; }
                JSONObject j = new JSONObject(texto);
                int codigo = j.getInt("codigo");
                long atual = c.getPackageManager().getPackageInfo(c.getPackageName(), 0).versionCode;
                if (codigo <= atual) {
                    por(manual ? "atualizado" : "");
                    limpar(c, null);
                    return;
                }
                versao = j.getString("versao");
                baixar(c, j.getString("apk"), j.getString("sha256"), j.getLong("tamanho"), codigo);
                boolean pode = podeInstalar(c);
                por(pode ? "pronta" : "permitir");
                if (pode && manual) a.runOnUiThread(() -> instalar(a));
            } catch (Exception e) {
                Log.w(TAG, "atualização", e);
                ultimaBusca = 0;
                por(manual ? "sem_conexao" : "");
            } finally {
                ocupado = false;
            }
        }).start();
    }

    private static void limpar(Context c, File menos) {
        File[] l = pasta(c).listFiles();
        if (l != null) for (File f : l) if (!f.equals(menos)) f.delete();
    }

    private static String resumo(File f) throws Exception {
        MessageDigest m = MessageDigest.getInstance("SHA-256");
        try (InputStream s = new FileInputStream(f)) {
            byte[] b = new byte[65536];
            int n;
            while ((n = s.read(b)) > 0) m.update(b, 0, n);
        }
        StringBuilder t = new StringBuilder();
        for (byte b : m.digest()) t.append(String.format("%02x", b));
        return t.toString();
    }

    private static void baixar(Context c, String url, String sha, long tamanho, int codigo) throws Exception {
        if (!url.startsWith(REPO)) throw new Exception("endereço estranho");
        File f = new File(pasta(c), "urnapad-" + codigo + ".apk");
        limpar(c, f);
        if (!f.exists() || !resumo(f).equals(sha)) {
            progresso = 0;
            por("baixando");
            HttpURLConnection h = abrir(url);
            if (h.getResponseCode() != 200) throw new Exception("download " + h.getResponseCode());
            try (InputStream e = h.getInputStream(); OutputStream s = new FileOutputStream(f)) {
                byte[] b = new byte[65536];
                long total = 0;
                int n;
                while ((n = e.read(b)) > 0) {
                    s.write(b, 0, n);
                    total += n;
                    if (total > tamanho) throw new Exception("arquivo maior que o anunciado");
                    progresso = (int) (total * 100 / tamanho);
                }
            }
            if (!resumo(f).equals(sha)) { f.delete(); throw new Exception("SHA-256 diferente"); }
        }
        arquivo = f;
    }

    static void instalar(Activity a) {
        final File f = arquivo;
        final Context c = a.getApplicationContext();
        if (f == null || !f.exists() || fase.equals("instalando")) return;
        if (!podeInstalar(c)) {
            por("permitir");
            a.startActivity(new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:" + c.getPackageName())));
            return;
        }
        por("instalando");
        new Thread(() -> {
            try {
                PackageInstaller pi = c.getPackageManager().getPackageInstaller();
                PackageInstaller.SessionParams p = new PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL);
                p.setAppPackageName(c.getPackageName());
                p.setSize(f.length());
                if (SILENCIOSA) p.setRequireUserAction(PackageInstaller.SessionParams.USER_ACTION_NOT_REQUIRED);
                try (PackageInstaller.Session s = pi.openSession(pi.createSession(p))) {
                    try (OutputStream o = s.openWrite("urnapad", 0, f.length()); InputStream e = new FileInputStream(f)) {
                        byte[] b = new byte[65536];
                        int n;
                        while ((n = e.read(b)) > 0) o.write(b, 0, n);
                        s.fsync(o);
                    }
                    int marcas = PendingIntent.FLAG_UPDATE_CURRENT | (SILENCIOSA ? PendingIntent.FLAG_MUTABLE : 0);
                    s.commit(PendingIntent.getBroadcast(c, 0, new Intent(c, Resultado.class), marcas).getIntentSender());
                }
            } catch (Exception e) {
                Log.w(TAG, "instalar", e);
                por("falhou");
            }
        }).start();
    }

    /** Baixou enquanto a pessoa usava o app: instala quando ela sai, sem atrapalhar. */
    static void aoSair(Activity a) {
        if (!segurar && SILENCIOSA && fase.equals("pronta") && ligada(a) && podeInstalar(a)) instalar(a);
    }

    static void voltou(Activity a) {
        segurar = false;
        if (fase.equals("permitir") && podeInstalar(a)) { por("pronta"); instalar(a); return; }
        procurar(a, false);
    }

    public static class Resultado extends BroadcastReceiver {
        @Override
        public void onReceive(Context c, Intent i) {
            int s = i.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE);
            if (s == PackageInstaller.STATUS_PENDING_USER_ACTION) {
                por("pronta");
                @SuppressWarnings("deprecation") Intent t = i.getParcelableExtra(Intent.EXTRA_INTENT);
                if (t != null) try { c.startActivity(t.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); } catch (Exception ignored) { }
            } else if (s == PackageInstaller.STATUS_FAILURE_ABORTED) {
                por("pronta");
            } else if (s != PackageInstaller.STATUS_SUCCESS) {
                Log.w(TAG, "instalação: " + s + " " + i.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE));
                por("falhou");
            }
        }
    }
}
