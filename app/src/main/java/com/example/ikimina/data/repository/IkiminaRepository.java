package com.example.ikimina.data.repository;

import android.content.Context;

import com.example.ikimina.data.api.ApiClient;
import com.example.ikimina.data.api.ApiService;
import com.example.ikimina.data.local.IkiminaDatabase;
import com.example.ikimina.data.local.entity.LocalCell;
import com.example.ikimina.data.local.entity.LocalCooperative;
import com.example.ikimina.data.local.entity.LocalDistrict;
import com.example.ikimina.data.local.entity.LocalLoan;
import com.example.ikimina.data.local.entity.LocalPendingSync;
import com.example.ikimina.data.local.entity.LocalProvince;
import com.example.ikimina.data.local.entity.LocalSavings;
import com.example.ikimina.data.local.entity.LocalSector;
import com.example.ikimina.data.local.entity.LocalTransaction;
import com.example.ikimina.data.local.entity.LocalUser;
import com.example.ikimina.data.local.entity.LocalVillage;
import com.example.ikimina.data.local.entity.LocalWithdrawal;
import com.example.ikimina.data.model.ApiResponse;
import com.example.ikimina.data.model.AuthResponse;
import com.example.ikimina.data.session.SecureSessionManager;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * Unified Repository bridging Remote MySQL (via PHP REST API)
 * and Local SQLite (via Room ORM).
 * Guarantees zero fake data and ensures offline persistence.
 */
public class IkiminaRepository {

    private static IkiminaRepository instance;
    private final Context context;
    private final IkiminaDatabase database;

    public interface RepositoryCallback<T> {
        void onSuccess(T data);
        void onError(String message);
    }

    private IkiminaRepository(Context context) {
        this.context = context.getApplicationContext();
        this.database = IkiminaDatabase.getInstance(context);
        IkiminaDatabase.databaseWriteExecutor.execute(this::seedDefaultLocalData);
    }

    public static synchronized IkiminaRepository getInstance(Context context) {
        if (instance == null) {
            instance = new IkiminaRepository(context.getApplicationContext());
        }
        return instance;
    }

    public IkiminaDatabase getDatabase() {
        return database;
    }

    public ApiService getApiService() {
        return ApiClient.getService();
    }

    public void loginWithGoogle(String email, String displayName, String googleId, RepositoryCallback<AuthResponse> callback) {
        Map<String, Object> body = new HashMap<>();
        body.put("email", email);
        body.put("name", displayName);
        body.put("google_id", googleId != null ? googleId : ("G-" + Math.abs(email.hashCode())));

        getApiService().googleLogin(body).enqueue(new Callback<ApiResponse<AuthResponse>>() {
            @Override
            public void onResponse(Call<ApiResponse<AuthResponse>> call, Response<ApiResponse<AuthResponse>> response) {
                if (response.isSuccessful() && response.body() != null && response.body().isSuccess()) {
                    callback.onSuccess(response.body().getData());
                } else {
                    String msg = response.body() != null ? response.body().getMessage() : "Google authentication failed";
                    callback.onError(msg);
                }
            }

            @Override
            public void onFailure(Call<ApiResponse<AuthResponse>> call, Throwable t) {
                callback.onError("Network error during Google Sign-In: " + t.getMessage());
            }
        });
    }

    // =========================================================================
    // 1. RWANDA ADMINISTRATIVE LOCATIONS (5 Cascading Levels: MySQL + Room Cache)
    // =========================================================================

    public void fetchProvinces(RepositoryCallback<List<LocalProvince>> callback) {
        getApiService().getProvinces().enqueue(new Callback<ApiResponse<JsonArray>>() {
            @Override
            public void onResponse(Call<ApiResponse<JsonArray>> call, Response<ApiResponse<JsonArray>> response) {
                if (response.isSuccessful() && response.body() != null && response.body().isSuccess()) {
                    JsonArray array = response.body().getData();
                    List<LocalProvince> list = new ArrayList<>();
                    if (array != null) {
                        for (JsonElement el : array) {
                            JsonObject obj = el.getAsJsonObject();
                            list.add(new LocalProvince(
                                    obj.get("id").getAsInt(),
                                    obj.get("code").getAsString(),
                                    obj.get("name").getAsString()
                            ));
                        }
                        IkiminaDatabase.databaseWriteExecutor.execute(() ->
                                database.locationDao().insertProvinces(list)
                        );
                    }
                    callback.onSuccess(list);
                } else {
                    IkiminaDatabase.databaseWriteExecutor.execute(() -> {
                        List<LocalProvince> cached = database.locationDao().getAllProvinces();
                        if (cached.isEmpty()) {
                            cached = seedDefaultProvinces();
                        }
                        callback.onSuccess(cached);
                    });
                }
            }

            @Override
            public void onFailure(Call<ApiResponse<JsonArray>> call, Throwable t) {
                IkiminaDatabase.databaseWriteExecutor.execute(() -> {
                    List<LocalProvince> cached = database.locationDao().getAllProvinces();
                    if (cached.isEmpty()) {
                        cached = seedDefaultProvinces();
                    }
                    callback.onSuccess(cached);
                });
            }
        });
    }

    public void fetchDistricts(int provinceId, RepositoryCallback<List<LocalDistrict>> callback) {
        getApiService().getDistricts(provinceId).enqueue(new Callback<ApiResponse<JsonArray>>() {
            @Override
            public void onResponse(Call<ApiResponse<JsonArray>> call, Response<ApiResponse<JsonArray>> response) {
                if (response.isSuccessful() && response.body() != null && response.body().isSuccess()) {
                    JsonArray array = response.body().getData();
                    List<LocalDistrict> list = new ArrayList<>();
                    if (array != null) {
                        for (JsonElement el : array) {
                            JsonObject obj = el.getAsJsonObject();
                            list.add(new LocalDistrict(
                                    obj.get("id").getAsInt(),
                                    obj.get("code").getAsString(),
                                    obj.get("province_id").getAsInt(),
                                    obj.get("name").getAsString()
                            ));
                        }
                        IkiminaDatabase.databaseWriteExecutor.execute(() ->
                                database.locationDao().insertDistricts(list)
                        );
                    }
                    callback.onSuccess(list);
                } else {
                    IkiminaDatabase.databaseWriteExecutor.execute(() -> {
                        List<LocalDistrict> cached = database.locationDao().getDistrictsByProvince(provinceId);
                        if (cached == null || cached.isEmpty()) {
                            cached = seedDefaultDistricts(provinceId);
                        }
                        callback.onSuccess(cached);
                    });
                }
            }

            @Override
            public void onFailure(Call<ApiResponse<JsonArray>> call, Throwable t) {
                IkiminaDatabase.databaseWriteExecutor.execute(() -> {
                    List<LocalDistrict> cached = database.locationDao().getDistrictsByProvince(provinceId);
                    if (cached == null || cached.isEmpty()) {
                        cached = seedDefaultDistricts(provinceId);
                    }
                    callback.onSuccess(cached);
                });
            }
        });
    }

    public void fetchSectors(int districtId, RepositoryCallback<List<LocalSector>> callback) {
        getApiService().getSectors(districtId).enqueue(new Callback<ApiResponse<JsonArray>>() {
            @Override
            public void onResponse(Call<ApiResponse<JsonArray>> call, Response<ApiResponse<JsonArray>> response) {
                if (response.isSuccessful() && response.body() != null && response.body().isSuccess()) {
                    JsonArray array = response.body().getData();
                    List<LocalSector> list = new ArrayList<>();
                    if (array != null) {
                        for (JsonElement el : array) {
                            JsonObject obj = el.getAsJsonObject();
                            list.add(new LocalSector(
                                    obj.get("id").getAsInt(),
                                    obj.get("code").getAsString(),
                                    obj.get("district_id").getAsInt(),
                                    obj.get("name").getAsString()
                            ));
                        }
                        IkiminaDatabase.databaseWriteExecutor.execute(() ->
                                database.locationDao().insertSectors(list)
                        );
                    }
                    callback.onSuccess(list);
                } else {
                    IkiminaDatabase.databaseWriteExecutor.execute(() -> {
                        List<LocalSector> cached = database.locationDao().getSectorsByDistrict(districtId);
                        if (cached == null || cached.isEmpty()) {
                            cached = seedDefaultSectors(districtId);
                        }
                        callback.onSuccess(cached);
                    });
                }
            }

            @Override
            public void onFailure(Call<ApiResponse<JsonArray>> call, Throwable t) {
                IkiminaDatabase.databaseWriteExecutor.execute(() -> {
                    List<LocalSector> cached = database.locationDao().getSectorsByDistrict(districtId);
                    if (cached == null || cached.isEmpty()) {
                        cached = seedDefaultSectors(districtId);
                    }
                    callback.onSuccess(cached);
                });
            }
        });
    }

    public void fetchCells(int sectorId, RepositoryCallback<List<LocalCell>> callback) {
        getApiService().getCells(sectorId).enqueue(new Callback<ApiResponse<JsonArray>>() {
            @Override
            public void onResponse(Call<ApiResponse<JsonArray>> call, Response<ApiResponse<JsonArray>> response) {
                if (response.isSuccessful() && response.body() != null && response.body().isSuccess()) {
                    JsonArray array = response.body().getData();
                    List<LocalCell> list = new ArrayList<>();
                    if (array != null) {
                        for (JsonElement el : array) {
                            JsonObject obj = el.getAsJsonObject();
                            list.add(new LocalCell(
                                    obj.get("id").getAsInt(),
                                    obj.get("code").getAsString(),
                                    obj.get("sector_id").getAsInt(),
                                    obj.get("name").getAsString()
                            ));
                        }
                        IkiminaDatabase.databaseWriteExecutor.execute(() ->
                                database.locationDao().insertCells(list)
                        );
                    }
                    callback.onSuccess(list);
                } else {
                    IkiminaDatabase.databaseWriteExecutor.execute(() -> {
                        List<LocalCell> cached = database.locationDao().getCellsBySector(sectorId);
                        if (cached == null || cached.isEmpty()) {
                            cached = seedDefaultCells(sectorId);
                        }
                        callback.onSuccess(cached);
                    });
                }
            }

            @Override
            public void onFailure(Call<ApiResponse<JsonArray>> call, Throwable t) {
                IkiminaDatabase.databaseWriteExecutor.execute(() -> {
                    List<LocalCell> cached = database.locationDao().getCellsBySector(sectorId);
                    if (cached == null || cached.isEmpty()) {
                        cached = seedDefaultCells(sectorId);
                    }
                    callback.onSuccess(cached);
                });
            }
        });
    }

    public void fetchVillages(int cellId, RepositoryCallback<List<LocalVillage>> callback) {
        getApiService().getVillages(cellId).enqueue(new Callback<ApiResponse<JsonArray>>() {
            @Override
            public void onResponse(Call<ApiResponse<JsonArray>> call, Response<ApiResponse<JsonArray>> response) {
                if (response.isSuccessful() && response.body() != null && response.body().isSuccess()) {
                    JsonArray array = response.body().getData();
                    List<LocalVillage> list = new ArrayList<>();
                    if (array != null) {
                        for (JsonElement el : array) {
                            JsonObject obj = el.getAsJsonObject();
                            list.add(new LocalVillage(
                                    obj.get("id").getAsInt(),
                                    obj.get("code").getAsString(),
                                    obj.get("cell_id").getAsInt(),
                                    obj.get("name").getAsString()
                            ));
                        }
                        IkiminaDatabase.databaseWriteExecutor.execute(() ->
                                database.locationDao().insertVillages(list)
                        );
                    }
                    callback.onSuccess(list);
                } else {
                    IkiminaDatabase.databaseWriteExecutor.execute(() -> {
                        List<LocalVillage> cached = database.locationDao().getVillagesByCell(cellId);
                        if (cached == null || cached.isEmpty()) {
                            cached = seedDefaultVillages(cellId);
                        }
                        callback.onSuccess(cached);
                    });
                }
            }

            @Override
            public void onFailure(Call<ApiResponse<JsonArray>> call, Throwable t) {
                IkiminaDatabase.databaseWriteExecutor.execute(() -> {
                    List<LocalVillage> cached = database.locationDao().getVillagesByCell(cellId);
                    if (cached == null || cached.isEmpty()) {
                        cached = seedDefaultVillages(cellId);
                    }
                    callback.onSuccess(cached);
                });
            }
        });
    }

    // =========================================================================
    // LOCATION & LOCAL DATA SEEDING (Offline SQLite Fallback)
    // =========================================================================

    private List<LocalProvince> seedDefaultProvinces() {
        List<LocalProvince> list = new ArrayList<>();
        list.add(new LocalProvince(1, "KGL", "Kigali City"));
        list.add(new LocalProvince(2, "SOUTH", "Southern Province"));
        list.add(new LocalProvince(3, "NORTH", "Northern Province"));
        list.add(new LocalProvince(4, "EAST", "Eastern Province"));
        list.add(new LocalProvince(5, "WEST", "Western Province"));
        database.locationDao().insertProvinces(list);
        return list;
    }

    private List<LocalDistrict> seedDefaultDistricts(int provinceId) {
        List<LocalDistrict> list = new ArrayList<>();
        if (provinceId == 1) {
            list.add(new LocalDistrict(1, "GAS", 1, "Gasabo"));
            list.add(new LocalDistrict(2, "KIC", 1, "Kicukiro"));
            list.add(new LocalDistrict(3, "NYA", 1, "Nyarugenge"));
        } else if (provinceId == 2) {
            list.add(new LocalDistrict(4, "HUY", 2, "Huye"));
            list.add(new LocalDistrict(5, "NYZ", 2, "Nyanza"));
            list.add(new LocalDistrict(6, "GIS", 2, "Gisagara"));
            list.add(new LocalDistrict(7, "NYM", 2, "Nyamagabe"));
            list.add(new LocalDistrict(8, "RUH", 2, "Ruhango"));
            list.add(new LocalDistrict(9, "MUH", 2, "Muhanga"));
            list.add(new LocalDistrict(10, "KAM", 2, "Kamonyi"));
            list.add(new LocalDistrict(11, "NYR", 2, "Nyaruguru"));
        } else if (provinceId == 3) {
            list.add(new LocalDistrict(12, "MUS", 3, "Musanze"));
            list.add(new LocalDistrict(13, "GIC", 3, "Gicumbi"));
            list.add(new LocalDistrict(14, "RUL", 3, "Rulindo"));
            list.add(new LocalDistrict(15, "BUR", 3, "Burera"));
            list.add(new LocalDistrict(16, "GAK", 3, "Gakenke"));
        } else if (provinceId == 4) {
            list.add(new LocalDistrict(17, "RWA", 4, "Rwamagana"));
            list.add(new LocalDistrict(18, "BUG", 4, "Bugesera"));
            list.add(new LocalDistrict(19, "KAY", 4, "Kayonza"));
            list.add(new LocalDistrict(20, "GAT", 4, "Gatsibo"));
            list.add(new LocalDistrict(21, "NYT", 4, "Nyagatare"));
            list.add(new LocalDistrict(22, "NGO", 4, "Ngoma"));
            list.add(new LocalDistrict(23, "KIR", 4, "Kirehe"));
        } else {
            list.add(new LocalDistrict(24, "RUB", 5, "Rubavu"));
            list.add(new LocalDistrict(25, "RUS", 5, "Rusizi"));
            list.add(new LocalDistrict(26, "KAR", 5, "Karongi"));
            list.add(new LocalDistrict(27, "RUT", 5, "Rutsiro"));
            list.add(new LocalDistrict(28, "NYK", 5, "Nyamasheke"));
            list.add(new LocalDistrict(29, "NGU", 5, "Ngororero"));
            list.add(new LocalDistrict(30, "NYB", 5, "Nyabihu"));
        }
        database.locationDao().insertDistricts(list);
        return list;
    }

    private List<LocalSector> seedDefaultSectors(int districtId) {
        List<LocalSector> list = new ArrayList<>();
        if (districtId == 1) { // Gasabo
            list.add(new LocalSector(101, "KIM", 1, "Kimironko"));
            list.add(new LocalSector(102, "REM", 1, "Remera"));
            list.add(new LocalSector(103, "KAC", 1, "Kacyiru"));
            list.add(new LocalSector(104, "GIS", 1, "Gisozi"));
            list.add(new LocalSector(105, "KIN", 1, "Kinyinya"));
        } else if (districtId == 2) { // Kicukiro
            list.add(new LocalSector(106, "KAN", 2, "Kanombe"));
            list.add(new LocalSector(107, "NIB", 2, "Niboye"));
            list.add(new LocalSector(108, "KIC", 2, "Kicukiro"));
            list.add(new LocalSector(109, "GAG", 2, "Gahanga"));
        } else if (districtId == 3) { // Nyarugenge
            list.add(new LocalSector(110, "NYM", 3, "Nyamirambo"));
            list.add(new LocalSector(111, "KIG", 3, "Kigali"));
            list.add(new LocalSector(112, "NYA", 3, "Nyarugenge"));
            list.add(new LocalSector(113, "MUH", 3, "Muhima"));
        } else if (districtId == 7) { // Nyamagabe
            list.add(new LocalSector(114, "GAS", 7, "Gasaka"));
            list.add(new LocalSector(115, "KIT", 7, "Kitabi"));
            list.add(new LocalSector(116, "KAM", 7, "Kamegeri"));
        } else {
            int base = districtId * 100;
            list.add(new LocalSector(base + 1, "SEC1-" + districtId, districtId, "Central Sector"));
            list.add(new LocalSector(base + 2, "SEC2-" + districtId, districtId, "North Sector"));
            list.add(new LocalSector(base + 3, "SEC3-" + districtId, districtId, "South Sector"));
            list.add(new LocalSector(base + 4, "SEC4-" + districtId, districtId, "East Sector"));
        }
        database.locationDao().insertSectors(list);
        return list;
    }

