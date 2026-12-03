package com.quick.applock;

import android.app.Activity;
import android.app.AlertDialog;
import android.hardware.biometrics.BiometricPrompt;
import android.hardware.fingerprint.FingerprintManager;
import android.os.Build;
import android.os.Bundle;
import android.os.CancellationSignal;
import android.text.InputType;
import android.view.Gravity;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

public class LockActivity extends Activity {
    static final String EXTRA_PACKAGE = "locked_package";
    private String targetPackage = "";
    private final int dark = 0xFF17313B, teal = 0xFF138E87, muted = 0xFF657B84;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
                | WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED
                | WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON);
        targetPackage = getIntent().getStringExtra(EXTRA_PACKAGE);
        if (targetPackage == null) targetPackage = "";

        if (!AppPrefs.hasCredential(this, "pin") && !AppPrefs.hasCredential(this, "pattern")) {
            new AlertDialog.Builder(this)
                    .setTitle("إعداد القفل مطلوب")
                    .setMessage("افتح درع التطبيقات وأنشئ رقماً سرياً أو نمطاً قبل تفعيل حماية التطبيقات.")
                    .setCancelable(false)
                    .setPositiveButton("فتح الإعدادات", (d, w) -> {
                        startActivity(new android.content.Intent(this, MainActivity.class));
                        finish();
                    }).show();
            return;
        }
        buildScreen();
    }

    @Override
    protected void onResume() {
        super.onResume();
        LockService.lockVisible = true;
    }

    @Override
    protected void onStop() {
        super.onStop();
        // If authentication did not succeed, the next foreground event can
        // safely bring the lock back instead of leaving a protected app open.
        if (!isChangingConfigurations()) LockService.lockVisible = false;
    }

    private TextView label(String s, int size, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(size);
        t.setTextColor(color);
        t.setGravity(Gravity.CENTER);
        if (bold) t.setTypeface(null, 1);
        return t;
    }

    private Button action(String s, Runnable r) {
        Button b = new Button(this);
        b.setText(s);
        b.setAllCaps(false);
        b.setTextColor(0xFFFFFFFF);
        b.setBackgroundTintList(android.content.res.ColorStateList.valueOf(teal));
        b.setOnClickListener(v -> r.run());
        return b;
    }

    private void buildScreen() {
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(28, 28, 28, 28);
        page.setGravity(Gravity.CENTER);
        page.setBackgroundColor(0xFFF4F7F8);
        page.addView(label("درع التطبيقات", 27, dark, true));
        page.addView(label("هذا التطبيق محمي", 17, muted, false));

        if (AppPrefs.hasCredential(this, "pin")) {
            EditText pin = new EditText(this);
            pin.setHint("الرقم السري");
            pin.setGravity(Gravity.CENTER);
            pin.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_VARIATION_PASSWORD);
            page.addView(pin, new LinearLayout.LayoutParams(-1, -2));
            page.addView(action("فتح بالرقم السري", () -> {
                if (AppPrefs.verifyCredential(this, "pin", pin.getText().toString())) unlock();
                else Toast.makeText(this, "الرقم السري غير صحيح", Toast.LENGTH_SHORT).show();
            }));
        }

        if (AppPrefs.hasCredential(this, "pattern")) {
            page.addView(label("أو ارسم نمط القفل", 15, muted, true));
            PatternView pattern = new PatternView(this);
            page.addView(pattern, new LinearLayout.LayoutParams(-1, 270));
            pattern.setListener(value -> {
                if (AppPrefs.verifyCredential(this, "pattern", value)) unlock();
                else {
                    Toast.makeText(this, "النمط غير صحيح", Toast.LENGTH_SHORT).show();
                    pattern.postDelayed(pattern::reset, 450);
                }
            });
        }
        page.addView(action("استخدام بصمة الإصبع", this::authenticateFingerprint));
        setContentView(page);
    }

    private void unlock() {
        LockService.unlockedPackage = targetPackage;
        LockService.lockVisible = false;
        finish();
    }

    private void authenticateFingerprint() {
        try {
            if (Build.VERSION.SDK_INT >= 28) {
                BiometricPrompt prompt = new BiometricPrompt.Builder(this)
                        .setTitle("التحقق بالبصمة")
                        .setSubtitle("افتح التطبيق المحمي ببصمة جهازك")
                        .setDescription("استخدم بصمة مسجلة على هذا الهاتف")
                        .setNegativeButton("استخدام الرمز أو النمط", getMainExecutor(), (d, w) -> {})
                        .build();
                prompt.authenticate(new CancellationSignal(), getMainExecutor(),
                        new BiometricPrompt.AuthenticationCallback() {
                            @Override
                            public void onAuthenticationSucceeded(BiometricPrompt.AuthenticationResult result) {
                                super.onAuthenticationSucceeded(result);
                                runOnUiThread(LockActivity.this::unlock);
                            }
                        });
            } else if (Build.VERSION.SDK_INT >= 23) {
                FingerprintManager fm = (FingerprintManager) getSystemService(FINGERPRINT_SERVICE);
                if (fm == null || !fm.isHardwareDetected() || !fm.hasEnrolledFingerprints()) {
                    Toast.makeText(this, "لا توجد بصمة مسجلة على الجهاز", Toast.LENGTH_LONG).show();
                    return;
                }
                fm.authenticate(null, new CancellationSignal(), 0,
                        new FingerprintManager.AuthenticationCallback() {
                            @Override
                            public void onAuthenticationSucceeded(FingerprintManager.AuthenticationResult result) {
                                runOnUiThread(LockActivity.this::unlock);
                            }
                            @Override
                            public void onAuthenticationFailed() {
                                runOnUiThread(() -> Toast.makeText(LockActivity.this,
                                        "البصمة غير مطابقة", Toast.LENGTH_SHORT).show());
                            }
                        }, null);
            }
        } catch (Exception e) {
            Toast.makeText(this, "تعذر تشغيل البصمة. تحقق من إعدادات الهاتف.", Toast.LENGTH_LONG).show();
        }
    }

    @Override
    public void onBackPressed() {
        // Do not dismiss the lock with the Back button.
    }
}
