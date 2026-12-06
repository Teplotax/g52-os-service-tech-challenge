package com.grupo52.os.validation;

// dígitos verificadores de cpf e cnpj, só números
public final class Documentos {

    private static final int[] PESOS_CNPJ_1 = {5, 4, 3, 2, 9, 8, 7, 6, 5, 4, 3, 2};
    private static final int[] PESOS_CNPJ_2 = {6, 5, 4, 3, 2, 9, 8, 7, 6, 5, 4, 3, 2};

    private Documentos() {}

    public static boolean cpfValido(String cpf) {
        if (!cpf.matches("\\d{11}") || repetido(cpf)) return false;
        return cpf.charAt(9) - '0' == digitoCpf(cpf, 9) && cpf.charAt(10) - '0' == digitoCpf(cpf, 10);
    }

    public static boolean cnpjValido(String cnpj) {
        if (!cnpj.matches("\\d{14}") || repetido(cnpj)) return false;
        return cnpj.charAt(12) - '0' == digitoCnpj(cnpj, PESOS_CNPJ_1)
                && cnpj.charAt(13) - '0' == digitoCnpj(cnpj, PESOS_CNPJ_2);
    }

    private static boolean repetido(String doc) {
        return doc.chars().distinct().count() == 1;
    }

    private static int digitoCpf(String cpf, int tamanho) {
        int soma = 0;
        for (int i = 0; i < tamanho; i++) soma += (cpf.charAt(i) - '0') * (tamanho + 1 - i);
        int resto = soma * 10 % 11;
        return resto == 10 ? 0 : resto;
    }

    private static int digitoCnpj(String cnpj, int[] pesos) {
        int soma = 0;
        for (int i = 0; i < pesos.length; i++) soma += (cnpj.charAt(i) - '0') * pesos[i];
        int resto = soma % 11;
        return resto < 2 ? 0 : 11 - resto;
    }
}
