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
import com.example.ikimina.data.repository.IkiminaRepository;
import com.example.ikimina.databinding.FragmentAdminUsersBinding;
import com.example.ikimina.ui.adapter.UserAdapter;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.util.ArrayList;
import java.util.List;

public class AdminUsersFragment extends Fragment {

    private FragmentAdminUsersBinding binding;
    private IkiminaRepository repository;
    private UserAdapter userAdapter;
    private final List<JsonObject> allUsers = new ArrayList<>();

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentAdminUsersBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        repository = IkiminaRepository.getInstance(requireContext());

        setupRecyclerView();
        setupSearchAndFilters();

        binding.btnManagePresidentsBanner.setOnClickListener(v -> {
            Intent intent = new Intent(requireContext(), AdminPresidentManagementActivity.class);
            startActivity(intent);
        });

        binding.btnAddPresidentUsersHeader.setOnClickListener(v -> {
            Intent intent = new Intent(requireContext(), AdminAddPresidentActivity.class);
            startActivity(intent);
        });

        binding.swipeRefreshAdminUsers.setOnRefreshListener(() -> {
            loadUsers();
            Toast.makeText(requireContext(), "Refreshing users...", Toast.LENGTH_SHORT).show();
        });

        loadUsers();
    }

    private void setupRecyclerView() {
        userAdapter = new UserAdapter(requireContext(), user -> {
            Intent intent = new Intent(requireContext(), AdminUserDetailActivity.class);
            intent.putExtra("user_id", user.has("id") ? user.get("id").getAsLong() : 1L);
            intent.putExtra("full_name", user.has("full_name") ? user.get("full_name").getAsString() : "User");
            intent.putExtra("email", user.has("email") && !user.get("email").isJsonNull() ? user.get("email").getAsString() : "");
            intent.putExtra("phone", user.has("phone") && !user.get("phone").isJsonNull() ? user.get("phone").getAsString() : "");
            intent.putExtra("national_id", user.has("national_id") && !user.get("national_id").isJsonNull() ? user.get("national_id").getAsString() : "");
            intent.putExtra("role", getUserRole(user));
            intent.putExtra("status", user.has("status") && !user.get("status").isJsonNull() ? user.get("status").getAsString() : "ACTIVE");
            intent.putExtra("member_number", user.has("member_number") && !user.get("member_number").isJsonNull() ? user.get("member_number").getAsString() : "");
            intent.putExtra("cooperative_name", user.has("cooperative_name") && !user.get("cooperative_name").isJsonNull()
                    ? user.get("cooperative_name").getAsString() : "All Cooperatives (Admin)");
            intent.putExtra("profile_photo", user.has("profile_photo") && !user.get("profile_photo").isJsonNull() ? user.get("profile_photo").getAsString() : "");
            intent.putExtra("province", user.has("province") && !user.get("province").isJsonNull() ? user.get("province").getAsString() : "");
            intent.putExtra("district", user.has("district") && !user.get("district").isJsonNull() ? user.get("district").getAsString() : "");
            intent.putExtra("sector", user.has("sector") && !user.get("sector").isJsonNull() ? user.get("sector").getAsString() : "");
            intent.putExtra("cell", user.has("cell") && !user.get("cell").isJsonNull() ? user.get("cell").getAsString() : "");
            intent.putExtra("village", user.has("village") && !user.get("village").isJsonNull() ? user.get("village").getAsString() : "");
            startActivity(intent);
        });

        binding.rvAdminUsersList.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvAdminUsersList.setAdapter(userAdapter);
    }

    private String getUserRole(JsonObject u) {
        if (u == null) return "MEMBER";
        if (u.has("role") && !u.get("role").isJsonNull() && !u.get("role").getAsString().trim().isEmpty()) {
            return u.get("role").getAsString().trim();
        }
        if (u.has("role_name") && !u.get("role_name").isJsonNull() && !u.get("role_name").getAsString().trim().isEmpty()) {
            return u.get("role_name").getAsString().trim();
        }
        return "MEMBER";
    }

    private void setupSearchAndFilters() {
        binding.etSearchUser.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                filterUsers(s.toString());
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });

        binding.chipGroupUserRoles.setOnCheckedChangeListener((group, checkedId) -> {
            if (checkedId == R.id.chipRolePresidents) {
                filterByRole("PRESIDENT");
            } else if (checkedId == R.id.chipRoleMembers) {
                filterByRole("MEMBER");
            } else if (checkedId == R.id.chipRoleAdmins) {
                filterByRole("ADMIN");
            } else {
                userAdapter.setItems(allUsers);
                binding.layoutEmptyUsers.setVisibility(allUsers.isEmpty() ? View.VISIBLE : View.GONE);
            }
        });
    }

    private void filterUsers(String query) {
        if (query.trim().isEmpty()) {
            userAdapter.setItems(allUsers);
            binding.layoutEmptyUsers.setVisibility(allUsers.isEmpty() ? View.VISIBLE : View.GONE);
            return;
        }
        String q = query.toLowerCase();
        List<JsonObject> filtered = new ArrayList<>();
        for (JsonObject u : allUsers) {
            String name = u.has("full_name") && !u.get("full_name").isJsonNull() ? u.get("full_name").getAsString().toLowerCase() : "";
            String phone = u.has("phone") && !u.get("phone").isJsonNull() ? u.get("phone").getAsString() : "";
            String email = u.has("email") && !u.get("email").isJsonNull() ? u.get("email").getAsString().toLowerCase() : "";
            String memNo = u.has("member_number") && !u.get("member_number").isJsonNull() ? u.get("member_number").getAsString().toLowerCase() : "";
            if (name.contains(q) || phone.contains(q) || email.contains(q) || memNo.contains(q)) {
                filtered.add(u);
            }
        }
        userAdapter.setItems(filtered);
        binding.layoutEmptyUsers.setVisibility(filtered.isEmpty() ? View.VISIBLE : View.GONE);
    }

    private void filterByRole(String role) {
        List<JsonObject> filtered = new ArrayList<>();
        for (JsonObject u : allUsers) {
            String r = getUserRole(u);
            if (role.equalsIgnoreCase(r)) {
                filtered.add(u);
            }
        }
        userAdapter.setItems(filtered);
        binding.layoutEmptyUsers.setVisibility(filtered.isEmpty() ? View.VISIBLE : View.GONE);
    }

    public void loadUsers() {
        binding.pbUsersLoading.setVisibility(View.VISIBLE);

        repository.loadPlatformUsers(new IkiminaRepository.RepositoryCallback<JsonArray>() {
            @Override
            public void onSuccess(JsonArray data) {
                if (!isAdded()) return;
                requireActivity().runOnUiThread(() -> {
                    binding.pbUsersLoading.setVisibility(View.GONE);
                    allUsers.clear();
                    int presCount = 0;
                    int memCount = 0;
                    int adminCount = 0;
                    for (JsonElement el : data) {
                        JsonObject obj = el.getAsJsonObject();
                        allUsers.add(obj);
                        String r = getUserRole(obj);
                        if ("PRESIDENT".equalsIgnoreCase(r)) presCount++;
                        else if ("ADMIN".equalsIgnoreCase(r)) adminCount++;
                        else memCount++;
                    }

                    binding.chipRoleAll.setText(getString(R.string.lbl_all_roles) + " (" + allUsers.size() + ")");
                    binding.chipRolePresidents.setText(getString(R.string.lbl_presidents) + " (" + presCount + ")");
                    binding.chipRoleMembers.setText(getString(R.string.nav_members) + " (" + memCount + ")");
                    binding.chipRoleAdmins.setText(getString(R.string.lbl_admins) + " (" + adminCount + ")");

                    // Re-apply currently selected filter
                    int checkedId = binding.chipGroupUserRoles.getCheckedChipId();
                    if (checkedId == R.id.chipRolePresidents) {
                        filterByRole("PRESIDENT");
                    } else if (checkedId == R.id.chipRoleMembers) {
                        filterByRole("MEMBER");
                    } else if (checkedId == R.id.chipRoleAdmins) {
                        filterByRole("ADMIN");
                    } else {
                        userAdapter.setItems(allUsers);
                        binding.layoutEmptyUsers.setVisibility(allUsers.isEmpty() ? View.VISIBLE : View.GONE);
                    }
                    binding.swipeRefreshAdminUsers.setRefreshing(false);
                });
            }

            @Override
            public void onError(String error) {
                if (!isAdded()) return;
                requireActivity().runOnUiThread(() -> {
                    binding.pbUsersLoading.setVisibility(View.GONE);
                    binding.swipeRefreshAdminUsers.setRefreshing(false);
                    Toast.makeText(requireContext(), "Error: " + error, Toast.LENGTH_SHORT).show();
                });
            }
        });
    }

    @Override
    public void onResume() {
        super.onResume();
        loadUsers();
    }
}
