package com.example.studyspring.mq;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * 一个极简的内存消息队列模拟器，仅用于本地测试：
 * - Producer 将消息 push 到 broker
 * - Consumer 从 broker poll 消息并调用处理器
 * - 支持模拟 duplicate（重复投递）和 message loss（消息丢失）
 */
public class InMemoryBroker {
    public static class Message {
        public final String id;
        public final String body;

        public Message(String id, String body) {
            this.id = id;
            this.body = body;
        }
    }

    private final List<Message> queue = new CopyOnWriteArrayList<>();

    public void publish(Message msg) {
        queue.add(msg);
    }

    public List<Message> pollAll() {
        List<Message> copy = new ArrayList<>(queue);
        queue.clear();
        return copy;
    }

    public void clear() {
        queue.clear();
    }
}

