package com.example.MarketLens.service;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.net.InetAddress;
import java.net.URI;

@Service
public class WebPageExtractorService {

    public String extractContent(String url)
            throws IOException {

        validateUrl(url);

        // Connect to website and get HTML
        Document document = Jsoup.connect(url)

                .userAgent("Mozilla/5.0")

                .timeout(10000)

                .maxBodySize(2 * 1024 * 1024)

                .followRedirects(false)

                .get();

        // Remove unwanted HTML elements
        document.select(
                "script, style, nav, header, footer, " +
                        "iframe, noscript, form, aside"
        ).remove();

        // Extract readable text
        String content = document.body().text();

        // Limit text size
        if (content.length() > 30000) {

            content = content.substring(0, 30000);

        }

        return content;
    }

    private void validateUrl(String url) throws IOException {

        URI uri;

        try {
            uri = URI.create(url);
        } catch (IllegalArgumentException ex) {
            throw new IOException("Invalid URL");
        }

        String scheme = uri.getScheme();

        if (scheme == null ||
                !(scheme.equalsIgnoreCase("http")
                        || scheme.equalsIgnoreCase("https"))) {

            throw new IOException("Only HTTP/HTTPS URLs allowed");
        }

        String host = uri.getHost();

        if (host == null || uri.getUserInfo() != null) {
            throw new IOException("Invalid URL host");
        }

        int port = uri.getPort();

        if (port != -1 && port != 80 && port != 443) {
            throw new IOException("Unsupported port");
        }

        InetAddress[] addresses =
                InetAddress.getAllByName(host);

        for (InetAddress address : addresses) {

            if (address.isAnyLocalAddress()
                    || address.isLoopbackAddress()
                    || address.isLinkLocalAddress()
                    || address.isSiteLocalAddress()
                    || address.isMulticastAddress()) {

                throw new IOException(
                        "Private IP addresses are not allowed"
                );
            }
        }
    }
}