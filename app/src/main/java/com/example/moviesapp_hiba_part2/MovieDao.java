package com.example.moviesapp_hiba_part2;

import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import java.util.List;

@Dao
public interface MovieDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void addToWatchlist(MovieEntity movie);

    @Delete
    void removeFromWatchlist(MovieEntity movie);

    @Query("SELECT * FROM watchlist")
    List<MovieEntity> getAllWatchlist();

    @Query("SELECT EXISTS(SELECT * FROM watchlist WHERE id = :id)")
    boolean isInWatchlist(int id);
}