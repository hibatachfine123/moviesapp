package com.example.moviesapp_hiba_part2;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.LinearSnapHelper;
import androidx.recyclerview.widget.RecyclerView;
import androidx.viewpager2.widget.ViewPager2;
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

public class HomeFragment extends Fragment {
    private static final String TAG = "HomeFragment";
    private static final String TMDB_API_KEY = "e21c9bd08ef733416fa4adc42dad2a14";
    
    private ViewPager2 heroViewPager;
    private RecyclerView rvTrending, rvTopRated, rvWatchlist, rvAction, rvSearchResults;
    private EditText editTextSearch;
    private View heroSection, mainContent, watchlistSection;
    private TextView tvTrendingTitle;
    private RequestQueue requestQueue;
    private final RecyclerView.RecycledViewPool sharedPool = new RecyclerView.RecycledViewPool();

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_home, container, false);
        requestQueue = Volley.newRequestQueue(requireContext());
        
        initViews(view);
        setupSearch();
        
        // Chargement initial des films (Style Netflix)
        loadMovies("https://api.themoviedb.org/3/movie/popular", rvTrending, true);
        loadMovies("https://api.themoviedb.org/3/movie/top_rated", rvTopRated, false);
        loadMovies("https://api.themoviedb.org/3/discover/movie?with_genres=28", rvAction, false);
        
        View btnAskAI = view.findViewById(R.id.btnAskAI);
        if (btnAskAI != null) {
            btnAskAI.setOnClickListener(v -> {
                ChatBotDialog chatBotDialog = new ChatBotDialog();
                chatBotDialog.show(getChildFragmentManager(), "ChatBotDialog");
            });
        }

        // Fix: Utilisation d'un listener sécurisé pour ouvrir la carte GPS
        View btnLocation = view.findViewById(R.id.btnLocation);
        if (btnLocation != null) {
            btnLocation.setOnClickListener(v -> {
                if (getActivity() != null) {
                    Intent intent = new Intent(getActivity(), MapsActivity.class);
                    startActivity(intent);
                }
            });
        }
        
        return view;
    }

    private void initViews(View view) {
        heroViewPager = view.findViewById(R.id.heroViewPager);
        heroSection = view.findViewById(R.id.heroSection);
        rvTrending = view.findViewById(R.id.rvTrending);
        rvTopRated = view.findViewById(R.id.rvTopRated);
        rvWatchlist = view.findViewById(R.id.rvWatchlist);
        rvAction = view.findViewById(R.id.rvAction);
        rvSearchResults = view.findViewById(R.id.rvSearchResults);
        mainContent = view.findViewById(R.id.mainContent);
        tvTrendingTitle = view.findViewById(R.id.tvTrendingTitle);
        editTextSearch = view.findViewById(R.id.editTextSearch);
        watchlistSection = view.findViewById(R.id.watchlistSection);

        // Configuration Netflix des lignes horizontales
        setupNetflixStyleRow(rvTrending);
        setupNetflixStyleRow(rvTopRated);
        setupNetflixStyleRow(rvWatchlist);
        setupNetflixStyleRow(rvAction);

        // Configuration Grille pour la recherche
        if (rvSearchResults != null) {
            rvSearchResults.setLayoutManager(new GridLayoutManager(getContext(), 3));
            rvSearchResults.setHasFixedSize(true);
        }
    }

    private void setupNetflixStyleRow(RecyclerView rv) {
        if (rv == null) return;
        LinearLayoutManager lm = new LinearLayoutManager(getContext(), LinearLayoutManager.HORIZONTAL, false);
        lm.setInitialPrefetchItemCount(4);
        rv.setLayoutManager(lm);
        rv.setHasFixedSize(true);
        rv.setRecycledViewPool(sharedPool);
        rv.setNestedScrollingEnabled(true);
        if (rv.getOnFlingListener() == null) new LinearSnapHelper().attachToRecyclerView(rv);
    }

    private void setupSearch() {
        if (editTextSearch != null) {
            editTextSearch.addTextChangedListener(new TextWatcher() {
                @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
                @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                    String query = s.toString().trim();
                    if (query.length() >= 2) {
                        performSearch(query);
                    } else if (query.isEmpty()) {
                        resetHomeContent();
                    }
                }
                @Override public void afterTextChanged(Editable s) {}
            });
        }
    }

    private void performSearch(String query) {
        try {
            String encodedQuery = URLEncoder.encode(query, "UTF-8");
            String url = "https://api.themoviedb.org/3/search/multi?api_key=" + TMDB_API_KEY + "&query=" + encodedQuery + "&language=fr-FR";
            
            loadMovies(url, rvSearchResults, false);
            
            // On bascule l'affichage vers les résultats
            if (heroSection != null) heroSection.setVisibility(View.GONE);
            if (mainContent != null) mainContent.setVisibility(View.GONE);
            if (rvSearchResults != null) rvSearchResults.setVisibility(View.VISIBLE);
            
        } catch (Exception e) {
            Log.e(TAG, "Search error: " + e.getMessage());
        }
    }

    private void resetHomeContent() {
        if (rvSearchResults != null) rvSearchResults.setVisibility(View.GONE);
        if (heroSection != null) heroSection.setVisibility(View.VISIBLE);
        if (mainContent != null) mainContent.setVisibility(View.VISIBLE);
        loadWatchlist();
    }

    @Override
    public void onResume() {
        super.onResume();
        loadWatchlist();
    }

    private void loadWatchlist() {
        if (getContext() == null || (editTextSearch != null && editTextSearch.getText().length() > 0)) return;
        AppDatabase db = AppDatabase.getInstance(getContext());
        List<MovieEntity> entities = db.movieDao().getAllWatchlist();
        if (entities != null && !entities.isEmpty() && watchlistSection != null) {
            watchlistSection.setVisibility(View.VISIBLE);
            MyMovieData[] movies = new MyMovieData[entities.size()];
            for (int i = 0; i < entities.size(); i++) {
                movies[i] = new MyMovieData(entities.get(i).getId(), entities.get(i).getTitle(), 
                        entities.get(i).getReleaseDate(), entities.get(i).getPosterPath());
            }
            if (rvWatchlist != null) rvWatchlist.setAdapter(new MyMovieAdapter(movies, getContext()));
        }
    }

    private void loadMovies(String url, RecyclerView recyclerView, boolean isHero) {
        if (getContext() == null) return;
        if (!url.contains("api_key")) url += (url.contains("?") ? "&" : "?") + "api_key=" + TMDB_API_KEY;
        
        JsonObjectRequest request = new JsonObjectRequest(Request.Method.GET, url, null,
            response -> {
                try {
                    JSONArray results = response.getJSONArray("results");
                    List<MyMovieData> movieList = new ArrayList<>();
                    for (int i = 0; i < results.length(); i++) {
                        JSONObject obj = results.getJSONObject(i);
                        String mediaType = obj.optString("media_type", "movie");
                        if (!mediaType.equals("person")) {
                            movieList.add(new MyMovieData(obj.getInt("id"), 
                                    obj.optString("title", obj.optString("name", "Sans titre")),
                                    obj.optString("release_date", obj.optString("first_air_date", "N/A")), 
                                    obj.optString("poster_path", "")));
                        }
                    }
                    MyMovieData[] moviesArray = movieList.toArray(new MyMovieData[0]);
                    if (isHero && heroViewPager != null) heroViewPager.setAdapter(new HeroAdapter(moviesArray, getContext()));
                    if (recyclerView != null) {
                        recyclerView.setAdapter(new MyMovieAdapter(moviesArray, getContext()));
                    }
                } catch (JSONException e) { Log.e(TAG, "JSON Error"); }
            }, error -> { Log.e(TAG, "Volley Error"); });
        requestQueue.add(request);
    }
}
