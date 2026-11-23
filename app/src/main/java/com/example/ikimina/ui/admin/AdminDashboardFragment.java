package com.example.ikimina.ui.admin;

import com.example.ikimina.R;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.ikimina.data.local.entity.LocalCooperative;
import com.example.ikimina.data.repository.IkiminaRepository;
import com.example.ikimina.data.session.SecureSessionManager;
import com.example.ikimina.databinding.FragmentAdminDashboardBinding;
import com.example.ikimina.ui.adapter.CooperativeAdapter;
import com.example.ikimina.ui.auth.LoginActivity;
import com.example.ikimina.util.ImageLoaderHelper;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class AdminDashboardFragment extends Fragment {

    private FragmentAdminDashboardBinding binding;
    private IkiminaRepository repository;
    private SecureSessionManager sessionManager;
    private CooperativeAdapter cooperativeAdapter;
    private final NumberFormat currencyFormat = NumberFormat.getNumberInstance(Locale.US);

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentAdminDashboardBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        repository = IkiminaRepository.getInstance(requireContext());
        sessionManager = SecureSessionManager.getInstance(requireContext());

        setupHeader();
        setupRecyclerView();
        setupActionListeners();

        binding.swipeRefreshAdmin.setOnRefreshListener(() -> {
            loadDashboardData();
            Toast.makeText(requireContext(), "Refreshing Admin Dashboard...", Toast.LENGTH_SHORT).show();
        });

        loadDashboardData();
    }

    private void setupHeader() {
        String adminName = sessionManager.getUserName() != null ? sessionManager.getUserName() : "System Administrator";
        binding.tvAdminName.setText(adminName);

        if (binding.ivAdminAvatar != null) {
            ImageLoaderHelper.loadImage(sessionManager.getProfilePhoto(), binding.ivAdminAvatar, R.drawable.ic_member_avatar);
        }

        binding.ivNotificationBell.setOnClickListener(v -> {
            Intent intent = new Intent(requireContext(), com.example.ikimina.ui.common.NotificationsActivity.class);
            startActivity(intent);
        });
        if (binding.flNotificationContainer != null) {
            binding.flNotificationContainer.setOnClickListener(v -> {
                Intent intent = new Intent(requireContext(), com.example.ikimina.ui.common.NotificationsActivity.class);
                startActivity(intent);
            });
        }

        binding.btnAdminLogout.setOnClickListener(v -> {
            sessionManager.clearSession();
            Intent intent = new Intent(requireContext(), LoginActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
            requireActivity().finishAffinity();
        });
    }

    private void setupRecyclerView() {
        cooperativeAdapter = new CooperativeAdapter(requireContext(), coop -> {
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

        binding.rvAdminCooperatives.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvAdminCooperatives.setAdapter(cooperativeAdapter);
    }

    private void setupActionListeners() {
        binding.btnAddCooperative.setOnClickListener(v -> {
            Intent intent = new Intent(requireContext(), AdminAddCooperativeActivity.class);
            startActivity(intent);
        });

        binding.btnAddPresidentDirect.setOnClickListener(v -> {
            Intent intent = new Intent(requireContext(), AdminAddPresidentActivity.class);
            startActivity(intent);
        });

        binding.tvViewAllCooperatives.setOnClickListener(v -> {
            if (getActivity() instanceof AdminDashboardActivity) {
                ((AdminDashboardActivity) getActivity()).navigateToTab(1); // 1 = Cooperatives
            }
        });

        binding.btnQuickManageCoops.setOnClickListener(v -> {
            if (getActivity() instanceof AdminDashboardActivity) {
                ((AdminDashboardActivity) getActivity()).navigateToTab(1);
            }
        });

        binding.btnQuickManageUsers.setOnClickListener(v -> {
            if (getActivity() instanceof AdminDashboardActivity) {
                ((AdminDashboardActivity) getActivity()).navigateToTab(2); // 2 = Users
            }
        });

        binding.btnQuickManagePresidents.setOnClickListener(v -> {
            Intent intent = new Intent(requireContext(), AdminPresidentManagementActivity.class);
            startActivity(intent);
        });

        if (binding.btnQuickRegisterPresident != null) {
            binding.btnQuickRegisterPresident.setOnClickListener(v -> {
                Intent intent = new Intent(requireContext(), AdminAddPresidentActivity.class);
                startActivity(intent);
            });
        }

        binding.cardTotalCooperatives.setOnClickListener(v -> {
            if (getActivity() instanceof AdminDashboardActivity) {
                ((AdminDashboardActivity) getActivity()).navigateToTab(1);
            }
        });

        binding.cardTotalMembers.setOnClickListener(v -> {
            if (getActivity() instanceof AdminDashboardActivity) {
                ((AdminDashboardActivity) getActivity()).navigateToTab(2);
            }
        });

        binding.cardPlatformLiquidity.setOnClickListener(v -> {
            if (getActivity() instanceof AdminDashboardActivity) {
                ((AdminDashboardActivity) getActivity()).navigateToTab(3); // 3 = Reports
            }
        });

        if (binding.cardSystemHealthStatus != null) {
            binding.cardSystemHealthStatus.setOnClickListener(v -> {
                Intent intent = new Intent(requireContext(), AdminSystemHealthActivity.class);
                startActivity(intent);
            });
        }
    }

    public void loadDashboardData() {
        if (binding != null && binding.ivAdminAvatar != null && sessionManager != null) {
            ImageLoaderHelper.loadImage(sessionManager.getProfilePhoto(), binding.ivAdminAvatar, R.drawable.ic_member_avatar);
        }
        binding.pbAdminLoading.setVisibility(View.VISIBLE);

        repository.loadAdminDashboard(new IkiminaRepository.RepositoryCallback<JsonObject>() {
            @Override
            public void onSuccess(JsonObject data) {
                if (!isAdded()) return;
                requireActivity().runOnUiThread(() -> {
                    binding.pbAdminLoading.setVisibility(View.GONE);

                    JsonObject summary = data.has("summary") ? data.getAsJsonObject("summary") : data;
                    int totalCoops = summary.has("total_cooperatives") ? summary.get("total_cooperatives").getAsInt() : 0;
                    int totalMembers = summary.has("total_members") ? summary.get("total_members").getAsInt() : (summary.has("total_platform_members") ? summary.get("total_platform_members").getAsInt() : 0);
                    double totalSavings = summary.has("total_platform_savings") ? summary.get("total_platform_savings").getAsDouble() : (summary.has("total_savings") ? summary.get("total_savings").getAsDouble() : 0.0);
                    String health = summary.has("system_health") ? summary.get("system_health").getAsString() : "100% SECURE";

                    binding.tvTotalCooperativesCount.setText(String.valueOf(totalCoops));
                    binding.tvTotalSystemMembers.setText(String.valueOf(totalMembers));
                    binding.tvTotalPlatformSavings.setText(currencyFormat.format(totalSavings) + " RWF");
                    binding.tvSystemHealthStatus.setText(health);

                    updateNotificationBadge();

                    List<LocalCooperative> coopsList = new ArrayList<>();
                    if (data.has("cooperatives") && data.get("cooperatives").isJsonArray()) {
                        JsonArray arr = data.getAsJsonArray("cooperatives");
                        for (JsonElement el : arr) {
                            JsonObject c = el.getAsJsonObject();
                            coopsList.add(new LocalCooperative(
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

                    cooperativeAdapter.setItems(coopsList);
                    binding.tvEmptyCooperatives.setVisibility(coopsList.isEmpty() ? View.VISIBLE : View.GONE);
                    binding.swipeRefreshAdmin.setRefreshing(false);
                });
            }

            @Override
            public void onError(String error) {
                if (!isAdded()) return;
                requireActivity().runOnUiThread(() -> {
                    binding.pbAdminLoading.setVisibility(View.GONE);
                    binding.swipeRefreshAdmin.setRefreshing(false);
                    Toast.makeText(requireContext(), "Admin: " + error, Toast.LENGTH_SHORT).show();
                });
            }
        });
    }

    private void updateNotificationBadge() {
        long userId = sessionManager.getUserId() > 0 ? sessionManager.getUserId() : 1L;
        repository.loadMemberNotifications(userId, "ALL", new IkiminaRepository.RepositoryCallback<JsonObject>() {
            @Override
            public void onSuccess(JsonObject data) {
                if (!isAdded()) return;
                requireActivity().runOnUiThread(() -> {
                    int unread = data != null && data.has("unread_count") ? data.get("unread_count").getAsInt() : 0;
                    if (binding.tvNotificationBadge != null) {
                        if (unread > 0) {
                            binding.tvNotificationBadge.setVisibility(View.VISIBLE);
                            binding.tvNotificationBadge.setText(unread > 9 ? "9+" : String.valueOf(unread));
                        } else {
                            binding.tvNotificationBadge.setVisibility(View.GONE);
                        }
                    }
                });
            }

            @Override
            public void onError(String error) {}
        });
    }

    @Override
    public void onResume() {
        super.onResume();
        if (binding != null && binding.ivAdminAvatar != null && sessionManager != null) {
            ImageLoaderHelper.loadImage(sessionManager.getProfilePhoto(), binding.ivAdminAvatar, R.drawable.ic_member_avatar);
        }
        loadDashboardData();
    }
}
