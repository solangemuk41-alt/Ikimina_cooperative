package com.example.ikimina.ui.admin;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.ikimina.R;
import com.example.ikimina.data.repository.IkiminaRepository;
import com.example.ikimina.databinding.ActivityAssignPresidentBinding;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class AdminAssignPresidentActivity extends com.example.ikimina.ui.common.BaseActivity {

    private ActivityAssignPresidentBinding binding;
    private IkiminaRepository repository;

    private final List<Long> coopIds = new ArrayList<>();
    private final List<String> coopNames = new ArrayList<>();
    private final Map<Long, String> coopCurrentPresidents = new HashMap<>();

    private final List<Long> presidentIds = new ArrayList<>();
    private final List<String> presidentNames = new ArrayList<>();

    private Long selectedCoopId = null;
    private Long selectedPresidentId = null;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityAssignPresidentBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        repository = IkiminaRepository.getInstance(this);

        binding.btnBack.setOnClickListener(v -> finish());

        long extraCoopId = getIntent().getLongExtra("cooperative_id", -1L);
        if (extraCoopId <= 0) {
            extraCoopId = getIntent().getLongExtra("coop_id", -1L);
        }
        long extraPresidentId = getIntent().getLongExtra("president_id", -1L);
        String extraPresidentName = getIntent().getStringExtra("president_name");
        String extraCoopName = getIntent().getStringExtra("cooperative_name");
        if (extraCoopName == null) {
            extraCoopName = getIntent().getStringExtra("coop_name");
        }

        if (extraCoopId > 0) {
            selectedCoopId = extraCoopId;
            if (extraCoopName != null) {
                binding.tvTargetName.setText(extraCoopName);
            }
        }
        if (extraPresidentId > 0) {
            selectedPresidentId = extraPresidentId;
        }

        if (extraPresidentName != null) {
            binding.tvTargetName.setText(extraPresidentName);
            binding.tvCurrentStatusDesc.setText("Select cooperative to assign leadership");
        }

        binding.btnConfirmAssignment.setOnClickListener(v -> attemptAssignment());
        binding.actvSelectCoop.setOnClickListener(v -> binding.actvSelectCoop.showDropDown());
        binding.actvSelectPresident.setOnClickListener(v -> binding.actvSelectPresident.showDropDown());
        binding.btnCreateNewPresidentShortcut.setOnClickListener(v -> {
            Intent intent = new Intent(this, AdminAddPresidentActivity.class);
            startActivity(intent);
        });

        loadCooperatives();
        loadPresidents();

        if (selectedCoopId != null && selectedCoopId > 0) {
            loadHistory(selectedCoopId);
        }
    }

    private void loadCooperatives() {
        repository.fetchAdminCooperatives(new IkiminaRepository.RepositoryCallback<JsonObject>() {
            @Override
            public void onSuccess(JsonObject data) {
                runOnUiThread(() -> {
                    if (data == null || !data.has("cooperatives")) return;

                    coopIds.clear();
                    coopNames.clear();
                    coopCurrentPresidents.clear();

                    int preselectIndex = -1;
                    JsonArray arr = data.getAsJsonArray("cooperatives");
                    for (int i = 0; i < arr.size(); i++) {
                        JsonElement el = arr.get(i);
                        if (!el.isJsonObject()) continue;
                        JsonObject coop = el.getAsJsonObject();
                        long id = coop.get("id").getAsLong();
                        String name = coop.get("name").getAsString();
                        String currentPresident = coop.has("president_name") && !coop.get("president_name").isJsonNull()
                                ? coop.get("president_name").getAsString() : null;

                        coopIds.add(id);
                        coopNames.add(name);
                        if (currentPresident != null) {
                            coopCurrentPresidents.put(id, currentPresident);
                        }

                        if (selectedCoopId != null && selectedCoopId == id) {
                            preselectIndex = coopNames.size() - 1;
                        }
                    }

                    ArrayAdapter<String> adapter = new ArrayAdapter<>(AdminAssignPresidentActivity.this,
                            com.example.ikimina.R.layout.item_dropdown_high_contrast, coopNames);
                    binding.actvSelectCoop.setAdapter(adapter);

                    if (preselectIndex >= 0) {
                        binding.actvSelectCoop.setText(coopNames.get(preselectIndex), false);
                        onCoopSelected(selectedCoopId);
                    }

                    binding.actvSelectCoop.setOnItemClickListener((parent, view, position, id) -> {
                        String name = (String) parent.getItemAtPosition(position);
                        int idx = coopNames.indexOf(name);
                        if (idx >= 0 && idx < coopIds.size()) {
                            selectedCoopId = coopIds.get(idx);
                        } else if (position >= 0 && position < coopIds.size()) {
                            selectedCoopId = coopIds.get(position);
                        }
                        if (selectedCoopId != null) {
                            onCoopSelected(selectedCoopId);
                        }
                    });
                });
            }

            @Override
            public void onError(String error) {
                runOnUiThread(() -> Toast.makeText(AdminAssignPresidentActivity.this, "Failed to load cooperatives: " + error, Toast.LENGTH_SHORT).show());
            }
        });
    }

    private void onCoopSelected(long coopId) {
        String currPres = coopCurrentPresidents.get(coopId);
        if (currPres != null && !currPres.isEmpty()) {
            binding.tvCurrentStatusDesc.setText("Current Active President: " + currPres);
        } else {
            binding.tvCurrentStatusDesc.setText("Current Active President: None (Unassigned)");
        }
        loadHistory(coopId);
    }

    private void loadPresidents() {
        repository.fetchAdminPresidents(new IkiminaRepository.RepositoryCallback<JsonObject>() {
            @Override
            public void onSuccess(JsonObject data) {
                runOnUiThread(() -> {
                    if (data == null || !data.has("presidents")) return;

                    presidentIds.clear();
                    presidentNames.clear();

                    int preselectIndex = -1;
                    JsonArray arr = data.getAsJsonArray("presidents");
                    for (JsonElement el : arr) {
                        if (!el.isJsonObject()) continue;
                        JsonObject p = el.getAsJsonObject();
                        long id = p.get("id").getAsLong();
                        String name = p.get("full_name").getAsString();
                        String phone = p.has("phone") && !p.get("phone").isJsonNull() ? p.get("phone").getAsString() : "";

                        presidentIds.add(id);
                        presidentNames.add(name + " (" + phone + ")");

                        if (selectedPresidentId != null && selectedPresidentId == id) {
                            preselectIndex = presidentNames.size() - 1;
                        }
                    }

                    ArrayAdapter<String> adapter = new ArrayAdapter<>(AdminAssignPresidentActivity.this,
                            com.example.ikimina.R.layout.item_dropdown_high_contrast, presidentNames);
                    binding.actvSelectPresident.setAdapter(adapter);

                    if (preselectIndex >= 0) {
                        binding.actvSelectPresident.setText(presidentNames.get(preselectIndex), false);
                    }

                    binding.actvSelectPresident.setOnItemClickListener((parent, view, position, id) -> {
                        String name = (String) parent.getItemAtPosition(position);
                        int idx = presidentNames.indexOf(name);
                        if (idx >= 0 && idx < presidentIds.size()) {
                            selectedPresidentId = presidentIds.get(idx);
                        } else if (position >= 0 && position < presidentIds.size()) {
                            selectedPresidentId = presidentIds.get(position);
                        }
                    });
                });
            }

            @Override
            public void onError(String error) {
                runOnUiThread(() -> Toast.makeText(AdminAssignPresidentActivity.this, "Failed to load presidents: " + error, Toast.LENGTH_SHORT).show());
            }
        });
    }

    private void loadHistory(long coopId) {
        binding.layoutHistoryContainer.removeAllViews();
        binding.tvEmptyHistory.setVisibility(View.VISIBLE);
        binding.tvEmptyHistory.setText("Loading history...");

        repository.fetchPresidentHistory(coopId, new IkiminaRepository.RepositoryCallback<JsonArray>() {
            @Override
            public void onSuccess(JsonArray data) {
                runOnUiThread(() -> {
                    binding.layoutHistoryContainer.removeAllViews();
                    if (data == null || data.size() == 0) {
                        binding.tvEmptyHistory.setText("No previous president assignment history recorded for this cooperative.");
                        binding.tvEmptyHistory.setVisibility(View.VISIBLE);
                        return;
                    }

                    binding.tvEmptyHistory.setVisibility(View.GONE);
                    for (JsonElement el : data) {
                        if (!el.isJsonObject()) continue;
                        JsonObject h = el.getAsJsonObject();

                        String presName = h.has("president_name") && !h.get("president_name").isJsonNull()
                                ? h.get("president_name").getAsString() : "Unknown President";
                        String status = h.has("status") ? h.get("status").getAsString() : "UNKNOWN";
                        String assignedAt = h.has("assigned_at") && !h.get("assigned_at").isJsonNull()
                                ? h.get("assigned_at").getAsString() : "-";
                        String endedAt = h.has("ended_at") && !h.get("ended_at").isJsonNull()
                                ? h.get("ended_at").getAsString() : "Present";
                        String reason = h.has("reason") && !h.get("reason").isJsonNull()
                                ? h.get("reason").getAsString() : "Standard Assignment";

                        View row = LayoutInflater.from(AdminAssignPresidentActivity.this)
                                .inflate(android.R.layout.simple_list_item_2, binding.layoutHistoryContainer, false);
                        TextView text1 = row.findViewById(android.R.id.text1);
                        TextView text2 = row.findViewById(android.R.id.text2);

                        text1.setText(presName + " • [" + status + "]");
                        text1.setTextSize(13);
                        text1.setTextColor(getResources().getColor(R.color.main_text_charcoal));

                        text2.setText("Period: " + assignedAt + " -> " + endedAt + "\nReason: " + reason);
                        text2.setTextSize(11);
                        text2.setTextColor(getResources().getColor(R.color.secondary_text_gray));

                        binding.layoutHistoryContainer.addView(row);
                    }
                });
            }

            @Override
            public void onError(String error) {
                runOnUiThread(() -> {
                    binding.tvEmptyHistory.setText("Failed to load leadership history.");
                    binding.tvEmptyHistory.setVisibility(View.VISIBLE);
                });
            }
        });
    }

    private void attemptAssignment() {
        binding.tilSelectCoop.setError(null);
        binding.tilSelectPresident.setError(null);

        if (selectedCoopId == null || selectedCoopId <= 0) {
            binding.tilSelectCoop.setError("Please select target cooperative");
            return;
        }

        if (selectedPresidentId == null || selectedPresidentId <= 0) {
            binding.tilSelectPresident.setError("Please select president to assign");
            return;
        }

        String reason = binding.etReplacementReason.getText() != null
                ? binding.etReplacementReason.getText().toString().trim() : "";
        if (TextUtils.isEmpty(reason)) {
            reason = "Administrative appointment";
        }

        binding.btnConfirmAssignment.setEnabled(false);
        binding.pbAssignLoading.setVisibility(View.VISIBLE);

        repository.assignOrReplacePresident(selectedCoopId, selectedPresidentId, reason, new IkiminaRepository.RepositoryCallback<String>() {
            @Override
            public void onSuccess(String message) {
                runOnUiThread(() -> {
                    binding.btnConfirmAssignment.setEnabled(true);
                    binding.pbAssignLoading.setVisibility(View.GONE);
                    Toast.makeText(AdminAssignPresidentActivity.this, message, Toast.LENGTH_LONG).show();
                    finish();
                });
            }

            @Override
            public void onError(String error) {
                runOnUiThread(() -> {
                    binding.btnConfirmAssignment.setEnabled(true);
                    binding.pbAssignLoading.setVisibility(View.GONE);
                    Toast.makeText(AdminAssignPresidentActivity.this, "Assignment failed: " + error, Toast.LENGTH_LONG).show();
                });
            }
        });
    }
}