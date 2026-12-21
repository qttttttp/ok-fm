package com.github.catvod.net;

import androidx.annotation.NonNull;

import com.github.catvod.utils.Auth;

import java.io.IOException;
import java.net.ProtocolException;

import okhttp3.HttpUrl;
import okhttp3.Interceptor;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;
import okhttp3.ResponseBody;

final class ProxyRedirectInterceptor implements Interceptor {

    private static final int MAX_FOLLOW_UPS = 20;

    private final OkProxySelector selector;
    private final boolean followSslRedirects;

    ProxyRedirectInterceptor(OkProxySelector selector, boolean followSslRedirects) {
        this.selector = selector;
        this.followSslRedirects = followSslRedirects;
    }

    @NonNull
    @Override
    public Response intercept(@NonNull Chain chain) throws IOException {
        Request request = chain.request();
        OkProxySelector.Policy previousPolicy = null;
        Response previousResponse = null;
        int followUpCount = 0;
        while (true) {
            OkProxySelector.Policy policy = selectPolicy(chain, request, previousPolicy);
            request = withPolicy(request, policy, previousPolicy);
            // okhttp 5 的 Chain.withProxySelector(policy) 在 API 19 可用的 3.12.13 里不存在。
            // 改为在 selector 上设置线程级 override：ConnectInterceptor 调用 select() 时
            // 会优先采用该 policy，效果与覆盖 Chain 的 ProxySelector 等价。
            if (policy != null) selector.setOverride(policy);
            Response response;
            try {
                response = chain.proceed(request);
            } finally {
                if (policy != null) selector.clearOverride();
            }
            followUpCount += countFollowUps(response);
            response = withPriorResponse(response, previousResponse);
            checkFollowUps(response, followUpCount);
            NetOptions options = request.tag(NetOptions.class);
            if (options != null && !options.isRedirect()) return response;
            Request followUp = redirect(response, followSslRedirects);
            if (followUp == null) return response;
            RequestBody body = followUp.body();
            if (body != null && body.isOneShot()) return response;
            response.close();
            if (++followUpCount > MAX_FOLLOW_UPS) throw new ProtocolException("Too many follow-up requests: " + followUpCount);
            previousResponse = response.newBuilder().body(ResponseBody.create(null, new byte[0])).build();
            previousPolicy = policy;
            request = followUp;
        }
    }

    private OkProxySelector.Policy selectPolicy(Chain chain, Request request, OkProxySelector.Policy previous) {
        // okhttp 5 的 Chain.getProxy()/getProxySelector() 在 3.12.13 里不存在。
        // 本拦截器的 client 由 getBuilder() 统一装配同一个 selector，且已在
        // noRedirectBuilder()/loopbackBuilder() 中被移除；走到这里时条件恒为真，
        // 故直接按 selector 计算 policy。
        return selector.policy(request.url(), previous);
    }

    private Request withPolicy(Request request, OkProxySelector.Policy policy, OkProxySelector.Policy previous) {
        if (policy == null) return request;
        Request.Builder builder = request.newBuilder();
        if (previous != null && !policy.sharesProxyCredentials(previous)) builder.removeHeader("Proxy-Authorization");
        return builder.tag(OkProxySelector.Policy.class, policy).build();
    }

    private int countFollowUps(Response response) {
        int count = 0;
        for (Response prior = response.priorResponse(); prior != null; prior = prior.priorResponse()) count++;
        return count;
    }

    private void checkFollowUps(Response response, int count) throws ProtocolException {
        if (count <= MAX_FOLLOW_UPS) return;
        response.close();
        throw new ProtocolException("Too many follow-up requests: " + count);
    }

    private Response withPriorResponse(Response response, Response previous) {
        if (previous == null) return response;
        Response prior = response.priorResponse();
        return response.newBuilder().priorResponse(prior == null ? previous : withPriorResponse(prior, previous)).build();
    }

    private Request redirect(Response response, boolean followSslRedirects) {
        HttpUrl target = redirectUrl(response, followSslRedirects);
        if (target == null) return null;
        Request.Builder builder = response.request().newBuilder();
        redirectMethod(builder, response.request(), response.code());
        if (!sameOrigin(response.request().url(), target)) builder.removeHeader("Authorization");
        Request redirected = builder.url(target).build();
        Auth.Context auth = redirected.tag(Auth.Context.class);
        return auth == null ? redirected : OkHttp.applyAuth(redirected, auth);
    }

    private HttpUrl redirectUrl(Response response, boolean followSslRedirects) {
        int code = response.code();
        if (code != 300 && code != 301 && code != 302 && code != 303 && code != 307 && code != 308) return null;
        String location = response.header("Location");
        if (location == null) return null;
        HttpUrl source = response.request().url();
        HttpUrl target = source.resolve(location);
        if (target == null || !source.scheme().equals(target.scheme()) && !followSslRedirects) return null;
        return target;
    }

    private void redirectMethod(Request.Builder builder, Request request, int code) {
        String method = request.method();
        if ("GET".equals(method) || "HEAD".equals(method)) return;
        if (redirectsToGet(method, code)) builder.method("GET", null).removeHeader("Transfer-Encoding").removeHeader("Content-Length").removeHeader("Content-Type");
        else builder.method(method, request.body());
    }

    private boolean sameOrigin(HttpUrl source, HttpUrl target) {
        return source.scheme().equals(target.scheme()) && source.host().equals(target.host()) && source.port() == target.port();
    }

    private boolean redirectsToGet(String method, int code) {
        if (code == 303) return !"PROPFIND".equals(method);
        if (code == 307 || code == 308) return false;
        return !"PROPFIND".equals(method) && !"QUERY".equals(method);
    }
}
