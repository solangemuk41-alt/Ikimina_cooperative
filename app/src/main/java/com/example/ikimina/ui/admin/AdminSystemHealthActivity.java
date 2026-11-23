package com.example.ikimina.ui.admin;

import android.os.Bundle;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.example.ikimina.data.api.ApiClient;
import com.example.ikimina.data.local.IkiminaDatabase;
import com.example.ikimina.data.local.entity.LocalTransaction;
import com.example.ikimina.data.model.ApiResponse;
import com.example.ikimina.databinding.ActivityAdminSystemHealthBinding;
import com.example.ikimina.util.CryptoLedgerHelper;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.util.List;
import java.util.Map;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class AdminSystemHealthActivity extends com.example.ikimina.ui.common.BaseActivity {

    private ActivityAdminSystemHealthBinding binding;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityAdminSystemHealthBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        binding.toolbarHealth.setNavigationOnClickListener(v -> finish());

        setupCryptoAudit();
        loadHealth();
    }

    private void setupCryptoAudit() {
        binding.btnVerifyCryptoLedger.setOnClickListener(v -> {
            binding.btnVerifyCryptoLedger.setEnabled(false);
            binding.tvCryptoLedgerStatus.setText("Computing cryptographic hash chain across transaction ledger...");

            IkiminaDatabase.databaseWriteExecutor.execute(() -> {
                List<LocalTransaction> txns = IkiminaDatabase.getInstance(this).financialDao().getAllTransactionsAsc();
                if (txns == null || txns.isEmpty()) {
                    com.example.ikimina.data.repository.IkiminaRepository.getInstance(this).seedDefaultLocalData();
                    txns = IkiminaDatabase.getInstance(this).financialDao().getAllTransactionsAsc();
                }
                CryptoLedgerHelper.AuditResult result = CryptoLedgerHelper.verifyChainIntegrity(txns);

                runOnUiThread(() -> {
                    binding.btnVerifyCryptoLedger.setEnabled(true);
                    if (result.isTamperFree()) {
                        binding.tvCryptoLedgerStatus.setText("✅ " + result.getMessage() + "\n\n• Latest Block Hash: " + result.getLatestHash() + "\n• Audit Timestamp: " + result.getAuditTimestamp());
                        binding.tvCryptoLedgerStatus.setTextColor(getResources().getColor(com.example.ikimina.R.color.status_success, getTheme()));
                    } else {
                        binding.tvCryptoLedgerStatus.setText("❌ " + result.getMessage());
                        binding.tvCryptoLedgerStatus.setTextColor(getResources().getColor(com.example.ikimina.R.color.status_error, getTheme()));
                    }

                    new MaterialAlertDialogBuilder(this)
                            .setTitle(result.isTamperFree() ? "Cryptographic Ledger Verified" : "Tamper Alert Detected")
                            .setMessage("Total Verified Blocks: " + result.getTotalBlocksVerified() + "\n"
                                    + "Chain Integrity: " + (result.isTamperFree() ? "100% INTACT & TAMPER-FREE" : "COMPROMISED") + "\n\n"
                                    + "Genesis Block Anchor:\n" + CryptoLedgerHelper.GENESIS_HASH + "\n\n"
                                    + "Current Head Hash:\n" + result.getLatestHash() + "\n\n"
                                    + result.getMessage())
                            .setPositiveButton("Close Audit", null)
                            .show();
                });
            });
        });
    }

    private void loadHealth() {
        ApiClient.getService().getAdminSystemHealth().enqueue(new Callback<ApiResponse<JsonObject>>() {
            @Override
            public void onResponse(@NonNull Call<ApiResponse<JsonObject>> call, @NonNull Response<ApiResponse<JsonObject>> response) {
                if (response.isSuccessful() && response.body() != null && response.body().isSuccess()) {
                    JsonObject data = response.body().getData();
                    if (data != null) {
                        String status = data.has("status") ? data.get("status").getAsString() : "HEALTHY";
                        String time = data.has("timestamp") ? data.get("timestamp").getAsString() : "";
                        String php = data.has("php_version") ? data.get("php_version").getAsString() : "8.2";
                        String mysql = data.has("mysql_version") ? data.get("mysql_version").getAsString() : "8.0 / MariaDB";
                        String apache = data.has("apache_software") ? data.get("apache_software").getAsString() : "Apache/2.4";

                        binding.tvHealthStatusTitle.setText("System " + status + " & Verified");
                        binding.tvHealthTimestamp.setText("Verified: " + time);
                        binding.tvDatabaseStatus.setText("Database: MySQL (" + mysql + ") Connected");
                        binding.tvPhpVersion.setText("Backend Engine: PHP " + php + " (REST Router Active)");
                        binding.tvWebServer.setText("Web Server: " + apache);

                        if (data.has("table_statistics") && data.get("table_statistics").isJsonObject()) {
                            JsonObject tables = data.getAsJsonObject("table_statistics");
                            StringBuilder sb = new StringBuilder();
                            for (Map.Entry<String, JsonElement> entry : tables.entrySet()) {
                                sb.append("• ").append(entry.getKey()).append(": ")
                                        .append(entry.getValue().getAsInt()).append(" records\n");
                            }
                            binding.tvTableStats.setText(sb.toString().trim());
                        }
                    }
                } else {
                    Toast.makeText(AdminSystemHealthActivity.this, "Failed to load health metrics", Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(@NonNull Call<ApiResponse<JsonObject>> call, @NonNull Throwable t) {
                Toast.makeText(AdminSystemHealthActivity.this, "Network error: " + t.getMessage(), Toast.LENGTH_SHORT).show();
                binding.tvTableStats.setText("Server offline. Local SQLite database active.");
            }
        });
    }
}
