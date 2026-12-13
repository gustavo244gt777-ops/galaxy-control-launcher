package com.gustavo.galaxycontrol;

import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.GestureDescription;
import android.graphics.Path;
import android.view.accessibility.AccessibilityEvent;

/**
 * Controle SEM root via Acessibilidade.
 *
 * Limites reais: só executa ações globais (Voltar/Home/Recentes) e gestos
 * (toque/swipe) quando o usuario toca nos botões do app. Não le conteúdo
 * da tela (canRetrieveWindowContent=false), não coleta e não envia dados.
 * Não e root, não desbloqueia bootloader e não bypassa Knox/Verified Boot.
 */
public class ControlAccessibilityService extends AccessibilityService {

    private static volatile ControlAccessibilityService instance;

    public static ControlAccessibilityService getInstance() {
        return instance;
    }

    public static boolean isRunning() {
        return instance != null;
    }

    @Override
    protected void onServiceConnected() {
        super.onServiceConnected();
        instance = this;
    }

    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) {
        // Intencionalmente vazio: nenhum conteúdo é lido, guardado ou enviado.
    }

    @Override
    public void onInterrupt() {
        // Nada a interromper: não ha feedback continuo.
    }

    @Override
    public boolean onUnbind(android.content.Intent intent) {
        if (instance == this) {
            instance = null;
        }
        return super.onUnbind(intent);
    }

    @Override
    public void onDestroy() {
        if (instance == this) {
            instance = null;
        }
        super.onDestroy();
    }

    public boolean pressBack() {
        return performGlobalAction(GLOBAL_ACTION_BACK);
    }

    public boolean pressHome() {
        return performGlobalAction(GLOBAL_ACTION_HOME);
    }

    public boolean pressRecents() {
        return performGlobalAction(GLOBAL_ACTION_RECENTS);
    }

    /** Toque simples (x, y) em pixels da tela. */
    public boolean tap(float x, float y) {
        Path path = new Path();
        path.moveTo(x, y);
        GestureDescription gesture = new GestureDescription.Builder()
                .addStroke(new GestureDescription.StrokeDescription(path, 0, 80))
                .build();
        return dispatchGesture(gesture, null, null);
    }

    /** Swipe em linha reta de (x1,y1) até (x2,y2), duracao em ms. */
    public boolean swipe(float x1, float y1, float x2, float y2, long durationMs) {
        Path path = new Path();
        path.moveTo(x1, y1);
        path.lineTo(x2, y2);
        GestureDescription gesture = new GestureDescription.Builder()
                .addStroke(new GestureDescription.StrokeDescription(path, 0, durationMs))
                .build();
        return dispatchGesture(gesture, null, null);
    }
}
