package com.example.moviesapp_hiba_part2;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.widget.SearchView;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.android.volley.Request;
import com.android.volley.RequestQueue;
import com.android.volley.toolbox.JsonObjectRequest;
import com.android.volley.toolbox.Volley;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.net.URLEncoder;
import java.util.ArrayList;
import java.util.List;

public class SearchFragment extends Fragment {

    private static final String TAG = "SearchFragment";
    private static final String API_KEY = "e21c9bd08ef733416fa4adc42dad2a14";
    private static final String BASE_URL = "https://api.themoviedb.org/3/search/multi";

    private SearchView searchView;
    private RecyclerView rvSearchResults;
    private ProgressBar progressBar;
    private TextView tvNoResults;
    private MyMovieAdapter adapter;
    private RequestQueue requestQueue;
    
    private final Handler handler = new Handler(Looper.getMainLooper());
    private Runnable searchRunnable;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.activity_fragment_search, container, false);

        searchView = view.findViewById(R.id.searchView);
        rvSearchResults = view.findViewById(R.id.rvSearchResults);
        progressBar = view.findViewById(R.id.progressBar);
        tvNoResults = view.findViewById(R.id.tvNoResults);

        requestQueue = Volley.newRequestQueue(requireContext());

        // Grille de 3 colonnes pour voir beaucoup de films d'un coup (Style Netflix)
        rvSearchResults.setLayoutManager(new GridLayoutManager(getContext(), 3));

        setupSearchView();

        return view;
    }

    private void setupSearchView() {
        searchView.setOnQueryTextListener(new SearchView.OnQueryTextListener() {
            @Override
            public boolean onQueryTextSubmit(String query) {
                performSearch(query);
                return true;
            }

            @Override
            public boolean onQueryTextChange(String newText) {
                if (searchRunnable != null) {
                    handler.removeCallbacks(searchRunnable);
                }
                
                searchRunnable = () -> {
                    if (newText.length() >= 2) {
                        performSearch(newText);
                    } else if (newText.isEmpty()) {
                        clearResults();
                    }
                };
                handler.postDelayed(searchRunnable, 500);
                return true;
            }
        });
    }

    private void performSearch(String query) {
        if (getContext() == null) return;
        
        progressBar.setVisibility(View.VISIBLE);
        tvNoResults.setVisibility(View.GONE);

        try {
            // FIX: Encodage du texte pour que les noms avec espaces (ex: "Iron Man") fonctionnent
            String encodedQuery = URLEncoder.encode(query, "UTF-8");
            String url = BASE_URL + "?api_key=" + API_KEY + "&query=" + encodedQuery + "&language=fr-FR";

            JsonObjectRequest request = new JsonObjectRequest(Request.Method.GET, url, null,
                    response -> {
                        progressBar.setVisibility(View.GONE);
                        try {
                            JSONArray results = response.getJSONArray("results");
                            List<MyMovieData> movieList = new ArrayList<>();

                            for (int i = 0; i < results.length(); i++) {
                                JSONObject obj = results.getJSONObject(i);
                                String mediaType = obj.optString("media_type", "movie");

                                if ("movie".equals(mediaType) || "tv".equals(mediaType)) {
                                    int id = obj.getInt("id");
                                    // Gère à la fois "title" (films) et "name" (séries)
                                    String name = obj.optString("title", obj.optString("name", "Sans titre"));
                                    String date = obj.optString("release_date", obj.optString("first_air_date", "N/A"));
                                    String posterPath = obj.optString("poster_path", "");

                                    movieList.add(new MyMovieData(id, name, date, posterPath));
                                }
                            }

                            if (movieList.isEmpty()) {
                                tvNoResults.setVisibility(View.VISIBLE);
                                rvSearchResults.setVisibility(View.GONE);
                            } else {
                                tvNoResults.setVisibility(View.GONE);
                                rvSearchResults.setVisibility(View.VISIBLE);
                                adapter = new MyMovieAdapter(movieList.toArray(new MyMovieData[0]), getContext());
                                rvSearchResults.setAdapter(adapter);
                            }

                        } catch (JSONException e) {
                            Log.e(TAG, "JSON Exception: " + e.getMessage());
                        }
                    },
                    error -> {
                        progressBar.setVisibility(View.GONE);
                        Log.e(TAG, "Volley Error: " + error.getMessage());
                    });

            requestQueue.add(request);
        } catch (Exception e) {
            Log.e(TAG, "Encoding error: " + e.getMessage());
        }
    }

    private void clearResults() {
        if (rvSearchResults != null) {
            rvSearchResults.setAdapter(null);
        }
        tvNoResults.setVisibility(View.GONE);
    }
}