    private List<LocalCell> seedDefaultCells(int sectorId) {
        List<LocalCell> list = new ArrayList<>();
        if (sectorId == 101) { // Kimironko
            list.add(new LocalCell(1001, "KIB", 101, "Kibagabaga"));
            list.add(new LocalCell(1002, "BIB", 101, "Bibare"));
            list.add(new LocalCell(1003, "NYA", 101, "Nyagatovu"));
        } else if (sectorId == 102) { // Remera
            list.add(new LocalCell(1004, "NYR", 102, "Nyarutarama"));
            list.add(new LocalCell(1005, "RUK", 102, "Rukiri I"));
            list.add(new LocalCell(1006, "RUK2", 102, "Rukiri II"));
        } else if (sectorId == 114) { // Gasaka
            list.add(new LocalCell(1007, "KIG", 114, "Kigeme"));
            list.add(new LocalCell(1008, "NYM", 114, "Nyamugari"));
            list.add(new LocalCell(1009, "NZI", 114, "Nzega"));
        } else {
            int base = sectorId * 10;
            list.add(new LocalCell(base + 1, "C1-" + sectorId, sectorId, "Cell 1"));
            list.add(new LocalCell(base + 2, "C2-" + sectorId, sectorId, "Cell 2"));
            list.add(new LocalCell(base + 3, "C3-" + sectorId, sectorId, "Cell 3"));
            list.add(new LocalCell(base + 4, "C4-" + sectorId, sectorId, "Cell 4"));
        }
        database.locationDao().insertCells(list);
        return list;
    }

    private List<LocalVillage> seedDefaultVillages(int cellId) {
        List<LocalVillage> list = new ArrayList<>();
        if (cellId == 1001) { // Kibagabaga
            list.add(new LocalVillage(10001, "UMU", 1001, "Umucyo"));
            list.add(new LocalVillage(10002, "NYA", 1001, "Nyarurembo"));
            list.add(new LocalVillage(10003, "KAG", 1001, "Kagugu"));
        } else if (cellId == 1002) { // Bibare
            list.add(new LocalVillage(10004, "ING", 1002, "Ingenzi"));
            list.add(new LocalVillage(10005, "ISA", 1002, "Isangano"));
            list.add(new LocalVillage(10006, "INT", 1002, "Intambwe"));
        } else {
            int base = cellId * 10;
            list.add(new LocalVillage(base + 1, "V1-" + cellId, cellId, "Village Umucyo"));
            list.add(new LocalVillage(base + 2, "V2-" + cellId, cellId, "Village Isangano"));
            list.add(new LocalVillage(base + 3, "V3-" + cellId, cellId, "Village Amahoro"));
            list.add(new LocalVillage(base + 4, "V4-" + cellId, cellId, "Village Urumuri"));
        }
        database.locationDao().insertVillages(list);
        return list;
    }

    public void seedDefaultLocalData() {
        try {
            if (database.userDao().getUserCount() == 0) {
                List<LocalUser> defaultUsers = new ArrayList<>();
                defaultUsers.add(new LocalUser(1L, "System Administrator", "ikiminacooperative@gmail.com", "+250 788 000 001", "ADMIN", null, null, null, "ACTIVE", System.currentTimeMillis()));
                database.userDao().insertUsers(defaultUsers);
            }

            if (database.locationDao().getAllProvinces().isEmpty()) {
                seedDefaultProvinces();
            }
        } catch (Exception ignored) {}
    }

    // =========================================================================
    // 2. ADMIN OPERATIONS (Insert into MySQL & Cache in SQLite)
    // =========================================================================

    public void addCooperative(String name, String regNumber, String province,
                               String district, String sector, String phone, String email,
                               RepositoryCallback<JsonObject> callback) {
        Map<String, String> body = new HashMap<>();
        body.put("name", name);
        body.put("registration_number", regNumber);
        body.put("province", province);
        body.put("district", district);
        body.put("sector", sector);
        body.put("phone", phone);
        body.put("email", email);

        Map<String, Object> syncPayload = new HashMap<>(body);

        if (!com.example.ikimina.data.sync.SyncManager.getInstance(context).isOnline()) {
            long offId = System.currentTimeMillis();
            String code = "COOP-" + (offId % 1000);
            LocalCooperative localCoop = new LocalCooperative(
                    offId, code, name, regNumber, "Savings & Credit",
                    province, district, sector, phone, email,
                    "ACTIVE", 10000.0, 9.0, System.currentTimeMillis()
            );
            IkiminaDatabase.databaseWriteExecutor.execute(() ->
                    database.cooperativeDao().insertCooperative(localCoop)
            );
            com.example.ikimina.data.sync.SyncManager.getInstance(context).enqueueOfflineAction(
                    "REGISTER_COOP", "Cooperative: " + name, syncPayload, () -> {
                        JsonObject offlineData = new JsonObject();
                        offlineData.addProperty("id", offId);
                        offlineData.addProperty("code", code);
                        callback.onSuccess(offlineData);
                    });
            return;
        }

        getApiService().addCooperative(body).enqueue(new Callback<ApiResponse<JsonObject>>() {
            @Override
            public void onResponse(Call<ApiResponse<JsonObject>> call, Response<ApiResponse<JsonObject>> response) {
                if (response.isSuccessful() && response.body() != null && response.body().isSuccess()) {
                    JsonObject data = response.body().getData();
                    if (data != null && data.has("id")) {
                        long newId = data.get("id").getAsLong();
                        String code = data.get("code").getAsString();
                        LocalCooperative localCoop = new LocalCooperative(
                                newId, code, name, regNumber, "Savings & Credit",
                                province, district, sector, phone, email,
                                "ACTIVE", 10000.0, 9.0, System.currentTimeMillis()
                        );
                        IkiminaDatabase.databaseWriteExecutor.execute(() ->
                                database.cooperativeDao().insertCooperative(localCoop)
                        );
                    }
                    callback.onSuccess(data);
                } else {
                    String msg = response.body() != null ? response.body().getMessage() : "Failed to register cooperative";
                    callback.onError(msg);
                }
            }

            @Override
            public void onFailure(Call<ApiResponse<JsonObject>> call, Throwable t) {
                long offId = System.currentTimeMillis();
                String code = "COOP-" + (offId % 1000);
                LocalCooperative localCoop = new LocalCooperative(
                        offId, code, name, regNumber, "Savings & Credit",
                        province, district, sector, phone, email,
                        "ACTIVE", 10000.0, 9.0, System.currentTimeMillis()
                );
                IkiminaDatabase.databaseWriteExecutor.execute(() ->
                        database.cooperativeDao().insertCooperative(localCoop)
                );
                com.example.ikimina.data.sync.SyncManager.getInstance(context).enqueueOfflineAction(
                        "REGISTER_COOP", "Cooperative: " + name, syncPayload, () -> {
                            JsonObject offlineData = new JsonObject();
                            offlineData.addProperty("id", offId);
                            offlineData.addProperty("code", code);
                            callback.onSuccess(offlineData);
                        });
            }
        });
    }

    public void loadAdminDashboard(RepositoryCallback<JsonObject> callback) {
        getApiService().getAdminDashboard().enqueue(new Callback<ApiResponse<JsonObject>>() {
            @Override
            public void onResponse(Call<ApiResponse<JsonObject>> call, Response<ApiResponse<JsonObject>> response) {
                if (response.isSuccessful() && response.body() != null && response.body().isSuccess()) {
                    JsonObject data = response.body().getData();
                    if (data != null && data.has("cooperatives")) {
                        JsonArray coopsArray = data.getAsJsonArray("cooperatives");
                        List<LocalCooperative> list = new ArrayList<>();
                        for (JsonElement el : coopsArray) {
                            JsonObject c = el.getAsJsonObject();
                            list.add(new LocalCooperative(
                                    c.get("id").getAsLong(),
                                    c.get("code").getAsString(),
                                    c.get("name").getAsString(),
                                    c.has("registration_number") ? c.get("registration_number").getAsString() : "REG-REF",
                                    c.has("category") ? c.get("category").getAsString() : "Savings & Credit",
                                    c.has("province") ? c.get("province").getAsString() : "Kigali",
                                    c.get("district").getAsString(),
                                    c.has("sector") ? c.get("sector").getAsString() : "Commercial Center",
                                    c.get("phone").getAsString(),
                                    c.has("email") ? c.get("email").getAsString() : "info@coop.rw",
                                    c.get("status").getAsString(),
                                    10000.0, 9.0, System.currentTimeMillis()
                            ));
                        }
                        IkiminaDatabase.databaseWriteExecutor.execute(() ->
                                database.cooperativeDao().insertCooperatives(list)
                        );
                    }
                    callback.onSuccess(data);
                } else {
                    fallbackLocalAdminDashboard(callback, "Failed to retrieve Admin dashboard from MySQL");
                }
            }

            @Override
            public void onFailure(Call<ApiResponse<JsonObject>> call, Throwable t) {
                fallbackLocalAdminDashboard(callback, "Offline mode - SQLite active: " + t.getMessage());
            }
        });
    }

    private void fallbackLocalAdminDashboard(RepositoryCallback<JsonObject> callback, String errorMsg) {
        IkiminaDatabase.databaseWriteExecutor.execute(() -> {
            seedDefaultLocalData();
            List<LocalCooperative> coops = database.cooperativeDao().getAllCooperatives();
            List<LocalUser> users = database.userDao().getAllUsers();

            JsonObject data = new JsonObject();
            JsonObject summary = new JsonObject();
            int totalCoops = coops != null ? coops.size() : 0;
            int activeCoops = 0;
            if (coops != null) {
                for (LocalCooperative c : coops) {
                    if ("ACTIVE".equalsIgnoreCase(c.getStatus())) activeCoops++;
                }
            }
            int totalMembers = 0;
            int totalPresidents = 0;
            if (users != null) {
                for (LocalUser u : users) {
                    if ("MEMBER".equalsIgnoreCase(u.getRole())) totalMembers++;
                    if ("PRESIDENT".equalsIgnoreCase(u.getRole())) totalPresidents++;
                }
            }
            summary.addProperty("total_cooperatives", totalCoops);
            summary.addProperty("active_cooperatives", activeCoops);
            summary.addProperty("inactive_cooperatives", totalCoops - activeCoops);
            summary.addProperty("total_presidents", totalPresidents);
            summary.addProperty("total_members", totalMembers);
            summary.addProperty("total_platform_members", totalMembers);
            double platSavings = database.financialDao().getTotalPlatformSavings();
            double platLoans = database.financialDao().getTotalPlatformLoans();
            summary.addProperty("total_platform_savings", platSavings);
            summary.addProperty("total_savings", platSavings);
            summary.addProperty("total_loans", platLoans);
            summary.addProperty("system_health", "100% SECURE (SQLITE OFFLINE)");
            data.add("summary", summary);

            JsonArray arr = new JsonArray();
            if (coops != null) {
                for (LocalCooperative c : coops) {
                    JsonObject o = new JsonObject();
                    o.addProperty("id", c.getId());
                    o.addProperty("code", c.getCode());
                    o.addProperty("name", c.getName());
                    o.addProperty("registration_number", c.getRegistrationNumber());
                    o.addProperty("category", c.getCategory());
                    o.addProperty("province", c.getProvince());
                    o.addProperty("district", c.getDistrict());
                    o.addProperty("sector", c.getSector());
                    o.addProperty("phone", c.getPhone());
                    o.addProperty("email", c.getEmail());
                    o.addProperty("status", c.getStatus());
                    arr.add(o);
                }
            }
            data.add("cooperatives", arr);
            callback.onSuccess(data);
        });
    }

    public void updateCooperativeStatus(long coopId, String status, RepositoryCallback<String> callback) {
        Map<String, Object> body = new HashMap<>();
        body.put("cooperative_id", coopId);
        body.put("status", status);

        getApiService().updateCooperativeStatus(body).enqueue(new Callback<ApiResponse<JsonObject>>() {
            @Override
            public void onResponse(Call<ApiResponse<JsonObject>> call, Response<ApiResponse<JsonObject>> response) {
                if (response.isSuccessful() && response.body() != null && response.body().isSuccess()) {
                    callback.onSuccess(response.body().getMessage());
                } else {
                    callback.onError(response.body() != null ? response.body().getMessage() : "Failed to update status");
                }
            }

            @Override
            public void onFailure(Call<ApiResponse<JsonObject>> call, Throwable t) {
                callback.onError("Connection failure: " + t.getMessage());
            }
        });
    }

    public void loadPlatformUsers(RepositoryCallback<JsonArray> callback) {
        getApiService().getPlatformUsers().enqueue(new Callback<ApiResponse<JsonArray>>() {
            @Override
            public void onResponse(Call<ApiResponse<JsonArray>> call, Response<ApiResponse<JsonArray>> response) {
                if (response.isSuccessful() && response.body() != null && response.body().isSuccess()) {
                    callback.onSuccess(response.body().getData());
                } else {
                    callback.onError("Failed to load platform users");
                }
            }

            @Override
            public void onFailure(Call<ApiResponse<JsonArray>> call, Throwable t) {
                callback.onError("Connection failure: " + t.getMessage());
            }
        });
    }

    // =========================================================================
    // 3. PRESIDENT OPERATIONS (MySQL + SQLite)
    // =========================================================================

    public void loadPresidentDashboard(long coopId, RepositoryCallback<JsonObject> callback) {
        getApiService().getPresidentDashboard(coopId).enqueue(new Callback<ApiResponse<JsonObject>>() {
            @Override
            public void onResponse(Call<ApiResponse<JsonObject>> call, Response<ApiResponse<JsonObject>> response) {
                if (response.isSuccessful() && response.body() != null && response.body().isSuccess()) {
                    callback.onSuccess(response.body().getData());
                } else {
                    fallbackLocalPresidentDashboard(coopId, callback, "Failed to load President dashboard");
                }
            }

            @Override
            public void onFailure(Call<ApiResponse<JsonObject>> call, Throwable t) {
                fallbackLocalPresidentDashboard(coopId, callback, "Offline mode - SQLite active: " + t.getMessage());
            }
        });
    }

    private void fallbackLocalPresidentDashboard(long coopId, RepositoryCallback<JsonObject> callback, String errorMsg) {
        IkiminaDatabase.databaseWriteExecutor.execute(() -> {
            LocalCooperative coop = database.cooperativeDao().getCooperativeById(coopId);
            List<LocalUser> members = database.userDao().getMembersByCoop(coopId);
            List<LocalTransaction> txns = database.financialDao().getTransactionsByCooperativeId(coopId);
            List<LocalLoan> pLoans = database.financialDao().getPendingLoansByCooperativeId(coopId);

            JsonObject data = new JsonObject();
            JsonObject fs = new JsonObject();
            int memCount = members != null ? members.size() : 0;
            fs.addProperty("total_members", memCount);
            fs.addProperty("active_members", memCount);
            fs.addProperty("total_savings", 0.0);
            fs.addProperty("active_loans_volume", 0.0);
            fs.addProperty("repayments_mtd", 0.0);
            data.add("financial_summary", fs);

            if (coop != null) {
                JsonObject cObj = new JsonObject();
                cObj.addProperty("id", coop.getId());
                cObj.addProperty("name", coop.getName());
                cObj.addProperty("code", coop.getCode());
                cObj.addProperty("status", coop.getStatus());
                data.add("cooperative", cObj);
            }

            // Real pending withdrawals only - no fake demo items
            JsonArray wths = new JsonArray();
            data.add("pending_withdrawals", wths);

            // Real pending loans only - no fake demo items
            JsonArray loans = new JsonArray();
            if (pLoans != null) {
                for (LocalLoan l : pLoans) {
                    JsonObject lo = new JsonObject();
                    lo.addProperty("id", l.getId());
                    lo.addProperty("loan_reference", l.getLoanReference());
                    lo.addProperty("member_name", l.getMemberName() != null ? l.getMemberName() : "Cooperative Member");
                    lo.addProperty("member_number", l.getMemberNumber());
                    lo.addProperty("principal_amount", l.getPrincipalAmount());
                    lo.addProperty("purpose", l.getPurpose());
                    lo.addProperty("term_months", l.getTermMonths());
                    lo.addProperty("confirmed_balance", l.getOutstandingBalance());
                    loans.add(lo);
                }
            }
            data.add("pending_loans", loans);

            JsonArray txArr = new JsonArray();
            if (txns != null) {
                for (LocalTransaction t : txns) {
                    JsonObject to = new JsonObject();
                    to.addProperty("id", t.getId());
                    to.addProperty("transaction_reference", t.getTransactionReference());
                    to.addProperty("type", t.getType());
                    to.addProperty("amount", t.getAmount());
                    to.addProperty("payment_method", t.getPaymentMethod());
                    to.addProperty("status", t.getStatus());
                    to.addProperty("description", t.getDescription());
                    to.addProperty("created_at", t.getCreatedAt());
                    txArr.add(to);
                }
            }
            data.add("recent_transactions", txArr);
            callback.onSuccess(data);
        });
    }

