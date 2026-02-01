package ru.sergey310872.test_spring_boot.repository;

import org.springframework.stereotype.Repository;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Map;

@Repository
public class ShopRepository {
    private final DataSource dataSource;

    public ShopRepository(DataSource dataSource) {
        this.dataSource = dataSource;
    }
    
    public String updateQuery(String query) {
        try (Connection connection = dataSource.getConnection();
             Statement statement = connection.createStatement()) {
            statement.executeUpdate(query);
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
        return query;
    }
}
