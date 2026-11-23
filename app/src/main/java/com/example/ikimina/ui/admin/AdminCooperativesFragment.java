package com.example.ikimina.ui.admin;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.ikimina.R;
import com.example.ikimina.data.local.entity.LocalCooperative;
import com.example.ikimina.data.repository.IkiminaRepository;
import com.example.ikimina.databinding.FragmentAdminCooperativesBinding;
import com.example.ikimina.ui.adapter.CooperativeAdapter;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.util.ArrayList;
import java.util.List;

public class AdminCooperativesFragment extends Fragment {

    private FragmentAdminCooperativesBinding binding;
    private IkiminaRepository repository;
    private CooperativeAdapter adapter;
    private final List<LocalCooperative> allCooperatives = new ArrayList<>();

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentAdminCooperativesBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        repository = IkiminaRepository.getInstance(requireContext());

        setupRecyclerView();
        setupSearchAndFilters();

        binding.btnAddCoopHeader.setOnClickListener(v -> {
            Intent intent = new Intent(requireContext(), AdminAddCooperativeActivity.class);
            startActivity(intent);
        });

        binding.swipeRefreshAdminCoops.setOnRefreshListener(() -> {
            loadCooperatives();
            Toast.makeText(requireContext(), "Refreshing cooperatives...", Toast.LENGTH_SHORT).show();
        });

        loadCooperatives();
    }

    private void setupRecyclerView() {
        adapter = new CooperativeAdapter(requireContext(), coop -> {
            Intent intent = new Intent(requireContext(), AdminCooperativeDetailActivity.class);
            intent.putExtra("coop_id", coop.getId());
            intent.putExtra("name", coop.getName());
            intent.putExtra("code", coop.getCode());
            intent.putExtra("district", coop.getDistrict());
            intent.putExtra("province", coop.getProvince());
            intent.putExtra("sector", coop.getSector());
            intent.putExtra("phone", coop.getPhone());
            intent.putExtra("status", coop.getStatus());
            startActivity(intent);
        });

        binding.rvAdminCooperativesList.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvAdminCooperativesList.setAdapter(adapter);
    }

    private void setupSearchAndFilters() {
        binding.etSearchCooperative.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                filterCooperatives(s.toString());
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });

        binding.chipGroupCoopStatus.setOnCheckedChangeListener((group, checkedId) -> {
            if (checkedId == R.id.chipCoopActive) {
                filterByStatus("ACTIVE");
            } else if (checkedId == R.id.chipCoopInactive) {
                filterByStatus("SUSPENDED");
            } else {
                adapter.setItems(allCooperatives);
                binding.layoutEmptyCooperatives.setVisibility(allCooperatives.isEmpty() ? View.VISIBLE : View.GONE);
            }
        });
    }

    private void filterCooperatives(String query) {
        if (query.trim().isEmpty()) {
            adapter.setItems(allCooperatives);
            binding.layoutEmptyCooperatives.setVisibility(allCooperatives.isEmpty() ? View.VISIBLE : View.GONE);
            return;
        }
        String q = query.toLowerCase();
        List<LocalCooperative> filtered = new ArrayList<>();
        for (LocalCooperative c : allCooperatives) {
            if (c.getName().toLowerCase().contains(q) ||
                    c.getCode().toLowerCase().contains(q) ||
                    c.getDistrict().toLowerCase().contains(q)) {
                filtered.add(c);
            }
        }
        adapter.setItems(filtered);
        binding.layoutEmptyCooperatives.setVisibility(filtered.isEmpty() ? View.VISIBLE : View.GONE);
    }

    private void filterByStatus(String status) {
        List<LocalCooperative> filtered = new ArrayList<>();
        for (LocalCooperative c : allCooperatives) {
            if (status.equalsIgnoreCase(c.getStatus())) {
                filtered.add(c);
            }
        }
        adapter.setItems(filtered);
        binding.layoutEmptyCooperatives.setVisibility(filtered.isEmpty() ? View.VISIBLE : View.GONE);
    }

    public void loadCooperatives() {
        binding.pbCoopsLoading.setVisibility(View.VISIBLE);

        repository.loadAdminCooperatives(new IkiminaRepository.RepositoryCallback<JsonObject>() {
            @Override
            public void onSuccess(JsonObject data) {
                if (!isAdded()) return;
                requireActivity().runOnUiThread(() -> {
                    binding.pbCoopsLoading.setVisibility(View.GONE);
                    allCooperatives.clear();

                    if (data.has("cooperatives") && data.get("cooperatives").isJsonArray()) {
                        JsonArray arr = data.getAsJsonArray("cooperatives");
                        for (JsonElement el : arr) {
                            JsonObject c = el.getAsJsonObject();
                            allCooperatives.add(new LocalCooperative(
                                    c.get("id").getAsLong(),
                                    c.get("code").getAsString(),
                                    c.get("name").getAsString(),
                                    c.has("registration_number") ? c.get("registration_number").getAsString() : "REG-2024",
                                    c.has("category") ? c.get("category").getAsString() : "Savings & Credit",
                                    c.has("province") ? c.get("province").getAsString() : "Kigali City",
                                    c.has("district") ? c.get("district").getAsString() : "Gasabo",
                                    c.has("sector") ? c.get("sector").getAsString() : "Kimironko",
                                    c.has("phone") ? c.get("phone").getAsString() : "+250 788 000 000",
                                    c.has("email") ? c.get("email").getAsString() : "info@ikimina.rw",
                                    c.has("status") ? c.get("status").getAsString() : "ACTIVE",
                                    10000.0, 9.0, System.currentTimeMillis()
                            ));
                        }
                    }

                    adapter.setItems(allCooperatives);
                    binding.layoutEmptyCooperatives.setVisibility(allCooperatives.isEmpty() ? View.VISIBLE : View.GONE);
                    binding.swipeRefreshAdminCoops.setRefreshing(false);
                });
            }

            @Override
            public void onError(String error) {
                if (!isAdded()) return;
                requireActivity().runOnUiThread(() -> {
                    binding.pbCoopsLoading.setVisibility(View.GONE);
                    binding.swipeRefreshAdminCoops.setRefreshing(false);
                    Toast.makeText(requireContext(), "Error: " + error, Toast.LENGTH_SHORT).show();
                });
            }
        });
    }

    @Override
    public void onResume() {
        super.onResume();
        loadCooperatives();
    }
}
