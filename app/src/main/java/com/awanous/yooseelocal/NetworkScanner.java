package com.awanous.yooseelocal;

import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

public class NetworkScanner {

    public interface Callback {
        void onFound(String ip, int port);
        void onDone(List<String> foundIps);
    }

    public static void scanSubnet(String localIp, Callback callback) {
        Executors.newSingleThreadExecutor().execute(() -> {
            List<String> found = Collections.synchronizedList(new ArrayList<>());
            String prefix = extractPrefix(localIp);
            if (prefix == null) {
                if (callback != null) callback.onDone(found);
                return;
            }

            ExecutorService pool = Executors.newFixedThreadPool(24);
            int[] ports = {554, 8554, 80};

            for (int host = 1; host < 255; host++) {
                final String ip = prefix + host;
                pool.execute(() -> {
                    for (int port : ports) {
                        if (isPortOpen(ip, port, 180)) {
                            found.add(ip + ":" + port);
                            if (callback != null) callback.onFound(ip, port);
                            break;
                        }
                    }
                });
            }

            pool.shutdown();
            try {
                pool.awaitTermination(25, TimeUnit.SECONDS);
            } catch (InterruptedException ignored) {}

            if (callback != null) callback.onDone(new ArrayList<>(found));
        });
    }

    private static String extractPrefix(String ip) {
        if (ip == null) return null;
        int lastDot = ip.lastIndexOf('.');
        return (lastDot > 0) ? ip.substring(0, lastDot + 1) : null;
    }

    private static boolean isPortOpen(String ip, int port, int timeoutMs) {
        try (Socket s = new Socket()) {
            s.connect(new InetSocketAddress(ip, port), timeoutMs);
            return true;
        } catch (Exception e) {
            return false;
        }
    }
}
