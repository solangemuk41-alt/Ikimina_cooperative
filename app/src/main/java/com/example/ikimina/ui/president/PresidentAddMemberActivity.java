package com.example.ikimina.ui.president;

import android.os.Bundle;
import android.text.TextUtils;
import android.util.Patterns;
import android.view.View;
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
import com.example.ikimina.data.session.SecureSessionManager;
import com.example.ikimina.databinding.ActivityAddMemberBinding;
import com.example.ikimina.util.ActionFeedbackHelper;
import com.google.gson.JsonObject;

import java.util.ArrayList;
import java.util.List;

public class PresidentAddMemberActivity extends com.example.ikimina.ui.common.BaseActivity {

    private ActivityAddMemberBinding binding;
    private IkiminaRepository repository;
    private SecureSessionManager sessionManager;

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

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityAddMemberBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        repository = IkiminaRepository.getInstance(this);
        sessionManager = SecureSessionManager.getInstance(this);

        binding.btnBack.setOnClickListener(v -> finish());

        String coopName = sessionManager.getCooperativeName();
        if (coopName != null && !coopName.trim().isEmpty()) {
            binding.tvCoopAssignedName.setText(coopName);
        }

        setupLocationDropdowns();
        setupPhotoPicker();
        binding.btnSubmitMemberRegistration.setOnClickListener(v -> submitMemberRegistration());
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
        binding.btnPickGallery.setOnClickListener(v -> galleryLauncher.launch("image/*"));
        binding.btnCaptureCamera.setOnClickListener(v -> cameraLauncher.launch(null));
        binding.btnRemovePhoto.setOnClickListener(v -> {
            selectedPhotoBase64 = null;
            binding.ivProfilePhotoPreview.setImageResource(R.drawable.ic_member_avatar);
            binding.btnRemovePhoto.setVisibility(View.GONE);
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

        binding.ivProfilePhotoPreview.setImageBitmap(bitmap);
        binding.btnRemovePhoto.setVisibility(View.VISIBLE);

        java.io.ByteArrayOutputStream baos = new java.io.ByteArrayOutputStream();
        bitmap.compress(android.graphics.Bitmap.CompressFormat.JPEG, 85, baos);
        byte[] bytes = baos.toByteArray();
        selectedPhotoBase64 = "data:image/jpeg;base64," + android.util.Base64.encodeToString(bytes, android.util.Base64.NO_WRAP);
    }

    private void setupLocationDropdowns() {
        binding.actvProvince.setOnClickListener(v -> binding.actvProvince.showDropDown());
        binding.actvDistrict.setOnClickListener(v -> binding.actvDistrict.showDropDown());
        binding.actvSector.setOnClickListener(v -> binding.actvSector.showDropDown());
        binding.actvCell.setOnClickListener(v -> binding.actvCell.showDropDown());
        binding.actvVillage.setOnClickListener(v -> binding.actvVillage.showDropDown());

        repository.fetchProvinces(new IkiminaRepository.RepositoryCallback<List<LocalProvince>>() {
            @Override
            public void onSuccess(List<LocalProvince> list) {
                runOnUiThread(() -> {
                    provinces = list != null ? list : new ArrayList<>();
                    List<String> names = new ArrayList<>();
                    for (LocalProvince p : provinces) names.add(p.getName());
                    ArrayAdapter<String> adapter = new ArrayAdapter<>(PresidentAddMemberActivity.this,
                            com.example.ikimina.R.layout.item_dropdown_high_contrast, names);
                    binding.actvProvince.setAdapter(adapter);

                    binding.actvProvince.setOnItemClickListener((parent, view, position, id) -> {
                        String provName = (String) parent.getItemAtPosition(position);
                        selectedProvinceName = provName;
                        binding.actvDistrict.setText("", false);
                        binding.actvSector.setText("", false);
                        binding.actvCell.setText("", false);
                        binding.actvVillage.setText("", false);
                        selectedDistrictName = "";
                        selectedSectorName = "";
                        selectedCellName = "";
                        selectedVillageName = "";

                        for (LocalProvince p : provinces) {
                            if (p.getName().equalsIgnoreCase(provName)) {
                                loadDistricts(p.getId());
                                break;
                            }
                        }
                    });

                    if (!names.isEmpty()) {
                        binding.actvProvince.setText(names.get(0), false);
                        selectedProvinceName = names.get(0);
                        loadDistricts(provinces.get(0).getId());
                    }
                });
            }

            @Override
            public void onError(String error) {}
        });
    }

    private void loadDistricts(long provinceId) {
        repository.fetchDistricts((int) provinceId, new IkiminaRepository.RepositoryCallback<List<LocalDistrict>>() {
            @Override
            public void onSuccess(List<LocalDistrict> list) {
                runOnUiThread(() -> {
                    districts = list != null ? list : new ArrayList<>();
                    List<String> names = new ArrayList<>();
                    for (LocalDistrict d : districts) names.add(d.getName());
                    ArrayAdapter<String> adapter = new ArrayAdapter<>(PresidentAddMemberActivity.this,
                            com.example.ikimina.R.layout.item_dropdown_high_contrast, names);
                    binding.actvDistrict.setAdapter(adapter);

                    binding.actvDistrict.setOnItemClickListener((parent, view, position, id) -> {
                        String distName = (String) parent.getItemAtPosition(position);
                        selectedDistrictName = distName;
                        binding.actvSector.setText("", false);
                        binding.actvCell.setText("", false);
                        binding.actvVillage.setText("", false);
                        selectedSectorName = "";
                        selectedCellName = "";
                        selectedVillageName = "";

                        for (LocalDistrict d : districts) {
                            if (d.getName().equalsIgnoreCase(distName)) {
                                loadSectors(d.getId());
                                break;
                            }
                        }
                    });

                    if (!names.isEmpty()) {
                        binding.actvDistrict.setText(names.get(0), false);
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
                    for (LocalSector s : sectors) names.add(s.getName());
                    ArrayAdapter<String> adapter = new ArrayAdapter<>(PresidentAddMemberActivity.this,
                            com.example.ikimina.R.layout.item_dropdown_high_contrast, names);
                    binding.actvSector.setAdapter(adapter);

                    binding.actvSector.setOnItemClickListener((parent, view, position, id) -> {
                        String secName = (String) parent.getItemAtPosition(position);
                        selectedSectorName = secName;
                        binding.actvCell.setText("", false);
                        binding.actvVillage.setText("", false);
                        selectedCellName = "";
                        selectedVillageName = "";

                        for (LocalSector s : sectors) {
                            if (s.getName().equalsIgnoreCase(secName)) {
                                loadCells(s.getId());
                                break;
                            }
                        }
                    });

                    if (!names.isEmpty()) {
                        binding.actvSector.setText(names.get(0), false);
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
                    for (LocalCell c : cells) names.add(c.getName());
                    ArrayAdapter<String> adapter = new ArrayAdapter<>(PresidentAddMemberActivity.this,
                            com.example.ikimina.R.layout.item_dropdown_high_contrast, names);
                    binding.actvCell.setAdapter(adapter);

                    binding.actvCell.setOnItemClickListener((parent, view, position, id) -> {
                        String cellName = (String) parent.getItemAtPosition(position);
                        selectedCellName = cellName;
                        binding.actvVillage.setText("", false);
                        selectedVillageName = "";

                        for (LocalCell c : cells) {
                            if (c.getName().equalsIgnoreCase(cellName)) {
                                loadVillages(c.getId());
                                break;
                            }
                        }
                    });

                    if (!names.isEmpty()) {
                        binding.actvCell.setText(names.get(0), false);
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
                    for (LocalVillage v : villages) names.add(v.getName());
                    ArrayAdapter<String> adapter = new ArrayAdapter<>(PresidentAddMemberActivity.this,
                            com.example.ikimina.R.layout.item_dropdown_high_contrast, names);
                    binding.actvVillage.setAdapter(adapter);

                    binding.actvVillage.setOnItemClickListener((parent, view, position, id) -> {
                        String vilName = (String) parent.getItemAtPosition(position);
                        selectedVillageName = vilName;
                    });

                    if (!names.isEmpty()) {
                        binding.actvVillage.setText(names.get(0), false);
                        selectedVillageName = names.get(0);
                    }
                });
            }
            @Override
            public void onError(String error) {}
        });
    }

    private void submitMemberRegistration() {
        binding.tilFullName.setError(null);
        binding.tilEmail.setError(null);
        binding.tilPhone.setError(null);
        binding.tilNationalId.setError(null);
        binding.tilProvince.setError(null);
        binding.tilDistrict.setError(null);
        binding.tilSector.setError(null);
        binding.tilCell.setError(null);
        binding.tilVillage.setError(null);

        String fullName = binding.etFullName.getText() != null ? binding.etFullName.getText().toString().trim() : "";
        String email = binding.etEmail.getText() != null ? binding.etEmail.getText().toString().trim() : "";
        String phone = binding.etPhone.getText() != null ? binding.etPhone.getText().toString().trim() : "";
        String nationalId = binding.etNationalId.getText() != null ? binding.etNationalId.getText().toString().trim() : "";

        if (TextUtils.isEmpty(fullName) || fullName.length() < 3 || fullName.split("\\s+").length < 2) {
            binding.tilFullName.setError(getString(R.string.val_fullname_both_names));
            binding.etFullName.requestFocus();
            return;
        }

        if (TextUtils.isEmpty(email) || !Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            binding.tilEmail.setError(getString(R.string.val_valid_email));
            binding.etEmail.requestFocus();
            return;
        }

        if (!com.example.ikimina.util.RwandanValidationHelper.isValidRwandanPhone(phone)) {
            binding.tilPhone.setError(getString(com.example.ikimina.R.string.validation_phone_error));
            binding.etPhone.requestFocus();
            return;
        }

        if (!com.example.ikimina.util.RwandanValidationHelper.isValidRwandanNID(nationalId)) {
            binding.tilNationalId.setError(com.example.ikimina.util.RwandanValidationHelper.getNIDValidationMessage(nationalId));
            binding.etNationalId.requestFocus();
            return;
        }

        String cleanPhone = com.example.ikimina.util.RwandanValidationHelper.formatRwandanPhone(phone);
        String cleanNid = nationalId.trim().replaceAll("\\s+", "");

        if (TextUtils.isEmpty(selectedProvinceName)) {
            selectedProvinceName = binding.actvProvince.getText() != null ? binding.actvProvince.getText().toString().trim() : "";
        }
        if (TextUtils.isEmpty(selectedDistrictName)) {
            selectedDistrictName = binding.actvDistrict.getText() != null ? binding.actvDistrict.getText().toString().trim() : "";
        }
        if (TextUtils.isEmpty(selectedSectorName)) {
            selectedSectorName = binding.actvSector.getText() != null ? binding.actvSector.getText().toString().trim() : "";
        }
        if (TextUtils.isEmpty(selectedCellName)) {
            selectedCellName = binding.actvCell.getText() != null ? binding.actvCell.getText().toString().trim() : "";
        }
        if (TextUtils.isEmpty(selectedVillageName)) {
            selectedVillageName = binding.actvVillage.getText() != null ? binding.actvVillage.getText().toString().trim() : "";
        }

        if (TextUtils.isEmpty(selectedProvinceName)) {
            binding.tilProvince.setError(getString(R.string.val_select_province));
            return;
        }
        if (TextUtils.isEmpty(selectedDistrictName)) {
            binding.tilDistrict.setError(getString(R.string.val_select_district));
            return;
        }
        if (TextUtils.isEmpty(selectedSectorName)) {
            binding.tilSector.setError(getString(R.string.val_select_sector));
            return;
        }
        if (TextUtils.isEmpty(selectedCellName)) {
            binding.tilCell.setError(getString(R.string.val_select_cell));
            return;
        }
        if (TextUtils.isEmpty(selectedVillageName)) {
            binding.tilVillage.setError(getString(R.string.val_select_village));
            return;
        }

        long coopId = sessionManager.getCooperativeId() != null ? sessionManager.getCooperativeId() : 1L;

        binding.btnSubmitMemberRegistration.setEnabled(false);
        binding.pbLoading.setVisibility(View.VISIBLE);

        repository.registerMember(fullName, email, cleanPhone, cleanNid,
                selectedProvinceName, selectedDistrictName, selectedSectorName, selectedCellName, selectedVillageName,
                coopId, selectedPhotoBase64, new IkiminaRepository.RepositoryCallback<JsonObject>() {
            @Override
            public void onSuccess(JsonObject data) {
                runOnUiThread(() -> {
                    binding.btnSubmitMemberRegistration.setEnabled(true);
                    binding.pbLoading.setVisibility(View.GONE);
                    String memNo = data != null && data.has("member_number") ? data.get("member_number").getAsString() : "";
                    Toast.makeText(PresidentAddMemberActivity.this, "Member successfully registered in MySQL! Member Ref: " + memNo, Toast.LENGTH_LONG).show();
                    setResult(RESULT_OK);
                    finish();
                });
            }

            @Override
            public void onError(String error) {
                runOnUiThread(() -> {
                    binding.btnSubmitMemberRegistration.setEnabled(true);
                    binding.pbLoading.setVisibility(View.GONE);
                    Toast.makeText(PresidentAddMemberActivity.this, "Registration Error: " + error, Toast.LENGTH_LONG).show();
                });
            }
        });
    }
}
