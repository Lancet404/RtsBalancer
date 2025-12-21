package com.mycompany.rtsstand.core.util;

import java.nio.ByteBuffer;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

/**
 * Генератор детерминированных seed'ов.
 * 
 * Генерирует воспроизводимую последовательность seed'ов из базового seed и индекса.
 */
public class DeterministicSeedGenerator {
    private final long baseSeed;

    /**
     * Создает генератор с базовым seed.
     * 
     * @param baseSeed базовый seed
     */
    public DeterministicSeedGenerator(long baseSeed) {
        this.baseSeed = baseSeed;
    }

    /**
     * Генерирует seed для заданного индекса.
     * 
     * Использует SHA-256 хеш от комбинации baseSeed и index для обеспечения
     * хорошего распределения и отсутствия корреляции между соседними seed'ами.
     * 
     * @param index индекс seed'а (начиная с 0)
     * @return детерминированный seed
     */
    public long generate(int index) {
        if (index < 0) {
            throw new IllegalArgumentException("index не может быть отрицательным");
        }

        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            
            // Комбинируем baseSeed и index
            ByteBuffer buffer = ByteBuffer.allocate(Long.BYTES + Integer.BYTES);
            buffer.putLong(baseSeed);
            buffer.putInt(index);
            
            byte[] hash = digest.digest(buffer.array());
            
            // Берем первые 8 байт хеша как long
            return ByteBuffer.wrap(hash).getLong();
        } catch (NoSuchAlgorithmException e) {
            // SHA-256 должен быть доступен во всех JVM
            throw new RuntimeException("SHA-256 не доступен", e);
        }
    }

    /**
     * Генерирует массив seed'ов.
     * 
     * @param count количество seed'ов
     * @return массив детерминированных seed'ов
     */
    public long[] generateArray(int count) {
        if (count < 0) {
            throw new IllegalArgumentException("count не может быть отрицательным");
        }
        
        long[] seeds = new long[count];
        for (int i = 0; i < count; i++) {
            seeds[i] = generate(i);
        }
        return seeds;
    }

    public long getBaseSeed() {
        return baseSeed;
    }
}

