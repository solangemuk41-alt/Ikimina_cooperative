package com.example.ikimina.ui.common;

import android.app.Dialog;
import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.os.Bundle;
import android.view.View;
import android.view.Window;
import android.widget.TextView;

import androidx.annotation.NonNull;

import com.example.ikimina.R;
import com.example.ikimina.databinding.DialogSecurityPinBinding;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;

/**
 * Standard Security PIN Verification Dialog for approving disbursements,
 * authorization of cooperative withdrawals, and regulatory modifications.
 */
public class DialogSecurityPin extends Dialog {

    public interface OnPinAuthorizedListener {
        void onPinAuthorized(String pin);
    }

    private final String actionDescription;
    private final OnPinAuthorizedListener listener;

    private TextInputEditText etSecurityPin;
    private TextView tvPinError;
    private TextView tvPinDialogPrompt;

    public DialogSecurityPin(@NonNull Context context, String actionDescription, @NonNull OnPinAuthorizedListener listener) {
        super(context);
        this.actionDescription = actionDescription;
        this.listener = listener;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        setContentView(R.layout.dialog_security_pin);

        if (getWindow() != null) {
            getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        }

        etSecurityPin = findViewById(R.id.etSecurityPin);
        tvPinError = findViewById(R.id.tvPinError);
        tvPinDialogPrompt = findViewById(R.id.tvPinDialogPrompt);
        MaterialButton btnCancel = findViewById(R.id.btnCancelPin);
        MaterialButton btnConfirm = findViewById(R.id.btnConfirmPin);

        if (actionDescription != null && !actionDescription.isEmpty()) {
            tvPinDialogPrompt.setText(actionDescription);
        }

        btnCancel.setOnClickListener(v -> dismiss());

        btnConfirm.setOnClickListener(v -> {
            String pin = etSecurityPin.getText() != null ? etSecurityPin.getText().toString().trim() : "";
            if (pin.length() != 4) {
                tvPinError.setText(R.string.security_pin_empty);
                tvPinError.setVisibility(View.VISIBLE);
                return;
            }

            tvPinError.setVisibility(View.GONE);
            dismiss();
            listener.onPinAuthorized(pin);
        });
    }

    public static void show(@NonNull Context context, String actionDescription, @NonNull OnPinAuthorizedListener listener) {
        DialogSecurityPin dialog = new DialogSecurityPin(context, actionDescription, listener);
        dialog.show();
    }
}
