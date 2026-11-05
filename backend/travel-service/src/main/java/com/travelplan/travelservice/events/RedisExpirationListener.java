package com.travelplan.travelservice.events;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;

import org.springframework.data.redis.connection.Message;
import org.springframework.data.redis.connection.MessageListener;
import org.springframework.stereotype.Component;

import lombok.RequiredArgsConstructor;

@Component 
@RequiredArgsConstructor 
public class RedisExpirationListener implements MessageListener {

    @Override
    public void onMessage(Message message, byte[] pattern) {

        String expiredKey = new String(
            message.getBody(),
            StandardCharsets.UTF_8
        );

        if (!expiredKey.startsWith("seat:")) {
            return;
        }

        String[] parts = expiredKey.split(":");

        String travelId = parts[1];

        System.out.println("--------------------------------------");
        System.out.println(travelId);
    }
}