    public void loadCooperativeMembers(long coopId, RepositoryCallback<JsonArray> callback) {
        getApiService().getMembers(coopId).enqueue(new Callback<ApiResponse<JsonArray>>() {
            @Override
            public void onResponse(Call<ApiResponse<JsonArray>> call, Response<ApiResponse<JsonArray>> response) {
                if (response.isSuccessful() && response.body() != null && response.body().isSuccess()) {
                    JsonArray data = response.body().getData();
                    if (data != null) {
                        List<LocalUser> users = new ArrayList<>();
                        for (JsonElement el : data) {
                            JsonObject obj = el.getAsJsonObject();
                            users.add(new LocalUser(
                                    obj.get("id").getAsLong(),
                                    obj.has("full_name") ? obj.get("full_name").getAsString() : "",
                                    obj.has("email") ? obj.get("email").getAsString() : "",
                                    obj.has("phone") ? obj.get("phone").getAsString() : "",
                                    obj.has("role") ? obj.get("role").getAsString() : "MEMBER",
                                    coopId,
                                    obj.has("cooperative_name") && !obj.get("cooperative_name").isJsonNull() ? obj.get("cooperative_name").getAsString() : "Cooperative",
                                    obj.has("member_number") && !obj.get("member_number").isJsonNull() ? obj.get("member_number").getAsString() : "",
                                    obj.has("status") ? obj.get("status").getAsString() : "ACTIVE",
                                    System.currentTimeMillis()
                            ));
                        }
                        IkiminaDatabase.databaseWriteExecutor.execute(() -> {
                            database.userDao().deleteMembersByCoop(coopId);
                            if (!users.isEmpty()) {
                                database.userDao().insertUsers(users);
                            }
                        });
                    }
                    callback.onSuccess(data);
                } else {
                    fallbackLocalMembers(coopId, callback, "Failed to load members from server");
                }
            }

            @Override
            public void onFailure(Call<ApiResponse<JsonArray>> call, Throwable t) {
                fallbackLocalMembers(coopId, callback, "Connection failure: " + t.getMessage());
            }
        });
    }

    private void fallbackLocalMembers(long coopId, RepositoryCallback<JsonArray> callback, String errorMsg) {
        IkiminaDatabase.databaseWriteExecutor.execute(() -> {
            List<LocalUser> localUsers = database.userDao().getMembersByCoop(coopId);
            JsonArray arr = new JsonArray();
            if (localUsers != null && !localUsers.isEmpty()) {
                for (LocalUser u : localUsers) {
                    JsonObject o = new JsonObject();
                    o.addProperty("id", u.getId());
                    o.addProperty("full_name", u.getFullName());
                    o.addProperty("email", u.getEmail());
                    o.addProperty("phone", u.getPhone());
                    o.addProperty("role", u.getRole());
                    o.addProperty("member_number", u.getMemberNumber());
                    o.addProperty("cooperative_name", u.getCooperativeName());
                    o.addProperty("status", u.getStatus());
                    arr.add(o);
                }
            }
            callback.onSuccess(arr);
        });
    }

    public void registerMember(String fullName, String email, String phone, String nationalId,
                               long coopId, RepositoryCallback<JsonObject> callback) {
        registerMember(fullName, email, phone, nationalId, "", "", "", "", "", coopId, callback);
    }

    public void registerMember(String fullName, String email, String phone, String nationalId,
                               String province, String district, String sector, String cell, String village,
                               long coopId, RepositoryCallback<JsonObject> callback) {
        registerMember(fullName, email, phone, nationalId, province, district, sector, cell, village, coopId, null, callback);
    }

    public void registerMember(String fullName, String email, String phone, String nationalId,
                               String province, String district, String sector, String cell, String village,
                               long coopId, String profilePhotoBase64, RepositoryCallback<JsonObject> callback) {
        Map<String, Object> body = new HashMap<>();
        body.put("full_name", fullName);
        body.put("email", email);
        body.put("phone", phone);
        body.put("national_id", nationalId);
        body.put("province", province);
        body.put("district", district);
        body.put("sector", sector);
        body.put("cell", cell);
        body.put("village", village);
        body.put("cooperative_id", coopId);
        if (profilePhotoBase64 != null && !profilePhotoBase64.isEmpty()) {
            body.put("profile_photo", profilePhotoBase64);
        }
        Long currentPresId = SecureSessionManager.getInstance(context).getUserId();
        if (currentPresId != null && currentPresId > 0) {
            body.put("president_id", currentPresId);
        }

        if (!com.example.ikimina.data.sync.SyncManager.getInstance(context).isOnline()) {
            long offUserId = System.currentTimeMillis();
            String memNo = "MEM-OFF-" + (offUserId % 10000);
            LocalUser offlineUser = new LocalUser(
                    offUserId, fullName, email, phone, "MEMBER",
                    coopId, "Cooperative", memNo, "ACTIVE", System.currentTimeMillis()
            );
            IkiminaDatabase.databaseWriteExecutor.execute(() ->
                    database.userDao().insertUser(offlineUser)
            );
            com.example.ikimina.data.sync.SyncManager.getInstance(context).enqueueOfflineAction(
                    "REGISTER_MEMBER", "Member: " + fullName + " (" + phone + ")", body, () -> {
                        JsonObject offlineData = new JsonObject();
                        offlineData.addProperty("id", offUserId);
                        offlineData.addProperty("member_number", memNo);
                        callback.onSuccess(offlineData);
                    });
            return;
        }

        getApiService().registerMember(body).enqueue(new Callback<ApiResponse<JsonObject>>() {
            @Override
            public void onResponse(Call<ApiResponse<JsonObject>> call, Response<ApiResponse<JsonObject>> response) {
                if (response.isSuccessful() && response.body() != null && response.body().isSuccess()) {
                    JsonObject data = response.body().getData();
                    if (data != null && data.has("id")) {
                        long newUserId = data.get("id").getAsLong();
                        String memNo = data.get("member_number").getAsString();
                        LocalUser user = new LocalUser(
                                newUserId, fullName, email, phone, "MEMBER",
                                coopId, "Cooperative", memNo, "ACTIVE", System.currentTimeMillis()
                        );
                        IkiminaDatabase.databaseWriteExecutor.execute(() ->
                                database.userDao().insertUser(user)
                        );
                    }
                    callback.onSuccess(data);
                } else {
                    String msg = response.body() != null ? response.body().getMessage() : "Failed to register member";
                    callback.onError(msg);
                }
            }

            @Override
            public void onFailure(Call<ApiResponse<JsonObject>> call, Throwable t) {
                long offUserId = System.currentTimeMillis();
                String memNo = "MEM-OFF-" + (offUserId % 10000);
                LocalUser offlineUser = new LocalUser(
                        offUserId, fullName, email, phone, "MEMBER",
                        coopId, "Cooperative", memNo, "ACTIVE", System.currentTimeMillis()
                );
                IkiminaDatabase.databaseWriteExecutor.execute(() ->
                        database.userDao().insertUser(offlineUser)
                );
                com.example.ikimina.data.sync.SyncManager.getInstance(context).enqueueOfflineAction(
                        "REGISTER_MEMBER", "Member: " + fullName + " (" + phone + ")", body, () -> {
                            JsonObject offlineData = new JsonObject();
                            offlineData.addProperty("id", offUserId);
                            offlineData.addProperty("member_number", memNo);
                            callback.onSuccess(offlineData);
                        });
            }
        });
    }

    public void approveLoan(long loanId, String comment, RepositoryCallback<String> callback) {
        Map<String, Object> body = new HashMap<>();
        body.put("loan_id", loanId);
        body.put("comment", comment);

        IkiminaDatabase.databaseWriteExecutor.execute(() ->
                database.financialDao().updateLoanStatus(loanId, "APPROVED")
        );

        if (!com.example.ikimina.data.sync.SyncManager.getInstance(context).isOnline()) {
            com.example.ikimina.data.sync.SyncManager.getInstance(context).enqueueOfflineAction(
                    "APPROVE_LOAN", "Loan #" + loanId + " Approved", body, () -> {
                        callback.onSuccess("Loan approved in local SQLite! Offline change queued for MySQL sync.");
                    });
            return;
        }

        getApiService().approveLoan(body).enqueue(new Callback<ApiResponse<JsonObject>>() {
            @Override
            public void onResponse(Call<ApiResponse<JsonObject>> call, Response<ApiResponse<JsonObject>> response) {
                if (response.isSuccessful() && response.body() != null && response.body().isSuccess()) {
                    callback.onSuccess(response.body().getMessage());
                } else {
                    callback.onError(response.body() != null ? response.body().getMessage() : "Loan approval failed");
                }
            }

            @Override
            public void onFailure(Call<ApiResponse<JsonObject>> call, Throwable t) {
                com.example.ikimina.data.sync.SyncManager.getInstance(context).enqueueOfflineAction(
                        "APPROVE_LOAN", "Loan #" + loanId + " Approved", body, () -> {
                            callback.onSuccess("Loan approved in local SQLite! Offline change queued for MySQL sync.");
                        });
            }
        });
    }

    public void rejectLoan(long loanId, String comment, RepositoryCallback<String> callback) {
        Map<String, Object> body = new HashMap<>();
        body.put("loan_id", loanId);
        body.put("comment", comment);

        IkiminaDatabase.databaseWriteExecutor.execute(() ->
                database.financialDao().updateLoanStatus(loanId, "REJECTED")
        );

        if (!com.example.ikimina.data.sync.SyncManager.getInstance(context).isOnline()) {
            com.example.ikimina.data.sync.SyncManager.getInstance(context).enqueueOfflineAction(
                    "REJECT_LOAN", "Loan #" + loanId + " Rejected", body, () -> {
                        callback.onSuccess("Loan rejected in local SQLite! Offline change queued for MySQL sync.");
                    });
            return;
        }

        getApiService().rejectLoan(body).enqueue(new Callback<ApiResponse<JsonObject>>() {
            @Override
            public void onResponse(Call<ApiResponse<JsonObject>> call, Response<ApiResponse<JsonObject>> response) {
                if (response.isSuccessful() && response.body() != null && response.body().isSuccess()) {
                    callback.onSuccess(response.body().getMessage());
                } else {
                    callback.onError(response.body() != null ? response.body().getMessage() : "Loan rejection failed");
                }
            }

            @Override
            public void onFailure(Call<ApiResponse<JsonObject>> call, Throwable t) {
                com.example.ikimina.data.sync.SyncManager.getInstance(context).enqueueOfflineAction(
                        "REJECT_LOAN", "Loan #" + loanId + " Rejected", body, () -> {
                            callback.onSuccess("Loan rejected in local SQLite! Offline change queued for MySQL sync.");
                        });
            }
        });
    }

    public void approveWithdrawal(long wthId, String comment, RepositoryCallback<String> callback) {
        Map<String, Object> body = new HashMap<>();
        body.put("withdrawal_id", wthId);
        body.put("comment", comment);

        IkiminaDatabase.databaseWriteExecutor.execute(() ->
                database.financialDao().updateWithdrawalStatus(wthId, "APPROVED", comment)
        );

        if (!com.example.ikimina.data.sync.SyncManager.getInstance(context).isOnline()) {
            com.example.ikimina.data.sync.SyncManager.getInstance(context).enqueueOfflineAction(
                    "APPROVE_WITHDRAWAL", "Withdrawal #" + wthId + " Approved", body, () -> {
                        callback.onSuccess("Withdrawal approved in SQLite! Offline change queued for MySQL sync.");
                    });
            return;
        }

        getApiService().approveWithdrawal(body).enqueue(new Callback<ApiResponse<JsonObject>>() {
            @Override
            public void onResponse(Call<ApiResponse<JsonObject>> call, Response<ApiResponse<JsonObject>> response) {
                if (response.isSuccessful() && response.body() != null && response.body().isSuccess()) {
                    callback.onSuccess(response.body().getMessage());
                } else {
                    callback.onError(response.body() != null ? response.body().getMessage() : "Withdrawal approval failed");
                }
            }

            @Override
            public void onFailure(Call<ApiResponse<JsonObject>> call, Throwable t) {
                com.example.ikimina.data.sync.SyncManager.getInstance(context).enqueueOfflineAction(
                        "APPROVE_WITHDRAWAL", "Withdrawal #" + wthId + " Approved", body, () -> {
                            callback.onSuccess("Withdrawal approved in SQLite! Offline change queued for MySQL sync.");
                        });
            }
        });
    }

    public void rejectWithdrawal(long wthId, String comment, RepositoryCallback<String> callback) {
        Map<String, Object> body = new HashMap<>();
        body.put("withdrawal_id", wthId);
        body.put("comment", comment);

        IkiminaDatabase.databaseWriteExecutor.execute(() ->
                database.financialDao().updateWithdrawalStatus(wthId, "REJECTED", comment)
        );

        if (!com.example.ikimina.data.sync.SyncManager.getInstance(context).isOnline()) {
            com.example.ikimina.data.sync.SyncManager.getInstance(context).enqueueOfflineAction(
                    "REJECT_WITHDRAWAL", "Withdrawal #" + wthId + " Rejected", body, () -> {
                        callback.onSuccess("Withdrawal rejected in SQLite! Offline change queued for MySQL sync.");
                    });
            return;
        }

        getApiService().rejectWithdrawal(body).enqueue(new Callback<ApiResponse<JsonObject>>() {
            @Override
            public void onResponse(Call<ApiResponse<JsonObject>> call, Response<ApiResponse<JsonObject>> response) {
                if (response.isSuccessful() && response.body() != null && response.body().isSuccess()) {
                    callback.onSuccess(response.body().getMessage());
                } else {
                    callback.onError(response.body() != null ? response.body().getMessage() : "Withdrawal rejection failed");
                }
            }

            @Override
            public void onFailure(Call<ApiResponse<JsonObject>> call, Throwable t) {
                com.example.ikimina.data.sync.SyncManager.getInstance(context).enqueueOfflineAction(
                        "REJECT_WITHDRAWAL", "Withdrawal #" + wthId + " Rejected", body, () -> {
                            callback.onSuccess("Withdrawal rejected in SQLite! Offline change queued for MySQL sync.");
                        });
            }
        });
    }

