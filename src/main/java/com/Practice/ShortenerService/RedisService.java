package com.Practice.ShortenerService;

import com.Practice.Model.UrlMapping;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.PathResource;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.scripting.support.ResourceScriptSource;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

@Service
public class RedisService {

    @Autowired
    RedisTemplate<String, Object> redisTemplate;

    @Autowired
    StringRedisTemplate stringRedisTemplate;

    ObjectMapper objectMapper = new ObjectMapper();

    public final String ORIGINAL_URL = "Original_Url";
    private final String SHORT_CODE = "Short_Code";
    private final String SHORT_CODE_ID = "Short_Code_Id";
    private final String CREATED_AT = "Created_At";
    private final String EXPIRES_AT = "Expires_At";
    private final String CLICK_COUNT = "Click_Count";

    public void saveUrlMapping(String redisKey, UrlMapping urlMapping) {

        Map<String,Object> urlMappingToMap = new HashMap<>();

        urlMappingToMap.put(ORIGINAL_URL,urlMapping.getOriginalUrl());
        urlMappingToMap.put(SHORT_CODE,urlMapping.getShortCode());
        urlMappingToMap.put(SHORT_CODE_ID,urlMapping.getShortCodeId().toString());
        urlMappingToMap.put(CREATED_AT,urlMapping.getCreatedAt().toString());
        urlMappingToMap.put(CLICK_COUNT,String.valueOf(urlMapping.getClickCount()));

        stringRedisTemplate.opsForHash().putAll(redisKey, urlMappingToMap);
        stringRedisTemplate.expire(redisKey, 3, TimeUnit.MINUTES);
    }

    public Map<Object, Object> getAndUpdateUrlMapping(String redisKey) {
        DefaultRedisScript<List> readAndResetTtlScript = new DefaultRedisScript<>();
        readAndResetTtlScript.setLocation(new ClassPathResource("LUA_Scripts/setAndRetrieveUrl.lua"));
        readAndResetTtlScript.setResultType(List.class);

        List<Object> rawResult = stringRedisTemplate.execute(readAndResetTtlScript,
                Collections.singletonList(redisKey),
                String.valueOf(180));

        if (rawResult == null || rawResult.isEmpty()) {
            return Collections.emptyMap();
        }

        // Reconstruct the flat array [key1, value1, key2, value2...] back to a Java Map
        Map<Object, Object> resultMap = new HashMap<>();
        for (int i = 0; i < rawResult.size(); i += 2) {
            resultMap.put(rawResult.get(i), rawResult.get(i + 1));
        }

        return resultMap;

    }

}
