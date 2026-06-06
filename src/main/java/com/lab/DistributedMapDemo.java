package com.lab;

import com.hazelcast.client.HazelcastClient;
import com.hazelcast.client.config.ClientConfig;
import com.hazelcast.core.HazelcastInstance;
import com.hazelcast.map.IMap;

public class DistributedMapDemo {
    public static void main(String[] args) throws Exception {
        ClientConfig config = new ClientConfig();
        config.setClusterName("dev");
        config.getNetworkConfig().addAddress(
            "localhost:5701", "localhost:5702", "localhost:5703"
        );

        HazelcastInstance client = HazelcastClient.newHazelcastClient(config);
        IMap<Integer, String> map = client.getMap("demo-map");

        System.out.println("Записуємо 10,000 значень...");
        for (int i = 0; i < 10000; i++) {
            map.put(i, "value-" + i);
        }

        System.out.println("Записано: " + map.size() + " елементів");
        System.out.println("map.get(0)    = " + map.get(0));
        System.out.println("map.get(500)  = " + map.get(500));
        System.out.println("map.get(9999) = " + map.get(9999));

        client.shutdown();
        System.out.println("Готово!");
    }
}
