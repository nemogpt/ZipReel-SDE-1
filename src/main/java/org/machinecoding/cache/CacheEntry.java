package org.machinecoding.cache;

import lombok.Builder;
import lombok.Value;
import org.machinecoding.model.Movie;

@Builder
public class CacheEntry {
    Movie movie;
    int frequency;
    public CacheEntry(Movie movie) {
        this(movie, 1);
    }

    // Added all-args constructor required by Lombok's builder
    public CacheEntry(Movie movie, int frequency) {
        this.movie = movie;
        this.frequency = frequency;
    }
}
