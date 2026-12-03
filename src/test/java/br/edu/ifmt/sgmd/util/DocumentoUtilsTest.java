package br.edu.ifmt.sgmd.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class DocumentoUtilsTest {

    @Test
    void mascaraCpfMantendoApenasOsDoisUltimosDigitos() {
        assertEquals("***.***.***-01", DocumentoUtils.mascararCpf("12345678901"));
        assertEquals("***.***.***-01", DocumentoUtils.mascararCpf("123.456.789-01"));
    }

    @Test
    void mascaraDocumentoGenerico() {
        assertEquals("******1234", DocumentoUtils.mascararDocumento("1234561234"));
        assertEquals("****", DocumentoUtils.mascararDocumento("123"));
    }

    @Test
    void retornaNuloParaDocumentoVazio() {
        assertNull(DocumentoUtils.mascararCpf(null));
        assertNull(DocumentoUtils.mascararCpf("   "));
        assertNull(DocumentoUtils.mascararDocumento(null));
    }

    @Test
    void removeCaracteresNaoNumericos() {
        assertEquals("12345678901", DocumentoUtils.somenteDigitos("123.456.789-01"));
    }
}
