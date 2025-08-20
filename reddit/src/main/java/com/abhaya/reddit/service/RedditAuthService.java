package com.abhaya.reddit.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;

@Service
public class RedditAuthService {

    private static final Logger log = LoggerFactory.getLogger(RedditAuthService.class);

    @Value("${reddit.client.id}")
    private String clientId;

    @Value("${reddit.client.secret}")
    private String clientSecret;

    @Value("${reddit.redirect.uri}")
    private String redirectUri;

    @Value("${reddit.scope}")
    private String scope;

    @Value("${reddit.username}")
    private String redditUsername;

    @Value("${reddit.app.id}")
    private String appId;

    @Value("${reddit.app.version}")
    private String appVersion;

    private String accessToken;

    private String buildUserAgent() {
        return "springboot:" + appId + ":" + appVersion + " (by /u/" + redditUsername + ")";
    }

    /** Step 1: Generate Reddit Login URL */
    public String getLoginUrl() {
        String url = "https://www.reddit.com/api/v1/authorize?" +
                "client_id=" + clientId +
                "&response_type=code" +
                "&state=random123" +
                "&redirect_uri=" + redirectUri +
                "&duration=temporary" +
                "&scope=" + scope;

        log.info("Generated Reddit login URL: {}", url);
        return url;
    }

    /** Step 2: Exchange Code for Token */
    public String exchangeCodeForToken(String code) throws JsonProcessingException {
        log.info("Exchanging code [{}] for access token...", code);

        WebClient client = WebClient.create();

        String response = client.post()
                .uri("https://www.reddit.com/api/v1/access_token")
                .headers(headers -> {
                    headers.setBasicAuth(clientId, clientSecret);
                    headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);
                    headers.add("User-Agent", buildUserAgent());
                })
                .bodyValue("grant_type=authorization_code&code=" + code + "&redirect_uri=" + redirectUri)
                .retrieve()
                .bodyToMono(String.class)
                .block();

        if (response != null && response.contains("access_token")) {
            // Parse JSON safely
            ObjectMapper mapper = new ObjectMapper();
            JsonNode node = mapper.readTree(response);

            this.accessToken = node.get("access_token").asText();
            log.info("Access Token: {}", this.accessToken);
        } else {
            log.error("Failed to retrieve access token. Response: {}", response);
        }

        return response;
    }

    /** Step 3: Submit a Post */
    public String submitPost(String subreddit, String title, String text) {
        if (accessToken == null) {
            log.warn("Attempt to submit post without access token!");
            return "No access token. Please log in via /login first.";
        }

        log.info("Submitting post to r/{} with title='{}'", subreddit, title);

        String response = WebClient.create()
                .post()
                .uri("https://oauth.reddit.com/api/submit")
                .headers(headers -> {
                    headers.setBearerAuth(accessToken);
                    headers.add("User-Agent", buildUserAgent());
                    headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);
                })
                .bodyValue("sr=" + subreddit + "&title=" + title + "&text=" + text + "&kind=self")
                .retrieve()
                .bodyToMono(String.class)
                .block();

        log.info("Reddit API response: {}", response);
        return response;
    }
}
