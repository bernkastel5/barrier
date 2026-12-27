package com.example.barrier;

import android.app.Activity;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;

/**
 * The barrier itself: three free-text fields and an "Открыть" button that becomes
 * enabled only when all three are filled. We never inspect what the user writes —
 * closing this Activity simply reveals the app that was already launched underneath.
 */
public class BarrierActivity extends Activity {

    public static final String EXTRA_PACKAGE = "com.example.barrier.extra.PACKAGE";

    private String targetPackage;
    private EditText goal;
    private EditText time;
    private EditText done;
    private Button open;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        targetPackage = getIntent().getStringExtra(EXTRA_PACKAGE);
        if (targetPackage == null) {
            // No target to guard (e.g. system killed/recreated the Activity).
            finish();
            return;
        }

        setContentView(R.layout.activity_barrier);

        TextView targetName = findViewById(R.id.barrier_target);
        ImageView icon = findViewById(R.id.barrier_icon);
        goal = findViewById(R.id.field_goal);
        time = findViewById(R.id.field_time);
        done = findViewById(R.id.field_done);
        open = findViewById(R.id.button_open);

        PackageManager pm = getPackageManager();
        try {
            ApplicationInfo ai = pm.getApplicationInfo(targetPackage, 0);
            targetName.setText(pm.getApplicationLabel(ai));
            icon.setImageDrawable(pm.getApplicationIcon(ai));
        } catch (PackageManager.NameNotFoundException e) {
            targetName.setText(targetPackage);
        }

        TextWatcher w = new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                updateButton();
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        };
        goal.addTextChangedListener(w);
        time.addTextChangedListener(w);
        done.addTextChangedListener(w);

        open.setOnClickListener(v -> {
            // Grant a one-time pass for this app, then close the barrier. The target
            // app is already running underneath, so finishing reveals it.
            BarrierController.grantBypass(targetPackage);
            BarrierController.setBarrierShowing(false, targetPackage);
            finish();
        });

        updateButton();
    }

    private void updateButton() {
        boolean ok = !goal.getText().toString().trim().isEmpty()
                && !time.getText().toString().trim().isEmpty()
                && !done.getText().toString().trim().isEmpty();
        open.setEnabled(ok);
    }

    @Override
    protected void onResume() {
        super.onResume();
        BarrierController.setBarrierShowing(true, targetPackage);
    }

    @Override
    protected void onPause() {
        super.onPause();
        BarrierController.setBarrierShowing(false, targetPackage);
    }
}
