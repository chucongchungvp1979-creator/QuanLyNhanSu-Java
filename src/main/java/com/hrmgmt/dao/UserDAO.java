package com.hrmgmt.dao;

import com.hrmgmt.config.DatabaseConnection;
import com.hrmgmt.model.User;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Optional;

/** DAO truy vấn bảng tài khoản dbo.users. */
public class UserDAO {

    public Optional<User> authenticate(String username, String password) throws SQLException {
        String sql = "SELECT user_id, username, password, full_name, role, active "
                + "FROM dbo.users WHERE username = ? AND password = ? AND active = 1";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, username);
            ps.setString(2, password);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    User u = new User(
                            rs.getInt("user_id"),
                            rs.getString("username"),
                            rs.getString("password"),
                            rs.getString("full_name"),
                            rs.getString("role"),
                            rs.getBoolean("active"));
                    return Optional.of(u);
                }
            }
        }
        return Optional.empty();
    }
}
