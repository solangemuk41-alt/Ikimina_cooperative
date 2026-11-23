package com.example.ikimina.ui.admin;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.ikimina.data.api.ApiClient;
import com.example.ikimina.data.model.ApiResponse;
import com.example.ikimina.databinding.ActivityAdminSecurityBinding;
import com.example.ikimina.databinding.ItemAuditLogBinding;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.util.ArrayList;
import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class AdminSecurityActivity extends com.example.ikimina.ui.common.BaseActivity {

    private ActivityAdminSecurityBinding binding;
    private SecurityAuditAdapter adapter;
    private final List<JsonObject> auditList = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityAdminSecurityBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        binding.toolbarSecurity.setNavigationOnClickListener(v -> finish());

        adapter = new SecurityAuditAdapter();
        binding.rvSecurityAudits.setLayoutManager(new LinearLayoutManager(this));
        binding.rvSecurityAudits.setAdapter(adapter);

        loadSecurityData();
    }

    private void loadSecurityData() {
        binding.pbSecurityLoading.setVisibility(View.VISIBLE);

        ApiClient.getService().getAdminSecurity().enqueue(new Callback<ApiResponse<JsonObject>>() {
            @Override
            public void onResponse(@NonNull Call<ApiResponse<JsonObject>> call, @NonNull Response<ApiResponse<JsonObject>> response) {
                binding.pbSecurityLoading.setVisibility(View.GONE);
                if (response.isSuccessful() && response.body() != null && response.body().isSuccess()) {
                    JsonObject data = response.body().getData();
                    if (data != null) {
                        int activeSessions = data.has("active_sessions_count") ? data.get("active_sessions_count").getAsInt() : 1;
                        int tempPass = data.has("temporary_passwords_pending") ? data.get("temporary_passwords_pending").getAsInt() : 0;

                        binding.tvActiveSessions.setText(String.valueOf(activeSessions));
                        binding.tvTempPasswords.setText(String.valueOf(tempPass));

                        auditList.clear();
                        if (data.has("security_audit_events") && data.get("security_audit_events").isJsonArray()) {
                            JsonArray arr = data.getAsJsonArray("security_audit_events");
                            for (JsonElement el : arr) {
                                if (el.isJsonObject()) auditList.add(el.getAsJsonObject());
                            }
                        }
                        adapter.notifyDataSetChanged();
                        binding.tvEmptySecurity.setVisibility(auditList.isEmpty() ? View.VISIBLE : View.GONE);
                        binding.rvSecurityAudits.setVisibility(auditList.isEmpty() ? View.GONE : View.VISIBLE);
                    }
                } else {
                    Toast.makeText(AdminSecurityActivity.this, "Failed to load security metrics", Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(@NonNull Call<ApiResponse<JsonObject>> call, @NonNull Throwable t) {
                binding.pbSecurityLoading.setVisibility(View.GONE);
                Toast.makeText(AdminSecurityActivity.this, "Network error: " + t.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }

    class SecurityAuditAdapter extends RecyclerView.Adapter<SecurityAuditAdapter.ViewHolder> {

        @NonNull
        @Override
        public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            ItemAuditLogBinding itemBinding = ItemAuditLogBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false);
            return new ViewHolder(itemBinding);
        }

        @Override
        public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
            JsonObject obj = auditList.get(position);
            holder.binding.tvAuditEvent.setText(obj.has("event") ? obj.get("event").getAsString() : "SECURITY");
            holder.binding.tvAuditResult.setText(obj.has("result") ? obj.get("result").getAsString() : "SUCCESS");
            holder.binding.tvAuditDetails.setText(obj.has("details") ? obj.get("details").getAsString() : "-");

            String user = obj.has("acting_user") ? obj.get("acting_user").getAsString() : "System";
            String role = obj.has("role") ? obj.get("role").getAsString() : "";
            holder.binding.tvAuditUser.setText("Actor: " + user + " (" + role + ")");

            String ip = obj.has("ip_address") ? obj.get("ip_address").getAsString() : "127.0.0.1";
            holder.binding.tvAuditIp.setText("IP: " + ip);

            String time = obj.has("created_at") ? obj.get("created_at").getAsString() : "";
            holder.binding.tvAuditTimestamp.setText(time);
        }

        @Override
        public int getItemCount() {
            return auditList.size();
        }

        class ViewHolder extends RecyclerView.ViewHolder {
            final ItemAuditLogBinding binding;
            public ViewHolder(ItemAuditLogBinding binding) {
                super(binding.getRoot());
                this.binding = binding;
            }
        }
    }
}
