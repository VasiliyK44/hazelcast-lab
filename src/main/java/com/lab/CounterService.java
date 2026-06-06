package com.lab;

import com.hazelcast.client.HazelcastClient;
import com.hazelcast.client.config.ClientConfig;
import com.hazelcast.core.HazelcastInstance;
import com.hazelcast.cp.IAtomicLong;
import com.hazelcast.cp.lock.FencedLock;
import com.hazelcast.map.IMap;

public class CounterService {
    private static final int TARGET = 100_000;

    public static void main(String[] args) throws Exception {
        String serviceId = args.length > 0 ? args[0] : "service-1";
        System.out.println("[" + serviceId + "] Запускається...");

        ClientConfig config = new ClientConfig();
        config.setClusterName("dev");
        config.getNetworkConfig().addAddress(
            "localhost:5701", "localhost:5702", "localhost:5703"
        );

        HazelcastInstance client = HazelcastClient.newHazelcastClient(config);

        FencedLock lock = client.getCPSubsystem().getLock("counter-lock");
        IAtomicLong iteration = client.getCPSubsystem().getAtomicLong("iteration");
        IMap<String, Long> counterMap = client.getMap("counter-map");

        counterMap.putIfAbsent("value", 0L);

        while (true) {
            long current = iteration.get();
            if (current >= TARGET) {
                System.out.println("[" + serviceId + "] Ліічильник вже досяг " + TARGET + ". Завершую.");
                break;
            }

            System.out.println("[" + serviceId + "] Чекаю на lock...");
            lock.lock();
            try {
                current = iteration.get();
                if (current >= TARGET) {
                    System.out.println("[" + serviceId + "] Ліічильник вже досяг " + TARGET + ". Завершую.");
                    break;
                }

                System.out.println("[" + serviceId + "] Lock захоплено! Починаю з ітерації: " + current);

                for (long i = current; i < TARGET; i++) {
                    counterMap.put("value", i + 1);
                    iteration.set(i + 1);

                    if ((i + 1) % 10_000 == 0) {
                        System.out.println("[" + serviceId + "] Прогрес: " + (i + 1) + "/" + TARGET);
                    }

                    // sleep щоб встигнути вбити сервіс під час тесту
                    if ((i + 1) % 1000 == 0) {
                        Thread.sleep(100);
                    }
                }

                System.out.println("[" + serviceId + "] Готово! Фінальне значення: " + counterMap.get("value"));
                break;

            } finally {
                lock.unlock();
                System.out.println("[" + serviceId + "] Lock відпущено.");
            }
        }

        client.shutdown();
    }
}
