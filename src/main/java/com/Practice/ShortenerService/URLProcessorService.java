package com.Practice.ShortenerService;

import com.Practice.Base.Base62;
import com.Practice.Model.UrlMapping;
import com.Practice.Repository.UrlRepo;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigInteger;
import java.net.URI;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class URLProcessorService {

    private final ConcurrentHashMap<String, UrlMapping> In_Mem_DB;
    private final UrlRepo repo;

    public URLProcessorService(UrlRepo repo) {
        this.repo = repo;
        In_Mem_DB = new ConcurrentHashMap<>();
    }

    public ConcurrentHashMap<String, UrlMapping> getIn_Mem_DB() {
        return In_Mem_DB;
    }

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
        UrlMapping urlMapping = In_Mem_DB.computeIfPresent(encodedURL,(k,v)->{
            if (v.getExpiresAt().isBefore(Instant.now()))
                return null;
            v.setExpiresAt(Instant.now().plus(3, ChronoUnit.MINUTES));
            System.out.println("came from in-mem cache");
            return v;
        });

        if (urlMapping==null) {
            urlMapping = repo.getUrlMapping(encodedURL);
        }else
            return urlMapping.getOriginalUrl();

        if (urlMapping!=null) {
            System.out.println("came from DB");
            urlMapping.setExpiresAt(Instant.now().plus(3, ChronoUnit.MINUTES));
            UrlMapping finalUrlMapping = urlMapping;
            In_Mem_DB.computeIfAbsent(encodedURL, (url) -> finalUrlMapping);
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
