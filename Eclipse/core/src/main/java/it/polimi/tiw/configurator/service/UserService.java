package it.polimi.tiw.configurator.service;

import it.polimi.tiw.configurator.dao.UserDao;
import it.polimi.tiw.configurator.dao.jdbc.JdbcDaoFactory;
import it.polimi.tiw.configurator.model.Role;
import it.polimi.tiw.configurator.model.User;

import java.time.LocalDate;
import java.util.Optional;

public class UserService {
    public Optional<User> findById(long id) {
        return TransactionManager.inTransaction(connection -> {
            UserDao userDao = new JdbcDaoFactory(connection).userDao();
            return userDao.findById(id);
        });
    }

    public Optional<User> findByUsername(String username) {
        return TransactionManager.inTransaction(connection -> {
            UserDao userDao = new JdbcDaoFactory(connection).userDao();
            return userDao.findByUsername(username);
        });
    }

    public long registerClient(String firstName, String lastName, String username, String plainPassword,
                               String city, String address, LocalDate birthDate) {
        String normalizedUsername = requireText(username, "Username obbligatorio");
        String normalizedFirstName = requireText(firstName, "Nome obbligatorio");
        String normalizedLastName = requireText(lastName, "Cognome obbligatorio");
        String normalizedCity = requireText(city, "Citta obbligatoria");
        String normalizedAddress = requireText(address, "Indirizzo obbligatorio");
        if (plainPassword == null || plainPassword.isBlank()) {
            throw new ValidationException("Password obbligatoria");
        }
        if (birthDate == null) {
            throw new ValidationException("Data di nascita obbligatoria");
        }
        if (birthDate.isAfter(LocalDate.now())) {
            throw new ValidationException("La data di nascita non puo essere futura");
        }

        return TransactionManager.inTransaction(connection -> {
            UserDao userDao = new JdbcDaoFactory(connection).userDao();
            if (userDao.findByUsername(normalizedUsername).isPresent()) {
                throw new ValidationException("Username gia registrato");
            }

            User user = new User();
            user.setUsername(normalizedUsername);
            user.setPasswordHash(PasswordService.hashPassword(plainPassword));
            user.setFirstName(normalizedFirstName);
            user.setLastName(normalizedLastName);
            user.setCity(normalizedCity);
            user.setAddress(normalizedAddress);
            user.setBirthDate(birthDate);
            user.setRole(Role.CLIENT);
            return userDao.create(user);
        });
    }

    private String requireText(String value, String message) {
        if (value == null || value.isBlank()) {
            throw new ValidationException(message);
        }
        return value.trim();
    }
}
