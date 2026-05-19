package com.example.moviesapp_hiba_part2;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.speech.RecognitionListener;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.DialogFragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.auth.FirebaseAuth;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import okhttp3.ResponseBody;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class ChatBotDialog extends DialogFragment {

    private RecyclerView rvChat;
    private ChatAdapter chatAdapter;
    private List<ChatMessage> messageList;
    private EditText etMessage;
    private TextView tvMicStatus;
    private GeminiManager geminiManager;
    private SpeechRecognizer speechRecognizer;
    private Intent speechRecognizerIntent;
    private ApiService apiService;

    private final ActivityResultLauncher<String> requestMicPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), isGranted -> {
                if (isGranted) startListening();
                else Toast.makeText(getContext(), "Permission micro refusée", Toast.LENGTH_SHORT).show();
            });

    private final ActivityResultLauncher<String> requestCameraPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), isGranted -> {
                if (isGranted) takePhoto();
                else Toast.makeText(getContext(), "Permission caméra refusée", Toast.LENGTH_SHORT).show();
            });

    private final ActivityResultLauncher<Intent> galleryLauncher =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() == Activity.RESULT_OK && result.getData() != null) {
                    sendImageMessage(result.getData().getData());
                }
            });

    private final ActivityResultLauncher<Void> cameraLauncher =
            registerForActivityResult(new ActivityResultContracts.TakePicturePreview(), bitmap -> {
                if (bitmap != null) {
                    sendImageMessageFromBitmap(bitmap);
                }
            });

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setStyle(DialogFragment.STYLE_NORMAL, android.R.style.Theme_Black_NoTitleBar_Fullscreen);
        geminiManager = new GeminiManager();
        apiService = RetrofitClient.getClient().create(ApiService.class);
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.dialog_chatbot, container, false);

        rvChat = view.findViewById(R.id.rvChat);
        etMessage = view.findViewById(R.id.etMessage);
        ImageButton btnSend = view.findViewById(R.id.btnSend);
        ImageButton btnClose = view.findViewById(R.id.btnClose);
        ImageButton btnMic = view.findViewById(R.id.btnMic);
        ImageButton btnAttach = view.findViewById(R.id.btnAttach);
        tvMicStatus = view.findViewById(R.id.tvMicStatus);

        messageList = new ArrayList<>();
        chatAdapter = new ChatAdapter(messageList);
        rvChat.setLayoutManager(new LinearLayoutManager(getContext()));
        rvChat.setAdapter(chatAdapter);

        initSpeechRecognizer();

        addMessage("Bonjour ! Je suis CineBot AI. Vous pouvez me parler ou m'envoyer des photos.", false, null);

        btnSend.setOnClickListener(v -> {
            String text = etMessage.getText().toString().trim();
            if (!text.isEmpty()) {
                addMessage(text, true, null);
                saveMessageToBackends(text);
                etMessage.setText("");
                getBotResponse(text);
            }
        });

        btnMic.setOnClickListener(v -> checkMicPermission());
        btnAttach.setOnClickListener(v -> showAttachOptions());
        btnClose.setOnClickListener(v -> dismiss());

        return view;
    }

    private void saveMessageToBackends(String text) {
        String uid = FirebaseAuth.getInstance().getUid();
        if (uid == null) return;

        // 1. Save to Firebase
        FirebaseManager.getInstance().saveChatMessage(new ChatMessage(text, true, System.currentTimeMillis()));

        // 2. Save to Custom Backend
        Map<String, String> messageData = new HashMap<>();
        messageData.put("userId", uid);
        messageData.put("message", text);

        apiService.saveChatMessage(messageData).enqueue(new Callback<ResponseBody>() {
            @Override
            public void onResponse(Call<ResponseBody> call, Response<ResponseBody> response) {
                Log.d("Backend", "Message saved to backend");
            }

            @Override
            public void onFailure(Call<ResponseBody> call, Throwable t) {
                Log.e("Backend", "Failed to save message to backend", t);
            }
        });
    }

    private void initSpeechRecognizer() {
        if (getContext() == null) return;
        speechRecognizer = SpeechRecognizer.createSpeechRecognizer(requireContext());
        speechRecognizerIntent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        speechRecognizerIntent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        speechRecognizerIntent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault());

        speechRecognizer.setRecognitionListener(new RecognitionListener() {
            @Override public void onReadyForSpeech(Bundle params) { if (tvMicStatus != null) tvMicStatus.setVisibility(View.VISIBLE); }
            @Override public void onBeginningOfSpeech() {}
            @Override public void onRmsChanged(float rmsdB) {}
            @Override public void onBufferReceived(byte[] buffer) {}
            @Override public void onEndOfSpeech() { if (tvMicStatus != null) tvMicStatus.setVisibility(View.GONE); }
            @Override public void onError(int error) { if (tvMicStatus != null) tvMicStatus.setVisibility(View.GONE); }
            @Override public void onResults(Bundle results) {
                ArrayList<String> matches = results.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
                if (matches != null && !matches.isEmpty()) {
                    etMessage.setText(matches.get(0));
                }
            }
            @Override public void onPartialResults(Bundle partialResults) {}
            @Override public void onEvent(int eventType, Bundle params) {}
        });
    }

    private void checkMicPermission() {
        if (ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            requestMicPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO);
        } else {
            startListening();
        }
    }

    private void startListening() {
        if (speechRecognizer != null) {
            speechRecognizer.startListening(speechRecognizerIntent);
        }
    }

    private void showAttachOptions() {
        String[] options = {"Prendre une photo", "Choisir de la galerie"};
        new AlertDialog.Builder(getContext())
                .setTitle("Ajouter une image")
                .setItems(options, (dialog, i) -> {
                    if (i == 0) checkCameraPermission();
                    else openGallery();
                }).show();
    }

    private void checkCameraPermission() {
        if (ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
            requestCameraPermissionLauncher.launch(Manifest.permission.CAMERA);
        } else {
            takePhoto();
        }
    }

    private void takePhoto() { cameraLauncher.launch(null); }

    private void openGallery() {
        Intent intent = new Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI);
        galleryLauncher.launch(intent);
    }

    private void sendImageMessage(Uri imageUri) {
        try {
            Bitmap bitmap = MediaStore.Images.Media.getBitmap(requireContext().getContentResolver(), imageUri);
            String userText = etMessage.getText().toString().trim();
            String prompt = userText.isEmpty() ? "Analyze this image, please." : userText;
            
            addMessage(userText.isEmpty() ? "Image jointe" : userText, true, imageUri);
            saveMessageToBackends(userText.isEmpty() ? "Image jointe" : userText);
            etMessage.setText("");

            geminiManager.sendMessage(prompt, messageList, bitmap, new GeminiManager.AICallback() {
                @Override
                public void onResponse(String response) {
                    if (getActivity() != null) {
                        getActivity().runOnUiThread(() -> addMessage(response, false, null));
                    }
                }
                @Override
                public void onError(String error) {
                    if (getActivity() != null) {
                        getActivity().runOnUiThread(() -> addMessage("Erreur: " + error, false, null));
                    }
                }
            });
        } catch (IOException e) {
            Toast.makeText(getContext(), "Erreur lors du chargement de l'image", Toast.LENGTH_SHORT).show();
        }
    }

    private void sendImageMessageFromBitmap(Bitmap bitmap) {
        Uri imageUri = getImageUriFromBitmap(bitmap);
        String userText = etMessage.getText().toString().trim();
        String prompt = userText.isEmpty() ? "Analyze this photo, please." : userText;
        
        addMessage(userText.isEmpty() ? "Photo prise" : userText, true, imageUri);
        saveMessageToBackends(userText.isEmpty() ? "Photo prise" : userText);
        etMessage.setText("");

        geminiManager.sendMessage(prompt, messageList, bitmap, new GeminiManager.AICallback() {
            @Override
            public void onResponse(String response) {
                if (getActivity() != null) {
                    getActivity().runOnUiThread(() -> addMessage(response, false, null));
                }
            }
            @Override
            public void onError(String error) {
                if (getActivity() != null) {
                    getActivity().runOnUiThread(() -> addMessage("Erreur: " + error, false, null));
                }
            }
        });
    }

    private Uri getImageUriFromBitmap(Bitmap bitmap) {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        bitmap.compress(Bitmap.CompressFormat.JPEG, 100, bytes);
        String path = MediaStore.Images.Media.insertImage(requireContext().getContentResolver(), bitmap, "BotImage_" + System.currentTimeMillis(), null);
        if (path != null) return Uri.parse(path);
        return null;
    }

    private void addMessage(String text, boolean isUser, Uri imageUri) {
        messageList.add(new ChatMessage(text, isUser, System.currentTimeMillis(), imageUri));
        chatAdapter.notifyItemInserted(messageList.size() - 1);
        rvChat.scrollToPosition(messageList.size() - 1);
    }

    private void getBotResponse(String userMessage) {
        geminiManager.sendMessage(userMessage, messageList, null,
                new GeminiManager.AICallback() {
                    @Override
                    public void onResponse(String response) {
                        if (getActivity() != null) {
                            getActivity().runOnUiThread(() ->
                                    addMessage(response, false, null));
                        }
                    }
                    @Override
                    public void onError(String error) {
                        if (getActivity() != null) {
                            getActivity().runOnUiThread(() ->
                                    addMessage("Erreur: " + error, false, null));
                        }
                    }
                });
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        if (speechRecognizer != null) speechRecognizer.destroy();
    }
}
