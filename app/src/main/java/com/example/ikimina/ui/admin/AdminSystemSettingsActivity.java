package com.example.ikimina.ui.admin;

import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.example.ikimina.data.api.ApiClient;
import com.example.ikimina.data.model.ApiResponse;
import com.example.ikimina.databinding.ActivityAdminSystemSettingsBinding;
import com.google.gson.JsonObject;

import java.util.HashMap;
import java.util.Map;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class AdminSystemSettingsActivity extends com.example.ikimina.ui.common.BaseActivity {

    private ActivityAdminSystemSettingsBinding binding;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityAdminSystemSettingsBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        binding.toolbarSettings.setNavigationOnClickListener(v -> finish());

        loadSettings();

        binding.btnSaveSettings.setOnClickListener(v -> saveSettings());
    }

    private void loadSettings() {
        binding.pbSettingsLoading.setVisibility(View.VISIBLE);
        ApiClient.getService().getAdminSettings().enqueue(new Callback<ApiResponse<JsonObject>>() {
            @Override
            public void onResponse(@NonNull Call<ApiResponse<JsonObject>> call, @NonNull Response<ApiResponse<JsonObject>> response) {
                binding.pbSettingsLoading.setVisibility(View.GONE);
                if (response.isSuccessful() && response.body() != null && response.body().isSuccess()) {
                    JsonObject data = response.body().getData();
                    if (data != null) {
                        if (data.has("min_contribution_rwf")) {
                            binding.etMinContribution.setText(data.get("min_contribution_rwf").getAsString());
                        }
                        if (data.has("default_loan_interest_rate")) {
                            binding.etLoanInterestRate.setText(data.get("default_loan_interest_rate").getAsString());
                        }
                        if (data.has("max_loan_savings_multiplier")) {
                            binding.etLoanMultiplier.setText(data.get("max_loan_savings_multiplier").getAsString());
                        }
                        if (data.has("pres_approval_threshold_rwf")) {
                            binding.etApprovalThreshold.setText(data.get("pres_approval_threshold_rwf").getAsString());
                        }
                        if (data.has("statutory_reserve_share")) {
                            double r = data.get("statutory_reserve_share").getAsDouble() * 100;
                            binding.etStatutoryReserve.setText(String.valueOf((int)r));
                        }
                        if (data.has("required_qualifying_loans")) {
                            binding.etQualifyingLoans.setText(data.get("required_qualifying_loans").getAsString());
                        }
                    }
                }
            }

            @Override
            public void onFailure(@NonNull Call<ApiResponse<JsonObject>> call, @NonNull Throwable t) {
                binding.pbSettingsLoading.setVisibility(View.GONE);
                Toast.makeText(AdminSystemSettingsActivity.this, "Loaded offline default settings", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void saveSettings() {
        String minContrib = binding.etMinContribution.getText() != null ? binding.etMinContribution.getText().toString().trim() : "10000";
        String interestRate = binding.etLoanInterestRate.getText() != null ? binding.etLoanInterestRate.getText().toString().trim() : "9.0";
        String multiplier = binding.etLoanMultiplier.getText() != null ? binding.etLoanMultiplier.getText().toString().trim() : "1.0";
        String threshold = binding.etApprovalThreshold.getText() != null ? binding.etApprovalThreshold.getText().toString().trim() : "500000";
        String reserve = binding.etStatutoryReserve.getText() != null ? binding.etStatutoryReserve.getText().toString().trim() : "30";
        String qualLoans = binding.etQualifyingLoans.getText() != null ? binding.etQualifyingLoans.getText().toString().trim() : "8";

        Map<String, Object> map = new HashMap<>();
        map.put("min_contribution_rwf", minContrib);
        map.put("default_loan_interest_rate", interestRate);
        map.put("max_loan_savings_multiplier", multiplier);
        map.put("pres_approval_threshold_rwf", threshold);
        try {
            double resVal = Double.parseDouble(reserve) / 100.0;
            map.put("statutory_reserve_share", String.valueOf(resVal));
        } catch (Exception e) {
            map.put("statutory_reserve_share", "0.30");
        }
        map.put("required_qualifying_loans", qualLoans);

        binding.pbSettingsLoading.setVisibility(View.VISIBLE);
        binding.btnSaveSettings.setEnabled(false);

        ApiClient.getService().updateAdminSettings(map).enqueue(new Callback<ApiResponse<JsonObject>>() {
            @Override
            public void onResponse(@NonNull Call<ApiResponse<JsonObject>> call, @NonNull Response<ApiResponse<JsonObject>> response) {
                binding.pbSettingsLoading.setVisibility(View.GONE);
                binding.btnSaveSettings.setEnabled(true);
                if (response.isSuccessful() && response.body() != null && response.body().isSuccess()) {
                    Toast.makeText(AdminSystemSettingsActivity.this, "Bylaws & settings updated successfully!", Toast.LENGTH_LONG).show();
                    finish();
                } else {
                    Toast.makeText(AdminSystemSettingsActivity.this, "Failed to save settings", Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(@NonNull Call<ApiResponse<JsonObject>> call, @NonNull Throwable t) {
                binding.pbSettingsLoading.setVisibility(View.GONE);
                binding.btnSaveSettings.setEnabled(true);
                Toast.makeText(AdminSystemSettingsActivity.this, "Network error: " + t.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }
}
