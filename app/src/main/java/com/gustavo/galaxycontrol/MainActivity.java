package com.gustavo.galaxycontrol;

import android.app.Activity;
import android.content.ComponentName;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.ResolveInfo;
import android.graphics.Color;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.os.BatteryManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.util.DisplayMetrics;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/**
 * Galaxy Control Launcher — launcher + diagnóstico root + controle sem root.
 *
 * Honestidade tecnica: este app NÃO faz root, NÃO desbloqueia bootloader,
 * NÃO bypassa Knox/Verified Boot e NÃO contem exploit. Nenhum comando
 * destrutivo, nenhuma coleta/envio de dados, sem permissao de internet.
 * UI 100% programatica, Java puro, sem dependencias externas.
 */
public class MainActivity extends Activity {

    private static final int COLOR_BG = Color.rgb(11, 18, 32);       // #0B1220
    private static final int COLOR_CARD = Color.rgb(21, 32, 54);     // #152036
    private static final int COLOR_TEXT = Color.rgb(241, 245, 249);
    private static final int COLOR_MUTED = Color.rgb(148, 163, 184);
    private static final int COLOR_ACCENT = Color.rgb(34, 211, 238);
    private static final int COLOR_GREEN = Color.rgb(52, 211, 153);
    private static final int COLOR_WARN = Color.rgb(251, 191, 36);

    private TextView deviceStatusView;
    private TextView rootReportView;
    private TextView suResultView;
    private TextView accessibilityStatusView;
    private TextView appsCountView;
    private LinearLayout appsGrid;
    private Button testSuButton;

    private final List<AppEntry> allApps = new ArrayList<AppEntry>();
    private String appFilter = "";

    private static final class AppEntry {
        final String label;
        final String packageName;
        final String activityName;
        final Drawable icon;

