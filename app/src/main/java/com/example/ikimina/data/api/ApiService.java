package com.example.ikimina.data.api;

import com.example.ikimina.data.model.ApiResponse;
import com.example.ikimina.data.model.AuthResponse;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import java.util.Map;

import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.GET;
import retrofit2.http.POST;
import retrofit2.http.Path;
import retrofit2.http.Query;

public interface ApiService {

    // --- Authentication ---
    @POST("api/auth/login")
    Call<ApiResponse<AuthResponse>> login(@Body Map<String, String> credentials);

    @POST("api/auth/google-login")
    Call<ApiResponse<AuthResponse>> googleLogin(@Body Map<String, Object> body);

    @POST("api/auth/forgot-password")
    Call<ApiResponse<JsonObject>> forgotPassword(@Body Map<String, Object> body);

    // --- Rwanda Cascading Locations ---
    @GET("api/locations/provinces")
    Call<ApiResponse<JsonArray>> getProvinces();

    @GET("api/locations/districts")
    Call<ApiResponse<JsonArray>> getDistricts(@Query("province_id") int provinceId);

    @GET("api/locations/sectors")
    Call<ApiResponse<JsonArray>> getSectors(@Query("district_id") int districtId);

    @GET("api/locations/cells")
    Call<ApiResponse<JsonArray>> getCells(@Query("sector_id") int sectorId);

    @GET("api/locations/villages")
    Call<ApiResponse<JsonArray>> getVillages(@Query("cell_id") int cellId);

    // --- Member Operations ---
    @GET("api/member/dashboard")
    Call<ApiResponse<JsonObject>> getMemberDashboard(@Query("user_id") long userId);

    @POST("api/member/contributions")
    Call<ApiResponse<JsonObject>> submitContribution(@Body Map<String, Object> body);

    @POST("api/member/withdrawals")
    Call<ApiResponse<JsonObject>> submitWithdrawal(@Body Map<String, Object> body);

    @POST("api/member/loans")
    Call<ApiResponse<JsonObject>> submitLoanApplication(@Body Map<String, Object> body);

    @POST("api/member/loans/repayment")
    Call<ApiResponse<JsonObject>> submitLoanRepayment(@Body Map<String, Object> body);

    // --- President Operations ---
    @GET("api/president/dashboard")
    Call<ApiResponse<JsonObject>> getPresidentDashboard(@Query("cooperative_id") long cooperativeId);

    @POST("api/president/loans/approve")
    Call<ApiResponse<JsonObject>> approveLoan(@Body Map<String, Object> body);

    @POST("api/president/loans/reject")
    Call<ApiResponse<JsonObject>> rejectLoan(@Body Map<String, Object> body);

    @POST("api/president/withdrawals/approve")
    Call<ApiResponse<JsonObject>> approveWithdrawal(@Body Map<String, Object> body);

    @POST("api/president/withdrawals/reject")
    Call<ApiResponse<JsonObject>> rejectWithdrawal(@Body Map<String, Object> body);

    @POST("api/president/contributions/approve")
    Call<ApiResponse<JsonObject>> approveContribution(@Body Map<String, Object> body);

    @POST("api/president/contributions/reject")
    Call<ApiResponse<JsonObject>> rejectContribution(@Body Map<String, Object> body);

    @POST("api/president/repayments/approve")
    Call<ApiResponse<JsonObject>> approveLoanRepayment(@Body Map<String, Object> body);

    @POST("api/president/repayments/reject")
    Call<ApiResponse<JsonObject>> rejectLoanRepayment(@Body Map<String, Object> body);

    @GET("api/transaction/status")
    Call<ApiResponse<JsonObject>> getTransactionStatus(
            @Query("reference") String reference,
            @Query("type") String type,
            @Query("id") Long id
    );

    @POST("api/president/members")
    Call<ApiResponse<JsonObject>> registerMember(@Body Map<String, Object> body);

    @GET("api/president/members")
    Call<ApiResponse<JsonArray>> getMembers(@Query("cooperative_id") long cooperativeId);

    @GET("api/president/reports")
    Call<ApiResponse<JsonObject>> getPresidentReports(@Query("cooperative_id") long cooperativeId);

    @GET("api/president/transactions")
    Call<ApiResponse<JsonArray>> getCooperativeTransactions(@Query("cooperative_id") long cooperativeId);

    @GET("api/member/statements")
    Call<ApiResponse<JsonObject>> getMemberStatements(@Query("user_id") long userId);

    // --- Admin Operations ---
    @GET("api/admin/dashboard")
    Call<ApiResponse<JsonObject>> getAdminDashboard();

