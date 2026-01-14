package org.machinecoding.service;

import org.machinecoding.Repository.MoviesRepository;
import org.machinecoding.model.Movie;

public class MoviesService {
    private final MoviesRepository moviesRepository;

    public MoviesService(MoviesRepository moviesRepository) {
        this.moviesRepository = moviesRepository;
    }
//    private final CacheRepository cacheRepository;


    public void createMovie(Movie movie) {
        moviesRepository.addMovie(movie);
    }
    
}
