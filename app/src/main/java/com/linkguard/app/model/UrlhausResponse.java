package com.linkguard.app.model;

import com.google.gson.annotations.SerializedName;

import java.util.List;

/** Réponse de l'endpoint URLhaus /v1/url/. Tous les champs sont optionnels. */
public class UrlhausResponse {
    /** ok, no_results, invalid_url, ... */
    @SerializedName("query_status") public String queryStatus;
    @SerializedName("url_status") public String urlStatus;
    @SerializedName("threat") public String threat;
    @SerializedName("date_added") public String dateAdded;
    @SerializedName("urlhaus_reference") public String urlhausReference;
    @SerializedName("tags") public List<String> tags;
}
