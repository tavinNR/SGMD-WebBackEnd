package br.edu.ifmt.sgmd.util;

public final class DocumentoUtils {

    private DocumentoUtils() {
    }

    public static String somenteDigitos(String valor) {
        return valor == null ? null : valor.replaceAll("\\D", "");
    }

    public static String mascararCpf(String cpf) {
        if (cpf == null || cpf.isBlank()) {
            return null;
        }
        String digitos = somenteDigitos(cpf);
        if (digitos.length() != 11) {
            return mascararDocumento(digitos);
        }
        return "***.***.***-" + digitos.substring(9);
    }

    public static String mascararDocumento(String documento) {
        if (documento == null || documento.isBlank()) {
            return null;
        }
        String digitos = somenteDigitos(documento);
        if (digitos.length() == 11) {
            return mascararCpf(digitos);
        }
        if (digitos.length() <= 4) {
            return "****";
        }
        return "*".repeat(digitos.length() - 4) + digitos.substring(digitos.length() - 4);
    }
}
