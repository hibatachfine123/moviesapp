package com.example.moviesapp_hiba_part2;

import android.graphics.Bitmap;
import android.util.Base64;
import android.util.Log;
import androidx.annotation.Nullable;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.ByteArrayOutputStream;
import java.util.List;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

public class GeminiManager {
    private static final String TAG = "GeminiManager";
    private static final String API_KEY = BuildConfig.GROQ_API_KEY;
    private static final String URL = "https://api.groq.com/openai/v1/chat/completions";
    private final OkHttpClient client = new OkHttpClient();
    private final Executor executor = Executors.newSingleThreadExecutor();

    public void sendMessage(String userInput, List<ChatMessage> history, @Nullable Bitmap image, AICallback callback) {
        executor.execute(() -> {
            try {
                JSONArray messages = new JSONArray();

                JSONObject system = new JSONObject();
                system.put("role", "system");
                system.put("content", "You are CineBot AI, a smart assistant for a movies app. Answer in the same language as the user. Be helpful, friendly and concise.");
                messages.put(system);

                for (ChatMessage msg : history) {
                    if (msg.getText() == null || msg.getText().isEmpty()) continue;
                    JSONObject m = new JSONObject();
                    m.put("role", msg.isUser() ? "user" : "assistant");
                    m.put("content", msg.getText());
                    messages.put(m);
                }

                JSONObject currentMsg = new JSONObject();
                currentMsg.put("role", "user");

                if (image != null) {
                    JSONArray contentArray = new JSONArray();
                    contentArray.put(new JSONObject()
                            .put("type", "text")
                            .put("text", userInput));
                    ByteArrayOutputStream baos = new ByteArrayOutputStream();
                    image.compress(Bitmap.CompressFormat.JPEG, 80, baos);
                    String base64 = Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP);
                    contentArray.put(new JSONObject()
                            .put("type", "image_url")
                            .put("image_url", new JSONObject()
                                    .put("url", "data:image/jpeg;base64," + base64)));
                    currentMsg.put("content", contentArray);
                } else {
                    currentMsg.put("content", userInput);
                }
                messages.put(currentMsg);

                JSONObject body = new JSONObject();
                body.put("model", "llama-3.1-8b-instant");
                body.put("messages", messages);
                body.put("max_tokens", 500);

                Request request = new Request.Builder()
                        .url(URL)
                        .addHeader("Authorization", "Bearer " + API_KEY)
                        .post(RequestBody.create(body.toString(), MediaType.get("application/json")))
                        .build();

                Response response = client.newCall(request).execute();
                String responseBody = response.body().string();
                Log.d(TAG, "Response: " + responseBody);

                JSONObject json = new JSONObject(responseBody);
                if (json.has("error")) {
                    callback.onError(json.getJSONObject("error").getString("message"));
                    return;
                }

                String text = json.getJSONArray("choices")
                        .getJSONObject(0)
                        .getJSONObject("message")
                        .getString("content");
                callback.onResponse(text);

            } catch (Exception e) {
                Log.e(TAG, "Error: " + e.toString());
                callback.onError(e.getMessage());
            }
        });
    }

    public interface AICallback {
        void onResponse(String response);
        void onError(String error);
    }
}
