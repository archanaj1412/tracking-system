package com.ordertracking.servlet;

import com.ordertracking.model.Order;
import com.ordertracking.model.OrderStatus;
import com.ordertracking.util.DBConnection;
import com.ordertracking.util.ValidationUtil;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import org.json.simple.JSONArray;
import org.json.simple.JSONObject;
import java.io.IOException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.List;

@WebServlet("/TrackingServlet")
public class TrackingServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;

    protected void doGet(HttpServletRequest request, HttpServletResponse response) 
            throws ServletException, IOException {
        
        response.setContentType("application/json");
        
        String action = request.getParameter("action");
        
        if ("getOrderStatus".equals(action)) {
            getOrderStatus(request, response);
        } else if ("getOrderHistory".equals(action)) {
            getOrderHistory(request, response);
        } else if ("searchOrders".equals(action)) {
            searchOrders(request, response);
        } else {
            response.getWriter().write("{\"success\": false, \"message\": \"Invalid action\"}");
        }
    }

    private void getOrderStatus(HttpServletRequest request, HttpServletResponse response) 
            throws IOException {
        
        String orderId = request.getParameter("orderId");
        
        if (!ValidationUtil.isValidOrderId(orderId)) {
            response.getWriter().write("{\"success\": false, \"message\": \"Invalid order ID\"}");
            return;
        }

        Connection conn = null;
        PreparedStatement pstmt = null;
        ResultSet rs = null;

        try {
            conn = DBConnection.getConnection();
            
            // Get current order status
            String query = "SELECT os.status_id, os.status, os.location, os.description, os.timestamp, " +
                          "o.order_id, o.order_date, o.estimated_delivery, o.total_amount, o.payment_status " +
                          "FROM order_status os " +
                          "INNER JOIN orders o ON os.order_id = o.order_id " +
                          "WHERE os.order_id = ? AND os.status_id = (" +
                          "SELECT MAX(status_id) FROM order_status WHERE order_id = ?)";
            
            pstmt = conn.prepareStatement(query);
            pstmt.setInt(1, Integer.parseInt(orderId));
            pstmt.setInt(2, Integer.parseInt(orderId));
            rs = pstmt.executeQuery();

            if (rs.next()) {
                JSONObject jsonOrder = new JSONObject();
                jsonOrder.put("orderId", rs.getInt("order_id"));
                jsonOrder.put("status", rs.getString("status"));
                jsonOrder.put("location", rs.getString("location"));
                jsonOrder.put("description", rs.getString("description"));
                jsonOrder.put("timestamp", rs.getTimestamp("timestamp").toString());
                jsonOrder.put("orderDate", rs.getTimestamp("order_date").toString());
                jsonOrder.put("estimatedDelivery", rs.getTimestamp("estimated_delivery").toString());
                jsonOrder.put("totalAmount", rs.getDouble("total_amount"));
                jsonOrder.put("paymentStatus", rs.getString("payment_status"));

                JSONObject result = new JSONObject();
                result.put("success", true);
                result.put("order", jsonOrder);
                response.getWriter().write(result.toString());
            } else {
                response.getWriter().write("{\"success\": false, \"message\": \"Order not found\"}");
            }
        } catch (Exception e) {
            System.err.println("Error fetching order status: " + e.getMessage());
            response.getWriter().write("{\"success\": false, \"message\": \"Error fetching order status\"}");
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

    private void getOrderHistory(HttpServletRequest request, HttpServletResponse response) 
            throws IOException {
        
        String orderId = request.getParameter("orderId");
        
        if (!ValidationUtil.isValidOrderId(orderId)) {
            response.getWriter().write("{\"success\": false, \"message\": \"Invalid order ID\"}");
            return;
        }

        Connection conn = null;
        PreparedStatement pstmt = null;
        ResultSet rs = null;

        try {
            conn = DBConnection.getConnection();
            
            String query = "SELECT status_id, status, location, description, timestamp " +
                          "FROM order_status " +
                          "WHERE order_id = ? " +
                          "ORDER BY timestamp ASC";
            
            pstmt = conn.prepareStatement(query);
            pstmt.setInt(1, Integer.parseInt(orderId));
            rs = pstmt.executeQuery();

            JSONArray statusHistory = new JSONArray();
            while (rs.next()) {
                JSONObject status = new JSONObject();
                status.put("statusId", rs.getInt("status_id"));
                status.put("status", rs.getString("status"));
                status.put("location", rs.getString("location"));
                status.put("description", rs.getString("description"));
                status.put("timestamp", rs.getTimestamp("timestamp").toString());
                statusHistory.add(status);
            }

            JSONObject result = new JSONObject();
            result.put("success", true);
            result.put("history", statusHistory);
            response.getWriter().write(result.toString());
        } catch (Exception e) {
            System.err.println("Error fetching order history: " + e.getMessage());
            response.getWriter().write("{\"success\": false, \"message\": \"Error fetching order history\"}");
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

    private void searchOrders(HttpServletRequest request, HttpServletResponse response) 
            throws IOException {
        
        String customerId = request.getParameter("customerId");
        String status = request.getParameter("status");
        
        if (!ValidationUtil.isValidUserId(customerId)) {
            response.getWriter().write("{\"success\": false, \"message\": \"Invalid customer ID\"}");
            return;
        }

        Connection conn = null;
        PreparedStatement pstmt = null;
        ResultSet rs = null;

        try {
            conn = DBConnection.getConnection();
            
            StringBuilder query = new StringBuilder(
                "SELECT o.order_id, o.order_date, o.estimated_delivery, o.total_amount, " +
                "os.status, os.location " +
                "FROM orders o " +
                "LEFT JOIN order_status os ON o.order_id = os.order_id " +
                "WHERE o.customer_id = ? AND os.status_id = (" +
                "SELECT MAX(status_id) FROM order_status WHERE order_id = o.order_id)"
            );

            if (!ValidationUtil.isEmpty(status)) {
                query.append(" AND os.status = ?");
            }

            query.append(" ORDER BY o.order_date DESC");

            pstmt = conn.prepareStatement(query.toString());
            pstmt.setInt(1, Integer.parseInt(customerId));

            if (!ValidationUtil.isEmpty(status)) {
                pstmt.setString(2, status);
            }

            rs = pstmt.executeQuery();

            JSONArray orders = new JSONArray();
            while (rs.next()) {
                JSONObject order = new JSONObject();
                order.put("orderId", rs.getInt("order_id"));
                order.put("orderDate", rs.getTimestamp("order_date").toString());
                order.put("estimatedDelivery", rs.getTimestamp("estimated_delivery").toString());
                order.put("totalAmount", rs.getDouble("total_amount"));
                order.put("status", rs.getString("status"));
                order.put("location", rs.getString("location"));
                orders.add(order);
            }

            JSONObject result = new JSONObject();
            result.put("success", true);
            result.put("orders", orders);
            response.getWriter().write(result.toString());
        } catch (Exception e) {
            System.err.println("Error searching orders: " + e.getMessage());
            response.getWriter().write("{\"success\": false, \"message\": \"Error searching orders\"}");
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
}