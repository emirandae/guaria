package com.guaria.service;

import com.guaria.domain.Constante;
import com.guaria.repository.ConstanteRepository;
import java.math.BigDecimal;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Lee los valores configurables de la tabla "constante". Si un valor no existe
 * o no es válido se usa el valor por defecto que indica quien lo pide.
 *
 * @author Emilio José Miranda Elizondo
 */
@Service
public class ConstanteService {

    public static final String IVA = "iva.porcentaje";
    public static final String ENVIO_GRATIS = "envio.gratis.minimo";
    public static final String POR_PAGINA = "catalogo.por.pagina";
    public static final String INTENTOS = "login.intentos.maximo";
    public static final String MINUTOS_BLOQUEO = "login.bloqueo.minutos";
    public static final String HORAS_ACTIVACION = "token.activacion.horas";
    public static final String MINUTOS_RECUPERACION = "token.recuperacion.minutos";
    public static final String FOTOS_MAXIMO = "producto.fotos.maximo";
    public static final String ENVIO_GAM = "envio.costo.gam";
    public static final String ENVIO_FUERA = "envio.costo.fuera";
    public static final String REGALO_COSTO = "regalo.costo";
    public static final String REGALO_MAXIMO = "regalo.mensaje.maximo";
    public static final String SINPE_NUMERO = "sinpe.numero";
    public static final String SINPE_HORAS = "sinpe.horas.verificacion";
    public static final String RESENA_MAXIMO = "resena.comentario.maximo";
    public static final String EMISOR_CEDULA = "emisor.cedula";

    private final ConstanteRepository constanteRepository;

    public ConstanteService(ConstanteRepository constanteRepository) {
        this.constanteRepository = constanteRepository;
    }

    @Transactional(readOnly = true)
    public List<Constante> getConstantes() {
        return constanteRepository.findAll();
    }

    @Transactional(readOnly = true)
    public String getValor(String atributo, String porDefecto) {
        return constanteRepository.findByAtributo(atributo)
                .map(Constante::getValor)
                .orElse(porDefecto);
    }

    @Transactional(readOnly = true)
    public int getEntero(String atributo, int porDefecto) {
        try {
            return Integer.parseInt(getValor(atributo, String.valueOf(porDefecto)).trim());
        } catch (NumberFormatException e) {
            return porDefecto;
        }
    }

    @Transactional(readOnly = true)
    public BigDecimal getDecimal(String atributo, BigDecimal porDefecto) {
        try {
            return new BigDecimal(getValor(atributo, porDefecto.toPlainString()).trim());
        } catch (NumberFormatException e) {
            return porDefecto;
        }
    }
}
