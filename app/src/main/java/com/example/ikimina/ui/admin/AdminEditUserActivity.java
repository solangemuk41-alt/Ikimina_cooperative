package com.example.ikimina.ui.admin;

import android.content.Intent;
import android.graphics.Bitmap;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Base64;
import android.util.Patterns;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;

import com.example.ikimina.R;
import com.example.ikimina.data.local.entity.LocalCell;
import com.example.ikimina.data.local.entity.LocalDistrict;
import com.example.ikimina.data.local.entity.LocalProvince;
import com.example.ikimina.data.local.entity.LocalSector;
import com.example.ikimina.data.local.entity.LocalVillage;
import com.example.ikimina.data.repository.IkiminaRepository;
import com.example.ikimina.data.session.SecureSessionManager;
import com.example.ikimina.databinding.ActivityEditUserBinding;
import com.example.ikimina.ui.common.BaseActivity;
import com.example.ikimina.util.ImageLoaderHelper;
import com.example.ikimina.util.RwandanValidationHelper;

import java.io.ByteArrayOutputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Universal KYC Profile Editor for Members, Presidents, and System Users.
 * Matches all registration KYC validation criteria and enables camera/gallery
 * photo updates that immediately persist to MySQL and reflect upon next login.
 */
public class AdminEditUserActivity extends BaseActivity {

    private ActivityEditUserBinding binding;
    private IkiminaRepository repository;
    private SecureSessionManager sessionManager;

    private long userId;
    private String userRole = "MEMBER";
    private String userStatus = "ACTIVE";
    private long userCoopId = 1L;
    private String selectedPhotoBase64 = null;
    private String currentPhotoUrl = "";

    // Location records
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

