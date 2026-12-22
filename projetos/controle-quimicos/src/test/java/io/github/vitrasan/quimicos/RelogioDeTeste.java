package io.github.vitrasan.quimicos;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;

/** Relógio parado, que só anda quando o teste manda. */
public final class RelogioDeTeste extends Clock {

    private static final Instant INICIO = Instant.parse("2026-03-10T08:00:00Z");

    private volatile Instant agora = INICIO;

    public void reiniciar() {
        agora = INICIO;
    }

    public void avancarMinutos(int minutos) {
        agora = agora.plus(Duration.ofMinutes(minutos));
    }

    @Override
    public Instant instant() {
        return agora;
    }

    @Override
    public ZoneId getZone() {
        return ZoneId.of("America/Sao_Paulo");
    }

    @Override
    public Clock withZone(ZoneId zone) {
        throw new UnsupportedOperationException();
    }
}
