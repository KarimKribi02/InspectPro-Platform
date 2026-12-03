package com.inspectpro.mobile.network;

import com.inspectpro.mobile.model.Contract;
import com.inspectpro.mobile.model.Inspection;
import com.inspectpro.mobile.model.LoginRequest;
import com.inspectpro.mobile.model.LoginResponse;

import java.util.List;

import okhttp3.MultipartBody;
import okhttp3.ResponseBody;
import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.GET;
import retrofit2.http.Multipart;
import retrofit2.http.POST;
import retrofit2.http.Part;

public interface ApiService {

    String BASE_URL = "http://10.0.2.2:8081/api/";

    @POST("auth/login")
    Call<LoginResponse> login(@Body LoginRequest request);

    @GET("contracts/pending")
    Call<List<Contract>> getPendingContracts();

    @POST("inspections")
    Call<Inspection> createInspection(@Body Inspection inspection);

    @Multipart
    @POST("inspections/upload")
    Call<ResponseBody> upload(@Part MultipartBody.Part file);
}

