package com.nicolas.botTelegram;

import com.nicolas.botTelegram.botOrchestrator.BotOrchestrator;
import com.nicolas.botTelegram.config.DataBaseConfig;
import com.nicolas.botTelegram.model.ResultadoCiclo;
import com.nicolas.botTelegram.repository.NoticiaRepository;
import com.nicolas.botTelegram.scheduler.CicloAgendado;
import com.nicolas.botTelegram.service.NewsService;
import com.nicolas.botTelegram.service.TelegramService;
import com.nicolas.botTelegram.service.TranslationService;

import java.sql.Connection;
import java.util.List;
import java.util.stream.Collectors;

public class Main {
    public static void main(String[] args) {
        // Execução única: o GitHub Actions agenda, o processo roda um ciclo e termina.
        TelegramService telegramService = new TelegramService();
        List<ResultadoCiclo> resultados = List.of();
        String falha = null;

        try (Connection connection = DataBaseConfig.obterConexao()) {
            NewsService newsService = new NewsService();
            TranslationService translationService = new TranslationService();
            NoticiaRepository noticiaRepository = new NoticiaRepository(connection);

            BotOrchestrator botOrchestrator = new BotOrchestrator(newsService, telegramService, translationService, noticiaRepository);
            CicloAgendado cicloAgendado = new CicloAgendado();

            resultados = cicloAgendado.rodarCiclo(botOrchestrator);
        } catch (Exception e) {
            // Só o tipo da exceção: a mensagem pode conter host/porta do banco ou a URL com o token.
            falha = e.getClass().getSimpleName();
            System.out.println("Falha ao executar o ciclo do bot (" + falha + ")");
        }

        boolean cicloOk = falha == null && resultados.stream().allMatch(ResultadoCiclo::sucesso);

        // Falha ao enviar o resumo não altera o resultado do ciclo, mas derruba o exit code.
        boolean resumoEnviado;
        try {
            telegramService.enviarAviso(montarResumo(resultados, falha, cicloOk));
            resumoEnviado = true;
        } catch (Exception e) {
            // Só o tipo da exceção: a mensagem pode conter a URL da API com o token do bot.
            System.out.println("Falha ao enviar o resumo ao Telegram (" + e.getClass().getSimpleName() + ")");
            resumoEnviado = false;
        }

        // Código de saída diferente de zero faz o GitHub Actions marcar o job como falho.
        System.exit(cicloOk && resumoEnviado ? 0 : 1);
    }

    private static String montarResumo(List<ResultadoCiclo> resultados, String falha, boolean cicloOk) {
        StringBuilder sb = new StringBuilder("Bot rodou");
        if (!resultados.isEmpty()) {
            sb.append(": ").append(resultados.stream()
                    .map(r -> r.categoria() + ": " + r.enviadas() + " enviadas, "
                            + r.jaExistentes() + " já existentes, "
                            + r.descartadas() + " descartadas"
                            + (r.sucesso() ? "" : " (falhou)"))
                    .collect(Collectors.joining(" | ")));
        }
        if (cicloOk) {
            sb.append(" | status OK");
        } else if (falha != null) {
            sb.append(" | status FALHA: ").append(falha);
        } else {
            sb.append(" | status FALHA");
        }
        return sb.toString();
    }
}
