package com.example.ikimina.ui.member;

import android.os.Bundle;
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
import com.example.ikimina.databinding.FragmentMemberNotificationsBinding;
import com.example.ikimina.ui.adapter.NotificationAdapter;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.util.ArrayList;
import java.util.List;

public class MemberNotificationsFragment extends Fragment {

    private FragmentMemberNotificationsBinding binding;
    private IkiminaRepository repository;
    private SecureSessionManager sessionManager;
    private NotificationAdapter notificationAdapter;
    private String currentCategory = "ALL";

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentMemberNotificationsBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        repository = IkiminaRepository.getInstance(requireContext());
        sessionManager = SecureSessionManager.getInstance(requireContext());

        setupRecyclerView();
        setupFilters();

        binding.btnMarkAllRead.setOnClickListener(v -> markAllAsRead());

        binding.swipeRefreshMemberNotifs.setOnRefreshListener(() -> {
            loadNotifications();
            Toast.makeText(requireContext(), "Refreshing notifications...", Toast.LENGTH_SHORT).show();
        });

        loadNotifications();
    }

    private void setupRecyclerView() {
        notificationAdapter = new NotificationAdapter(requireContext(), notif -> {
            long id = notif.has("id") ? notif.get("id").getAsLong() : 0;
            if (id > 0) {
                repository.markNotificationRead(sessionManager.getUserId(), id, new IkiminaRepository.RepositoryCallback<String>() {
                    @Override
                    public void onSuccess(String data) {
                        loadNotifications();
                    }

                    @Override
                    public void onError(String error) {}
                });
            }
        });

        binding.rvNotificationsList.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvNotificationsList.setAdapter(notificationAdapter);
    }

    private void setupFilters() {
        binding.chipGroupNotificationFilters.setOnCheckedChangeListener((group, checkedId) -> {
            if (checkedId == R.id.chipNotifContributions) {
                currentCategory = "CONTRIBUTION";
            } else if (checkedId == R.id.chipNotifLoans) {
                currentCategory = "APPROVAL";
            } else if (checkedId == R.id.chipNotifDividends) {
                currentCategory = "DIVIDEND";
            } else if (checkedId == R.id.chipNotifSecurity) {
                currentCategory = "SECURITY";
            } else {
                currentCategory = "ALL";
            }
            loadNotifications();
        });
    }

    public void loadNotifications() {
        long userId = sessionManager.getUserId();
        if (userId <= 0) return;

        binding.pbNotificationsLoading.setVisibility(View.VISIBLE);

        repository.loadMemberNotifications(userId, currentCategory, new IkiminaRepository.RepositoryCallback<JsonObject>() {
            @Override
            public void onSuccess(JsonObject data) {
                if (!isAdded()) return;
                requireActivity().runOnUiThread(() -> {
                    binding.pbNotificationsLoading.setVisibility(View.GONE);

                    int unread = data.has("unread_count") ? data.get("unread_count").getAsInt() : 0;
                    binding.tvUnreadSummary.setText(unread + " Unread Alerts & Financial Notices");

                    if (data.has("notifications") && data.get("notifications").isJsonArray()) {
                        JsonArray arr = data.getAsJsonArray("notifications");
                        List<JsonObject> list = new ArrayList<>();
                        for (JsonElement el : arr) {
                            list.add(el.getAsJsonObject());
                        }
                        notificationAdapter.setItems(list);
                        binding.layoutEmptyNotifications.setVisibility(list.isEmpty() ? View.VISIBLE : View.GONE);
                    }
                    binding.swipeRefreshMemberNotifs.setRefreshing(false);
                });
            }

            @Override
            public void onError(String error) {
                if (!isAdded()) return;
                requireActivity().runOnUiThread(() -> {
                    binding.pbNotificationsLoading.setVisibility(View.GONE);
                    binding.swipeRefreshMemberNotifs.setRefreshing(false);
                    Toast.makeText(requireContext(), "Error: " + error, Toast.LENGTH_SHORT).show();
                });
            }
        });
    }

    private void markAllAsRead() {
        long userId = sessionManager.getUserId();
        repository.markNotificationRead(userId, 0, new IkiminaRepository.RepositoryCallback<String>() {
            @Override
            public void onSuccess(String data) {
                if (!isAdded()) return;
                requireActivity().runOnUiThread(() -> {
                    Toast.makeText(requireContext(), "All notifications marked as read", Toast.LENGTH_SHORT).show();
                    loadNotifications();
                });
            }

            @Override
            public void onError(String error) {}
        });
    }

    @Override
    public void onResume() {
        super.onResume();
        loadNotifications();
    }
}
