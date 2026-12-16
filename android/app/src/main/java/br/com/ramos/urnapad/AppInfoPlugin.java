package br.com.ramos.urnapad;

import android.content.pm.PackageInfo;
import android.os.Build;

import com.getcapacitor.JSObject;
import com.getcapacitor.Plugin;
import com.getcapacitor.PluginCall;
import com.getcapacitor.PluginMethod;
import com.getcapacitor.annotation.CapacitorPlugin;

/** Informações do app, cópia das listas em disco, barras do sistema e atualização automática. */
@CapacitorPlugin(name = "AppInfo")
public class AppInfoPlugin extends Plugin {

    private long codigoVersao(PackageInfo pi) {
        return Build.VERSION.SDK_INT >= 28 ? pi.getLongVersionCode() : pi.versionCode;
    }

    @PluginMethod
    public void getInfo(PluginCall call) {
        try {
            PackageInfo pi = getContext().getPackageManager().getPackageInfo(getContext().getPackageName(), 0);
            JSObject r = new JSObject();
            r.put("versionName", pi.versionName);
            r.put("versionCode", codigoVersao(pi));
            r.put("packageName", getContext().getPackageName());
            r.put("androidVersion", Build.VERSION.RELEASE);
            r.put("sdk", Build.VERSION.SDK_INT);
            r.put("device", Build.MANUFACTURER + " " + Build.MODEL);
            r.put("updateEnabled", Atualizador.TEM);
            call.resolve(r);
        } catch (Exception e) {
            call.reject("Não foi possível ler as informações do app: " + e.getMessage());
        }
    }

    /** Cópia das listas no lado nativo. commit() só volta depois de gravar em disco. */
    @PluginMethod
    public void guardar(PluginCall call) {
        boolean ok = getContext().getSharedPreferences("urnapad", android.content.Context.MODE_PRIVATE)
                .edit().putString("listas", call.getString("texto", "")).commit();
        if (ok) call.resolve(); else call.reject("Não foi possível gravar.");
    }

    @PluginMethod
    public void ler(PluginCall call) {
        JSObject r = new JSObject();
        r.put("texto", getContext().getSharedPreferences("urnapad", android.content.Context.MODE_PRIVATE).getString("listas", ""));
        call.resolve(r);
    }

    /** País pela rede do celular, pelo chip e pela região do sistema. Não usa localização nem pede permissão. */
    @PluginMethod
    public void regiao(PluginCall call) {
        JSObject r = new JSObject();
        try {
            android.telephony.TelephonyManager t = (android.telephony.TelephonyManager) getContext().getSystemService(android.content.Context.TELEPHONY_SERVICE);
            r.put("rede", t.getNetworkCountryIso());
            r.put("chip", t.getSimCountryIso());
        } catch (Exception e) { /* aparelho sem telefonia: vale a região do sistema */ }
        r.put("sistema", android.content.res.Resources.getSystem().getConfiguration().getLocales().get(0).getCountry());
        call.resolve(r);
    }

    /** Barras do sistema na cor do tema escolhido no app. */
    @PluginMethod
    public void barras(PluginCall call) {
        final boolean escuro = Boolean.TRUE.equals(call.getBoolean("escuro", true));
        final int cor = android.graphics.Color.parseColor(call.getString("cor", "#090d16"));
        getActivity().runOnUiThread(() -> {
            android.view.Window w = getActivity().getWindow();
            w.getDecorView().setBackgroundColor(cor);
            ((android.view.View) getBridge().getWebView().getParent()).setBackgroundColor(cor);
            androidx.core.view.WindowInsetsControllerCompat c = androidx.core.view.WindowCompat.getInsetsController(w, w.getDecorView());
            c.setAppearanceLightStatusBars(!escuro);
            c.setAppearanceLightNavigationBars(!escuro);
            call.resolve();
        });
    }

    /** Como está a atualização: a tela consulta de tempos em tempos enquanto precisa. */
    @PluginMethod
    public void atualizacao(PluginCall call) {
        JSObject r = new JSObject();
        r.put("tem", Atualizador.TEM);
        r.put("ligada", Atualizador.ligada(getContext()));
        r.put("fase", Atualizador.fase);
        r.put("versao", Atualizador.versao);
        r.put("progresso", Atualizador.progresso);
        call.resolve(r);
    }

    @PluginMethod
    public void procurarAtualizacao(PluginCall call) {
        Atualizador.procurar(getActivity(), true);
        call.resolve();
    }

    @PluginMethod
    public void ligarAtualizacao(PluginCall call) {
        Atualizador.ligar(getContext(), Boolean.TRUE.equals(call.getBoolean("ligada", true)));
        if (Atualizador.ligada(getContext())) Atualizador.procurar(getActivity(), false);
        call.resolve();
    }
}
