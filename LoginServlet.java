package com.ordertracking.servlet;

import com.ordertracking.model.User;
import com.ordertracking.util.DBConnection;
import com.ordertracking.util.PasswordEncryption;
import com.ordertracking.util.ValidationUtil;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import java.io.IOException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;

@WebServlet("/LoginServlet")
public class LoginServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;

    protected void doPost(HttpServletRequest request, HttpServletResponse response) 
            throws ServletException, IOException {
        
        response.setContentType("application/json");
        
        String username = request.getParameter("username");
        String password = request.getParameter("password");

        // Validate input
        if (ValidationUtil.isEmpty(username) || ValidationUtil.isEmpty(password)) {
            response.getWriter().write("{\"success\": false, \"message\": \"Username and password required\"}");
            return;
        }

        Connection conn = null;
        PreparedStatement pstmt = null;
        ResultSet rs = null;

        try {
            conn = DBConnection.getConnection();
            
            // Use parameterized queries to prevent SQL injection
            String query = "SELECT user_id, username, password, email, user_type, full_name, is_active " +
                          "FROM users WHERE username = ? AND is_active = TRUE";
            
            pstmt = conn.prepareStatement(query);
            pstmt.setString(1, username);
            rs = pstmt.executeQuery();

            if (rs.next()) {
                // Verify password
                String encryptedPassword = PasswordEncryption.encryptMD5(password);
                String storedPassword = rs.getString("password");

                if (encryptedPassword.equals(storedPassword)) {
                    // Create user object
                    User user = new User();
                    user.setUserId(rs.getInt("user_id"));
                    user.setUsername(rs.getString("username"));
                    user.setEmail(rs.getString("email"));
                    user.setUserType(rs.getString("user_type"));
                    user.setFullName(rs.getString("full_name"));

                    // Create session
                    HttpSession session = request.getSession(true);
                    session.setAttribute("user", user);
                    session.setAttribute("userId", user.getUserId());
                    session.setAttribute("userType", user.getUserType());
                    session.setMaxInactiveInterval(30 * 60); // 30 minutes

                    response.getWriter().write("{\"success\": true, \"message\": \"Login successful\", " +
                                             "\"userType\": \"" + user.getUserType() + "\"}");
                    
                    // Log audit
                    logAudit(conn, user.getUserId(), "LOGIN_SUCCESS", "User", user.getUserId(), 
                            null, "Success", request.getRemoteAddr());
                } else {
                    response.getWriter().write("{\"success\": false, \"message\": \"Invalid password\"}");
                    logAudit(conn, null, "LOGIN_FAILED", "User", null, null, 
                            "Invalid password", request.getRemoteAddr());
                }
            } else {
                response.getWriter().write("{\"success\": false, \"message\": \"User not found\"}");
                logAudit(conn, null, "LOGIN_FAILED", "User", null, null, 
                        "User not found", request.getRemoteAddr());
            }
        } catch (Exception e) {
            System.err.println("Login error: " + e.getMessage());
            response.getWriter().write("{\"success\": false, \"message\": \"An error occurred during login\"}");
        } finally {
            try {
                if (rs != null) rs.close();
                if (pstmt != null) pstmt.close();
                if (conn != null) DBConnection.closeConnection(conn);
            } catch (Exception e) {
                System.err.println("Error closing resources: " + e.getMessage());
            }
        }
    }

    private void logAudit(Connection conn, Integer userId, String action, 
                         String entityType, Integer entityId, String oldValue, 
                         String newValue, String ipAddress) {
        try {
            String query = "INSERT INTO audit_log (user_id, action, entity_type, entity_id, old_value, new_value, ip_address) " +
                          "VALUES (?, ?, ?, ?, ?, ?, ?)";
            PreparedStatement pstmt = conn.prepareStatement(query);
            pstmt.setObject(1, userId);
            pstmt.setString(2, action);
            pstmt.setString(3, entityType);
            pstmt.setObject(4, entityId);
            pstmt.setString(5, oldValue);
            pstmt.setString(6, newValue);
            pstmt.setString(7, ipAddress);
            pstmt.executeUpdate();
            pstmt.close();
        } catch (Exception e) {
            System.err.println("Error logging audit: " + e.getMessage());
        }
    }
}