
package com.devops.url_shortener.service;

import com.devops.url_shortener.entity.Url;
import com.devops.url_shortener.repository.UrlRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.net.URI;
import java.security.SecureRandom;
import java.util.Optional;

@Service
public class UrlService {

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
            throw new IllegalArgumentException("Invalid URL");
        }

        String scheme = uri.getScheme();
        if (uri.getHost() == null ||
                !("http".equalsIgnoreCase(scheme) ||
                  "https".equalsIgnoreCase(scheme))) {
            throw new IllegalArgumentException("Only valid HTTP/HTTPS URLs are allowed");
        }

        for (int attempt = 0; attempt < MAX_CODE_ATTEMPTS; attempt++) {
            String code = generateCode();
            if (repository.existsByShortCode(code)) {
                continue;
            }

            try {
                return repository.saveAndFlush(new Url(originalUrl, code));
            } catch (DataIntegrityViolationException ignored) {
                // A concurrent request may have claimed the generated code.
            }
        }

        throw new IllegalStateException("Unable to generate a unique short code");
    }

    public Optional<Url> findByCode(String code) {
        return repository.findByShortCode(code);
    }

    @Transactional
    public boolean deleteByCode(String code) {
        Optional<Url> url = repository.findByShortCode(code);
        if (url.isEmpty()) return false;

        repository.delete(url.get());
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
