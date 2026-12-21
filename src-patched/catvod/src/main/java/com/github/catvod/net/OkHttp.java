package com.github.catvod.net;

import android.annotation.SuppressLint;

import androidx.collection.ArrayMap;

import com.github.catvod.net.interceptor.AuthInterceptor;
import com.github.catvod.net.interceptor.RequestInterceptor;
import com.github.catvod.net.interceptor.ResponseInterceptor;
import com.github.catvod.utils.Auth;
import com.google.common.net.HttpHeaders;

import java.io.IOException;
import java.net.InetAddress;
import java.net.Proxy;
import java.net.Socket;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.security.cert.X509Certificate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.TimeUnit;

import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLSocket;
import javax.net.ssl.SSLSocketFactory;
import javax.net.ssl.TrustManager;
import javax.net.ssl.X509TrustManager;

import okhttp3.Call;
import okhttp3.ConnectionPool;
import okhttp3.Dispatcher;
import okhttp3.Dns;
import okhttp3.FormBody;
import okhttp3.Headers;
import okhttp3.HttpUrl;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

public class OkHttp {

    private static final long TIMEOUT = TimeUnit.SECONDS.toMillis(30);

    private final ResponseInterceptor responseInterceptor = new ResponseInterceptor();
    private final RequestInterceptor requestInterceptor = new RequestInterceptor();
    private final AuthInterceptor authInterceptor = new AuthInterceptor();
    private final OkDns dns = new OkDns();
    private OkAuthenticator authenticator;
    private OkProxySelector selector;
    private OkHttpClient client;
    private OkHttpClient player;

    public static OkHttp get() {
        return Loader.INSTANCE;
    }

    public static OkDns dns() {
        return get().dns;
    }

    public static ResponseInterceptor responseInterceptor() {
        return get().responseInterceptor;
    }

    public static RequestInterceptor requestInterceptor() {
        return get().requestInterceptor;
    }

    public static AuthInterceptor authInterceptor() {
        return get().authInterceptor;
    }

    public static synchronized OkAuthenticator authenticator() {
        if (get().authenticator != null) return get().authenticator;
        return get().authenticator = new OkAuthenticator(selector());
    }

    public static synchronized OkProxySelector selector() {
        if (get().selector != null) return get().selector;
        return get().selector = new OkProxySelector();
    }

    public static synchronized OkHttpClient client() {
        if (get().client != null) return get().client;
        return get().client = getBuilder().build();
    }

    public static synchronized OkHttpClient player() {
        if (get().player != null) return get().player;
        return get().player = isolatedBuilder().build();
    }

    public static Call.Factory player(Auth.Context auth) {
        OkHttpClient client = player();
        return auth == null ? client : request -> client.newCall(applyAuth(request, auth));
    }

    static Request applyAuth(Request request, Auth.Context auth) {
        String authorization = request.header(HttpHeaders.AUTHORIZATION);
        Map<String, String> headers = authorization == null ? Map.of() : Map.of(HttpHeaders.AUTHORIZATION, authorization);
        String url = auth.getUrl(request.url().toString(), headers);
        Request.Builder builder = request.newBuilder().url(url).tag(Auth.Context.class, auth);
        auth.getHeaders(url, headers).forEach(builder::header);
        return builder.build();
    }

    public static OkHttpClient client(long timeout) {
        return client().newBuilder().connectTimeout(timeout, TimeUnit.MILLISECONDS).readTimeout(timeout, TimeUnit.MILLISECONDS).writeTimeout(timeout, TimeUnit.MILLISECONDS).build();
    }

    public static OkHttpClient noRedirect() {
        return noRedirect(TIMEOUT);
    }

    public static OkHttpClient noRedirect(long timeout) {
        return noRedirectBuilder().connectTimeout(timeout, TimeUnit.MILLISECONDS).readTimeout(timeout, TimeUnit.MILLISECONDS).writeTimeout(timeout, TimeUnit.MILLISECONDS).build();
    }

    public static OkHttpClient.Builder noRedirectBuilder() {
        return noRedirectBuilder(client().newBuilder());
    }

    static OkHttpClient.Builder noRedirectBuilder(OkHttpClient.Builder builder) {
        builder.followRedirects(false).followSslRedirects(false);
        builder.interceptors().removeIf(item -> item instanceof ProxyRedirectInterceptor);
        builder.networkInterceptors().replaceAll(item -> item instanceof ResponseInterceptor response ? response::interceptWithoutRedirects : item);
        return builder;
    }

