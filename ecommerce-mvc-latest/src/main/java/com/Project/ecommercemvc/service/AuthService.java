package com.omar.ecommercemvc.service;

import com.omar.ecommercemvc.dao.UserDAO;
import com.omar.ecommercemvc.model.User;
import org.mindrot.jbcrypt.BCrypt;

import java.util.List;

public class AuthService {

    private final UserDAO userDAO = new UserDAO();

    public boolean register(User user) {
        boolean userExists = userDAO.existsByEmailOrUsername(user.getEmail(), user.getUsername());
        if (userExists) {
            return false;
        }
        String hashedPassword = BCrypt.hashpw(user.getPassword(), BCrypt.gensalt());
        user.setPassword(hashedPassword);
        if (user.getRole() == null || user.getRole().isEmpty()) {
            user.setRole("USER");
        }
        userDAO.save(user);
        return true;
    }

    public User login(String email, String password) {
        User user = userDAO.findByEmail(email);
        if (user == null) {
            return null;
        }
        boolean isPasswordCorrect = BCrypt.checkpw(password, user.getPassword());
        if (isPasswordCorrect) {
            return user;
        }
        return null;
    }

    public User getUserById(Long id) {
        return userDAO.findById(id);
    }

    public List<User> getAllUsers() {
        return userDAO.findAll();
    }

    public boolean updateUser(User user) {
        return userDAO.update(user);
    }

    public boolean deleteUser(Long id) {
        return userDAO.deleteById(id);
    }
}