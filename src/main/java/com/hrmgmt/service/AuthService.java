package com.hrmgmt.service;

import com.hrmgmt.dao.UserDAO;
import com.hrmgmt.model.User;
import com.hrmgmt.util.ValidationException;
import com.hrmgmt.util.ValidationUtil;

import java.sql.SQLException;

/** Dịch vụ xác thực tài khoản đăng nhập. */
public class AuthService {

    private final UserDAO userDAO = new UserDAO();

    public User login(String username, String password) throws SQLException {
        String user = ValidationUtil.requireNonBlank(username, "Tên đăng nhập");
        String pass = ValidationUtil.requireNonBlank(password, "Mật khẩu");
        return userDAO.authenticate(user, pass)
                .orElseThrow(() -> new ValidationException("Tên đăng nhập hoặc mật khẩu không đúng."));
    }
}