    public static OkHttpClient.Builder isolatedBuilder() {
        return client().newBuilder().dispatcher(new Dispatcher()).connectionPool(new ConnectionPool());
    }

    public static OkHttpClient.Builder loopbackBuilder() {
        OkHttpClient.Builder builder = isolatedBuilder().proxy(Proxy.NO_PROXY).dns(Dns.SYSTEM).followRedirects(false).followSslRedirects(false);
        builder.interceptors().clear();
        builder.networkInterceptors().clear();
        return builder;
    }

    public static OkHttpClient client(boolean redirect, long timeout) {
        return redirect ? client(timeout) : noRedirect(timeout);
    }

    public static String string(String url) {
        if (!url.startsWith("http")) return "";
        try (Response res = newCall(url).execute()) {
            return res.body().string();
        } catch (Exception e) {
            e.printStackTrace();
            return "";
        }
    }

    public static String string(String url, Map<String, String> headers) {
        if (!url.startsWith("http")) return "";
        try (Response res = newCall(url, headers).execute()) {
            return res.body().string();
        } catch (Exception e) {
            e.printStackTrace();
            return "";
        }
    }

    public static Call newCall(String url) {
        return client().newCall(new Request.Builder().url(url).build());
    }

    public static Call newCall(String url, String tag) {
        return client().newCall(new Request.Builder().url(url).tag(tag).build());
    }

    public static Call newCall(OkHttpClient client, String url) {
        return client.newCall(new Request.Builder().url(url).build());
    }

    public static Call newCall(OkHttpClient client, String url, String tag) {
        return client.newCall(new Request.Builder().url(url).tag(tag).build());
    }

    public static Call newCall(String url, Map<String, String> headers) {
        return client().newCall(new Request.Builder().url(url).headers(Headers.of(headers)).build());
    }

    public static Call newCall(String url, Map<String, String> headers, Auth.Context auth) {
        return client().newCall(new Request.Builder().url(url).headers(Headers.of(headers)).tag(Auth.Context.class, auth).build());
    }

    public static Call newCall(String url, Map<String, String> headers, ArrayMap<String, String> params) {
        return client().newCall(new Request.Builder().url(buildUrl(url, params)).headers(Headers.of(headers)).build());
    }

    public static Call newCall(String url, Map<String, String> headers, RequestBody body) {
        return client().newCall(new Request.Builder().url(url).headers(Headers.of(headers)).post(body).build());
    }

    public static Call newCall(String url, RequestBody body, String tag) {
        return client().newCall(new Request.Builder().url(url).post(body).tag(tag).build());
    }

    public static Call newCall(OkHttpClient client, String url, RequestBody body) {
        return client.newCall(new Request.Builder().url(url).post(body).build());
    }

    public static void cancel(String tag) {
        cancel(client(), tag);
    }

    public static void cancel(OkHttpClient client, String tag) {
        for (Call call : client.dispatcher().queuedCalls()) if (tag.equals(call.request().tag())) call.cancel();
        for (Call call : client.dispatcher().runningCalls()) if (tag.equals(call.request().tag())) call.cancel();
    }

    public static void cancelAll() {
        cancelAll(client());
    }

    public static void cancelAll(OkHttpClient client) {
        client.dispatcher().cancelAll();
    }

    public static FormBody toBody(ArrayMap<String, String> params) {
        FormBody.Builder body = new FormBody.Builder();
        for (Map.Entry<String, String> entry : params.entrySet()) body.add(entry.getKey(), entry.getValue());
        return body.build();
    }

    private static HttpUrl buildUrl(String url, ArrayMap<String, String> params) {
        HttpUrl.Builder builder = Objects.requireNonNull(HttpUrl.parse(url)).newBuilder();
        for (Map.Entry<String, String> entry : params.entrySet()) builder.addQueryParameter(entry.getKey(), entry.getValue());
        return builder.build();
    }

    private static OkHttpClient.Builder getBuilder() {
        OkProxySelector selector = selector();
        ResponseInterceptor response = responseInterceptor();
        X509TrustManager trustManager = trustAllCertificates();
        return new OkHttpClient.Builder()
                .addInterceptor(requestInterceptor())
                .addInterceptor(authInterceptor())
                .addInterceptor(new ProxyRedirectInterceptor(selector, true))
                .addInterceptor(response::interceptWebSocket)
                .addNetworkInterceptor(response)
                .connectTimeout(TIMEOUT, TimeUnit.MILLISECONDS)
                .readTimeout(TIMEOUT, TimeUnit.MILLISECONDS)
                .writeTimeout(TIMEOUT, TimeUnit.MILLISECONDS)
                .dns(dns())
                .proxySelector(selector)
                .proxyAuthenticator(authenticator())
                .hostnameVerifier((hostname, session) -> true)
                .sslSocketFactory(createSslSocketFactory(trustManager), trustManager)
                .followRedirects(false);
    }

