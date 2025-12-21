package com.mycompany.rtsstand.runner;

import com.mycompany.rtsstand.core.EndReason;
import com.mycompany.rtsstand.core.MatchResult;
import com.mycompany.rtsstand.core.Winner;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Асинхронный потокобезопасный приёмник результатов.
 * 
 * Использует внутреннюю очередь и отдельный поток-писатель для минимизации
 * синхронизации и блокировок в worker-потоках.
 */
public class AsyncResultSink implements ResultSink {
    private static final Logger log = LoggerFactory.getLogger(AsyncResultSink.class);
    private static final MatchResult POISON_PILL = new MatchResult(
            "__POISON__", 
            Winner.DRAW, 
            0, 
            EndReason.ERROR, 
            new MatchResult.MatchStats(0, 0, 0, 0, 0, 0, 0, 0), 
            List.of()
    );
    
    private final BlockingQueue<MatchResult> queue;
    private final List<MatchResult> results;
    private final Thread writerThread;
    private final AtomicBoolean closed = new AtomicBoolean(false);
    
    /**
     * Создает AsyncResultSink с заданной емкостью очереди.
     * 
     * @param queueCapacity емкость очереди (0 = неограниченная)
     */
    public AsyncResultSink(int queueCapacity) {
        this.queue = queueCapacity > 0 
                ? new LinkedBlockingQueue<>(queueCapacity)
                : new LinkedBlockingQueue<>();
        this.results = Collections.synchronizedList(new ArrayList<>());
        this.writerThread = new Thread(this::writerLoop, "ResultSink-Writer");
        this.writerThread.start();
    }
    
    /**
     * Создает AsyncResultSink с неограниченной очередью.
     */
    public AsyncResultSink() {
        this(0);
    }
    
    @Override
    public void onMatchResult(MatchResult result) {
        if (closed.get()) {
            throw new IllegalStateException("ResultSink уже закрыт");
        }
        
        try {
            queue.put(result);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            log.error("Прерывание при добавлении результата в очередь", e);
        }
    }
    
    @Override
    public void close() {
        if (closed.compareAndSet(false, true)) {
            try {
                // Отправляем poison pill для завершения писателя
                queue.put(POISON_PILL);
                
                // Ждем завершения писателя
                writerThread.join(5000);
                
                if (writerThread.isAlive()) {
                    log.warn("Writer thread не завершился за 5 секунд");
                    writerThread.interrupt();
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                log.error("Прерывание при закрытии ResultSink", e);
            }
        }
    }
    
    /**
     * Возвращает все собранные результаты.
     * 
     * Должно вызываться только после close().
     * 
     * @return список результатов матчей
     */
    public List<MatchResult> getResults() {
        if (!closed.get()) {
            log.warn("getResults() вызван до close()");
        }
        return new ArrayList<>(results);
    }
    
    /**
     * Основной цикл писателя.
     * 
     * Работает в отдельном потоке, извлекает результаты из очереди
     * и добавляет их в список.
     */
    private void writerLoop() {
        try {
            while (true) {
                MatchResult result = queue.poll(100, TimeUnit.MILLISECONDS);
                
                if (result == null) {
                    continue;
                }
                
                if (result == POISON_PILL) {
                    // Завершаем работу
                    break;
                }
                
                results.add(result);
            }
            
            log.debug("Writer thread завершен, обработано {} результатов", results.size());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            log.error("Writer thread прерван", e);
        }
    }
    
    /**
     * Возвращает текущее количество результатов в очереди.
     */
    public int getQueueSize() {
        return queue.size();
    }
    
    /**
     * Возвращает текущее количество обработанных результатов.
     */
    public int getResultCount() {
        return results.size();
    }
}

