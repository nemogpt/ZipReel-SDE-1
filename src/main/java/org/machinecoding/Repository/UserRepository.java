package org.machinecoding.Repository;

import org.machinecoding.DataStore.MovieStore;
import org.machinecoding.DataStore.UserStore;
import org.machinecoding.model.User;

public class UserRepository {
    UserStore userStore = new UserStore();
    public void save(User user) {
        userStore.addUser(user);
    }
    public User get(int id) {
        return userStore.getUserById(id);
    }

}
