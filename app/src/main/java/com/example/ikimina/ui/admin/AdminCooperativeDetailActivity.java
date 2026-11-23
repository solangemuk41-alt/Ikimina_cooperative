package com.example.ikimina.ui.admin;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import android.widget.EditText;
import android.widget.LinearLayout;
import java.util.Map;
import java.util.HashMap;

import com.example.ikimina.R;
import com.example.ikimina.data.repository.IkiminaRepository;
import com.example.ikimina.databinding.ActivityCooperativeDetailBinding;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

public class AdminCooperativeDetailActivity extends com.example.ikimina.ui.common.BaseActivity {

    private ActivityCooperativeDetailBinding binding;
    private IkiminaRepository repository;

    private long coopId;
    private String coopName = "";
    private String coopCode = "";
    private String district = "";
    private String province = "";
    private String sector = "";
    private String phone = "";
    private String currentStatus = "ACTIVE";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityCooperativeDetailBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        repository = IkiminaRepository.getInstance(this);

        binding.btnBack.setOnClickListener(v -> finish());

        coopId = getIntent().getLongExtra("coop_id", 1L);
        String name = getIntent().getStringExtra("name");
        String code = getIntent().getStringExtra("code");
        String dist = getIntent().getStringExtra("district");
        String prov = getIntent().getStringExtra("province");
        String sec = getIntent().getStringExtra("sector");
        String ph = getIntent().getStringExtra("phone");
        String status = getIntent().getStringExtra("status");

        if (name != null) coopName = name;
        if (code != null) coopCode = code;
        if (dist != null) district = dist;
        if (prov != null) province = prov;
        if (sec != null) sector = sec;
        if (ph != null) phone = ph;
        if (status != null) currentStatus = status;

        binding.tvDetailCoopName.setText(coopName);
        binding.tvDetailCoopCode.setText("CODE: " + coopCode);
        binding.tvDetailCoopLocation.setText((province.isEmpty() ? "" : province + " • ") + district + (sector.isEmpty() ? "" : " / " + sector));
        binding.tvDetailCoopPhone.setText(phone.isEmpty() ? "N/A" : phone);

        updateStatusUi();

        binding.btnToggleCoopStatus.setOnClickListener(v -> toggleStatus());
        binding.btnManageCoopPresident.setOnClickListener(v -> {
            Intent intent = new Intent(this, AdminAssignPresidentActivity.class);
            intent.putExtra("cooperative_id", coopId);
            intent.putExtra("cooperative_name", coopName);
            startActivity(intent);
        });

        binding.btnEditCooperativeDetails.setOnClickListener(v -> showEditCooperativeDialog());
        binding.btnTrashCooperative.setOnClickListener(v -> showTrashConfirmationDialog());

