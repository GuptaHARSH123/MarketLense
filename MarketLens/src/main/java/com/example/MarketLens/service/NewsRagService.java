package com.example.MarketLens.service;

import com.example.MarketLens.model.NewsItem;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.ai.vectorstore.filter.FilterExpressionBuilder;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class NewsRagService {

    private final VectorStore vectorStore;

    /** Embed and store news in pgvector. Same article = same id, so it is updated, not duplicated. */
    public void ingest(String symbol, List<NewsItem> items) {
        if (items.isEmpty()) return;

        List<Document> docs = items.stream().map(n -> {
            String key = symbol + "|" + (n.getLink().isBlank() ? n.getTitle() : n.getLink());
            String id = UUID.nameUUIDFromBytes(key.getBytes(StandardCharsets.UTF_8)).toString();

            Map<String, Object> meta = new HashMap<>();
            meta.put("symbol", symbol);
            meta.put("title", Objects.toString(n.getTitle(), ""));
            meta.put("snippet", Objects.toString(n.getSnippet(), ""));
            meta.put("source", Objects.toString(n.getSource(), ""));
            meta.put("date", Objects.toString(n.getDate(), ""));
            meta.put("link", Objects.toString(n.getLink(), ""));

            return new Document(id, n.getTitle() + ". " + n.getSnippet(), meta);
        }).toList();

        vectorStore.add(docs);
        log.info("Stored {} news docs for {}", docs.size(), symbol);
    }

    /** Semantic search: the most relevant news for this stock and question. */
    public List<NewsItem> retrieve(String symbol, String question, int topK) {
        SearchRequest request = SearchRequest.builder()
                .query(question)
                .topK(topK)
                .filterExpression(new FilterExpressionBuilder().eq("symbol", symbol).build())
                .build();

        return vectorStore.similaritySearch(request).stream()
                .map(d -> NewsItem.builder()
                        .title(str(d, "title"))
                        .snippet(str(d, "snippet"))
                        .source(str(d, "source"))
                        .date(str(d, "date"))
                        .link(str(d, "link"))
                        .build())
                .toList();
    }

    private String str(Document d, String key) {
        return Objects.toString(d.getMetadata().get(key), "");
    }
}