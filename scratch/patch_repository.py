with open(r'C:\Users\ICT-LAB2\AndroidStudioProjects\IKIMINA\app\src\main\java\com\example\ikimina\data\repository\IkiminaRepository.java', 'r', encoding='utf-8') as f:
    content = f.read()

target = "    // =========================================================================\n    // 4. MEMBER OPERATIONS (MySQL + SQLite)"
if target not in content:
    target = "    // =========================================================================\r\n    // 4. MEMBER OPERATIONS (MySQL + SQLite)"

methods = """    public void approveContribution(long contribId, String comment, RepositoryCallback<String> callback) {
        Map<String, Object> body = new HashMap<>();
        body.put("contribution_id", contribId);
        body.put("comment", comment);

        getApiService().approveContribution(body).enqueue(new Callback<ApiResponse<JsonObject>>() {
            @Override
            public void onResponse(Call<ApiResponse<JsonObject>> call, Response<ApiResponse<JsonObject>> response) {
                if (response.isSuccessful() && response.body() != null && response.body().isSuccess()) {
                    callback.onSuccess(response.body().getMessage());
                } else {
                    callback.onError(response.body() != null ? response.body().getMessage() : "Contribution approval failed");
                }
            }

            @Override
            public void onFailure(Call<ApiResponse<JsonObject>> call, Throwable t) {
                callback.onError(t.getMessage() != null ? t.getMessage() : "Network error");
            }
        });
    }

    public void rejectContribution(long contribId, String comment, RepositoryCallback<String> callback) {
        Map<String, Object> body = new HashMap<>();
        body.put("contribution_id", contribId);
        body.put("comment", comment);

        getApiService().rejectContribution(body).enqueue(new Callback<ApiResponse<JsonObject>>() {
            @Override
            public void onResponse(Call<ApiResponse<JsonObject>> call, Response<ApiResponse<JsonObject>> response) {
                if (response.isSuccessful() && response.body() != null && response.body().isSuccess()) {
                    callback.onSuccess(response.body().getMessage());
                } else {
                    callback.onError(response.body() != null ? response.body().getMessage() : "Contribution rejection failed");
                }
            }

            @Override
            public void onFailure(Call<ApiResponse<JsonObject>> call, Throwable t) {
                callback.onError(t.getMessage() != null ? t.getMessage() : "Network error");
            }
        });
    }

    public void approveLoanRepayment(long repaymentId, String comment, RepositoryCallback<String> callback) {
        Map<String, Object> body = new HashMap<>();
        body.put("repayment_id", repaymentId);
        body.put("comment", comment);

        getApiService().approveLoanRepayment(body).enqueue(new Callback<ApiResponse<JsonObject>>() {
            @Override
            public void onResponse(Call<ApiResponse<JsonObject>> call, Response<ApiResponse<JsonObject>> response) {
                if (response.isSuccessful() && response.body() != null && response.body().isSuccess()) {
                    callback.onSuccess(response.body().getMessage());
                } else {
                    callback.onError(response.body() != null ? response.body().getMessage() : "Loan repayment approval failed");
                }
            }

            @Override
            public void onFailure(Call<ApiResponse<JsonObject>> call, Throwable t) {
                callback.onError(t.getMessage() != null ? t.getMessage() : "Network error");
            }
        });
    }

    public void rejectLoanRepayment(long repaymentId, String comment, RepositoryCallback<String> callback) {
        Map<String, Object> body = new HashMap<>();
        body.put("repayment_id", repaymentId);
        body.put("comment", comment);

        getApiService().rejectLoanRepayment(body).enqueue(new Callback<ApiResponse<JsonObject>>() {
            @Override
            public void onResponse(Call<ApiResponse<JsonObject>> call, Response<ApiResponse<JsonObject>> response) {
                if (response.isSuccessful() && response.body() != null && response.body().isSuccess()) {
                    callback.onSuccess(response.body().getMessage());
                } else {
                    callback.onError(response.body() != null ? response.body().getMessage() : "Loan repayment rejection failed");
                }
            }

            @Override
            public void onFailure(Call<ApiResponse<JsonObject>> call, Throwable t) {
                callback.onError(t.getMessage() != null ? t.getMessage() : "Network error");
            }
        });
    }

    public void getTransactionStatus(String reference, String type, Long id, RepositoryCallback<JsonObject> callback) {
        getApiService().getTransactionStatus(reference, type, id).enqueue(new Callback<ApiResponse<JsonObject>>() {
            @Override
            public void onResponse(Call<ApiResponse<JsonObject>> call, Response<ApiResponse<JsonObject>> response) {
                if (response.isSuccessful() && response.body() != null && response.body().isSuccess()) {
                    JsonObject data = response.body().getData();
                    if (data == null) {
                        data = new JsonObject();
                    }
                    if (!data.has("status") && response.body().getMessage() != null) {
                        data.addProperty("message", response.body().getMessage());
                    }
                    callback.onSuccess(data);
                } else {
                    String msg = response.body() != null ? response.body().getMessage() : "Failed to fetch status";
                    callback.onError(msg);
                }
            }

            @Override
            public void onFailure(Call<ApiResponse<JsonObject>> call, Throwable t) {
                callback.onError(t.getMessage() != null ? t.getMessage() : "Network error");
            }
        });
    }

    public void submitContributionDetailed(Map<String, Object> body, RepositoryCallback<JsonObject> callback) {
        SecureSessionManager session = SecureSessionManager.getInstance(context);
        long userId = body.containsKey("user_id") ? ((Number) body.get("user_id")).longValue() : session.getUserId();
        long coopId = body.containsKey("cooperative_id") ? ((Number) body.get("cooperative_id")).longValue() : (session.getCooperativeId() != null ? session.getCooperativeId() : 1L);
        double amount = body.containsKey("amount") ? ((Number) body.get("amount")).doubleValue() : 10000.0;
        String rawName = body.containsKey("member_name") && body.get("member_name") != null ? String.valueOf(body.get("member_name")) : session.getUserName();
        final String resolvedMemberName = (rawName == null || rawName.trim().isEmpty()) ? "Member" : rawName.trim();
        String rawNum = body.containsKey("member_number") && body.get("member_number") != null ? String.valueOf(body.get("member_number")) : session.getMemberNumber();
        final String resolvedMemberNum = (rawNum == null || rawNum.trim().isEmpty()) ? ("MEM-" + userId) : rawNum.trim();
        final String desc = body.containsKey("description") && body.get("description") != null ? String.valueOf(body.get("description")) : ("Savings Contribution - " + resolvedMemberName);

        body.put("user_id", userId);
        body.put("cooperative_id", coopId);
        body.put("member_name", resolvedMemberName);
        body.put("member_number", resolvedMemberNum);
        body.put("description", desc);

        getApiService().submitContribution(body).enqueue(new Callback<ApiResponse<JsonObject>>() {
            @Override
            public void onResponse(Call<ApiResponse<JsonObject>> call, Response<ApiResponse<JsonObject>> response) {
                if (response.isSuccessful() && response.body() != null && response.body().isSuccess()) {
                    JsonObject data = response.body().getData();
                    if (data == null) {
                        data = new JsonObject();
                        data.addProperty("status", "PENDING");
                    }
                    callback.onSuccess(data);
                } else {
                    String msg = response.body() != null ? response.body().getMessage() : "Contribution failed";
                    callback.onError(msg);
                }
            }

            @Override
            public void onFailure(Call<ApiResponse<JsonObject>> call, Throwable t) {
                callback.onError(t.getMessage() != null ? t.getMessage() : "Network failure");
            }
        });
    }

    public void submitLoanRepaymentDetailed(Map<String, Object> body, RepositoryCallback<JsonObject> callback) {
        SecureSessionManager session = SecureSessionManager.getInstance(context);
        long userId = body.containsKey("user_id") ? ((Number) body.get("user_id")).longValue() : session.getUserId();
        long coopId = body.containsKey("cooperative_id") ? ((Number) body.get("cooperative_id")).longValue() : (session.getCooperativeId() != null ? session.getCooperativeId() : 1L);
        double amount = body.containsKey("amount") ? ((Number) body.get("amount")).doubleValue() : 0.0;
        String rawName = body.containsKey("member_name") && body.get("member_name") != null ? String.valueOf(body.get("member_name")) : session.getUserName();
        final String resolvedMemberName = (rawName == null || rawName.trim().isEmpty()) ? "Member" : rawName.trim();
        String rawNum = body.containsKey("member_number") && body.get("member_number") != null ? String.valueOf(body.get("member_number")) : session.getMemberNumber();
        final String resolvedMemberNum = (rawNum == null || rawNum.trim().isEmpty()) ? ("MEM-" + userId) : rawNum.trim();

        body.put("user_id", userId);
        body.put("cooperative_id", coopId);
        body.put("member_name", resolvedMemberName);
        body.put("member_number", resolvedMemberNum);

        getApiService().submitLoanRepayment(body).enqueue(new Callback<ApiResponse<JsonObject>>() {
            @Override
            public void onResponse(Call<ApiResponse<JsonObject>> call, Response<ApiResponse<JsonObject>> response) {
                if (response.isSuccessful() && response.body() != null && response.body().isSuccess()) {
                    JsonObject data = response.body().getData();
                    if (data == null) {
                        data = new JsonObject();
                        data.addProperty("status", "PENDING");
                    }
                    callback.onSuccess(data);
                } else {
                    String msg = response.body() != null ? response.body().getMessage() : "Repayment failed";
                    callback.onError(msg);
                }
            }

            @Override
            public void onFailure(Call<ApiResponse<JsonObject>> call, Throwable t) {
                callback.onError(t.getMessage() != null ? t.getMessage() : "Network failure");
            }
        });
    }

"""

if target in content:
    content = content.replace(target, methods + target, 1)
    with open(r'C:\Users\ICT-LAB2\AndroidStudioProjects\IKIMINA\app\src\main\java\com\example\ikimina\data\repository\IkiminaRepository.java', 'w', encoding='utf-8') as f:
        f.write(content)
    print("Updated IkiminaRepository.java successfully!")
else:
    print("Target not found in IkiminaRepository.java!")
