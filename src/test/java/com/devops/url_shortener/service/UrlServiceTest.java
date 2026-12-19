package com.devops.url_shortener.service;

import com.devops.url_shortener.entity.Url;
import com.devops.url_shortener.repository.UrlRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UrlServiceTest {

    @Mock
    private UrlRepository repository;

    @InjectMocks
    private UrlService service;

    @Test
    void createsUrlWithSixCharacterCode() {
        when(repository.existsByShortCode(any())).thenReturn(false);
        when(repository.saveAndFlush(any(Url.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Url result = service.createShortUrl("https://example.com/path");

        assertEquals("https://example.com/path", result.getOriginalUrl());
        assertEquals(6, result.getShortCode().length());
        verify(repository).saveAndFlush(any(Url.class));
    }

    @Test
    void retriesWhenGeneratedCodeCollides() {
        when(repository.existsByShortCode(any())).thenReturn(false);
        when(repository.saveAndFlush(any(Url.class)))
                .thenThrow(new DataIntegrityViolationException("collision"))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Url result = service.createShortUrl("https://example.com");

        assertEquals("https://example.com", result.getOriginalUrl());
        verify(repository, times(2)).saveAndFlush(any(Url.class));
    }

    @Test
    void rejectsInvalidOriginalUrl() {
        assertThrows(IllegalArgumentException.class,
                () -> service.createShortUrl("ftp://example.com"));
    }

    @Test
    void deletesExistingUrl() {
        Url url = new Url("https://example.com", "AbCd12");
        when(repository.findByShortCode("AbCd12")).thenReturn(Optional.of(url));

        assertTrue(service.deleteByCode("AbCd12"));
        verify(repository).delete(url);
    }

    @Test
    void returnsFalseForUnknownCode() {
        when(repository.findByShortCode("missing")).thenReturn(Optional.empty());

        assertFalse(service.deleteByCode("missing"));
    }
}
