package com.guaria.controller;

import com.guaria.domain.Producto;
import com.guaria.dto.FiltroPanel;
import com.guaria.dto.ProductoForm;
import com.guaria.dto.ProductoGuardado;
import com.guaria.seguridad.Destino;
import com.guaria.service.ArtesanoService;
import com.guaria.service.CategoriaService;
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
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

/**
 * Panel de productos e inventario (HU-16). Requiere el rol VENDEDOR.
 *
 * @author Emilio José Miranda Elizondo
 */
@Controller
@RequestMapping("/admin/producto")
public class AdminProductoController {

    private static final Logger log = LoggerFactory.getLogger(AdminProductoController.class);

    private final ProductoService productoService;
    private final CategoriaService categoriaService;
    private final ArtesanoService artesanoService;
    private final ImagenService imagenService;
    private final Mensajes mensajes;

    public AdminProductoController(ProductoService productoService, CategoriaService categoriaService,
            ArtesanoService artesanoService, ImagenService imagenService, Mensajes mensajes) {
        this.productoService = productoService;
        this.categoriaService = categoriaService;
        this.artesanoService = artesanoService;
        this.imagenService = imagenService;
        this.mensajes = mensajes;
    }

    @GetMapping("/listado")
    public String listado(@ModelAttribute("filtro") FiltroPanel filtro, BindingResult binding, Model model) {
        model.addAttribute("pagina", productoService.buscarPanel(filtro));
        model.addAttribute("kpis", productoService.getKpis());
        model.addAttribute("categorias", categoriaService.getCategorias(true));
        model.addAttribute("seccion", "productos");
        return "/admin/producto/listado";
    }

    @GetMapping("/nuevo")
    public String nuevo(Model model) {
        prepararFormulario(new ProductoForm(), null, model);
        return "/admin/producto/modifica";
    }

    @GetMapping("/modificar/{idProducto}")
    public String modificar(@PathVariable("idProducto") Integer idProducto, Model model,
            RedirectAttributes redirectAttributes) {
        Optional<Producto> producto = productoService.getProducto(idProducto);
        if (producto.isEmpty()) {
            redirectAttributes.addFlashAttribute("error", mensajes.get("producto.error.noExiste"));
            return "redirect:/admin/producto/listado";
        }
        prepararFormulario(ProductoForm.desde(producto.get()), producto.get(), model);
        return "/admin/producto/modifica";
    }

    /*
     * Guarda el producto. No se guarda sin nombre, precio mayor a ₡0,
     * categoría, artesano y al menos una foto, y se indican los campos que
     * faltan (HU-16).
     */
    @PostMapping("/guardar")
    public String guardar(@Valid @ModelAttribute("productoForm") ProductoForm form, BindingResult result,
            Model model, RedirectAttributes redirectAttributes) {
        if (form.getFotos() != null) {
            for (MultipartFile archivo : form.getFotos()) {
                String error = imagenService.validar(archivo);
                if (error != null) {
                    result.rejectValue("fotos", error, new Object[]{archivo.getOriginalFilename(),
                        imagenService.getTamanoMaximoKb() / 1024}, error);
                }
            }
        }
        int fotos = productoService.contarFotosFinales(form);
        int maximo = productoService.getMaximoFotos();
        if (fotos == 0) {
            result.rejectValue("fotos", "producto.error.fotos");
        } else if (fotos > maximo) {
            result.rejectValue("fotos", "producto.error.fotos.maximo", new Object[]{maximo}, null);
        }

        Producto actual = form.getIdProducto() == null ? null : productoService.getProducto(form.getIdProducto()).orElse(null);
        if (result.hasErrors()) {
            prepararFormulario(form, actual, model);
            model.addAttribute("camposFaltantes", camposConError(result));
            return "/admin/producto/modifica";
        }
        try {
            ProductoGuardado guardado = productoService.guardar(form, urlBase());
            String mensaje = mensajes.get(form.isNuevo() ? "producto.creado" : "producto.actualizado",
                    guardado.getProducto().getNombre());
            if (guardado.getAvisosEnviados() > 0) {
                // HU-13: se avisó a quienes lo tenían en favoritos
                mensaje += " " + mensajes.get("producto.avisosFavoritos", guardado.getAvisosEnviados());
            }
            redirectAttributes.addFlashAttribute("todoOk", mensaje);
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("error", mensajes.get(e.getMessage()));
        } catch (IOException e) {
            log.error("No se pudieron guardar las fotos", e);
            redirectAttributes.addFlashAttribute("error", mensajes.get("imagen.error.guardar"));
        }
        return "redirect:/admin/producto/listado";
    }

    /* Activar o desactivar desde el interruptor del listado (HU-16) */
    @PostMapping("/estado")
    public String estado(@RequestParam("idProducto") Integer idProducto,
            @RequestParam(value = "destino", required = false) String destino,
            RedirectAttributes redirectAttributes) {
        try {
            Producto producto = productoService.alternarActivo(idProducto);
            redirectAttributes.addFlashAttribute("todoOk", mensajes.get(
                    producto.isActivo() ? "producto.activado" : "producto.desactivado", producto.getNombre()));
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("error", mensajes.get(e.getMessage()));
        }
        return "redirect:" + Destino.o(destino, "/admin/producto/listado");
    }

    private void prepararFormulario(ProductoForm form, Producto producto, Model model) {
        model.addAttribute("productoForm", form);
        model.addAttribute("producto", producto);
        model.addAttribute("categorias", categoriaService.getCategorias(true));
        model.addAttribute("artesanos", artesanoService.getArtesanos());
        model.addAttribute("maximoFotos", productoService.getMaximoFotos());
        model.addAttribute("tamanoMaximoKb", imagenService.getTamanoMaximoKb());
        model.addAttribute("seccion", "productos");
    }

    /* Nombres de los campos que faltan, para el resumen "Completa estos campos" */
    private List<String> camposConError(BindingResult result) {
        List<String> campos = new ArrayList<>();
        for (FieldError error : result.getFieldErrors()) {
            String nombre = mensajes.get("producto.campo." + error.getField());
            if (!campos.contains(nombre)) {
                campos.add(nombre);
            }
        }
        return campos;
    }

    private String urlBase() {
        return ServletUriComponentsBuilder.fromCurrentContextPath().build().toUriString();
    }
}
