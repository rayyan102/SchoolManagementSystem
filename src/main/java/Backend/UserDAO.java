
package Backend;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class UserDAO {

    public User login(String email, String password) {

        String sql = "SELECT * FROM users WHERE LOWER(email) = LOWER(?) AND pass = ?";

        try (Connection con = DataBaseConnection.getConnection()) {

            if (con == null) {
                System.err.println("LOGIN ERROR: Database connection is NULL!");
                return null;
            }

            System.out.println("LOGIN DEBUG: Database connection successful.");

            try (PreparedStatement ps = con.prepareStatement(sql)) {

                ps.setString(1, email);
                ps.setString(2, password);

                try (ResultSet rs = ps.executeQuery()) {

                    if (rs.next()) {

                        int userId = rs.getInt("USER_ID");
                        String userEmail = rs.getString("EMAIL");
                        String userPassword = rs.getString("PASS");
                        String userRole = rs.getString("USER_ROLE");

                        System.out.println("LOGIN DEBUG: User found. Role = " + userRole);

                        return new User(
                            userId,
                            userEmail,
                            userPassword,
                            userRole
                        );
                    }

                    System.out.println("LOGIN DEBUG: No matching user found.");
                    return null;
                }
            }

        } catch (SQLException e) {

            System.err.println("LOGIN DATABASE ERROR:");
            e.printStackTrace();

            return null;

        } catch (Exception e) {

            System.err.println("LOGIN UNEXPECTED ERROR:");
            e.printStackTrace();

            return null;
        }
    }
}
