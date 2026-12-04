package com.inspectpro.mobile.network;

import android.content.Context;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.io.File;

import okhttp3.MediaType;
import okhttp3.MultipartBody;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.ResponseBody;
import okhttp3.logging.HttpLoggingInterceptor;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

public final class ApiClient {

    private static ApiService service;
    private static String currentBaseUrl;

    private ApiClient() {}

    public static synchronized void reset() {
        service = null;
        currentBaseUrl = null;
    }

    public static synchronized ApiService get(Context context) {
        final SessionManager session = new SessionManager(context);
        final String baseUrl = session.getBaseUrl();

        if (service == null || !baseUrl.equals(currentBaseUrl)) {
            HttpLoggingInterceptor logging = new HttpLoggingInterceptor();
            logging.setLevel(HttpLoggingInterceptor.Level.BASIC);

            OkHttpClient client = new OkHttpClient.Builder()
                    .addInterceptor(chain -> {
                        Request.Builder b = chain.request().newBuilder();
                        String token = session.getToken();
                        if (token != null) b.header("Authorization", "Bearer " + token);
                        return chain.proceed(b.build());
                    })
                    .addInterceptor(logging)
                    .build();

            service = new Retrofit.Builder()
                    .baseUrl(baseUrl)
                    .client(client)
                    .addConverterFactory(GsonConverterFactory.create())
                    .build()
                    .create(ApiService.class);
            currentBaseUrl = baseUrl;
        }
        return service;
    }

    public interface UploadCallback {
        void onSuccess(String url);
        void onError(String message);
    }

    /** Envoie un fichier sur inspections/upload (champ "file") et renvoie l'URL/chemin retourné. */
    public static void uploadFile(Context context, File file, String mime, UploadCallback cb) {
        RequestBody body = RequestBody.create(file, MediaType.parse(mime));
        MultipartBody.Part part = MultipartBody.Part.createFormData("file", file.getName(), body);
        get(context).upload(part).enqueue(new Callback<ResponseBody>() {
            @Override
            public void onResponse(Call<ResponseBody> call, Response<ResponseBody> response) {
                if (!response.isSuccessful() || response.body() == null) {
                    cb.onError("Upload échoué (" + response.code() + ")");
                    return;
                }
                try {
                    cb.onSuccess(parseUrl(response.body().string()));
                } catch (Exception e) {
                    cb.onError("Réponse upload illisible");
                }
            }

            @Override
            public void onFailure(Call<ResponseBody> call, Throwable t) {
                cb.onError("Réseau : " + t.getMessage());
            }
        });
    }

    /** Accepte une réponse texte brute ou JSON {url|path|photoPath|filePath|fileUrl}. */
    private static String parseUrl(String raw) {
        String trimmed = raw.trim();
        if (trimmed.startsWith("{")) {
            JsonObject o = new Gson().fromJson(trimmed, JsonObject.class);
            for (String k : new String[]{"url", "path", "photoPath", "filePath", "fileUrl", "fileName"}) {
                JsonElement e = o.get(k);
                if (e != null && !e.isJsonNull()) return e.getAsString();
            }
        }
        return trimmed.replace("\"", "");
    }
}
