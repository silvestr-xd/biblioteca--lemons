package bo.edu.biblioteca.dto.request;

import java.text.Normalizer;
import java.util.regex.Pattern;

final class TextoEntrada {
    private static final Pattern EXTREMOS=Pattern.compile("(?U)^\\s+|\\s+$");
    private TextoEntrada() {}
    static String opcional(String valor) {
        if(valor==null)return null;
        String s=EXTREMOS.matcher(Normalizer.normalize(valor,Normalizer.Form.NFC)).replaceAll("");
        return s.isEmpty()?null:s;
    }
    static String nombre(String valor) {
        String s=opcional(valor);
        return s==null?null:s.replaceAll(" +"," ");
    }
}
