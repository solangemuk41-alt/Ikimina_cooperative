package com.example.ikimina.ui.admin;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Patterns;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.ikimina.R;
import com.example.ikimina.data.local.entity.LocalCell;
import com.example.ikimina.data.local.entity.LocalDistrict;
import com.example.ikimina.data.local.entity.LocalProvince;
import com.example.ikimina.data.local.entity.LocalSector;
import com.example.ikimina.data.local.entity.LocalVillage;
import com.example.ikimina.data.repository.IkiminaRepository;
import com.example.ikimina.databinding.ActivityAddPresidentBinding;
import com.example.ikimina.util.ActionFeedbackHelper;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class AdminAddPresidentActivity extends com.example.ikimina.ui.common.BaseActivity {

    private ActivityAddPresidentBinding binding;
    private IkiminaRepository repository;

    // Location data
    private List<LocalProvince> provinces = new ArrayList<>();
    private List<LocalDistrict> districts = new ArrayList<>();
    private List<LocalSector> sectors = new ArrayList<>();
    private List<LocalCell> cells = new ArrayList<>();
    private List<LocalVillage> villages = new ArrayList<>();

    private String selectedProvinceName = "";
    private String selectedDistrictName = "";
    private String selectedSectorName = "";
    private String selectedCellName = "";
    private String selectedVillageName = "";

    // Cooperative data
    private final List<Long> coopIds = new ArrayList<>();
    private final List<String> coopNames = new ArrayList<>();
    private final Map<Long, String> coopCodes = new HashMap<>();
    private final Map<Long, String> coopLocations = new HashMap<>();
    private final Map<Long, String> coopStatuses = new HashMap<>();
    private final Map<Long, String> coopCurrentPresidents = new HashMap<>();
    private Long selectedCoopId = null;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityAddPresidentBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        repository = IkiminaRepository.getInstance(this);

        binding.btnBack.setOnClickListener(v -> finish());
        binding.btnSubmitCreatePresident.setOnClickListener(v -> attemptCreatePresident());

        setupStatusDropdown();
        setupPhotoPicker();
        loadProvinces();
        loadCooperatives();
    }

    private String selectedPhotoBase64 = null;

    private final androidx.activity.result.ActivityResultLauncher<String> galleryLauncher =
            registerForActivityResult(new androidx.activity.result.contract.ActivityResultContracts.GetContent(), uri -> {
                if (uri != null) {
                    try {
                        android.graphics.Bitmap bitmap = android.provider.MediaStore.Images.Media.getBitmap(getContentResolver(), uri);
                        processSelectedPhoto(bitmap);
                    } catch (Exception e) {
                        Toast.makeText(this, "Failed to load image: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                    }
                }
            });

    private final androidx.activity.result.ActivityResultLauncher<Void> cameraLauncher =
            registerForActivityResult(new androidx.activity.result.contract.ActivityResultContracts.TakePicturePreview(), bitmap -> {
                if (bitmap != null) {
                    processSelectedPhoto(bitmap);
                }
            });

    private void setupPhotoPicker() {
        binding.btnPickPresidentGallery.setOnClickListener(v -> galleryLauncher.launch("image/*"));
        binding.btnCapturePresidentCamera.setOnClickListener(v -> cameraLauncher.launch(null));
        binding.btnRemovePresidentPhoto.setOnClickListener(v -> {
            selectedPhotoBase64 = null;
            binding.ivPresidentPhotoPreview.setImageResource(R.drawable.ic_member_avatar);
            binding.btnRemovePresidentPhoto.setVisibility(View.GONE);
        });
    }

    private void processSelectedPhoto(android.graphics.Bitmap bitmap) {
        if (bitmap == null) return;
        int maxDim = 600;
        int w = bitmap.getWidth();
        int h = bitmap.getHeight();
        if (w > maxDim || h > maxDim) {
            float ratio = (float) w / (float) h;
            if (ratio > 1) {
                w = maxDim;
                h = (int) (maxDim / ratio);
            } else {
                h = maxDim;
                w = (int) (maxDim * ratio);
            }
            bitmap = android.graphics.Bitmap.createScaledBitmap(bitmap, w, h, true);
        }

        binding.ivPresidentPhotoPreview.setImageBitmap(bitmap);
        binding.btnRemovePresidentPhoto.setVisibility(View.VISIBLE);

        java.io.ByteArrayOutputStream baos = new java.io.ByteArrayOutputStream();
        bitmap.compress(android.graphics.Bitmap.CompressFormat.JPEG, 85, baos);
        byte[] bytes = baos.toByteArray();
        selectedPhotoBase64 = "data:image/jpeg;base64," + android.util.Base64.encodeToString(bytes, android.util.Base64.NO_WRAP);
    }

    private void setupStatusDropdown() {
        String[] statuses = new String[]{"ACTIVE", "INACTIVE"};
        ArrayAdapter<String> statusAdapter = new ArrayAdapter<>(this,
                R.layout.item_dropdown_high_contrast, statuses);
        binding.actvPresidentStatus.setAdapter(statusAdapter);
        binding.actvPresidentStatus.setText("ACTIVE", false);
        binding.actvPresidentStatus.setOnClickListener(v -> binding.actvPresidentStatus.showDropDown());
    }

    private void loadProvinces() {
        repository.fetchProvinces(new IkiminaRepository.RepositoryCallback<List<LocalProvince>>() {
            @Override
            public void onSuccess(List<LocalProvince> list) {
                runOnUiThread(() -> {
                    provinces = list != null ? list : new ArrayList<>();
                    List<String> names = new ArrayList<>();
                    for (LocalProvince p : provinces) {
                        names.add(p.getName());
                    }

                    ArrayAdapter<String> adapter = new ArrayAdapter<>(AdminAddPresidentActivity.this,
                            R.layout.item_dropdown_high_contrast, names);
                    binding.actvPresidentProvince.setAdapter(adapter);
                    binding.actvPresidentProvince.setOnClickListener(v -> binding.actvPresidentProvince.showDropDown());

                    binding.actvPresidentProvince.setOnItemClickListener((parent, view, position, id) -> {
                        String provName = (String) parent.getItemAtPosition(position);
                        selectedProvinceName = provName;
                        binding.actvPresidentDistrict.setText("", false);
                        binding.actvPresidentSector.setText("", false);
                        selectedDistrictName = null;
                        selectedSectorName = null;

                        for (LocalProvince p : provinces) {
                            if (p.getName().equalsIgnoreCase(provName)) {
                                loadDistricts(p.getId());
                                break;
                            }
                        }
                    });

                    // Pre-select first province if available
                    if (!names.isEmpty() && TextUtils.isEmpty(selectedProvinceName)) {
                        binding.actvPresidentProvince.setText(names.get(0), false);
                        selectedProvinceName = names.get(0);
                        loadDistricts(provinces.get(0).getId());
                    }
                });
            }

            @Override
            public void onError(String error) {
                runOnUiThread(() -> Toast.makeText(AdminAddPresidentActivity.this,
                        "Could not load provinces: " + error, Toast.LENGTH_SHORT).show());
            }
        });
    }

    private void loadDistricts(long provinceId) {
        repository.fetchDistricts((int) provinceId, new IkiminaRepository.RepositoryCallback<List<LocalDistrict>>() {
            @Override
            public void onSuccess(List<LocalDistrict> list) {
                runOnUiThread(() -> {
                    districts = list != null ? list : new ArrayList<>();
                    List<String> names = new ArrayList<>();
                    for (LocalDistrict d : districts) {
                        names.add(d.getName());
                    }

                    ArrayAdapter<String> adapter = new ArrayAdapter<>(AdminAddPresidentActivity.this,
                            R.layout.item_dropdown_high_contrast, names);
                    binding.actvPresidentDistrict.setAdapter(adapter);
                    binding.actvPresidentDistrict.setOnClickListener(v -> binding.actvPresidentDistrict.showDropDown());

                    binding.actvPresidentDistrict.setOnItemClickListener((parent, view, position, id) -> {
                        String distName = (String) parent.getItemAtPosition(position);
                        selectedDistrictName = distName;
                        binding.actvPresidentSector.setText("", false);
                        selectedSectorName = null;

                        for (LocalDistrict d : districts) {
                            if (d.getName().equalsIgnoreCase(distName)) {
                                loadSectors(d.getId());
                                break;
                            }
                        }
                    });

                    // Pre-select first district if available
                    if (!names.isEmpty() && TextUtils.isEmpty(selectedDistrictName)) {
                        binding.actvPresidentDistrict.setText(names.get(0), false);
                        selectedDistrictName = names.get(0);
                        loadSectors(districts.get(0).getId());
                    }
                });
            }

            @Override
            public void onError(String error) {}
        });
    }

    private void loadSectors(long districtId) {
        repository.fetchSectors((int) districtId, new IkiminaRepository.RepositoryCallback<List<LocalSector>>() {
            @Override
            public void onSuccess(List<LocalSector> list) {
                runOnUiThread(() -> {
                    sectors = list != null ? list : new ArrayList<>();
                    List<String> names = new ArrayList<>();
                    for (LocalSector s : sectors) {
                        names.add(s.getName());
                    }

                    ArrayAdapter<String> adapter = new ArrayAdapter<>(AdminAddPresidentActivity.this,
                            R.layout.item_dropdown_high_contrast, names);
                    binding.actvPresidentSector.setAdapter(adapter);
                    binding.actvPresidentSector.setOnClickListener(v -> binding.actvPresidentSector.showDropDown());

                    binding.actvPresidentSector.setOnItemClickListener((parent, view, position, id) -> {
                        String secName = (String) parent.getItemAtPosition(position);
                        selectedSectorName = secName;
                        binding.actvPresidentCell.setText("", false);
                        binding.actvPresidentVillage.setText("", false);
                        selectedCellName = "";
                        selectedVillageName = "";

                        for (LocalSector s : sectors) {
                            if (s.getName().equalsIgnoreCase(secName)) {
                                loadCells(s.getId());
                                break;
                            }
                        }
                    });

                    // Pre-select first sector if available
                    if (!names.isEmpty() && TextUtils.isEmpty(selectedSectorName)) {
                        binding.actvPresidentSector.setText(names.get(0), false);
                        selectedSectorName = names.get(0);
                        loadCells(sectors.get(0).getId());
                    }
                });
            }

            @Override
            public void onError(String error) {}
        });
    }

    private void loadCells(long sectorId) {
        repository.fetchCells((int) sectorId, new IkiminaRepository.RepositoryCallback<List<LocalCell>>() {
            @Override
            public void onSuccess(List<LocalCell> list) {
                runOnUiThread(() -> {
                    cells = list != null ? list : new ArrayList<>();
                    List<String> names = new ArrayList<>();
                    for (LocalCell c : cells) {
                        names.add(c.getName());
                    }

                    ArrayAdapter<String> adapter = new ArrayAdapter<>(AdminAddPresidentActivity.this,
                            R.layout.item_dropdown_high_contrast, names);
                    binding.actvPresidentCell.setAdapter(adapter);
                    binding.actvPresidentCell.setOnClickListener(v -> binding.actvPresidentCell.showDropDown());

                    binding.actvPresidentCell.setOnItemClickListener((parent, view, position, id) -> {
                        String cellName = (String) parent.getItemAtPosition(position);
                        selectedCellName = cellName;
                        binding.actvPresidentVillage.setText("", false);
                        selectedVillageName = "";

                        for (LocalCell c : cells) {
                            if (c.getName().equalsIgnoreCase(cellName)) {
                                loadVillages(c.getId());
                                break;
                            }
                        }
                    });

                    if (!names.isEmpty() && TextUtils.isEmpty(selectedCellName)) {
                        binding.actvPresidentCell.setText(names.get(0), false);
                        selectedCellName = names.get(0);
                        loadVillages(cells.get(0).getId());
                    }
                });
            }

            @Override
            public void onError(String error) {}
        });
    }

    private void loadVillages(long cellId) {
        repository.fetchVillages((int) cellId, new IkiminaRepository.RepositoryCallback<List<LocalVillage>>() {
            @Override
            public void onSuccess(List<LocalVillage> list) {
                runOnUiThread(() -> {
                    villages = list != null ? list : new ArrayList<>();
                    List<String> names = new ArrayList<>();
                    for (LocalVillage v : villages) {
                        names.add(v.getName());
                    }

                    ArrayAdapter<String> adapter = new ArrayAdapter<>(AdminAddPresidentActivity.this,
                            R.layout.item_dropdown_high_contrast, names);
                    binding.actvPresidentVillage.setAdapter(adapter);
                    binding.actvPresidentVillage.setOnClickListener(v -> binding.actvPresidentVillage.showDropDown());

                    binding.actvPresidentVillage.setOnItemClickListener((parent, view, position, id) -> {
                        String vilName = (String) parent.getItemAtPosition(position);
                        selectedVillageName = vilName;
                    });

                    if (!names.isEmpty() && TextUtils.isEmpty(selectedVillageName)) {
                        binding.actvPresidentVillage.setText(names.get(0), false);
                        selectedVillageName = names.get(0);
                    }
                });
            }

            @Override
            public void onError(String error) {}
        });
    }

    private void loadCooperatives() {
        binding.pbCreatePresident.setVisibility(View.VISIBLE);
        repository.fetchAdminCooperatives(new IkiminaRepository.RepositoryCallback<JsonObject>() {
            @Override
            public void onSuccess(JsonObject data) {
                runOnUiThread(() -> {
                    binding.pbCreatePresident.setVisibility(View.GONE);
                    if (data == null || !data.has("cooperatives")) return;

                    coopIds.clear();
                    coopNames.clear();
                    coopCodes.clear();
                    coopLocations.clear();
                    coopStatuses.clear();
                    coopCurrentPresidents.clear();

                    JsonArray arr = data.getAsJsonArray("cooperatives");
                    for (JsonElement el : arr) {
                        if (!el.isJsonObject()) continue;
                        JsonObject coop = el.getAsJsonObject();
                        long id = coop.get("id").getAsLong();
                        String name = coop.get("name").getAsString();
                        String code = coop.has("code") ? coop.get("code").getAsString() : "COOP-" + id;
                        String status = coop.has("status") ? coop.get("status").getAsString() : "ACTIVE";
                        String province = coop.has("province") ? coop.get("province").getAsString() : "";
                        String district = coop.has("district") ? coop.get("district").getAsString() : "";
                        String sector = coop.has("sector") ? coop.get("sector").getAsString() : "";
                        String location = province + (district.isEmpty() ? "" : " • " + district) + (sector.isEmpty() ? "" : " / " + sector);

                        String currentPresident = coop.has("president_name") && !coop.get("president_name").isJsonNull()
                                ? coop.get("president_name").getAsString() : null;

                        coopIds.add(id);
                        coopNames.add(name);
                        coopCodes.put(id, code);
                        coopLocations.put(id, location);
                        coopStatuses.put(id, status);
                        if (currentPresident != null && !currentPresident.trim().isEmpty()) {
                            coopCurrentPresidents.put(id, currentPresident);
                        }
                    }

                    ArrayAdapter<String> adapter = new ArrayAdapter<>(AdminAddPresidentActivity.this,
                            R.layout.item_dropdown_high_contrast, coopNames);
                    binding.actvCooperative.setAdapter(adapter);
                    binding.actvCooperative.setOnClickListener(v -> binding.actvCooperative.showDropDown());

                    binding.actvCooperative.setOnItemClickListener((parent, view, position, id) -> {
                        String name = (String) parent.getItemAtPosition(position);
                        int idx = coopNames.indexOf(name);
                        if (idx >= 0 && idx < coopIds.size()) {
                            selectedCoopId = coopIds.get(idx);
                            displayCooperativePreview(selectedCoopId, coopNames.get(idx));
                        } else if (position >= 0 && position < coopIds.size()) {
                            selectedCoopId = coopIds.get(position);
                            displayCooperativePreview(selectedCoopId, coopNames.get(position));
                        }
                    });
                });
            }

            @Override
            public void onError(String error) {
                runOnUiThread(() -> {
                    binding.pbCreatePresident.setVisibility(View.GONE);
                    Toast.makeText(AdminAddPresidentActivity.this, "Failed to load cooperatives: " + error, Toast.LENGTH_SHORT).show();
                });
            }
        });
    }

    private void displayCooperativePreview(long coopId, String coopName) {
        binding.cardCoopPreview.setVisibility(View.VISIBLE);
        binding.tvCoopPreviewName.setText(coopName);
        binding.tvCoopPreviewCode.setText("Code: " + (coopCodes.get(coopId) != null ? coopCodes.get(coopId) : "COOP-" + coopId));
        binding.tvCoopPreviewLocation.setText("Location: " + (coopLocations.get(coopId) != null ? coopLocations.get(coopId) : "Not Specified"));

        String status = coopStatuses.get(coopId) != null ? coopStatuses.get(coopId) : "ACTIVE";
        binding.tvCoopPreviewStatus.setText(status);

        String currentPresident = coopCurrentPresidents.get(coopId);
        if (currentPresident != null && !currentPresident.trim().isEmpty()) {
            binding.tvCoopPreviewPresident.setText("Current President: " + currentPresident);
            binding.tvCoopPreviewPresident.setVisibility(View.VISIBLE);

            // Display Warning & Replacement Directive (Section 4.1 Requirement)
            binding.cardReplacementDirective.setVisibility(View.VISIBLE);
            binding.tvCoopPresidentWarning.setText("Notice: " + coopName + " already has active President " + currentPresident +
                    ". Platform governance prevents multiple active Presidents. Please use the replacement workflow to reassign leadership.");

            binding.btnOpenReplacementWorkflow.setOnClickListener(v -> {
                Intent intent = new Intent(AdminAddPresidentActivity.this, AdminAssignPresidentActivity.class);
                intent.putExtra("coop_id", coopId);
                intent.putExtra("cooperative_id", coopId);
                intent.putExtra("coop_name", coopName);
                intent.putExtra("cooperative_name", coopName);
                startActivity(intent);
                finish();
            });

            binding.btnSubmitCreatePresident.setEnabled(false);
            binding.btnSubmitCreatePresident.setAlpha(0.5f);
        } else {
            binding.tvCoopPreviewPresident.setText("Current President: None (Unassigned - Eligible for Assignment)");
            binding.tvCoopPreviewPresident.setVisibility(View.VISIBLE);

            binding.cardReplacementDirective.setVisibility(View.GONE);
            binding.btnSubmitCreatePresident.setEnabled(true);
            binding.btnSubmitCreatePresident.setAlpha(1.0f);
        }
    }

    private void attemptCreatePresident() {
        binding.tilPresidentFullName.setError(null);
        binding.tilPresidentEmail.setError(null);
        binding.tilPresidentPhone.setError(null);
        binding.tilPresidentNid.setError(null);
        binding.tilPresidentProvince.setError(null);
        binding.tilPresidentDistrict.setError(null);
        binding.tilPresidentSector.setError(null);
        binding.tilPresidentCell.setError(null);
        binding.tilPresidentVillage.setError(null);
        binding.tilCooperativeDropdown.setError(null);

        String name = binding.etPresidentFullName.getText() != null ? binding.etPresidentFullName.getText().toString().trim() : "";
        String email = binding.etPresidentEmail.getText() != null ? binding.etPresidentEmail.getText().toString().trim() : "";
        String phone = binding.etPresidentPhone.getText() != null ? binding.etPresidentPhone.getText().toString().trim() : "";
        String nid = binding.etPresidentNid.getText() != null ? binding.etPresidentNid.getText().toString().trim() : "";
        String status = binding.actvPresidentStatus.getText() != null ? binding.actvPresidentStatus.getText().toString().trim() : "ACTIVE";

        if (TextUtils.isEmpty(name) || name.length() < 3 || name.split("\\s+").length < 2) {
            binding.tilPresidentFullName.setError(getString(R.string.val_fullname_both_names));
            binding.etPresidentFullName.requestFocus();
            return;
        }

        if (TextUtils.isEmpty(email) || !Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            binding.tilPresidentEmail.setError(getString(R.string.val_valid_official_email));
            binding.etPresidentEmail.requestFocus();
            return;
        }

        if (!com.example.ikimina.util.RwandanValidationHelper.isValidRwandanPhone(phone)) {
            binding.tilPresidentPhone.setError(getString(com.example.ikimina.R.string.validation_phone_error));
            binding.etPresidentPhone.requestFocus();
            return;
        }

        if (!com.example.ikimina.util.RwandanValidationHelper.isValidRwandanNID(nid)) {
            binding.tilPresidentNid.setError(com.example.ikimina.util.RwandanValidationHelper.getNIDValidationMessage(nid));
            binding.etPresidentNid.requestFocus();
            return;
        }

        String cleanPhone = com.example.ikimina.util.RwandanValidationHelper.formatRwandanPhone(phone);
        String cleanNid = nid.trim().replaceAll("\\s+", "");

        if (TextUtils.isEmpty(selectedProvinceName)) {
            selectedProvinceName = binding.actvPresidentProvince.getText() != null ? binding.actvPresidentProvince.getText().toString().trim() : "";
        }
        if (TextUtils.isEmpty(selectedDistrictName)) {
            selectedDistrictName = binding.actvPresidentDistrict.getText() != null ? binding.actvPresidentDistrict.getText().toString().trim() : "";
        }
        if (TextUtils.isEmpty(selectedSectorName)) {
            selectedSectorName = binding.actvPresidentSector.getText() != null ? binding.actvPresidentSector.getText().toString().trim() : "";
        }
        if (TextUtils.isEmpty(selectedCellName)) {
            selectedCellName = binding.actvPresidentCell.getText() != null ? binding.actvPresidentCell.getText().toString().trim() : "";
        }
        if (TextUtils.isEmpty(selectedVillageName)) {
            selectedVillageName = binding.actvPresidentVillage.getText() != null ? binding.actvPresidentVillage.getText().toString().trim() : "";
        }

        if (TextUtils.isEmpty(selectedProvinceName)) {
            binding.tilPresidentProvince.setError(getString(R.string.val_select_province));
            return;
        }
        if (TextUtils.isEmpty(selectedDistrictName)) {
            binding.tilPresidentDistrict.setError(getString(R.string.val_select_district));
            return;
        }
        if (TextUtils.isEmpty(selectedSectorName)) {
            binding.tilPresidentSector.setError(getString(R.string.val_select_sector));
            return;
        }
        if (TextUtils.isEmpty(selectedCellName)) {
            binding.tilPresidentCell.setError(getString(R.string.val_select_cell));
            return;
        }
        if (TextUtils.isEmpty(selectedVillageName)) {
            binding.tilPresidentVillage.setError(getString(R.string.val_select_village));
            return;
        }

        if (selectedCoopId == null || selectedCoopId <= 0) {
            binding.tilCooperativeDropdown.setError(getString(R.string.val_select_coop_to_assign));
            ActionFeedbackHelper.showWarning(this, getString(R.string.val_select_coop_to_assign));
            return;
        }

        // Prevent second active president
        if (coopCurrentPresidents.containsKey(selectedCoopId)) {
            ActionFeedbackHelper.showError(this, "Cooperative already has an active President. Use Replacement Workflow.");
            return;
        }

        binding.btnSubmitCreatePresident.setEnabled(false);
        binding.pbCreatePresident.setVisibility(View.VISIBLE);

        Map<String, Object> body = new HashMap<>();
        body.put("full_name", name);
        body.put("email", email);
        body.put("phone", cleanPhone);
        body.put("national_id", cleanNid);
        body.put("province", selectedProvinceName);
        body.put("district", selectedDistrictName);
        body.put("sector", selectedSectorName);
        body.put("cell", selectedCellName);
        body.put("village", selectedVillageName);
        body.put("status", status);
        body.put("cooperative_id", selectedCoopId);
        if (selectedPhotoBase64 != null && !selectedPhotoBase64.isEmpty()) {
            body.put("profile_photo", selectedPhotoBase64);
        }

        repository.createPresident(body, new IkiminaRepository.RepositoryCallback<JsonObject>() {
            @Override
            public void onSuccess(JsonObject data) {
                runOnUiThread(() -> {
                    binding.btnSubmitCreatePresident.setEnabled(true);
                    binding.pbCreatePresident.setVisibility(View.GONE);
                    ActionFeedbackHelper.showSuccess(AdminAddPresidentActivity.this,
                            "President " + name + " successfully created with initial temporary password '123'!");
                    Toast.makeText(AdminAddPresidentActivity.this, R.string.msg_president_registered_success, Toast.LENGTH_LONG).show();
                    finish();
                });
            }

            @Override
            public void onError(String error) {
                runOnUiThread(() -> {
                    binding.btnSubmitCreatePresident.setEnabled(true);
                    binding.pbCreatePresident.setVisibility(View.GONE);
                    ActionFeedbackHelper.showError(AdminAddPresidentActivity.this, "Registration failed: " + error);
                    Toast.makeText(AdminAddPresidentActivity.this, "Registration failed: " + error, Toast.LENGTH_LONG).show();
                });
            }
        });
    }
}
