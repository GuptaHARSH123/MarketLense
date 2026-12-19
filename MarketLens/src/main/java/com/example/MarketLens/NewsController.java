package com.example.MarketLens;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class NewsController {
    private final NewsService1 newsService1;
    @GetMapping(value = "/api/raw-news", produces = "application/xml")
    public String getRawNews(@RequestParam String query) {
        return newsService1.fetchRawNewsData(query);
    }

    // Paste the fetchRawNewsData function right here...
}
