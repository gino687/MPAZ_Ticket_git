package cl.mpaz.tickets;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Guarda una lista de textos (rutas de fotos) como un solo texto separado por saltos de linea, igual que Room. */
@Converter
public class ListaTextoConverter implements AttributeConverter<List<String>, String> {
    @Override
    public String convertToDatabaseColumn(List<String> lista) {
        return lista == null ? "" : String.join("\n", lista);
    }

    @Override
    public List<String> convertToEntityAttribute(String texto) {
        if (texto == null || texto.isBlank()) return new ArrayList<>();
        return new ArrayList<>(Arrays.stream(texto.split("\n")).filter(x -> !x.isBlank()).toList());
    }
}
