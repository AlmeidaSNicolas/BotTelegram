package com.nicolas.botTelegram.model;

public record ResultadoCiclo(String categoria, int enviadas, int jaExistentes, int descartadas, boolean sucesso) {
}
