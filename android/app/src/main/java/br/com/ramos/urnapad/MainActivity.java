package br.com.ramos.urnapad;

import android.content.Intent;
import android.os.Bundle;

import androidx.activity.OnBackPressedCallback;

import com.getcapacitor.BridgeActivity;

public class MainActivity extends BridgeActivity {
    @Override
    public void onCreate(Bundle savedInstanceState) {
        registerPlugin(PrintPlugin.class);
        registerPlugin(AppInfoPlugin.class);
        super.onCreate(savedInstanceState);
        // Voltar fecha primeiro a janela ou o menu aberto; só depois sai do app
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                getBridge().getWebView().evaluateJavascript("window.voltarApp ? voltarApp() : false", r -> {
                    if (!"true".equals(r)) moveTaskToBack(true);
                });
            }
        });
    }

    @Override
    public void onResume() { super.onResume(); Atualizador.voltou(this); }

    @Override
    public void onStop() { super.onStop(); Atualizador.aoSair(this); }

    // Abrir o compartilhamento, um arquivo ou outra tela não é "sair do app"
    @Override
    public void startActivity(Intent i, Bundle o) { Atualizador.segurar = true; super.startActivity(i, o); }

    @Override
    public void startActivityForResult(Intent i, int cod, Bundle o) { Atualizador.segurar = true; super.startActivityForResult(i, cod, o); }
}
