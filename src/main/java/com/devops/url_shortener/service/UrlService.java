
package com.devops.url_shortener.service;

import com.devops.url_shortener.entity.Url;
import com.devops.url_shortener.repository.UrlRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.net.URI;
import java.security.SecureRandom;
import java.util.Optional;

@Service
public class UrlService {

    private static final Logger LOGGER = LoggerFactory.getLogger(UrlService.class);
    private final UrlRepository repository;
    private final SecureRandom random = new SecureRandom();
    private static final int MAX_CODE_ATTEMPTS = 10;
    private static final String CHARACTERS =
            "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789";

    public UrlService(UrlRepository repository) {
        this.repository = repository;
    }

    public Url createShortUrl(String originalUrl) {
        URI uri;
        try {
            uri = URI.create(originalUrl);
        } catch (IllegalArgumentException e) {
            LOGGER.warn("Rejected invalid URL");
            throw new IllegalArgumentException("Invalid URL");
        }

        String scheme = uri.getScheme();
        if (uri.getHost() == null ||
                !("http".equalsIgnoreCase(scheme) ||
                  "https".equalsIgnoreCase(scheme))) {
            LOGGER.warn("Rejected non-HTTP URL");
            throw new IllegalArgumentException("Only valid HTTP/HTTPS URLs are allowed");
        }

        for (int attempt = 0; attempt < MAX_CODE_ATTEMPTS; attempt++) {
            String code = generateCode();
            if (repository.existsByShortCode(code)) {
                continue;
            }

            try {
                Url savedUrl = repository.saveAndFlush(new Url(originalUrl, code));
                LOGGER.info("Created short URL with code {}", code);
                return savedUrl;
            } catch (DataIntegrityViolationException ignored) {
                LOGGER.warn("Generated short code collided: {}", code);
                // A concurrent request may have claimed the generated code.
            }
        }

        LOGGER.error("Unable to generate a unique short code");
        throw new IllegalStateException("Unable to generate a unique short code");
    }

    public Optional<Url> findByCode(String code) {
        Optional<Url> url = repository.findByShortCode(code);
        if (url.isPresent()) {
            LOGGER.info("Resolved short URL code {}", code);
        } else {
            LOGGER.info("Short URL code not found: {}", code);
        }
        return url;
    }

    @Transactional
    public boolean deleteByCode(String code) {
        Optional<Url> url = repository.findByShortCode(code);
        if (url.isEmpty()) {
            LOGGER.info("Delete requested for unknown short URL code {}", code);
            return false;
        }

        repository.delete(url.get());
        LOGGER.info("Deleted short URL code {}", code);
        return true;
    }

    private String generateCode() {
        StringBuilder code = new StringBuilder(6);
        for (int i = 0; i < 6; i++) {
            code.append(CHARACTERS.charAt(random.nextInt(CHARACTERS.length())));
        }
        return code.toString();
    }
}
