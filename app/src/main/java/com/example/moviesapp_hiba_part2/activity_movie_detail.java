package com.example.moviesapp_hiba_part2;

import static android.content.ContentValues.TAG;
import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.android.volley.Request;
import com.android.volley.RequestQueue;
import com.android.volley.toolbox.JsonObjectRequest;
import com.android.volley.toolbox.Volley;
import com.bumptech.glide.Glide;
import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.OnMapReadyCallback;
import com.google.android.gms.maps.SupportMapFragment;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.MarkerOptions;
import com.google.android.material.button.MaterialButton;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import java.util.ArrayList;
import java.util.List;

public class activity_movie_detail extends AppCompatActivity implements OnMapReadyCallback {
    private SupportMapFragment mapFragment;
    private TextView descriptionTextView, Name, textYear;
    private ImageView img;
    private String trailerKey;
    private RequestQueue requestQueue;
    private MaterialButton playButton, btnWatchlist;
    private RecyclerView rvSimilarMovies;
    private static final int LOCATION_PERMISSION_REQUEST_CODE = 1001;
    private GoogleMap mMap;
    private int currentMovieId;
    private String currentTitle, currentPoster, currentReleaseDate;
    private static final String TMDB_API_KEY = "e21c9bd08ef733416fa4adc42dad2a14";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_movie_detail);
        
        descriptionTextView = findViewById(R.id.Details);
        img = findViewById(R.id.imageview);
        Name = findViewById(R.id.textName);
        textYear = findViewById(R.id.textYear);
        playButton = findViewById(R.id.playButton);
        btnWatchlist = findViewById(R.id.btnWatchlist);
        rvSimilarMovies = findViewById(R.id.rvSimilarMovies);
        
        requestQueue = Volley.newRequestQueue(this);
        
        currentMovieId = getIntent().getIntExtra("movieId", -1);
        if (currentMovieId != -1) {
            setupSimilarMoviesRV();
            fetchMovieDetails(currentMovieId);
            fetchSimilarMovies(currentMovieId);
            updateWatchlistButton();
        }
        
        playButton.setOnClickListener(v -> playMovie());
        btnWatchlist.setOnClickListener(v -> toggleWatchlist());
        
        mapFragment = (SupportMapFragment) getSupportFragmentManager().findFragmentById(R.id.map);
        if (mapFragment != null) {
            mapFragment.getMapAsync(this);
        }
    }

    private void setupSimilarMoviesRV() {
        rvSimilarMovies.setLayoutManager(new LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false));
        rvSimilarMovies.setHasFixedSize(true);
    }

    private void updateWatchlistButton() {
        boolean isInWatchlist = AppDatabase.getInstance(this).movieDao().isInWatchlist(currentMovieId);
        if (isInWatchlist) {
            btnWatchlist.setText("In My List");
            btnWatchlist.setIcon(ContextCompat.getDrawable(this, android.R.drawable.checkbox_on_background));
        } else {
            btnWatchlist.setText("My List");
            btnWatchlist.setIcon(ContextCompat.getDrawable(this, android.R.drawable.ic_input_add));
        }
    }

    private void toggleWatchlist() {
        MovieDao dao = AppDatabase.getInstance(this).movieDao();
        MovieEntity entity = new MovieEntity(currentMovieId, currentTitle, currentReleaseDate, currentPoster);
        if (dao.isInWatchlist(currentMovieId)) {
            dao.removeFromWatchlist(entity);
            Toast.makeText(this, "Removed from Watchlist", Toast.LENGTH_SHORT).show();
        } else {
            dao.addToWatchlist(entity);
            Toast.makeText(this, "Added to Watchlist", Toast.LENGTH_SHORT).show();
        }
        updateWatchlistButton();
    }

    public void onBackPressed(View view) {
        getOnBackPressedDispatcher().onBackPressed();
    }

    private void fetchMovieDetails(int movieId) {
        String movieDetailsUrl = "https://api.themoviedb.org/3/movie/" + movieId + "?api_key=" + TMDB_API_KEY;
        String movieVideosUrl = "https://api.themoviedb.org/3/movie/" + movieId + "/videos?api_key=" + TMDB_API_KEY;

        JsonObjectRequest movieDetailsRequest = new JsonObjectRequest(Request.Method.GET, movieDetailsUrl, null, response -> {
            try {
                currentTitle = response.getString("title");
                String movieDescription = response.getString("overview");
                currentReleaseDate = response.getString("release_date");
                currentPoster = response.getString("poster_path");
                
                String year = currentReleaseDate.contains("-") ? currentReleaseDate.split("-")[0] : currentReleaseDate;
                String imageUrl = "https://image.tmdb.org/t/p/w500" + currentPoster;
                
                Name.setText(currentTitle);
                descriptionTextView.setText(movieDescription);
                textYear.setText(year);
                Glide.with(this).load(imageUrl).into(img);
            } catch (JSONException e) {
                e.printStackTrace();
            }
        }, error -> Log.e(TAG, "Error fetching details"));

        JsonObjectRequest movieVideosRequest = new JsonObjectRequest(Request.Method.GET, movieVideosUrl, null, response -> {
            try {
                if (response.has("results")) {
                    JSONArray results = response.getJSONArray("results");
                    for (int i = 0; i < results.length(); i++) {
                        JSONObject video = results.getJSONObject(i);
                        if (video.getString("type").equals("Trailer") && video.getString("site").equals("YouTube")) {
                            trailerKey = video.getString("key");
                            break;
                        }
                    }
                }
            } catch (JSONException e) {
                e.printStackTrace();
            }
        }, null);

        requestQueue.add(movieDetailsRequest);
        requestQueue.add(movieVideosRequest);
    }

    private void fetchSimilarMovies(int movieId) {
        String url = "https://api.themoviedb.org/3/movie/" + movieId + "/similar?api_key=" + TMDB_API_KEY;
        
        JsonObjectRequest request = new JsonObjectRequest(Request.Method.GET, url, null, response -> {
            try {
                JSONArray results = response.getJSONArray("results");
                List<MyMovieData> movieList = new ArrayList<>();
                for (int i = 0; i < Math.min(results.length(), 10); i++) {
                    JSONObject obj = results.getJSONObject(i);
                    movieList.add(new MyMovieData(obj.getInt("id"), obj.getString("title"),
                            obj.optString("release_date", "N/A"), obj.optString("poster_path", "")));
                }
                rvSimilarMovies.setAdapter(new MyMovieAdapter(movieList.toArray(new MyMovieData[0]), this));
            } catch (JSONException e) {
                e.printStackTrace();
            }
        }, null);
        requestQueue.add(request);
    }

    private void playMovie() {
        Intent intent = new Intent(this, VideoPlayer.class);
        intent.putExtra("movieId", currentMovieId);
        if (trailerKey != null) {
            intent.putExtra("videoUrl", "https://www.youtube.com/embed/" + trailerKey);
        }
        startActivity(intent);
    }

    @Override
    public void onMapReady(GoogleMap googleMap) {
        mMap = googleMap;
        enableUserLocation();
        LatLng cinemaLocation = new LatLng(33.596460, -7.615480);
        mMap.addMarker(new MarkerOptions().position(cinemaLocation).title("Cinema Rex"));
        mMap.moveCamera(CameraUpdateFactory.newLatLngZoom(cinemaLocation, 14));
    }

    private void enableUserLocation() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
            if (mMap != null) mMap.setMyLocationEnabled(true);
        } else {
            ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.ACCESS_FINE_LOCATION}, LOCATION_PERMISSION_REQUEST_CODE);
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == LOCATION_PERMISSION_REQUEST_CODE) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                enableUserLocation();
            }
        }
    }
}
