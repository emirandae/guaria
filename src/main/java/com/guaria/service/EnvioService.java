package com.guaria.service;

import com.guaria.domain.Cantones;
import com.guaria.domain.Pedido;
import com.guaria.dto.CotizacionEnvio;
import java.math.BigDecimal;
import org.springframework.stereotype.Service;

/**
 * Calcula el costo y el tiempo de la entrega (HU-09).
 *
 * @author Emilio José Miranda Elizondo
 */
@Service
public class EnvioService {

    private final ConstanteService constanteService;

    public EnvioService(ConstanteService constanteService) {
        this.constanteService = constanteService;
    }

    /*
     * Retiro en Sarchí: ₡0 y listo en 1 día hábil. Envío por Correos de Costa
     * Rica: ₡2 500 y 2 a 3 días hábiles dentro de la GAM, ₡3 500 y 3 a 5 días
     * fuera de ella; gratis si los productos suman el mínimo para envío gratis.
     */
    public CotizacionEnvio cotizar(Pedido.MetodoEntrega metodo, String provincia, String canton,
            BigDecimal totalProductos) {
        if (metodo == Pedido.MetodoEntrega.RETIRO) {
            return new CotizacionEnvio(BigDecimal.ZERO, true, true, false, 1, 1, true);
        }
        boolean completa = Cantones.existe(provincia, canton);
        boolean enGam = !completa || Cantones.esGam(provincia, canton);
        BigDecimal minimo = constanteService.getDecimal(ConstanteService.ENVIO_GRATIS, new BigDecimal("40000"));
        boolean gratis = totalProductos != null && totalProductos.compareTo(minimo) >= 0;
        BigDecimal costo = enGam
                ? constanteService.getDecimal(ConstanteService.ENVIO_GAM, new BigDecimal("2500"))
                : constanteService.getDecimal(ConstanteService.ENVIO_FUERA, new BigDecimal("3500"));
        return new CotizacionEnvio(gratis ? BigDecimal.ZERO : costo, false, enGam, gratis,
                enGam ? 2 : 3, enGam ? 3 : 5, completa);
    }
}
