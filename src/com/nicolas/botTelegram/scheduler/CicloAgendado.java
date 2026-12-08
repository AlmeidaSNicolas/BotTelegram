package com.nicolas.botTelegram.scheduler;

import com.nicolas.botTelegram.botOrchestrator.BotOrchestrator;
import com.nicolas.botTelegram.config.AppConfig;
import com.nicolas.botTelegram.model.ResultadoCiclo;

import java.util.List;

public class CicloAgendado {

    // Os dois ciclos rodam sempre: a falha de um não impede o outro.
    public List<ResultadoCiclo> rodarCiclo(BotOrchestrator botOrchestrator) {
        ResultadoCiclo conflito = botOrchestrator.executarCiclo(AppConfig.QUERY_GEOPOLITICA_CONFLITO, "Conflito");
        ResultadoCiclo economia = botOrchestrator.executarCiclo(AppConfig.QUERY_GEOPOLITICA_ECONOMIA, "Economia");
        ResultadoCiclo tech = botOrchestrator.executarCiclo(AppConfig.QUERY_GEOPOLITICA_TECH, "Tech");
        return List.of(conflito, economia, tech);
    }
}
