package cl.duoc.ferreteria.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;

class ValidadorTest {

    @Test
    void runValidoConYSinFormato() {
        assertNull(Validador.validarRun("123456785"));
        assertNull(Validador.validarRun("12.345.678-5"));
        assertNull(Validador.validarRun("111111111"));
        assertNull(Validador.validarRun("189998880"));
    }

    @Test
    void runInvalidoPorDigitoVerificadorLargoOVacio() {
        assertNotNull(Validador.validarRun("111111112"));
        assertNotNull(Validador.validarRun("12345"));
        assertNotNull(Validador.validarRun("1234567890"));
        assertNotNull(Validador.validarRun("  "));
        assertNotNull(Validador.validarRun(null));
    }

    @Test
    void limpiarRunQuitaPuntosGuionYPasaAMayuscula() {
        assertEquals("12345678K", Validador.limpiarRun("12.345.678-k"));
    }

    @Test
    void calculaElDigitoVerificadorConModulo11() {
        assertEquals("5", Validador.calcularDv("12345678"));
        assertEquals("1", Validador.calcularDv("11111111"));
    }

    @Test
    void correoSoloDeDominiosPermitidos() {
        assertNull(Validador.validarEmail("ana@duoc.cl"));
        assertNull(Validador.validarEmail("ana@profesor.duoc.cl"));
        assertNull(Validador.validarEmail("ANA@Gmail.com"));
        assertNotNull(Validador.validarEmail("ana@hotmail.com"));
        assertNotNull(Validador.validarEmail("sin-arroba"));
        assertNotNull(Validador.validarEmail(""));
    }

    @Test
    void contrasenaEntre4y10Caracteres() {
        assertNotNull(Validador.validarPassword("abc"));
        assertNull(Validador.validarPassword("abcd"));
        assertNull(Validador.validarPassword("1234567890"));
        assertNotNull(Validador.validarPassword("12345678901"));
        assertNotNull(Validador.validarPassword(null));
    }

    @Test
    void confirmacionSoloSeComparaSiViene() {
        assertNull(Validador.validarConfirmacion("abcd", null));
        assertNull(Validador.validarConfirmacion("abcd", "abcd"));
        assertNotNull(Validador.validarConfirmacion("abcd", "abce"));
    }

    @Test
    void regionYComunaDebenCoincidir() {
        assertNull(Validador.validarRegionComuna("Región de Coquimbo", "La Serena"));
        assertNotNull(Validador.validarRegionComuna("Región de Coquimbo", "Providencia"));
        assertNotNull(Validador.validarRegionComuna("Región inventada", "La Serena"));
        assertNotNull(Validador.validarRegionComuna("", ""));
    }

    @Test
    void textosRequeridosYOpcionales() {
        assertNull(Validador.validarRequerido("Ana", "El nombre", 50));
        assertNotNull(Validador.validarRequerido("   ", "El nombre", 50));
        assertNotNull(Validador.validarRequerido("x".repeat(51), "El nombre", 50));
        assertNull(Validador.validarOpcional(null, "La marca", 60));
        assertNotNull(Validador.validarOpcional("x".repeat(61), "La marca", 60));
    }

    @Test
    void numerosDeProductoYDescuento() {
        assertNull(Validador.validarEnteroNoNegativo(0, "El stock"));
        assertNotNull(Validador.validarEnteroNoNegativo(-1, "El stock"));
        assertNotNull(Validador.validarEnteroNoNegativo(null, "El stock"));
        assertNull(Validador.validarDescuento(null));
        assertNull(Validador.validarDescuento(90));
        assertNotNull(Validador.validarDescuento(91));
        assertNotNull(Validador.validarDescuento(-5));
    }

    @Test
    void codigoDeProducto() {
        assertNull(Validador.validarCodigoProducto("MC-001"));
        assertNotNull(Validador.validarCodigoProducto("ab"));
        assertNotNull(Validador.validarCodigoProducto("MC 001"));
        assertNotNull(Validador.validarCodigoProducto("ABCDEFGHIJKLM"));
    }

    @Test
    void rolesValidos() {
        assertNull(Validador.validarRol("Vendedor"));
        assertNull(Validador.validarRol("Administrador"));
        assertNotNull(Validador.validarRol("Gerente"));
    }

    @Test
    void slugifyQuitaTildesYSimbolos() {
        assertEquals("mat-construccion", Texto.slugify("Mat. Construcción"));
        assertEquals("gasfiteria", Texto.slugify("  Gasfitería  "));
        assertEquals("", Texto.slugify("***"));
    }
}
