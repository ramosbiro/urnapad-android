package br.com.ramos.urnapad;

import android.app.Activity;
import android.content.Context;

/** Na versão da Google Play quem atualiza é a própria loja. */
final class Atualizador {
    static final boolean TEM = false;
    static final String fase = "", versao = "";
    static final int progresso = 0;
    static boolean segurar = false;
    static boolean ligada(Context c) { return false; }
    static void ligar(Context c, boolean v) { }
    static void procurar(Activity a, boolean manual) { }
    static void instalar(Activity a) { }
    static void aoSair(Activity a) { }
    static void voltou(Activity a) { }
}
