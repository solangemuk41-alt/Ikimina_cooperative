package com.example.ikimina.data.api;

import android.content.Context;
import android.content.SharedPreferences;
import android.net.ConnectivityManager;
import android.net.DhcpInfo;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.NetworkRequest;
import android.net.Uri;
import android.net.wifi.WifiManager;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import androidx.annotation.NonNull;

import com.example.ikimina.util.Constants;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.NetworkInterface;
import java.net.Socket;
import java.net.URL;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Intelligent Zero-Config Network Resolver for IKIMINA.
 * Automatically discovers MySQL backend server across ADB Reverse Loopback,
 * Android Emulator host, Wi-Fi LAN, Hotspot, and parallel subnet scan.
 * Eliminates the need for manual network/IP configuration.
 */
public final class NetworkAutoDetector {

    private static final String TAG = "NetworkAutoDetector";
    public static final String KEY_AUTO_WORKING_URL = "pref_auto_working_url";
    private static final String API_SUBPATH = "ikimina_api/public/index.php/";

    private static final ExecutorService backgroundExecutor = Executors.newSingleThreadExecutor();
    private static final Handler mainHandler = new Handler(Looper.getMainLooper());
    private static volatile boolean isDetecting = false;

    public interface DiscoveryCallback {
        void onDiscovered(String workingUrl);
        void onProgress(int scanned, int total, String currentIp);
        void onFailed(String reason);
    }

    private NetworkAutoDetector() {
        // Prevent instantiation
    }

    public static void init(Context context) {
        if (context == null) return;
        Context appCtx = context.getApplicationContext();

        // 1. Initial fast discovery on app launch
        detectAndApplyAsync(appCtx, null);

        // 2. Register network change callback to auto-detect whenever Wi-Fi reconnects
        registerNetworkCallback(appCtx);
    }

