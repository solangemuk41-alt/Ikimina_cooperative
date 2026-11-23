package com.example.ikimina.ui.president;

import android.os.Bundle;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.example.ikimina.data.api.ApiClient;
import com.example.ikimina.data.model.ApiResponse;
import com.example.ikimina.data.session.SecureSessionManager;
import com.example.ikimina.databinding.ActivityPresidentCooperativeInfoBinding;
import com.google.gson.JsonObject;

import java.text.NumberFormat;
import java.util.Locale;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class PresidentCooperativeInfoActivity extends com.example.ikimina.ui.common.BaseActivity {

    private ActivityPresidentCooperativeInfoBinding binding;
    private final NumberFormat currencyFormat = NumberFormat.getNumberInstance(Locale.US);

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityPresidentCooperativeInfoBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        binding.toolbarCoopInfo.setNavigationOnClickListener(v -> finish());

        loadCooperativeProfile();
    }

    private void loadCooperativeProfile() {
        long coopId = SecureSessionManager.getInstance(this).getCooperativeId() != null
                ? SecureSessionManager.getInstance(this).getCooperativeId() : 1L;

        ApiClient.getService().getPresidentCooperativeInfo(coopId).enqueue(new Callback<ApiResponse<JsonObject>>() {
            @Override
            public void onResponse(@NonNull Call<ApiResponse<JsonObject>> call, @NonNull Response<ApiResponse<JsonObject>> response) {
                if (response.isSuccessful() && response.body() != null && response.body().isSuccess()) {
                    JsonObject data = response.body().getData();
                    if (data != null) {
                        String name = data.has("name") ? data.get("name").getAsString() : "Cooperative";
                        String code = data.has("code") ? data.get("code").getAsString() : "COOP-001";
                        String reg = data.has("registration_number") ? data.get("registration_number").getAsString() : "REG-2024";
                        String prov = data.has("province") ? data.get("province").getAsString() : "";
                        String dist = data.has("district") ? data.get("district").getAsString() : "";
                        String sec = data.has("sector") ? data.get("sector").getAsString() : "";
                        String addr = data.has("address") ? data.get("address").getAsString() : "";
                        String phone = data.has("phone") ? data.get("phone").getAsString() : "";
                        String email = data.has("email") ? data.get("email").getAsString() : "";
                        String status = data.has("status") ? data.get("status").getAsString() : "ACTIVE";

                        int members = data.has("active_members_count") ? data.get("active_members_count").getAsInt() : 0;
                        double savings = data.has("total_savings_pool") ? data.get("total_savings_pool").getAsDouble() : 0.0;

                        String presName = data.has("president_name") && !data.get("president_name").isJsonNull()
                                ? data.get("president_name").getAsString() : "President Not Assigned";
                        String presEmail = data.has("president_email") && !data.get("president_email").isJsonNull()
                                ? data.get("president_email").getAsString() : "";
                        String presPhone = data.has("president_phone") && !data.get("president_phone").isJsonNull()
                                ? data.get("president_phone").getAsString() : "";

                        binding.tvCoopName.setText(name);
                        binding.tvCoopRegCode.setText("Reg No: " + reg + " • Code: " + code);
                        binding.tvCoopStatusBadge.setText(status + " — In Compliance with RCA");

                        binding.tvSavingsPool.setText(currencyFormat.format(savings) + " RWF");
                        binding.tvActiveMembersCount.setText(String.valueOf(members));

                        binding.tvCoopLocation.setText("Province: " + prov + " • District: " + dist + "\nSector: " + sec);
                        binding.tvCoopAddress.setText("Physical Address: " + addr);
                        binding.tvCoopContact.setText("Phone: " + phone + " • Email: " + email);

                        binding.tvPresidentName.setText("Current President: " + presName);
                        binding.tvPresidentContact.setText("Email: " + presEmail + " • Phone: " + presPhone);
                    }
                }
            }

            @Override
            public void onFailure(@NonNull Call<ApiResponse<JsonObject>> call, @NonNull Throwable t) {
                Toast.makeText(PresidentCooperativeInfoActivity.this, "Network error: " + t.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }
}
