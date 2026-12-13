package it.polimi.tiw.configurator.service;

import it.polimi.tiw.configurator.dao.UserDao;
import it.polimi.tiw.configurator.dao.jdbc.JdbcDaoFactory;
import it.polimi.tiw.configurator.model.User;

import java.util.Optional;

public class AuthenticationService {

    public Optional<User> authenticate(String username, String plainPassword) {
        if (username == null || username.isBlank() || plainPassword == null || plainPassword.isBlank()) {
            return Optional.empty();
        }

        return TransactionManager.inTransaction(connection -> {
            UserDao userDao = new JdbcDaoFactory(connection).userDao();
            Optional<User> userOpt = userDao.findByUsername(username);
            if (userOpt.isEmpty()) {
                return Optional.empty();
            }

            User user = userOpt.get();
            boolean valid = PasswordService.verifyPassword(plainPassword, user.getPasswordHash());
            return valid ? Optional.of(user) : Optional.empty();
        });
    }
}