    private static SSLSocketFactory createSslSocketFactory(X509TrustManager trustManager) {
        try {
            // API 19 上 "TLS" 协商上限停在 TLS 1.1，而现代站点几乎只开 1.2+，
            // 直接握手会被对端以 protocol_version 断掉。这里显式把 TLSv1.2 加进启用列表。
            // 老系统的 SSLSocketFactory 默认不启用 1.2，但底层实现是支持的（Conscrypt/OpenSSL），
            // 只需 setEnabledProtocols 打开它——这是官方 SDK 文档给出的做法，不需要换 TLS 栈。
            SSLContext context = SSLContext.getInstance("TLS");
            context.init(null, new TrustManager[]{trustManager}, new SecureRandom());
            return new Tls12SocketFactory(context.getSocketFactory());
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Unable to initialize TLS", e);
        }
    }

    /**
     * 在握手前把 TLSv1.2 加进 SSLSocket 的启用协议列表。
     * <p>
     * 保留设备原本已启用的协议（TLSv1/1.1）作为回退，只是把 1.2 追加进去，
     * 因此对新系统（本身已默认启用 1.2）是幂等的，对 API 19 则是把被默认关闭的 1.2 打开。
     */
    private static final class Tls12SocketFactory extends SSLSocketFactory {

        private static final String TLS_1_2 = "TLSv1.2";

        private final SSLSocketFactory delegate;

        Tls12SocketFactory(SSLSocketFactory delegate) {
            this.delegate = delegate;
        }

        @Override
        public String[] getDefaultCipherSuites() {
            return delegate.getDefaultCipherSuites();
        }

        @Override
        public String[] getSupportedCipherSuites() {
            return delegate.getSupportedCipherSuites();
        }

        @Override
        public Socket createSocket() throws IOException {
            return configure(delegate.createSocket());
        }

        @Override
        public Socket createSocket(Socket socket, String host, int port, boolean autoClose) throws IOException {
            return configure(delegate.createSocket(socket, host, port, autoClose));
        }

        @Override
        public Socket createSocket(String host, int port) throws IOException {
            return configure(delegate.createSocket(host, port));
        }

        @Override
        public Socket createSocket(String host, int port, InetAddress localHost, int localPort) throws IOException {
            return configure(delegate.createSocket(host, port, localHost, localPort));
        }

        @Override
        public Socket createSocket(InetAddress host, int port) throws IOException {
            return configure(delegate.createSocket(host, port));
        }

        @Override
        public Socket createSocket(InetAddress address, int port, InetAddress localAddress, int localPort) throws IOException {
            return configure(delegate.createSocket(address, port, localAddress, localPort));
        }

        private Socket configure(Socket socket) {
            if (!(socket instanceof SSLSocket ssl)) return socket;
            String[] supported = ssl.getSupportedProtocols();
            if (supported == null || !Arrays.asList(supported).contains(TLS_1_2)) return socket;
            List<String> enabled = new ArrayList<>(Arrays.asList(ssl.getEnabledProtocols()));
            if (!enabled.contains(TLS_1_2)) {
                enabled.add(TLS_1_2);
                try {
                    ssl.setEnabledProtocols(enabled.toArray(new String[0]));
                } catch (IllegalArgumentException ignored) {
                    // 个别 ROM 的 SSLSocket 实现会拒绝追加，此时退回系统默认行为。
                }
            }
            return socket;
        }
    }

    @SuppressLint({"TrustAllX509TrustManager", "CustomX509TrustManager"})
    private static X509TrustManager trustAllCertificates() {
        return new X509TrustManager() {
            @Override
            public void checkClientTrusted(X509Certificate[] chain, String authType) {
            }

            @Override
            public void checkServerTrusted(X509Certificate[] chain, String authType) {
            }

            @Override
            public X509Certificate[] getAcceptedIssuers() {
                return new X509Certificate[0];
            }
        };
    }

    public void clear() {
        cancelAll();
        dns().clear();
        selector().clear();
        authInterceptor().clear();
        requestInterceptor().clear();
        responseInterceptor().clear();
    }

    private static class Loader {
        static final OkHttp INSTANCE = new OkHttp();
    }
}
