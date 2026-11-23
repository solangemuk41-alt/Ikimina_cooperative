package com.example.ikimina.ui.admin;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.ikimina.R;
import com.example.ikimina.data.repository.IkiminaRepository;
import com.example.ikimina.databinding.ActivityPresidentManagementBinding;
import com.example.ikimina.ui.adapter.PresidentAdapter;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.util.ArrayList;
import java.util.List;

public class AdminPresidentManagementActivity extends com.example.ikimina.ui.common.BaseActivity {

    private ActivityPresidentManagementBinding binding;
    private IkiminaRepository repository;
    private PresidentAdapter adapter;
    private final List<JsonObject> allPresidents = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityPresidentManagementBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        repository = IkiminaRepository.getInstance(this);

        binding.btnBack.setOnClickListener(v -> finish());
        binding.btnAddPresident.setOnClickListener(v -> {
            Intent intent = new Intent(this, AdminAddPresidentActivity.class);
            startActivity(intent);
        });
        binding.btnAssignPresidentAction.setOnClickListener(v -> {
            Intent intent = new Intent(this, AdminAssignPresidentActivity.class);
            startActivity(intent);
        });

        setupRecyclerView();
        setupSearchAndFilters();
        loadPresidents();
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadPresidents();
    }

    private void setupRecyclerView() {
        adapter = new PresidentAdapter(this, new PresidentAdapter.OnPresidentActionListener() {
            @Override
            public void onPresidentClick(JsonObject president) {
                long userId = president.has("id") ? president.get("id").getAsLong() : 0L;
                Intent intent = new Intent(AdminPresidentManagementActivity.this, AdminUserDetailActivity.class);
                intent.putExtra("user_id", userId);
                intent.putExtra("full_name", president.has("full_name") ? president.get("full_name").getAsString() : "President");
                intent.putExtra("email", president.has("email") ? president.get("email").getAsString() : "");
                intent.putExtra("phone", president.has("phone") ? president.get("phone").getAsString() : "");
                intent.putExtra("national_id", president.has("national_id") && !president.get("national_id").isJsonNull() ? president.get("national_id").getAsString() : "");
                intent.putExtra("role", "PRESIDENT");
                intent.putExtra("status", president.has("status") ? president.get("status").getAsString() : "ACTIVE");
                intent.putExtra("cooperative_name", president.has("cooperative_name") && !president.get("cooperative_name").isJsonNull()
                        ? president.get("cooperative_name").getAsString() : "Unassigned");
                startActivity(intent);
            }

            @Override
            public void onAssignReplaceClick(JsonObject president) {
                long presidentId = president.has("id") ? president.get("id").getAsLong() : 0L;
                long coopId = president.has("cooperative_id") && !president.get("cooperative_id").isJsonNull()
                        ? president.get("cooperative_id").getAsLong() : -1L;
                String presidentName = president.has("full_name") ? president.get("full_name").getAsString() : "President";

                Intent intent = new Intent(AdminPresidentManagementActivity.this, AdminAssignPresidentActivity.class);
                intent.putExtra("president_id", presidentId);
                intent.putExtra("president_name", presidentName);
                intent.putExtra("cooperative_id", coopId);
                startActivity(intent);
            }

            @Override
            public void onResetPasswordClick(JsonObject president) {
                confirmPasswordReset(president);
            }
        });

        binding.rvPresidentsList.setLayoutManager(new LinearLayoutManager(this));
        binding.rvPresidentsList.setAdapter(adapter);
    }

    private void confirmPasswordReset(JsonObject president) {
        String name = president.has("full_name") ? president.get("full_name").getAsString() : "this president";
        long presidentId = president.has("id") ? president.get("id").getAsLong() : 0L;

        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.title_reset_president_password)
                .setMessage(getString(R.string.prompt_reset_president_password, name))
                .setPositiveButton(R.string.btn_reset_password, (dialog, which) -> {
                    performPasswordReset(presidentId);
                })
                .setNegativeButton(R.string.action_cancel, null)
                .show();
    }

    private void performPasswordReset(long presidentId) {
        binding.pbPresidentsLoading.setVisibility(View.VISIBLE);
        repository.resetPresidentPassword(presidentId, new IkiminaRepository.RepositoryCallback<String>() {
            @Override
            public void onSuccess(String message) {
                runOnUiThread(() -> {
                    binding.pbPresidentsLoading.setVisibility(View.GONE);
                    Toast.makeText(AdminPresidentManagementActivity.this, R.string.msg_password_reset_success, Toast.LENGTH_LONG).show();
                    loadPresidents();
                });
            }

            @Override
            public void onError(String error) {
                runOnUiThread(() -> {
                    binding.pbPresidentsLoading.setVisibility(View.GONE);
                    Toast.makeText(AdminPresidentManagementActivity.this, "Error: " + error, Toast.LENGTH_LONG).show();
                });
            }
        });
    }

    private void setupSearchAndFilters() {
        binding.etSearchPresident.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                filterPresidents(s.toString());
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });

        binding.chipGroupPresidentFilter.setOnCheckedChangeListener((group, checkedId) -> {
            if (checkedId == R.id.chipFilterAssigned) {
                filterByAssignment(true);
            } else if (checkedId == R.id.chipFilterUnassigned) {
                filterByAssignment(false);
            } else {
                adapter.setItems(allPresidents);
                binding.layoutEmptyPresidents.setVisibility(allPresidents.isEmpty() ? View.VISIBLE : View.GONE);
            }
        });
    }

    private void loadPresidents() {
        binding.pbPresidentsLoading.setVisibility(View.VISIBLE);
        repository.fetchAdminPresidents(new IkiminaRepository.RepositoryCallback<JsonObject>() {
            @Override
            public void onSuccess(JsonObject data) {
                runOnUiThread(() -> {
                    binding.pbPresidentsLoading.setVisibility(View.GONE);
                    if (data == null) return;

                    // Summary counts
                    JsonObject sum = data.has("summary") && data.get("summary").isJsonObject()
                            ? data.getAsJsonObject("summary") : data;
                    if (sum.has("total_presidents")) {
                        binding.tvTotalPresidents.setText(String.valueOf(sum.get("total_presidents").getAsInt()));
                    }
                    if (sum.has("active_presidents")) {
                        binding.tvActivePresidents.setText(String.valueOf(sum.get("active_presidents").getAsInt()));
                    }
                    if (sum.has("inactive_presidents")) {
                        binding.tvInactivePresidents.setText(String.valueOf(sum.get("inactive_presidents").getAsInt()));
                    }
                    if (sum.has("unassigned_presidents")) {
                        binding.tvUnassignedPresidents.setText(String.valueOf(sum.get("unassigned_presidents").getAsInt()));
                    } else if (sum.has("unassigned")) {
                        binding.tvUnassignedPresidents.setText(String.valueOf(sum.get("unassigned").getAsInt()));
                    }

                    allPresidents.clear();
                    if (data.has("presidents") && data.get("presidents").isJsonArray()) {
                        JsonArray arr = data.getAsJsonArray("presidents");
                        for (JsonElement el : arr) {
                            if (el.isJsonObject()) {
                                allPresidents.add(el.getAsJsonObject());
                            }
                        }
                    }

                    adapter.setItems(allPresidents);
                    binding.layoutEmptyPresidents.setVisibility(allPresidents.isEmpty() ? View.VISIBLE : View.GONE);
                });
            }

            @Override
            public void onError(String error) {
                runOnUiThread(() -> {
                    binding.pbPresidentsLoading.setVisibility(View.GONE);
                    Toast.makeText(AdminPresidentManagementActivity.this, "Error: " + error, Toast.LENGTH_SHORT).show();
                });
            }
        });
    }

    private void filterPresidents(String query) {
        if (query == null || query.trim().isEmpty()) {
            adapter.setItems(allPresidents);
            binding.layoutEmptyPresidents.setVisibility(allPresidents.isEmpty() ? View.VISIBLE : View.GONE);
            return;
        }

        String q = query.toLowerCase().trim();
        List<JsonObject> filtered = new ArrayList<>();
        for (JsonObject p : allPresidents) {
            String name = p.has("full_name") ? p.get("full_name").getAsString().toLowerCase() : "";
            String email = p.has("email") ? p.get("email").getAsString().toLowerCase() : "";
            String phone = p.has("phone") ? p.get("phone").getAsString().toLowerCase() : "";
            String coop = p.has("cooperative_name") && !p.get("cooperative_name").isJsonNull()
                    ? p.get("cooperative_name").getAsString().toLowerCase() : "";

            if (name.contains(q) || email.contains(q) || phone.contains(q) || coop.contains(q)) {
                filtered.add(p);
            }
        }
        adapter.setItems(filtered);
        binding.layoutEmptyPresidents.setVisibility(filtered.isEmpty() ? View.VISIBLE : View.GONE);
    }

    private void filterByAssignment(boolean assigned) {
        List<JsonObject> filtered = new ArrayList<>();
        for (JsonObject p : allPresidents) {
            boolean hasCoop = p.has("cooperative_id") && !p.get("cooperative_id").isJsonNull();
            if (assigned && hasCoop) {
                filtered.add(p);
            } else if (!assigned && !hasCoop) {
                filtered.add(p);
            }
        }
        adapter.setItems(filtered);
        binding.layoutEmptyPresidents.setVisibility(filtered.isEmpty() ? View.VISIBLE : View.GONE);
    }

}