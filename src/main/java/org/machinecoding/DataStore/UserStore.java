package org.machinecoding.DataStore;

import org.machinecoding.model.User;

import java.util.HashMap;

public class UserStore {
    public final static HashMap<Integer, User> users = new HashMap<>();

    public void addUser(User user) {
        if (users.containsKey(user.id())) {
            throw new RuntimeException("Duplicate user ID!");
        }
        users.put(user.id(), user);
    }

    public User getUserById(Integer id) {
        return users.get(id);

    }

}
