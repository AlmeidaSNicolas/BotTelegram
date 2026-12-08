package com.nicolas.botTelegram.repository;

import com.nicolas.botTelegram.model.Noticia;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;


public class NoticiaRepository {
    private Connection connection;

    public NoticiaRepository(Connection connection) {
        this.connection = connection;
    }

    /**
     * Reserva a notícia antes do envio. Devolve false se a URL já existe, o que
     * acontece quando outra query já reservou a mesma matéria.
     * O ON CONFLICT torna a reserva atômica, sem depender do jaExiste().
     */
    public boolean reservar(Noticia noticia) throws Exception{
        String sql = "INSERT INTO noticias_enviadas (titulo, url_original) VALUES (?, ?) ON CONFLICT (url_original) DO NOTHING";
        PreparedStatement stmt = connection.prepareStatement(sql);
        stmt.setString(1, noticia.getTitulo());
        stmt.setString(2, noticia.getUrl());
        return stmt.executeUpdate() == 1;
    }

    /** Desfaz a reserva quando o envio falha, para a notícia ser tentada de novo na próxima execução. */
    public void liberar(String url) throws Exception{
        String sql = "DELETE FROM noticias_enviadas WHERE url_original = ?";
        PreparedStatement stmt = connection.prepareStatement(sql);
        stmt.setString(1, url);
        stmt.executeUpdate();
    }

    public boolean jaExiste(String url) throws Exception{
        String sql = "SELECT COUNT(*) FROM noticias_enviadas WHERE url_original = ?";
        PreparedStatement stmt = connection.prepareStatement(sql);
        stmt.setString(1, url);
        ResultSet rs = stmt.executeQuery();
        rs.next();
        return rs.getInt(1) > 0;
    }
}