    @POST("api/admin/cooperatives")
    Call<ApiResponse<JsonObject>> addCooperative(@Body Map<String, String> body);

    @POST("api/admin/cooperatives/status")
    Call<ApiResponse<JsonObject>> updateCooperativeStatus(@Body Map<String, Object> body);

    @GET("api/admin/users")
    Call<ApiResponse<JsonArray>> getPlatformUsers();

    @GET("api/admin/reports")
    Call<ApiResponse<JsonObject>> getAdminReports();

    @GET("api/admin/audit-logs")
    Call<ApiResponse<JsonArray>> getAdminAuditLogs();

    // --- Shared Auth / Profile Operations ---
    @POST("api/auth/change-password")
    Call<ApiResponse<JsonObject>> changePassword(@Body Map<String, Object> body);

    @GET("api/member/transactions")
    Call<ApiResponse<JsonObject>> getMemberTransactions(@Query("user_id") long userId, @Query("type") String type);

    @GET("api/member/loans")
    Call<ApiResponse<JsonObject>> getMemberLoans(@Query("user_id") long userId);

    @GET("api/member/notifications")
    Call<ApiResponse<JsonObject>> getMemberNotifications(@Query("user_id") long userId, @Query("category") String category);

    @POST("api/member/notifications/read")
    Call<ApiResponse<JsonObject>> markNotificationRead(@Body Map<String, Object> body);

    @GET("api/member/profile")
    Call<ApiResponse<JsonObject>> getMemberProfile(@Query("user_id") long userId);

    @POST("api/member/profile")
    Call<ApiResponse<JsonObject>> updateMemberProfile(@Body Map<String, Object> body);

    // --- President Detailed Navigation Endpoints ---
    @GET("api/president/approvals")
    Call<ApiResponse<JsonObject>> getPresidentApprovals(@Query("cooperative_id") long cooperativeId);

    @GET("api/president/policies")
    Call<ApiResponse<JsonObject>> getPresidentPolicies(@Query("cooperative_id") long cooperativeId);

    // --- Admin Detailed Navigation Endpoints ---
    @GET("api/admin/cooperatives")
    Call<ApiResponse<JsonObject>> getAdminCooperatives();

    @POST("api/admin/users/status")
    Call<ApiResponse<JsonObject>> updateAdminUserStatus(@Body Map<String, Object> body);

    @GET("api/admin/presidents")
    Call<ApiResponse<JsonObject>> getAdminPresidents();

    @POST("api/admin/presidents")
    Call<ApiResponse<JsonObject>> addPresident(@Body Map<String, Object> body);

    @POST("api/admin/presidents/assign")
    Call<ApiResponse<JsonObject>> assignPresident(@Body Map<String, Object> body);

    @GET("api/admin/cooperatives/president-history")
    Call<ApiResponse<JsonArray>> getCooperativePresidentHistory(@Query("cooperative_id") long cooperativeId);

    @POST("api/admin/presidents/reset-password")
    Call<ApiResponse<JsonObject>> resetPresidentPassword(@Body Map<String, Object> body);

    @POST("api/president/members/reset-password")
    Call<ApiResponse<JsonObject>> resetMemberPassword(@Body Map<String, Object> body);

    @POST("api/president/members/status")
    Call<ApiResponse<JsonObject>> updateMemberStatus(@Body Map<String, Object> body);

    // --- Master Platform Extended Endpoints ---
    @GET("api/admin/security")
    Call<ApiResponse<JsonObject>> getAdminSecurity();

    @GET("api/admin/system-health")
    Call<ApiResponse<JsonObject>> getAdminSystemHealth();

    @GET("api/admin/settings")
    Call<ApiResponse<JsonObject>> getAdminSettings();

    @POST("api/admin/settings")
    Call<ApiResponse<JsonObject>> updateAdminSettings(@Body Map<String, Object> body);

    @POST("api/admin/presidents/replace")
    Call<ApiResponse<JsonObject>> replacePresident(@Body Map<String, Object> body);

    @GET("api/president/loans/portfolio")
    Call<ApiResponse<JsonObject>> getPresidentLoanPortfolio(@Query("cooperative_id") long coopId);

    @GET("api/president/cooperative")
    Call<ApiResponse<JsonObject>> getPresidentCooperativeInfo(@Query("cooperative_id") long coopId);

    @GET("api/member/receipts")
    Call<ApiResponse<JsonArray>> getMemberReceipts(@Query("user_id") long userId);

    // --- Offline-to-Online Batch Synchronization ---
    @POST("api/sync/push")
    Call<ApiResponse<JsonObject>> syncPush(@Body Map<String, Object> body);

