package com.sahaayak.backend.repository;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class UserRepository {
    private final JdbcTemplate jdbc;
    public UserRepository(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    public void createIfMissing(String phone) {
        jdbc.update("""
            INSERT INTO sahaayak_users (phone)
            VALUES (?)
            ON CONFLICT (phone) DO NOTHING
            """, phone);
    }
}
