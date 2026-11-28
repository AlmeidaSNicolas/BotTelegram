package com.nicolas.botTelegram;

import com.nicolas.botTelegram.botOrchestrator.BotOrchestrator;
import com.nicolas.botTelegram.config.DataBaseConfig;
import com.nicolas.botTelegram.repository.NoticiaRepository;
import com.nicolas.botTelegram.scheduler.CicloAgendado;
import com.nicolas.botTelegram.service.NewsService;
import com.nicolas.botTelegram.service.TelegramService;
import com.nicolas.botTelegram.service.TranslationService;

import java.sql.Connection;

public class Main {
    public static void main(String[] args) {
        // Execução única: o GitHub Actions agenda, o processo roda um ciclo e termina.
        boolean sucesso;
        try (Connection connection = DataBaseConfig.obterConexao()) {
            NewsService newsService = new NewsService();
            TelegramService telegramService = new TelegramService();
            TranslationService translationService = new TranslationService();
            NoticiaRepository noticiaRepository = new NoticiaRepository(connection);

            BotOrchestrator botOrchestrator = new BotOrchestrator(newsService, telegramService, translationService, noticiaRepository);
            CicloAgendado cicloAgendado = new CicloAgendado();

            sucesso = cicloAgendado.rodarCiclo(botOrchestrator);
        } catch (Exception e) {
            System.out.println("Falha ao executar o ciclo do bot: " + e.getMessage());
            sucesso = false;
        }

        // Código de saída diferente de zero faz o GitHub Actions marcar o job como falho.
        System.exit(sucesso ? 0 : 1);
    }
}
