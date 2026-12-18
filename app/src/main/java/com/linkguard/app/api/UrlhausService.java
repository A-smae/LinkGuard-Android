package com.linkguard.app.api;

import com.linkguard.app.model.UrlhausResponse;

import retrofit2.Call;
import retrofit2.http.Field;
import retrofit2.http.FormUrlEncoded;
import retrofit2.http.Header;
import retrofit2.http.POST;

public interface UrlhausService {
    /** Nécessite une clé « Auth-Key » gratuite du portail abuse.ch. */
    @FormUrlEncoded
    @POST("v1/url/")
    Call<UrlhausResponse> lookupUrl(@Header("Auth-Key") String authKey, @Field("url") String url);
}
