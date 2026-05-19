package com.example.moviesapp_hiba_part2;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ProgressBar;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.LinearSnapHelper;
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

public class TvShowsFragment extends Fragment {

    private static final String API_KEY = "e21c9bd08ef733416fa4adc42dad2a14";
    private RecyclerView rvPopularTV, rvOnAir, rvTopRatedTV;
    private ProgressBar progressBar;
    private final RecyclerView.RecycledViewPool sharedPool = new RecyclerView.RecycledViewPool();

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.activity_fragment_tvshows, container, false);
        rvPopularTV  = view.findViewById(R.id.rvPopularTV);
        rvOnAir      = view.findViewById(R.id.rvOnAir);
        rvTopRatedTV = view.findViewById(R.id.rvTopRatedTV);
        progressBar  = view.findViewById(R.id.progressBar);

        // Configuration Netflix Style
        setupNetflixStyleRV(rvPopularTV);
        setupNetflixStyleRV(rvOnAir);
        setupNetflixStyleRV(rvTopRatedTV);

        loadShows("https://api.themoviedb.org/3/tv/popular?api_key=" + API_KEY, rvPopularTV);
        loadShows("https://api.themoviedb.org/3/tv/on_the_air?api_key=" + API_KEY, rvOnAir);
        loadShows("https://api.themoviedb.org/3/tv/top_rated?api_key=" + API_KEY, rvTopRatedTV);

        return view;
    }

    private void setupNetflixStyleRV(RecyclerView rv) {
        if (rv == null) return;
        LinearLayoutManager layoutManager = new LinearLayoutManager(getContext(), LinearLayoutManager.HORIZONTAL, false);
        layoutManager.setInitialPrefetchItemCount(5); // Améliore grandement la fluidité
        rv.setLayoutManager(layoutManager);
        rv.setHasFixedSize(true);
        rv.setRecycledViewPool(sharedPool);
        
        // Autorise le scroll horizontal indépendant sans bloquer le vertical
        rv.setNestedScrollingEnabled(true);
        
        // Ajout de l'effet magnétique (Snap)
        new LinearSnapHelper().attachToRecyclerView(rv);
    }

    private void loadShows(String url, RecyclerView rv) {
        if (progressBar != null) progressBar.setVisibility(View.VISIBLE);
        RequestQueue queue = Volley.newRequestQueue(requireContext());
        JsonObjectRequest req = new JsonObjectRequest(Request.Method.GET, url, null,
                response -> {
                    if (progressBar != null) progressBar.setVisibility(View.GONE);
                    try {
                        JSONArray results = response.getJSONArray("results");
                        List<MyMovieData> list = new ArrayList<>();
                        for (int i = 0; i < results.length(); i++) {
                            JSONObject obj = results.getJSONObject(i);
                            list.add(new MyMovieData(
                                    obj.getInt("id"),
                                    obj.optString("name", obj.optString("title", "?")),
                                    obj.optString("first_air_date", ""),
                                    obj.optString("poster_path", "")
                            ));
                        }
                        rv.setAdapter(new MyMovieAdapter(list.toArray(new MyMovieData[0]), getContext()));
                    } catch (JSONException e) {
                        e.printStackTrace();
                    }
                },
                error -> {
                    if (progressBar != null) progressBar.setVisibility(View.GONE);
                });
        queue.add(req);
    }
}
