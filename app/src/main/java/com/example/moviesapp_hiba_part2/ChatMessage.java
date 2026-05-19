package com.example.moviesapp_hiba_part2;

import android.net.Uri;

public class ChatMessage {
    private String text;
    private boolean isUser;
    private long timestamp;
    private Uri imageUri;

    public ChatMessage(String text, boolean isUser, long timestamp) {
        this.text = text;
        this.isUser = isUser;
        this.timestamp = timestamp;
    }

    public ChatMessage(String text, boolean isUser, long timestamp, Uri imageUri) {
        this.text = text;
        this.isUser = isUser;
        this.timestamp = timestamp;
        this.imageUri = imageUri;
    }

    public String getText() { return text; }
    public boolean isUser() { return isUser; }
    public long getTimestamp() { return timestamp; }
    public Uri getImageUri() { return imageUri; }
}
