package com.example.ikimina.ui.admin;

import android.os.Bundle;
import android.text.TextUtils;
import android.util.Patterns;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.ikimina.R;
import com.example.ikimina.data.local.entity.LocalDistrict;
import com.example.ikimina.data.local.entity.LocalProvince;
import com.example.ikimina.data.local.entity.LocalSector;
import com.example.ikimina.data.repository.IkiminaRepository;
import com.example.ikimina.databinding.ActivityAddCooperativeBinding;
import com.google.gson.JsonObject;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

public class AdminAddCooperativeActivity extends com.example.ikimina.ui.common.BaseActivity {

    private ActivityAddCooperativeBinding binding;
    private IkiminaRepository repository;

    private List<LocalProvince> provinces = new ArrayList<>();
    private List<LocalDistrict> districts = new ArrayList<>();
    private List<LocalSector> sectors = new ArrayList<>();

    private String selectedProvinceName = "";
    private String selectedDistrictName = "";
    private String selectedSectorName = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityAddCooperativeBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        repository = IkiminaRepository.getInstance(this);

        binding.btnBack.setOnClickListener(v -> finish());

        // Automatically assign official RCA Registration Certificate Number
        String autoRca = "RCA/" + Calendar.getInstance().get(Calendar.YEAR) + "/" +
                String.format(Locale.US, "%04d", (int)(Math.random() * 9000 + 1000));
        binding.etRegNumber.setText(autoRca);

