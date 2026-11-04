package com.travelplan.travelservice.events;

import java.util.Arrays;

import org.springframework.data.redis.connection.Message;
import org.springframework.data.redis.connection.MessageListener;
import org.springframework.stereotype.Component;

import lombok.RequiredArgsConstructor;

@Component 
@RequiredArgsConstructor 
public class RedisExpirationListener implements MessageListener {

    // private final TravelClient travelClient;

    @Override
    public void onMessage(Message message, byte[] pattern) {

        System.out.println("-------------------------------------------");
        System.out.println(message);
        System.out.println(Arrays.toString(pattern));
        System.out.println("-------------------------------------------");

        // String expiredKey = new String(
        //     message.getBody(),
        //     StandardCharsets.UTF_8
        // );

        // if (!expiredKey.startsWith("reservation:")) {
        //     return;
        // }

        // String[] parts = expiredKey.split(":");

        // String travelId = parts[1];
        // String bookingId = parts[2];

        // travelClient.releaseSeat(travelId, bookingId);
    }
}