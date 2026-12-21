package com.ray.screenlens;

import java.net.UnknownHostException;
import java.util.concurrent.Callable;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

// Android can block DNS for the app while the authorization browser is on top.
final class SignInNetwork {
    private int resumedPages;

    synchronized void resumed() {
        resumedPages++;
        notifyAll();
    }

    synchronized void paused() {
        resumedPages--;
    }

    private synchronized void awaitForeground(Consumer<String> status) throws InterruptedException {
        long end = System.nanoTime() + TimeUnit.SECONDS.toNanos(90);
        while (resumedPages == 0) {
            status.accept("Код получен. Для завершения входа нужно вернуться в Screen Lens.");
            long remaining = end - System.nanoTime();
            if (remaining <= 0) throw new IllegalStateException("Время возврата истекло. Требуется повторный вход.");
            TimeUnit.NANOSECONDS.timedWait(this, remaining);
        }
    }

    <T> T run(String phase, Callable<T> operation, Consumer<String> status) throws Exception {
        for (int attempt = 0; ; attempt++) {
            awaitForeground(status);
            status.accept(phase + "…");
            try {
                return operation.call();
            } catch (UnknownHostException e) {
                // A failed name lookup precedes sending the request. Never retry a
                // timeout or HTTP error, since the code may already have been used.
                if (attempt == 3) throw new IllegalStateException(phase +
                    ". Не удалось определить адрес auth.openai.com. Проверьте сеть, DNS и доступ Screen Lens к интернету.", e);
                status.accept("Ожидание сети. Повтор подключения к OpenAI…");
                Thread.sleep(1000L << attempt);
            }
        }
    }
}
