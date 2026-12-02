package cl.duoc.ferreteria.controller;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.jayway.jsonpath.JsonPath;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

/** Pruebas de punta a punta de la API: autenticación JWT y permisos por rol. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("h2")
@Transactional
class ApiSeguridadTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper json;

    private String login(String email, String password) throws Exception {
        String cuerpo = json.writeValueAsString(Map.of("email", email, "password", password));
        String respuesta = mvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON).content(cuerpo))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return "Bearer " + JsonPath.read(respuesta, "$.token");
    }

    private String admin() throws Exception {
        return login("admin@duoc.cl", "admin123");
    }

    private String vendedor() throws Exception {
        return login("vendedor@profesor.duoc.cl", "vende123");
    }

    private String cliente() throws Exception {
        return login("contratista@gmail.com", "cliente1");
    }

    private String productoNuevo() throws Exception {
        return json.writeValueAsString(Map.of(
                "id", "HE010", "name", "Nivel de burbuja", "categoryId", "herramientas", "price", 7990,
                "stock", 12, "criticalStock", 3, "discountPercent", 0));
    }

    private String compra(String metodo) throws Exception {
        Map<String, Object> form = Map.of(
                "name", "Ana", "lastname", "Pérez", "email", "ana@gmail.com", "street", "Calle 1", "apartment", "",
                "region", "Región de Coquimbo", "comuna", "La Serena", "notes", "", "deliveryId", "retiro", "paymentMethod", metodo);
        return json.writeValueAsString(Map.of("form", form, "items", List.of(Map.of("id", "MC001", "qty", 1)), "couponCode", ""));
    }

    // ------------------------------------------------------------------ login

    @Test
    void loginCorrectoEntregaTokenYUsuarioSinContrasena() throws Exception {
        String cuerpo = json.writeValueAsString(Map.of("email", "admin@duoc.cl", "password", "admin123"));
        mvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON).content(cuerpo))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.user.role").value("Administrador"))
                .andExpect(jsonPath("$.user.password").doesNotExist());
    }

    @Test
    void loginConContrasenaIncorrectaDa401() throws Exception {
        String cuerpo = json.writeValueAsString(Map.of("email", "admin@duoc.cl", "password", "mala123"));
        mvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON).content(cuerpo))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Correo o contraseña incorrectos."));
    }

    @Test
    void loginConFormatoInvalidoDa400() throws Exception {
        String cuerpo = json.writeValueAsString(Map.of("email", "no-es-correo", "password", "x"));
        mvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON).content(cuerpo))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.email").exists());
    }

    @Test
    void meDevuelveAlUsuarioDelToken() throws Exception {
        mvc.perform(get("/api/v1/auth/me").header("Authorization", cliente()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("contratista@gmail.com"))
                .andExpect(jsonPath("$.role").value("Cliente"));
    }

    @Test
    void unTokenFalsoDa401() throws Exception {
        mvc.perform(get("/api/v1/auth/me").header("Authorization", "Bearer token.falso.123"))
                .andExpect(status().isUnauthorized());
        mvc.perform(get("/api/v1/auth/me")).andExpect(status().isUnauthorized());
    }

    @Test
    void renovarEntregaUnTokenNuevoQueSirveParaSeguirUsandoLaApi() throws Exception {
        String respuesta = mvc.perform(post("/api/v1/auth/renovar").header("Authorization", cliente()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.expiresIn").value(28800))
                .andExpect(jsonPath("$.user.email").value("contratista@gmail.com"))
                .andExpect(jsonPath("$.user.role").value("Cliente"))
                .andExpect(jsonPath("$.user.password").doesNotExist())
                .andReturn().getResponse().getContentAsString();
        String nuevo = "Bearer " + JsonPath.read(respuesta, "$.token");
        mvc.perform(get("/api/v1/auth/me").header("Authorization", nuevo))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("contratista@gmail.com"));
    }

    @Test
    void renovarSinTokenOConUnTokenFalsoDa401() throws Exception {
        mvc.perform(post("/api/v1/auth/renovar"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Debes iniciar sesión para usar este recurso."));
        mvc.perform(post("/api/v1/auth/renovar").header("Authorization", "Bearer token.falso.123"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void renovarConservaElRolDelUsuario() throws Exception {
        mvc.perform(post("/api/v1/auth/renovar").header("Authorization", admin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.user.role").value("Administrador"));
        mvc.perform(post("/api/v1/auth/renovar").header("Authorization", vendedor()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.user.role").value("Vendedor"));
    }

    @Test
    void elRegistroPublicoCreaUnClienteQuePuedeIniciarSesion() throws Exception {
        String cuerpo = json.writeValueAsString(Map.of(
                "run", "150000009", "name", "Rosa", "lastname", "Díaz", "email", "rosa@gmail.com", "password", "rosa123",
                "passwordConfirm", "rosa123", "region", "Región de Coquimbo", "comuna", "Ovalle", "address", "Calle 9"));
        mvc.perform(post("/api/v1/auth/registro").contentType(MediaType.APPLICATION_JSON).content(cuerpo))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.role").value("Cliente"));
        login("rosa@gmail.com", "rosa123");
    }

    // ------------------------------------------------------------------ público

    @Test
    void elCatalogoEsPublico() throws Exception {
        mvc.perform(get("/api/v1/productos"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(17))
                .andExpect(jsonPath("$[0].id").value("MC001"));
        mvc.perform(get("/api/v1/productos/MC002"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.discountPercent").value(15));
        mvc.perform(get("/api/v1/categorias")).andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(5));
    }

    @Test
    void unProductoInexistenteDa404ConFormatoDeError() throws Exception {
        mvc.perform(get("/api/v1/productos/NOEXISTE"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value(containsString("NOEXISTE")));
    }

    @Test
    void lasRutasInexistentesDan404ConSesionYPidenLoginSinSesion() throws Exception {
        mvc.perform(get("/api/v1/nada").header("Authorization", admin())).andExpect(status().isNotFound());
        // Sin token Spring Security responde antes de buscar la ruta: 401.
        mvc.perform(get("/api/v1/nada")).andExpect(status().isUnauthorized());
    }

    // ------------------------------------------------------------------ roles

    @Test
    void sinTokenNoSePuedenVerLasBoletas() throws Exception {
        mvc.perform(get("/api/v1/boletas")).andExpect(status().isUnauthorized());
    }

    @Test
    void elClienteNoPuedeVerBoletasNiUsuarios() throws Exception {
        mvc.perform(get("/api/v1/boletas").header("Authorization", cliente())).andExpect(status().isForbidden());
        mvc.perform(get("/api/v1/usuarios").header("Authorization", cliente())).andExpect(status().isForbidden());
    }

    @Test
    void elVendedorVeBoletasYDetallePeroNoUsuarios() throws Exception {
        mvc.perform(get("/api/v1/boletas").header("Authorization", vendedor()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(4));
        mvc.perform(get("/api/v1/boletas/20260928-001").header("Authorization", vendedor()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totals.total").isNumber());
        mvc.perform(get("/api/v1/usuarios").header("Authorization", vendedor())).andExpect(status().isForbidden());
    }

    @Test
    void elVendedorNoPuedeModificarElCatalogo() throws Exception {
        mvc.perform(post("/api/v1/productos").header("Authorization", vendedor())
                        .contentType(MediaType.APPLICATION_JSON).content(productoNuevo()))
                .andExpect(status().isForbidden());
        mvc.perform(delete("/api/v1/productos/MC001").header("Authorization", vendedor())).andExpect(status().isForbidden());
    }

    @Test
    void elAdministradorGestionaProductosYUsuarios() throws Exception {
        mvc.perform(post("/api/v1/productos").header("Authorization", admin())
                        .contentType(MediaType.APPLICATION_JSON).content(productoNuevo()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value("HE010"));
        mvc.perform(delete("/api/v1/productos/HE010").header("Authorization", admin())).andExpect(status().isNoContent());
        mvc.perform(get("/api/v1/usuarios").header("Authorization", admin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(4))
                .andExpect(jsonPath("$[0].password").doesNotExist());
    }

    @Test
    void unProductoConDatosInvalidosDa400ConErroresPorCampo() throws Exception {
        String malo = json.writeValueAsString(Map.of("id", "HE011", "name", "", "categoryId", "herramientas", "price", -1, "stock", 1));
        mvc.perform(post("/api/v1/productos").header("Authorization", admin())
                        .contentType(MediaType.APPLICATION_JSON).content(malo))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.name").exists())
                .andExpect(jsonPath("$.errors.price").exists());
    }

    // ------------------------------------------------------------------ compra

    @Test
    void cualquierPersonaPuedeComprarSinSesion() throws Exception {
        mvc.perform(post("/api/v1/boletas").contentType(MediaType.APPLICATION_JSON).content(compra("tarjeta")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("Pagada"))
                .andExpect(jsonPath("$.userRun").doesNotExist())
                .andExpect(jsonPath("$.totals.total").value(5990));
    }

    @Test
    void conTokenLaCompraQuedaAsociadaAlCliente() throws Exception {
        mvc.perform(post("/api/v1/boletas").header("Authorization", cliente())
                        .contentType(MediaType.APPLICATION_JSON).content(compra("transferencia")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.userRun").value("189998880"));
    }

    @Test
    void laTarjetaRechazadaGuardaLaBoletaComoRechazada() throws Exception {
        mvc.perform(post("/api/v1/boletas").contentType(MediaType.APPLICATION_JSON).content(compra("tarjeta-rechazada")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("Rechazada"))
                .andExpect(jsonPath("$.failureReason").isNotEmpty());
    }

    // ------------------------------------------------------------------ Swagger

    @Test
    void swaggerPublicaLaDocumentacionOpenApi() throws Exception {
        mvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("/api/v1/productos")))
                .andExpect(content().string(containsString("/api/v1/boletas")))
                .andExpect(content().string(containsString("bearerAuth")));
    }
}
