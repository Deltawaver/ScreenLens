package com.ray.screenlens;

import android.accessibilityservice.AccessibilityService;
import android.app.KeyguardManager;
import android.content.BroadcastReceiver;
import android.content.ClipData;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.os.PowerManager;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.hardware.HardwareBuffer;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.view.Display;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.view.accessibility.AccessibilityEvent;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.io.ByteArrayOutputStream;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class LensService extends AccessibilityService {
    private static volatile LensService activeмяу;
    private Handler mainмяу;
    private Config configмяу;
    private WindowManager windowsмяу;
    private ExecutorService workмяу;
    private View cardмяу;
    private boolean receiverRegisteredмяу, busyмяу;
    private int sequenceмяу;
    private int ghostColor = Color.WHITE;
    private FloatingButtonOverlay floatingButton;
    private boolean capturePending, screenReceiverRegistered;
    private static volatile boolean floatingSettingsOpen;
    private final SharedPreferences.OnSharedPreferenceChangeListener floatingPreferences = (prefs, key) -> {
        if (key != null && key.startsWith("floating_") && mainмяу != null) mainмяу.post(this::refreshFloatingButton);
    };
    private final BroadcastReceiver screenReceiver = new BroadcastReceiver() {
        @Override public void onReceive(Context context, Intent intent) {
            if (Intent.ACTION_SCREEN_OFF.equals(intent.getAction())) dismiss();
            refreshFloatingButton();
        }
    };

    private final BroadcastReceiver triggerмяу = new BroadcastReceiver() {
        @Override public void onReceive(Context contextмяу, Intent intentмяу) {
            if (configмяу != null && configмяу.action().equals(intentмяу.getAction()) && configмяу.armed()) request();
        }
    };
    static boolean connected() { return activeмяу != null; }
    static boolean requestLocal() {
        LensService serviceмяу = activeмяу;
        if (serviceмяу == null) return false;
        serviceмяу.mainмяу.post(serviceмяу::request); return true;
    }
    static void setFloatingSettingsOpen(boolean open) {
        floatingSettingsOpen = open;
        LensService service = activeмяу;
        if (service != null) service.mainмяу.post(service::refreshFloatingButton);
    }

    private boolean screenUnlocked() {
        KeyguardManager keyguard = (KeyguardManager)getSystemService(KEYGUARD_SERVICE);
        PowerManager power = (PowerManager)getSystemService(POWER_SERVICE);
        return (keyguard == null || !keyguard.isKeyguardLocked()) &&
            (power == null || power.isInteractive());
    }

    private void refreshFloatingButton() {
        if (floatingButton == null) return;
        if (activeмяу == this && configмяу.floatingEnabled() && !capturePending &&
            !floatingSettingsOpen && screenUnlocked()) floatingButton.show();
        else floatingButton.hide();
    }

    private void resumeFloatingButton() {
        capturePending = false;
        refreshFloatingButton();
    }

    private void displayFinal(String message, boolean error) {
        resumeFloatingButton();
        show(message, error, false);
    }

    @Override public void onConfigurationChanged(Configuration configuration) {
        super.onConfigurationChanged(configuration);
        refreshFloatingButton();
    }
    @Override protected void onServiceConnected() {
        super.onServiceConnected();
        configмяу = new Config(this);
        mainмяу = new Handler(Looper.getMainLooper());
        workмяу = Executors.newSingleThreadExecutor();
        windowsмяу = (WindowManager)getSystemService(WINDOW_SERVICE);
        if (android.os.Build.VERSION.SDK_INT >= 33) registerReceiver(triggerмяу, new IntentFilter(configмяу.action()), Context.RECEIVER_EXPORTED);
        else registerReceiver(triggerмяу,new IntentFilter(configмяу.action()));
        receiverRegisteredмяу = true;
        activeмяу = this;
        floatingButton = new FloatingButtonOverlay(this, configмяу, windowsмяу, this::request);
        configмяу.prefsмяу.registerOnSharedPreferenceChangeListener(floatingPreferences);
        IntentFilter screenEvents = new IntentFilter();
        screenEvents.addAction(Intent.ACTION_SCREEN_OFF);
        screenEvents.addAction(Intent.ACTION_SCREEN_ON);
        screenEvents.addAction(Intent.ACTION_USER_PRESENT);
        if (android.os.Build.VERSION.SDK_INT >= 33)
            registerReceiver(screenReceiver, screenEvents, Context.RECEIVER_NOT_EXPORTED);
        else registerReceiver(screenReceiver, screenEvents);
        screenReceiverRegistered = true;
        refreshFloatingButton();
    }
    @Override public void onAccessibilityEvent(AccessibilityEvent eventмяу) { /* No event data is collected. */ }
    @Override public void onInterrupt() { dismiss(); }
    @Override public void onDestroy() {
        activeмяу=null;
        dismiss();
        if (configмяу != null) configмяу.prefsмяу.unregisterOnSharedPreferenceChangeListener(floatingPreferences);
        if (screenReceiverRegistered) { unregisterReceiver(screenReceiver); screenReceiverRegistered = false; }
        if (floatingButton != null) floatingButton.hide();
        if(receiverRegisteredмяу) { unregisterReceiver(triggerмяу); receiverRegisteredмяу=false; }
        if(workмяу!=null) workмяу.shutdownNow();
        super.onDestroy();
    }
    private void request() {
        if (!screenUnlocked()) return;

        if (busyмяу) return;
        removeCard();
        busyмяу=true;
        capturePending = true;
        refreshFloatingButton();
        int requestмяу=++sequenceмяу;
        String modeмяу=configмяу.mode();
        // Allow the displayed overlay to disappear before screenshotting.
        mainмяу.postDelayed(() -> {
            if(requestмяу!=sequenceмяу) return;
            try {
                takeScreenshot(Display.DEFAULT_DISPLAY, getMainExecutor(), new TakeScreenshotCallback() {
                    @Override public void onSuccess(ScreenshotResult resultмяу) {
                        if (requestмяу!=sequenceмяу) { resultмяу.getHardwareBuffer().close(); return; }
                        HardwareBuffer hardwareмяу = resultмяу.getHardwareBuffer();
                        Bitmap copyмяу = null;
                        try {
                            Bitmap wrappedмяу = Bitmap.wrapHardwareBuffer(hardwareмяу,resultмяу.getColorSpace());
                            if(wrappedмяу == null) throw new IllegalStateException("Не удалось прочитать снимок.");
                            copyмяу = wrappedмяу.copy(Bitmap.Config.ARGB_8888,false);
                            if (copyмяу == null) throw new IllegalStateException("Не удалось скопировать снимок.");
                            wrappedмяу.recycle();
                        } catch(Exception errorмяу) { finish(requestмяу,"Не удалось прочитать снимок",true); }
                        finally { hardwareмяу.close(); }
                        if(copyмяу == null) return;
                        Bitmap frameмяу = copyмяу;
                        if (configмяу.ghostMode()) ghostColor = sampleGhost(frameмяу, "Снимок получен…");
                        show("Снимок получен…",false,true);
                        workмяу.execute(() -> process(requestмяу,modeмяу,frameмяу));
                    }
                    @Override public void onFailure(int codeмяу) {
                        finish(requestмяу,"Захват недоступен (код " + codeмяу + "). Возможно, окно защищено.",true);
                    }
                });
            } catch (Exception errorмяу) { finish(requestмяу,"Захват не разрешён. Требуется доступ в специальных возможностях Android.",true); }
        }, 220);
    }
    private void process(int requestмяу, String modeмяу, Bitmap frameмяу) {
        try {
            int widthмяу=frameмяу.getWidth(), heightмяу=frameмяу.getHeight();
            if(Config.DEMOмяу.equals(modeмяу)) {
                mainмяу.post(() -> finish(requestмяу,"Тест успешен · " + widthмяу + " × " + heightмяу + "\nСнимок получен. Сеть не использована.",false)); return;
            }
            Bitmap scaledмяу=frameмяу;
            int maxмяу=Math.max(widthмяу,heightмяу);
            if(maxмяу>2400) scaledмяу=Bitmap.createScaledBitmap(frameмяу,Math.round(widthмяу*2400f/maxмяу),Math.round(heightмяу*2400f/maxмяу),true);
            ByteArrayOutputStream bytesмяу=new ByteArrayOutputStream();
            scaledмяу.compress(Bitmap.CompressFormat.JPEG,90,bytesмяу);
            if(scaledмяу!=frameмяу) scaledмяу.recycle();
            byte[] jpegмяу=bytesмяу.toByteArray();
            if(Config.SHAREмяу.equals(modeмяу)) {
                mainмяу.post(() -> {
                    if(requestмяу!=sequenceмяу) return;
                    busyмяу=false; removeCard();
                    resumeFloatingButton();
                    Uri uriмяу=CaptureProvider.publish(jpegмяу);
                    Intent sendмяу=new Intent(Intent.ACTION_SEND).setType("image/jpeg");
                    sendмяу.putExtra(Intent.EXTRA_STREAM,uriмяу);
                    sendмяу.putExtra(Intent.EXTRA_TEXT,configмяу.prompt());
                    sendмяу.setClipData(ClipData.newRawUri("Снимок экрана",uriмяу));
                    sendмяу.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                    Intent chooseмяу=Intent.createChooser(sendмяу,"Передать снимок").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                    try { startActivity(chooseмяу); }
                    catch(Exception errorмяу) { show("Не удалось открыть меню передачи.",true,false); }
                }); return;
            }
            mainмяу.post(() -> { if(requestмяу==sequenceмяу) show("Модель анализирует снимок…",false,true); });
            String resultмяу=Config.CHATGPT.equals(modeмяу) ? new ChatGptClient(configмяу).analyze(jpegмяу) : ApiClient.analyze(configмяу,jpegмяу);
            mainмяу.post(() -> finish(requestмяу,resultмяу,false));
        } catch (Exception errorмяу) {
            String messageмяу=errorмяу instanceof IllegalStateException || errorмяу instanceof IllegalArgumentException
                ? errorмяу.getMessage() : "Не удалось подключиться к API. Возможно, проблема с сетью, авторизацией или адресом.";
            mainмяу.post(() -> finish(requestмяу,messageмяу,true));
        } finally { frameмяу.recycle(); }
    }
    private void finish(int requestмяу,String messageмяу,boolean errorмяу) {
        if(requestмяу!=sequenceмяу) return;
        busyмяу=false;
        if (!configмяу.ghostMode()) {
            displayFinal(messageмяу,errorмяу);
            return;
        }
        // Sample the current background after removing the loading overlay.
        removeCard();
        mainмяу.postDelayed(() -> {
            if (requestмяу != sequenceмяу) return;
            try {
                takeScreenshot(Display.DEFAULT_DISPLAY, getMainExecutor(), new TakeScreenshotCallback() {
                    @Override public void onSuccess(ScreenshotResult result) {
                        HardwareBuffer buffer = result.getHardwareBuffer();
                        Bitmap wrapped = null, image = null;
                        try {
                            if (requestмяу != sequenceмяу) return;
                            wrapped = Bitmap.wrapHardwareBuffer(buffer, result.getColorSpace());
                            if (wrapped != null) {
                                image = wrapped.copy(Bitmap.Config.ARGB_8888, false);
                                ghostColor = sampleGhost(image, messageмяу);
                            }
                        } catch (Exception ignored) {
                            // Use the color sampled from the original capture if the second one fails.
                        } finally {
                            if (image != null) image.recycle();
                            if (wrapped != null) wrapped.recycle();
                            buffer.close();
                        }
                        if (requestмяу == sequenceмяу) displayFinal(messageмяу, errorмяу);
                    }
                    @Override public void onFailure(int code) {
                        if (requestмяу == sequenceмяу) displayFinal(messageмяу, errorмяу);
                    }
                });
            } catch (Exception ignored) {
                if (requestмяу == sequenceмяу) displayFinal(messageмяу, errorмяу);
            }
        }, 350);
    }
    private void removeCard() {
        if(cardмяу!=null) {
            try { windowsмяу.removeViewImmediate(cardмяу); } catch(Exception ignoredмяу) {}
            cardмяу=null;
        }
    }
    private void dismiss() { sequenceмяу++; busyмяу=false; removeCard(); resumeFloatingButton(); }
    private int ghostBottomOffset() {
        android.graphics.Insets bars = windowsмяу.getCurrentWindowMetrics().getWindowInsets()
            .getInsetsIgnoringVisibility(android.view.WindowInsets.Type.navigationBars());
        return Math.max(Ui.dp(this, 20), bars.bottom + Ui.dp(this, 5));
    }

    private int ghostMaxWidth() {
        return windowsмяу.getCurrentWindowMetrics().getBounds().width() - Ui.dp(this, 24);
    }

    private TextView ghostView(String message) {
        TextView text = GhostText.create(this, message, configмяу.ghostFontSize());
        text.setMaxWidth(ghostMaxWidth());
        return text;
    }

    private int sampleGhost(Bitmap image, String message) {
        TextView text = ghostView(message);
        text.measure(View.MeasureSpec.makeMeasureSpec(ghostMaxWidth(), View.MeasureSpec.AT_MOST),
            View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
        android.graphics.Rect window = windowsмяу.getCurrentWindowMetrics().getBounds();
        int width = text.getMeasuredWidth(), height = text.getMeasuredHeight();
        int bottom = window.height() - ghostBottomOffset();
        android.graphics.Rect region = new android.graphics.Rect(
            (window.width() - width) / 2, bottom - height, (window.width() + width) / 2, bottom);
        return GhostText.sample(image, region);
    }

    private void showGhost(String message) {
        TextView text = ghostView(message);
        GhostText.applyColor(text, ghostColor);
        text.setContentDescription("Screen Lens: " + message);
        text.setOnClickListener(v -> dismiss());
        // A swipe starting on the compact text also closes it.
        final float[] start = new float[2];
        text.setOnTouchListener((view, event) -> {
            if (event.getActionMasked() == MotionEvent.ACTION_DOWN) {
                start[0] = event.getRawX(); start[1] = event.getRawY();
            } else if (event.getActionMasked() == MotionEvent.ACTION_UP &&
                (Math.abs(event.getRawX() - start[0]) > Ui.dp(this, 28) ||
                 Math.abs(event.getRawY() - start[1]) > Ui.dp(this, 28))) {
                dismiss();
                return true;
            }
            return false;
        });
        WindowManager.LayoutParams params = new WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT, WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
            PixelFormat.TRANSLUCENT);
        params.gravity = Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL;
        params.y = ghostBottomOffset();
        try { windowsмяу.addView(text, params); cardмяу = text; }
        catch (Exception ignored) { android.widget.Toast.makeText(this, message, android.widget.Toast.LENGTH_LONG).show(); }
    }
    private void show(String messageмяу,boolean errorмяу,boolean loadingмяу) {
        removeCard();
        if (configмяу.ghostMode()) {
            showGhost(messageмяу);
            return;
        }
        LinearLayout boxмяу = ResponseCard.create(this, messageмяу, errorмяу, loadingмяу, this::dismiss);
        boxмяу.setElevation(Ui.dp(this,12));
        WindowManager.LayoutParams paramsмяу=new WindowManager.LayoutParams(
            Math.max(Ui.dp(this,240),getResources().getDisplayMetrics().widthPixels-Ui.dp(this,24)),
            WindowManager.LayoutParams.WRAP_CONTENT,WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
            PixelFormat.TRANSLUCENT);
        paramsмяу.gravity=Gravity.BOTTOM|Gravity.CENTER_HORIZONTAL; paramsмяу.y=Ui.dp(this,44);
        try { windowsмяу.addView(boxмяу,paramsмяу); cardмяу=boxмяу; }
        catch(Exception ignoredмяу) { android.widget.Toast.makeText(this,messageмяу,android.widget.Toast.LENGTH_LONG).show(); }
    }
}
