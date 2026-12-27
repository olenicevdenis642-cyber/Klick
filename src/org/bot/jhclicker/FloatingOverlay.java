package org.bot.jhclicker;

import android.app.Activity;
import android.content.Context;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.text.InputType;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

public class FloatingOverlay {
    private static WindowManager wm;
    private static LinearLayout rootLayout;
    private static LinearLayout settingsPanel;
    private static TextView infoText;
    private static TextView statusDot;
    private static Button toggleBtn;
    
    public static boolean isRunning = false;
    public static int maxLoops = 0;
    public static int troopsCount = 40;
    public static float clickDelay = 0.12f;
    public static int currentLoop = 0;
    private static long startTimeMs = 0;
    private static Handler handler = new Handler(Looper.getMainLooper());

    private static GradientDrawable createRoundBg(int fillColor, int strokeColor, int radiusDp) {
        GradientDrawable gd = new GradientDrawable();
        gd.setColor(fillColor);
        gd.setCornerRadius(radiusDp * 2.5f);
        if (strokeColor != 0) gd.setStroke(3, strokeColor);
        return gd;
    }

    public static void show(final Activity activity) {
        if (rootLayout != null) return;
        wm = (WindowManager) activity.getSystemService(Context.WINDOW_SERVICE);
        int layoutFlag = (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
                ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                : WindowManager.LayoutParams.TYPE_PHONE;

        final WindowManager.LayoutParams params = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT, WindowManager.LayoutParams.WRAP_CONTENT,
                layoutFlag, WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE, PixelFormat.TRANSLUCENT);
        params.gravity = Gravity.TOP | Gravity.START;
        params.x = 40; params.y = 80;

        rootLayout = new LinearLayout(activity);
        rootLayout.setOrientation(LinearLayout.VERTICAL);
        rootLayout.setBackground(createRoundBg(Color.parseColor("#E6141821"), Color.parseColor("#3B82F6"), 16));
        rootLayout.setPadding(24, 16, 24, 16);

        LinearLayout topBar = new LinearLayout(activity);
        topBar.setOrientation(LinearLayout.HORIZONTAL);
        topBar.setGravity(Gravity.CENTER_VERTICAL);

        TextView dragHandle = new TextView(activity);
        dragHandle.setText("⠿ ");
        dragHandle.setTextColor(Color.parseColor("#64748B"));
        topBar.addView(dragHandle);

        statusDot = new TextView(activity);
        statusDot.setText("● ");
        statusDot.setTextColor(Color.parseColor("#EF4444"));
        topBar.addView(statusDot);

        infoText = new TextView(activity);
        infoText.setText("Круг: 0  |  0ч 00мин");
        infoText.setTextColor(Color.WHITE);
        infoText.setTypeface(null, Typeface.BOLD);
        infoText.setPadding(4, 0, 20, 0);
        topBar.addView(infoText);

        toggleBtn = new Button(activity);
        toggleBtn.setText("СТАРТ");
        toggleBtn.setTextColor(Color.WHITE);
        toggleBtn.setBackground(createRoundBg(Color.parseColor("#10B981"), 0, 10));
        topBar.addView(toggleBtn);

        Button gearBtn = new Button(activity);
        gearBtn.setText("⚙");
        gearBtn.setTextColor(Color.WHITE);
        gearBtn.setBackground(createRoundBg(Color.parseColor("#27303F"), Color.parseColor("#475569"), 10));
        topBar.addView(gearBtn);
        rootLayout.addView(topBar);

        settingsPanel = new LinearLayout(activity);
        settingsPanel.setOrientation(LinearLayout.VERTICAL);
        settingsPanel.setVisibility(View.GONE);

        final EditText loopsEdit = createField(activity, "Круги (0=вечно):", String.valueOf(maxLoops));
        final EditText troopsEdit = createField(activity, "Юнитов за атаку:", String.valueOf(troopsCount));
        final EditText speedEdit = createField(activity, "Скорость (сек):", String.valueOf(clickDelay));

        Button saveBtn = new Button(activity);
        saveBtn.setText("ПРИМЕНИТЬ");
        saveBtn.setTextColor(Color.WHITE);
        saveBtn.setBackground(createRoundBg(Color.parseColor("#3B82F6"), 0, 10));
        saveBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                try {
                    maxLoops = Integer.parseInt(loopsEdit.getText().toString());
                    troopsCount = Integer.parseInt(troopsEdit.getText().toString());
                    clickDelay = Float.parseFloat(speedEdit.getText().toString());
                } catch (Exception ignored) {}
                settingsPanel.setVisibility(View.GONE);
                params.flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE;
                wm.updateViewLayout(rootLayout, params);
            }
        });
        settingsPanel.addView(saveBtn);
        rootLayout.addView(settingsPanel);

        gearBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                settingsPanel.setVisibility(settingsPanel.getVisibility() == View.GONE ? View.VISIBLE : View.GONE);
                params.flags = (settingsPanel.getVisibility() == View.VISIBLE)
                        ? WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL : WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE;
                wm.updateViewLayout(rootLayout, params);
            }
        });

        toggleBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                isRunning = !isRunning;
                if (isRunning) {
                    startTimeMs = System.currentTimeMillis();
                    currentLoop = 0;
                    toggleBtn.setText("СТОП");
                    toggleBtn.setBackground(createRoundBg(Color.parseColor("#EF4444"), 0, 10));
                    statusDot.setTextColor(Color.parseColor("#10B981"));
                    startTimer();
                } else {
                    toggleBtn.setText("СТАРТ");
                    toggleBtn.setBackground(createRoundBg(Color.parseColor("#10B981"), 0, 10));
                    statusDot.setTextColor(Color.parseColor("#EF4444"));
                }
            }
        });

        View.OnTouchListener drag = new View.OnTouchListener() {
            int ix, iy; float tx, ty;
            public boolean onTouch(View v, MotionEvent e) {
                if (e.getAction() == MotionEvent.ACTION_DOWN) { ix = params.x; iy = params.y; tx = e.getRawX(); ty = e.getRawY(); return true; }
                if (e.getAction() == MotionEvent.ACTION_MOVE) { params.x = ix + (int)(e.getRawX() - tx); params.y = iy + (int)(e.getRawY() - ty); wm.updateViewLayout(rootLayout, params); return true; }
                return false;
            }
        };
        infoText.setOnTouchListener(drag); dragHandle.setOnTouchListener(drag);
        wm.addView(rootLayout, params);
    }

    private static EditText createField(Context ctx, String hint, String val) {
        TextView tv = new TextView(ctx); tv.setText(hint); tv.setTextColor(Color.LTGRAY); settingsPanel.addView(tv);
        EditText et = new EditText(ctx); et.setText(val); et.setTextColor(Color.WHITE);
        et.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        settingsPanel.addView(et); return et;
    }

    private static void startTimer() {
        handler.postDelayed(new Runnable() {
            public void run() {
                if (!isRunning) return;
                long sec = (System.currentTimeMillis() - startTimeMs) / 1000;
                infoText.setText(String.format("Круг: %d  |  %dч %02dмин", currentLoop, sec / 3600, (sec % 3600) / 60));
                handler.postDelayed(this, 1000);
            }
        }, 1000);
    }

    public static void stopFromBot() {
        handler.post(new Runnable() {
            @Override
            public void run() {
                isRunning = false;
                if (toggleBtn != null) { toggleBtn.setText("СТАРТ"); toggleBtn.setBackground(createRoundBg(Color.parseColor("#10B981"), 0, 10)); }
            }
        });
    }
}
