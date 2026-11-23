package com.example.ikimina.ui.president;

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
import com.example.ikimina.data.repository.IkiminaRepository;
import com.example.ikimina.data.session.SecureSessionManager;
import com.example.ikimina.databinding.FragmentPresidentMembersBinding;
import com.example.ikimina.ui.adapter.MemberAdapter;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.util.ArrayList;
import java.util.List;

public class PresidentMembersFragment extends Fragment {

    private FragmentPresidentMembersBinding binding;
    private IkiminaRepository repository;
    private SecureSessionManager sessionManager;
    private MemberAdapter memberAdapter;
    private final List<JsonObject> allMembers = new ArrayList<>();

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentPresidentMembersBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        repository = IkiminaRepository.getInstance(requireContext());
        sessionManager = SecureSessionManager.getInstance(requireContext());

        setupRecyclerView();
        setupSearchAndFilters();

        binding.btnAddMemberHeader.setOnClickListener(v -> {
            Intent intent = new Intent(requireContext(), PresidentAddMemberActivity.class);
            startActivity(intent);
        });

        binding.swipeRefreshMembers.setColorSchemeResources(R.color.primary_dark_green, R.color.primary_gold);
        binding.swipeRefreshMembers.setOnRefreshListener(() -> {
            loadMembers();
            Toast.makeText(requireContext(), "Refreshing cooperative member roster...", Toast.LENGTH_SHORT).show();
        });

        loadMembers();
    }

    @Override
    public void onResume() {
        super.onResume();
        loadMembers();
    }

    private void setupRecyclerView() {
        memberAdapter = new MemberAdapter(requireContext(), member -> {
            Intent intent = new Intent(requireContext(), PresidentMemberDetailActivity.class);
            intent.putExtra("user_id", member.has("id") ? member.get("id").getAsLong() : 0L);
            intent.putExtra("full_name", member.has("full_name") ? member.get("full_name").getAsString() : "Member");
            intent.putExtra("member_number", member.has("member_number") && !member.get("member_number").isJsonNull() ? member.get("member_number").getAsString() : "MEM-2024");
            intent.putExtra("email", member.has("email") ? member.get("email").getAsString() : "");
            intent.putExtra("phone", member.has("phone") ? member.get("phone").getAsString() : "");
            intent.putExtra("national_id", member.has("national_id") && !member.get("national_id").isJsonNull() ? member.get("national_id").getAsString() : "");
            intent.putExtra("status", member.has("status") ? member.get("status").getAsString() : "ACTIVE");
            intent.putExtra("profile_photo", member.has("profile_photo") && !member.get("profile_photo").isJsonNull() ? member.get("profile_photo").getAsString() : "");
            intent.putExtra("province", member.has("province") && !member.get("province").isJsonNull() ? member.get("province").getAsString() : "");
            intent.putExtra("district", member.has("district") && !member.get("district").isJsonNull() ? member.get("district").getAsString() : "");
            intent.putExtra("sector", member.has("sector") && !member.get("sector").isJsonNull() ? member.get("sector").getAsString() : "");
            intent.putExtra("cell", member.has("cell") && !member.get("cell").isJsonNull() ? member.get("cell").getAsString() : "");
            intent.putExtra("village", member.has("village") && !member.get("village").isJsonNull() ? member.get("village").getAsString() : "");
            startActivity(intent);
        });

        binding.rvPresidentMembersList.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvPresidentMembersList.setAdapter(memberAdapter);
    }

    private void setupSearchAndFilters() {
        binding.etSearchMember.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                filterMembers(s.toString());
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });

        binding.chipGroupMemberStatus.setOnCheckedChangeListener((group, checkedId) -> {
            if (checkedId == R.id.chipMemActive) {
                filterByStatus("ACTIVE");
            } else if (checkedId == R.id.chipMemPending) {
                filterByStatus("PENDING");
            } else {
                memberAdapter.setItems(allMembers);
            }
        });
    }

    private void filterMembers(String query) {
        if (query.trim().isEmpty()) {
            memberAdapter.setItems(allMembers);
            return;
        }
        String q = query.toLowerCase();
        List<JsonObject> filtered = new ArrayList<>();
        for (JsonObject m : allMembers) {
            String name = m.has("full_name") ? m.get("full_name").getAsString().toLowerCase() : "";
            String num = m.has("member_number") && !m.get("member_number").isJsonNull() ? m.get("member_number").getAsString().toLowerCase() : "";
            String phone = m.has("phone") ? m.get("phone").getAsString() : "";
            if (name.contains(q) || num.contains(q) || phone.contains(q)) {
                filtered.add(m);
            }
        }
        memberAdapter.setItems(filtered);
    }

    private void filterByStatus(String status) {
        List<JsonObject> filtered = new ArrayList<>();
        for (JsonObject m : allMembers) {
            String st = m.has("status") ? m.get("status").getAsString() : "";
            if (status.equalsIgnoreCase(st)) {
                filtered.add(m);
            }
        }
        memberAdapter.setItems(filtered);
    }

    public void loadMembers() {
        long coopId = sessionManager.getCooperativeId() != null ? sessionManager.getCooperativeId() : 1L;

        binding.pbMembersLoading.setVisibility(View.VISIBLE);

        repository.loadCooperativeMembers(coopId, new IkiminaRepository.RepositoryCallback<JsonArray>() {
            @Override
            public void onSuccess(JsonArray data) {
                if (!isAdded()) return;
                requireActivity().runOnUiThread(() -> {
                    binding.pbMembersLoading.setVisibility(View.GONE);
                    binding.swipeRefreshMembers.setRefreshing(false);
                    allMembers.clear();
                    for (JsonElement el : data) {
                        allMembers.add(el.getAsJsonObject());
                    }
                    memberAdapter.setItems(allMembers);
                    binding.layoutEmptyMembers.setVisibility(allMembers.isEmpty() ? View.VISIBLE : View.GONE);
                });
            }

            @Override
            public void onError(String error) {
                if (!isAdded()) return;
                requireActivity().runOnUiThread(() -> {
                    binding.pbMembersLoading.setVisibility(View.GONE);
                    binding.swipeRefreshMembers.setRefreshing(false);
                    Toast.makeText(requireContext(), "Error: " + error, Toast.LENGTH_SHORT).show();
                });
            }
        });
    }

}
