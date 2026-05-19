package com.example.moviesapp_hiba_part2;

import android.net.Uri;
import com.google.android.gms.tasks.Task;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.CollectionReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageReference;
import java.util.HashMap;
import java.util.Map;

public class FirebaseManager {
    private static FirebaseManager instance;
    private final FirebaseFirestore db;
    private final FirebaseStorage storage;
    private final FirebaseAuth auth;

    private FirebaseManager() {
        db = FirebaseFirestore.getInstance();
        storage = FirebaseStorage.getInstance();
        auth = FirebaseAuth.getInstance();
    }

    public static synchronized FirebaseManager getInstance() {
        if (instance == null) {
            instance = new FirebaseManager();
        }
        return instance;
    }

    // --- User Sessions ---
    public Task<Void> saveUserSession() {
        if (auth.getCurrentUser() == null) return null;
        String uid = auth.getCurrentUser().getUid();
        Map<String, Object> session = new HashMap<>();
        session.put("lastActive", System.currentTimeMillis());
        session.put("email", auth.getCurrentUser().getEmail());
        session.put("failedAttempts", 0);
        session.put("blockUntil", 0L);
        
        return db.collection("users").document(uid).set(session);
    }

    // --- Security Features ---
    public interface LoginBlockListener {
        void onBlocked(long blockUntil);
        void onNotBlocked();
    }

    public void checkLoginBlock(String email, LoginBlockListener listener) {
        db.collection("users").whereEqualTo("email", email).get()
            .addOnSuccessListener(querySnapshot -> {
                if (querySnapshot.isEmpty()) {
                    listener.onNotBlocked();
                    return;
                }
                DocumentSnapshot doc = querySnapshot.getDocuments().get(0);
                Long blockUntil = doc.getLong("blockUntil");
                if (blockUntil != null && blockUntil > System.currentTimeMillis()) {
                    listener.onBlocked(blockUntil);
                } else {
                    if (blockUntil != null && blockUntil != 0) {
                        db.collection("users").document(doc.getId()).update("failedAttempts", 0, "blockUntil", 0);
                    }
                    listener.onNotBlocked();
                }
            })
            .addOnFailureListener(e -> listener.onNotBlocked());
    }

    public void recordLoginAttempt(String email, boolean success, OnLoginAttemptListener listener) {
        db.collection("users").whereEqualTo("email", email).get()
            .addOnSuccessListener(querySnapshot -> {
                if (querySnapshot.isEmpty()) {
                    if (success && auth.getCurrentUser() != null) {
                        saveUserSession();
                    } else if (!success) {
                        Map<String, Object> newDoc = new HashMap<>();
                        newDoc.put("email", email);
                        newDoc.put("failedAttempts", 1L);
                        newDoc.put("blockUntil", 0L);
                        db.collection("users").document(email.replace("@","_").replace(".","_"))
                                .set(newDoc)
                                .addOnSuccessListener(aVoid -> {
                                    if (listener != null) listener.onResult(1, 0);
                                });
                    }
                    return;
                }
                DocumentSnapshot doc = querySnapshot.getDocuments().get(0);
                String docId = doc.getId();
                if (success) {
                    db.collection("users").document(docId).update("failedAttempts", 0, "blockUntil", 0);
                } else {
                    Long currentAttempts = doc.getLong("failedAttempts");
                    long attempts = (currentAttempts != null ? currentAttempts : 0) + 1;
                    long blockUntil = 0;
                    Map<String, Object> updates = new HashMap<>();
                    updates.put("failedAttempts", attempts);
                    if (attempts >= 3) {
                        blockUntil = System.currentTimeMillis() + (5 * 60 * 1000);
                        updates.put("blockUntil", blockUntil);
                    }
                    final long finalBlockUntil = blockUntil;
                    db.collection("users").document(docId).update(updates)
                        .addOnSuccessListener(aVoid -> {
                            if (listener != null) listener.onResult(attempts, finalBlockUntil);
                        });
                }
            });
    }

    public interface OnLoginAttemptListener {
        void onResult(long failedAttempts, long blockUntil);
    }

    // --- Chat History ---
    public Task<Void> saveChatMessage(ChatMessage message) {
        if (auth.getCurrentUser() == null) return null;
        String uid = auth.getCurrentUser().getUid();
        return db.collection("users").document(uid)
                .collection("chat_history").document().set(message);
    }

    public Query getChatHistoryQuery() {
        if (auth.getCurrentUser() == null) return null;
        String uid = auth.getCurrentUser().getUid();
        return db.collection("users").document(uid)
                .collection("chat_history")
                .orderBy("timestamp", Query.Direction.ASCENDING);
    }

    // --- Media Files ---
    public Task<Uri> uploadMediaFile(Uri fileUri, String fileName) {
        if (auth.getCurrentUser() == null) return null;
        String uid = auth.getCurrentUser().getUid();
        StorageReference ref = storage.getReference().child("users/" + uid + "/media/" + fileName);
        
        return ref.putFile(fileUri).continueWithTask(task -> {
            if (!task.isSuccessful()) {
                throw task.getException();
            }
            return ref.getDownloadUrl();
        });
    }

    public CollectionReference getMediaCollection() {
        if (auth.getCurrentUser() == null) return null;
        String uid = auth.getCurrentUser().getUid();
        return db.collection("users").document(uid).collection("media_files");
    }
}
