package com.example.moviesapp_hiba_part2;

import java.util.List;
import java.util.Map;
import okhttp3.MultipartBody;
import okhttp3.ResponseBody;
import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.GET;
import retrofit2.http.Header;
import retrofit2.http.Multipart;
import retrofit2.http.POST;
import retrofit2.http.Part;
import retrofit2.http.Path;

public interface ApiService {

    // --- User Sessions ---
    @POST("api/users/session")
    Call<ResponseBody> syncUserSession(@Body Map<String, String> sessionData);

    @POST("api/user/sync")
    Call<ResponseBody> syncUserSessionOld(@Header("Authorization") String token, @Body Object userData);

    // --- Security Features ---
    @POST("api/security/failed-attempt")
    Call<ResponseBody> reportFailedAttempt(@Body Map<String, String> body);

    @GET("api/security/check-block/{email}")
    Call<ResponseBody> checkBlockStatus(@Path("email") String email);

    // --- Chat History ---
    @GET("api/chat/history")
    Call<List<ChatMessage>> getChatHistory(@Header("Authorization") String token);

    @POST("api/chat/save")
    Call<ResponseBody> saveChatMessage(@Body Map<String, String> messageData);

    @POST("api/chat/save/old")
    Call<ResponseBody> saveChatMessageOld(@Header("Authorization") String token, @Body ChatMessage message);

    // --- Media Files ---
    @Multipart
    @POST("api/media/upload")
    Call<ResponseBody> uploadMedia(@Header("Authorization") String token, @Part MultipartBody.Part file);

    @GET("api/media/list")
    Call<List<String>> getMediaList(@Header("Authorization") String token);
}
