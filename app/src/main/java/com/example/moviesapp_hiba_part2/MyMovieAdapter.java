package com.example.moviesapp_hiba_part2;

import android.content.Context;
import android.content.Intent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Filter;
import android.widget.Filterable;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.bumptech.glide.Glide;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class MyMovieAdapter extends RecyclerView.Adapter<MyMovieAdapter.ViewHolder> implements Filterable {
    private final MyMovieData[] originalMovieData;
    private final List<MyMovieData> filteredMovieData;
    private final Context context;

    public MyMovieAdapter(MyMovieData[] myMovieData, Context context) {
        this.originalMovieData = myMovieData;
        this.filteredMovieData = new ArrayList<>(Arrays.asList(myMovieData));
        this.context = context;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        LayoutInflater layoutInflater = LayoutInflater.from(parent.getContext());
        View view = layoutInflater.inflate(R.layout.activity_movie_item_list, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        final MyMovieData movieData = filteredMovieData.get(position);
        holder.textViewName.setText(movieData.getMovieName());
        holder.textViewDate.setText(movieData.getMovieDate());
        
        String imagePath = movieData.getMovieImage();
        
        if (imagePath != null && imagePath.startsWith("/")) {
            Glide.with(context)
                    .load("https://image.tmdb.org/t/p/w500" + imagePath)
                    .into(holder.movieImage);
        } else if (imagePath != null) {
            int resId = context.getResources().getIdentifier(imagePath, "drawable", context.getPackageName());
            if (resId != 0) {
                holder.movieImage.setImageResource(resId);
            }
        }

        holder.itemView.setOnClickListener(v -> {
            Intent intent = new Intent(context, activity_movie_detail.class);
            intent.putExtra("movieId", movieData.getMovieId());
            context.startActivity(intent);
        });

        if (holder.btnPlaySmall != null) {
            holder.btnPlaySmall.setOnClickListener(v -> {
                Intent intent = new Intent(context, VideoPlayer.class);
                intent.putExtra("movieId", movieData.getMovieId());
                context.startActivity(intent);
            });
        }
    }

    @Override
    public int getItemCount() {
        return filteredMovieData.size();
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        ImageView movieImage;
        TextView textViewName;
        TextView textViewDate;
        ImageView btnPlaySmall;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            movieImage = itemView.findViewById(R.id.imageview);
            textViewName = itemView.findViewById(R.id.textName);
            textViewDate = itemView.findViewById(R.id.textdate);
            btnPlaySmall = itemView.findViewById(R.id.btnPlaySmall);
        }
    }

    @Override
    public Filter getFilter() {
        return movieFilter;
    }

    private final Filter movieFilter = new Filter() {
        @Override
        protected FilterResults performFiltering(CharSequence constraint) {
            List<MyMovieData> filteredList = new ArrayList<>();
            if (constraint == null || constraint.length() == 0) {
                filteredList.addAll(Arrays.asList(originalMovieData));
            } else {
                String filterPattern = constraint.toString().toLowerCase().trim();
                for (MyMovieData movie : originalMovieData) {
                    if (movie.getMovieName().toLowerCase().contains(filterPattern)) {
                        filteredList.add(movie);
                    }
                }
            }
            FilterResults results = new FilterResults();
            results.values = filteredList;
            return results;
        }

        @Override
        @SuppressWarnings("unchecked")
        protected void publishResults(CharSequence constraint, FilterResults results) {
            filteredMovieData.clear();
            if (results.values != null) {
                filteredMovieData.addAll((List<MyMovieData>) results.values);
            }
            notifyDataSetChanged();
        }
    };
}
