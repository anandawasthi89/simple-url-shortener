package com.Practice.Repository;

import com.Practice.Model.UrlMapping;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.math.BigInteger;

@Repository
public class UrlRepo {

    @Autowired
    JdbcTemplate jdbcTemplate;

    public BigInteger addAndGetShortCodeId(UrlMapping urlMapping){
        String newUrlSql = "INSERT INTO url_mappings (original_url, short_code) " +
                "VALUES (?, ?) RETURNING short_code_id";
        return jdbcTemplate.queryForObject(newUrlSql,
                BigInteger.class,
                urlMapping.getOriginalUrl(),
                urlMapping.getShortCode());
    }

    public int updateShortCode(UrlMapping urlMapping){
        String getUrlSql = "update url_mappings set short_code = ? where short_code_id = ?";
        return jdbcTemplate.update(getUrlSql,urlMapping.getShortCode(),urlMapping.getShortCodeId().longValue());
    }

    public UrlMapping getUrlMapping(String shortCode){
        String getUrlSql = "select * from url_mappings where short_code = ?";
        return queryForUrlMapping(getUrlSql, shortCode);
    }

    private UrlMapping queryForUrlMapping(String sql, String value) {
        try {
            return jdbcTemplate.queryForObject(sql, (rs, rowNum) -> {
                UrlMapping urlMapping = new UrlMapping(
                        BigInteger.valueOf(rs.getLong("short_code_id")),
                        rs.getString("short_code"),
                        rs.getString("original_url"),
                        rs.getTimestamp("created_at").toInstant(),
                        rs.getLong("click_count")
                );
                return urlMapping;
            }, value);
        } catch (EmptyResultDataAccessException e) {
            return null;
        }
    }

}
