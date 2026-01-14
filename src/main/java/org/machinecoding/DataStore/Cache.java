package org.machinecoding.DataStore;

import org.machinecoding.model.Movie;
import org.machinecoding.model.User;

import java.util.HashMap;

public class Cache {
    private final static HashMap<String, Movie> moviesL1Cache = new HashMap<>();
    private final static HashMap<String, User> moviesL2Cache = new HashMap<>();
}
