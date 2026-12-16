package br.com.ramos.urnapad;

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
}
