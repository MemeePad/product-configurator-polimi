package it.polimi.tiw.configurator.dao;

import it.polimi.tiw.configurator.model.User;

import java.util.Optional;

public interface UserDao {
    Optional<User> findById(long id);

    Optional<User> findByUsername(String username);

    long create(User user);
}
