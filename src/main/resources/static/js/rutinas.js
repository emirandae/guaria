/*
 * Guaria Mercado Artesanal · rutinas de la interfaz
 * Todo funciona también sin JavaScript (los formularios se envían normalmente);
 * estas rutinas solo agregan comodidad.
 */
(function () {
    'use strict';

    // Token CSRF de Spring Security para las peticiones con fetch
    function csrf() {
        const token = document.querySelector('meta[name="_csrf"]');
        const header = document.querySelector('meta[name="_csrf_header"]');
        return token && header ? {nombre: header.content, valor: token.content} : null;
    }

    // ------------------------------------------------------------ avisos (toasts)
    function cerrarToast(toast) {
        toast.classList.add('saliendo');
        setTimeout(function () {
            toast.remove();
        }, 300);
    }

    function mostrarToast(texto, tipo) {
        let contenedor = document.querySelector('.g-toasts');
        if (!contenedor) {
            contenedor = document.createElement('section');
            contenedor.className = 'g-toasts';
            contenedor.setAttribute('aria-live', 'polite');
            document.body.appendChild(contenedor);
        }
        const toast = document.createElement('div');
        toast.className = 'g-toast g-toast--' + (tipo || 'exito');
        toast.setAttribute('role', tipo === 'error' ? 'alert' : 'status');
        const icono = document.createElement('i');
        icono.className = tipo === 'error' ? 'fa-solid fa-circle-exclamation' : 'fa-solid fa-circle-check';
        const p = document.createElement('p');
        p.textContent = texto;
        const cerrar = document.createElement('button');
        cerrar.type = 'button';
        cerrar.className = 'g-toast__cerrar';
        cerrar.setAttribute('aria-label', 'Cerrar');
        cerrar.textContent = '×';
        toast.append(icono, p, cerrar);
        contenedor.appendChild(toast);
        programarCierre(toast);
    }

    function programarCierre(toast) {
        setTimeout(function () {
            if (toast.isConnected) {
                cerrarToast(toast);
            }
        }, 5000);
    }

    function iniciarToasts() {
        document.querySelectorAll('.g-toast').forEach(programarCierre);
        document.addEventListener('click', function (e) {
            const boton = e.target.closest('.g-toast__cerrar');
            if (boton) {
                cerrarToast(boton.closest('.g-toast'));
            }
        });
    }

    // ------------------------------------------------------------ buscador con sugerencias (HU-02)
    function iniciarBuscador() {
        const form = document.querySelector('.js-buscador');
        if (!form) {
            return;
        }
        const input = form.querySelector('input[name="q"]');
        const caja = form.querySelector('.g-sugerencias');
        const aviso = form.querySelector('.g-buscador__aviso');
        let temporizador = null;
        let ultimo = '';
        let activo = -1;

        function cerrar() {
            caja.hidden = true;
            caja.innerHTML = '';
            input.setAttribute('aria-expanded', 'false');
            activo = -1;
        }

        function enlace(href, clase) {
            const a = document.createElement('a');
            a.href = href;
            a.className = clase;
            return a;
        }

        function urlBusqueda(texto) {
            return form.dataset.catalogo + '?q=' + encodeURIComponent(texto);
        }

        function pintar(texto, lista) {
            caja.innerHTML = '';
            if (lista.length > 0) {
                const titulo = document.createElement('p');
                titulo.className = 'g-sugerencias__titulo';
                titulo.textContent = form.dataset.titulo;
                caja.appendChild(titulo);
                lista.forEach(function (s, i) {
                    const a = enlace(s.url, 'g-sugerencias__item');
                    a.id = 'sugerencia-' + i;
                    a.setAttribute('role', 'option');
                    const nombre = document.createElement('span');
                    nombre.textContent = s.texto;
                    const tipo = document.createElement('span');
                    tipo.className = 'g-sugerencias__tipo';
                    tipo.textContent = s.tipo;
                    a.append(nombre, tipo);
                    caja.appendChild(a);
                });
                const todos = enlace(urlBusqueda(texto), 'g-sugerencias__todos');
                todos.textContent = form.dataset.todos.replace('{0}', texto);
                caja.appendChild(todos);
            } else {
                // Sin resultados: mensaje y enlaces a las categorías del menú
                const vacio = document.createElement('div');
                vacio.className = 'g-sugerencias__vacio';
                const fuerte = document.createElement('strong');
                fuerte.textContent = form.dataset.vacio.replace('{0}', texto);
                const prueba = document.createElement('span');
                prueba.textContent = form.dataset.prueba + ' ';
                vacio.append(fuerte, prueba);
                document.querySelectorAll('.g-nav-cat a').forEach(function (cat, i, todas) {
                    if (i < todas.length - 1) {
                        const a = document.createElement('a');
                        a.href = cat.getAttribute('href');
                        a.textContent = cat.textContent.trim();
                        vacio.appendChild(a);
                        if (i < todas.length - 2) {
                            vacio.appendChild(document.createTextNode(', '));
                        }
                    }
                });
                caja.appendChild(vacio);
            }
            caja.hidden = false;
            input.setAttribute('aria-expanded', 'true');
            activo = -1;
        }

        function buscar() {
            const texto = input.value.trim();
            if (texto.length < 2) {
                cerrar();
                return;
            }
            if (texto === ultimo && !caja.hidden) {
                return;
            }
            ultimo = texto;
            fetch(form.dataset.url + '?q=' + encodeURIComponent(texto), {headers: {'Accept': 'application/json'}})
                    .then(function (r) {
                        return r.ok ? r.json() : [];
                    })
                    .then(function (lista) {
                        if (input.value.trim() === texto) {
                            pintar(texto, lista);
                        }
                    })
                    .catch(cerrar);
        }

        input.addEventListener('input', function () {
            aviso.hidden = true;
            clearTimeout(temporizador);
            temporizador = setTimeout(buscar, 200);
        });
        input.addEventListener('keydown', function (e) {
            const items = caja.querySelectorAll('.g-sugerencias__item');
            if (e.key === 'ArrowDown' && items.length) {
                e.preventDefault();
                activo = (activo + 1) % items.length;
            } else if (e.key === 'ArrowUp' && items.length) {
                e.preventDefault();
                activo = (activo - 1 + items.length) % items.length;
            } else if (e.key === 'Escape') {
                cerrar();
                return;
            } else if (e.key === 'Enter' && activo >= 0 && items[activo]) {
                e.preventDefault();
                window.location.href = items[activo].href;
                return;
            } else {
                return;
            }
            items.forEach(function (it, i) {
                it.classList.toggle('activa', i === activo);
            });
            input.setAttribute('aria-activedescendant', items[activo] ? items[activo].id : '');
        });
        // Al menos 2 caracteres para buscar (HU-02)
        form.addEventListener('submit', function (e) {
            if (input.value.trim().length < 2) {
                e.preventDefault();
                aviso.hidden = false;
                input.focus();
            }
        });
        document.addEventListener('click', function (e) {
            if (!form.contains(e.target)) {
                cerrar();
            }
        });
    }

    // ------------------------------------------------------------ filtros que se aplican solos (HU-03)
    function iniciarAutoenvio() {
        document.querySelectorAll('.js-autoenviar').forEach(function (campo) {
            campo.addEventListener('change', function () {
                const form = campo.form || campo.closest('form');
                if (form) {
                    const pagina = form.querySelector('input[name="pagina"]');
                    if (pagina) {
                        pagina.remove();
                    }
                    form.submit();
                }
            });
        });
        document.querySelectorAll('.js-filtros input[type="checkbox"]:not(.js-autoenviar)').forEach(function (check) {
            check.addEventListener('change', function () {
                check.form.submit();
            });
        });
    }

    // ------------------------------------------------------------ galería del detalle (HU-04)
    function iniciarGaleria() {
        document.querySelectorAll('.js-galeria').forEach(function (galeria) {
            const principal = galeria.querySelector('.js-galeria-principal');
            const contador = galeria.querySelector('.js-galeria-contador');
            galeria.querySelectorAll('.g-galeria__miniaturas button').forEach(function (boton, i, todos) {
                boton.addEventListener('click', function () {
                    principal.src = boton.dataset.src;
                    todos.forEach(function (b) {
                        b.setAttribute('aria-current', b === boton ? 'true' : 'false');
                    });
                    if (contador) {
                        contador.textContent = contador.dataset.plantilla.replace('{n}', boton.dataset.indice);
                    }
                });
            });
        });
    }

    // ------------------------------------------------------------ cantidad con botones − / + (HU-08)
    function iniciarCantidades() {
        document.querySelectorAll('.js-cantidad').forEach(function (control) {
            const input = control.querySelector('input');
            const formLinea = control.closest('.js-cantidad-form');
            control.querySelectorAll('button[data-paso]').forEach(function (boton) {
                boton.addEventListener('click', function () {
                    const minimo = input.min !== '' ? parseInt(input.min, 10) : 0;
                    const maximo = input.max !== '' ? parseInt(input.max, 10) : 9999;
                    let valor = (parseInt(input.value, 10) || 0) + parseInt(boton.dataset.paso, 10);
                    valor = Math.max(minimo, valor);
                    // En el carrito se permite pasar del máximo: el servidor limita la cantidad y avisa
                    if (!formLinea) {
                        valor = Math.min(maximo, valor);
                    }
                    input.value = valor;
                    if (formLinea) {
                        formLinea.submit();
                    }
                });
            });
            if (formLinea) {
                input.addEventListener('change', function () {
                    formLinea.submit();
                });
            }
        });
    }

    // ------------------------------------------------------------ favoritos sin recargar la página (HU-13)
    function iniciarFavoritos() {
        document.querySelectorAll('form.js-fav').forEach(function (form) {
            form.addEventListener('submit', function (e) {
                const seguridad = csrf();
                if (!seguridad || !window.fetch) {
                    return;  // se envía el formulario normal
                }
                e.preventDefault();
                const boton = form.querySelector('button');
                const datos = new URLSearchParams(new FormData(form));
                const cabeceras = {'X-Requested-With': 'fetch', 'Accept': 'application/json'};
                cabeceras[seguridad.nombre] = seguridad.valor;
                boton.disabled = true;
                fetch(form.action, {method: 'POST', body: datos, headers: cabeceras, credentials: 'same-origin'})
                        .then(function (r) {
                            if (!r.ok || !(r.headers.get('Content-Type') || '').includes('json')) {
                                throw new Error('sin sesión');
                            }
                            return r.json();
                        })
                        .then(function (respuesta) {
                            if (respuesta.error) {
                                mostrarToast(respuesta.error, 'error');
                                return;
                            }
                            const fav = respuesta.favorito === true;
                            boton.setAttribute('aria-pressed', fav ? 'true' : 'false');
                            if (boton.dataset.guardar) {
                                boton.setAttribute('aria-label', fav ? boton.dataset.quitar : boton.dataset.guardar);
                            }
                            const icono = boton.querySelector('i');
                            icono.className = fav ? 'fa-solid fa-heart' : 'fa-regular fa-heart';
                            const texto = boton.querySelector('.js-fav-texto');
                            if (texto) {
                                texto.textContent = fav ? boton.dataset.textoQuitar : boton.dataset.textoGuardar;
                            }
                            mostrarToast(respuesta.mensaje, 'exito');
                        })
                        .catch(function () {
                            form.submit();
                        })
                        .finally(function () {
                            boton.disabled = false;
                        });
            });
        });
    }

    // ------------------------------------------------------------ reglas de la contraseña (HU-06)
    function iniciarPassword() {
        document.querySelectorAll('.js-password').forEach(function (input) {
            const lista = input.parentElement.querySelector('.js-reglas');
            if (!lista) {
                return;
            }
            const reglas = {
                largo: function (v) {
                    return v.length >= 8;
                },
                mayuscula: function (v) {
                    return /[A-ZÁÉÍÓÚÑ]/.test(v);
                },
                numero: function (v) {
                    return /\d/.test(v);
                }
            };
            function revisar() {
                const valor = input.value;
                lista.querySelectorAll('li').forEach(function (li) {
                    const cumple = reglas[li.dataset.regla](valor);
                    li.classList.toggle('ok', cumple);
                    li.classList.toggle('mal', valor.length > 0 && !cumple);
                    li.querySelector('i').className = cumple ? 'fa-solid fa-check' : 'fa-regular fa-circle';
                });
            }
            input.addEventListener('input', revisar);
            revisar();
        });
    }

    // ------------------------------------------------------------ contador de caracteres
    function iniciarContadores() {
        document.querySelectorAll('.js-contador').forEach(function (area) {
            const salida = area.parentElement.querySelector('.js-contador-texto');
            if (!salida) {
                return;
            }
            const maximo = parseInt(area.getAttribute('maxlength') || '0', 10);
            function actualizar() {
                // {n}: caracteres escritos; {r}: caracteres que quedan
                salida.textContent = salida.dataset.plantilla
                        .replace('{n}', area.value.length)
                        .replace('{r}', Math.max(maximo - area.value.length, 0));
            }
            area.addEventListener('input', actualizar);
            actualizar();
        });
    }

    // ------------------------------------------------------------ vista previa de las fotos (panel)
    function iniciarFotos() {
        // Varias fotos de un producto
        document.querySelectorAll('.js-previas').forEach(function (input) {
            const lista = input.parentElement.querySelector('.js-previas-lista');
            const maximoKb = parseInt(input.dataset.maximoKb || '2048', 10);
            input.addEventListener('change', function () {
                lista.innerHTML = '';
                Array.from(input.files).forEach(function (archivo) {
                    if (archivo.size > maximoKb * 1024) {
                        mostrarToast(archivo.name + ': supera ' + Math.round(maximoKb / 1024) + ' MB', 'error');
                        return;
                    }
                    const img = document.createElement('img');
                    img.alt = archivo.name;
                    img.src = URL.createObjectURL(archivo);
                    lista.appendChild(img);
                });
            });
        });
        // Foto de un artesano
        document.querySelectorAll('.js-foto').forEach(function (input) {
            const vista = document.querySelector('.js-foto-vista');
            const maximoKb = parseInt(input.dataset.maximoKb || '2048', 10);
            input.addEventListener('change', function () {
                const archivo = input.files[0];
                if (!archivo) {
                    return;
                }
                if (archivo.size > maximoKb * 1024) {
                    mostrarToast(archivo.name + ': supera ' + Math.round(maximoKb / 1024) + ' MB', 'error');
                    input.value = '';
                    return;
                }
                if (vista) {
                    vista.src = URL.createObjectURL(archivo);
                }
            });
        });
    }

    // ------------------------------------------------------------ ventana de confirmación (como en la tienda)
    function iniciarConfirmacion() {
        const confirmModal = document.getElementById('confirmModal');
        if (!confirmModal) {
            return;
        }
        confirmModal.addEventListener('show.bs.modal', function (event) {
            const button = event.relatedTarget;
            document.getElementById('modalId').value = button.getAttribute('data-bs-id');
            document.getElementById('modalDescripcion').textContent = button.getAttribute('data-bs-descripcion');
        });
    }

    // ------------------------------------------------------------ montos en colones: 56000 -> "₡56 000"
    function colones(monto) {
        return '\u20A1' + Math.round(monto).toString().replace(/\B(?=(\d{3})+(?!\d))/g, '\u00A0');
    }

    function sinIva(total, porcentaje) {
        return Math.round(total / (1 + porcentaje / 100) * 100) / 100;
    }

    // ------------------------------------------------------------ empacar para regalo en el carrito (HU-15)
    function iniciarRegalo() {
        const check = document.querySelector('.js-regalo-check');
        if (!check) {
            return;
        }
        const resumen = document.querySelector('.js-resumen-carrito');
        check.addEventListener('change', function () {
            document.querySelectorAll('.js-regalo-mensaje').forEach(function (el) {
                el.hidden = !check.checked;
            });
            if (!resumen) {
                return;
            }
            document.querySelectorAll('.js-regalo-linea').forEach(function (el) {
                el.hidden = !check.checked;
            });
            const porcentaje = parseFloat(resumen.dataset.iva) || 13;
            const total = (parseFloat(resumen.dataset.productos) || 0) + (check.checked ? (parseFloat(resumen.dataset.regalo) || 0) : 0);
            const subtotal = sinIva(total, porcentaje);
            resumen.querySelector('.js-subtotal').textContent = colones(subtotal);
            resumen.querySelectorAll('.js-iva').forEach(function (el) {
                el.textContent = colones(total - subtotal);
            });
            resumen.querySelector('.js-total').textContent = colones(total);
        });
    }

    // ------------------------------------------------------------ entrega y pago (HU-09, HU-10, HU-11)
    function iniciarPago() {
        const form = document.querySelector('.js-pago');
        if (!form) {
            return;
        }
        const d = form.dataset;
        let cantones = {};
        try {
            cantones = JSON.parse(d.cantones || '{}');
        } catch (e) {
            cantones = {};
        }
        const productos = parseFloat(d.productos) || 0;
        const regalo = parseFloat(d.regalo) || 0;
        const costoGam = parseFloat(d.gam) || 0;
        const costoFuera = parseFloat(d.fuera) || 0;
        const minimo = parseFloat(d.minimo) || 0;
        const porcentaje = parseFloat(d.iva) || 13;
        const provincia = form.querySelector('.js-provincia');
        const canton = form.querySelector('.js-canton');
        const boton = form.querySelector('.js-boton-pagar');

        function elegido(nombre) {
            const radio = form.querySelector('input[name="' + nombre + '"]:checked');
            return radio ? radio.value : null;
        }
        function mostrar(selector, visible) {
            form.querySelectorAll(selector).forEach(function (el) {
                el.hidden = !visible;
            });
        }
        // true si el cantón está en la GAM, false si no, null si todavía no se eligió
        function enGam() {
            const lista = cantones[provincia ? provincia.value : ''] || [];
            const fila = lista.find(function (c) {
                return canton && c[0] === canton.value;
            });
            return fila ? fila[1] : null;
        }
        function llenarCantones() {
            const lista = cantones[provincia.value] || [];
            const actual = canton.value;
            canton.innerHTML = '';
            const vacio = document.createElement('option');
            vacio.value = '';
            vacio.textContent = d.textoEligeOpcion;
            canton.appendChild(vacio);
            lista.forEach(function (c) {
                const opcion = document.createElement('option');
                opcion.value = c[0];
                opcion.textContent = c[0];
                opcion.selected = c[0] === actual;
                canton.appendChild(opcion);
            });
        }
        function actualizar() {
            const envio = elegido('metodoEntrega') !== 'RETIRO';
            const tarjeta = elegido('metodoPago') !== 'SINPE';
            const factura = form.querySelector('.js-factura');
            mostrar('.js-solo-envio', envio);
            mostrar('.js-solo-retiro', !envio);
            mostrar('.js-solo-tarjeta', tarjeta);
            mostrar('.js-solo-sinpe', !tarjeta);
            mostrar('.js-solo-factura', factura && factura.checked);

            // Envío: GAM ₡2 500, fuera ₡3 500, gratis sobre ₡40 000, retiro ₡0 (HU-09)
            const gam = enGam();
            const gratis = productos >= minimo;
            const costo = !envio || gratis ? 0 : (gam === false ? costoFuera : costoGam);
            const total = productos + regalo + costo;
            form.querySelectorAll('.js-costo-envio').forEach(function (el) {
                el.textContent = costo === 0 ? d.textoGratis : colones(costo);
                el.classList.toggle('g-gratis', costo === 0);
            });
            form.querySelectorAll('.js-total').forEach(function (el) {
                el.textContent = colones(total);
            });
            form.querySelectorAll('.js-iva').forEach(function (el) {
                el.textContent = colones(total - sinIva(total, porcentaje));
            });
            if (boton) {
                boton.textContent = tarjeta ? d.textoPagar.replace('{monto}', colones(total)) : d.textoConfirmar;
            }
            const titulo = form.querySelector('.js-aviso-envio-titulo');
            const dias = form.querySelector('.js-aviso-envio-dias');
            if (titulo && dias) {
                if (gam === null) {
                    titulo.textContent = d.textoElige;
                    dias.textContent = '';
                } else {
                    titulo.textContent = (gam ? d.textoGam : d.textoFuera) + ': ' + colones(gam ? costoGam : costoFuera)
                            + (gratis ? ' \u2192 ' + d.textoGratisCompra : '');
                    dias.textContent = d.textoDias.replace('{a}', gam ? 2 : 3).replace('{b}', gam ? 3 : 5);
                }
            }
            const tipo = elegido('tipoCedula');
            const ayuda = form.querySelector('.js-cedula-ayuda');
            if (ayuda) {
                ayuda.textContent = tipo === 'JURIDICA' ? d.textoCedulaJuridica : d.textoCedulaFisica;
            }
        }

        if (provincia && canton) {
            provincia.addEventListener('change', function () {
                llenarCantones();
                actualizar();
            });
            canton.addEventListener('change', actualizar);
        }
        form.querySelectorAll('.js-entrega, .js-metodo-pago, .js-factura, .js-tipo-cedula').forEach(function (el) {
            el.addEventListener('change', actualizar);
        });

        // Número de tarjeta en grupos de 4 y vencimiento con el formato MM/AA
        const numero = form.querySelector('.js-tarjeta');
        if (numero) {
            numero.addEventListener('input', function () {
                const digitos = numero.value.replace(/\D/g, '').slice(0, 19);
                numero.value = digitos.replace(/(\d{4})(?=\d)/g, '$1 ');
            });
        }
        const vence = form.querySelector('.js-vencimiento');
        if (vence) {
            vence.addEventListener('input', function () {
                const digitos = vence.value.replace(/\D/g, '').slice(0, 4);
                vence.value = digitos.length > 2 ? digitos.slice(0, 2) + '/' + digitos.slice(2) : digitos;
            });
        }
        actualizar();
    }

    // ------------------------------------------------------------ imprimir el comprobante del paquete
    function iniciarImprimir() {
        document.querySelectorAll('.js-imprimir').forEach(function (boton) {
            boton.addEventListener('click', function () {
                window.print();
            });
        });
    }

    // ------------------------------------------------------------ errores del formulario: llevar al primero
    function enfocarError() {
        const invalido = document.querySelector('.g-invalido, .is-invalid');
        if (invalido && typeof invalido.focus === 'function') {
            invalido.scrollIntoView({block: 'center'});
            if (invalido.matches('input, select, textarea')) {
                invalido.focus({preventScroll: true});
            }
        }
    }

    document.addEventListener('DOMContentLoaded', function () {
        iniciarToasts();
        iniciarBuscador();
        iniciarAutoenvio();
        iniciarGaleria();
        iniciarCantidades();
        iniciarFavoritos();
        iniciarPassword();
        iniciarContadores();
        iniciarFotos();
        iniciarConfirmacion();
        iniciarRegalo();
        iniciarPago();
        iniciarImprimir();
        enfocarError();
    });
})();