    // --- Contribution Periods & Penalties (President Controlled) ---
    @GET("api/contribution-periods")
    Call<ApiResponse<JsonArray>> getContributionPeriods(@Query("cooperative_id") long coopId);

    @GET("api/contribution-periods/active")
    Call<ApiResponse<JsonObject>> getActiveContributionPeriod(@Query("cooperative_id") long coopId, @Query("user_id") long userId);

    @POST("api/contribution-periods")
    Call<ApiResponse<JsonObject>> createContributionPeriod(@Body Map<String, Object> body);

    @POST("api/contribution-periods/{id}/update")
    Call<ApiResponse<JsonObject>> updateContributionPeriod(@Path("id") long periodId, @Body Map<String, Object> body);

    @POST("api/contribution-periods/{id}/open")
    Call<ApiResponse<JsonObject>> openContributionPeriod(@Path("id") long periodId, @Body Map<String, Object> body);

    @POST("api/contribution-periods/{id}/close")
    Call<ApiResponse<JsonObject>> closeContributionPeriod(@Path("id") long periodId, @Body Map<String, Object> body);

    @POST("api/contribution-periods/{id}/toggle-loans")
    Call<ApiResponse<JsonObject>> togglePeriodLoans(@Path("id") long periodId, @Body Map<String, Object> body);

    @GET("api/contribution-periods/{id}/progress")
    Call<ApiResponse<JsonObject>> getContributionPeriodProgress(@Path("id") long periodId);

    @GET("api/penalties")
    Call<ApiResponse<JsonArray>> getPenalties(@Query("user_id") long userId, @Query("cooperative_id") long coopId);

    @POST("api/late-contributions/request")
    Call<ApiResponse<JsonObject>> requestLateContribution(@Body Map<String, Object> body);

    @GET("api/late-contributions")
    Call<ApiResponse<JsonArray>> getLateContributions(@Query("cooperative_id") long coopId, @Query("user_id") long userId);

    @POST("api/late-contributions/{id}/review")
    Call<ApiResponse<JsonObject>> reviewLateContribution(@Path("id") long reqId, @Body Map<String, Object> body);

    @POST("api/late-contributions/{id}/pay")
    Call<ApiResponse<JsonObject>> payLateContribution(@Path("id") long reqId, @Body Map<String, Object> body);

    @GET("api/withdrawal-periods/active")
    Call<ApiResponse<JsonObject>> getActiveWithdrawalPeriod(@Query("cooperative_id") long coopId);

    @POST("api/users/{id}/photo")
    Call<ApiResponse<JsonObject>> uploadProfilePhoto(@Path("id") long userId, @Body Map<String, Object> body);

    // --- Edit, Trash, Restore & Activities Chart Operations ---
    @POST("api/admin/cooperatives/{id}/update")
    Call<ApiResponse<JsonObject>> updateCooperative(@Path("id") long coopId, @Body Map<String, Object> body);

    @POST("api/admin/users/{id}/update")
    Call<ApiResponse<JsonObject>> updateAdminUser(@Path("id") long userId, @Body Map<String, Object> body);

    @POST("api/admin/cooperatives/{id}/trash")
    Call<ApiResponse<JsonObject>> trashCooperative(@Path("id") long coopId);

    @POST("api/admin/cooperatives/{id}/restore")
    Call<ApiResponse<JsonObject>> restoreCooperative(@Path("id") long coopId);

    @POST("api/admin/users/{id}/trash")
    Call<ApiResponse<JsonObject>> trashUser(@Path("id") long userId);

    @POST("api/admin/users/{id}/restore")
    Call<ApiResponse<JsonObject>> restoreUser(@Path("id") long userId);

    @GET("api/admin/trash")
    Call<ApiResponse<JsonObject>> getTrash();

    @POST("api/contribution-periods/{id}/remind-member")
    Call<ApiResponse<JsonObject>> remindMemberToContribute(@Path("id") long periodId, @Body Map<String, Object> body);

    @GET("api/cooperatives/{id}/earnings-pool")
    Call<ApiResponse<JsonObject>> getCooperativeEarningsPool(@Path("id") long coopId);

    @POST("api/cooperatives/{id}/distribute-earnings")
    Call<ApiResponse<JsonObject>> distributeCooperativeEarnings(@Path("id") long coopId, @Body Map<String, Object> body);

    @GET("api/admin/system-activities-chart")
    Call<ApiResponse<JsonObject>> getAdminSystemActivitiesChart();

    @GET("api/president/activities-chart")
    Call<ApiResponse<JsonObject>> getPresidentActivitiesChart(@Query("cooperative_id") long coopId);
}
