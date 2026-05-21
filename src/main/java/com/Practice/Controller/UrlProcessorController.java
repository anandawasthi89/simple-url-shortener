package com.Practice.Controller;

import com.Practice.Model.*;
import com.Practice.ShortenerService.URLProcessorService;
import org.apache.coyote.BadRequestException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;

@RestController
@RequestMapping("/url")
public class UrlProcessorController {

    @Autowired
    private final URLProcessorService urlProcessor;

    public UrlProcessorController(URLProcessorService urlProcessor) {
        this.urlProcessor = urlProcessor;
    }

    @PostMapping(value = "/shorten")
    public ResponseEntity<UrlMapping> addNewUrl(@RequestBody UrlRequest urlRequest) throws BadRequestException {
        if (urlRequest == null)
            throw new BadRequestException("URL request should not be empty.");
        UrlMapping urlMapping = urlProcessor.processURL(urlRequest.getUrl());
        return ResponseEntity.status(HttpStatus.CREATED).body(urlMapping);
    }

    @GetMapping(value = "/{shortCode}")
    public ResponseEntity<Void> getUrl(@PathVariable String shortCode) throws BadRequestException {
        String retrievedUrl = urlProcessor.retrieveURL(shortCode);
        if (retrievedUrl.isBlank())
            throw new BadRequestException("no URL for this shortcode.");
        return ResponseEntity.status(HttpStatus.FOUND)
                .location(URI.create(retrievedUrl))
                .build();
    }

}
