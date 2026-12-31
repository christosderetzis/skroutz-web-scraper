package org.skroutz.scraper.skroutzwebscraper.scraping.infrastructure.dto.api;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;

import java.sql.Timestamp;

@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class FlareSolverrResponseDto {

    private String status;
    private String message;
    private String session;
    private Timestamp startTimestamp;
    private Timestamp endTimestamp;
    private Solution solution;

    @Data
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class Solution {
        private Integer status;
        private String response;
    }
}
