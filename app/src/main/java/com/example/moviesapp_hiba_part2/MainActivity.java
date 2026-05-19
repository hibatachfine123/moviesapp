package com.example.moviesapp_hiba_part2;

import android.os.Bundle;
import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.floatingactionbutton.FloatingActionButton;

public class MainActivity extends AppCompatActivity {

    private Fragment homeFragment, moviesFragment, tvShowsFragment, categoriesFragment, profileFragment;
    private Fragment activeFragment;
    private BottomNavigationView bottomNav;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        bottomNav = findViewById(R.id.bottomNav);
        FloatingActionButton fabChatbot = findViewById(R.id.fabChatbot);

        // Initialisation des fragments (instances persistantes pour conserver l'état)
        homeFragment = new HomeFragment();
        moviesFragment = new MoviesFragment();
        tvShowsFragment = new TvShowsFragment();
        categoriesFragment = new CategoriesFragment();
        profileFragment = new ProfileFragment();

        // On commence par Home
        activeFragment = homeFragment;

        // Ajout initial de tous les fragments au FragmentManager
        getSupportFragmentManager().beginTransaction()
                .add(R.id.fragmentContainer, profileFragment, "profile").hide(profileFragment)
                .add(R.id.fragmentContainer, categoriesFragment, "categories").hide(categoriesFragment)
                .add(R.id.fragmentContainer, tvShowsFragment, "tvshows").hide(tvShowsFragment)
                .add(R.id.fragmentContainer, moviesFragment, "movies").hide(moviesFragment)
                .add(R.id.fragmentContainer, homeFragment, "home")
                .commit();

        // Configuration de la navigation par onglets
        bottomNav.setOnItemSelectedListener(item -> {
            int id = item.getItemId();
            if (id == R.id.nav_home) {
                switchFragment(homeFragment);
                return true;
            } else if (id == R.id.nav_movies) {
                switchFragment(moviesFragment);
                return true;
            } else if (id == R.id.nav_tvshows) {
                switchFragment(tvShowsFragment);
                return true;
            } else if (id == R.id.nav_categories) {
                switchFragment(categoriesFragment);
                return true;
            } else if (id == R.id.nav_profile) {
                switchFragment(profileFragment);
                return true;
            }
            return false;
        });

        // Ouverture du ChatBot
        fabChatbot.setOnClickListener(v -> {
            ChatBotDialog chatBotDialog = new ChatBotDialog();
            chatBotDialog.show(getSupportFragmentManager(), "ChatBotDialog");
        });

        // Gestion du retour (OnBackPressed) moderne
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (activeFragment != homeFragment) {
                    bottomNav.setSelectedItemId(R.id.nav_home);
                } else {
                    setEnabled(false);
                    getOnBackPressedDispatcher().onBackPressed();
                }
            }
        });
    }

    private void switchFragment(Fragment fragment) {
        if (fragment == activeFragment) return;

        getSupportFragmentManager().beginTransaction()
                .setCustomAnimations(R.anim.slide_in_right, R.anim.slide_out_left)
                .hide(activeFragment)
                .show(fragment)
                .commit();
        
        activeFragment = fragment;
    }
}
