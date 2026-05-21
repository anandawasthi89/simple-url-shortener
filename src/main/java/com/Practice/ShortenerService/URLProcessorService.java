package com.Practice.ShortenerService;

import com.Practice.Base.Base62;
import com.Practice.Model.UrlMapping;
import com.Practice.Repository.UrlRepo;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigInteger;
import java.net.URI;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Map;
import java.util.Objects;

@Service
public class URLProcessorService {

    @Autowired
    RedisService redisService;

    @Autowired
    private UrlRepo repo;

    public UrlMapping processURL(String url){
        validateUrl(url);

        UrlMapping urlMapping = new UrlMapping(url, Instant.now(),0);
        BigInteger bigInteger = repo.addAndGetShortCodeId(urlMapping);
        String shortCode = Base62.encode(bigInteger);
        urlMapping.setShortCode(shortCode);
        urlMapping.setShortCodeId(bigInteger);
        int updated = repo.updateShortCode(urlMapping);
        if (updated>0)
            return urlMapping;
        else return null;
    }

    public String retrieveURL(String encodedURL) {

        Map<Object,Object> urlMappingMap = redisService.getAndUpdateUrlMapping(encodedURL);
        UrlMapping urlMapping = null;

        if (urlMappingMap.isEmpty()) {
            urlMapping = repo.getUrlMapping(encodedURL);
        }else {
            System.out.println("came from Redis");
            return urlMappingMap.get(redisService.ORIGINAL_URL).toString();
        }

        if (urlMapping!=null) {
            System.out.println("came from DB");
            urlMapping.setExpiresAt(Instant.now().plus(3, ChronoUnit.MINUTES));
            redisService.saveUrlMapping(encodedURL,urlMapping);
            return urlMapping.getOriginalUrl();
        }
        else
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Short URL not found");
    }

    private void validateUrl(String url) {
        if (url == null || url.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "url is required");
        }

        URI uri;
        try {
            uri = URI.create(url);
        } catch (IllegalArgumentException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "url must be a valid absolute URL");
        }

        if (uri.getScheme() == null || uri.getHost() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "url must be a valid absolute URL");
        }
    }
}
