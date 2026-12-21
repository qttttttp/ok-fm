package com.fongmi.android.tv.player.media;

import android.content.ContentResolver;
import android.content.Context;
import android.content.res.Resources;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.os.Build;
import android.util.TypedValue;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.media3.common.util.BitmapLoader;
import androidx.media3.datasource.BitmapUtil;
import androidx.media3.datasource.DataSource;
import androidx.media3.datasource.DataSourceBitmapLoader;
import androidx.media3.datasource.DataSourceUtil;
import androidx.media3.datasource.DataSpec;
import androidx.media3.datasource.DefaultDataSource;

import com.bumptech.glide.load.model.GlideUrl;
import com.fongmi.android.tv.utils.ImgUtil;
import com.github.catvod.net.OkHttp;
import com.github.catvod.utils.Task;
import com.github.catvod.utils.UriUtil;
import com.google.common.util.concurrent.Futures;
import com.google.common.util.concurrent.ListenableFuture;
import com.google.common.util.concurrent.ListeningExecutorService;

import java.io.IOException;
import java.util.List;
import java.util.Objects;

public final class ArtworkBitmapLoader implements BitmapLoader {

    private static final int MAX_ARTWORK_BYTES = 16 * 1024 * 1024;

    private final BitmapLoader decoder;
    private final OkHttpBitmapLoader http;
    private final Context context;

    public ArtworkBitmapLoader(Context context) {
        this.context = context.getApplicationContext();
        decoder = new LimitedBitmapLoader(this.context, bitmapDimensionLimit(this.context) * 2 - 1);
        http = new OkHttpBitmapLoader(decoder, MAX_ARTWORK_BYTES);
    }

    @Override
    public boolean supportsMimeType(@NonNull String mimeType) {
        return decoder.supportsMimeType(mimeType);
    }

    @NonNull
    @Override
    public ListenableFuture<Bitmap> decodeBitmap(@NonNull byte[] data) {
        return decoder.decodeBitmap(data);
    }

    @NonNull
    @Override
    public ListenableFuture<Bitmap> loadBitmap(@NonNull Uri uri) {
        try {
            if (ContentResolver.SCHEME_ANDROID_RESOURCE.equals(uri.getScheme()) && context.getPackageName().equals(uri.getAuthority())) return Task.executor().submit(() -> loadResource(uri));
            Object model = ImgUtil.getUrl(uri.toString());
            if (!(model instanceof GlideUrl url)) return decoder.loadBitmap(uri);
            String scheme = UriUtil.scheme(url.toStringUrl());
            if (!"http".equals(scheme) && !"https".equals(scheme)) return decoder.loadBitmap(uri);
            return http.loadBitmap(OkHttp.newCall(url.toStringUrl(), url.getHeaders()));
        } catch (RuntimeException error) {
            return Futures.immediateFailedFuture(error);
        }
    }

    /**
     * Returns the maximum dimension of a bitmap (width or height) that media3 accepts.
     *
     * <p>Back-ported from media3 1.9.0's {@code MediaSession.getBitmapDimensionLimit(Context)},
     * which does not exist in 1.4.1. The value is {@code config_mediaMetadataBitmapMaxSize}
     * (falling back to the screen width) and, below API 27, at least 320dp because
     * {@code NotificationCompat} scales large icons at that size.
     */
    private static int bitmapDimensionLimit(Context context) {
        Resources res = Resources.getSystem();
        int maxSize = res.getDisplayMetrics().widthPixels;
        try {
            int id = res.getIdentifier("config_mediaMetadataBitmapMaxSize", "dimen", "android");
            maxSize = res.getDimensionPixelSize(id);
        } catch (Resources.NotFoundException ignored) {
            // Resource is not public; keep the screen width.
        }
        if (Build.VERSION.SDK_INT < 27) {
            int notificationCompatMaxSize = (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, 320, context.getResources().getDisplayMetrics());
            maxSize = Math.max(maxSize, notificationCompatMaxSize);
        }
        return maxSize;
    }

    /**
     * Back-ports media3 1.5.0's {@code DataSourceBitmapLoader.Builder().setMaximumOutputDimension()},
     * which does not exist in 1.4.1: the 1.4.1 loader has no Builder and decodes without limiting
     * the output size. This wrapper uses the 1.4.1 constructor plus an {@code inSampleSize} pass
     * so large artwork cannot exhaust the heap on low-RAM devices.
     */
    private static final class LimitedBitmapLoader implements BitmapLoader {

        private final DataSourceBitmapLoader delegate;
        private final DataSource.Factory dataSourceFactory;
        private final ListeningExecutorService executor;
        private final int maximumOutputDimension;

        LimitedBitmapLoader(Context context, int maximumOutputDimension) {
            this.delegate = new DataSourceBitmapLoader(context);
            this.dataSourceFactory = new DefaultDataSource.Factory(context);
            this.executor = DataSourceBitmapLoader.DEFAULT_EXECUTOR_SERVICE.get();
            this.maximumOutputDimension = maximumOutputDimension;
        }

        @Override
        public boolean supportsMimeType(@NonNull String mimeType) {
            return delegate.supportsMimeType(mimeType);
        }

        @NonNull
        @Override
        public ListenableFuture<Bitmap> decodeBitmap(@NonNull byte[] data) {
            return executor.submit(() -> decode(data, data.length));
        }

        @NonNull
        @Override
        public ListenableFuture<Bitmap> loadBitmap(@NonNull Uri uri) {
            return executor.submit(() -> load(dataSourceFactory.createDataSource(), uri));
        }

        private Bitmap load(DataSource dataSource, Uri uri) throws IOException {
            try {
                dataSource.open(new DataSpec(uri));
                byte[] data = DataSourceUtil.readToEnd(dataSource);
                return decode(data, data.length);
            } finally {
                dataSource.close();
            }
        }

        private Bitmap decode(byte[] data, int length) throws IOException {
            BitmapFactory.Options options = new BitmapFactory.Options();
            options.inJustDecodeBounds = true;
            BitmapFactory.decodeByteArray(data, 0, length, options);
            int larger = Math.max(options.outWidth, options.outHeight);
            options.inJustDecodeBounds = false;
            options.inSampleSize = 1;
            while (larger > maximumOutputDimension) {
                options.inSampleSize *= 2;
                larger /= 2;
            }
            return BitmapUtil.decode(data, length, options);
        }
    }

    private Bitmap loadResource(Uri uri) {
        List<String> path = uri.getPathSegments();
        int id = path.size() == 1 ? Integer.parseInt(path.get(0)) : context.getResources().getIdentifier(path.get(1), path.get(0), uri.getAuthority());
        Drawable drawable = Objects.requireNonNull(context.getDrawable(id));
        int width = Math.max(1, drawable.getIntrinsicWidth());
        int height = Math.max(1, drawable.getIntrinsicHeight());
        float scale = Math.min(1, (bitmapDimensionLimit(context) * 2 - 1f) / Math.max(width, height));
        Bitmap bitmap = Bitmap.createBitmap(Math.max(1, Math.round(width * scale)), Math.max(1, Math.round(height * scale)), Bitmap.Config.ARGB_8888);
        drawable.setBounds(0, 0, bitmap.getWidth(), bitmap.getHeight());
        drawable.draw(new Canvas(bitmap));
        return bitmap;
    }
}
