package com.nicolas.botTelegram.service;

import com.nicolas.botTelegram.config.AppConfig;
import com.nicolas.botTelegram.model.Noticia;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import okhttp3.ResponseBody;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

public class TelegramService {

    private final OkHttpClient httpClient = new OkHttpClient();

    public void enviarNoticia(Noticia noticia, String categoria) throws IOException {
        String mensagemMontada = montarMensagem(noticia, categoria);
        enviar(mensagemMontada, true, AppConfig.TELEGRAM_CHAT_ID);
    }

    /**
     * Envia texto simples (sem parse_mode) ao chat de avisos (privado, se configurado),
     * para avisos operacionais.
     */
    public void enviarAviso(String texto) throws IOException {
        enviar(texto, false, AppConfig.TELEGRAM_ADMIN_CHAT_ID);
    }

    private void enviar(String texto, boolean html, String chatId) throws IOException {
        StringBuilder url = new StringBuilder("https://api.telegram.org/bot")
                .append(AppConfig.TELEGRAM_BOT_TOKEN)
                .append("/sendMessage?chat_id=").append(chatId)
                .append("&text=").append(URLEncoder.encode(texto, StandardCharsets.UTF_8));
        if (html) {
            url.append("&parse_mode=HTML");
        }
        url.append("&disable_web_page_preview=true");

        Request request = new Request.Builder().url(url.toString()).build();

        // Nunca incluir a URL (contém o token) em mensagens de erro ou logs.
        try (Response response = httpClient.newCall(request).execute()) {
            if (!response.isSuccessful()) {
                ResponseBody body = response.body();
                String corpo = body != null ? body.string() : "";
                throw new IOException("Falha ao enviar mensagem ao Telegram: HTTP "
                        + response.code() + " - " + corpo);
            }
        }
    }

    private String montarMensagem(Noticia noticia, String categoria){
        return "[" + categoria + "]\n\n" +
                "<b>" + noticia.getTitulo() + "</b>\n\n" +
                noticia.getResumo() + "\n\n" +
                "<a href=\"" + noticia.getUrl() + "\">Ler Materia </a>";
    }

}
