package com.linkguard.app.api;

import com.linkguard.app.model.RdapResponse;

import retrofit2.Call;
import retrofit2.http.GET;
import retrofit2.http.Headers;
import retrofit2.http.Path;

public interface RdapService {
    // rdap.org redirige vers le serveur RDAP du registre concerné.
    @Headers("Accept: application/rdap+json")
    @GET("domain/{domain}")
    Call<RdapResponse> getDomain(@Path("domain") String domain);
}