    private final ActivityResultLauncher<String> galleryLauncher =
            registerForActivityResult(new ActivityResultContracts.GetContent(), uri -> {
                if (uri != null) {
                    try {
                        Bitmap bitmap = android.provider.MediaStore.Images.Media.getBitmap(getContentResolver(), uri);
                        processSelectedPhoto(bitmap);
                    } catch (Exception e) {
                        Toast.makeText(this, "Failed to load image: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                    }
                }
            });

    private final ActivityResultLauncher<Void> cameraLauncher =
            registerForActivityResult(new ActivityResultContracts.TakePicturePreview(), bitmap -> {
                if (bitmap != null) {
                    processSelectedPhoto(bitmap);
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityEditUserBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        repository = IkiminaRepository.getInstance(this);
        sessionManager = SecureSessionManager.getInstance(this);

        binding.btnBack.setOnClickListener(v -> finish());
        binding.btnCancelEditUser.setOnClickListener(v -> finish());

        extractIntentData();
        setupPhotoPicker();
        setupLocationDropdowns();

        binding.btnSaveUserChanges.setOnClickListener(v -> submitProfileChanges());
    }

    private void extractIntentData() {
        Intent intent = getIntent();
        userId = intent.getLongExtra("user_id", 0L);
        String name = intent.getStringExtra("full_name");
        String phone = intent.getStringExtra("phone");
        String email = intent.getStringExtra("email");
        String nid = intent.getStringExtra("national_id");
        String memberNo = intent.getStringExtra("member_number");
        String role = intent.getStringExtra("role");
        String status = intent.getStringExtra("status");
        String photo = intent.getStringExtra("profile_photo");
        userCoopId = intent.getLongExtra("cooperative_id", 1L);

        selectedProvinceName = intent.getStringExtra("province") != null ? intent.getStringExtra("province") : "";
        selectedDistrictName = intent.getStringExtra("district") != null ? intent.getStringExtra("district") : "";
        selectedSectorName = intent.getStringExtra("sector") != null ? intent.getStringExtra("sector") : "";
        selectedCellName = intent.getStringExtra("cell") != null ? intent.getStringExtra("cell") : "";
        selectedVillageName = intent.getStringExtra("village") != null ? intent.getStringExtra("village") : "";

        if (role != null && !role.isEmpty()) userRole = role.toUpperCase();
        if (status != null && !status.isEmpty()) userStatus = status.toUpperCase();
        if (photo != null) currentPhotoUrl = photo;

        binding.tvEditHeaderRole.setText(userRole + " PROFILE KYC");

        if (name != null) binding.etEditFullName.setText(name);
        if (phone != null) binding.etEditPhone.setText(phone);
        if (email != null) binding.etEditEmail.setText(email);
        if (nid != null) binding.etEditNationalId.setText(nid);
        if (memberNo != null) binding.etEditMemberNo.setText(memberNo);

        if (currentPhotoUrl != null && !currentPhotoUrl.trim().isEmpty() && !"null".equalsIgnoreCase(currentPhotoUrl.trim())) {
            ImageLoaderHelper.loadImage(currentPhotoUrl, binding.ivEditUserPhotoPreview, R.drawable.ic_member_avatar);
            binding.btnEditRemovePhoto.setVisibility(View.VISIBLE);
        } else {
            currentPhotoUrl = "";
            binding.ivEditUserPhotoPreview.setImageResource(R.drawable.ic_member_avatar);
            binding.btnEditRemovePhoto.setVisibility(View.GONE);
        }

        if (selectedProvinceName.isEmpty() && userId > 0) {
            repository.loadMemberProfile(userId, new IkiminaRepository.RepositoryCallback<com.google.gson.JsonObject>() {
                @Override
                public void onSuccess(com.google.gson.JsonObject data) {
                    runOnUiThread(() -> {
                        if (data != null && data.has("user")) {
                            com.google.gson.JsonObject u = data.getAsJsonObject("user");
                            if (u.has("province") && !u.get("province").isJsonNull() && selectedProvinceName.isEmpty()) {
                                selectedProvinceName = u.get("province").getAsString();
                            }
                            if (u.has("district") && !u.get("district").isJsonNull() && selectedDistrictName.isEmpty()) {
                                selectedDistrictName = u.get("district").getAsString();
                            }
                            if (u.has("sector") && !u.get("sector").isJsonNull() && selectedSectorName.isEmpty()) {
                                selectedSectorName = u.get("sector").getAsString();
                            }
                            if (u.has("cell") && !u.get("cell").isJsonNull() && selectedCellName.isEmpty()) {
                                selectedCellName = u.get("cell").getAsString();
                            }
                            if (u.has("village") && !u.get("village").isJsonNull() && selectedVillageName.isEmpty()) {
                                selectedVillageName = u.get("village").getAsString();
                            }
                            if (u.has("profile_photo") && !u.get("profile_photo").isJsonNull() && currentPhotoUrl.isEmpty()) {
                                currentPhotoUrl = u.get("profile_photo").getAsString();
                                ImageLoaderHelper.loadImage(currentPhotoUrl, binding.ivEditUserPhotoPreview, R.drawable.ic_member_avatar);
                                binding.btnEditRemovePhoto.setVisibility(View.VISIBLE);
                            }
                            applyLocationToDropdowns();
                        }
                    });
                }

                @Override
                public void onError(String error) {}
            });
        }
    }

    private void applyLocationToDropdowns() {
        if (!selectedProvinceName.isEmpty() && provinces != null && !provinces.isEmpty()) {
            binding.actvEditProvince.setText(selectedProvinceName, false);
            for (LocalProvince p : provinces) {
                if (p.getName().equalsIgnoreCase(selectedProvinceName)) {
                    loadDistricts(p.getId());
                    break;
                }
            }
        }
    }

    private void setupPhotoPicker() {
        binding.btnEditPickGallery.setOnClickListener(v -> galleryLauncher.launch("image/*"));
        binding.btnEditCaptureCamera.setOnClickListener(v -> cameraLauncher.launch(null));
        binding.btnEditRemovePhoto.setOnClickListener(v -> {
            selectedPhotoBase64 = "";
            currentPhotoUrl = "";
            binding.ivEditUserPhotoPreview.setImageResource(R.drawable.ic_member_avatar);
            binding.ivPhotoSuccessBadge.setVisibility(View.GONE);
            binding.btnEditRemovePhoto.setVisibility(View.GONE);
        });
    }

    private void processSelectedPhoto(Bitmap bitmap) {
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
            bitmap = Bitmap.createScaledBitmap(bitmap, w, h, true);
        }

        binding.ivEditUserPhotoPreview.setImageBitmap(bitmap);
        binding.ivPhotoSuccessBadge.setVisibility(View.VISIBLE);
        binding.btnEditRemovePhoto.setVisibility(View.VISIBLE);

        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        bitmap.compress(Bitmap.CompressFormat.JPEG, 85, baos);
        byte[] bytes = baos.toByteArray();
        selectedPhotoBase64 = "data:image/jpeg;base64," + Base64.encodeToString(bytes, Base64.NO_WRAP);
    }

    private void setupLocationDropdowns() {
        binding.actvEditProvince.setOnClickListener(v -> binding.actvEditProvince.showDropDown());
        binding.actvEditDistrict.setOnClickListener(v -> binding.actvEditDistrict.showDropDown());
        binding.actvEditSector.setOnClickListener(v -> binding.actvEditSector.showDropDown());
        binding.actvEditCell.setOnClickListener(v -> binding.actvEditCell.showDropDown());
        binding.actvEditVillage.setOnClickListener(v -> binding.actvEditVillage.showDropDown());

        repository.fetchProvinces(new IkiminaRepository.RepositoryCallback<List<LocalProvince>>() {
            @Override
            public void onSuccess(List<LocalProvince> list) {
                runOnUiThread(() -> {
                    provinces = list != null ? list : new ArrayList<>();
                    List<String> names = new ArrayList<>();
                    for (LocalProvince p : provinces) names.add(p.getName());
                    ArrayAdapter<String> adapter = new ArrayAdapter<>(AdminEditUserActivity.this,
                            R.layout.item_dropdown_high_contrast, names);
                    binding.actvEditProvince.setAdapter(adapter);

                    binding.actvEditProvince.setOnItemClickListener((parent, view, position, id) -> {
                        String provName = (String) parent.getItemAtPosition(position);
                        selectedProvinceName = provName;
                        binding.actvEditDistrict.setText("", false);
                        binding.actvEditSector.setText("", false);
                        binding.actvEditCell.setText("", false);
                        binding.actvEditVillage.setText("", false);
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

                    if (!selectedProvinceName.isEmpty()) {
                        binding.actvEditProvince.setText(selectedProvinceName, false);
                        for (LocalProvince p : provinces) {
                            if (p.getName().equalsIgnoreCase(selectedProvinceName)) {
                                loadDistricts(p.getId());
                                break;
                            }
                        }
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
                    ArrayAdapter<String> adapter = new ArrayAdapter<>(AdminEditUserActivity.this,
                            R.layout.item_dropdown_high_contrast, names);
                    binding.actvEditDistrict.setAdapter(adapter);

                    binding.actvEditDistrict.setOnItemClickListener((parent, view, position, id) -> {
                        String distName = (String) parent.getItemAtPosition(position);
                        selectedDistrictName = distName;
                        binding.actvEditSector.setText("", false);
                        binding.actvEditCell.setText("", false);
                        binding.actvEditVillage.setText("", false);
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

                    if (!selectedDistrictName.isEmpty()) {
                        binding.actvEditDistrict.setText(selectedDistrictName, false);
                        for (LocalDistrict d : districts) {
                            if (d.getName().equalsIgnoreCase(selectedDistrictName)) {
                                loadSectors(d.getId());
                                break;
                            }
                        }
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
                    ArrayAdapter<String> adapter = new ArrayAdapter<>(AdminEditUserActivity.this,
                            R.layout.item_dropdown_high_contrast, names);
                    binding.actvEditSector.setAdapter(adapter);

                    binding.actvEditSector.setOnItemClickListener((parent, view, position, id) -> {
                        String secName = (String) parent.getItemAtPosition(position);
                        selectedSectorName = secName;
                        binding.actvEditCell.setText("", false);
                        binding.actvEditVillage.setText("", false);
                        selectedCellName = "";
                        selectedVillageName = "";

                        for (LocalSector s : sectors) {
                            if (s.getName().equalsIgnoreCase(secName)) {
                                loadCells(s.getId());
                                break;
                            }
                        }
                    });

                    if (!selectedSectorName.isEmpty()) {
                        binding.actvEditSector.setText(selectedSectorName, false);
                        for (LocalSector s : sectors) {
                            if (s.getName().equalsIgnoreCase(selectedSectorName)) {
                                loadCells(s.getId());
                                break;
                            }
                        }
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
                    ArrayAdapter<String> adapter = new ArrayAdapter<>(AdminEditUserActivity.this,
                            R.layout.item_dropdown_high_contrast, names);
                    binding.actvEditCell.setAdapter(adapter);

                    binding.actvEditCell.setOnItemClickListener((parent, view, position, id) -> {
                        String cellName = (String) parent.getItemAtPosition(position);
                        selectedCellName = cellName;
                        binding.actvEditVillage.setText("", false);
                        selectedVillageName = "";

                        for (LocalCell c : cells) {
                            if (c.getName().equalsIgnoreCase(cellName)) {
                                loadVillages(c.getId());
                                break;
                            }
                        }
                    });

                    if (!selectedCellName.isEmpty()) {
                        binding.actvEditCell.setText(selectedCellName, false);
                        for (LocalCell c : cells) {
                            if (c.getName().equalsIgnoreCase(selectedCellName)) {
                                loadVillages(c.getId());
                                break;
                            }
                        }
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
                    ArrayAdapter<String> adapter = new ArrayAdapter<>(AdminEditUserActivity.this,
                            R.layout.item_dropdown_high_contrast, names);
                    binding.actvEditVillage.setAdapter(adapter);

                    binding.actvEditVillage.setOnItemClickListener((parent, view, position, id) -> {
                        String vilName = (String) parent.getItemAtPosition(position);
                        selectedVillageName = vilName;
                    });

                    if (!selectedVillageName.isEmpty()) {
                        binding.actvEditVillage.setText(selectedVillageName, false);
                    }
                });
            }

            @Override
            public void onError(String error) {}
        });
    }

    private void submitProfileChanges() {
        binding.tilEditFullName.setError(null);
        binding.tilEditPhone.setError(null);
        binding.tilEditEmail.setError(null);
        binding.tilEditNationalId.setError(null);

        String fullName = binding.etEditFullName.getText() != null ? binding.etEditFullName.getText().toString().trim() : "";
        String phone = binding.etEditPhone.getText() != null ? binding.etEditPhone.getText().toString().trim() : "";
        String email = binding.etEditEmail.getText() != null ? binding.etEditEmail.getText().toString().trim() : "";
        String nid = binding.etEditNationalId.getText() != null ? binding.etEditNationalId.getText().toString().trim() : "";
        String memberNo = binding.etEditMemberNo.getText() != null ? binding.etEditMemberNo.getText().toString().trim() : "";

        // 1. Full name validation (min 2 words, >= 3 chars)
        if (TextUtils.isEmpty(fullName) || fullName.length() < 3 || fullName.split("\\s+").length < 2) {
            binding.tilEditFullName.setError(getString(R.string.val_fullname_both_names));
            binding.etEditFullName.requestFocus();
            return;
        }

        // 2. Rwandan phone validation
        if (!RwandanValidationHelper.isValidRwandanPhone(phone)) {
            binding.tilEditPhone.setError(getString(R.string.validation_phone_error));
            binding.etEditPhone.requestFocus();
            return;
        }

        // 3. Email validation
        if (!TextUtils.isEmpty(email) && !Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            binding.tilEditEmail.setError(getString(R.string.val_valid_email));
            binding.etEditEmail.requestFocus();
            return;
        }

        // 4. Rwandan National ID validation
        if (!TextUtils.isEmpty(nid) && !RwandanValidationHelper.isValidRwandanNID(nid)) {
            binding.tilEditNationalId.setError(RwandanValidationHelper.getNIDValidationMessage(nid));
            binding.etEditNationalId.requestFocus();
            return;
        }

        String cleanPhone = RwandanValidationHelper.formatRwandanPhone(phone);
        String cleanNid = nid.trim().replaceAll("\\s+", "");

        Map<String, Object> body = new HashMap<>();
        body.put("full_name", fullName);
        body.put("phone", cleanPhone);
        body.put("email", email);
        body.put("national_id", cleanNid);
        body.put("member_number", memberNo);
        body.put("province", selectedProvinceName);
        body.put("district", selectedDistrictName);
        body.put("sector", selectedSectorName);
        body.put("cell", selectedCellName);
        body.put("village", selectedVillageName);
        body.put("status", userStatus);
        body.put("cooperative_id", userCoopId);

        if (selectedPhotoBase64 != null) {
            body.put("profile_photo", selectedPhotoBase64);
        }

        binding.pbSaveLoading.setVisibility(View.VISIBLE);
        binding.btnSaveUserChanges.setEnabled(false);

        repository.updateUserWithData(userId, body, new IkiminaRepository.RepositoryCallback<com.google.gson.JsonObject>() {
            @Override
            public void onSuccess(com.google.gson.JsonObject data) {
                runOnUiThread(() -> {
                    binding.pbSaveLoading.setVisibility(View.GONE);
                    binding.btnSaveUserChanges.setEnabled(true);

                    String updatedPhoto = (data != null && data.has("profile_photo") && !data.get("profile_photo").isJsonNull() && !data.get("profile_photo").getAsString().trim().isEmpty() && !"null".equalsIgnoreCase(data.get("profile_photo").getAsString().trim()))
                            ? data.get("profile_photo").getAsString().trim()
                            : "";

                    com.example.ikimina.util.ImageLoaderHelper.clearCache();

                    // If user is editing their own account, immediately update session
                    if (userId == sessionManager.getUserId()) {
                        sessionManager.setProfilePhoto(updatedPhoto.isEmpty() ? null : updatedPhoto);
                        sessionManager.setNationalId(cleanNid);
                        sessionManager.setLocation(selectedProvinceName, selectedDistrictName, selectedSectorName, selectedCellName, selectedVillageName);
                    }

                    Toast.makeText(AdminEditUserActivity.this, "Profile updated with verified registration details!", Toast.LENGTH_LONG).show();

                    Intent resultIntent = new Intent();
                    resultIntent.putExtra("user_id", userId);
                    resultIntent.putExtra("full_name", fullName);
                    resultIntent.putExtra("phone", cleanPhone);
                    resultIntent.putExtra("email", email);
                    resultIntent.putExtra("national_id", cleanNid);
                    resultIntent.putExtra("member_number", memberNo);
                    resultIntent.putExtra("province", selectedProvinceName);
                    resultIntent.putExtra("district", selectedDistrictName);
                    resultIntent.putExtra("sector", selectedSectorName);
                    resultIntent.putExtra("cell", selectedCellName);
                    resultIntent.putExtra("village", selectedVillageName);
                    resultIntent.putExtra("profile_photo", updatedPhoto);

                    setResult(RESULT_OK, resultIntent);
                    finish();
                });
            }

            @Override
            public void onError(String error) {
                runOnUiThread(() -> {
                    binding.pbSaveLoading.setVisibility(View.GONE);
                    binding.btnSaveUserChanges.setEnabled(true);
                    Toast.makeText(AdminEditUserActivity.this, "Error: " + error, Toast.LENGTH_LONG).show();
                });
            }
        });
    }
}
