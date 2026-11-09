package com.guaria.controller;

import com.guaria.domain.Artesano;
import com.guaria.domain.Provincias;
import com.guaria.dto.ArtesanoForm;
import com.guaria.service.ArtesanoService;
import com.guaria.service.ImagenService;
import com.guaria.service.ProductoService;
import jakarta.validation.Valid;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * Panel de artesanos (HU-18). Requiere el rol VENDEDOR.
 *
 * @author Emilio José Miranda Elizondo
 */
@Controller
@RequestMapping("/admin/artesano")
public class AdminArtesanoController {

    private static final Logger log = LoggerFactory.getLogger(AdminArtesanoController.class);

    private final ArtesanoService artesanoService;
    private final ProductoService productoService;
    private final ImagenService imagenService;
    private final Mensajes mensajes;

    public AdminArtesanoController(ArtesanoService artesanoService, ProductoService productoService,
            ImagenService imagenService, Mensajes mensajes) {
        this.artesanoService = artesanoService;
        this.productoService = productoService;
        this.imagenService = imagenService;
        this.mensajes = mensajes;
    }

    @GetMapping("/listado")
    public String listado(Model model) {
        model.addAttribute("artesanos", artesanoService.getArtesanos());
        model.addAttribute("conteo", artesanoService.getProductosActivosPorArtesano());
        model.addAttribute("seccion", "artesanos");
        return "/admin/artesano/listado";
    }

    @GetMapping("/nuevo")
    public String nuevo(Model model) {
        prepararFormulario(new ArtesanoForm(), model);
        return "/admin/artesano/modifica";
    }

    @GetMapping("/modificar/{idArtesano}")
    public String modificar(@PathVariable("idArtesano") Integer idArtesano, Model model,
            RedirectAttributes redirectAttributes) {
        Optional<Artesano> artesano = artesanoService.getArtesano(idArtesano);
        if (artesano.isEmpty()) {
            redirectAttributes.addFlashAttribute("error", mensajes.get("artesano.error.noExiste"));
            return "redirect:/admin/artesano/listado";
        }
        prepararFormulario(ArtesanoForm.desde(artesano.get()), model);
        return "/admin/artesano/modifica";
    }

    /*
     * Registra o actualiza el perfil. Se piden nombre del taller, provincia,
     * cantón, técnica, historia y foto (HU-18).
     */
    @PostMapping("/guardar")
    public String guardar(@Valid @ModelAttribute("artesanoForm") ArtesanoForm form, BindingResult result,
            Model model, RedirectAttributes redirectAttributes) {
        // La foto actual se toma de la base, no del formulario
        String fotoActual = form.getIdArtesano() == null ? null
                : artesanoService.getArtesano(form.getIdArtesano()).map(Artesano::getRutaImagen).orElse(null);
        form.setRutaImagen(fotoActual);

        if (!result.hasFieldErrors("provincia") && !Provincias.esValida(form.getProvincia())) {
            result.rejectValue("provincia", "artesano.error.provincia");
        }
        if (!result.hasFieldErrors("nombreTaller") && artesanoService.existeNombre(form.getNombreTaller(), form.getIdArtesano())) {
            result.rejectValue("nombreTaller", "artesano.error.duplicado");
        }
        String errorFoto = imagenService.validar(form.getFoto());
        if (errorFoto != null) {
            result.rejectValue("foto", errorFoto, new Object[]{form.getFoto().getOriginalFilename(),
                imagenService.getTamanoMaximoKb() / 1024}, errorFoto);
        } else if (!imagenService.tieneArchivo(form.getFoto()) && (fotoActual == null || fotoActual.isBlank())) {
            result.rejectValue("foto", "artesano.error.foto");
        }

        if (result.hasErrors()) {
            prepararFormulario(form, model);
            model.addAttribute("camposFaltantes", camposConError(result));
            return "/admin/artesano/modifica";
        }
        try {
            Artesano artesano = artesanoService.guardar(form);
            redirectAttributes.addFlashAttribute("todoOk",
                    mensajes.get(form.isNuevo() ? "artesano.creado" : "artesano.actualizado", artesano.getNombreTaller()));
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("error", mensajes.get(e.getMessage()));
        } catch (IOException e) {
            log.error("No se pudo guardar la foto del artesano", e);
            redirectAttributes.addFlashAttribute("error", mensajes.get("imagen.error.guardar"));
        }
        return "redirect:/admin/artesano/listado";
    }

    /* No se permite eliminar un artesano con productos activos (HU-18) */
    @PostMapping("/eliminar")
    public String eliminar(@RequestParam("idArtesano") Integer idArtesano, RedirectAttributes redirectAttributes) {
        try {
            String nombre = artesanoService.getArtesano(idArtesano).map(Artesano::getNombreTaller).orElse("");
            ArtesanoService.ResultadoEliminar resultado = artesanoService.eliminar(idArtesano);
            redirectAttributes.addFlashAttribute("todoOk", mensajes.get(
                    resultado == ArtesanoService.ResultadoEliminar.ELIMINADO ? "artesano.eliminado" : "artesano.ocultado",
                    nombre));
        } catch (ArtesanoService.ArtesanoConProductosException e) {
            redirectAttributes.addFlashAttribute("errorEliminar", mensajes.get("artesano.error.productosActivos",
                    e.getTaller(), e.getProductosActivos()));
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("error", mensajes.get(e.getMessage()));
        }
        return "redirect:/admin/artesano/listado";
    }

    private void prepararFormulario(ArtesanoForm form, Model model) {
        model.addAttribute("artesanoForm", form);
        model.addAttribute("provincias", Provincias.TODAS);
        model.addAttribute("maximoHistoria", ArtesanoForm.MAXIMO_HISTORIA);
        model.addAttribute("tamanoMaximoKb", imagenService.getTamanoMaximoKb());
        model.addAttribute("productosAsociados",
                form.getIdArtesano() == null ? List.of() : productoService.getProductosDeArtesano(form.getIdArtesano()));
        model.addAttribute("seccion", "artesanos");
    }

    private List<String> camposConError(BindingResult result) {
        List<String> campos = new ArrayList<>();
        for (FieldError error : result.getFieldErrors()) {
            String nombre = mensajes.get("artesano.campo." + error.getField());
            if (!campos.contains(nombre)) {
                campos.add(nombre);
            }
        }
        return campos;
    }
}
