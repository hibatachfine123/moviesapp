package com.example.moviesapp_hiba_part2;

import android.content.Context;
import android.content.Intent;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.android.volley.Request;
import com.android.volley.RequestQueue;
import com.android.volley.toolbox.JsonObjectRequest;
import com.android.volley.toolbox.Volley;
import com.bumptech.glide.Glide;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

public class HeroAdapter extends RecyclerView.Adapter<HeroAdapter.ViewHolder> {
    private MyMovieData[] movies;
    private Context context;
    private static final String TMDB_API_KEY = "e21c9bd08ef733416fa4adc42dad2a14";

    public HeroAdapter(MyMovieData[] movies, Context context) {
        this.movies = movies;
        this.context = context;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.hero_item, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        MyMovieData movie = movies[position];
        holder.title.setText(movie.getMovieName().toUpperCase());
        Glide.with(context)
                .load("https://image.tmdb.org/t/p/original" + movie.getMovieImage())
                .into(holder.image);

        holder.btnInfo.setOnClickListener(v -> {
            Intent intent = new Intent(context, activity_movie_detail.class);
            intent.putExtra("movieId", movie.getMovieId());
            context.startActivity(intent);
        });

        holder.btnPlay.setOnClickListener(v -> {
            fetchAndPlayTrailer(movie.getMovieId());
        });
    }

    private void fetchAndPlayTrailer(int movieId) {
        String url = "https://api.themoviedb.org/3/movie/" + movieId + "/videos?api_key=" + TMDB_API_KEY;
        RequestQueue queue = Volley.newRequestQueue(context);

        JsonObjectRequest request = new JsonObjectRequest(Request.Method.GET, url, null,
            response -> {
                try {
                    JSONArray results = response.getJSONArray("results");
                    String trailerKey = null;
                    for (int i = 0; i < results.length(); i++) {
                        JSONObject video = results.getJSONObject(i);
                        if (video.getString("type").equals("Trailer") && video.getString("site").equals("YouTube")) {
                            trailerKey = video.getString("key");
                            break;
                        }
                    }

                    if (trailerKey != null) {
                        Intent intent = new Intent(context, VideoPlayer.class);
                        intent.putExtra("videoUrl", "https://www.youtube.com/embed/" + trailerKey);
                        context.startActivity(intent);
                    } else {
                        Toast.makeText(context, "No trailer found for this movie", Toast.LENGTH_SHORT).show();
                    }
                } catch (JSONException e) {
                    e.printStackTrace();
                }
            }, error -> Toast.makeText(context, "Error fetching trailer", Toast.LENGTH_SHORT).show());
        
        queue.add(request);
    }

    @Override
    public int getItemCount() {
        return movies.length;
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        ImageView image;
        TextView title;
        View btnPlay, btnInfo;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            image = itemView.findViewById(R.id.heroImage);
            title = itemView.findViewById(R.id.heroTitle);
            btnPlay = itemView.findViewById(R.id.btnPlayHero);
            btnInfo = itemView.findViewById(R.id.btnInfoHero);
        }
    }
}