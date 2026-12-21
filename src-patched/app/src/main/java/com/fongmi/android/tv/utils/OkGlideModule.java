package com.fongmi.android.tv.utils;

import android.content.Context;
import android.util.Log;

import androidx.annotation.NonNull;

import com.bumptech.glide.Glide;
import com.bumptech.glide.GlideBuilder;
import com.bumptech.glide.Registry;
import com.bumptech.glide.annotation.GlideModule;
import com.bumptech.glide.integration.okhttp3.OkHttpUrlLoader;
import com.bumptech.glide.load.DecodeFormat;
import com.bumptech.glide.load.engine.cache.LruResourceCache;
import com.bumptech.glide.load.engine.cache.MemorySizeCalculator;
import com.bumptech.glide.load.engine.bitmap_recycle.LruBitmapPool;
import com.bumptech.glide.load.model.GlideUrl;
import com.bumptech.glide.module.AppGlideModule;
import com.bumptech.glide.request.RequestOptions;
import com.github.catvod.net.OkHttp;

import java.io.InputStream;

@GlideModule
public class OkGlideModule extends AppGlideModule {

    /**
     * 老设备（1GB 内存的 ARM32 电视/盒子）上 Glide 默认配置的瓶颈：
     * <ul>
     *   <li>默认解码格式 ARGB_8888，每像素 4 字节。海报墙一屏十几张 720p 海报就是几十 MB。</li>
     *   <li>默认内存缓存与 BitmapPool 按 {@code MemorySizeCalculator} 推算，在内存充裕的机器上能到几十 MB，
     *       但在低内存设备上加上 ARGB_8888 很容易触发 OOM，表现为海报墙滑动闪退或整页变白。</li>
     * </ul>
     * 这里把解码格式改成 RGB_565（每像素 2 字节，内存直接减半），并把缓存上下限压到 16MB。
     * <p>
     * RGB_565 的代价是色深从 24 位降到 16 位，在电视观看距离下肉眼基本不可分辨；
     * 而 ARGB_8888 的 alpha 通道对 JPEG 海报毫无用处（海报不透明），属于纯浪费。
     */
    private static final int CACHE_BYTES = 16 * 1024 * 1024;

    @Override
    public void applyOptions(@NonNull Context context, @NonNull GlideBuilder builder) {
        builder.setLogLevel(Log.ERROR);
        builder.setDefaultRequestOptions(new RequestOptions().format(DecodeFormat.PREFER_RGB_565));
        // 不直接用固定值，而是对系统推荐值取小：在高内存机上是 16MB，在极低内存机上
        // 仍会进一步收缩，避免把缓存开得比可用内存还大反而加重 GC 压力。
        MemorySizeCalculator calculator = new MemorySizeCalculator.Builder(context).build();
        builder.setMemoryCache(new LruResourceCache(Math.min(calculator.getMemoryCacheSize(), CACHE_BYTES)));
        builder.setBitmapPool(new LruBitmapPool(Math.min(calculator.getBitmapPoolSize(), CACHE_BYTES)));
    }

    @Override
    public void registerComponents(@NonNull Context context, @NonNull Glide glide, Registry registry) {
        registry.replace(GlideUrl.class, InputStream.class, new OkHttpUrlLoader.Factory(OkHttp.client()));
    }
}