        AppEntry(String label, String packageName, String activityName, Drawable icon) {
            this.label = label;
            this.packageName = packageName;
            this.activityName = activityName;
            this.icon = icon;
        }
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(COLOR_BG);
        scroll.setFillViewport(true);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(16), dp(20), dp(16), dp(32));
        scroll.addView(root, new ScrollView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT));

        // ---- Titulo ----
        TextView title = text("Galaxy Control Launcher", 26, COLOR_TEXT, true);
        root.addView(title);
        TextView subtitle = text(
                "Launcher + verificador de compatibilidade root + controle sem root "
                        + "via Acessibilidade. Feito para Galaxy (começando pelo S20 FE), "
                        + "inclusive onde o KernelSU oficial não é suportado.",
                14, COLOR_MUTED, false);
        subtitle.setPadding(0, dp(4), 0, dp(12));
        root.addView(subtitle);

        TextView disclaimer = cardText(
                "O QUE ESTE APP NÃO FAZ: não faz root, não desbloqueia bootloader, "
                        + "não bypassa Knox/Verified Boot e não contém exploit. "
                        + "Ele diagnostica a rota real e controla o aparelho sem root.",
                COLOR_WARN);
        root.addView(disclaimer);

        // ---- Status do aparelho ----
        root.addView(sectionTitle("Aparelho"));
        deviceStatusView = cardText("Lendo...", COLOR_TEXT);
        root.addView(deviceStatusView);
        root.addView(button("Atualizar status", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                refreshDeviceStatus();
                refreshAccessibilityStatus();
            }
        }));

        // ---- Root / compatibilidade ----
        root.addView(sectionTitle("Root e compatibilidade (somente leitura)"));
        rootReportView = cardText("Analisando bootloader, Knox, kernel e gerenciadores...",
                COLOR_TEXT);
        root.addView(rootReportView);

        LinearLayout rootButtons = buttonRow();
        rootButtons.addView(rowButton("Refazer diagnóstico", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                refreshRootReport();
            }
        }));
        testSuButton = rowButton("Testar su", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                runSuTest();
            }
        });
        rootButtons.addView(testSuButton);
        root.addView(rootButtons);

        suResultView = cardText(
                "\"Testar su\" executa `su -c id` somente ao toque, com timeout de 8s. "
                        + "Se já houver root autorizado, responde uid=0; senao, falha. "
                        + "Nada é modificado.",
                COLOR_MUTED);
        root.addView(suResultView);

        // ---- Controle sem root ----
        root.addView(sectionTitle("Controle sem root (Acessibilidade)"));
        accessibilityStatusView = cardText("Verificando serviço...", COLOR_TEXT);
        root.addView(accessibilityStatusView);
        root.addView(button("Abrir configurações de Acessibilidade",
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        openAccessibilitySettings();
                    }
                }));
        TextView hint = text(
                "Ative \"Galaxy Control — controle sem root\" em Acessibilidade > "
                        + "Apps instalados. Se o Android bloquear com \"configurações "
                        + "restritas\" (sideload, Android 13+): Configurações > Apps > "
                        + "Galaxy Control Launcher > menu (três pontos) > "
                        + "\"Permitir configurações restritas\", depois volte e ative.",
                13, COLOR_MUTED, false);
        hint.setPadding(dp(4), dp(8), dp(4), dp(4));
        root.addView(hint);

        LinearLayout row1 = buttonRow();
        row1.addView(rowButton("Voltar", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                globalAction("Voltar");
            }
        }));
        row1.addView(rowButton("Home", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                globalAction("Home");
            }
        }));
        row1.addView(rowButton("Recentes", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                globalAction("Recentes");
            }
        }));
        root.addView(row1);

        LinearLayout row2 = buttonRow();
        row2.addView(rowButton("Toque no centro (2s)", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                delayedGesture(true);
            }
        }));
        row2.addView(rowButton("Swipe p/ cima (2s)", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                delayedGesture(false);
            }
        }));
        root.addView(row2);
        TextView gestureHint = text(
                "Toque/swipe tem atraso de 2s: toque no botão, troque para o app "
                        + "alvo e o gesto acontece lá.",
                13, COLOR_MUTED, false);
        gestureHint.setPadding(dp(4), dp(8), dp(4), 0);
        root.addView(gestureHint);

        // ---- Launcher ----
        root.addView(sectionTitle("Apps"));
        root.addView(button("Definir como launcher padrão", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                openHomeSettings();
            }
        }));

        EditText search = new EditText(this);
        search.setHint("Buscar app...");
        search.setSingleLine(true);
        search.setTextColor(COLOR_TEXT);
        search.setHintTextColor(COLOR_MUTED);
        search.setBackground(cardBackground());
        search.setPadding(dp(14), dp(12), dp(14), dp(12));
        LinearLayout.LayoutParams searchParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        searchParams.setMargins(0, dp(10), 0, dp(6));
        search.setLayoutParams(searchParams);
        search.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                appFilter = s == null ? "" : s.toString().trim().toLowerCase(Locale.ROOT);
                rebuildAppsGrid();
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });
        root.addView(search);

        appsCountView = text("Carregando apps...", 13, COLOR_MUTED, false);
        appsCountView.setPadding(dp(4), dp(4), dp(4), dp(6));
        root.addView(appsCountView);

        appsGrid = new LinearLayout(this);
        appsGrid.setOrientation(LinearLayout.VERTICAL);
        root.addView(appsGrid);

        setContentView(scroll);

        refreshDeviceStatus();
        refreshAccessibilityStatus();
        refreshRootReport();
        loadApps();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (deviceStatusView != null) {
            refreshDeviceStatus();
        }
        if (accessibilityStatusView != null) {
            refreshAccessibilityStatus();
        }
    }

    // ---------------------------------------------------------------- status

    private void refreshDeviceStatus() {
        StringBuilder sb = new StringBuilder();
        sb.append("Fabricante: ").append(Build.MANUFACTURER).append('\n');
        sb.append("Modelo: ").append(Build.MODEL)
                .append(" (").append(Build.DEVICE).append(")\n");
        sb.append("Android: ").append(Build.VERSION.RELEASE)
                .append(" (API ").append(Build.VERSION.SDK_INT).append(")\n");
        sb.append("Kernel: ").append(System.getProperty("os.version", "(desconhecido)"))
                .append('\n');
        sb.append("Fingerprint: ").append(Build.FINGERPRINT).append('\n');
        sb.append("Bateria: ").append(batteryText());
        deviceStatusView.setText(sb.toString());
    }

    private String batteryText() {
        try {
            Intent intent = registerReceiver(null,
                    new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
            if (intent == null) {
                return "(desconhecida)";
            }
            int level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1);
            int scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, -1);
            int status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1);
            int plugged = intent.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0);
            String percent = (level >= 0 && scale > 0)
                    ? Math.round(level * 100f / scale) + "%" : "?%";
            String state;
            if (status == BatteryManager.BATTERY_STATUS_FULL) {
                state = "cheia";
            } else if (status == BatteryManager.BATTERY_STATUS_CHARGING || plugged != 0) {
                state = "carregando";
            } else {
                state = "descarregando";
            }
            return percent + " (" + state + ")";
        } catch (Exception e) {
            return "(desconhecida)";
        }
    }

    private void refreshRootReport() {
        rootReportView.setText("Analisando bootloader, Knox, kernel e gerenciadores...");
        new Thread(new Runnable() {
            @Override
            public void run() {
                final String report = RootChecker.buildReport(MainActivity.this);
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        rootReportView.setText(report);
                    }
                });
            }
        }).start();
    }

    private void runSuTest() {
        testSuButton.setEnabled(false);
        suResultView.setText("Executando `su -c id` (timeout 8s)... "
                + "Se um gerenciador de root pedir autorização, aprove/negue na tela.");
        new Thread(new Runnable() {
            @Override
            public void run() {
                final String result = RootChecker.testSu();
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        suResultView.setText(result);
                        testSuButton.setEnabled(true);
                    }
                });
            }
        }).start();
    }

    // ---------------------------------------------------------- acessibilidade

    private boolean isAccessibilityEnabledInSettings() {
        try {
            String enabled = Settings.Secure.getString(getContentResolver(),
                    Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES);
            if (enabled == null) {
                return false;
            }
            ComponentName component = new ComponentName(this,
                    ControlAccessibilityService.class);
            return enabled.contains(component.flattenToString())
                    || enabled.contains(component.flattenToShortString())
                    || enabled.contains(getPackageName());
        } catch (Exception e) {
            return false;
        }
    }

    private void refreshAccessibilityStatus() {
        boolean running = ControlAccessibilityService.isRunning();
        boolean enabled = isAccessibilityEnabledInSettings();
        if (running) {
            accessibilityStatusView.setText(
                    "Serviço de Acessibilidade: ATIVO. Botões de teste liberados.");
            accessibilityStatusView.setTextColor(COLOR_GREEN);
        } else if (enabled) {
            accessibilityStatusView.setText(
                    "Serviço marcado como ativado nas configurações, mas ainda não "
                            + "conectado. Aguarde alguns segundos ou desative/reative.");
            accessibilityStatusView.setTextColor(COLOR_WARN);
        } else {
            accessibilityStatusView.setText(
                    "Serviço de Acessibilidade: INATIVO. Ative para usar Voltar/Home/"
                            + "Recentes/toque/swipe sem root.");
            accessibilityStatusView.setTextColor(COLOR_WARN);
        }
    }

    private void openAccessibilitySettings() {
        try {
            startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS));
        } catch (Exception e) {
            toast("Não foi possível abrir as configurações de Acessibilidade.");
        }
    }

    private void openHomeSettings() {
        try {
            startActivity(new Intent("android.settings.HOME_SETTINGS"));
        } catch (Exception e) {
            try {
                Intent intent = new Intent(Intent.ACTION_MAIN);
                intent.addCategory(Intent.CATEGORY_HOME);
                startActivity(Intent.createChooser(intent, "Escolher launcher padrão"));
            } catch (Exception e2) {
                toast("Abra Configurações > Apps > Apps padrão > App da tela inicial.");
            }
        }
    }

    private ControlAccessibilityService requireService() {
        ControlAccessibilityService service = ControlAccessibilityService.getInstance();
        if (service == null) {
            toast("Serviço inativo. Ative em Acessibilidade primeiro.");
            refreshAccessibilityStatus();
        }
        return service;
    }

    private void globalAction(String which) {
        ControlAccessibilityService service = requireService();
        if (service == null) {
            return;
        }
        boolean ok;
        if ("Voltar".equals(which)) {
            ok = service.pressBack();
        } else if ("Home".equals(which)) {
            ok = service.pressHome();
        } else {
            ok = service.pressRecents();
        }
        if (!ok) {
            toast(which + ": o sistema recusou a ação.");
        }
    }

    private void delayedGesture(final boolean tap) {
        final ControlAccessibilityService service = requireService();
        if (service == null) {
            return;
        }
        toast(tap ? "Toque no centro em 2s — troque de app agora."
                : "Swipe para cima em 2s — troque de app agora.");
        new Handler(Looper.getMainLooper()).postDelayed(new Runnable() {
            @Override
            public void run() {
                DisplayMetrics metrics = getResources().getDisplayMetrics();
                float cx = metrics.widthPixels / 2f;
                boolean ok;
                if (tap) {
                    ok = service.tap(cx, metrics.heightPixels / 2f);
                } else {
                    ok = service.swipe(cx, metrics.heightPixels * 0.75f,
                            cx, metrics.heightPixels * 0.30f, 300);
                }
                if (!ok) {
                    toast("Gesto recusado pelo sistema.");
                }
            }
        }, 2000);
    }

    // ------------------------------------------------------------------- apps

    private void loadApps() {
        new Thread(new Runnable() {
            @Override
            public void run() {
                final List<AppEntry> entries = new ArrayList<AppEntry>();
                try {
                    Intent intent = new Intent(Intent.ACTION_MAIN);
                    intent.addCategory(Intent.CATEGORY_LAUNCHER);
                    List<ResolveInfo> resolved = getPackageManager()
                            .queryIntentActivities(intent, 0);
                    for (ResolveInfo info : resolved) {
                        if (info.activityInfo == null) {
                            continue;
                        }
                        String pkg = info.activityInfo.packageName;
                        if (getPackageName().equals(pkg)) {
                            continue; // não listar a si mesmo
                        }
                        CharSequence label = info.loadLabel(getPackageManager());
                        Drawable icon = null;
                        try {
                            icon = info.loadIcon(getPackageManager());
                        } catch (Exception ignored) {
                            // sem icone: botão só com texto
                        }
                        entries.add(new AppEntry(
                                label == null ? pkg : label.toString(),
                                pkg, info.activityInfo.name, icon));
                    }
                } catch (Exception ignored) {
                    // lista vazia tratada na UI
                }
                Collections.sort(entries, new Comparator<AppEntry>() {
                    @Override
                    public int compare(AppEntry a, AppEntry b) {
                        return a.label.compareToIgnoreCase(b.label);
                    }
                });
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        allApps.clear();
                        allApps.addAll(entries);
                        rebuildAppsGrid();
                    }
                });
            }
        }).start();
    }

    private void rebuildAppsGrid() {
        if (appsGrid == null) {
            return;
        }
        appsGrid.removeAllViews();
        List<AppEntry> visible = new ArrayList<AppEntry>();
        for (AppEntry entry : allApps) {
            if (appFilter.length() == 0
                    || entry.label.toLowerCase(Locale.ROOT).contains(appFilter)
                    || entry.packageName.toLowerCase(Locale.ROOT).contains(appFilter)) {
                visible.add(entry);
            }
        }
        appsCountView.setText(visible.size() + " app(s) lançável(is)"
                + (appFilter.length() > 0 ? " para \"" + appFilter + "\"" : "")
                + ". Toque para abrir.");

        final int columns = 4;
        LinearLayout row = null;
        for (int i = 0; i < visible.size(); i++) {
            if (i % columns == 0) {
                row = new LinearLayout(this);
                row.setOrientation(LinearLayout.HORIZONTAL);
                appsGrid.addView(row, new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT));
            }
            final AppEntry entry = visible.get(i);
            Button cell = new Button(this);
            cell.setText(entry.label);
            cell.setAllCaps(false);
            cell.setTextSize(11);
            cell.setTextColor(COLOR_TEXT);
            cell.setGravity(Gravity.CENTER);
            cell.setMaxLines(2);
            cell.setEllipsize(TextUtils.TruncateAt.END);
            cell.setBackground(cardBackground());
            cell.setPadding(dp(4), dp(10), dp(4), dp(10));
            if (entry.icon != null) {
                Drawable icon = entry.icon.mutate();
                icon.setBounds(0, 0, dp(44), dp(44));
                cell.setCompoundDrawables(null, icon, null, null);
                cell.setCompoundDrawablePadding(dp(6));
            }
            cell.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    launchApp(entry);
                }
            });
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                    0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            params.setMargins(dp(3), dp(3), dp(3), dp(3));
            cell.setLayoutParams(params);
            row.addView(cell);
        }
    }

    private void launchApp(AppEntry entry) {
        try {
            Intent intent = new Intent(Intent.ACTION_MAIN);
            intent.addCategory(Intent.CATEGORY_LAUNCHER);
            intent.setComponent(new ComponentName(entry.packageName, entry.activityName));
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK
                    | Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED);
            startActivity(intent);
        } catch (Exception e) {
            toast("Não foi possível abrir " + entry.label + ".");
        }
    }

    // -------------------------------------------------------------------- UI

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private TextView text(String value, int sizeSp, int color, boolean bold) {
        TextView view = new TextView(this);
        view.setText(value);
        view.setTextSize(sizeSp);
        view.setTextColor(color);
        if (bold) {
            view.setTypeface(view.getTypeface(), android.graphics.Typeface.BOLD);
        }
        view.setLineSpacing(0, 1.15f);
        return view;
    }

    private TextView sectionTitle(String value) {
        TextView view = text(value, 18, COLOR_ACCENT, true);
        view.setPadding(0, dp(22), 0, dp(8));
        return view;
    }

    private GradientDrawable cardBackground() {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(COLOR_CARD);
        drawable.setCornerRadius(dp(14));
        return drawable;
    }

    private TextView cardText(String value, int color) {
        TextView view = text(value, 14, color, false);
        view.setBackground(cardBackground());
        view.setPadding(dp(14), dp(12), dp(14), dp(12));
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        params.setMargins(0, 0, 0, dp(8));
        view.setLayoutParams(params);
        view.setTextIsSelectable(true);
        return view;
    }

    private Button baseButton(String label, View.OnClickListener listener) {
        Button button = new Button(this);
        button.setText(label);
        button.setAllCaps(false);
        button.setTextSize(14);
        button.setTextColor(COLOR_BG);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(COLOR_ACCENT);
        bg.setCornerRadius(dp(12));
        button.setBackground(bg);
        button.setPadding(dp(10), dp(12), dp(10), dp(12));
        button.setOnClickListener(listener);
        return button;
    }

    private Button button(String label, View.OnClickListener listener) {
        Button button = baseButton(label, listener);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        params.setMargins(0, dp(4), 0, dp(4));
        button.setLayoutParams(params);
        return button;
    }

    private LinearLayout buttonRow() {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        params.setMargins(0, dp(4), 0, dp(4));
        row.setLayoutParams(params);
        return row;
    }

    private Button rowButton(String label, View.OnClickListener listener) {
        Button button = baseButton(label, listener);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        params.setMargins(dp(3), 0, dp(3), 0);
        button.setLayoutParams(params);
        return button;
    }

    private void toast(String message) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
    }
}