        setupLocationDropdowns();
        binding.btnSubmitCooperative.setOnClickListener(v -> submitRegistration());
    }

    private void setupLocationDropdowns() {
        binding.actvProvince.setOnClickListener(v -> binding.actvProvince.showDropDown());
        binding.actvDistrict.setOnClickListener(v -> binding.actvDistrict.showDropDown());
        binding.actvSector.setOnClickListener(v -> binding.actvSector.showDropDown());

        repository.fetchProvinces(new IkiminaRepository.RepositoryCallback<List<LocalProvince>>() {
            @Override
            public void onSuccess(List<LocalProvince> list) {
                runOnUiThread(() -> {
                    provinces = list != null ? list : new ArrayList<>();
                    List<String> names = new ArrayList<>();
                    for (LocalProvince p : provinces) names.add(p.getName());
                    ArrayAdapter<String> adapter = new ArrayAdapter<>(AdminAddCooperativeActivity.this,
                            com.example.ikimina.R.layout.item_dropdown_high_contrast, names);
                    binding.actvProvince.setAdapter(adapter);

                    binding.actvProvince.setOnItemClickListener((parent, view, position, id) -> {
                        String provName = (String) parent.getItemAtPosition(position);
                        selectedProvinceName = provName;
                        binding.actvDistrict.setText("", false);
                        binding.actvSector.setText("", false);
                        selectedDistrictName = "";
                        selectedSectorName = "";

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
                    ArrayAdapter<String> adapter = new ArrayAdapter<>(AdminAddCooperativeActivity.this,
                            com.example.ikimina.R.layout.item_dropdown_high_contrast, names);
                    binding.actvDistrict.setAdapter(adapter);

                    binding.actvDistrict.setOnItemClickListener((parent, view, position, id) -> {
                        String distName = (String) parent.getItemAtPosition(position);
                        selectedDistrictName = distName;
                        binding.actvSector.setText("", false);
                        selectedSectorName = "";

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
                    ArrayAdapter<String> adapter = new ArrayAdapter<>(AdminAddCooperativeActivity.this,
                            com.example.ikimina.R.layout.item_dropdown_high_contrast, names);
                    binding.actvSector.setAdapter(adapter);

                    binding.actvSector.setOnItemClickListener((parent, view, position, id) -> {
                        String secName = (String) parent.getItemAtPosition(position);
                        selectedSectorName = secName;
                    });

                    if (!names.isEmpty()) {
                        binding.actvSector.setText(names.get(0), false);
                        selectedSectorName = names.get(0);
                    }
                });
            }
            @Override
            public void onError(String error) {}
        });
    }

    private void submitRegistration() {
        binding.tilCoopName.setError(null);
        binding.tilRegNumber.setError(null);
        binding.tilPhone.setError(null);
        binding.tilEmail.setError(null);
        binding.tilProvince.setError(null);
        binding.tilDistrict.setError(null);
        binding.tilSector.setError(null);

        String name = binding.etCoopName.getText() != null ? binding.etCoopName.getText().toString().trim() : "";
        String regNumber = binding.etRegNumber.getText() != null ? binding.etRegNumber.getText().toString().trim() : "";
        String phone = binding.etPhone.getText() != null ? binding.etPhone.getText().toString().trim() : "";
        String email = binding.etEmail.getText() != null ? binding.etEmail.getText().toString().trim() : "";

        if (TextUtils.isEmpty(name) || name.length() < 3) {
            binding.tilCoopName.setError(getString(R.string.val_coop_name_length));
            binding.etCoopName.requestFocus();
            return;
        }

        // Auto-assign RCA registration if empty
        if (TextUtils.isEmpty(regNumber)) {
            regNumber = "RCA/" + Calendar.getInstance().get(Calendar.YEAR) + "/" +
                    String.format(Locale.US, "%04d", (int)(Math.random() * 9000 + 1000));
            binding.etRegNumber.setText(regNumber);
        }

        if (!com.example.ikimina.util.RwandanValidationHelper.isValidRwandanPhone(phone)) {
            binding.tilPhone.setError(getString(com.example.ikimina.R.string.validation_phone_error));
            binding.etPhone.requestFocus();
            return;
        }
        String cleanPhone = com.example.ikimina.util.RwandanValidationHelper.formatRwandanPhone(phone);

        if (TextUtils.isEmpty(email) || !Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            binding.tilEmail.setError(getString(R.string.val_valid_official_email));
            binding.etEmail.requestFocus();
            return;
        }

        if (TextUtils.isEmpty(selectedProvinceName)) {
            selectedProvinceName = binding.actvProvince.getText() != null ? binding.actvProvince.getText().toString().trim() : "";
        }
        if (TextUtils.isEmpty(selectedDistrictName)) {
            selectedDistrictName = binding.actvDistrict.getText() != null ? binding.actvDistrict.getText().toString().trim() : "";
        }
        if (TextUtils.isEmpty(selectedSectorName)) {
            selectedSectorName = binding.actvSector.getText() != null ? binding.actvSector.getText().toString().trim() : "";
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

        final String finalRegNumber = regNumber;
        binding.btnSubmitCooperative.setEnabled(false);
        binding.pbLoading.setVisibility(View.VISIBLE);

        repository.addCooperative(name, finalRegNumber, selectedProvinceName, selectedDistrictName, selectedSectorName, cleanPhone, email,
                new IkiminaRepository.RepositoryCallback<JsonObject>() {
                    @Override
                    public void onSuccess(JsonObject data) {
                        runOnUiThread(() -> {
                            binding.btnSubmitCooperative.setEnabled(true);
                            binding.pbLoading.setVisibility(View.GONE);
                            String code = data != null && data.has("code") ? data.get("code").getAsString() : "";
                            Toast.makeText(AdminAddCooperativeActivity.this,
                                    "Cooperative registered in MySQL! Code: " + code + " (RCA Ref: " + finalRegNumber + ")", Toast.LENGTH_LONG).show();
                            setResult(RESULT_OK);
                            finish();
                        });
                    }

                    @Override
                    public void onError(String error) {
                        runOnUiThread(() -> {
                            binding.btnSubmitCooperative.setEnabled(true);
                            binding.pbLoading.setVisibility(View.GONE);
                            Toast.makeText(AdminAddCooperativeActivity.this,
                                    "Error: " + error, Toast.LENGTH_LONG).show();
                        });
                    }
                });
    }
}
