package com.devops.url_shortener.controller;

import com.devops.url_shortener.dto.CreateUrlRequest;
import com.devops.url_shortener.dto.UrlResponse;
import com.devops.url_shortener.entity.Url;
import com.devops.url_shortener.exception.UrlNotFoundException;
import com.devops.url_shortener.service.UrlService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.view.RedirectView;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;

@RestController
public class UrlController {

    private final UrlService service;

    public UrlController(UrlService service) {
        this.service = service;
    }

    @PostMapping("/api/urls")
    public ResponseEntity<UrlResponse> create(@Valid @RequestBody CreateUrlRequest request) {
        Url url = service.createShortUrl(request.originalUrl());
        String shortUrl = buildShortUrl(url.getShortCode());

        UrlResponse response = new UrlResponse(
                url.getOriginalUrl(),
                url.getShortCode(),
                shortUrl
        );

        return ResponseEntity
                .created(URI.create(shortUrl))
                .body(response);
    }

    @GetMapping("/api/urls/{code}")
    public ResponseEntity<UrlResponse> get(@PathVariable String code) {
        return service.findByCode(code)
                .map(url -> ResponseEntity.ok(new UrlResponse(
                        url.getOriginalUrl(),
                        url.getShortCode(),
                        buildShortUrl(url.getShortCode())
                )))
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/{code}")
    public RedirectView redirect(@PathVariable String code) {
        Url url = service.findByCode(code)
                .orElseThrow(() -> new UrlNotFoundException(code));

        return new RedirectView(url.getOriginalUrl());
    }

    @DeleteMapping("/api/urls/{code}")
    public ResponseEntity<Void> delete(@PathVariable String code) {
        return service.deleteByCode(code)
                ? ResponseEntity.noContent().build()
                : ResponseEntity.notFound().build();
    }

    private String buildShortUrl(String code) {
        return ServletUriComponentsBuilder
                .fromCurrentContextPath()
                .path("/{code}")
                .buildAndExpand(code)
                .toUriString();
    }
}