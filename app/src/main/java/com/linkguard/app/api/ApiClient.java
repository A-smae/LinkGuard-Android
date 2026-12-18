package com.linkguard.app.api;

import java.io.IOException;
import java.util.concurrent.TimeUnit;

import okhttp3.Interceptor;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

public final class ApiClient {
    private static RdapService rdap;
    private static UrlhausService urlhaus;
    private static OkHttpClient client;

    private ApiClient() { }

    private static synchronized OkHttpClient client() {
        if (client == null) {
            client = new OkHttpClient.Builder()
                    .connectTimeout(8, TimeUnit.SECONDS)
                    .readTimeout(10, TimeUnit.SECONDS)
                    .callTimeout(15, TimeUnit.SECONDS)
                    .addInterceptor(new Interceptor() {
                        @Override
                        public Response intercept(Chain chain) throws IOException {
                            Request req = chain.request().newBuilder()
                                    .header("User-Agent", "LinkGuard/1.0 (Android)")
                                    .build();
                            return chain.proceed(req);
                        }
                    })
                    .build();
        }
        return client;
    }

    private static Retrofit build(String baseUrl) {
        return new Retrofit.Builder()
                .baseUrl(baseUrl)
                .client(client())
                .addConverterFactory(GsonConverterFactory.create())
                .build();
    }

    public static synchronized RdapService rdap() {
        if (rdap == null) rdap = build("https://rdap.org/").create(RdapService.class);
        return rdap;
    }

    public static synchronized UrlhausService urlhaus() {
        if (urlhaus == null) urlhaus = build("https://urlhaus-api.abuse.ch/").create(UrlhausService.class);
        return urlhaus;
    }
}
