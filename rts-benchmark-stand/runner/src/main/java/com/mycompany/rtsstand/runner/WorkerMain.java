package com.mycompany.rtsstand.runner;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.mycompany.rtsstand.core.MatchResult;
import com.mycompany.rtsstand.core.MatchSpec;
import com.mycompany.rtsstand.engine.BotController;
import com.mycompany.rtsstand.engine.DummyBotController;
import com.mycompany.rtsstand.engine.GameEngine;

import java.io.BufferedReader;
import java.io.InputStreamReader;

/**
 * Worker процесс для выполнения одного матча.
 * 
 * Читает MatchSpec из stdin (JSON), выполняет матч, пишет MatchResult в stdout (JSON).
 * 
 * Использование:
 *   echo '{"matchId":"..."}' | java -cp runner.jar com.mycompany.rtsstand.runner.WorkerMain
 */
public class WorkerMain {
    
    public static void main(String[] args) {
        try {
            ObjectMapper mapper = new ObjectMapper();
            mapper.registerModule(new JavaTimeModule());
            
            // Читаем MatchSpec из stdin
            BufferedReader reader = new BufferedReader(new InputStreamReader(System.in));
            StringBuilder json = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                json.append(line);
            }
            
            MatchSpec matchSpec = mapper.readValue(json.toString(), MatchSpec.class);
            
            // Выполняем матч
            EngineProvider engineProvider = new SimpleEngineProvider();
            GameEngine engine = engineProvider.getEngine("null-engine");
            
            BotController botA = new DummyBotController();
            BotController botB = new DummyBotController();
            
            MatchResult result = engine.runMatch(matchSpec, botA, botB);
            
            // Пишем результат в stdout
            String resultJson = mapper.writeValueAsString(result);
            System.out.println(resultJson);
            
            System.exit(0);
        } catch (Exception e) {
            System.err.println("Worker error: " + e.getMessage());
            e.printStackTrace(System.err);
            System.exit(1);
        }
    }
}

