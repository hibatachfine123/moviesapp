package com.example.moviesapp_hiba_part2;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "watchlist")
public class MovieEntity {
    @PrimaryKey
    private int id;
    private String title;
    private String releaseDate;
    private String posterPath;

    public MovieEntity(int id, String title, String releaseDate, String posterPath) {
        this.id = id;
        this.title = title;
        this.releaseDate = releaseDate;
        this.posterPath = posterPath;
    }

    public int getId() { return id; }
    public String getTitle() { return title; }
    public String getReleaseDate() { return releaseDate; }
    public String getPosterPath() { return posterPath; }
}