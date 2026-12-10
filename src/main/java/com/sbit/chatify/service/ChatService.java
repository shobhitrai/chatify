package com.sbit.chatify.service;

import com.sbit.chatify.model.ChatDto;
import com.sbit.chatify.model.ContactDto;

public interface ChatService {
    void seenLastMsg(String userId, ContactDto chatDto);

    void getChat(String userId, ContactDto contactDto);

    void sendTextMessage(String userId, ChatDto chatDto);

    void clearChat(String userId, ContactDto contactDto);

    void blockContact(String userId, ContactDto contactDto);
}
