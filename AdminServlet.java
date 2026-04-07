package com.ordertracking.servlet;

import com.ordertracking.util.DBConnection;
import com.ordertracking.util.ValidationUtil;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import org.json.simple.JSONArray;
import org.json.simple.JSONObject;
import java.io.IOException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.time.LocalDateTime;

@WebServlet("/AdminServlet")
public class AdminServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;

    protected void doPost(HttpServletRequest request, HttpServletResponse response) 
            throws ServletException, IOException {
        
        response.setContentType("application/json");
        
        HttpSession session = request.getSession();
        String userType = (String) session.getAttribute("userType");
        Integer userId = (Integer) session.getAttribute("userId");

        if (userId == null || !"ADMIN".equals(userType)) {
            response.getWriter().write("{\"success\": false, \"message\": \"Unauthorized access\"}");
            return;
        }

        String action = request.getParameter("action");

        if ("createOrder".equals(action)) {
            createOrder(request, response, userId);
        } else if ("updateOrderStatus".equals(action)) {
            updateOrderStatus(request, response, userId);
        } else if ("getAnalytics".equals(action)) {
            getAnalytics(request, response);
        }
    }

    private void createOrder(HttpServletRequest request, HttpServletResponse response, Integer adminId) 
            throws IOException {
        
        String customerId = request.getParameter("customerId");
        String totalAmount = request.getParameter("totalAmount");
        String estimatedDelivery = request.getParameter("estimatedDelivery");

        if (ValidationUtil.isEmpty(customerId) || ValidationUtil.isEmpty(totalAmount)) {
            response.getWriter().write("{\"success\": false, \"message\": \"Missing required fields\"}");
            return;
        }

        Connection conn = null;
        PreparedStatement pstmt = null;
        ResultSet rs = null;

        try {
            conn = DBConnection.getConnection();

            String query = "INSERT INTO orders (customer_id, estimated_delivery, total_amount, payment_status) " +
                          "VALUES (?, ?, ?, 'PENDING')";

            pstmt = conn.prepareStatement(query, PreparedStatement.RETURN_GENERATED_KEYS);
            pstmt.setInt(1, Integer.parseInt(customerId));
            pstmt.setString(2, estimatedDelivery);
            pstmt.setDouble(3, Double.parseDouble(totalAmount));
            pstmt.executeUpdate();

            rs = pstmt.getGeneratedKeys();
            if (rs.next()) {
                int orderId = rs.getInt(1);

                // Add initial status
                addOrderStatus(conn, orderId, "ORDERED", "Warehouse", "Order created by admin", adminId);

                JSONObject result = new JSONObject();
                result.put("success", true);
                result.put("message", "Order created successfully");
                result.put("orderId", orderId);
                response.getWriter().write(result.toString());
            }
        } catch (Exception e) {
            System.err.println("Error creating order: " + e.getMessage());
            response.getWriter().write("{\"success\": false, \"message\": \"Error creating order\"}");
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

    private void updateOrderStatus(HttpServletRequest request, HttpServletResponse response, Integer adminId) 
            throws IOException {
        
        String orderId = request.getParameter("orderId");
        String status = request.getParameter("status");
        String location = request.getParameter("location");
        String description = request.getParameter("description");

        if (!ValidationUtil.isValidOrderId(orderId) || ValidationUtil.isEmpty(status)) {
            response.getWriter().write("{\"success\": false, \"message\": \"Invalid order ID or status\"}");
            return;
        }

        Connection conn = null;

        try {
            conn = DBConnection.getConnection();
            addOrderStatus(conn, Integer.parseInt(orderId), status, location, description, adminId);

            JSONObject result = new JSONObject();
            result.put("success", true);
            result.put("message", "Order status updated successfully");
            response.getWriter().write(result.toString());
        } catch (Exception e) {
            System.err.println("Error updating order status: " + e.getMessage());
            response.getWriter().write("{\"success\": false, \"message\": \"Error updating order status\"}");
        } finally {
            if (conn != null) DBConnection.closeConnection(conn);
        }
    }

    private void getAnalytics(HttpServletRequest request, HttpServletResponse response) 
            throws IOException {
        
        Connection conn = null;
        PreparedStatement pstmt = null;
        ResultSet rs = null;

        try {
            conn = DBConnection.getConnection();

            JSONObject analytics = new JSONObject();

            // Total orders
            String query = "SELECT COUNT(*) as total FROM orders";
            pstmt = conn.prepareStatement(query);
            rs = pstmt.executeQuery();
            if (rs.next()) {
                analytics.put("totalOrders", rs.getInt("total"));
            }

            // Pending orders
            query = "SELECT COUNT(*) as pending FROM orders o " +
                   "WHERE o.order_id = (SELECT order_id FROM order_status WHERE order_id = o.order_id " +
                   "AND status IN ('ORDERED', 'SHIPPED', 'OUT_FOR_DELIVERY') " +
                   "ORDER BY status_id DESC LIMIT 1)";
            pstmt = conn.prepareStatement(query);
            rs = pstmt.executeQuery();
            if (rs.next()) {
                analytics.put("pendingOrders", rs.getInt("pending"));
            }

            // Delivered orders
            query = "SELECT COUNT(*) as delivered FROM orders o " +
                   "WHERE o.order_id = (SELECT order_id FROM order_status WHERE order_id = o.order_id " +
                   "AND status = 'DELIVERED' ORDER BY status_id DESC LIMIT 1)";
            pstmt = conn.prepareStatement(query);
            rs = pstmt.executeQuery();
            if (rs.next()) {
                analytics.put("deliveredOrders", rs.getInt("delivered"));
            }

            // Revenue
            query = "SELECT SUM(total_amount) as revenue FROM orders WHERE payment_status = 'PAID'";
            pstmt = conn.prepareStatement(query);
            rs = pstmt.executeQuery();
            if (rs.next()) {
                analytics.put("totalRevenue", rs.getDouble("revenue"));
            }

            JSONObject result = new JSONObject();
            result.put("success", true);
            result.put("analytics", analytics);
            response.getWriter().write(result.toString());
        } catch (Exception e) {
            System.err.println("Error fetching analytics: " + e.getMessage());
            response.getWriter().write("{\"success\": false, \"message\": \"Error fetching analytics\"}");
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

    private void addOrderStatus(Connection conn, int orderId, String status, String location, 
                               String description, Integer updatedBy) throws Exception {
        
        String query = "INSERT INTO order_status (order_id, status, location, description, updated_by) " +
                      "VALUES (?, ?, ?, ?, ?)";
        
        PreparedStatement pstmt = conn.prepareStatement(query);
        pstmt.setInt(1, orderId);
        pstmt.setString(2, status);
        pstmt.setString(3, location);
        pstmt.setString(4, description);
        pstmt.setObject(5, updatedBy);
        pstmt.executeUpdate();
        pstmt.close();
    }
}