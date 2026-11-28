package com.nicolas.botTelegram.scheduler;

import com.nicolas.botTelegram.botOrchestrator.BotOrchestrator;
import com.nicolas.botTelegram.config.AppConfig;

public class CicloAgendado {

    // Os dois ciclos rodam sempre: a falha de um não impede o outro.
    public boolean rodarCiclo(BotOrchestrator botOrchestrator) {
        boolean conflito = botOrchestrator.executarCiclo(AppConfig.QUERY_GEOPOLITICA_CONFLITO, "Conflito");
        boolean economia = botOrchestrator.executarCiclo(AppConfig.QUERY_GEOPOLITICA_ECONOMIA, "Economia");
        return conflito && economia;
    }
}
