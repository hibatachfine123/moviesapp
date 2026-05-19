package com.example.moviesapp_hiba_part2;

import android.content.Context;
import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;

@Database(entities = {MovieEntity.class}, version = 1)
public abstract class AppDatabase extends RoomDatabase {
    private static AppDatabase instance;

    public abstract MovieDao movieDao();

    public static synchronized AppDatabase getInstance(Context context) {
        if (instance == null) {
            instance = Room.databaseBuilder(context.getApplicationContext(),
                    AppDatabase.class, "movie_db")
                    .fallbackToDestructiveMigration()
                    .allowMainThreadQueries() // Pour simplifier pour ce projet, mais à éviter en prod
                    .build();
        }
        return instance;
    }
}