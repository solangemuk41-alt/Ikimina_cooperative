package com.example.ikimina.util;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.graphics.Rect;
import android.os.Handler;
import android.os.Looper;
import android.util.Base64;
import android.util.LruCache;
import android.widget.ImageView;

import com.example.ikimina.R;
import com.example.ikimina.data.api.ApiClient;

import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * High-performance, lightweight Image Loader for IKIMINA profiles.
 * Automatically crops pictures into smooth circles matching user icon drawables.
 * If a picture is available, it smoothly replaces the user icon.
 * If no picture is available or if loading fails, it preserves the default user icon.
 */
public final class ImageLoaderHelper {

    private static final int CACHE_SIZE = (int) (Runtime.getRuntime().maxMemory() / 1024) / 8;
    private static final LruCache<String, Bitmap> memoryCache = new LruCache<String, Bitmap>(CACHE_SIZE) {
        @Override
        protected int sizeOf(String key, Bitmap bitmap) {
            return bitmap.getByteCount() / 1024;
        }
    };

    private static final ExecutorService executor = Executors.newFixedThreadPool(3);
    private static final Handler mainHandler = new Handler(Looper.getMainLooper());

    private ImageLoaderHelper() {}

    public static void loadImage(String photoSource, ImageView imageView) {
        loadImage(photoSource, imageView, R.drawable.ic_member_avatar);
    }

    public static void clearCache() {
        memoryCache.evictAll();
    }

    public static void loadImage(String photoSource, ImageView imageView, int placeholderResId) {
        if (imageView == null) return;

        if (photoSource == null || photoSource.trim().isEmpty() || "null".equalsIgnoreCase(photoSource.trim())) {
            imageView.setTag(null);
            imageView.setImageResource(placeholderResId);
            return;
        }

        String source = photoSource.trim();

        // 1. Base64 Data URI
        if (source.startsWith("data:image/")) {
            try {
                int commaIdx = source.indexOf(",");
                String b64 = commaIdx >= 0 ? source.substring(commaIdx + 1) : source;
                byte[] decoded = Base64.decode(b64, Base64.DEFAULT);
                Bitmap raw = BitmapFactory.decodeByteArray(decoded, 0, decoded.length);
                if (raw != null) {
                    Bitmap circular = getCircularBitmap(raw);
                    imageView.setImageBitmap(circular != null ? circular : raw);
                    return;
                }
            } catch (Exception ignored) {}
            imageView.setImageResource(placeholderResId);
            return;
        }

        // 2. Raw Base64 string without data prefix
        if (source.length() > 200 && !source.startsWith("http") && !source.startsWith("/")) {
            try {
                byte[] decoded = Base64.decode(source, Base64.DEFAULT);
                Bitmap raw = BitmapFactory.decodeByteArray(decoded, 0, decoded.length);
                if (raw != null) {
                    Bitmap circular = getCircularBitmap(raw);
                    imageView.setImageBitmap(circular != null ? circular : raw);
                    return;
                }
            } catch (Exception ignored) {}
            imageView.setImageResource(placeholderResId);
            return;
        }

        // 3. Remote URL
        final String fullUrl;
        if (source.startsWith("http://") || source.startsWith("https://")) {
            fullUrl = source;
        } else {
            String base = ApiClient.getActiveBaseUrl();
            String origin = base;
            try {
                URL u = new URL(base);
                int port = u.getPort();
                origin = u.getProtocol() + "://" + u.getHost() + (port != -1 ? ":" + port : "");
            } catch (Exception ignored) {}

            String cleanedSource = source.replaceFirst("^/ikimina_api/", "/");
            if (cleanedSource.startsWith("/public/")) {
                fullUrl = origin + cleanedSource;
            } else if (cleanedSource.startsWith("public/")) {
                fullUrl = origin + "/" + cleanedSource;
            } else if (cleanedSource.startsWith("/uploads/")) {
                fullUrl = origin + "/public" + cleanedSource;
            } else if (cleanedSource.startsWith("uploads/")) {
                fullUrl = origin + "/public/" + cleanedSource;
            } else if (cleanedSource.startsWith("/")) {
                fullUrl = origin + "/public" + cleanedSource;
            } else {
                fullUrl = origin + "/public/" + cleanedSource;
            }
        }

        // Check cache
        Bitmap cached = memoryCache.get(fullUrl);
        if (cached != null) {
            imageView.setImageBitmap(cached);
            return;
        }

        // Set tag to prevent race condition when recycled
        imageView.setTag(fullUrl);
        imageView.setImageResource(placeholderResId);

        executor.execute(() -> {
            Bitmap downloaded = null;
            try {
                URL url = new URL(fullUrl);
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                conn.setConnectTimeout(8000);
                conn.setReadTimeout(12000);
                conn.setDoInput(true);
                conn.connect();
                if (conn.getResponseCode() == HttpURLConnection.HTTP_OK) {
                    InputStream input = conn.getInputStream();
                    downloaded = BitmapFactory.decodeStream(input);
                    input.close();
                }
                conn.disconnect();
            } catch (Exception ignored) {}

            final Bitmap rawDownloaded = downloaded;
            if (rawDownloaded != null) {
                Bitmap circular = getCircularBitmap(rawDownloaded);
                final Bitmap finalBitmap = circular != null ? circular : rawDownloaded;
                memoryCache.put(fullUrl, finalBitmap);
                mainHandler.post(() -> {
                    if (fullUrl.equals(imageView.getTag())) {
                        imageView.setImageBitmap(finalBitmap);
                    }
                });
            } else {
                mainHandler.post(() -> {
                    if (fullUrl.equals(imageView.getTag())) {
                        imageView.setImageResource(placeholderResId);
                    }
                });
            }
        });
    }

    /**
     * Crops any arbitrary bitmap into a clean anti-aliased circle.
     */
    public static Bitmap getCircularBitmap(Bitmap bitmap) {
        if (bitmap == null) return null;
        try {
            int width = bitmap.getWidth();
            int height = bitmap.getHeight();
            int size = Math.min(width, height);

            Bitmap output = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
            Canvas canvas = new Canvas(output);

            final Paint paint = new Paint();
            final Rect srcRect = new Rect((width - size) / 2, (height - size) / 2, (width + size) / 2, (height + size) / 2);
            final Rect destRect = new Rect(0, 0, size, size);

            paint.setAntiAlias(true);
            canvas.drawARGB(0, 0, 0, 0);
            canvas.drawCircle(size / 2f, size / 2f, size / 2f, paint);
            paint.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.SRC_IN));
            canvas.drawBitmap(bitmap, srcRect, destRect, paint);
            return output;
        } catch (Exception e) {
            return bitmap;
        }
    }
}