        loadCoopPresident();
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadCoopPresident();
    }

    private void loadCoopPresident() {
        repository.fetchPresidentHistory(coopId, new IkiminaRepository.RepositoryCallback<JsonArray>() {
            @Override
            public void onSuccess(JsonArray data) {
                runOnUiThread(() -> {
                    String activePresident = null;
                    String activePhone = null;

                    if (data != null && data.size() > 0) {
                        for (JsonElement el : data) {
                            if (!el.isJsonObject()) continue;
                            JsonObject h = el.getAsJsonObject();
                            String assignmentStatus = h.has("status") ? h.get("status").getAsString() : "";
                            if ("ACTIVE".equalsIgnoreCase(assignmentStatus)) {
                                activePresident = h.has("president_name") && !h.get("president_name").isJsonNull()
                                        ? h.get("president_name").getAsString() : null;
                                activePhone = h.has("president_phone") && !h.get("president_phone").isJsonNull()
                                        ? h.get("president_phone").getAsString()
                                        : (h.has("phone") && !h.get("phone").isJsonNull() ? h.get("phone").getAsString() : null);
                                break;
                            }
                        }
                    }

                    if (activePresident != null) {
                        binding.tvDetailCoopPresidentName.setText(activePresident);
                        binding.tvDetailCoopPresidentName.setTextColor(ContextCompat.getColor(AdminCooperativeDetailActivity.this, R.color.main_text_charcoal));
                        binding.tvDetailCoopPresidentPhone.setText(activePhone != null ? getString(R.string.lbl_phone_prefix, activePhone) : getString(R.string.lbl_active_leadership));
                        binding.btnManageCoopPresident.setText(R.string.btn_replace_president);
                    } else {
                        binding.tvDetailCoopPresidentName.setText(R.string.lbl_no_president_assigned_warning);
                        binding.tvDetailCoopPresidentName.setTextColor(ContextCompat.getColor(AdminCooperativeDetailActivity.this, R.color.status_rejected));
                        binding.tvDetailCoopPresidentPhone.setText(R.string.lbl_no_president_desc);
                        binding.btnManageCoopPresident.setText(R.string.btn_assign_coop);
                    }
                });
            }

            @Override
            public void onError(String error) {
                runOnUiThread(() -> {
                    binding.tvDetailCoopPresidentName.setText(R.string.lbl_leadership_unavailable);
                });
            }
        });
    }

    private void updateStatusUi() {
        binding.tvDetailCoopStatus.setText(currentStatus.toUpperCase());
        if ("ACTIVE".equalsIgnoreCase(currentStatus)) {
            binding.tvDetailCoopStatus.setBackgroundResource(R.drawable.bg_badge_success);
            binding.tvDetailCoopStatus.setTextColor(ContextCompat.getColor(this, R.color.status_success));
            binding.btnToggleCoopStatus.setText("Suspend Cooperative");
            binding.btnToggleCoopStatus.setTextColor(ContextCompat.getColor(this, R.color.status_rejected));
            binding.btnToggleCoopStatus.setStrokeColor(ContextCompat.getColorStateList(this, R.color.status_rejected));
        } else {
            binding.tvDetailCoopStatus.setBackgroundResource(R.drawable.bg_badge_rejected);
            binding.tvDetailCoopStatus.setTextColor(ContextCompat.getColor(this, R.color.status_rejected));
            binding.btnToggleCoopStatus.setText("Re-Activate Cooperative");
            binding.btnToggleCoopStatus.setTextColor(ContextCompat.getColor(this, R.color.status_success));
            binding.btnToggleCoopStatus.setStrokeColor(ContextCompat.getColorStateList(this, R.color.status_success));
        }
    }

    private void toggleStatus() {
        String newStatus = "ACTIVE".equalsIgnoreCase(currentStatus) ? "SUSPENDED" : "ACTIVE";
        binding.btnToggleCoopStatus.setEnabled(false);
        binding.pbStatusToggleLoading.setVisibility(View.VISIBLE);

        repository.updateCooperativeStatus(coopId, newStatus, new IkiminaRepository.RepositoryCallback<String>() {
            @Override
            public void onSuccess(String message) {
                runOnUiThread(() -> {
                    binding.btnToggleCoopStatus.setEnabled(true);
                    binding.pbStatusToggleLoading.setVisibility(View.GONE);
                    currentStatus = newStatus;
                    updateStatusUi();
                    Toast.makeText(AdminCooperativeDetailActivity.this, "Cooperative status updated to " + newStatus + " in MySQL!", Toast.LENGTH_LONG).show();
                    setResult(RESULT_OK);
                });
            }

            @Override
            public void onError(String error) {
                runOnUiThread(() -> {
                    binding.btnToggleCoopStatus.setEnabled(true);
                    binding.pbStatusToggleLoading.setVisibility(View.GONE);
                    Toast.makeText(AdminCooperativeDetailActivity.this, "Error: " + error, Toast.LENGTH_LONG).show();
                });
            }
        });
    }

    private void showEditCooperativeDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle(R.string.dialog_edit_coop_title);

        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(48, 24, 48, 16);

        final EditText etName = new EditText(this);
        etName.setHint("Cooperative Name");
        etName.setText(coopName);
        layout.addView(etName);

        final EditText etPhone = new EditText(this);
        etPhone.setHint("Official Phone Number");
        etPhone.setText(phone);
        layout.addView(etPhone);

        final EditText etDistrict = new EditText(this);
        etDistrict.setHint("District");
        etDistrict.setText(district);
        layout.addView(etDistrict);

        final EditText etSector = new EditText(this);
        etSector.setHint("Sector");
        etSector.setText(sector);
        layout.addView(etSector);

        builder.setView(layout);

        builder.setPositiveButton("Save Changes", (dialog, which) -> {
            String updatedName = etName.getText().toString().trim();
            String updatedPhone = etPhone.getText().toString().trim();
            String updatedDistrict = etDistrict.getText().toString().trim();
            String updatedSector = etSector.getText().toString().trim();

            if (updatedName.isEmpty() || updatedPhone.isEmpty()) {
                Toast.makeText(this, "Name and Phone cannot be empty", Toast.LENGTH_SHORT).show();
                return;
            }

            Map<String, Object> body = new HashMap<>();
            body.put("name", updatedName);
            body.put("phone", updatedPhone);
            body.put("district", updatedDistrict);
            body.put("sector", updatedSector);
            body.put("province", province);
            body.put("registration_number", coopCode);

            binding.pbStatusToggleLoading.setVisibility(View.VISIBLE);
            repository.updateCooperative(coopId, body, new IkiminaRepository.RepositoryCallback<String>() {
                @Override
                public void onSuccess(String message) {
                    runOnUiThread(() -> {
                        binding.pbStatusToggleLoading.setVisibility(View.GONE);
                        coopName = updatedName;
                        phone = updatedPhone;
                        district = updatedDistrict;
                        sector = updatedSector;

                        binding.tvDetailCoopName.setText(coopName);
                        binding.tvDetailCoopPhone.setText(phone);
                        binding.tvDetailCoopLocation.setText((province.isEmpty() ? "" : province + " • ") + district + (sector.isEmpty() ? "" : " / " + sector));

                        Toast.makeText(AdminCooperativeDetailActivity.this, "Cooperative updated in MySQL!", Toast.LENGTH_SHORT).show();
                        setResult(RESULT_OK);
                    });
                }

                @Override
                public void onError(String error) {
                    runOnUiThread(() -> {
                        binding.pbStatusToggleLoading.setVisibility(View.GONE);
                        Toast.makeText(AdminCooperativeDetailActivity.this, "Error: " + error, Toast.LENGTH_LONG).show();
                    });
                }
            });
        });

        builder.setNegativeButton("Cancel", null);
        builder.show();
    }

    private void showTrashConfirmationDialog() {
        new AlertDialog.Builder(this)
                .setTitle("Move Cooperative to Recycle Bin?")
                .setMessage("Are you sure you want to move " + coopName + " to the Recycle Bin?\n\nStrict Financial Policy: Only cooperatives with zero financial ledger transactions and loans can be moved. Active cooperatives with recorded contributions, shares, or loans will be protected.")
                .setPositiveButton("Yes, Move to Trash", (dialog, which) -> {
                    binding.pbStatusToggleLoading.setVisibility(View.VISIBLE);
                    repository.trashCooperative(coopId, new IkiminaRepository.RepositoryCallback<String>() {
                        @Override
                        public void onSuccess(String message) {
                            runOnUiThread(() -> {
                                binding.pbStatusToggleLoading.setVisibility(View.GONE);
                                Toast.makeText(AdminCooperativeDetailActivity.this, "Cooperative moved to Recycle Bin safely.", Toast.LENGTH_LONG).show();
                                setResult(RESULT_OK);
                                finish();
                            });
                        }

                        @Override
                        public void onError(String error) {
                            runOnUiThread(() -> {
                                binding.pbStatusToggleLoading.setVisibility(View.GONE);
                                new AlertDialog.Builder(AdminCooperativeDetailActivity.this)
                                        .setTitle("Deletion Blocked by Financial Policy")
                                        .setMessage(error)
                                        .setIcon(android.R.drawable.ic_dialog_alert)
                                        .setPositiveButton("OK", null)
                                        .show();
                            });
                        }
                    });
                })
                .setNegativeButton("Cancel", null)
                .show();
    }
}
