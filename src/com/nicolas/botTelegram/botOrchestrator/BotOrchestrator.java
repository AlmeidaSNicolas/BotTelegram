package com.nicolas.botTelegram.botOrchestrator;

import com.nicolas.botTelegram.model.Noticia;
import com.nicolas.botTelegram.model.ResultadoCiclo;
import com.nicolas.botTelegram.repository.NoticiaRepository;
import com.nicolas.botTelegram.service.NewsService;
import com.nicolas.botTelegram.service.TelegramService;
import com.nicolas.botTelegram.service.TranslationService;

import java.util.ArrayList;

public class BotOrchestrator {
    private final NewsService newsService;
    private final TelegramService telegramService;
    private final TranslationService translationService;
    private final NoticiaRepository noticiaRepository;

    public BotOrchestrator(NewsService newsService, TelegramService telegramService, TranslationService translationService,  NoticiaRepository noticiaRepository) {
        this.newsService = newsService;
        this.telegramService = telegramService;
        this.translationService = translationService;
        this.noticiaRepository = noticiaRepository;
    }

    public ResultadoCiclo executarCiclo(String query, String categoria){
        int enviadas = 0;
        int jaExistentes = 0;
        int descartadas = 0;
        try {
            ArrayList<Noticia> noticias;
            noticias = newsService.buscarNoticias(query);

            for(Noticia noticia : noticias){
                if(noticiaRepository.jaExiste(noticia.getUrl())){
                    jaExistentes++;
                    System.out.println("Noticias ja existentes no DB");
                    System.out.println(noticia.getTitulo());
                    System.out.println(noticia.getUrl());
                } else if (noticia.getResumo() == null || noticia.getTitulo() == null) {
                    descartadas++;
                    System.out.println("Noticia descartada por campo ausente");
                    System.out.println(noticia.getUrl());
                } else {
                    Noticia noticiaTraduzida = translationService.traduzirNoticia(noticia);
                    telegramService.enviarNoticia(noticiaTraduzida, categoria);
                    noticiaRepository.salvar(noticiaTraduzida);
                    enviadas++;
                }
            }
            return new ResultadoCiclo(categoria, enviadas, jaExistentes, descartadas, true);
        } catch (Exception e) {
            System.out.println("Erro inesperado no ciclo do BOT");
            e.printStackTrace();
            return new ResultadoCiclo(categoria, enviadas, jaExistentes, descartadas, false);
        }
    }
}