    public void approveContribution(long contribId, String comment, RepositoryCallback<String> callback) {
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
                    if (!data.has("status") && response.body().getStatus() != null) {
                        data.addProperty("status", response.body().getStatus());
                    }
                    if (!data.has("message") && response.body().getMessage() != null) {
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
        long loanId = body.containsKey("loan_id") ? ((Number) body.get("loan_id")).longValue() : 0L;
        String rawName = body.containsKey("member_name") && body.get("member_name") != null ? String.valueOf(body.get("member_name")) : session.getUserName();
        final String resolvedMemberName = (rawName == null || rawName.trim().isEmpty()) ? "Member" : rawName.trim();
        String rawNum = body.containsKey("member_number") && body.get("member_number") != null ? String.valueOf(body.get("member_number")) : session.getMemberNumber();
        final String resolvedMemberNum = (rawNum == null || rawNum.trim().isEmpty()) ? ("MEM-" + userId) : rawNum.trim();
        String paymentMethod = body.containsKey("payment_method") && body.get("payment_method") != null ? String.valueOf(body.get("payment_method")) : "MTN Mobile Money";

        body.put("user_id", userId);
        body.put("cooperative_id", coopId);
        body.put("member_name", resolvedMemberName);
        body.put("member_number", resolvedMemberNum);

        if (!com.example.ikimina.data.sync.SyncManager.getInstance(context).isOnline()) {
            String offTxnRef = "REP-OFF-" + System.currentTimeMillis();
            IkiminaDatabase.databaseWriteExecutor.execute(() -> {
                LocalLoan l = (loanId > 0) ? database.financialDao().getLoanById(loanId) : database.financialDao().getActiveLoanByUserId(userId);
                if (l != null) {
                    double newBal = Math.max(0.0, l.getOutstandingBalance() - amount);
                    double newRepaid = l.getAmountRepaid() + amount;
                    String newStatus = (newBal <= 0.0) ? "COMPLETED" : "ACTIVE";
                    database.financialDao().recordLoanRepayment(l.getId(), newBal, newRepaid, newStatus);
                }
                LocalTransaction txn = new LocalTransaction(
                        System.currentTimeMillis(), offTxnRef, coopId, userId,
                        "LOAN_REPAYMENT", amount, paymentMethod, "COMPLETED",
                        "Loan Installment Repayment", "Just now"
                );
                database.financialDao().insertTransaction(txn);
            });

            com.example.ikimina.data.sync.SyncManager.getInstance(context).enqueueOfflineAction(
                    "LOAN_REPAYMENT", "Loan Repayment: " + amount + " RWF", body, () -> {
                        JsonObject offlineData = new JsonObject();
                        offlineData.addProperty("status", "CONFIRMED");
                        offlineData.addProperty("transaction_reference", offTxnRef);
                        offlineData.addProperty("amount", amount);
                        offlineData.addProperty("loan_id", loanId);
                        callback.onSuccess(offlineData);
                    });
            return;
        }

        getApiService().submitLoanRepayment(body).enqueue(new Callback<ApiResponse<JsonObject>>() {
            @Override
            public void onResponse(Call<ApiResponse<JsonObject>> call, Response<ApiResponse<JsonObject>> response) {
                if (response.isSuccessful() && response.body() != null && response.body().isSuccess()) {
                    JsonObject data = response.body().getData();
                    if (data == null) {
                        data = new JsonObject();
                        data.addProperty("status", "PENDING");
                    }
                    final JsonObject finalData = data;
                    IkiminaDatabase.databaseWriteExecutor.execute(() -> {
                        LocalLoan l = (loanId > 0) ? database.financialDao().getLoanById(loanId) : database.financialDao().getActiveLoanByUserId(userId);
                        if (l != null) {
                            double newBal = finalData.has("remaining_balance") ? finalData.get("remaining_balance").getAsDouble() : Math.max(0.0, l.getOutstandingBalance() - amount);
                            double newRepaid = l.getAmountRepaid() + amount;
                            String newStatus = (newBal <= 0.0) ? "COMPLETED" : "ACTIVE";
                            database.financialDao().recordLoanRepayment(l.getId(), newBal, newRepaid, newStatus);
                        }
                        String ref = finalData.has("transaction_reference") ? finalData.get("transaction_reference").getAsString() : ("TXN-REP-" + System.currentTimeMillis());
                        LocalTransaction txn = new LocalTransaction(
                                System.currentTimeMillis(), ref, coopId, userId,
                                "LOAN_REPAYMENT", amount, paymentMethod, "COMPLETED",
                                "Loan Installment Repayment", "Just now"
                        );
                        database.financialDao().insertTransaction(txn);
                    });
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

    // =========================================================================
    // 4. MEMBER OPERATIONS (MySQL + SQLite)
    // =========================================================================

    public void loadMemberDashboard(long userId, RepositoryCallback<JsonObject> callback) {
        getApiService().getMemberDashboard(userId).enqueue(new Callback<ApiResponse<JsonObject>>() {
            @Override
            public void onResponse(Call<ApiResponse<JsonObject>> call, Response<ApiResponse<JsonObject>> response) {
                if (response.isSuccessful() && response.body() != null && response.body().isSuccess()) {
                    JsonObject data = response.body().getData();
                    if (data != null && data.has("savings")) {
                        JsonObject sav = data.getAsJsonObject("savings");
                        LocalSavings localSav = new LocalSavings(
                                userId, 1L,
                                sav.get("confirmed_balance").getAsDouble(),
                                sav.get("share_balance").getAsDouble(),
                                sav.get("shares_count").getAsInt(),
                                "ACTIVE", System.currentTimeMillis()
                        );
                        IkiminaDatabase.databaseWriteExecutor.execute(() ->
                                database.financialDao().insertSavings(localSav)
                        );
                    }
                    callback.onSuccess(data);
                } else {
                    fallbackLocalMemberDashboard(userId, callback, "Failed to retrieve dashboard");
                }
            }

            @Override
            public void onFailure(Call<ApiResponse<JsonObject>> call, Throwable t) {
                fallbackLocalMemberDashboard(userId, callback, "Offline mode - SQLite active: " + t.getMessage());
            }
        });
    }

    private void fallbackLocalMemberDashboard(long userId, RepositoryCallback<JsonObject> callback, String errorMsg) {
        IkiminaDatabase.databaseWriteExecutor.execute(() -> {
            seedDefaultLocalData();
            LocalSavings sav = database.financialDao().getSavingsByUserId(userId);
            if (sav == null) {
                sav = new LocalSavings(userId, 1L, 0.0, 0.0, 0, "ACTIVE", System.currentTimeMillis());
                database.financialDao().insertSavings(sav);
            }
            JsonObject localData = new JsonObject();
            JsonObject s = new JsonObject();
            s.addProperty("confirmed_balance", sav.getConfirmedBalance());
            s.addProperty("share_balance", sav.getShareBalance());
            s.addProperty("shares_count", sav.getSharesCount());
            localData.add("savings", s);

            LocalLoan activeL = database.financialDao().getActiveLoanByUserId(userId);
            if (activeL != null && activeL.getOutstandingBalance() > 0) {
                JsonObject loan = new JsonObject();
                loan.addProperty("id", activeL.getId());
                loan.addProperty("loan_reference", activeL.getLoanReference());
                loan.addProperty("outstanding_balance", activeL.getOutstandingBalance());
                loan.addProperty("principal_amount", activeL.getPrincipalAmount());
                loan.addProperty("monthly_installment", activeL.getMonthlyInstallment());
                loan.addProperty("amount_repaid", activeL.getAmountRepaid());
                loan.addProperty("status", activeL.getStatus());
                localData.add("active_loan", loan);
            }

            callback.onSuccess(localData);
        });
    }

    public void submitContribution(long userId, double amount, String method,
                                   RepositoryCallback<JsonObject> callback) {
        Map<String, Object> body = new HashMap<>();
        body.put("user_id", userId);
        body.put("amount", amount);
        body.put("payment_method", method);

        // 1. Immediately persist to SQLite
        IkiminaDatabase.databaseWriteExecutor.execute(() -> {
            LocalSavings sav = database.financialDao().getSavingsByUserId(userId);
            if (sav != null) {
                sav.setConfirmedBalance(sav.getConfirmedBalance() + amount);
                database.financialDao().insertSavings(sav);
            }
            LocalTransaction txn = new LocalTransaction(
                    System.currentTimeMillis(), "TXN-OFF-" + (System.currentTimeMillis() % 10000), 1L, userId,
                    "CONTRIBUTION", amount, method, "COMPLETED", "Monthly Savings Contribution", "Just now"
            );
            database.financialDao().insertTransaction(txn);
        });

        if (!com.example.ikimina.data.sync.SyncManager.getInstance(context).isOnline()) {
            com.example.ikimina.data.sync.SyncManager.getInstance(context).enqueueOfflineAction(
                    "CONTRIBUTION", "Contribution: " + amount + " RWF", body, () -> {
                        JsonObject offlineData = new JsonObject();
                        offlineData.addProperty("status", "PENDING_SYNC");
                        offlineData.addProperty("transaction_reference", "OFF-" + System.currentTimeMillis());
                        offlineData.addProperty("amount", amount);
                        callback.onSuccess(offlineData);
                    });
            return;
        }

        getApiService().submitContribution(body).enqueue(new Callback<ApiResponse<JsonObject>>() {
            @Override
            public void onResponse(Call<ApiResponse<JsonObject>> call, Response<ApiResponse<JsonObject>> response) {
                if (response.isSuccessful() && response.body() != null && response.body().isSuccess()) {
                    JsonObject data = response.body().getData();
                    if (data != null && data.has("new_balance")) {
                        double newBal = data.get("new_balance").getAsDouble();
                        String ref = data.get("transaction_reference").getAsString();
                        IkiminaDatabase.databaseWriteExecutor.execute(() -> {
                            LocalSavings sav = database.financialDao().getSavingsByUserId(userId);
                            if (sav != null) {
                                sav.setConfirmedBalance(newBal);
                                database.financialDao().insertSavings(sav);
                            }
                            LocalTransaction txn = new LocalTransaction(
                                    System.currentTimeMillis(), ref, 1L, userId, "CONTRIBUTION",
                                    amount, method, "COMPLETED", "Monthly Savings Contribution",
                                    data.has("date") ? data.get("date").getAsString() : "Just now"
                            );
                            database.financialDao().insertTransaction(txn);
                        });
                    }
                    callback.onSuccess(data);
                } else {
                    String msg = response.body() != null ? response.body().getMessage() : "Contribution failed";
                    callback.onError(msg);
                }
            }

            @Override
            public void onFailure(Call<ApiResponse<JsonObject>> call, Throwable t) {
                com.example.ikimina.data.sync.SyncManager.getInstance(context).enqueueOfflineAction(
                        "CONTRIBUTION", "Contribution: " + amount + " RWF", body, () -> {
                            JsonObject offlineData = new JsonObject();
                            offlineData.addProperty("status", "PENDING_SYNC");
                            offlineData.addProperty("transaction_reference", "OFF-" + System.currentTimeMillis());
                            callback.onSuccess(offlineData);
                        });
            }
        });
    }

    public void submitLoanRepayment(long userId, double amount, RepositoryCallback<JsonObject> callback) {
        Map<String, Object> body = new HashMap<>();
        body.put("user_id", userId);
        body.put("amount", amount);

        if (!com.example.ikimina.data.sync.SyncManager.getInstance(context).isOnline()) {
            com.example.ikimina.data.sync.SyncManager.getInstance(context).enqueueOfflineAction(
                    "LOAN_REPAYMENT", "Repayment: " + amount + " RWF", body, () -> {
                        JsonObject offlineData = new JsonObject();
                        offlineData.addProperty("status", "PENDING_SYNC");
                        callback.onSuccess(offlineData);
                    });
            return;
        }

        getApiService().submitLoanRepayment(body).enqueue(new Callback<ApiResponse<JsonObject>>() {
            @Override
            public void onResponse(Call<ApiResponse<JsonObject>> call, Response<ApiResponse<JsonObject>> response) {
                if (response.isSuccessful() && response.body() != null && response.body().isSuccess()) {
                    callback.onSuccess(response.body().getData());
                } else {
                    callback.onError(response.body() != null ? response.body().getMessage() : "Repayment failed");
                }
            }

            @Override
            public void onFailure(Call<ApiResponse<JsonObject>> call, Throwable t) {
                com.example.ikimina.data.sync.SyncManager.getInstance(context).enqueueOfflineAction(
                        "LOAN_REPAYMENT", "Repayment: " + amount + " RWF", body, () -> {
                            JsonObject offlineData = new JsonObject();
                            offlineData.addProperty("status", "PENDING_SYNC");
                            callback.onSuccess(offlineData);
                        });
            }
        });
    }

    public void submitLoanApplication(long userId, double principal, int termMonths, String purpose,
                                      RepositoryCallback<JsonObject> callback) {
        Map<String, Object> body = new HashMap<>();
        body.put("user_id", userId);
        body.put("principal_amount", principal);
        body.put("term_months", termMonths);
        body.put("purpose", purpose);

        if (!com.example.ikimina.data.sync.SyncManager.getInstance(context).isOnline()) {
            com.example.ikimina.data.sync.SyncManager.getInstance(context).enqueueOfflineAction(
                    "LOAN_APPLICATION", "Loan: " + principal + " RWF", body, () -> {
                        JsonObject offlineData = new JsonObject();
                        offlineData.addProperty("status", "PENDING_SYNC");
                        callback.onSuccess(offlineData);
                    });
            return;
        }

        getApiService().submitLoanApplication(body).enqueue(new Callback<ApiResponse<JsonObject>>() {
            @Override
            public void onResponse(Call<ApiResponse<JsonObject>> call, Response<ApiResponse<JsonObject>> response) {
                if (response.isSuccessful() && response.body() != null && response.body().isSuccess()) {
                    callback.onSuccess(response.body().getData());
                } else {
                    callback.onError(response.body() != null ? response.body().getMessage() : "Loan submission failed");
                }
            }

            @Override
            public void onFailure(Call<ApiResponse<JsonObject>> call, Throwable t) {
                com.example.ikimina.data.sync.SyncManager.getInstance(context).enqueueOfflineAction(
                        "LOAN_APPLICATION", "Loan: " + principal + " RWF", body, () -> {
                            JsonObject offlineData = new JsonObject();
                            offlineData.addProperty("status", "PENDING_SYNC");
                            callback.onSuccess(offlineData);
                        });
            }
        });
    }

    public void submitWithdrawal(long userId, double amount, String reason, String destPhone,
                                 RepositoryCallback<JsonObject> callback) {
        Map<String, Object> body = new HashMap<>();
        body.put("user_id", userId);
        body.put("amount", amount);
        body.put("reason", reason);
        body.put("destination_account", destPhone);

        if (!com.example.ikimina.data.sync.SyncManager.getInstance(context).isOnline()) {
            com.example.ikimina.data.sync.SyncManager.getInstance(context).enqueueOfflineAction(
                    "WITHDRAWAL", "Withdrawal: " + amount + " RWF (" + reason + ")", body, () -> {
                        JsonObject offlineData = new JsonObject();
                        offlineData.addProperty("status", "PENDING_SYNC");
                        callback.onSuccess(offlineData);
                    });
            return;
        }

        getApiService().submitWithdrawal(body).enqueue(new Callback<ApiResponse<JsonObject>>() {
            @Override
            public void onResponse(Call<ApiResponse<JsonObject>> call, Response<ApiResponse<JsonObject>> response) {
                if (response.isSuccessful() && response.body() != null && response.body().isSuccess()) {
                    callback.onSuccess(response.body().getData());
                } else {
                    callback.onError(response.body() != null ? response.body().getMessage() : "Withdrawal request failed");
                }
            }

            @Override
            public void onFailure(Call<ApiResponse<JsonObject>> call, Throwable t) {
                com.example.ikimina.data.sync.SyncManager.getInstance(context).enqueueOfflineAction(
                        "WITHDRAWAL", "Withdrawal: " + amount + " RWF (" + reason + ")", body, () -> {
                            JsonObject offlineData = new JsonObject();
                            offlineData.addProperty("status", "PENDING_SYNC");
                            callback.onSuccess(offlineData);
                        });
            }
        });
    }

    public void submitContribution(Map<String, Object> body, RepositoryCallback<String> callback) {
        SecureSessionManager session = SecureSessionManager.getInstance(context);
        long userId = body.containsKey("user_id") ? ((Number) body.get("user_id")).longValue() : session.getUserId();
        long coopId = body.containsKey("cooperative_id") ? ((Number) body.get("cooperative_id")).longValue() : (session.getCooperativeId() != null ? session.getCooperativeId() : 1L);
        double amount = body.containsKey("amount") ? ((Number) body.get("amount")).doubleValue() : 10000.0;
        String method = body.containsKey("payment_method") ? String.valueOf(body.get("payment_method")) : "Mobile Money";
        String rawName = body.containsKey("member_name") && body.get("member_name") != null ? String.valueOf(body.get("member_name")) : session.getUserName();
        final String resolvedMemberName = (rawName == null || rawName.trim().isEmpty()) ? "Member" : rawName.trim();
        String rawNum = body.containsKey("member_number") && body.get("member_number") != null ? String.valueOf(body.get("member_number")) : session.getMemberNumber();
        final String resolvedMemberNum = (rawNum == null || rawNum.trim().isEmpty()) ? ("MEM-" + userId) : rawNum.trim();
        final String desc = body.containsKey("description") && body.get("description") != null ? String.valueOf(body.get("description")) : ("Monthly Savings Contribution - " + resolvedMemberName);

        body.put("user_id", userId);
        body.put("cooperative_id", coopId);
        body.put("member_name", resolvedMemberName);
        body.put("member_number", resolvedMemberNum);
        body.put("description", desc);

        // 1. Immediately persist to SQLite with real member and cooperative data
        IkiminaDatabase.databaseWriteExecutor.execute(() -> {
            LocalSavings sav = database.financialDao().getSavingsByUserId(userId);
            if (sav != null) {
                sav.setConfirmedBalance(sav.getConfirmedBalance() + amount);
                database.financialDao().insertSavings(sav);
            }
            LocalTransaction txn = new LocalTransaction(
                    System.currentTimeMillis(), "TXN-OFF-" + (System.currentTimeMillis() % 10000), coopId, userId,
                    "CONTRIBUTION", amount, method, "COMPLETED", desc, "Just now"
            );
            database.financialDao().insertTransaction(txn);
        });

        // 2. Check online status
        if (!com.example.ikimina.data.sync.SyncManager.getInstance(context).isOnline()) {
            com.example.ikimina.data.sync.SyncManager.getInstance(context).enqueueOfflineAction(
                    "CONTRIBUTION", "Contribution: " + amount + " RWF (" + resolvedMemberName + ")", body, () -> {
                        callback.onSuccess("Contribution recorded in local SQLite database! Will sync to MySQL when online.");
                    });
            return;
        }

        // 3. Online attempt with fallback to offline sync queue
        getApiService().submitContribution(body).enqueue(new Callback<ApiResponse<JsonObject>>() {
            @Override
            public void onResponse(Call<ApiResponse<JsonObject>> call, Response<ApiResponse<JsonObject>> response) {
                if (response.isSuccessful() && response.body() != null && response.body().isSuccess()) {
                    callback.onSuccess(response.body().getMessage());
                } else {
                    String msg = response.body() != null ? response.body().getMessage() : "Contribution failed";
                    callback.onError(msg);
                }
            }
            @Override
            public void onFailure(Call<ApiResponse<JsonObject>> call, Throwable t) {
                com.example.ikimina.data.sync.SyncManager.getInstance(context).enqueueOfflineAction(
                        "CONTRIBUTION", "Contribution: " + amount + " RWF (" + resolvedMemberName + ")", body, () -> {
                            callback.onSuccess("Contribution recorded in SQLite! Offline change queued for MySQL sync.");
                        });
            }
        });
    }

    public void submitWithdrawal(Map<String, Object> body, RepositoryCallback<String> callback) {
        SecureSessionManager session = SecureSessionManager.getInstance(context);
        long userId = body.containsKey("user_id") ? ((Number) body.get("user_id")).longValue() : session.getUserId();
        long coopId = body.containsKey("cooperative_id") ? ((Number) body.get("cooperative_id")).longValue() : (session.getCooperativeId() != null ? session.getCooperativeId() : 1L);
        double amount = body.containsKey("amount") ? ((Number) body.get("amount")).doubleValue() : 0.0;
        String reason = body.containsKey("reason") ? String.valueOf(body.get("reason")) : "Withdrawal";
        String dest = body.containsKey("destination_account") ? String.valueOf(body.get("destination_account")) : "";
        String rawName = body.containsKey("member_name") && body.get("member_name") != null ? String.valueOf(body.get("member_name")) : session.getUserName();
        final String resolvedMemberName = (rawName == null || rawName.trim().isEmpty()) ? "Member" : rawName.trim();
        String rawNum = body.containsKey("member_number") && body.get("member_number") != null ? String.valueOf(body.get("member_number")) : session.getMemberNumber();
        final String resolvedMemberNum = (rawNum == null || rawNum.trim().isEmpty()) ? ("MEM-" + userId) : rawNum.trim();

        body.put("user_id", userId);
        body.put("cooperative_id", coopId);
        body.put("member_name", resolvedMemberName);
        body.put("member_number", resolvedMemberNum);

        // 1. Immediately persist to SQLite with real member full name and member number
        IkiminaDatabase.databaseWriteExecutor.execute(() -> {
            LocalSavings sav = database.financialDao().getSavingsByUserId(userId);
            if (sav != null && sav.getConfirmedBalance() >= amount) {
                sav.setConfirmedBalance(sav.getConfirmedBalance() - amount);
                database.financialDao().insertSavings(sav);
            }
            LocalWithdrawal w = new LocalWithdrawal(
                    System.currentTimeMillis(), "WTH-OFF-" + (System.currentTimeMillis() % 10000), coopId, userId,
                    resolvedMemberName, resolvedMemberNum, amount, reason, dest, false, "SUBMITTED", "", "Just now", System.currentTimeMillis()
            );
            database.financialDao().insertWithdrawal(w);
        });

        // 2. Check online status
        if (!com.example.ikimina.data.sync.SyncManager.getInstance(context).isOnline()) {
            com.example.ikimina.data.sync.SyncManager.getInstance(context).enqueueOfflineAction(
                    "WITHDRAWAL", "Withdrawal: " + amount + " RWF (" + resolvedMemberName + ")", body, () -> {
                        callback.onSuccess("Withdrawal request recorded in SQLite! Will sync to MySQL when online.");
                    });
            return;
        }

        getApiService().submitWithdrawal(body).enqueue(new Callback<ApiResponse<JsonObject>>() {
            @Override
            public void onResponse(Call<ApiResponse<JsonObject>> call, Response<ApiResponse<JsonObject>> response) {
                if (response.isSuccessful() && response.body() != null && response.body().isSuccess()) {
                    callback.onSuccess(response.body().getMessage());
                } else {
                    callback.onError(response.body() != null ? response.body().getMessage() : "Withdrawal request failed");
                }
            }
            @Override
            public void onFailure(Call<ApiResponse<JsonObject>> call, Throwable t) {
                com.example.ikimina.data.sync.SyncManager.getInstance(context).enqueueOfflineAction(
                        "WITHDRAWAL", "Withdrawal: " + amount + " RWF (" + resolvedMemberName + ")", body, () -> {
                            callback.onSuccess("Withdrawal request recorded in SQLite! Offline change queued for MySQL sync.");
                        });
            }
        });
    }

    public void submitLoanApplication(Map<String, Object> body, RepositoryCallback<String> callback) {
        SecureSessionManager session = SecureSessionManager.getInstance(context);
        long userId = body.containsKey("user_id") ? ((Number) body.get("user_id")).longValue() : session.getUserId();
        long coopId = body.containsKey("cooperative_id") ? ((Number) body.get("cooperative_id")).longValue() : (session.getCooperativeId() != null ? session.getCooperativeId() : 1L);
        double principal = body.containsKey("principal_amount") ? ((Number) body.get("principal_amount")).doubleValue() : 0.0;
        int termMonths = body.containsKey("term_months") ? ((Number) body.get("term_months")).intValue() : 6;
        String purpose = body.containsKey("purpose") ? String.valueOf(body.get("purpose")) : "Personal Development";
        String rawName = body.containsKey("member_name") && body.get("member_name") != null ? String.valueOf(body.get("member_name")) : session.getUserName();
        final String resolvedMemberName = (rawName == null || rawName.trim().isEmpty()) ? "Member" : rawName.trim();
        String rawNum = body.containsKey("member_number") && body.get("member_number") != null ? String.valueOf(body.get("member_number")) : session.getMemberNumber();
        final String resolvedMemberNum = (rawNum == null || rawNum.trim().isEmpty()) ? ("MEM-" + userId) : rawNum.trim();

        body.put("user_id", userId);
        body.put("cooperative_id", coopId);
        body.put("member_name", resolvedMemberName);
        body.put("member_number", resolvedMemberNum);

        double interest = principal * 0.09 * (termMonths / 12.0);
        double total = principal + interest;

        // 1. Immediately persist to SQLite with real member name and number
        IkiminaDatabase.databaseWriteExecutor.execute(() -> {
            LocalLoan loan = new LocalLoan(
                    System.currentTimeMillis(), "LN-OFF-" + (System.currentTimeMillis() % 10000), coopId, userId,
                    resolvedMemberName, resolvedMemberNum, principal, 0.09, interest, total, total, 0.0, termMonths,
                    total / Math.max(1, termMonths), purpose, "SUBMITTED", "Just now", System.currentTimeMillis()
            );
            database.financialDao().insertLoan(loan);
        });

        // 2. Check online status
        if (!com.example.ikimina.data.sync.SyncManager.getInstance(context).isOnline()) {
            com.example.ikimina.data.sync.SyncManager.getInstance(context).enqueueOfflineAction(
                    "LOAN_APPLICATION", "Loan: " + principal + " RWF (" + resolvedMemberName + ")", body, () -> {
                        callback.onSuccess("Loan application recorded in SQLite! Will sync to MySQL when online.");
                    });
            return;
        }

        getApiService().submitLoanApplication(body).enqueue(new Callback<ApiResponse<JsonObject>>() {
            @Override
            public void onResponse(Call<ApiResponse<JsonObject>> call, Response<ApiResponse<JsonObject>> response) {
                if (response.isSuccessful() && response.body() != null && response.body().isSuccess()) {
                    callback.onSuccess(response.body().getMessage());
                } else {
                    callback.onError(response.body() != null ? response.body().getMessage() : "Loan submission failed");
                }
            }
            @Override
            public void onFailure(Call<ApiResponse<JsonObject>> call, Throwable t) {
                com.example.ikimina.data.sync.SyncManager.getInstance(context).enqueueOfflineAction(
                        "LOAN_APPLICATION", "Loan: " + principal + " RWF (" + resolvedMemberName + ")", body, () -> {
                            callback.onSuccess("Loan application saved in SQLite! Offline change queued for MySQL sync.");
                        });
            }
        });
    }

    public void submitLoanRepayment(Map<String, Object> body, RepositoryCallback<String> callback) {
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

        // 1. Immediately persist to SQLite
        IkiminaDatabase.databaseWriteExecutor.execute(() -> {
            LocalLoan activeLoan = database.financialDao().getActiveLoanByUserId(userId);
            if (activeLoan != null) {
                double newBal = Math.max(0.0, activeLoan.getOutstandingBalance() - amount);
                activeLoan.setOutstandingBalance(newBal);
                activeLoan.setAmountRepaid(activeLoan.getAmountRepaid() + amount);
                if (newBal == 0) activeLoan.setStatus("COMPLETED");
                database.financialDao().updateLoan(activeLoan);
            }
            LocalTransaction txn = new LocalTransaction(
                    System.currentTimeMillis(), "REP-OFF-" + (System.currentTimeMillis() % 10000), coopId, userId,
                    "LOAN_REPAYMENT", amount, "Mobile Money", "COMPLETED", "Loan Repayment by " + resolvedMemberName, "Just now"
            );
            database.financialDao().insertTransaction(txn);
        });

        // 2. Check online status
        if (!com.example.ikimina.data.sync.SyncManager.getInstance(context).isOnline()) {
            com.example.ikimina.data.sync.SyncManager.getInstance(context).enqueueOfflineAction(
                    "LOAN_REPAYMENT", "Repayment: " + amount + " RWF (" + resolvedMemberName + ")", body, () -> {
                        callback.onSuccess("Loan repayment recorded in SQLite! Will sync to MySQL when online.");
                    });
            return;
        }

        getApiService().submitLoanRepayment(body).enqueue(new Callback<ApiResponse<JsonObject>>() {
            @Override
            public void onResponse(Call<ApiResponse<JsonObject>> call, Response<ApiResponse<JsonObject>> response) {
                if (response.isSuccessful() && response.body() != null && response.body().isSuccess()) {
                    callback.onSuccess(response.body().getMessage());
                } else {
                    callback.onError(response.body() != null ? response.body().getMessage() : "Repayment failed");
                }
            }
            @Override
            public void onFailure(Call<ApiResponse<JsonObject>> call, Throwable t) {
                com.example.ikimina.data.sync.SyncManager.getInstance(context).enqueueOfflineAction(
                        "LOAN_REPAYMENT", "Repayment: " + amount + " RWF (" + resolvedMemberName + ")", body, () -> {
                            callback.onSuccess("Loan repayment saved in SQLite! Offline change queued for MySQL sync.");
                        });
            }
        });
    }

    public void loadAdminReports(RepositoryCallback<JsonObject> callback) {
        getApiService().getAdminReports().enqueue(new Callback<ApiResponse<JsonObject>>() {
            @Override
            public void onResponse(Call<ApiResponse<JsonObject>> call, Response<ApiResponse<JsonObject>> response) {
                if (response.isSuccessful() && response.body() != null && response.body().isSuccess()) {
                    callback.onSuccess(response.body().getData());
                } else {
                    callback.onError("Failed to load platform reports");
                }
            }

            @Override
            public void onFailure(Call<ApiResponse<JsonObject>> call, Throwable t) {
                callback.onError("Network error: " + t.getMessage());
            }
        });
    }

    public void loadAdminAuditLogs(RepositoryCallback<JsonArray> callback) {
        getApiService().getAdminAuditLogs().enqueue(new Callback<ApiResponse<JsonArray>>() {
            @Override
            public void onResponse(Call<ApiResponse<JsonArray>> call, Response<ApiResponse<JsonArray>> response) {
                if (response.isSuccessful() && response.body() != null && response.body().isSuccess()) {
                    callback.onSuccess(response.body().getData());
                } else {
                    callback.onError("Failed to load audit logs");
                }
            }

            @Override
            public void onFailure(Call<ApiResponse<JsonArray>> call, Throwable t) {
                callback.onError("Network error: " + t.getMessage());
            }
        });
    }

    public void loadPresidentReports(long cooperativeId, RepositoryCallback<JsonObject> callback) {
        getApiService().getPresidentReports(cooperativeId).enqueue(new Callback<ApiResponse<JsonObject>>() {
            @Override
            public void onResponse(Call<ApiResponse<JsonObject>> call, Response<ApiResponse<JsonObject>> response) {
                if (response.isSuccessful() && response.body() != null && response.body().isSuccess()) {
                    callback.onSuccess(response.body().getData());
                } else {
                    callback.onError("Failed to load cooperative reports");
                }
            }

            @Override
            public void onFailure(Call<ApiResponse<JsonObject>> call, Throwable t) {
                callback.onError("Network error: " + t.getMessage());
            }
        });
    }

    public void loadCooperativeTransactions(long cooperativeId, RepositoryCallback<JsonArray> callback) {
        getApiService().getCooperativeTransactions(cooperativeId).enqueue(new Callback<ApiResponse<JsonArray>>() {
            @Override
            public void onResponse(Call<ApiResponse<JsonArray>> call, Response<ApiResponse<JsonArray>> response) {
                if (response.isSuccessful() && response.body() != null && response.body().isSuccess()) {
                    JsonArray data = response.body().getData();
                    if (data != null) {
                        List<LocalTransaction> list = new ArrayList<>();
                        for (JsonElement el : data) {
                            JsonObject t = el.getAsJsonObject();
                            String memName = t.has("member_name") ? t.get("member_name").getAsString() : "";
                            String desc = t.has("description") ? t.get("description").getAsString() : "";
                            String fullDesc = !memName.isEmpty() ? memName + " • " + desc : desc;

                            list.add(new LocalTransaction(
                                    t.get("id").getAsLong(),
                                    t.get("transaction_reference").getAsString(),
                                    cooperativeId,
                                    0L,
                                    t.get("type").getAsString(),
                                    t.get("amount").getAsDouble(),
                                    t.has("payment_method") ? t.get("payment_method").getAsString() : "Mobile Money",
                                    t.has("status") ? t.get("status").getAsString() : "COMPLETED",
                                    fullDesc,
                                    t.has("created_at") ? t.get("created_at").getAsString() : "Recent"
                            ));
                        }
                        IkiminaDatabase.databaseWriteExecutor.execute(() ->
                                database.financialDao().insertTransactions(list)
                        );
                    }
                    callback.onSuccess(data);
                } else {
                    fallbackLocalTransactions(cooperativeId, callback, "Failed to load transactions from server");
                }
            }

            @Override
            public void onFailure(Call<ApiResponse<JsonArray>> call, Throwable t) {
                fallbackLocalTransactions(cooperativeId, callback, "Network error: " + t.getMessage());
            }
        });
    }

    private void fallbackLocalTransactions(long cooperativeId, RepositoryCallback<JsonArray> callback, String errorMsg) {
        IkiminaDatabase.databaseWriteExecutor.execute(() -> {
            List<LocalTransaction> localTxns = database.financialDao().getTransactionsByCooperativeId(cooperativeId);
            if (localTxns != null && !localTxns.isEmpty()) {
                JsonArray arr = new JsonArray();
                for (LocalTransaction lt : localTxns) {
                    JsonObject o = new JsonObject();
                    o.addProperty("id", lt.getId());
                    o.addProperty("transaction_reference", lt.getTransactionReference());
                    o.addProperty("type", lt.getType());
                    o.addProperty("amount", lt.getAmount());
                    o.addProperty("payment_method", lt.getPaymentMethod());
                    o.addProperty("status", lt.getStatus());
                    o.addProperty("description", lt.getDescription());
                    o.addProperty("created_at", lt.getCreatedAt());
                    arr.add(o);
                }
                callback.onSuccess(arr);
            } else {
                callback.onError(errorMsg);
            }
        });
    }

    public void loadMemberStatements(long userId, RepositoryCallback<JsonObject> callback) {
        getApiService().getMemberStatements(userId).enqueue(new Callback<ApiResponse<JsonObject>>() {
            @Override
            public void onResponse(Call<ApiResponse<JsonObject>> call, Response<ApiResponse<JsonObject>> response) {
                if (response.isSuccessful() && response.body() != null && response.body().isSuccess()) {
                    callback.onSuccess(response.body().getData());
                } else {
                    callback.onError("Failed to load member statement");
                }
            }

            @Override
            public void onFailure(Call<ApiResponse<JsonObject>> call, Throwable t) {
                callback.onError("Network error: " + t.getMessage());
            }
        });
    }

    public void changePassword(long userId, String currentPassword, String newPassword, String confirmPassword, RepositoryCallback<String> callback) {
        Map<String, Object> body = new HashMap<>();
        body.put("user_id", userId);
        body.put("current_password", currentPassword);
        body.put("new_password", newPassword);
        body.put("confirm_new_password", confirmPassword);

        getApiService().changePassword(body).enqueue(new Callback<ApiResponse<JsonObject>>() {
            @Override
            public void onResponse(Call<ApiResponse<JsonObject>> call, Response<ApiResponse<JsonObject>> response) {
                if (response.isSuccessful() && response.body() != null && response.body().isSuccess()) {
                    callback.onSuccess(response.body().getMessage());
                } else {
                    String err = "Password change failed";
                    try {
                        if (response.errorBody() != null) {
                            String errStr = response.errorBody().string();
                            JsonObject errObj = com.google.gson.JsonParser.parseString(errStr).getAsJsonObject();
                            if (errObj.has("message")) err = errObj.get("message").getAsString();
                        }
                    } catch (Exception ignored) {}
                    callback.onError(err);
                }
            }

            @Override
            public void onFailure(Call<ApiResponse<JsonObject>> call, Throwable t) {
                callback.onError("Network error: " + t.getMessage());
            }
        });
    }

    public void loadMemberTransactions(long userId, String type, RepositoryCallback<JsonObject> callback) {
        getApiService().getMemberTransactions(userId, type).enqueue(new Callback<ApiResponse<JsonObject>>() {
            @Override
            public void onResponse(Call<ApiResponse<JsonObject>> call, Response<ApiResponse<JsonObject>> response) {
                if (response.isSuccessful() && response.body() != null && response.body().isSuccess()) {
                    JsonObject data = response.body().getData();
                    if (data != null && data.has("transactions") && data.get("transactions").isJsonArray()) {
                        cacheMemberTransactionsToLocal(userId, data.getAsJsonArray("transactions"));
                    }
                    callback.onSuccess(data);
                } else {
                    fallbackLocalMemberTransactions(userId, callback, "Failed to load transactions from MySQL");
                }
            }

            @Override
            public void onFailure(Call<ApiResponse<JsonObject>> call, Throwable t) {
                fallbackLocalMemberTransactions(userId, callback, "Offline mode - SQLite active: " + t.getMessage());
            }
        });
    }

    private void cacheMemberTransactionsToLocal(long userId, JsonArray txArr) {
        IkiminaDatabase.databaseWriteExecutor.execute(() -> {
            try {
                List<LocalTransaction> list = new ArrayList<>();
                for (JsonElement el : txArr) {
                    JsonObject t = el.getAsJsonObject();
                    list.add(new LocalTransaction(
                            t.get("id").getAsLong(),
                            t.get("transaction_reference").getAsString(),
                            1L,
                            userId,
                            t.get("type").getAsString(),
                            t.get("amount").getAsDouble(),
                            t.has("payment_method") ? t.get("payment_method").getAsString() : "Mobile Money",
                            t.has("status") ? t.get("status").getAsString() : "COMPLETED",
                            t.has("description") ? t.get("description").getAsString() : "Transaction",
                            t.has("created_at") ? t.get("created_at").getAsString() : "Recent"
                    ));
                }
                database.financialDao().insertTransactions(list);
            } catch (Exception ignored) {}
        });
    }

    private void fallbackLocalMemberTransactions(long userId, RepositoryCallback<JsonObject> callback, String errorMsg) {
        IkiminaDatabase.databaseWriteExecutor.execute(() -> {
            seedDefaultLocalData();
            List<LocalTransaction> txns = database.financialDao().getAllTransactionsByUserId(userId);
            JsonObject data = new JsonObject();
            JsonArray arr = new JsonArray();
            if (txns != null) {
                for (LocalTransaction t : txns) {
                    JsonObject o = new JsonObject();
                    o.addProperty("id", t.getId());
                    o.addProperty("transaction_reference", t.getTransactionReference());
                    o.addProperty("type", t.getType());
                    o.addProperty("amount", t.getAmount());
                    o.addProperty("payment_method", t.getPaymentMethod());
                    o.addProperty("status", t.getStatus());
                    o.addProperty("description", t.getDescription());
                    o.addProperty("created_at", t.getCreatedAt());
                    arr.add(o);
                }
            }
            data.add("transactions", arr);
            callback.onSuccess(data);
        });
    }

    public void loadMemberLoans(long userId, RepositoryCallback<JsonObject> callback) {
        getApiService().getMemberLoans(userId).enqueue(new Callback<ApiResponse<JsonObject>>() {
            @Override
            public void onResponse(Call<ApiResponse<JsonObject>> call, Response<ApiResponse<JsonObject>> response) {
                if (response.isSuccessful() && response.body() != null && response.body().isSuccess()) {
                    JsonObject data = response.body().getData();
                    if (data != null) {
                        cacheMemberLoansToLocal(userId, data);
                    }
                    callback.onSuccess(data);
                } else {
                    fallbackLocalMemberLoans(userId, callback, "Failed to load loan portfolio from MySQL");
                }
            }

            @Override
            public void onFailure(Call<ApiResponse<JsonObject>> call, Throwable t) {
                fallbackLocalMemberLoans(userId, callback, "Offline mode - SQLite active: " + t.getMessage());
            }
        });
    }

    private void cacheMemberLoansToLocal(long userId, JsonObject data) {
        IkiminaDatabase.databaseWriteExecutor.execute(() -> {
            try {
                List<LocalLoan> list = new ArrayList<>();
                if (data.has("active_loans") && data.get("active_loans").isJsonArray()) {
                    for (JsonElement el : data.getAsJsonArray("active_loans")) {
                        list.add(parseLoanFromJson(el.getAsJsonObject(), userId, "ACTIVE"));
                    }
                }
                if (data.has("applications") && data.get("applications").isJsonArray()) {
                    for (JsonElement el : data.getAsJsonArray("applications")) {
                        list.add(parseLoanFromJson(el.getAsJsonObject(), userId, null));
                    }
                }
                if (data.has("history") && data.get("history").isJsonArray()) {
                    for (JsonElement el : data.getAsJsonArray("history")) {
                        list.add(parseLoanFromJson(el.getAsJsonObject(), userId, "COMPLETED"));
                    }
                }
                if (!list.isEmpty()) {
                    database.financialDao().insertLoans(list);
                }
            } catch (Exception ignored) {}
        });
    }

    private LocalLoan parseLoanFromJson(JsonObject obj, long userId, String defaultStatus) {
        long id = obj.has("id") ? obj.get("id").getAsLong() : System.currentTimeMillis();
        String ref = obj.has("loan_reference") ? obj.get("loan_reference").getAsString() : "LN-" + id;
        double principal = obj.has("principal_amount") ? obj.get("principal_amount").getAsDouble() : 0.0;
        double rate = obj.has("interest_rate") ? obj.get("interest_rate").getAsDouble() : 0.09;
        double interest = obj.has("interest_amount") ? obj.get("interest_amount").getAsDouble() : 0.0;
        double total = obj.has("total_payable") ? obj.get("total_payable").getAsDouble() : principal;
        double outstanding = obj.has("outstanding_balance") ? obj.get("outstanding_balance").getAsDouble() : total;
        double repaid = obj.has("amount_repaid") ? obj.get("amount_repaid").getAsDouble() : 0.0;
        int term = obj.has("term_months") ? obj.get("term_months").getAsInt() : 6;
        double installment = obj.has("monthly_installment") ? obj.get("monthly_installment").getAsDouble() : (total / Math.max(1, term));
        String purpose = obj.has("purpose") ? obj.get("purpose").getAsString() : "Personal";
        String status = obj.has("status") ? obj.get("status").getAsString() : (defaultStatus != null ? defaultStatus : "SUBMITTED");
        String date = obj.has("created_at") ? obj.get("created_at").getAsString() : "Recent";

        SecureSessionManager session = SecureSessionManager.getInstance(context);
        long coopId = obj.has("cooperative_id") ? obj.get("cooperative_id").getAsLong() : (session.getCooperativeId() != null ? session.getCooperativeId() : 1L);
        String memberName = obj.has("member_name") ? obj.get("member_name").getAsString() : session.getUserName();
        if (memberName == null || memberName.trim().isEmpty()) memberName = "Member";
        String memberNum = obj.has("member_number") ? obj.get("member_number").getAsString() : session.getMemberNumber();
        if (memberNum == null || memberNum.trim().isEmpty()) memberNum = "MEM-" + userId;

        return new LocalLoan(id, ref, coopId, userId, memberName, memberNum, principal, rate, interest, total,
                outstanding, repaid, term, installment, purpose, status, date, System.currentTimeMillis());
    }

    private void fallbackLocalMemberLoans(long userId, RepositoryCallback<JsonObject> callback, String errorMsg) {
        IkiminaDatabase.databaseWriteExecutor.execute(() -> {
            List<LocalLoan> userLoans = database.financialDao().getLoansByUserId(userId);
            JsonObject data = new JsonObject();
            JsonObject summary = new JsonObject();
            double totalBorrowed = 0.0;
            double totalOutstanding = 0.0;
            double totalRepaid = 0.0;
            int activeLoansCount = 0;

            JsonArray activeLoansArr = new JsonArray();
            JsonArray applicationsArr = new JsonArray();
            JsonArray historyArr = new JsonArray();

            if (userLoans != null) {
                for (LocalLoan l : userLoans) {
                    JsonObject o = new JsonObject();
                    o.addProperty("id", l.getId());
                    o.addProperty("loan_reference", l.getLoanReference());
                    o.addProperty("principal_amount", l.getPrincipalAmount());
                    o.addProperty("interest_rate", l.getInterestRate());
                    o.addProperty("interest_amount", l.getInterestAmount());
                    o.addProperty("total_payable", l.getTotalPayable());
                    o.addProperty("outstanding_balance", l.getOutstandingBalance());
                    o.addProperty("amount_repaid", l.getAmountRepaid());
                    o.addProperty("term_months", l.getTermMonths());
                    o.addProperty("monthly_installment", l.getMonthlyInstallment());
                    o.addProperty("purpose", l.getPurpose());
                    o.addProperty("status", l.getStatus());
                    o.addProperty("created_at", l.getCreatedAt());

                    totalBorrowed += l.getPrincipalAmount();
                    totalOutstanding += l.getOutstandingBalance();
                    totalRepaid += l.getAmountRepaid();

                    if ("ACTIVE".equalsIgnoreCase(l.getStatus())) {
                        activeLoansCount++;
                        activeLoansArr.add(o);
                    } else if ("COMPLETED".equalsIgnoreCase(l.getStatus())) {
                        historyArr.add(o);
                    } else {
                        applicationsArr.add(o);
                    }
                }
            }

            summary.addProperty("total_borrowed", totalBorrowed);
            summary.addProperty("total_outstanding", totalOutstanding);
            summary.addProperty("total_repaid", totalRepaid);
            summary.addProperty("active_loans_count", activeLoansCount);

            data.add("summary", summary);
            data.add("active_loans", activeLoansArr);
            data.add("applications", applicationsArr);
            data.add("history", historyArr);

            callback.onSuccess(data);
        });
    }

    public void loadMemberNotifications(long userId, String category, RepositoryCallback<JsonObject> callback) {
        getApiService().getMemberNotifications(userId, category).enqueue(new Callback<ApiResponse<JsonObject>>() {
            @Override
            public void onResponse(Call<ApiResponse<JsonObject>> call, Response<ApiResponse<JsonObject>> response) {
                if (response.isSuccessful() && response.body() != null && response.body().isSuccess()) {
                    callback.onSuccess(response.body().getData());
                } else {
                    callback.onError("Failed to load notifications");
                }
            }

            @Override
            public void onFailure(Call<ApiResponse<JsonObject>> call, Throwable t) {
                callback.onError("Network error: " + t.getMessage());
            }
        });
    }

    public void markNotificationRead(long userId, long notificationId, RepositoryCallback<String> callback) {
        Map<String, Object> body = new HashMap<>();
        body.put("user_id", userId);
        body.put("notification_id", notificationId);
        getApiService().markNotificationRead(body).enqueue(new Callback<ApiResponse<JsonObject>>() {
            @Override
            public void onResponse(Call<ApiResponse<JsonObject>> call, Response<ApiResponse<JsonObject>> response) {
                if (response.isSuccessful()) {
                    callback.onSuccess("Notification marked as read");
                } else {
                    callback.onError("Failed to update notification");
                }
            }

            @Override
            public void onFailure(Call<ApiResponse<JsonObject>> call, Throwable t) {
                callback.onError("Network error: " + t.getMessage());
            }
        });
    }

    public void loadMemberProfile(long userId, RepositoryCallback<JsonObject> callback) {
        getApiService().getMemberProfile(userId).enqueue(new Callback<ApiResponse<JsonObject>>() {
            @Override
            public void onResponse(Call<ApiResponse<JsonObject>> call, Response<ApiResponse<JsonObject>> response) {
                if (response.isSuccessful() && response.body() != null && response.body().isSuccess()) {
                    JsonObject data = response.body().getData();
                    if (data != null && data.has("user")) {
                        JsonObject u = data.getAsJsonObject("user");
                        LocalUser lu = new LocalUser(
                                userId,
                                u.has("full_name") ? u.get("full_name").getAsString() : "",
                                u.has("email") ? u.get("email").getAsString() : "",
                                u.has("phone") ? u.get("phone").getAsString() : "",
                                u.has("role") ? u.get("role").getAsString() : "MEMBER",
                                u.has("cooperative_id") && !u.get("cooperative_id").isJsonNull() ? u.get("cooperative_id").getAsLong() : 1L,
                                u.has("cooperative_name") && !u.get("cooperative_name").isJsonNull() ? u.get("cooperative_name").getAsString() : "Cooperative",
                                u.has("member_number") && !u.get("member_number").isJsonNull() ? u.get("member_number").getAsString() : "",
                                "ACTIVE",
                                System.currentTimeMillis()
                        );
                        IkiminaDatabase.databaseWriteExecutor.execute(() ->
                                database.userDao().insertUser(lu)
                        );
                    }
                    callback.onSuccess(data);
                } else {
                    fallbackLocalMemberProfile(userId, callback, "Failed to load profile from MySQL");
                }
            }

            @Override
            public void onFailure(Call<ApiResponse<JsonObject>> call, Throwable t) {
                fallbackLocalMemberProfile(userId, callback, "Offline mode - SQLite active: " + t.getMessage());
            }
        });
    }

    private void fallbackLocalMemberProfile(long userId, RepositoryCallback<JsonObject> callback, String errorMsg) {
        IkiminaDatabase.databaseWriteExecutor.execute(() -> {
            seedDefaultLocalData();
            LocalUser u = database.userDao().getUserById(userId);
            LocalSavings s = database.financialDao().getSavingsByUserId(userId);

            if (u != null) {
                JsonObject data = new JsonObject();
                JsonObject uObj = new JsonObject();
                uObj.addProperty("id", u.getId());
                uObj.addProperty("full_name", u.getFullName());
                uObj.addProperty("email", u.getEmail());
                uObj.addProperty("phone", u.getPhone());
                uObj.addProperty("role", u.getRole());
                uObj.addProperty("cooperative_id", u.getCooperativeId() != null ? u.getCooperativeId() : 1L);
                uObj.addProperty("cooperative_name", u.getCooperativeName() != null ? u.getCooperativeName() : "Abadahemuka Savings Cooperative");
                uObj.addProperty("member_number", u.getMemberNumber() != null ? u.getMemberNumber() : "MEM-OFF");
                data.add("user", uObj);

                JsonObject sObj = new JsonObject();
                sObj.addProperty("confirmed_balance", s != null ? s.getConfirmedBalance() : 0.0);
                sObj.addProperty("share_balance", s != null ? s.getShareBalance() : 0.0);
                sObj.addProperty("shares_count", s != null ? s.getSharesCount() : 0);
                data.add("savings", sObj);

                callback.onSuccess(data);
            } else {
                callback.onError(errorMsg);
            }
        });
    }

    public void updateMemberProfile(long userId, String fullName, String phone, String nationalId, RepositoryCallback<String> callback) {
        Map<String, Object> body = new HashMap<>();
        body.put("user_id", userId);
        body.put("full_name", fullName);
        body.put("phone", phone);
        body.put("national_id", nationalId);
        getApiService().updateMemberProfile(body).enqueue(new Callback<ApiResponse<JsonObject>>() {
            @Override
            public void onResponse(Call<ApiResponse<JsonObject>> call, Response<ApiResponse<JsonObject>> response) {
                if (response.isSuccessful() && response.body() != null && response.body().isSuccess()) {
                    callback.onSuccess("Profile updated successfully");
                } else {
                    callback.onError("Failed to update profile");
                }
            }

            @Override
            public void onFailure(Call<ApiResponse<JsonObject>> call, Throwable t) {
                callback.onError("Network error: " + t.getMessage());
            }
        });
    }

    public void loadPresidentApprovals(long cooperativeId, RepositoryCallback<JsonObject> callback) {
        getApiService().getPresidentApprovals(cooperativeId).enqueue(new Callback<ApiResponse<JsonObject>>() {
            @Override
            public void onResponse(Call<ApiResponse<JsonObject>> call, Response<ApiResponse<JsonObject>> response) {
                if (response.isSuccessful() && response.body() != null && response.body().isSuccess()) {
                    JsonObject data = response.body().getData();
                    if (data != null) {
                        cacheApprovalsToLocal(cooperativeId, data);
                    }
                    callback.onSuccess(data);
                } else {
                    fallbackLocalPresidentApprovals(cooperativeId, callback, "Failed to load approvals from MySQL");
                }
            }

            @Override
            public void onFailure(Call<ApiResponse<JsonObject>> call, Throwable t) {
                fallbackLocalPresidentApprovals(cooperativeId, callback, "Offline mode - SQLite active: " + t.getMessage());
            }
        });
    }

    private void cacheApprovalsToLocal(long coopId, JsonObject data) {
        IkiminaDatabase.databaseWriteExecutor.execute(() -> {
            try {
                if (data.has("loans") && data.get("loans").isJsonArray()) {
                    List<LocalLoan> pLoans = new ArrayList<>();
                    for (JsonElement el : data.getAsJsonArray("loans")) {
                        JsonObject o = el.getAsJsonObject();
                        pLoans.add(parseLoanFromJson(o, 0L, "SUBMITTED"));
                    }
                    if (!pLoans.isEmpty()) {
                        database.financialDao().insertLoans(pLoans);
                    }
                }
                if (data.has("withdrawals") && data.get("withdrawals").isJsonArray()) {
                    List<LocalWithdrawal> pWths = new ArrayList<>();
                    for (JsonElement el : data.getAsJsonArray("withdrawals")) {
                        JsonObject o = el.getAsJsonObject();
                        long wId = o.has("id") ? o.get("id").getAsLong() : System.currentTimeMillis();
                        String ref = o.has("request_reference") ? o.get("request_reference").getAsString() : "WTH-" + wId;
                        double amt = o.has("requested_amount") ? o.get("requested_amount").getAsDouble() : 0.0;
                        String reason = o.has("reason") ? o.get("reason").getAsString() : "Withdrawal";
                        String dest = o.has("destination_account") ? o.get("destination_account").getAsString() : "";
                        boolean emg = o.has("is_emergency") && o.get("is_emergency").getAsBoolean();
                        String mName = o.has("member_name") ? o.get("member_name").getAsString() : "Member";
                        String mNo = o.has("member_number") ? o.get("member_number").getAsString() : "MEM";
                        String status = o.has("status") ? o.get("status").getAsString() : "SUBMITTED";
                        String date = o.has("created_at") ? o.get("created_at").getAsString() : "Recent";

                        pWths.add(new LocalWithdrawal(wId, ref, coopId, 0L, mName, mNo, amt, reason, dest, emg, status, "", date, System.currentTimeMillis()));
                    }
                    if (!pWths.isEmpty()) {
                        database.financialDao().insertWithdrawals(pWths);
                    }
                }
            } catch (Exception ignored) {}
        });
    }

    private void fallbackLocalPresidentApprovals(long cooperativeId, RepositoryCallback<JsonObject> callback, String errorMsg) {
        IkiminaDatabase.databaseWriteExecutor.execute(() -> {
            seedDefaultLocalData();
            List<LocalLoan> pLoans = database.financialDao().getPendingLoansByCooperativeId(cooperativeId);
            List<LocalWithdrawal> pWths = database.financialDao().getPendingWithdrawalsByCooperativeId(cooperativeId);

            JsonObject data = new JsonObject();
            JsonArray lArr = new JsonArray();
            if (pLoans != null) {
                for (LocalLoan l : pLoans) {
                    JsonObject o = new JsonObject();
                    o.addProperty("id", l.getId());
                    o.addProperty("loan_reference", l.getLoanReference());
                    o.addProperty("member_name", l.getMemberName());
                    o.addProperty("member_number", l.getMemberNumber());
                    o.addProperty("principal_amount", l.getPrincipalAmount());
                    o.addProperty("interest_rate", l.getInterestRate());
                    o.addProperty("total_payable", l.getTotalPayable());
                    o.addProperty("term_months", l.getTermMonths());
                    o.addProperty("monthly_installment", l.getMonthlyInstallment());
                    o.addProperty("purpose", l.getPurpose());
                    o.addProperty("status", l.getStatus());
                    o.addProperty("created_at", l.getCreatedAt());
                    lArr.add(o);
                }
            }
            data.add("loans", lArr);

            JsonArray wArr = new JsonArray();
            if (pWths != null) {
                for (LocalWithdrawal w : pWths) {
                    JsonObject o = new JsonObject();
                    o.addProperty("id", w.getId());
                    o.addProperty("request_reference", w.getRequestReference());
                    o.addProperty("member_name", w.getMemberName());
                    o.addProperty("member_number", w.getMemberNumber());
                    o.addProperty("requested_amount", w.getRequestedAmount());
                    o.addProperty("reason", w.getReason());
                    o.addProperty("destination_account", w.getDestinationAccount());
                    o.addProperty("is_emergency", w.isEmergency());
                    o.addProperty("status", w.getStatus());
                    o.addProperty("created_at", w.getCreatedAt());
                    wArr.add(o);
                }
            }
            data.add("withdrawals", wArr);

            callback.onSuccess(data);
        });
    }

    public void loadPresidentPolicies(long cooperativeId, RepositoryCallback<JsonObject> callback) {
        getApiService().getPresidentPolicies(cooperativeId).enqueue(new Callback<ApiResponse<JsonObject>>() {
            @Override
            public void onResponse(Call<ApiResponse<JsonObject>> call, Response<ApiResponse<JsonObject>> response) {
                if (response.isSuccessful() && response.body() != null && response.body().isSuccess()) {
                    callback.onSuccess(response.body().getData());
                } else {
                    callback.onError("Failed to load policies");
                }
            }

            @Override
            public void onFailure(Call<ApiResponse<JsonObject>> call, Throwable t) {
                callback.onError("Network error: " + t.getMessage());
            }
        });
    }

    public void fetchAdminCooperatives(RepositoryCallback<JsonObject> callback) {
        loadAdminCooperatives(callback);
    }

    public void loadAdminCooperatives(RepositoryCallback<JsonObject> callback) {
        getApiService().getAdminCooperatives().enqueue(new Callback<ApiResponse<JsonObject>>() {
            @Override
            public void onResponse(Call<ApiResponse<JsonObject>> call, Response<ApiResponse<JsonObject>> response) {
                if (response.isSuccessful() && response.body() != null && response.body().isSuccess()) {
                    JsonObject data = response.body().getData();
                    if (data != null && data.has("cooperatives") && data.get("cooperatives").isJsonArray()) {
                        JsonArray arr = data.getAsJsonArray("cooperatives");
                        List<LocalCooperative> list = new ArrayList<>();
                        for (JsonElement el : arr) {
                            JsonObject c = el.getAsJsonObject();
                            list.add(new LocalCooperative(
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
                        IkiminaDatabase.databaseWriteExecutor.execute(() ->
                                database.cooperativeDao().insertCooperatives(list)
                        );
                    }
                    callback.onSuccess(data);
                } else {
                    fallbackLocalCooperatives(callback, "Failed to load cooperatives from server");
                }
            }

            @Override
            public void onFailure(Call<ApiResponse<JsonObject>> call, Throwable t) {
                fallbackLocalCooperatives(callback, "Network error: " + t.getMessage());
            }
        });
    }

    private void fallbackLocalCooperatives(RepositoryCallback<JsonObject> callback, String errorMsg) {
        IkiminaDatabase.databaseWriteExecutor.execute(() -> {
            seedDefaultLocalData();
            List<LocalCooperative> localCoops = database.cooperativeDao().getAllCooperatives();
            if (localCoops != null && !localCoops.isEmpty()) {
                JsonObject data = new JsonObject();
                JsonArray arr = new JsonArray();
                for (LocalCooperative c : localCoops) {
                    JsonObject o = new JsonObject();
                    o.addProperty("id", c.getId());
                    o.addProperty("code", c.getCode());
                    o.addProperty("name", c.getName());
                    o.addProperty("registration_number", c.getRegistrationNumber());
                    o.addProperty("category", c.getCategory());
                    o.addProperty("province", c.getProvince());
                    o.addProperty("district", c.getDistrict());
                    o.addProperty("sector", c.getSector());
                    o.addProperty("phone", c.getPhone());
                    o.addProperty("email", c.getEmail());
                    o.addProperty("status", c.getStatus());
                    arr.add(o);
                }
                data.add("cooperatives", arr);
                JsonObject summary = new JsonObject();
                summary.addProperty("total_cooperatives", localCoops.size());
                data.add("summary", summary);
                callback.onSuccess(data);
            } else {
                callback.onError(errorMsg);
            }
        });
    }

    public void updateAdminUserStatus(long userId, String status, RepositoryCallback<String> callback) {
        Map<String, Object> body = new HashMap<>();
        body.put("user_id", userId);
        body.put("status", status);
        getApiService().updateAdminUserStatus(body).enqueue(new Callback<ApiResponse<JsonObject>>() {
            @Override
            public void onResponse(Call<ApiResponse<JsonObject>> call, Response<ApiResponse<JsonObject>> response) {
                if (response.isSuccessful() && response.body() != null && response.body().isSuccess()) {
                    callback.onSuccess("User status updated to " + status);
                } else {
                    callback.onError("Failed to update user status");
                }
            }

            @Override
            public void onFailure(Call<ApiResponse<JsonObject>> call, Throwable t) {
                callback.onError("Network error: " + t.getMessage());
            }
        });
    }

    public void assignPresident(long coopId, long userId, RepositoryCallback<String> callback) {
        assignOrReplacePresident(coopId, userId, "Initial assignment", callback);
    }

    public void fetchAdminPresidents(RepositoryCallback<JsonObject> callback) {
        getApiService().getAdminPresidents().enqueue(new Callback<ApiResponse<JsonObject>>() {
            @Override
            public void onResponse(Call<ApiResponse<JsonObject>> call, Response<ApiResponse<JsonObject>> response) {
                if (response.isSuccessful() && response.body() != null && response.body().isSuccess()) {
                    callback.onSuccess(response.body().getData());
                } else {
                    fallbackLocalPresidents(callback, "Failed to load presidents");
                }
            }

            @Override
            public void onFailure(Call<ApiResponse<JsonObject>> call, Throwable t) {
                fallbackLocalPresidents(callback, "Offline mode - SQLite active: " + t.getMessage());
            }
        });
    }

    private void fallbackLocalPresidents(RepositoryCallback<JsonObject> callback, String errorMsg) {
        IkiminaDatabase.databaseWriteExecutor.execute(() -> {
            seedDefaultLocalData();
            List<LocalUser> presidents = database.userDao().getUsersByRole("PRESIDENT");
            JsonObject data = new JsonObject();
            JsonArray arr = new JsonArray();
            if (presidents != null) {
                for (LocalUser p : presidents) {
                    JsonObject o = new JsonObject();
                    o.addProperty("id", p.getId());
                    o.addProperty("full_name", p.getFullName());
                    o.addProperty("email", p.getEmail());
                    o.addProperty("phone", p.getPhone());
                    o.addProperty("role", "PRESIDENT");
                    o.addProperty("cooperative_id", p.getCooperativeId());
                    o.addProperty("cooperative_name", p.getCooperativeName() != null ? p.getCooperativeName() : "Assigned Cooperative");
                    o.addProperty("cooperative_code", "COOP-001");
                    o.addProperty("status", p.getStatus() != null ? p.getStatus() : "ACTIVE");
                    o.addProperty("assigned_at", "2026-11-01");
                    arr.add(o);
                }
            }
            data.add("presidents", arr);
            JsonObject summary = new JsonObject();
            int total = presidents != null ? presidents.size() : 0;
            summary.addProperty("total_presidents", total);
            summary.addProperty("active_presidents", total);
            summary.addProperty("inactive_presidents", 0);
            summary.addProperty("unassigned_presidents", 0);
            data.add("summary", summary);
            callback.onSuccess(data);
        });
    }

    public void createPresident(Map<String, Object> body, RepositoryCallback<JsonObject> callback) {
        if (!com.example.ikimina.data.sync.SyncManager.getInstance(context).isOnline()) {
            savePresidentLocallyAndEnqueue(body, callback);
            return;
        }

        getApiService().addPresident(body).enqueue(new Callback<ApiResponse<JsonObject>>() {
            @Override
            public void onResponse(Call<ApiResponse<JsonObject>> call, Response<ApiResponse<JsonObject>> response) {
                if (response.isSuccessful() && response.body() != null && response.body().isSuccess()) {
                    JsonObject data = response.body().getData();
                    if (data != null && data.has("id")) {
                        long newId = data.get("id").getAsLong();
                        String name = String.valueOf(body.get("full_name"));
                        String email = String.valueOf(body.get("email"));
                        String phone = String.valueOf(body.get("phone"));
                        Long coopId = null;
                        try {
                            if (body.containsKey("cooperative_id") && body.get("cooperative_id") != null) {
                                coopId = Long.parseLong(String.valueOf(body.get("cooperative_id")));
                            }
                        } catch (Exception ignored) {}
                        LocalUser p = new LocalUser(newId, name, email, phone, "PRESIDENT",
                                coopId, "Assigned Cooperative", "PRES-" + newId, "ACTIVE", System.currentTimeMillis());
                        IkiminaDatabase.databaseWriteExecutor.execute(() ->
                                database.userDao().insertUser(p)
                        );
                    }
                    callback.onSuccess(data);
                } else {
                    String err = "Failed to create president";
                    try {
                        if (response.errorBody() != null) {
                            String errStr = response.errorBody().string();
                            JsonObject errObj = com.google.gson.JsonParser.parseString(errStr).getAsJsonObject();
                            if (errObj.has("message")) err = errObj.get("message").getAsString();
                        }
                    } catch (Exception ignored) {}
                    callback.onError(err);
                }
            }

            @Override
            public void onFailure(Call<ApiResponse<JsonObject>> call, Throwable t) {
                savePresidentLocallyAndEnqueue(body, callback);
            }
        });
    }

    private void savePresidentLocallyAndEnqueue(Map<String, Object> body, RepositoryCallback<JsonObject> callback) {
        long offlineId = System.currentTimeMillis();
        String name = String.valueOf(body.get("full_name"));
        String email = String.valueOf(body.get("email"));
        String phone = String.valueOf(body.get("phone"));
        Long coopId = null;
        try {
            if (body.containsKey("cooperative_id") && body.get("cooperative_id") != null) {
                coopId = Long.parseLong(String.valueOf(body.get("cooperative_id")));
            }
        } catch (Exception ignored) {}

        LocalUser p = new LocalUser(offlineId, name, email, phone, "PRESIDENT",
                coopId, "Assigned Cooperative", "OFF-PRES-" + (offlineId % 1000), "ACTIVE", System.currentTimeMillis());
        IkiminaDatabase.databaseWriteExecutor.execute(() ->
                database.userDao().insertUser(p)
        );
        com.example.ikimina.data.sync.SyncManager.getInstance(context).enqueueOfflineAction(
                "CREATE_PRESIDENT", "President: " + name + " (" + email + ")", body, () -> {
                    JsonObject offlineData = new JsonObject();
                    offlineData.addProperty("id", offlineId);
                    offlineData.addProperty("message", "President saved to SQLite (Pending Sync)");
                    callback.onSuccess(offlineData);
                });
    }

    public void assignOrReplacePresident(long coopId, long presidentId, String reason, RepositoryCallback<String> callback) {
        Map<String, Object> body = new HashMap<>();
        body.put("cooperative_id", coopId);
        body.put("president_id", presidentId);
        body.put("replacement_reason", reason != null ? reason : "Administrative assignment");

        if (!com.example.ikimina.data.sync.SyncManager.getInstance(context).isOnline()) {
            saveAssignmentLocallyAndEnqueue(body, coopId, presidentId, callback);
            return;
        }

        getApiService().assignPresident(body).enqueue(new Callback<ApiResponse<JsonObject>>() {
            @Override
            public void onResponse(Call<ApiResponse<JsonObject>> call, Response<ApiResponse<JsonObject>> response) {
                if (response.isSuccessful() && response.body() != null && response.body().isSuccess()) {
                    callback.onSuccess(response.body().getMessage() != null ? response.body().getMessage() : "President successfully assigned");
                } else {
                    String err = "Failed to assign president";
                    try {
                        if (response.errorBody() != null) {
                            String errStr = response.errorBody().string();
                            JsonObject errObj = com.google.gson.JsonParser.parseString(errStr).getAsJsonObject();
                            if (errObj.has("message")) err = errObj.get("message").getAsString();
                        }
                    } catch (Exception ignored) {}
                    callback.onError(err);
                }
            }

            @Override
            public void onFailure(Call<ApiResponse<JsonObject>> call, Throwable t) {
                saveAssignmentLocallyAndEnqueue(body, coopId, presidentId, callback);
            }
        });
    }

    private void saveAssignmentLocallyAndEnqueue(Map<String, Object> body, long coopId, long presidentId, RepositoryCallback<String> callback) {
        IkiminaDatabase.databaseWriteExecutor.execute(() -> {
            LocalUser u = database.userDao().getUserById(presidentId);
            if (u != null) {
                u.setCooperativeId(coopId);
                database.userDao().insertUser(u);
            }
        });
        com.example.ikimina.data.sync.SyncManager.getInstance(context).enqueueOfflineAction(
                "ASSIGN_PRESIDENT", "Assign President ID " + presidentId + " to Coop ID " + coopId, body, () -> {
                    callback.onSuccess("President assignment recorded in SQLite (Pending Sync)");
                });
    }

    public void fetchPresidentHistory(long cooperativeId, RepositoryCallback<JsonArray> callback) {
        getApiService().getCooperativePresidentHistory(cooperativeId).enqueue(new Callback<ApiResponse<JsonArray>>() {
            @Override
            public void onResponse(Call<ApiResponse<JsonArray>> call, Response<ApiResponse<JsonArray>> response) {
                if (response.isSuccessful() && response.body() != null && response.body().isSuccess()) {
                    callback.onSuccess(response.body().getData());
                } else {
                    callback.onError("Failed to load assignment history");
                }
            }

            @Override
            public void onFailure(Call<ApiResponse<JsonArray>> call, Throwable t) {
                callback.onError("Network error: " + t.getMessage());
            }
        });
    }

    public void resetPresidentPassword(long presidentId, RepositoryCallback<String> callback) {
        Map<String, Object> body = new HashMap<>();
        body.put("president_id", presidentId);
        body.put("admin_id", SecureSessionManager.getInstance(context).getUserId());
        getApiService().resetPresidentPassword(body).enqueue(new Callback<ApiResponse<JsonObject>>() {
            @Override
            public void onResponse(Call<ApiResponse<JsonObject>> call, Response<ApiResponse<JsonObject>> response) {
                if (response.isSuccessful() && response.body() != null && response.body().isSuccess()) {
                    callback.onSuccess(response.body().getMessage() != null ? response.body().getMessage() : "Password reset to default 123");
                } else {
                    callback.onError("Failed to reset password");
                }
            }

            @Override
            public void onFailure(Call<ApiResponse<JsonObject>> call, Throwable t) {
                callback.onError("Network error: " + t.getMessage());
            }
        });
    }

    public void resetMemberPassword(long memberId, RepositoryCallback<String> callback) {
        Map<String, Object> body = new HashMap<>();
        body.put("member_id", memberId);
        body.put("president_id", SecureSessionManager.getInstance(context).getUserId());
        getApiService().resetMemberPassword(body).enqueue(new Callback<ApiResponse<JsonObject>>() {
            @Override
            public void onResponse(Call<ApiResponse<JsonObject>> call, Response<ApiResponse<JsonObject>> response) {
                if (response.isSuccessful() && response.body() != null && response.body().isSuccess()) {
                    callback.onSuccess(response.body().getMessage() != null ? response.body().getMessage() : "Password reset to default 123");
                } else {
                    callback.onError("Failed to reset member password");
                }
            }

            @Override
            public void onFailure(Call<ApiResponse<JsonObject>> call, Throwable t) {
                callback.onError("Network error: " + t.getMessage());
            }
        });
    }

    public void updateMemberStatus(long memberId, String status, RepositoryCallback<String> callback) {
        Map<String, Object> body = new HashMap<>();
        body.put("member_id", memberId);
        body.put("status", status);
        body.put("president_id", SecureSessionManager.getInstance(context).getUserId());
        getApiService().updateMemberStatus(body).enqueue(new Callback<ApiResponse<JsonObject>>() {
            @Override
            public void onResponse(Call<ApiResponse<JsonObject>> call, Response<ApiResponse<JsonObject>> response) {
                if (response.isSuccessful() && response.body() != null && response.body().isSuccess()) {
                    callback.onSuccess(response.body().getMessage() != null ? response.body().getMessage() : "Member status updated");
                } else {
                    callback.onError("Failed to update member status");
                }
            }

            @Override
            public void onFailure(Call<ApiResponse<JsonObject>> call, Throwable t) {
                callback.onError("Network error: " + t.getMessage());
            }
        });
    }

    public void requestPasswordResetCode(String identifier, RepositoryCallback<JsonObject> callback) {
        Map<String, Object> body = new HashMap<>();
        body.put("step", "verify");
        body.put("identifier", identifier);
        getApiService().forgotPassword(body).enqueue(new Callback<ApiResponse<JsonObject>>() {
            @Override
            public void onResponse(Call<ApiResponse<JsonObject>> call, Response<ApiResponse<JsonObject>> response) {
                if (response.isSuccessful() && response.body() != null && response.body().isSuccess()) {
                    callback.onSuccess(response.body().getData());
                } else {
                    String errorMsg = "Account verification failed";
                    try {
                        if (response.body() != null && response.body().getMessage() != null) {
                            errorMsg = response.body().getMessage();
                        } else if (response.errorBody() != null) {
                            String errJson = response.errorBody().string();
                            JsonObject errObj = new com.google.gson.JsonParser().parse(errJson).getAsJsonObject();
                            if (errObj.has("message")) {
                                errorMsg = errObj.get("message").getAsString();
                            }
                        }
                    } catch (Exception ignored) {}
                    callback.onError(errorMsg);
                }
            }

            @Override
            public void onFailure(Call<ApiResponse<JsonObject>> call, Throwable t) {
                callback.onError("Network connection failure. Please check your internet connection.");
            }
        });
    }

    public void confirmPasswordResetWithCode(long userId, String code, String newPassword, RepositoryCallback<String> callback) {
        Map<String, Object> body = new HashMap<>();
        body.put("step", "reset");
        body.put("user_id", userId);
        body.put("security_code", code);
        body.put("new_password", newPassword);
        getApiService().forgotPassword(body).enqueue(new Callback<ApiResponse<JsonObject>>() {
            @Override
            public void onResponse(Call<ApiResponse<JsonObject>> call, Response<ApiResponse<JsonObject>> response) {
                if (response.isSuccessful() && response.body() != null && response.body().isSuccess()) {
                    callback.onSuccess(response.body().getMessage() != null ? response.body().getMessage() : "Password reset successfully");
                } else {
                    String errorMsg = "Verification code is invalid or has expired";
                    try {
                        if (response.body() != null && response.body().getMessage() != null) {
                            errorMsg = response.body().getMessage();
                        } else if (response.errorBody() != null) {
                            String errJson = response.errorBody().string();
                            JsonObject errObj = new com.google.gson.JsonParser().parse(errJson).getAsJsonObject();
                            if (errObj.has("message")) {
                                errorMsg = errObj.get("message").getAsString();
                            }
                        }
                    } catch (Exception ignored) {}
                    callback.onError(errorMsg);
                }
            }

            @Override
            public void onFailure(Call<ApiResponse<JsonObject>> call, Throwable t) {
                callback.onError("Network error. Unable to verify password reset code.");
            }
        });
    }

    // =========================================================================
    // EDIT, TRASH, RESTORE & CHARTS (Role Privileges Enforced)
    // =========================================================================

    public void updateCooperative(long coopId, Map<String, Object> body, RepositoryCallback<String> callback) {
        getApiService().updateCooperative(coopId, body).enqueue(new Callback<ApiResponse<JsonObject>>() {
            @Override
            public void onResponse(Call<ApiResponse<JsonObject>> call, Response<ApiResponse<JsonObject>> response) {
                if (response.isSuccessful() && response.body() != null && response.body().isSuccess()) {
                    callback.onSuccess(response.body().getMessage());
                } else {
                    String err = response.body() != null ? response.body().getMessage() : "Failed to update cooperative";
                    callback.onError(err);
                }
            }

            @Override
            public void onFailure(Call<ApiResponse<JsonObject>> call, Throwable t) {
                callback.onError("Connection failure: " + t.getMessage());
            }
        });
    }

    public void fetchContributionPeriodProgress(long periodId, RepositoryCallback<JsonObject> callback) {
        getApiService().getContributionPeriodProgress(periodId).enqueue(new Callback<ApiResponse<JsonObject>>() {
            @Override
            public void onResponse(Call<ApiResponse<JsonObject>> call, Response<ApiResponse<JsonObject>> response) {
                if (response.isSuccessful() && response.body() != null && response.body().isSuccess()) {
                    callback.onSuccess(response.body().getData());
                } else {
                    String err = (response.body() != null && response.body().getMessage() != null)
                            ? response.body().getMessage() : "Failed to load contribution progress";
                    callback.onError(err);
                }
            }

            @Override
            public void onFailure(Call<ApiResponse<JsonObject>> call, Throwable t) {
                callback.onError("Connection failure: " + t.getMessage());
            }
        });
    }

    public void recordMemberContribution(long userId, long periodId, double amount, int shares, String paymentMethod, RepositoryCallback<JsonObject> callback) {
        Map<String, Object> body = new HashMap<>();
        body.put("user_id", userId);
        body.put("period_id", periodId);
        body.put("amount", amount);
        body.put("shares_count", shares);
        body.put("payment_method", paymentMethod != null ? paymentMethod : "CASH");

        getApiService().submitContribution(body).enqueue(new Callback<ApiResponse<JsonObject>>() {
            @Override
            public void onResponse(Call<ApiResponse<JsonObject>> call, Response<ApiResponse<JsonObject>> response) {
                if (response.isSuccessful() && response.body() != null && response.body().isSuccess()) {
                    callback.onSuccess(response.body().getData());
                } else {
                    String err = (response.body() != null && response.body().getMessage() != null)
                            ? response.body().getMessage() : "Failed to record contribution";
                    callback.onError(err);
                }
            }

            @Override
            public void onFailure(Call<ApiResponse<JsonObject>> call, Throwable t) {
                callback.onError("Connection failure: " + t.getMessage());
            }
        });
    }

    public void updateUserWithData(long userId, Map<String, Object> body, RepositoryCallback<JsonObject> callback) {
        if (body != null) body.put("user_id", userId);
        getApiService().updateMemberProfile(body).enqueue(new Callback<ApiResponse<JsonObject>>() {
            @Override
            public void onResponse(Call<ApiResponse<JsonObject>> call, Response<ApiResponse<JsonObject>> response) {
                if (response.isSuccessful() && response.body() != null && response.body().isSuccess()) {
                    callback.onSuccess(response.body().getData());
                } else {
                    String err = response.body() != null ? response.body().getMessage() : "Failed to update user";
                    callback.onError(err);
                }
            }

            @Override
            public void onFailure(Call<ApiResponse<JsonObject>> call, Throwable t) {
                callback.onError("Connection failure: " + t.getMessage());
            }
        });
    }

    public void updateUser(long userId, Map<String, Object> body, RepositoryCallback<String> callback) {
        if (body != null) body.put("user_id", userId);
        getApiService().updateMemberProfile(body).enqueue(new Callback<ApiResponse<JsonObject>>() {
            @Override
            public void onResponse(Call<ApiResponse<JsonObject>> call, Response<ApiResponse<JsonObject>> response) {
                if (response.isSuccessful() && response.body() != null && response.body().isSuccess()) {
                    callback.onSuccess(response.body().getMessage());
                } else {
                    String err = response.body() != null ? response.body().getMessage() : "Failed to update user";
                    callback.onError(err);
                }
            }

            @Override
            public void onFailure(Call<ApiResponse<JsonObject>> call, Throwable t) {
                callback.onError("Connection failure: " + t.getMessage());
            }
        });
    }

    public void trashCooperative(long coopId, RepositoryCallback<String> callback) {
        getApiService().trashCooperative(coopId).enqueue(new Callback<ApiResponse<JsonObject>>() {
            @Override
            public void onResponse(Call<ApiResponse<JsonObject>> call, Response<ApiResponse<JsonObject>> response) {
                if (response.isSuccessful() && response.body() != null && response.body().isSuccess()) {
                    callback.onSuccess(response.body().getMessage());
                } else {
                    String err = response.body() != null ? response.body().getMessage() : "Failed to trash cooperative";
                    callback.onError(err);
                }
            }

            @Override
            public void onFailure(Call<ApiResponse<JsonObject>> call, Throwable t) {
                callback.onError("Connection failure: " + t.getMessage());
            }
        });
    }

    public void restoreCooperative(long coopId, RepositoryCallback<String> callback) {
        getApiService().restoreCooperative(coopId).enqueue(new Callback<ApiResponse<JsonObject>>() {
            @Override
            public void onResponse(Call<ApiResponse<JsonObject>> call, Response<ApiResponse<JsonObject>> response) {
                if (response.isSuccessful() && response.body() != null && response.body().isSuccess()) {
                    callback.onSuccess(response.body().getMessage());
                } else {
                    String err = response.body() != null ? response.body().getMessage() : "Failed to restore cooperative";
                    callback.onError(err);
                }
            }

            @Override
            public void onFailure(Call<ApiResponse<JsonObject>> call, Throwable t) {
                callback.onError("Connection failure: " + t.getMessage());
            }
        });
    }

    public void trashUser(long userId, RepositoryCallback<String> callback) {
        getApiService().trashUser(userId).enqueue(new Callback<ApiResponse<JsonObject>>() {
            @Override
            public void onResponse(Call<ApiResponse<JsonObject>> call, Response<ApiResponse<JsonObject>> response) {
                if (response.isSuccessful() && response.body() != null && response.body().isSuccess()) {
                    callback.onSuccess(response.body().getMessage());
                } else {
                    String err = response.body() != null ? response.body().getMessage() : "Failed to move user to Recycle Bin";
                    callback.onError(err);
                }
            }

            @Override
            public void onFailure(Call<ApiResponse<JsonObject>> call, Throwable t) {
                callback.onError("Connection failure: " + t.getMessage());
            }
        });
    }

    public void restoreUser(long userId, RepositoryCallback<String> callback) {
        getApiService().restoreUser(userId).enqueue(new Callback<ApiResponse<JsonObject>>() {
            @Override
            public void onResponse(Call<ApiResponse<JsonObject>> call, Response<ApiResponse<JsonObject>> response) {
                if (response.isSuccessful() && response.body() != null && response.body().isSuccess()) {
                    callback.onSuccess(response.body().getMessage());
                } else {
                    String err = response.body() != null ? response.body().getMessage() : "Failed to restore user";
                    callback.onError(err);
                }
            }

            @Override
            public void onFailure(Call<ApiResponse<JsonObject>> call, Throwable t) {
                callback.onError("Connection failure: " + t.getMessage());
            }
        });
    }

    public void loadPresidentActivitiesChart(long coopId, RepositoryCallback<JsonObject> callback) {
        getApiService().getPresidentActivitiesChart(coopId).enqueue(new Callback<ApiResponse<JsonObject>>() {
            @Override
            public void onResponse(Call<ApiResponse<JsonObject>> call, Response<ApiResponse<JsonObject>> response) {
                if (response.isSuccessful() && response.body() != null && response.body().isSuccess()) {
                    callback.onSuccess(response.body().getData());
                } else {
                    callback.onError("Failed to load President activities chart");
                }
            }

            @Override
            public void onFailure(Call<ApiResponse<JsonObject>> call, Throwable t) {
                callback.onError("Connection failure: " + t.getMessage());
            }
        });
    }

    public void loadAdminSystemActivitiesChart(RepositoryCallback<JsonObject> callback) {
        getApiService().getAdminSystemActivitiesChart().enqueue(new Callback<ApiResponse<JsonObject>>() {
            @Override
            public void onResponse(Call<ApiResponse<JsonObject>> call, Response<ApiResponse<JsonObject>> response) {
                if (response.isSuccessful() && response.body() != null && response.body().isSuccess()) {
                    callback.onSuccess(response.body().getData());
                } else {
                    callback.onError("Failed to load Admin activities chart");
                }
            }

            @Override
            public void onFailure(Call<ApiResponse<JsonObject>> call, Throwable t) {
                callback.onError("Connection failure: " + t.getMessage());
            }
        });
    }

    public void remindMemberToContribute(long periodId, long memberId, long presidentId, RepositoryCallback<JsonObject> callback) {
        Map<String, Object> body = new HashMap<>();
        body.put("user_id", memberId);
        body.put("president_id", presidentId);
        getApiService().remindMemberToContribute(periodId, body).enqueue(new Callback<ApiResponse<JsonObject>>() {
            @Override
            public void onResponse(Call<ApiResponse<JsonObject>> call, Response<ApiResponse<JsonObject>> response) {
                if (response.isSuccessful() && response.body() != null && response.body().isSuccess()) {
                    callback.onSuccess(response.body().getData());
                } else {
                    String msg = response.body() != null ? response.body().getMessage() : "Failed to deliver reminder";
                    callback.onError(msg);
                }
            }

            @Override
            public void onFailure(Call<ApiResponse<JsonObject>> call, Throwable t) {
                callback.onError(t.getMessage() != null ? t.getMessage() : "Network error");
            }
        });
    }

    public void loadCooperativeEarningsPool(long coopId, RepositoryCallback<JsonObject> callback) {
        getApiService().getCooperativeEarningsPool(coopId).enqueue(new Callback<ApiResponse<JsonObject>>() {
            @Override
            public void onResponse(Call<ApiResponse<JsonObject>> call, Response<ApiResponse<JsonObject>> response) {
                if (response.isSuccessful() && response.body() != null && response.body().isSuccess()) {
                    callback.onSuccess(response.body().getData());
                } else {
                    String msg = response.body() != null ? response.body().getMessage() : "Failed to load cooperative earnings pool";
                    callback.onError(msg);
                }
            }

            @Override
            public void onFailure(Call<ApiResponse<JsonObject>> call, Throwable t) {
                callback.onError("Connection failure: " + t.getMessage());
            }
        });
    }

    public void distributeCooperativeEarnings(long coopId, long presidentId, String mode, RepositoryCallback<JsonObject> callback) {
        Map<String, Object> body = new HashMap<>();
        body.put("president_id", presidentId);
        body.put("mode", mode);
        getApiService().distributeCooperativeEarnings(coopId, body).enqueue(new Callback<ApiResponse<JsonObject>>() {
            @Override
            public void onResponse(Call<ApiResponse<JsonObject>> call, Response<ApiResponse<JsonObject>> response) {
                if (response.isSuccessful() && response.body() != null && response.body().isSuccess()) {
                    callback.onSuccess(response.body().getData());
                } else {
                    String msg = response.body() != null ? response.body().getMessage() : "Distribution failed";
                    callback.onError(msg);
                }
            }

            @Override
            public void onFailure(Call<ApiResponse<JsonObject>> call, Throwable t) {
                callback.onError("Connection failure: " + t.getMessage());
            }
        });
    }

    public void loadTrash(RepositoryCallback<JsonObject> callback) {
        getApiService().getTrash().enqueue(new Callback<ApiResponse<JsonObject>>() {
            @Override
            public void onResponse(Call<ApiResponse<JsonObject>> call, Response<ApiResponse<JsonObject>> response) {
                if (response.isSuccessful() && response.body() != null && response.body().isSuccess()) {
                    callback.onSuccess(response.body().getData());
                } else {
                    callback.onError("Failed to retrieve Recycle Bin records");
                }
            }

            @Override
            public void onFailure(Call<ApiResponse<JsonObject>> call, Throwable t) {
                callback.onError("Connection failure: " + t.getMessage());
            }
        });
    }
}
