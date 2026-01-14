package org.machinecoding.Repository;

import org.machinecoding.DataStore.MovieStore;
import org.machinecoding.model.Movie;

import java.util.List;

public class MoviesRepository {
    private final MovieStore movieStore;

    public MoviesRepository(MovieStore movieStore) {
        this.movieStore = movieStore;
    }

    public void addMovie(Movie movie) {
        movieStore.addMovie(movie);
    }

    public Movie getByTitle(String title) {
        return movieStore.searchByTitle(title);
    }

    public List<Movie> getByYear(int year) {
        return movieStore.searchByYear(year);
    }

    public List<Movie> getByGenre(String genre) {
        return movieStore.searchByGenre(genre);
    }


}
