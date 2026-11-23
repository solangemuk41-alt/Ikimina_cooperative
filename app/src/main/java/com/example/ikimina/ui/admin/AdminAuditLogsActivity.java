package com.example.ikimina.ui.admin;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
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
import com.example.ikimina.databinding.ActivityAdminAuditLogsBinding;
import com.example.ikimina.databinding.ItemAuditLogBinding;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.util.ArrayList;
import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class AdminAuditLogsActivity extends com.example.ikimina.ui.common.BaseActivity {

    private ActivityAdminAuditLogsBinding binding;
    private AuditLogAdapter adapter;
    private final List<JsonObject> fullList = new ArrayList<>();
    private final List<JsonObject> filteredList = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityAdminAuditLogsBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        binding.toolbarAuditLogs.setNavigationOnClickListener(v -> finish());

        adapter = new AuditLogAdapter();
        binding.rvAuditLogs.setLayoutManager(new LinearLayoutManager(this));
        binding.rvAuditLogs.setAdapter(adapter);

        binding.etSearchAudit.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                filter(s.toString());
            }
            @Override public void afterTextChanged(Editable s) {}
        });

        loadAuditLogs();
    }

    private void loadAuditLogs() {
        binding.pbAuditLoading.setVisibility(View.VISIBLE);
        ApiClient.getService().getAdminAuditLogs().enqueue(new Callback<ApiResponse<JsonArray>>() {
            @Override
            public void onResponse(@NonNull Call<ApiResponse<JsonArray>> call, @NonNull Response<ApiResponse<JsonArray>> response) {
                binding.pbAuditLoading.setVisibility(View.GONE);
                if (response.isSuccessful() && response.body() != null && response.body().isSuccess()) {
                    JsonArray arr = response.body().getData();
                    fullList.clear();
                    if (arr != null) {
                        for (JsonElement el : arr) {
                            if (el.isJsonObject()) fullList.add(el.getAsJsonObject());
                        }
                    }
                    filter(binding.etSearchAudit.getText().toString());
                } else {
                    Toast.makeText(AdminAuditLogsActivity.this, "Failed to load audit logs", Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(@NonNull Call<ApiResponse<JsonArray>> call, @NonNull Throwable t) {
                binding.pbAuditLoading.setVisibility(View.GONE);
                Toast.makeText(AdminAuditLogsActivity.this, "Network error: " + t.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void filter(String query) {
        filteredList.clear();
        String q = query.toLowerCase().trim();
        if (q.isEmpty()) {
            filteredList.addAll(fullList);
        } else {
            for (JsonObject obj : fullList) {
                String ev = obj.has("event") ? obj.get("event").getAsString().toLowerCase() : "";
                String user = obj.has("acting_user") ? obj.get("acting_user").getAsString().toLowerCase() : "";
                String det = obj.has("details") ? obj.get("details").getAsString().toLowerCase() : "";
                String ip = obj.has("ip_address") ? obj.get("ip_address").getAsString().toLowerCase() : "";
                if (ev.contains(q) || user.contains(q) || det.contains(q) || ip.contains(q)) {
                    filteredList.add(obj);
                }
            }
        }
        adapter.notifyDataSetChanged();
        binding.tvEmptyAudit.setVisibility(filteredList.isEmpty() ? View.VISIBLE : View.GONE);
    }

    class AuditLogAdapter extends RecyclerView.Adapter<AuditLogAdapter.AuditViewHolder> {

        @NonNull
        @Override
        public AuditViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            ItemAuditLogBinding itemBinding = ItemAuditLogBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false);
            return new AuditViewHolder(itemBinding);
        }

        @Override
        public void onBindViewHolder(@NonNull AuditViewHolder holder, int position) {
            JsonObject obj = filteredList.get(position);
            holder.binding.tvAuditEvent.setText(obj.has("event") ? obj.get("event").getAsString() : "EVENT");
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
            return filteredList.size();
        }

        class AuditViewHolder extends RecyclerView.ViewHolder {
            final ItemAuditLogBinding binding;
            public AuditViewHolder(ItemAuditLogBinding binding) {
                super(binding.getRoot());
                this.binding = binding;
            }
        }
    }
}