    private static void registerNetworkCallback(Context context) {
        try {
            ConnectivityManager cm = (ConnectivityManager) context.getSystemService(Context.CONNECTIVITY_SERVICE);
            if (cm != null) {
                NetworkRequest request = new NetworkRequest.Builder()
                        .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                        .build();
                cm.registerNetworkCallback(request, new ConnectivityManager.NetworkCallback() {
                    @Override
                    public void onAvailable(@NonNull Network network) {
                        Log.i(TAG, "Network became available -> Triggering automatic server discovery");
                        detectAndApplyAsync(context, null);
                    }

                    @Override
                    public void onCapabilitiesChanged(@NonNull Network network, @NonNull NetworkCapabilities caps) {
                        if (caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)) {
                            Log.i(TAG, "Wi-Fi connection active -> refreshing server discovery");
                            detectAndApplyAsync(context, null);
                        }
                    }
                });
            }
        } catch (Exception e) {
            Log.w(TAG, "Failed to register network callback: " + e.getMessage());
        }
    }

    public static void detectAndApplyAsync(Context context, DiscoveryCallback callback) {
        if (context == null) return;
        Context appCtx = context.getApplicationContext();

        if (isDetecting) {
            Log.d(TAG, "Discovery already in progress, skipping duplicate request");
            return;
        }

        backgroundExecutor.execute(() -> {
            isDetecting = true;
            try {
                String discovered = discoverWorkingServer(appCtx, callback);
                if (discovered != null) {
                    saveWorkingUrl(appCtx, discovered);
                    ApiClient.updateActiveUrl(appCtx, discovered);
                    Log.i(TAG, "Zero-Config Network Auto-Detection SUCCESS: " + discovered);
                    if (callback != null) {
                        mainHandler.post(() -> callback.onDiscovered(discovered));
                    }

                    // Trigger pending offline synchronization now that backend is discovered
                    com.example.ikimina.data.sync.SyncManager.getInstance(appCtx).syncAllPending(null);
                } else {
                    Log.w(TAG, "Zero-Config Network Auto-Detection: No live backend server found on local network");
                    if (callback != null) {
                        mainHandler.post(() -> callback.onFailed("No active IKIMINA backend server found on the network. Using SQLite offline cache."));
                    }
                }
            } finally {
                isDetecting = false;
            }
        });
    }

    /**
     * Resolves the working server URL by probing known fast endpoints in parallel first (< 250ms),
     * then performing an intelligent parallel subnet scan if needed.
     */
    public static String discoverWorkingServer(Context context, DiscoveryCallback callback) {
        // Fast Step 1: Probe priority candidates in parallel with 3500ms timeout for cloud & LAN
        List<String> fastCandidates = getFastCandidateUrls(context);
        String found = probeCandidatesInParallel(fastCandidates, 3500);
        if (found != null) {
            Log.i(TAG, "Fast candidate verified in parallel: " + found);
            return found;
        }

        // Fast Step 2: Intelligent parallel subnet scan across Wi-Fi connected subnet
        List<String> subnetPrefixes = getCandidateSubnetPrefixes(context);
        for (String subnetPrefix : subnetPrefixes) {
            Log.i(TAG, "Starting parallel subnet probe on subnet: " + subnetPrefix + "1 - " + subnetPrefix + "254");
            String foundInSubnet = scanSubnetForServer(subnetPrefix, callback);
            if (foundInSubnet != null) {
                return foundInSubnet;
            }
        }

        return null;
    }

    /**
     * Probes all candidate endpoints concurrently in parallel.
     * Completes in ~100-250ms for local, or ~500-1500ms for cloud endpoints.
     */
    private static String probeCandidatesInParallel(List<String> candidates, int timeoutMs) {
        if (candidates == null || candidates.isEmpty()) return null;

        int threads = Math.min(candidates.size(), 12);
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        final AtomicBoolean found = new AtomicBoolean(false);
        final String[] resultUrl = new String[1];
        final CountDownLatch latch = new CountDownLatch(candidates.size());

        for (String candidate : candidates) {
            pool.execute(() -> {
                try {
                    if (found.get()) return;

                    Uri uri = Uri.parse(candidate);
                    String host = uri.getHost();
                    boolean isHttps = "https".equalsIgnoreCase(uri.getScheme());
                    int port = uri.getPort() != -1 ? uri.getPort() : (isHttps ? 443 : 80);

                    boolean isCloud = host != null && host.contains("myartsonline.com");
                    int socketTimeout = isCloud ? 2500 : 350;
                    int httpTimeout = isCloud ? Math.max(timeoutMs, 4000) : timeoutMs;

                    if (host != null && isPortOpen(host, port, socketTimeout)) {
                        if (verifyHttpServer(candidate, httpTimeout)) {
                            if (found.compareAndSet(false, true)) {
                                resultUrl[0] = candidate;
                            }
                        }
                    }
                } catch (Exception ignored) {
                } finally {
                    latch.countDown();
                }
            });
        }

        try {
            long deadline = System.currentTimeMillis() + (timeoutMs + 500);
            while (!found.get() && System.currentTimeMillis() < deadline && latch.getCount() > 0) {
                Thread.sleep(20);
            }
        } catch (InterruptedException ignored) {}

        pool.shutdownNow();
        return resultUrl[0];
    }

    /**
     * Priority list of known fast candidates.
     */
    public static List<String> getFastCandidateUrls(Context context) {
        Set<String> candidates = new LinkedHashSet<>();

        // 1. Last known working URL persisted from previous successful run
        if (context != null) {
            SharedPreferences prefs = context.getSharedPreferences(Constants.PREF_NAME_SETTINGS, Context.MODE_PRIVATE);
            String cached = prefs.getString(KEY_AUTO_WORKING_URL, null);
            if (cached != null && !cached.trim().isEmpty()) {
                candidates.add(formatUrl(cached));
            }
        }

        // 2. Production Live Cloud Endpoint (AwardSpace Cloud Hosting)
        candidates.add(Constants.BASE_URL_AWARDSPACE);
        candidates.add(Constants.BASE_URL_PROD);

        // 3. Active PC Wi-Fi LAN address
        candidates.add(Constants.BASE_URL_LAN);
        candidates.add(Constants.BASE_URL_LAN_ALT);
        candidates.add(Constants.BASE_URL_LAN_ALT2);

        // 3. Detected Wi-Fi Gateway IP (Hotspot router or Wi-Fi gateway)
        String gatewayIp = getGatewayIp(context);
        if (gatewayIp != null && !gatewayIp.equals("0.0.0.0")) {
            candidates.add("http://" + gatewayIp + "/" + API_SUBPATH);
        }

        // 4. Wi-Fi DHCP Server IP (In PC mobile hotspot mode, PC is the DHCP server)
        String dhcpServerIp = getDhcpServerIp(context);
        if (dhcpServerIp != null && !dhcpServerIp.equals("0.0.0.0")) {
            candidates.add("http://" + dhcpServerIp + "/" + API_SUBPATH);
        }

        // 5. USB ADB Reverse Loopback port 8080 (for direct USB tethering / debugging)
        candidates.add(Constants.BASE_URL_LOOPBACK);

        // 6. Android Emulator host loopback address
        if (Constants.isEmulator()) {
            candidates.add(Constants.BASE_URL_EMULATOR);
        }

        // 7. Mobile Hotspot default Gateways
        candidates.add("http://192.168.137.1/" + API_SUBPATH);
        candidates.add("http://192.168.43.1/" + API_SUBPATH);
        candidates.add(Constants.BASE_URL_LAN_HOTSPOT);

        // 8. Standard localhost port 80
        candidates.add("http://127.0.0.1/" + API_SUBPATH);
        candidates.add("http://192.168.1.1/" + API_SUBPATH);

        return new ArrayList<>(candidates);
    }

    /**
     * Parallel Subnet Scanner:
     * Scans 254 IPs using 64 worker threads with 100ms socket timeout.
     * Completes in ~300-500ms.
     */
    private static String scanSubnetForServer(String subnetPrefix, DiscoveryCallback callback) {
        int threads = 64;
        ExecutorService scanPool = Executors.newFixedThreadPool(threads);
        final AtomicBoolean found = new AtomicBoolean(false);
        final String[] resultUrl = new String[1];
        final CountDownLatch latch = new CountDownLatch(254);
        final int[] scannedCount = {0};

        for (int i = 1; i <= 254; i++) {
            final int hostIndex = i;
            final String hostIp = subnetPrefix + hostIndex;

            scanPool.execute(() -> {
                try {
                    if (found.get()) return;

                    // Fast TCP socket connect check on port 80 (timeout: 100ms)
                    if (isPortOpen(hostIp, 80, 100)) {
                        String candidate = "http://" + hostIp + "/" + API_SUBPATH;
                        if (verifyHttpServer(candidate, 500)) {
                            if (found.compareAndSet(false, true)) {
                                resultUrl[0] = candidate;
                                Log.i(TAG, "Subnet scan DISCOVERED active IKIMINA server at: " + candidate);
                            }
                        }
                    }
                } catch (Exception ignored) {
                } finally {
                    latch.countDown();
                    synchronized (scannedCount) {
                        scannedCount[0]++;
                        if (callback != null && scannedCount[0] % 25 == 0) {
                            int count = scannedCount[0];
                            mainHandler.post(() -> callback.onProgress(count, 254, hostIp));
                        }
                    }
                }
            });
        }

        try {
            // Wait up to 1000ms for scan to complete or finding a match
            long deadline = System.currentTimeMillis() + 1000;
            while (!found.get() && System.currentTimeMillis() < deadline && latch.getCount() > 0) {
                Thread.sleep(20);
            }
        } catch (InterruptedException ignored) {}

        scanPool.shutdownNow();
        return resultUrl[0];
    }

    /**
     * Checks if a TCP port is open with short timeout.
     */
    private static boolean isPortOpen(String ip, int port, int timeoutMs) {
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(ip, port), timeoutMs);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    /**
     * Verifies that the endpoint is genuinely running the IKIMINA PHP REST API
     * (and not a Wi-Fi router admin page, printer, or unrelated web server).
     */
    public static boolean verifyHttpServer(String baseUrl, int timeoutMs) {
        if (baseUrl == null) return false;
        String testUrl = baseUrl.endsWith("/")
                ? baseUrl + "api/locations/provinces"
                : baseUrl + "/api/locations/provinces";

        HttpURLConnection conn = null;
        try {
            URL url = new URL(testUrl);
            conn = (HttpURLConnection) url.openConnection();
            conn.setConnectTimeout(timeoutMs);
            conn.setReadTimeout(timeoutMs);
            conn.setRequestMethod("GET");
            conn.setRequestProperty("Accept", "application/json");

            int code = conn.getResponseCode();
            if (code == 200 || code == 401 || code == 403) {
                try (BufferedReader reader = new BufferedReader(new InputStreamReader(
                        code == 200 ? conn.getInputStream() : conn.getErrorStream()))) {
                    StringBuilder sb = new StringBuilder();
                    String line;
                    while ((line = reader.readLine()) != null) {
                        sb.append(line);
                        if (sb.length() > 250) break;
                    }
                    String body = sb.toString().toLowerCase(Locale.US);
                    // Verify IKIMINA signature keywords
                    return body.contains("provinces") || body.contains("success") || body.contains("ikimina");
                }
            }
        } catch (Exception ignored) {
        } finally {
            if (conn != null) conn.disconnect();
        }
        return false;
    }

    public static List<String> getCandidateSubnetPrefixes(Context context) {
        Set<String> prefixes = new LinkedHashSet<>();

        // 1. Get explicit Wi-Fi and hotspot device IPs
        List<String> deviceIps = getLocalDeviceIpAddresses(context);
        for (String ip : deviceIps) {
            String prefix = getSubnetPrefix(ip);
            if (prefix != null) {
                prefixes.add(prefix);
                // On class B / 172.16.X.X enterprise lab networks (/20), adjacent octets are common
                if (ip.startsWith("172.16.")) {
                    prefixes.add("172.16.12.");
                    prefixes.add("172.16.11.");
                    prefixes.add("172.16.0.");
                    prefixes.add("172.16.1.");
                }
            }
        }

        // 2. Wi-Fi Gateway prefix
        String gateway = getGatewayIp(context);
        if (gateway != null) {
            String gp = getSubnetPrefix(gateway);
            if (gp != null) prefixes.add(gp);
        }

        // 3. DHCP Server prefix
        String dhcpServer = getDhcpServerIp(context);
        if (dhcpServer != null) {
            String dp = getSubnetPrefix(dhcpServer);
            if (dp != null) prefixes.add(dp);
        }

        // 4. Default fallback subnets (Active LAN subnets prioritized)
        prefixes.add("172.16.11.");
        prefixes.add("172.16.10.");
        prefixes.add("172.16.12.");
        prefixes.add("192.168.43.");
        prefixes.add("192.168.137.");
        prefixes.add("192.168.1.");

        return new ArrayList<>(prefixes);
    }

    public static List<String> getLocalDeviceIpAddresses(Context context) {
        Set<String> ips = new LinkedHashSet<>();

        // 1. WifiManager explicitly returns the Wi-Fi assigned IPv4
        if (context != null) {
            try {
                WifiManager wm = (WifiManager) context.getApplicationContext().getSystemService(Context.WIFI_SERVICE);
                if (wm != null && wm.getConnectionInfo() != null) {
                    int ip = wm.getConnectionInfo().getIpAddress();
                    if (ip != 0) {
                        ips.add(String.format(Locale.US, "%d.%d.%d.%d",
                                (ip & 0xFF), ((ip >> 8) & 0xFF), ((ip >> 16) & 0xFF), ((ip >> 24) & 0xFF)));
                    }
                }
            } catch (Exception ignored) {}
        }

        // 2. NetworkInterfaces: filter for WLAN, ETH, AP, RNDIS and ignore cellular modems (ccmni, rmnet)
        try {
            List<NetworkInterface> interfaces = Collections.list(NetworkInterface.getNetworkInterfaces());
            for (NetworkInterface intf : interfaces) {
                String name = intf.getName().toLowerCase(Locale.US);
                if (name.startsWith("ccmni") || name.startsWith("rmnet") || name.startsWith("pdp")
                        || name.startsWith("lo") || name.startsWith("tun") || name.startsWith("dummy")) {
                    continue; // Skip cellular data to avoid scanning telecom carrier subnets
                }

                for (InetAddress addr : Collections.list(intf.getInetAddresses())) {
                    if (!addr.isLoopbackAddress() && addr instanceof Inet4Address) {
                        String sAddr = addr.getHostAddress();
                        if (sAddr != null && !sAddr.startsWith("127.") && !sAddr.startsWith("169.254.")) {
                            ips.add(sAddr);
                        }
                    }
                }
            }
        } catch (Exception ignored) {}

        return new ArrayList<>(ips);
    }

    public static String getDeviceIpAddress() {
        List<String> list = getLocalDeviceIpAddresses(null);
        return (!list.isEmpty()) ? list.get(0) : null;
    }

    public static String getSubnetPrefix(String ip) {
        if (ip == null) return null;
        int lastDot = ip.lastIndexOf('.');
        if (lastDot > 0) {
            return ip.substring(0, lastDot + 1);
        }
        return null;
    }

    public static String getGatewayIp(Context context) {
        if (context == null) return null;
        try {
            WifiManager wm = (WifiManager) context.getApplicationContext().getSystemService(Context.WIFI_SERVICE);
            if (wm != null) {
                DhcpInfo dhcp = wm.getDhcpInfo();
                if (dhcp != null && dhcp.gateway != 0) {
                    int g = dhcp.gateway;
                    return String.format(Locale.US, "%d.%d.%d.%d",
                            (g & 0xFF), ((g >> 8) & 0xFF), ((g >> 16) & 0xFF), ((g >> 24) & 0xFF));
                }
            }
        } catch (Exception ignored) {}
        return null;
    }

    public static String getDhcpServerIp(Context context) {
        if (context == null) return null;
        try {
            WifiManager wm = (WifiManager) context.getApplicationContext().getSystemService(Context.WIFI_SERVICE);
            if (wm != null) {
                DhcpInfo dhcp = wm.getDhcpInfo();
                if (dhcp != null && dhcp.serverAddress != 0) {
                    int s = dhcp.serverAddress;
                    return String.format(Locale.US, "%d.%d.%d.%d",
                            (s & 0xFF), ((s >> 8) & 0xFF), ((s >> 16) & 0xFF), ((s >> 24) & 0xFF));
                }
            }
        } catch (Exception ignored) {}
        return null;
    }

    public static void saveWorkingUrl(Context context, String url) {
        if (context == null || url == null || url.trim().isEmpty()) return;
        String formatted = formatUrl(url);
        SharedPreferences prefs = context.getSharedPreferences(Constants.PREF_NAME_SETTINGS, Context.MODE_PRIVATE);
        prefs.edit().putString(KEY_AUTO_WORKING_URL, formatted).apply();
    }

    public static String formatUrl(String raw) {
        if (raw == null) return "";
        String trimmed = raw.trim();
        return trimmed.endsWith("/") ? trimmed : trimmed + "/";
    }
}
