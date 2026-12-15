package com.guaria.service;

import java.util.concurrent.TimeUnit;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Tareas que corren solas: cada 10 minutos se cancelan los pedidos con pago
 * SINPE no verificado en 24 horas y sus productos vuelven al inventario
 * (HU-17).
 *
 * @author Emilio José Miranda Elizondo
 */
@Component
public class TareasProgramadas {

    private final PedidoService pedidoService;

    public TareasProgramadas(PedidoService pedidoService) {
        this.pedidoService = pedidoService;
    }

    @Scheduled(fixedDelay = 10, initialDelay = 1, timeUnit = TimeUnit.MINUTES)
    public void cancelarPagosVencidos() {
        pedidoService.cancelarVencidos();
    }
}
