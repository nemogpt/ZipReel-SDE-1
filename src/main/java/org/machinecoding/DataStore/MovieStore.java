package org.machinecoding.DataStore;

import org.machinecoding.model.Movie;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

public class MovieStore {
    public final static HashMap<Integer, Movie> movies = new HashMap<>();

    public void addMovie(Movie movie) {
        if (movies.containsKey(movie.id()))
            throw new RuntimeException("Duplicate movie ID!");
        movies.put(movie.id(), movie);
    }

    public List<Movie> getAll() {
        return new ArrayList<>(movies.values());
    }

    public Movie searchByTitle(String title) {
        return movies.values().stream().filter(movie -> movie.title().equals(title)).findFirst().orElse(null);
    }

    public List<Movie> searchByGenre(String genre) {
        return movies.values().stream().filter(movie -> movie.Genre().equals(genre)).toList();
    }

    public List<Movie> searchByYear(int year) {
        return movies.values().stream().filter(m -> m.releaseYear() == year).toList();
    }
}
