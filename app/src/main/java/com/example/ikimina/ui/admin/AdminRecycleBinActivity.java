package com.example.ikimina.ui.admin;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;

import com.example.ikimina.R;
import com.example.ikimina.data.repository.IkiminaRepository;
import com.example.ikimina.databinding.ActivityRecycleBinBinding;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

public class AdminRecycleBinActivity extends com.example.ikimina.ui.common.BaseActivity {

    private ActivityRecycleBinBinding binding;
    private IkiminaRepository repository;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityRecycleBinBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        repository = IkiminaRepository.getInstance(this);

        binding.btnBack.setOnClickListener(v -> finish());

        loadTrashData();
    }

    private void loadTrashData() {
        binding.pbLoading.setVisibility(View.VISIBLE);
        binding.tvEmptyState.setVisibility(View.GONE);
        binding.containerTrashedCooperatives.removeAllViews();
        binding.containerTrashedUsers.removeAllViews();

        repository.loadTrash(new IkiminaRepository.RepositoryCallback<JsonObject>() {
            @Override
            public void onSuccess(JsonObject data) {
                runOnUiThread(() -> {
                    binding.pbLoading.setVisibility(View.GONE);
                    if (data == null) {
                        binding.tvEmptyState.setVisibility(View.VISIBLE);
                        return;
                    }

                    JsonArray coops = data.has("cooperatives") && data.get("cooperatives").isJsonArray()
                            ? data.getAsJsonArray("cooperatives") : new JsonArray();
                    JsonArray users = data.has("users") && data.get("users").isJsonArray()
                            ? data.getAsJsonArray("users") : new JsonArray();

                    if (coops.size() == 0 && users.size() == 0) {
                        binding.tvEmptyState.setVisibility(View.VISIBLE);
                        binding.lblTrashedCoops.setVisibility(View.GONE);
                        binding.lblTrashedUsers.setVisibility(View.GONE);
                        return;
                    }

                    binding.tvEmptyState.setVisibility(View.GONE);

                    // Render Cooperatives
                    if (coops.size() > 0) {
                        binding.lblTrashedCoops.setVisibility(View.VISIBLE);
                        for (JsonElement el : coops) {
                            if (!el.isJsonObject()) continue;
                            JsonObject coop = el.getAsJsonObject();
                            long id = coop.get("id").getAsLong();
                            String name = coop.get("name").getAsString();
                            String district = coop.has("district") && !coop.get("district").isJsonNull() ? coop.get("district").getAsString() : "Rwanda";
                            String code = coop.has("code") && !coop.get("code").isJsonNull() ? coop.get("code").getAsString() : "CODE";

                            View card = createTrashRow(name, "Cooperative • " + code + " • " + district, v -> {
                                confirmRestoreCooperative(id, name);
                            });
                            binding.containerTrashedCooperatives.addView(card);
                        }
                    } else {
                        binding.lblTrashedCoops.setVisibility(View.GONE);
                    }

                    // Render Users
                    if (users.size() > 0) {
                        binding.lblTrashedUsers.setVisibility(View.VISIBLE);
                        for (JsonElement el : users) {
                            if (!el.isJsonObject()) continue;
                            JsonObject u = el.getAsJsonObject();
                            long id = u.get("id").getAsLong();
                            String name = u.get("full_name").getAsString();
                            String role = u.has("role_name") && !u.get("role_name").isJsonNull() ? u.get("role_name").getAsString() : "MEMBER";
                            String coopName = u.has("cooperative_name") && !u.get("cooperative_name").isJsonNull() ? u.get("cooperative_name").getAsString() : "No Coop";

                            View card = createTrashRow(name, role + " • " + coopName, v -> {
                                confirmRestoreUser(id, name);
                            });
                            binding.containerTrashedUsers.addView(card);
                        }
                    } else {
                        binding.lblTrashedUsers.setVisibility(View.GONE);
                    }
                });
            }

            @Override
            public void onError(String error) {
                runOnUiThread(() -> {
                    binding.pbLoading.setVisibility(View.GONE);
                    Toast.makeText(AdminRecycleBinActivity.this, "Error loading trash: " + error, Toast.LENGTH_SHORT).show();
                    binding.tvEmptyState.setVisibility(View.VISIBLE);
                });
            }
        });
    }

    private View createTrashRow(String title, String subtitle, View.OnClickListener onRestore) {
        MaterialCardView card = new MaterialCardView(this);
        card.setCardElevation(2f);
        card.setRadius(12f);
        card.setCardBackgroundColor(ContextCompat.getColor(this, R.color.white));
        card.setStrokeWidth(1);
        card.setStrokeColor(ContextCompat.getColor(this, R.color.divider_soft_gray));

        android.widget.LinearLayout.LayoutParams params = new android.widget.LinearLayout.LayoutParams(
                android.widget.LinearLayout.LayoutParams.MATCH_PARENT,
                android.widget.LinearLayout.LayoutParams.WRAP_CONTENT
        );
        params.setMargins(0, 0, 0, 16);
        card.setLayoutParams(params);

        android.widget.LinearLayout content = new android.widget.LinearLayout(this);
        content.setOrientation(android.widget.LinearLayout.HORIZONTAL);
        content.setGravity(android.view.Gravity.CENTER_VERTICAL);
        content.setPadding(24, 20, 24, 20);

        android.widget.LinearLayout info = new android.widget.LinearLayout(this);
        info.setOrientation(android.widget.LinearLayout.VERTICAL);
        android.widget.LinearLayout.LayoutParams infoParams = new android.widget.LinearLayout.LayoutParams(
                0, android.widget.LinearLayout.LayoutParams.WRAP_CONTENT, 1.0f
        );
        info.setLayoutParams(infoParams);

        TextView tvTitle = new TextView(this);
        tvTitle.setText(title);
        tvTitle.setTextSize(14f);
        tvTitle.setTextColor(ContextCompat.getColor(this, R.color.main_text_charcoal));
        tvTitle.setTypeface(null, android.graphics.Typeface.BOLD);
        info.addView(tvTitle);

        TextView tvSub = new TextView(this);
        tvSub.setText(subtitle);
        tvSub.setTextSize(12f);
        tvSub.setTextColor(ContextCompat.getColor(this, R.color.secondary_text_gray));
        tvSub.setPadding(0, 4, 0, 0);
        info.addView(tvSub);

        content.addView(info);

        MaterialButton btnRestore = new MaterialButton(this);
        btnRestore.setText(R.string.btn_restore);
        btnRestore.setTextSize(12f);
        btnRestore.setTextColor(ContextCompat.getColor(this, R.color.primary_dark_green));
        btnRestore.setBackgroundColor(ContextCompat.getColor(this, R.color.primary_gold));
        btnRestore.setCornerRadius(8);
        btnRestore.setOnClickListener(onRestore);

        content.addView(btnRestore);
        card.addView(content);

        return card;
    }

    private void confirmRestoreCooperative(long id, String name) {
        new AlertDialog.Builder(this)
                .setTitle(R.string.title_restore_cooperative)
                .setMessage(getString(R.string.prompt_restore_cooperative, name))
                .setPositiveButton(R.string.btn_restore, (d, w) -> {
                    binding.pbLoading.setVisibility(View.VISIBLE);
                    repository.restoreCooperative(id, new IkiminaRepository.RepositoryCallback<String>() {
                        @Override
                        public void onSuccess(String message) {
                            runOnUiThread(() -> {
                                Toast.makeText(AdminRecycleBinActivity.this, R.string.msg_coop_restored_success, Toast.LENGTH_SHORT).show();
                                loadTrashData();
                            });
                        }

                        @Override
                        public void onError(String error) {
                            runOnUiThread(() -> {
                                binding.pbLoading.setVisibility(View.GONE);
                                Toast.makeText(AdminRecycleBinActivity.this, getString(R.string.err_generic) + ": " + error, Toast.LENGTH_LONG).show();
                            });
                        }
                    });
                })
                .setNegativeButton(R.string.action_cancel, null)
                .show();
    }

    private void confirmRestoreUser(long id, String name) {
        new AlertDialog.Builder(this)
                .setTitle(R.string.title_restore_user)
                .setMessage(getString(R.string.prompt_restore_user, name))
                .setPositiveButton(R.string.btn_restore, (d, w) -> {
                    binding.pbLoading.setVisibility(View.VISIBLE);
                    repository.restoreUser(id, new IkiminaRepository.RepositoryCallback<String>() {
                        @Override
                        public void onSuccess(String message) {
                            runOnUiThread(() -> {
                                Toast.makeText(AdminRecycleBinActivity.this, R.string.msg_user_restored_success, Toast.LENGTH_SHORT).show();
                                loadTrashData();
                            });
                        }

                        @Override
                        public void onError(String error) {
                            runOnUiThread(() -> {
                                binding.pbLoading.setVisibility(View.GONE);
                                Toast.makeText(AdminRecycleBinActivity.this, "Restore failed: " + error, Toast.LENGTH_LONG).show();
                            });
                        }
                    });
                })
                .setNegativeButton("Cancel", null)
                .show();
    }
}
