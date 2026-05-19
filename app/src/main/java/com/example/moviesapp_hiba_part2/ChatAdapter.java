package com.example.moviesapp_hiba_part2;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;

import java.util.List;

public class ChatAdapter extends RecyclerView.Adapter<ChatAdapter.ChatViewHolder> {

    private final List<ChatMessage> messageList;

    public ChatAdapter(List<ChatMessage> messageList) {
        this.messageList = messageList;
    }

    @NonNull
    @Override
    public ChatViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_message, parent, false);
        return new ChatViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ChatViewHolder holder, int position) {
        ChatMessage message = messageList.get(position);
        if (message.isUser()) {
            holder.containerUser.setVisibility(View.VISIBLE);
            holder.containerBot.setVisibility(View.GONE);
            holder.tvMessageUser.setText(message.getText());
            
            if (message.getImageUri() != null) {
                holder.ivMessageUser.setVisibility(View.VISIBLE);
                Glide.with(holder.itemView.getContext())
                        .load(message.getImageUri())
                        .into(holder.ivMessageUser);
            } else {
                holder.ivMessageUser.setVisibility(View.GONE);
            }
        } else {
            holder.containerUser.setVisibility(View.GONE);
            holder.containerBot.setVisibility(View.VISIBLE);
            holder.tvMessageBot.setText(message.getText());
        }
    }

    @Override
    public int getItemCount() {
        return messageList.size();
    }

    static class ChatViewHolder extends RecyclerView.ViewHolder {
        LinearLayout containerUser, containerBot;
        TextView tvMessageUser, tvMessageBot;
        ImageView ivMessageUser;

        public ChatViewHolder(@NonNull View itemView) {
            super(itemView);
            containerUser = itemView.findViewById(R.id.containerUser);
            containerBot = itemView.findViewById(R.id.containerBot);
            tvMessageUser = itemView.findViewById(R.id.tvMessageUser);
            tvMessageBot = itemView.findViewById(R.id.tvMessageBot);
            ivMessageUser = itemView.findViewById(R.id.ivMessageUser);
        }
    }
}
