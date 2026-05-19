package com.example.moviesapp_hiba_part2;

import android.content.Context;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.android.volley.Request;
import com.android.volley.RequestQueue;
import com.android.volley.toolbox.JsonObjectRequest;
import com.android.volley.toolbox.Volley;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import java.util.ArrayList;
import java.util.List;

public class CategoriesFragment extends Fragment {

    private static final String API_KEY = "e21c9bd08ef733416fa4adc42dad2a14";
    private RecyclerView rvGenres, rvGenreMovies;
    private ProgressBar progressBar;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.activity_fragment_categories, container, false);

        rvGenres      = view.findViewById(R.id.rvGenres);
        rvGenreMovies = view.findViewById(R.id.rvGenreMovies);
        progressBar   = view.findViewById(R.id.progressBar);

        // Grille 2 colonnes pour les genres
        rvGenres.setLayoutManager(new GridLayoutManager(getContext(), 2));
        rvGenreMovies.setLayoutManager(new LinearLayoutManager(getContext(), LinearLayoutManager.HORIZONTAL, false));

        loadGenres();
        return view;
    }

    private void loadGenres() {
        if (progressBar != null) progressBar.setVisibility(View.VISIBLE);
        String url = "https://api.themoviedb.org/3/genre/movie/list?api_key=" + API_KEY + "&language=fr-FR";
        RequestQueue queue = Volley.newRequestQueue(requireContext());
        JsonObjectRequest req = new JsonObjectRequest(Request.Method.GET, url, null,
                response -> {
                    if (progressBar != null) progressBar.setVisibility(View.GONE);
                    try {
                        JSONArray genres = response.getJSONArray("genres");
                        List<Genre> genreList = new ArrayList<>();
                        for (int i = 0; i < genres.length(); i++) {
                            JSONObject g = genres.getJSONObject(i);
                            genreList.add(new Genre(g.getInt("id"), g.getString("name")));
                        }
                        rvGenres.setAdapter(new GenreAdapter(genreList, genreId -> {
                            loadMoviesByGenre(genreId);
                        }));
                    } catch (JSONException e) {
                        e.printStackTrace();
                    }
                },
                error -> {
                    if (progressBar != null) progressBar.setVisibility(View.GONE);
                    Toast.makeText(getContext(), "Erreur chargement genres", Toast.LENGTH_SHORT).show();
                });
        queue.add(req);
    }

    private void loadMoviesByGenre(int genreId) {
        String url = "https://api.themoviedb.org/3/discover/movie?api_key=" + API_KEY + "&with_genres=" + genreId;
        RequestQueue queue = Volley.newRequestQueue(requireContext());
        JsonObjectRequest req = new JsonObjectRequest(Request.Method.GET, url, null,
                response -> {
                    try {
                        JSONArray results = response.getJSONArray("results");
                        List<MyMovieData> list = new ArrayList<>();
                        for (int i = 0; i < results.length(); i++) {
                            JSONObject obj = results.getJSONObject(i);
                            list.add(new MyMovieData(
                                    obj.getInt("id"),
                                    obj.optString("title", "?"),
                                    obj.optString("release_date", ""),
                                    obj.optString("poster_path", "")
                            ));
                        }
                        if (rvGenreMovies != null) {
                            rvGenreMovies.setVisibility(View.VISIBLE);
                            rvGenreMovies.setAdapter(new MyMovieAdapter(list.toArray(new MyMovieData[0]), getContext()));
                        }
                    } catch (JSONException e) {
                        e.printStackTrace();
                    }
                },
                error -> Toast.makeText(getContext(), "Erreur", Toast.LENGTH_SHORT).show());
        queue.add(req);
    }

    // ─── Modèle Genre ───────────────────────────────────────────────────────────
    public static class Genre {
        public int id;
        public String name;
        Genre(int id, String name) { this.id = id; this.name = name; }
    }

    // ─── Adapter Genres ─────────────────────────────────────────────────────────
    public static class GenreAdapter extends RecyclerView.Adapter<GenreAdapter.VH> {
        interface OnGenreClick { void onClick(int genreId); }
        private final List<Genre> genres;
        private final OnGenreClick listener;
        GenreAdapter(List<Genre> genres, OnGenreClick listener) {
            this.genres = genres;
            this.listener = listener;
        }
        @NonNull @Override
        public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            TextView tv = new TextView(parent.getContext());
            tv.setPadding(24, 32, 24, 32);
            tv.setTextSize(14);
            tv.setTextColor(0xFFFFFFFF);
            tv.setBackgroundColor(0xFF1E1E1E);
            tv.setGravity(android.view.Gravity.CENTER);
            RecyclerView.LayoutParams lp = new RecyclerView.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.setMargins(8, 8, 8, 8);
            tv.setLayoutParams(lp);
            return new VH(tv);
        }
        @Override
        public void onBindViewHolder(@NonNull VH holder, int position) {
            Genre g = genres.get(position);
            ((TextView) holder.itemView).setText(g.name);
            holder.itemView.setOnClickListener(v -> listener.onClick(g.id));
        }
        @Override public int getItemCount() { return genres.size(); }
        static class VH extends RecyclerView.ViewHolder { VH(View v) { super(v); } }
    }
}