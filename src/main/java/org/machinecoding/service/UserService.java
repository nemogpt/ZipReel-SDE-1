package org.machinecoding.service;

import org.machinecoding.Repository.UserRepository;
import org.machinecoding.model.User;
import org.machinecoding.utils.ValidationUtil;

public class UserService {
    private final UserRepository userRepository;

    public UserService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    public void createUser(String name, String genre, int id) {
        ValidationUtil.isBlankOrNull(name);
        ValidationUtil.isBlankOrNull(genre);
        User newUser = User.builder().id(id).name(name).preferredGenre(genre).build();
        userRepository.save(newUser);
        System.out.println("User " + name + " added Successfully");
    }
}
