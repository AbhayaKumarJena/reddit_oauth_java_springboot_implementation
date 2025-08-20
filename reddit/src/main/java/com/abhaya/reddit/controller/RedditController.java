package com.abhaya.reddit.controller;

import com.abhaya.reddit.service.RedditAuthService;
import com.fasterxml.jackson.core.JsonProcessingException;
import org.springframework.web.bind.annotation.*;

@RestController
public class RedditController {
    private final RedditAuthService redditAuthService;

    public RedditController(RedditAuthService redditAuthService) {
        this.redditAuthService = redditAuthService;
    }

    /** Step 1: Login URL */
    @GetMapping("/login")
    public String login() {
        return redditAuthService.getLoginUrl();
    }

    /** Step 2: Callback */
    @GetMapping("/callback")
    public String callback(@RequestParam String code, @RequestParam String state) throws JsonProcessingException {
        return redditAuthService.exchangeCodeForToken(code);
    }

    /** Step 3: Submit Post */
    @PostMapping("/submit")
    public String submitPost(@RequestParam String subreddit,
                             @RequestParam String title,
                             @RequestParam String text) {
        return redditAuthService.submitPost(subreddit, title, text);
    }
}
